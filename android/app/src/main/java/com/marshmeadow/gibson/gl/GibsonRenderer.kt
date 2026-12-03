package com.marshmeadow.gibson.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.marshmeadow.gibson.GibsonSettings
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.Random
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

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

    // touch look-around: drag offsets eased each frame toward lookTarget
    @Volatile var lookTargetX = 0f
    @Volatile var lookTargetY = 0f
    private var lookX = 0f
    private var lookY = 0f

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

    // skyline survey: periodically rise above the towers and look out, like
    // the original's flyover moments
    private var surveyPhase = -1f          // <0 = cruising, 0..1 = survey cycle
    private var nextSurveyAt = 20f

    private var theme = GibsonSettings.THEMES[0]
    private var activePulses = 18
    private var surveyEnabled = true
    private var lastSettingsRead = -10f
    private var needsRebuild = false
    private var brightness = 1f
    private var fpsLimit = 0
    private var straightFlight = false
    private var fogDensity = 0.00018f
    private var freeRoam = false
    private var roamY = 0f                 // altitude in free-roam mode

    // FPS reporting for the Show FPS overlay
    var onFps: ((Int) -> Unit)? = null
    private var fpsFrames = 0
    private var fpsWindowStart = 0L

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

    private val maxPulses = 40
    private lateinit var pulses: Array<Pulse>

    private fun laneCenter(c: Int) = c * cell + cell / 2f

    private fun laneIsClear(c: Int) = c % 4 == 2

    // inner lanes only (columns 10,14,18,22) so the camera never sees the city edge
    private fun randomLane() = 10 + 4 * rng.nextInt(4)

    private fun smooth(t: Float) = (t * t * (3f - 2f * t)).coerceIn(0f, 1f)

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

        // floor quad — filled per-frame in drawFloor() so it follows the camera
        floorVerts = ByteBuffer.allocateDirect(6 * 8 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        pulseVerts = ByteBuffer.allocateDirect(maxPulses * 6 * 4 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        rng.setSeed(1995)
        pulses = Array(maxPulses) { Pulse() }
    }

    private fun readSettings() {
        val ctx = context ?: return
        speed = GibsonSettings.speed(ctx)
        val d = GibsonSettings.density(ctx)
        if (abs(d - density) > 0.001f) { density = d; needsRebuild = true }
        scrollSpeed = GibsonSettings.scrollSpeed(ctx)
        activePulses = GibsonSettings.pulseCount(ctx)
        surveyEnabled = GibsonSettings.survey(ctx)
        brightness = GibsonSettings.brightness(ctx)
        fpsLimit = GibsonSettings.fpsLimit(ctx)
        straightFlight = GibsonSettings.straight(ctx)
        fogDensity = if (GibsonSettings.fog(ctx)) 0.00018f else 0f
        freeRoam = GibsonSettings.freeRoam(ctx)
        theme = GibsonSettings.theme(ctx)
        lastSettingsRead = time
    }

    // -------------------------------------------------------------- shaders

    private val cityVert = """
        uniform mat4 uVP;
        uniform vec3 uCam;
        uniform float uTime;
        uniform float uDepth;
        uniform float uFog;
        uniform vec3 uTintLo;
        uniform vec3 uTintHi;
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute vec3 aParam;
        varying vec2 vUV;
        varying vec3 vParam;
        varying vec3 vTint;
        varying float vFog;
        void main() {
            vec3 p = aPos;
            // endless city: tower vertices wrap into the window ahead of the
            // camera; the floor (param.y == -2) is repositioned on the CPU
            if (aParam.y > -1.5) p.z = uCam.z + mod(aPos.z - uCam.z, uDepth);
            gl_Position = uVP * vec4(p, 1.0);
            // scroll offset wraps at 1.0 — identical output (faces sample
            // with fract()) but keeps mediump UVs small so they don't
            // jitter as uTime grows
            vUV = vec2(aUV.x, aUV.y - mod(uTime * aParam.x, 1.0));
            vParam = aParam;
            vTint = mix(uTintLo, uTintHi, aParam.z);
            float dist = p.z - uCam.z;
            vFog = exp(-dist * dist * uFog);
        }
    """.trimIndent()

    private fun cityFrag(derivatives: Boolean): String {
        // heavily-minified grazing faces smear glyph rows into streaks —
        // fade detail out so they read as clean glass instead of rows.
        // needs OES_standard_derivatives; fallback below assumes full detail.
        val minif = if (derivatives) "max(fwidth(vUV.x), fwidth(vUV.y))" else "0.0"
        return (if (derivatives) "#extension GL_OES_standard_derivatives : enable\n" else "") + """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uFloor;
        uniform float uBright;
        varying vec2 vUV;
        varying vec3 vParam;
        varying vec3 vTint;
        varying float vFog;
        void main() {
            vec4 c;
            if (vParam.y < -1.5) {          // floor: dark textured, opaque
                vec3 t = texture2D(uTex, vUV).rgb;
                c = vec4(t * 0.8 * uFloor + vec3(0.004, 0.012, 0.03), 1.0);
            } else if (vParam.y < -0.5) {   // tower top: dark, faint texture
                vec3 tt = texture2D(uTex, vec2(fract(vUV.x), fract(vUV.y))).rgb;
                c = vec4(vTint * (0.22 + dot(tt, vec3(0.4)) * 0.5), 0.92);
            } else {                        // tower sides: scrolling glyph glow
                vec2 suv = vec2(fract(vUV.x), fract(vUV.y));
                vec4 tex = texture2D(uTex, suv);
                float minif = $minif;
                float detail = clamp(1.0 - (minif - 0.015) * 22.0, 0.0, 1.0);
                float lum = dot(tex.rgb, vec3(0.3, 0.6, 0.1));
                lum = mix(0.35, lum, detail);
                vec3 texc = mix(tex.rgb * 0.4, tex.rgb, detail);
                c = vec4(vTint * (0.42 + lum * 1.9) * vParam.y + texc * 1.0,
                         0.72 + lum * 0.26);
            }
            c.rgb = mix(vec3(0.012, 0.03, 0.07), c.rgb, clamp(vFog, 0.0, 1.0));
            c.rgb *= uBright;
            gl_FragColor = c;
        }
    """.trimIndent()
    }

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
        uniform vec3 uPulse;
        uniform float uBright;
        varying float vGlow;
        void main() {
            gl_FragColor = vec4(uPulse * uBright, vGlow);
        }
    """.trimIndent()

    // ------------------------------------------------------------ renderer

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        buildCity()
        cityProgram = try {
            GlUtils.linkProgram(cityVert, cityFrag(true))
        } catch (e: RuntimeException) {
            GlUtils.linkProgram(cityVert, cityFrag(false)) // no derivative ext
        }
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
        if (time - lastSettingsRead > 1f) readSettings()
        if (needsRebuild) { needsRebuild = false; buildCity() }

        if (!laneInit) { laneInit = true; laneX = laneCenter(14); laneTarget = laneX }

        val s: Float
        if (freeRoam) {
            if (camZ > depth * 4) camZ -= depth * 4
            if (camZ < 0) camZ += depth * 4
            s = 0f
        } else {
        camZ += speed * dt
        if (camZ > depth * 4) camZ -= depth * 4

        if (!straightFlight) laneX += (laneTarget - laneX) * dt * 0.6f
        if (!straightFlight && time > nextLaneShift) {
            nextLaneShift = time + 6f + rng.nextFloat() * 8f
            laneTarget = laneCenter(randomLane())
        }

        // skyline survey cycle: rise, hold, descend (~11s) like the original's
        // periodic flyover-and-look-out moment
        if (surveyEnabled && time > nextSurveyAt) {
            surveyPhase = 0f
            nextSurveyAt = time + 30f + rng.nextFloat() * 20f
        }
        if (surveyPhase >= 0f) {
            surveyPhase += dt / 11f
            if (surveyPhase >= 1f) surveyPhase = -1f
        }
        s = when {
            surveyPhase < 0f -> 0f
            surveyPhase < 0.27f -> smooth(surveyPhase / 0.27f)
            surveyPhase > 0.73f -> smooth((1f - surveyPhase) / 0.27f)
            else -> 1f
        }
        }

        lookX += (lookTargetX - lookX) * min(1f, dt * 5f)
        lookY += (lookTargetY - lookY) * min(1f, dt * 5f)

        if (freeRoam) {
            // manual flight: lookX/lookY become persistent yaw/pitch (radians);
            // the camera keeps flying along wherever you point it
            if (roamY <= 0f) roamY = cell * 1.6f
            val yaw = lookX
            val pitch = lookY
            val cp = cos(pitch)
            camZ += speed * cos(yaw) * cp * dt
            laneX += speed * sin(yaw) * cp * dt
            roamY = (roamY + speed * sin(pitch) * dt).coerceIn(cell * 0.9f, cell * 10f)
            Matrix.setLookAtM(
                view, 0,
                laneX, roamY, camZ,
                laneX + sin(yaw) * cp * cell * 8f,
                roamY + sin(pitch) * cell * 8f,
                camZ + cos(yaw) * cp * cell * 8f,
                0f, 1f, 0f,
            )
        } else {
        val camY = cell * (1.6f + 6.4f * s)
        Matrix.setLookAtM(
            view, 0,
            laneX, camY, camZ,
            laneX + (laneTarget - laneX) * 0.4f + lookX * cell * 6f,
            camY - cell * (0.55f + 0.65f * s) + lookY * cell * 4f,
            camZ + cell * (4f + 14f * s),
            0f, 1f, 0f,
        )
        }
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        GLES20.glClearColor(0.012f, 0.03f, 0.07f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        for (p in pulses) p.update(dt)

        drawFloor()
        drawCity()
        drawPulses()

        // FPS counting (for the Show FPS overlay) + optional frame cap
        fpsFrames++
        if (fpsWindowStart == 0L) fpsWindowStart = now
        if (now - fpsWindowStart >= 1_000_000_000L) {
            onFps?.invoke((fpsFrames * 1e9f / (now - fpsWindowStart)).toInt())
            fpsFrames = 0
            fpsWindowStart = now
        }
        if (fpsLimit > 0) {
            val spent = (System.nanoTime() - now) / 1e6f
            val sleepMs = (1000f / fpsLimit - spent).toLong()
            if (sleepMs > 1) Thread.sleep(sleepMs)
        }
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
        // quad follows the camera; v-coords are world-anchored so the texture
        // doesn't slide
        val fw = cols * cell
        val z0 = camZ - cell * 4f
        val z1 = camZ + depth
        val uRep = cols / 4f
        val v0 = z0 / (cell * 4f)
        val v1 = z1 / (cell * 4f)
        floorVerts.clear()
        fun fv(x: Float, z: Float, u: Float, v: Float) {
            floorVerts.put(x); floorVerts.put(0f); floorVerts.put(z)
            floorVerts.put(u); floorVerts.put(v); floorVerts.put(0f); floorVerts.put(-2f); floorVerts.put(0f)
        }
        fv(0f, z0, 0f, v0); fv(fw, z0, uRep, v0); fv(fw, z1, uRep, v1)
        fv(0f, z0, 0f, v0); fv(fw, z1, uRep, v1); fv(0f, z1, 0f, v1)
        floorVerts.position(0)

        GLES20.glUseProgram(cityProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cityProgram, "uVP"), 1, false, vp, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uCam"), laneX, 0f, camZ)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uTime"), 0f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uDepth"), depth)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uFog"), fogDensity)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uTintLo"), theme.sideLo[0], theme.sideLo[1], theme.sideLo[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uTintHi"), theme.sideHi[0], theme.sideHi[1], theme.sideHi[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uFloor"), theme.floorTint[0], theme.floorTint[1], theme.floorTint[2])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uBright"), brightness)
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
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uDepth"), depth)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uFog"), fogDensity)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uTintLo"), theme.sideLo[0], theme.sideLo[1], theme.sideLo[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uTintHi"), theme.sideHi[0], theme.sideHi[1], theme.sideHi[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(cityProgram, "uFloor"), theme.floorTint[0], theme.floorTint[1], theme.floorTint[2])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cityProgram, "uBright"), brightness)
        GLES20.glDepthMask(false)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, glyphTex)
        // cull far-side faces: see through a tower's front face to the
        // towers behind it, not into its unlit interior
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        bindCityAttribs(cityVerts)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, cityIdx)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun drawPulses() {
        pulseVerts.clear()
        for (p in pulses.take(activePulses)) {
            val cx = laneCenter(p.lane)
            val hw = cell * 0.12f
            // head bright, tail soft, and fade near/behind the camera so
            // close pulses don't read as hard slabs
            fun v(x: Float, z: Float, edge: Float) {
                val dz = z - camZ
                val fade = (dz / (cell * 3f)).coerceIn(0f, 1f) *
                    (1f - (dz / depth).coerceIn(0f, 1f) * 0.5f)
                pulseVerts.put(x); pulseVerts.put(0.07f); pulseVerts.put(z)
                pulseVerts.put(0.38f * edge * fade)
            }
            v(cx - hw, p.z, 0.2f); v(cx + hw, p.z, 0.2f); v(cx - hw, p.z + p.len, 1f)
            v(cx + hw, p.z, 0.2f); v(cx + hw, p.z + p.len, 1f); v(cx - hw, p.z + p.len, 1f)
        }
        pulseVerts.position(0)

        GLES20.glUseProgram(pulseProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pulseProgram, "uVP"), 1, false, vp, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(pulseProgram, "uPulse"), theme.pulseColor[0], theme.pulseColor[1], theme.pulseColor[2])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pulseProgram, "uBright"), brightness)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        val aPos = GLES20.glGetAttribLocation(pulseProgram, "aPos")
        val aGlow = GLES20.glGetAttribLocation(pulseProgram, "aGlow")
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 16, pulseVerts)
        GLES20.glEnableVertexAttribArray(aPos)
        pulseVerts.position(3)
        GLES20.glVertexAttribPointer(aGlow, 1, GLES20.GL_FLOAT, false, 16, pulseVerts)
        GLES20.glEnableVertexAttribArray(aGlow)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, activePulses * 6)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }
}
