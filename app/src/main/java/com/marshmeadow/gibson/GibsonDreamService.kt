package com.marshmeadow.gibson

import android.opengl.GLSurfaceView
import android.service.dreams.DreamService
import com.marshmeadow.gibson.gl.GibsonRenderer

/**
 * Daydream screensaver — the same mechanism Android TV uses for its
 * "Screen saver" setting, so this single service covers phones, tablets,
 * and Android TV.
 */
class GibsonDreamService : DreamService() {

    private lateinit var glView: GLSurfaceView

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(GibsonRenderer(context))
            setOnClickListener { finish() }
        }
        setContentView(glView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        glView.onResume()
    }

    override fun onDreamingStopped() {
        glView.onPause()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        glView.onPause()
        super.onDetachedFromWindow()
    }
}
