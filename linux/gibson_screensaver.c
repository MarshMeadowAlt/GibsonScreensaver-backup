/*
 * Gibson Screensaver — Linux port (X11 + GLX + OpenGL 2.1)
 *
 * An inspired modern recreation of the original ~2005 freeware Windows
 * screensaver "Gibson.Screen.Saver.scr" (author unknown). Not affiliated
 * with the original author or the film Hackers.
 *
 * OpenGL 2.1 shaders, same renderer as the Android and web ports:
 * translucent code-towers on a circuit board, camera flying at street level.
 *
 * Runs standalone fullscreen or inside an X screensaver framework via
 *   gibson_screensaver --window-id <id>     (xscreensaver compatibility)
 *
 * Build:  gcc -O2 -o gibson_screensaver gibson_screensaver.c -lGL -lX11 -lm
 */

#include <X11/Xlib.h>
#include <X11/Xatom.h>
#include <X11/Xutil.h>
#include <X11/keysym.h>
#include <GL/glx.h>
#include <GL/gl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <time.h>
#include <unistd.h>
#include <stdbool.h>

#define COLS 32
#define ROWS 60
#define CELL 3.0f
#define DEPTH (ROWS * CELL)
#define STRIDE_F 8 /* floats per vertex: pos3 uv2 param3 */
#define MAXPULSES 40

/* tunables — CLI flags below, same settings as the Android port */
static float opt_speed = 9.0f, opt_density = 0.55f, opt_scroll = 0.35f;
static float opt_bright = 1.0f, opt_fog = 1.0f;
static int opt_pulses = 18, opt_survey = 1, opt_theme = 0, opt_fps = 0;
static int opt_roam = 0, opt_party = 0;    /* hidden: --free-roam, --hacktheplanet */

/* held-keys set for free-roam flight */
static KeySym held[64]; static int nheld = 0;
static int key_held(KeySym k) { for (int i = 0; i < nheld; i++) if (held[i] == k) return 1; return 0; }
static void key_down(KeySym k) { if (nheld < 64 && !key_held(k)) held[nheld++] = k; }
static void key_up(KeySym k) { for (int i = 0; i < nheld; i++) if (held[i] == k) { held[i] = held[--nheld]; return; } }
static int key_held2(KeySym a, KeySym b) { return key_held(a) || key_held(b); }

/* theme palettes — must match THEMES in the Android port */
static const float THEMES[5][4][3] = {
    {{.05f,.72f,.82f},{.25f,.95f,1.0f},{1,1,1},{.15f,.9f,1.0f}},
    {{.05f,.55f,.15f},{.35f,1,.45f},{.7f,1,.7f},{.3f,1,.5f}},
    {{.8f,.45f,.08f},{1,.8f,.3f},{1,.85f,.6f},{1,.75f,.25f}},
    {{.65f,.15f,.5f},{1,.4f,.8f},{.9f,.7f,1},{1,.35f,.8f}},
    {{.5f,.6f,.72f},{.9f,.97f,1},{.8f,.9f,1},{.7f,.9f,1}},
};
static const char *THEME_NAMES[] = {
    "cyan", "green", "amber", "magenta", "white"
};

static unsigned int seed = 1995;
static float frand(void) { seed = seed * 1103515245u + 12345u; return (seed & 0x7fffffff) / (float)0x7fffffff; }

static int lane_is_clear(int c) { return c % 4 == 2; }
static float lane_center(int c) { return c * CELL + CELL / 2.0f; }

/* ----------------------------------------------------------------- city */

static float *verts;
static size_t verts_len, verts_cap;
static unsigned short *indices;
static size_t idx_len, idx_cap;

static void push_f(float **buf, size_t *len, size_t *cap, float v) {
    if (*len == *cap) { *cap = *cap ? *cap * 2 : 8192; *buf = realloc(*buf, *cap * sizeof(float)); }
    (*buf)[(*len)++] = v;
}
static void push_i(unsigned short **buf, size_t *len, size_t *cap, unsigned short v) {
    if (*len == *cap) { *cap = *cap ? *cap * 2 : 8192; *buf = realloc(*buf, *cap * sizeof(unsigned short)); }
    (*buf)[(*len)++] = v;
}

static unsigned short vbase;
static void face(const float *c, float u0, float scroll, float shade, float tint, float vlen) {
    static const int order[6] = {0,1,2,0,2,3};
    float uv[8] = {u0,0, u0+0.28f,0, u0+0.28f,vlen, u0,vlen};
    for (int i = 0; i < 4; i++) {
        push_f(&verts,&verts_len,&verts_cap,c[i*3]); push_f(&verts,&verts_len,&verts_cap,c[i*3+1]); push_f(&verts,&verts_len,&verts_cap,c[i*3+2]);
        push_f(&verts,&verts_len,&verts_cap,uv[i*2]); push_f(&verts,&verts_len,&verts_cap,uv[i*2+1]);
        push_f(&verts,&verts_len,&verts_cap,scroll); push_f(&verts,&verts_len,&verts_cap,shade); push_f(&verts,&verts_len,&verts_cap,tint);
    }
    for (int i = 0; i < 6; i++) push_i(&indices,&idx_len,&idx_cap,(unsigned short)(vbase+order[i]));
    vbase += 4;
}

static void build_city(void) {
    for (int x = 0; x < COLS; x++) {
        for (int z = 0; z < ROWS; z++) {
            if (lane_is_clear(x) || frand() > opt_density) continue;
            float w = CELL * (0.45f + frand() * 0.35f), d = CELL * (0.45f + frand() * 0.35f);
            float h = frand() < 0.07f ? CELL * (2.2f + frand() * 1.8f) : CELL * (0.35f + frand() * 1.7f);
            float px = x * CELL + CELL / 2.0f, pz = z * CELL + CELL / 2.0f;
            float scroll = opt_scroll * (0.6f + frand() * 0.9f), tint = 0.55f + frand() * 0.45f;
            float u = (frand() < 0.5f ? 0.0f : 0.5f) + frand() * 0.2f;
            float vl = h / CELL * 0.6f;
            float x0 = px - w/2, x1 = px + w/2, z0 = pz - d/2, z1 = pz + d/2;
            float f1[12]={x0,0,z1,x1,0,z1,x1,h,z1,x0,h,z1}, f2[12]={x1,0,z0,x0,0,z0,x0,h,z0,x1,h,z0},
                  f3[12]={x0,0,z0,x0,0,z1,x0,h,z1,x0,h,z0}, f4[12]={x1,0,z1,x1,0,z0,x1,h,z0,x1,h,z1},
                  f5[12]={x0,h,z1,x1,h,z1,x1,h,z0,x0,h,z0};
            face(f1,u,scroll,0.85f,tint,vl); face(f2,u,scroll,0.70f,tint,vl);
            face(f3,u,scroll,0.78f,tint,vl); face(f4,u,scroll,0.78f,tint,vl);
            face(f5,0,0,-1,tint,1);
        }
    }
}

/* ------------------------------------------------------------- textures */

static const char *GLYPHS = "0123456789ABCDEF#$%&*+=?";

/* 512x256 atlas: left half = sparse code lines, right half = dense panels */
static GLuint make_glyph_tex(void) {
    const int W = 512, H = 256;
    unsigned char *px = calloc(W * H * 4, 1);
    for (int y = 0; y < H; y += 16 + (int)(frand() * 6)) {
        int bright = frand() * 100 < 12;
        unsigned char a = bright ? 235 : (unsigned char)(120 + frand() * 100);
        unsigned char cr = bright ? 0x9F : 0x1F, cg = bright ? 0xFB : 0xD8, cb = bright ? 0xFF : 0xE0;
        int half = (frand() < 0.5f) ? 0 : 256;
        int x = half + (int)(frand() * 30);
        int n = 1 + (int)(frand() * 14);
        for (int i = 0; i < n; i++) {
            /* fake glyph: small bright rect cluster */
            int gw = 4 + (int)(frand() * 8);
            for (int gx = 0; gx < gw && x + gx < half + 250; gx++)
                for (int gy = 0; gy < 10 && y + gy < H; gy++) {
                    size_t o = ((y + gy) * W + x + gx) * 4;
                    if (frand() < 0.55f) { px[o]=cr; px[o+1]=cg; px[o+2]=cb; px[o+3]=a; }
                }
            x += gw + 3 + (int)(frand() * 4);
            (void)GLYPHS;
        }
    }
    GLuint t; glGenTextures(1,&t); glBindTexture(GL_TEXTURE_2D,t);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,W,H,0,GL_RGBA,GL_UNSIGNED_BYTE,px);
    free(px);
    return t;
}

static GLuint make_floor_tex(void) {
    const int S = 512;
    unsigned char *px = malloc(S * S * 4);
    for (int i = 0; i < S * S; i++) { px[i*4]=3; px[i*4+1]=7; px[i*4+2]=16; px[i*4+3]=255; }
    int step = S / 16;
    for (int g = 0; g <= 16; g++)
        for (int i = 0; i < S; i++) {
            size_t o1 = (i * S + g * step) * 4, o2 = (g * step * S + i) * 4;
            px[o1]=14; px[o1+1]=36; px[o1+2]=56; px[o2]=14; px[o2+1]=36; px[o2+2]=56;
        }
    for (int t = 0; t < 28; t++) {
        int x = (int)(frand() * S), y = (int)(frand() * S), horiz = frand() < 0.5f, len = (int)(frand() * 140);
        unsigned char r = frand() < 0.5f ? 15 : 18, g = frand() < 0.5f ? 74 : 58, b = frand() < 0.5f ? 92 : 102;
        for (int i = 0; i < len; i++) {
            int xx = horiz ? (x + i) % S : x, yy = horiz ? y : (y + i) % S;
            size_t o = (yy * S + xx) * 4; px[o]=r; px[o+1]=g; px[o+2]=b;
        }
    }
    for (int t = 0; t < 40; t++) {
        int x = (int)(frand() * S), y = (int)(frand() * S);
        size_t o = (y * S + x) * 4; px[o]=24; px[o+1]=107; px[o+2]=128;
    }
    GLuint t; glGenTextures(1,&t); glBindTexture(GL_TEXTURE_2D,t);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_REPEAT);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_REPEAT);
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,S,S,0,GL_RGBA,GL_UNSIGNED_BYTE,px);
    glGenerateMipmap(GL_TEXTURE_2D);
    free(px);
    return t;
}

/* -------------------------------------------------------------- shaders */

static GLuint compile_sh(GLenum type, const char *src) {
    GLuint s = glCreateShader(type);
    glShaderSource(s, 1, &src, NULL);
    glCompileShader(s);
    GLint ok; glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) { char log[1024]; glGetShaderInfoLog(s, 1024, NULL, log); fprintf(stderr, "shader: %s\n", log); exit(1); }
    return s;
}
static GLuint link_prog(const char *vs, const char *fs) {
    GLuint p = glCreateProgram();
    glAttachShader(p, compile_sh(GL_VERTEX_SHADER, vs));
    glAttachShader(p, compile_sh(GL_FRAGMENT_SHADER, fs));
    glLinkProgram(p);
    GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok);
    if (!ok) { char log[1024]; glGetProgramInfoLog(p, 1024, NULL, log); fprintf(stderr, "link: %s\n", log); exit(1); }
    return p;
}

static const char *CITY_VERT =
"uniform mat4 uVP; uniform vec3 uCam; uniform float uTime; uniform float uDepth;\n"
"uniform float uFog; uniform vec3 uTintLo; uniform vec3 uTintHi;\n"
"attribute vec3 aPos; attribute vec2 aUV; attribute vec3 aParam;\n"
"varying vec2 vUV; varying vec3 vParam; varying vec3 vTint; varying float vFog;\n"
"void main(){ vec3 p=aPos; if(aParam.y>-1.5) p.z=uCam.z+mod(aPos.z-uCam.z,uDepth);\n"
" gl_Position=uVP*vec4(p,1.0); vUV=vec2(aUV.x,aUV.y-mod(uTime*aParam.x,1.0));\n"
" vParam=aParam; vTint=mix(uTintLo,uTintHi,aParam.z);\n"
" float d=p.z-uCam.z; vFog=exp(-d*d*uFog); }\n";
static const char *CITY_FRAG =
"precision mediump float; uniform sampler2D uTex; uniform vec3 uFloor; uniform float uBright;\n"
"varying vec2 vUV; varying vec3 vParam; varying vec3 vTint; varying float vFog;\n"
"void main(){ vec4 c;\n"
" if(vParam.y<-1.5){ vec3 t=texture2D(uTex,vUV).rgb; c=vec4(t*0.8*uFloor+vec3(0.004,0.012,0.03),1.0);}\n"
" else if(vParam.y<-0.5){ vec3 tt=texture2D(uTex,vec2(fract(vUV.x),fract(vUV.y))).rgb;\n"
"  c=vec4(vTint*(0.22+dot(tt,vec3(0.4))*0.5),0.92);}\n"
" else{ vec2 suv=vec2(fract(vUV.x),fract(vUV.y)); vec4 t=texture2D(uTex,suv);\n"
"  float mf=max(fwidth(vUV.x),fwidth(vUV.y));\n"
"  float dt=clamp(1.0-(mf-0.015)*22.0,0.0,1.0);\n"
"  float l=mix(0.35,dot(t.rgb,vec3(0.3,0.6,0.1)),dt);\n"
"  c=vec4(vTint*(0.30+l*1.9)*vParam.y+mix(t.rgb*0.4,t.rgb,dt)*0.9,0.72+l*0.26);}\n"
" c.rgb=mix(vec3(0.012,0.03,0.07),c.rgb,clamp(vFog,0.0,1.0)); c.rgb*=uBright; gl_FragColor=c;}\n";
static const char *PULSE_VERT =
"uniform mat4 uVP; attribute vec3 aPos; attribute float aGlow; varying float vGlow;\n"
"void main(){ vGlow=aGlow; gl_Position=uVP*vec4(aPos,1.0); }\n";
static const char *PULSE_FRAG =
"precision mediump float; uniform vec3 uPulse; uniform float uBright; varying float vGlow;\n"
"void main(){ gl_FragColor=vec4(uPulse*uBright,vGlow); }\n";

/* --------------------------------------------------------------- mat4 */

static void perspective(float *m, float fov_y, float asp, float n, float f) {
    memset(m, 0, 16 * sizeof(float));
    float t = 1.0f / tanf(fov_y * (float)M_PI / 360.0f);
    m[0] = t / asp; m[5] = t; m[10] = (f + n) / (n - f); m[11] = -1; m[14] = 2 * f * n / (n - f);
}
static void look_at(float *m, float ex, float ey, float ez, float cx, float cy, float cz) {
    float fx = cx - ex, fy = cy - ey, fz = cz - ez;
    float fl = sqrtf(fx*fx + fy*fy + fz*fz); fx/=fl; fy/=fl; fz/=fl;
    float sx = -fz, sy = 0, sz = fx;
    float sl = sqrtf(sx*sx + sz*sz); sx/=sl; sz/=sl;
    float ux = sy*fz - sz*fy, uy = sz*fx - sx*fz, uz = sx*fy - sy*fx;
    memset(m, 0, 16 * sizeof(float));
    m[0]=sx; m[1]=ux; m[2]=-fx; m[4]=sy; m[5]=uy; m[6]=-fy; m[8]=sz; m[9]=uz; m[10]=-fz;
    m[12]=-(sx*ex+sy*ey+sz*ez); m[13]=-(ux*ex+uy*ey+uz*ez); m[14]=(fx*ex+fy*ey+fz*ez); m[15]=1;
}
static void mul(float *o, const float *a, const float *b) {
    for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) {
        o[c*4+r] = 0;
        for (int k = 0; k < 4; k++) o[c*4+r] += a[k*4+r] * b[c*4+k];
    }
}

/* ---------------------------------------------------------------- pulse */

typedef struct { int lane; float z, v, len; } Pulse;
static Pulse pulses[MAXPULSES];
static float camZ;

static void pulse_reset(Pulse *p, int anywhere) {
    p->lane = 10 + 4 * (int)(frand() * 4);
    p->len = CELL * (0.6f + frand());
    p->z = anywhere ? frand() * DEPTH : camZ - p->len;
    p->v = opt_speed * (1.4f + frand() * 1.8f);
}

/* ------------------------------------------------------------------ app */

static Display *dpy;
static Window win;
static GLXContext glx;
static Atom wm_delete;

static void die(const char *msg) { fprintf(stderr, "%s\n", msg); exit(1); }

static double now_sec(void) {
    struct timespec ts; clock_gettime(CLOCK_MONOTONIC, &ts);
    return ts.tv_sec + ts.tv_nsec / 1e9;
}

static void usage(const char *prog) {
    printf("Gibson Screensaver Reborn v0.3.0 — Linux port\n"
           "inspired port of the original ~2005 Windows .scr (author unknown)\n\n"
           "usage: %s [options]\n"
           "  --window-id <id>   render into an existing window (xscreensaver)\n"
           "  --speed <2-25>     fly speed (default 9)\n"
           "  --density <20-90>  tower density %% (default 55)\n"
           "  --scroll <5-100>   code scroll speed %% (default 35)\n"
           "  --pulses <0-40>    data pulses (default 18)\n"
           "  --brightness <50-200>  brightness %% (default 100)\n"
           "  --fps <0|30|60|90|120>  frame-rate cap, 0=uncapped (default 0)\n"
           "  --theme <name>     cyan|green|amber|magenta|white\n"
           "  --no-survey        disable the periodic skyline flyover\n"
           "  --no-fog           disable distance fog\n"
           "  --straight         disable lane drifting\n"
           "  --free-roam        fly it yourself: WASD move, arrows/drag look,\n"
           "                   Space/Ctrl up & down, Shift boost, Esc quits\n"
           "  --help             this text\n\n"
           "  the gibson listens.\n", prog);
}

int main(int argc, char **argv) {
    Window target = 0;
    int straight = 0;
    for (int i = 1; i < argc; i++) {
        const char *a = argv[i];
        #define ARGV(v) ((i + 1 < argc) ? argv[++i] : (v))
        if ((!strcmp(a, "-window-id") || !strcmp(a, "--window-id")) && i + 1 < argc)
            target = (Window)strtoul(argv[++i], NULL, 0);
        else if (!strcmp(a, "--speed") && i + 1 < argc)   opt_speed = atof(ARGV("9"));
        else if (!strcmp(a, "--density") && i + 1 < argc) opt_density = atof(ARGV("55")) / 100.f;
        else if (!strcmp(a, "--scroll") && i + 1 < argc)  opt_scroll = atof(ARGV("35")) / 100.f;
        else if (!strcmp(a, "--pulses") && i + 1 < argc)  opt_pulses = atoi(ARGV("18"));
        else if (!strcmp(a, "--brightness") && i + 1 < argc) opt_bright = atof(ARGV("100")) / 100.f;
        else if (!strcmp(a, "--fps") && i + 1 < argc)     opt_fps = atoi(ARGV("0"));
        else if (!strcmp(a, "--theme") && i + 1 < argc) {
            const char *t = ARGV("cyan");
            for (int j = 0; j < 5; j++) if (!strcmp(t, THEME_NAMES[j])) opt_theme = j;
        }
        else if (!strcmp(a, "--no-survey"))  opt_survey = 0;
        else if (!strcmp(a, "--no-fog"))     opt_fog = 0;
        else if (!strcmp(a, "--straight"))   straight = 1;
        else if (!strcmp(a, "--free-roam") || !strcmp(a, "--roam")) opt_roam = 1;
        /* easter eggs — not in --help on purpose */
        else if (!strcmp(a, "--hacktheplanet")) { opt_party = 1; fprintf(stderr, "hack the planet!\n"); }
        else if (!strcmp(a, "--davinci")) opt_theme = 3;
        else if (!strcmp(a, "--help") || !strcmp(a, "-h")) { usage(argv[0]); return 0; }
        #undef ARGV
    }
    if (opt_pulses < 0) opt_pulses = 0;
    if (opt_pulses > MAXPULSES) opt_pulses = MAXPULSES;

    dpy = XOpenDisplay(NULL);
    if (!dpy) die("cannot open display");
    int screen = DefaultScreen(dpy);

    int attrs[] = { GLX_RGBA, GLX_DOUBLEBUFFER, GLX_DEPTH_SIZE, 16, None };
    XVisualInfo *vi = glXChooseVisual(dpy, screen, attrs);
    if (!vi) die("no suitable visual");

    if (!target) {
        Window root = RootWindow(dpy, screen);
        win = XCreateWindow(dpy, root, 0, 0, DisplayWidth(dpy, screen), DisplayHeight(dpy, screen),
                            0, vi->depth, InputOutput, vi->visual, 0, NULL);
        XStoreName(dpy, win, "Gibson Screensaver Reborn");
        Atom state = XInternAtom(dpy, "_NET_WM_STATE_FULLSCREEN", False);
        XChangeProperty(dpy, win, XInternAtom(dpy, "_NET_WM_STATE", False),
                        XA_ATOM, 32, PropModeReplace, (unsigned char *)&state, 1);
        wm_delete = XInternAtom(dpy, "WM_DELETE_WINDOW", False);
        XSetWMProtocols(dpy, win, &wm_delete, 1);
        XMapWindow(dpy, win);
    } else {
        win = target;
    }
    XSelectInput(dpy, win, KeyPressMask | KeyReleaseMask | ButtonPressMask |
                 ButtonReleaseMask | PointerMotionMask | StructureNotifyMask |
                 ExposureMask);

    glx = glXCreateContext(dpy, vi, NULL, True);
    glXMakeCurrent(dpy, win, glx);

    build_city();
    GLuint city_prog = link_prog(CITY_VERT, CITY_FRAG);
    GLuint pulse_prog = link_prog(PULSE_VERT, PULSE_FRAG);
    GLuint glyph_tex = make_glyph_tex();
    GLuint floor_tex = make_floor_tex();

    GLint aPos = glGetAttribLocation(city_prog, "aPos");
    GLint aUV = glGetAttribLocation(city_prog, "aUV");
    GLint aParam = glGetAttribLocation(city_prog, "aParam");
    GLint uVP = glGetUniformLocation(city_prog, "uVP");
    GLint uCam = glGetUniformLocation(city_prog, "uCam");
    GLint uTime = glGetUniformLocation(city_prog, "uTime");
    GLint uTex = glGetUniformLocation(city_prog, "uTex");
    GLint pPos = glGetAttribLocation(pulse_prog, "aPos");
    GLint pGlow = glGetAttribLocation(pulse_prog, "aGlow");
    GLint pVP = glGetUniformLocation(pulse_prog, "uVP");

    /* floor quad follows the camera — rebuilt each frame below */
    float fw = COLS * CELL, ur = COLS / 4.0f;
    float floor_v[48];
    int fi;
    #define FV(x,z,u,vv) do{floor_v[fi++]=x;floor_v[fi++]=0;floor_v[fi++]=z;floor_v[fi++]=u;floor_v[fi++]=vv;floor_v[fi++]=0;floor_v[fi++]=-2;floor_v[fi++]=0;}while(0)

    glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL);
    glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

    XWindowAttributes wa;
    XGetWindowAttributes(dpy, win, &wa);
    int width = wa.width > 0 ? wa.width : 1920, height = wa.height > 0 ? wa.height : 1080;

    seed = 1995;
    for (int i = 0; i < MAXPULSES; i++) pulse_reset(&pulses[i], 1);

    float lane_x = lane_center(14), lane_target = lane_x, next_shift = 8;
    float survey_phase = -1, next_survey = 20;
    double last = now_sec();
    float time = 0;
    int running = 1;

    /* free-roam state: manual FPS flight (WASD + arrows/drag look) */
    float roam_x = lane_x, roam_y = CELL * 1.6f, yaw = 0, pitch = -0.1f;
    int dragging = 0, last_mx = 0, last_my = 0;
    float party_t = 0; int party_n = 0;

    while (running) {
        while (XPending(dpy)) {
            XEvent ev; XNextEvent(dpy, &ev);
            if (ev.type == ClientMessage && (Atom)ev.xclient.data.l[0] == wm_delete) running = 0;
            if (ev.type == ConfigureNotify) { width = ev.xconfigure.width; height = ev.xconfigure.height; glViewport(0,0,width,height); }
            if (opt_roam) {
                if (ev.type == KeyPress) {
                    KeySym ks = XLookupKeysym(&ev.xkey, 0);
                    if (ks == XK_Escape) running = 0;
                    key_down(ks);
                } else if (ev.type == KeyRelease) {
                    key_up(XLookupKeysym(&ev.xkey, 0));
                } else if (ev.type == ButtonPress) {
                    dragging = 1; last_mx = ev.xbutton.x; last_my = ev.xbutton.y;
                } else if (ev.type == ButtonRelease) {
                    dragging = 0;
                } else if (ev.type == MotionNotify && dragging) {
                    yaw   -= (ev.xmotion.x - last_mx) * 0.004f;
                    pitch -= (ev.xmotion.y - last_my) * 0.003f;
                    if (yaw > 1.45f) yaw = 1.45f;
                    if (yaw < -1.45f) yaw = -1.45f;
                    if (pitch > 1.2f) pitch = 1.2f;
                    if (pitch < -1.2f) pitch = -1.2f;
                    last_mx = ev.xmotion.x; last_my = ev.xmotion.y;
                }
            } else {
                if (ev.type == KeyPress || ev.type == ButtonPress) running = 0;
            }
        }
        if (!running) break;

        double now = now_sec();
        float dt = (float)(now - last); last = now;
        if (dt > 0.1f) dt = 0.1f;
        time += dt;

        /* hack the planet: theme-cycling party mode (hidden flag) */
        if (opt_party) {
            party_t += dt;
            if (party_t > 0.65f) { party_t = 0; opt_theme = (opt_theme + 1) % 5; if (++party_n >= 16) opt_party = 0; }
        }

        float proj[16], view[16], vp[16];
        perspective(proj, 62, (float)width / height, 0.5f, DEPTH * 1.2f);

        if (opt_roam) {
            float sp = opt_speed * (key_held2(XK_Shift_L, XK_Shift_R) ? 3.0f : 1.0f);
            float cp = cosf(pitch), spt = sinf(pitch), cy = cosf(yaw), sy = sinf(yaw);
            if (key_held2(XK_w, XK_Up))    { roam_x += sy * cp * sp * dt; roam_y += spt * sp * dt; camZ += cy * cp * sp * dt; }
            if (key_held2(XK_s, XK_Down))  { roam_x -= sy * cp * sp * dt; roam_y -= spt * sp * dt; camZ -= cy * cp * sp * dt; }
            if (key_held2(XK_a, XK_Left))  { roam_x -= cy * sp * dt; camZ += sy * sp * dt; }
            if (key_held2(XK_d, XK_Right)) { roam_x += cy * sp * dt; camZ -= sy * sp * dt; }
            if (key_held(XK_space))        roam_y += sp * dt;
            if (key_held2(XK_Control_L, XK_Control_R)) roam_y -= sp * dt;
            if (roam_y < CELL * 0.9f) roam_y = CELL * 0.9f;
            if (roam_y > CELL * 10.f) roam_y = CELL * 10.f;
            if (camZ > DEPTH * 4) camZ -= DEPTH * 4;
            if (camZ < 0) camZ += DEPTH * 4;
            lane_x = roam_x;
            look_at(view, roam_x, roam_y, camZ,
                    roam_x + sy * cp * CELL * 8, roam_y + spt * CELL * 8,
                    camZ + cy * cp * CELL * 8);
        } else {
        camZ += opt_speed * dt;
        if (camZ > DEPTH * 4) camZ -= DEPTH * 4;
        lane_x += (lane_target - lane_x) * dt * 0.6f;
        if (!straight && time > next_shift) {
            next_shift = time + 6 + frand() * 8;
            lane_target = lane_center(10 + 4 * (int)(frand() * 4));
        }

        /* skyline survey — periodic rise above the city, like the original */
        if (opt_survey && time > next_survey) {
            survey_phase = 0;
            next_survey = time + 30 + frand() * 20;
        }
        if (survey_phase >= 0) {
            survey_phase += dt / 11.0f;
            if (survey_phase >= 1) survey_phase = -1;
        }
        float s = survey_phase < 0 ? 0 :
            survey_phase < 0.27f ? survey_phase / 0.27f :
            survey_phase > 0.73f ? (1 - survey_phase) / 0.27f : 1;
        s = s * s * (3 - 2 * s);

        float camY = CELL * (1.6f + 6.4f * s);
        look_at(view, lane_x, camY, camZ,
                lane_x + (lane_target - lane_x) * 0.4f,
                camY - CELL * (0.55f + 0.65f * s),
                camZ + CELL * (4.0f + 14.0f * s));
        }
        mul(vp, proj, view);

        glClearColor(0.012f, 0.03f, 0.07f, 1);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        for (int i = 0; i < opt_pulses; i++) { pulses[i].z += pulses[i].v * dt; if (pulses[i].z > camZ + DEPTH) pulse_reset(&pulses[i], 0); }

        glUseProgram(city_prog);
        const float (*th)[3] = THEMES[opt_theme];
        glUniform1f(glGetUniformLocation(city_prog, "uFog"), opt_fog ? 0.00018f : 0);
        glUniform3f(glGetUniformLocation(city_prog, "uTintLo"), th[0][0], th[0][1], th[0][2]);
        glUniform3f(glGetUniformLocation(city_prog, "uTintHi"), th[1][0], th[1][1], th[1][2]);
        glUniform3f(glGetUniformLocation(city_prog, "uFloor"), th[2][0], th[2][1], th[2][2]);
        glUniform1f(glGetUniformLocation(city_prog, "uBright"), opt_bright);
        fi = 0;
        { float z0 = camZ - CELL * 4.0f, z1 = camZ + DEPTH;
          float v0 = z0 / (CELL * 4.0f), v1 = z1 / (CELL * 4.0f);
          FV(0,z0,0,v0); FV(fw,z0,ur,v0); FV(fw,z1,ur,v1);
          FV(0,z0,0,v0); FV(fw,z1,ur,v1); FV(0,z1,0,v1); }

        glUniformMatrix4fv(uVP, 1, GL_FALSE, vp);
        glUniform3f(uCam, lane_x, 0, camZ);
        glUniform1f(glGetUniformLocation(city_prog, "uDepth"), DEPTH);
        glUniform1f(uTime, 0);
        glUniform1i(uTex, 1);
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, floor_tex);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, glyph_tex);
        glVertexAttribPointer(aPos, 3, GL_FLOAT, GL_FALSE, STRIDE_F * 4, floor_v);
        glVertexAttribPointer(aUV, 2, GL_FLOAT, GL_FALSE, STRIDE_F * 4, floor_v + 3);
        glVertexAttribPointer(aParam, 3, GL_FLOAT, GL_FALSE, STRIDE_F * 4, floor_v + 5);
        glEnableVertexAttribArray(aPos); glEnableVertexAttribArray(aUV); glEnableVertexAttribArray(aParam);
        glDepthMask(GL_TRUE);
        glDrawArrays(GL_TRIANGLES, 0, 6);

        glUniform1i(uTex, 0);
        glUniform1f(uTime, time);
        glDepthMask(GL_FALSE);
        glEnable(GL_CULL_FACE);
        glVertexAttribPointer(aPos, 3, GL_FLOAT, GL_FALSE, STRIDE_F * 4, verts);
        glVertexAttribPointer(aUV, 2, GL_FLOAT, GL_FALSE, STRIDE_F * 4, verts + 3);
        glVertexAttribPointer(aParam, 3, GL_FLOAT, GL_FALSE, STRIDE_F * 4, verts + 5);
        glDrawElements(GL_TRIANGLES, (GLsizei)idx_len, GL_UNSIGNED_SHORT, indices);
        glDisable(GL_CULL_FACE);
        glDepthMask(GL_TRUE);

        /* pulses */
        float pv[MAXPULSES * 6 * 4];
        int pi = 0;
        for (int i = 0; i < opt_pulses; i++) {
            float cx = lane_center(pulses[i].lane), hw = CELL * 0.12f;
            #define PV(x,z,e) do{ float dz_=(z)-camZ; float f_=(dz_/(CELL*3.f)); if(f_<0)f_=0; if(f_>1)f_=1; \
                float ff_=(dz_/DEPTH); if(ff_<0)ff_=0; if(ff_>1)ff_=1; f_*=(1.f-ff_*0.5f); \
                pv[pi++]=x;pv[pi++]=0.07f;pv[pi++]=z;pv[pi++]=0.38f*(e)*f_; }while(0)
            PV(cx-hw,pulses[i].z,0.2f); PV(cx+hw,pulses[i].z,0.2f); PV(cx-hw,pulses[i].z+pulses[i].len,1.f);
            PV(cx+hw,pulses[i].z,0.2f); PV(cx+hw,pulses[i].z+pulses[i].len,1.f); PV(cx-hw,pulses[i].z+pulses[i].len,1.f);
        }
        glUseProgram(pulse_prog);
        glUniformMatrix4fv(pVP, 1, GL_FALSE, vp);
        glUniform3f(glGetUniformLocation(pulse_prog, "uPulse"), th[3][0], th[3][1], th[3][2]);
        glUniform1f(glGetUniformLocation(pulse_prog, "uBright"), opt_bright);
        glVertexAttribPointer(pPos, 3, GL_FLOAT, GL_FALSE, 16, pv);
        glVertexAttribPointer(pGlow, 1, GL_FLOAT, GL_FALSE, 16, pv + 3);
        glEnableVertexAttribArray(pPos); glEnableVertexAttribArray(pGlow);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glDepthMask(GL_FALSE);
        glDrawArrays(GL_TRIANGLES, 0, opt_pulses * 6);
        glDepthMask(GL_TRUE);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glXSwapBuffers(dpy, win);
        if (opt_fps > 0) {
            double elapsed = now_sec() - now;
            long target_us = 1000000L / opt_fps;
            long sleep_us = target_us - (long)(elapsed * 1000000);
            if (sleep_us > 0) usleep((useconds_t)sleep_us);
        } else {
            usleep(1000);
        }
    }

    glXDestroyContext(dpy, glx);
    if (win != target) XDestroyWindow(dpy, win);
    XCloseDisplay(dpy);
    free(verts); free(indices);
    return 0;
}
