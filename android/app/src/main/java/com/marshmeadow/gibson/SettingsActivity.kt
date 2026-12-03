package com.marshmeadow.gibson

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

/**
 * Settings for the screensaver — dark neon UI matching the Gibson look.
 * Framework widgets only so it stays D-pad friendly on Android TV and has
 * zero dependencies.
 */
class SettingsActivity : Activity() {

    private val prefs by lazy { GibsonSettings.prefs(this) }
    private val accent = 0xFF59F3FF.toInt()
    private val accentDim = 0xFF2E7A8C.toInt()
    private val textHi = 0xFFD8FAFF.toInt()
    private val textLo = 0xFF7FB3C4.toInt()
    private val dp get() = resources.displayMetrics.density

    private fun Int.d() = (this * dp).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(0xFF02070B.toInt())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(header())

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.d(), 8.d(), 20.d(), 24.d())
        }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        list.addView(card(
            section("FLIGHT"),
            slider("Fly speed", 2, 25, GibsonSettings.speed(this).toInt(), "x") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_SPEED, v.toFloat()).apply()
            },
            toggleRow(getString(R.string.settings_survey), GibsonSettings.survey(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_SURVEY, c).apply()
            },
        ))

        list.addView(card(
            section("CITY"),
            slider("Tower density", 20, 90, (GibsonSettings.density(this) * 100).toInt(), "%") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_DENSITY, v / 100f).apply()
            },
            slider("Code scroll speed", 5, 100, (GibsonSettings.scrollSpeed(this) * 100).toInt(), "%") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_SCROLL, v / 100f).apply()
            },
            slider("Number of pulses", 0, 40, GibsonSettings.pulseCount(this), "") { v ->
                prefs.edit().putInt(GibsonSettings.KEY_PULSES, v).apply()
            },
        ))

        list.addView(card(
            section("APPEARANCE"),
            themeRow(),
        ))

        setContentView(root)
    }

    private fun header(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20.d(), 14.d(), 20.d(), 14.d())
            setBackgroundResource(R.drawable.header_bar)
        }
        bar.addView(TextView(this).apply {
            text = "◀"
            setTextColor(accent)
            textSize = 18f
            setPadding(0, 0, 20.d(), 0)
            setOnClickListener { finish() }
        })
        bar.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@SettingsActivity).apply {
                text = "GIBSON"
                setTextColor(textHi)
                textSize = 20f
                letterSpacing = 0.3f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@SettingsActivity).apply {
                text = "screensaver settings"
                setTextColor(accentDim)
                textSize = 12f
                letterSpacing = 0.15f
            })
        })
        return bar
    }

    private fun section(name: String) = TextView(this).apply {
        text = name
        setTextColor(accent)
        textSize = 12f
        letterSpacing = 0.35f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setPadding(2.d(), 14.d(), 0, 6.d())
    }

    private fun card(vararg children: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.card_bg)
        setPadding(18.d(), 4.d(), 18.d(), 14.d())
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = 14.d()
        }
        children.forEach { addView(it) }
    }

    private fun slider(
        name: String, min: Int, max: Int, current: Int, unit: String,
        onChange: (Int) -> Unit,
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val value = TextView(context).apply {
            setTextColor(accent)
            textSize = 13f
        }
        val label = TextView(context).apply {
            text = name
            setTextColor(textHi)
            textSize = 15f
        }
        fun fmt(v: Int) = if (unit == "x") "${v}x" else if (unit == "%") "$v%" else "$v"
        value.text = fmt(current)

        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(label, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(value)
            setPadding(0, 12.d(), 0, 0)
        }
        val bar = SeekBar(context).apply {
            this.max = max - min
            progress = current - min
            progressDrawable = context.getDrawable(R.drawable.sb_progress)
            thumb = context.getDrawable(R.drawable.sb_thumb)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 36.d())
            splitTrack = false
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, user: Boolean) {
                    val v = p + min
                    value.text = fmt(v)
                    if (user) onChange(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        addView(top); addView(bar)
    }

    private fun toggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 12.d(), 0, 4.d())
            addView(TextView(context).apply {
                text = label
                setTextColor(textHi)
                textSize = 15f
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(Switch(context).apply {
                isChecked = checked
                trackDrawable = context.getDrawable(R.drawable.switch_track)
                thumbDrawable = context.getDrawable(R.drawable.switch_thumb)
                setOnCheckedChangeListener { _, c -> onChange(c) }
            })
        }

    private fun themeRow(): View {
        val selected = prefs.getInt(GibsonSettings.KEY_THEME, 0)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12.d(), 0, 8.d())
        }
        val name = TextView(this).apply {
            setTextColor(accent)
            textSize = 14f
            text = GibsonSettings.THEMES[selected].name
        }
        val dots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10.d(), 0, 0)
        }
        val swatches = ArrayList<FrameLayout>()
        GibsonSettings.THEMES.forEachIndexed { i, t ->
            swatches.add(FrameLayout(this).apply {
                val disc = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    colors = intArrayOf(rgb(t.sideHi), rgb(t.sideLo))
                    orientation = GradientDrawable.Orientation.TOP_BOTTOM
                    setStroke(1.d(), 0x55000000)
                }
                background = disc
                if (i == selected) foreground = context.getDrawable(R.drawable.swatch_ring)
                layoutParams = LinearLayout.LayoutParams(42.d(), 42.d()).apply {
                    marginEnd = 16.d()
                }
                setOnClickListener {
                    prefs.edit().putInt(GibsonSettings.KEY_THEME, i).apply()
                    name.text = t.name
                    swatches.forEachIndexed { j, s -> s.foreground = if (j == i) context.getDrawable(R.drawable.swatch_ring) else null }
                }
            })
        }
        swatches.forEach { dots.addView(it) }
        row.addView(name); row.addView(dots)
        return row
    }

    private fun rgb(c: FloatArray) = Color.rgb(
        (c[0] * 255).toInt().coerceIn(0, 255),
        (c[1] * 255).toInt().coerceIn(0, 255),
        (c[2] * 255).toInt().coerceIn(0, 255),
    )
}
