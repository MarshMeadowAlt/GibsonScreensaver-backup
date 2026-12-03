package com.marshmeadow.gibson.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.Random
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * The Gibson: translucent blue towers of scrolling code standing on a black
 * circuit board, flown past at street level.
 *
 * The whole city is baked into one static vertex/index pair (a single draw
 * call for every tower) plus a small dynamic buffer for the floor pulses.
 *
 * Vertex layout (8 floats, stride 32):
 *   aPos   vec3  world position
 *   aUV    vec2  glyph-strip uv (v scrolls over time)
 *   aParam vec3  x: scroll speed, y: surface code (>=0 side shade, -1 solid top, -2 floor), z: tint
 */
class GibsonRenderer(
    private val context: Context? = null,
    var speed: Float = 9f,
    var density: Float = 0.55f,
    var scrollSpeed: Float = 0.35f,
) : GLSurfaceView.Renderer {

    private val cols = 32
    private val rows = 60
    private val cell = 3f
    private val depth get() = rows * cell

    private var cityProgram = 0
    private var pulseProgram = 0
    private var glyphTex = 0
    private var floorTex = 0

    private lateinit var cityVerts: FloatBuffer
    private lateinit var cityIdx: ShortBuffer
    private var indexCount = 0
    private lateinit var floorVerts: FloatBuffer
    private lateinit var pulseVerts: FloatBuffer

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)

    private var camZ = 0f
    private var laneX = 0f
    private var laneTarget = 0f
    private var laneInit = false
    private var nextLaneShift = 8f
    private var lastNanos = 0L
    private var time = 0f

    private val rng = Random(1995)

    private inner class Pulse {
        var lane = 0
        var z = 0f
        var v = 0f
        var len = 0f

        init { reset(true) }

        fun reset(anywhere: Boolean) {
            lane = randomLane()
            len = cell * (0.6f + rng.nextFloat())
            z = if (anywhere) rng.nextFloat() * depth else camZ - len
            v = speed * (1.4f + rng.nextFloat() * 1.8f)
        }

        fun update(dt: Float) {
            z += v * dt
            if (z > camZ + depth) reset(false)
        }
    }

    private val pulseCount = 18
    private lateinit var pulses: Array<Pulse>

    private fun laneCenter(c: Int) = c * cell + cell / 2f

    private fun laneIsClear(c: Int) = c % 4 == 2

    // inner lanes only (columns 10,14,18,22) so the camera never sees the city edge
    private fun randomLane() = 10 + 4 * rng.nextInt(4)

    // ---------------------------------------------------------------- city

    private fun buildCity() {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        var base: Short = 0

        fun face(corners: FloatArray, u0: Float, scroll: Float, shade: Float, tint: Float, vLen: Float) {
            val uv = floatArrayOf(u0, 0f, u0 + 0.28f, 0f, u0 + 0.28f, vLen, u0, vLen)
            for (i in 0..3) {
                verts.add(corners[i * 3])
                verts.add(corners[i * 3 + 1])
                verts.add(corners[i * 3 + 2])
                verts.add(uv[i * 2])
                verts.add(uv[i * 2 + 1])
                verts.add(scroll)
                verts.add(shade)
                verts.add(tint)
            }
            for (i in intArrayOf(0, 1, 2, 0, 2, 3)) idx.add((base + i).toShort())
            base = (base + 4).toShort()
        }

        for (x in 0 until cols) {
            for (z in 0 until rows) {
                if (laneIsClear(x)) continue
                if (rng.nextFloat() > density) continue

                val w = cell * (0.45f + rng.nextFloat() * 0.35f)
                val d = cell * (0.45f + rng.nextFloat() * 0.35f)
                val h = if (rng.nextFloat() < 0.07f)
                    cell * (2.2f + rng.nextFloat() * 1.8f)
                else
                    cell * (0.35f + rng.nextFloat() * 1.7f)
                val px = x * cell + cell / 2f
                val pz = z * cell + cell / 2f
                val scroll = scrollSpeed * (0.6f + rng.nextFloat() * 0.9f)
                val tint = 0.55f + rng.nextFloat() * 0.45f
                // each face samples a slice of one half of the glyph atlas
                // (left = original texture_112, right = texture_128)
                val half = if (rng.nextBoolean()) 0f else 0.5f
                val u = half + rng.nextFloat() * 0.2f
                val vLen = h / cell * 0.6f

                val x0 = px - w / 2f; val x1 = px + w / 2f
                val z0 = pz - d / 2f; val z1 = pz + d / 2f

                face(floatArrayOf(x0, 0f, z1, x1, 0f, z1, x1, h, z1, x0, h, z1), u, scroll, 0.85f, tint, vLen) // front
                face(floatArrayOf(x1, 0f, z0, x0, 0f, z0, x0, h, z0, x1, h, z0), u, scroll, 0.7f, tint, vLen)  // back
                face(floatArrayOf(x0, 0f, z0, x0, 0f, z1, x0, h, z1, x0, h, z0), u, scroll, 0.78f, tint, vLen) // left
                face(floatArrayOf(x1, 0f, z1, x1, 0f, z0, x1, h, z0, x1, h, z1), u, scroll, 0.78f, tint, vLen) // right
                face(floatArrayOf(x0, h, z1, x1, h, z1, x1, h, z0, x0, h, z0), 0f, 0f, -1f, tint, 1f)          // top
            }
        }

        cityVerts = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
            .apply { verts.forEach { put(it) }; position(0) }
        indexCount = idx.size
        cityIdx = ByteBuffer.allocateDirect(idx.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer()
            .apply { idx.forEach { put(it) }; position(0) }

        // floor quad, tiled; param = (0 scroll, -2 floor code, 0)
        val fw = cols * cell
        val fl = depth
        floorVerts = ByteBuffer.allocateDirect(6 * 8 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                val uRep = cols / 4f
                val vRep = rows / 4f
                fun v(x: Float, y: Float, z: Float, uu: Float, vv: Float) {
                    put(x); put(y); put(z); put(uu); put(vv); put(0f); put(-2f); put(0f)
                }
                v(0f, 0f, 0f, 0f, 0f); v(fw, 0f, 0f, uRep, 0f); v(fw, 0f, fl, uRep, vRep)
                v(0f, 0f, 0f, 0f, 0f); v(fw, 0f, fl, uRep, vRep); v(0f, 0f, fl, 0f, vRep)
                position(0)
            }

        pulseVerts = ByteBuffer.allocateDirect(pulseCount * 6 * 4 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        rng.setSeed(1995)
        pulses = Array(pulseCount) { Pulse() }
    }

    // -------------------------------------------------------------- shaders

    private val cityVert = """
        uniform mat4 uVP;
        uniform vec3 uCam;
        uniform float uTime;
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute vec3 aParam;
        varying vec2 vUV;
        varying vec3 vParam;
        varying vec3 vTint;
        varying float vFog;
        void main() {
            gl_Position = uVP * vec4(aPos, 1.0);
            vUV = vec2(aUV.x, aUV.y - uTime * aParam.x);
            vParam = aParam;
            vTint = mix(vec3(0.05, 0.72, 0.82), vec3(0.25, 0.95, 1.0), aParam.z);
            float dist = aPos.z - uCam.z;
            vFog = exp(-dist * dist * 0.00045);
        }
    """.trimIndent()

    private val cityFrag = """
        precision mediump float;
        uniform sampler2D uTex;
        varying vec2 vUV;
        varying vec3 vParam;
        varying vec3 vTint;
        varying float vFog;
        void main() {
            vec4 c;
            if (vParam.y < -1.5) {          // floor: dark textured, opaque
                vec3 t = texture2D(uTex, vUV).rgb;
                c = vec4(t * 0.8 + vec3(0.004, 0.012, 0.03), 1.0);
            } else if (vParam.y < -0.5) {   // tower top: solid glow
                c = vec4(vTint * 1.1, 0.9);
            } else {                        // tower sides: scrolling glyph glow
                vec4 tex = texture2D(uTex, vec2(fract(vUV.x), fract(vUV.y)));
                float lum = dot(tex.rgb, vec3(0.3, 0.6, 0.1));
                c = vec4(vTint * (0.45 + lum * 1.4) * vParam.y + tex.rgb * 0.7,
                         0.60 + lum * 0.35);
            }
            c.rgb = mix(vec3(0.012, 0.03, 0.07), c.rgb, clamp(vFog, 0.0, 1.0));
            gl_FragColor = c;
        }
    """.trimIndent()

    private val pulseVert = """
        uniform mat4 uVP;
        attribute vec3 aPos;
        attribute float aGlow;
        varying float vGlow;
        void main() {
            vGlow = aGlow;
            gl_Position = uVP * vec4(aPos, 1.0);
        }
    """.trimIndent()

    private val pulseFrag = """
        precision mediump float;
        varying float vGlow;
        void main() {
            gl_FragColor = vec4(0.15, 0.9, 1.0, vGlow);
        }
    """.trimIndent()

    // ------------------------------------------------------------ renderer

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        buildCity()
        cityProgram = GlUtils.linkProgram(cityVert, cityFrag)
        pulseProgram = GlUtils.linkProgram(pulseVert, pulseFrag)
        // authentic textures extracted from the original 2005 .scr (see original/),
        // with procedural fallbacks if the assets are missing
        glyphTex = GlUtils.loadTexture(loadGlyphAtlas(), tile = false)
        floorTex = GlUtils.loadTexture(loadFloor())

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        Matrix.perspectiveM(proj, 0, 62f, width.toFloat() / height, 0.5f, depth * 1.2f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        var dt = (now - lastNanos) / 1e9f
        lastNanos = now
        if (dt > 0.1f) dt = 0.1f
        time += dt

        if (!laneInit) { laneInit = true; laneX = laneCenter(14); laneTarget = laneX }
        camZ += speed * dt
        if (camZ > depth * 4) camZ -= depth * 4

        laneX += (laneTarget - laneX) * dt * 0.6f
        if (time > nextLaneShift) {
            nextLaneShift = time + 6f + rng.nextFloat() * 8f
            laneTarget = laneCenter(randomLane())
        }

        val camY = cell * 1.6f
        Matrix.setLookAtM(
            view, 0,
            laneX, camY, camZ,
            laneX + (laneTarget - laneX) * 0.4f, camY - cell * 0.55f, camZ + cell * 4f,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        GLES20.glClearColor(0.012f, 0.03f, 0.07f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        for (p in pulses) p.update(dt)

        drawFloor()
        drawCity()
        drawPulses()
    }

    /** 512×256 atlas: original texture_112 on the left, texture_128 on the right. */
    private fun loadGlyphAtlas(): Bitmap {
        val ctx = context ?: return TextureFactory.makeGlyphStrip()
        return try {
            val left = BitmapFactory.decodeStream(ctx.assets.open("texture_112.png"))
            val right = BitmapFactory.decodeStream(ctx.assets.open("texture_128.png"))
            Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888).also { atlas ->
                Canvas(atlas).apply {
                    drawBitmap(left, 0f, 0f, null)
                    drawBitmap(right, 256f, 0f, null)
                }
            }
        } catch (e: Exception) {
            TextureFactory.makeGlyphStrip()
        }
    }

    private fun loadFloor(): Bitmap {
        val ctx = context ?: return TextureFactory.makeFloor()
        return try {
            BitmapFactory.decodeStream(ctx.assets.open("texture_114.png"))
        } catch (e: Exception) {
            TextureFactory.makeFloor()
        }
    }

    private fun bindCityAttribs(buffer: FloatBuffer) {
        val stride = 8 * 4
        val aPos = GLES20.glGetAttribLocation(cityProgram, "aPos")
        val aUV = GLES20.glGetAttribLocation(cityProgram, "aUV")
        val aParam = GLES20.glGetAttribLocation(cityProgram, "aParam")
        buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aPos)
        buffer.position(3)
        GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aUV)
        buffer.position(5)
        GLES20.glVertexAttribPointer(aParam, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aParam)
    }

    private fun drawFloor() {
        GLES20.glUseProgram(cityProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cityProgram, "uVP"), 1, false, vp, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uCam"), laneX, 0f, camZ)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uTime"), 0f)
        GLES20.glDepthMask(true)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, floorTex)
        bindCityAttribs(floorVerts)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private fun drawCity() {
        GLES20.glUseProgram(cityProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cityProgram, "uVP"), 1, false, vp, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uCam"), laneX, 0f, camZ)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uTime"), time)
        GLES20.glDepthMask(false)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, glyphTex)
        bindCityAttribs(cityVerts)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, cityIdx)
        GLES20.glDepthMask(true)
    }

    private fun drawPulses() {
        pulseVerts.clear()
        for (p in pulses) {
            val cx = laneCenter(p.lane)
            val hw = cell * 0.12f
            val glow = 0.35f
            // quad strip: (x-hw, y, z) (x+hw, y, z) (x-hw, y, z+len) / (x+hw...)
            fun v(x: Float, z: Float) {
                pulseVerts.put(x); pulseVerts.put(0.03f); pulseVerts.put(z); pulseVerts.put(glow)
            }
            v(cx - hw, p.z); v(cx + hw, p.z); v(cx - hw, p.z + p.len)
            v(cx + hw, p.z); v(cx + hw, p.z + p.len); v(cx - hw, p.z + p.len)
        }
        pulseVerts.position(0)

        GLES20.glUseProgram(pulseProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pulseProgram, "uVP"), 1, false, vp, 0)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        val aPos = GLES20.glGetAttribLocation(pulseProgram, "aPos")
        val aGlow = GLES20.glGetAttribLocation(pulseProgram, "aGlow")
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 16, pulseVerts)
        GLES20.glEnableVertexAttribArray(aPos)
        pulseVerts.position(3)
        GLES20.glVertexAttribPointer(aGlow, 1, GLES20.GL_FLOAT, false, 16, pulseVerts)
        GLES20.glEnableVertexAttribArray(aGlow)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, pulseCount * 6)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }
}
