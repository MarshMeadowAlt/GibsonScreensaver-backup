package com.marshmeadow.gibson

import android.app.Activity
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.marshmeadow.gibson.gl.GibsonRenderer

/**
 * Full-screen preview of the screensaver.
 *
 * To actually use it:
 *  - Phone/tablet: Settings > Display > Screen saver (Daydream), or set it as
 *    a live wallpaper.
 *  - Android TV: Settings > Screen saver, or launch this activity from the
 *    app row.
 */
class MainActivity : Activity() {

    private lateinit var glView: GLSurfaceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(GibsonRenderer(context))
        }

        val hint = TextView(this).apply {
            text = getString(R.string.preview_hint)
            setTextColor(0xAA9FFBFF.toInt())
            textSize = 14f
            setPadding(24, 16, 24, 16)
            setBackgroundColor(0x66000000)
        }
        val root = FrameLayout(this).apply {
            addView(glView)
            addView(
                hint,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                ),
            )
        }
        setContentView(root)

        hint.animate().setStartDelay(3500).alpha(0f).setDuration(1200).start()
        root.setOnClickListener { hint.animate().cancel(); hint.alpha = 0f }
    }

    override fun onResume() = glView.onResume().also { super.onResume() }
    override fun onPause() {
        glView.onPause()
        super.onPause()
    }
}
