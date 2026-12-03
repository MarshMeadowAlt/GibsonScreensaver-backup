package com.marshmeadow.gibson.gl

import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import android.opengl.GLSurfaceView

/** EGL chooser for an RGBA8888 + depth16 config, preferring MSAA when asked. */
class GlConfig(private val msaa: Int) : GLSurfaceView.EGLConfigChooser {

    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val out = arrayOfNulls<EGLConfig>(1)
        val n = IntArray(1)
        for (samples in intArrayOf(msaa, 4, 2, 0)) {
            if (samples == 0 && msaa != 0 && n[0] > 0) break
            val spec = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 0, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_STENCIL_SIZE, 0,
                EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0,
                EGL10.EGL_SAMPLES, samples,
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_NONE,
            )
            if (egl.eglChooseConfig(display, spec, out, 1, n) && n[0] > 0 && out[0] != null)
                return out[0]!!
            if (samples == 0) break
        }
        throw RuntimeException("No suitable EGL config")
    }
}
