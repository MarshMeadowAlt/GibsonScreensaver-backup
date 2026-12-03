package com.marshmeadow.gibson

import android.app.Activity
import android.content.Intent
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

        val renderer = GibsonRenderer(this)
        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 0, 16, 0)
            setRenderer(renderer)
        }

        // drag to look around; camera eases back on release
        var lastX = 0f
        var lastY = 0f
        glView.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { lastX = e.x; lastY = e.y }
                android.view.MotionEvent.ACTION_MOVE -> {
                    renderer.lookTargetX = (renderer.lookTargetX - (e.x - lastX) / glView.width * 2f).coerceIn(-1f, 1f)
                    renderer.lookTargetY = (renderer.lookTargetY + (e.y - lastY) / glView.height * 2f).coerceIn(-1f, 1f)
                    lastX = e.x; lastY = e.y
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL ->
                    { renderer.lookTargetX = 0f; renderer.lookTargetY = 0f }
            }
            true
        }

        val hint = TextView(this).apply {
            text = getString(R.string.preview_hint)
            setTextColor(0xAA9FFBFF.toInt())
            textSize = 14f
            setPadding(24, 16, 24, 16)
            setBackgroundColor(0x66000000)
        }
        val settings = TextView(this).apply {
            text = getString(R.string.settings_button)
            setTextColor(0xCC9FFBFF.toInt())
            textSize = 14f
            setPadding(32, 20, 32, 20)
            setBackgroundColor(0x66000000)
            isFocusable = true
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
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
            addView(
                settings,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { setMargins(24, 24, 24, 24) },
            )
        }
        setContentView(root)

        hint.animate().setStartDelay(3500).alpha(0f).setDuration(1200).start()
        root.setOnClickListener { hint.animate().cancel(); hint.alpha = 0f }
    }

    override fun onResume() {
        super.onResume()
        glView.onResume()
    }
    override fun onPause() {
        glView.onPause()
        super.onPause()
    }
}
