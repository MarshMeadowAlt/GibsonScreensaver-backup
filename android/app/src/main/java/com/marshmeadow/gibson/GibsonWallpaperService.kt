package com.marshmeadow.gibson

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLSurfaceView
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.marshmeadow.gibson.gl.GibsonRenderer

/**
 * Live wallpaper host. A GLSurfaceView can't attach to a wallpaper surface,
 * so the engine runs its own small EGL render thread and drives the same
 * GibsonRenderer.
 */
class GibsonWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = GibsonEngine()

    inner class GibsonEngine : Engine() {

        private var renderThread: RenderThread? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            renderThread = RenderThread(holder, GibsonRenderer(this@GibsonWallpaperService)).also { it.start() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            renderThread?.resize(width, height)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            renderThread?.quit()
            renderThread = null
        }

        override fun onVisibilityChanged(visible: Boolean) {
            renderThread?.setPaused(!visible)
        }
    }

    private class RenderThread(
        private val holder: SurfaceHolder,
        private val renderer: GLSurfaceView.Renderer,
    ) : Thread("GibsonWallpaper") {

        @Volatile private var running = true
        @Volatile private var paused = false
        @Volatile private var sizeChanged = false
        private var width = 0
        private var height = 0

        fun resize(w: Int, h: Int) {
            width = w; height = h
            sizeChanged = true
        }

        fun setPaused(p: Boolean) { paused = p }
        fun quit() { running = false; interrupt() }

        override fun run() {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            EGL14.eglInitialize(display, version, 0, version, 1)

            val configs = arrayOfNulls<EGLConfig>(1)
            val num = IntArray(1)
            EGL14.eglChooseConfig(
                display,
                intArrayOf(
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_DEPTH_SIZE, 16, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_NONE,
                ), 0, configs, 0, 1, num, 0,
            )
            val context = EGL14.eglCreateContext(
                display, configs[0], EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0,
            )
            val surface = EGL14.eglCreateWindowSurface(display, configs[0], holder, intArrayOf(EGL14.EGL_NONE), 0)
            EGL14.eglMakeCurrent(display, surface, surface, context)

            renderer.onSurfaceCreated(null, null)

            while (running) {
                if (sizeChanged) {
                    sizeChanged = false
                    renderer.onSurfaceChanged(null, width, height)
                }
                if (!paused && width > 0 && height > 0) {
                    renderer.onDrawFrame(null)
                    EGL14.eglSwapBuffers(display, surface)
                } else {
                    sleep(100)
                }
            }

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
    }
}
