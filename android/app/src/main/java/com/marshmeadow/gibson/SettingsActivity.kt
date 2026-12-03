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
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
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
            slider("Fly speed", 2, 25, GibsonSettings.speed(this).toInt(), "x",
                "How fast the camera travels through the city") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_SPEED, v.toFloat()).apply()
            },
            toggleRow(getString(R.string.settings_survey),
                "Periodically rise above the towers — the signature move",
                GibsonSettings.survey(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_SURVEY, c).apply()
            },
            toggleRow("Straight flight",
                "Stay in one lane — no drifting between lanes",
                GibsonSettings.straight(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_STRAIGHT, c).apply()
            },
            toggleRow("Free roam",
                "Take the controls — drag steers the flight (preview app)",
                GibsonSettings.freeRoam(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_FREEROAM, c).apply()
            },
        ))

        list.addView(card(
            section("CITY"),
            slider("Tower density", 20, 90, (GibsonSettings.density(this) * 100).toInt(), "%",
                "How packed the towers are — lower for weaker GPUs") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_DENSITY, v / 100f).apply()
            },
            slider("Code scroll speed", 5, 100, (GibsonSettings.scrollSpeed(this) * 100).toInt(), "%",
                "How fast the code glyphs scroll on tower faces") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_SCROLL, v / 100f).apply()
            },
            slider("Number of pulses", 0, 40, GibsonSettings.pulseCount(this), "",
                "Data pulses streaming down the lanes") { v ->
                prefs.edit().putInt(GibsonSettings.KEY_PULSES, v).apply()
            },
        ))

        list.addView(card(
            section("DISPLAY"),
            slider("Brightness", 50, 200, (GibsonSettings.brightness(this) * 100).toInt(), "%",
                "Overall glow level of the scene") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_BRIGHTNESS, v / 100f).apply()
            },
            spinnerRow("FPS limit", "Cap frame rate to save battery",
                listOf("Unlimited", "120 fps", "90 fps", "60 fps", "45 fps", "30 fps"),
                when (GibsonSettings.fpsLimit(this)) {
                    120 -> 1; 90 -> 2; 60 -> 3; 45 -> 4; 30 -> 5; else -> 0
                }) { i ->
                val fps = intArrayOf(0, 120, 90, 60, 45, 30)[i]
                prefs.edit().putInt(GibsonSettings.KEY_FPS, fps).apply()
            },
            toggleRow("Show FPS", "Live frame rate overlay (like the original's option)",
                GibsonSettings.showFps(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_SHOWFPS, c).apply()
            },
            spinnerRow("Orientation", "Lock the preview app's orientation",
                listOf("System", "Portrait", "Landscape"), GibsonSettings.orientation(this)) { i ->
                prefs.edit().putInt(GibsonSettings.KEY_ORIENTATION, i).apply()
            },
        ))

        list.addView(card(
            section("PERFORMANCE"),
            spinnerRow("Quality preset", "Recommended: High. Low/Medium save battery, Ultra for flagships",
                listOf("Custom", "Low", "Medium", "High (recommended)", "Ultra"),
                GibsonSettings.quality(this)) { i ->
                if (i > 0) { GibsonSettings.applyQuality(this@SettingsActivity, i); recreate() }
            },
            slider("Render scale", 50, 100, (GibsonSettings.renderScale(this) * 100).toInt(), "%",
                "Internal resolution — lower saves GPU/battery") { v ->
                prefs.edit().putFloat(GibsonSettings.KEY_SCALE, v / 100f).apply()
            },
            spinnerRow("Anti-aliasing", "MSAA — smoother edges (applies on restart)",
                listOf("Off", "2x", "4x"), when (GibsonSettings.msaa(this)) { 2 -> 1; 4 -> 2; else -> 0 }) { i ->
                prefs.edit().putInt(GibsonSettings.KEY_AA, intArrayOf(0, 2, 4)[i]).apply()
            },
            toggleRow("Distance fog", "Fade the city into the horizon glow",
                GibsonSettings.fog(this)) { c ->
                prefs.edit().putBoolean(GibsonSettings.KEY_FOG, c).apply()
            },
        ))

        list.addView(card(
            section("APPEARANCE"),
            themeRow(),
        ))

        list.addView(card(
            section("ABOUT"),
            aboutRow(),
        ))

        list.addView(TextView(this).apply {
            text = "RESET TO DEFAULTS"
            setTextColor(accentDim)
            textSize = 13f
            letterSpacing = 0.25f
            gravity = Gravity.CENTER
            setPadding(0, 20.d(), 0, 20.d())
            setOnClickListener {
                GibsonSettings.reset(this@SettingsActivity)
                recreate()
            }
        })

        list.addView(TextView(this).apply {
            text = "An inspired modern recreation of the original ~2005\nGibson Screen Saver for Windows (author unknown)\n— not affiliated with the original author or the film"
            setTextColor(textLo)
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 6.d(), 0, 10.d())
        })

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
                text = "GIBSON REBORN"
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
        desc: String? = null,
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
        addView(top)
        if (desc != null) addView(TextView(context).apply {
            text = desc
            setTextColor(textLo)
            textSize = 11f
            setPadding(0, 0, 0, 2.d())
        })
        addView(bar)
    }

    private fun toggleRow(label: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 12.d(), 0, 4.d())
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = label
                    setTextColor(textHi)
                    textSize = 15f
                })
                if (desc != null) addView(TextView(context).apply {
                    text = desc
                    setTextColor(textLo)
                    textSize = 11f
                })
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(Switch(context).apply {
                isChecked = checked
                trackDrawable = context.getDrawable(R.drawable.switch_track)
                thumbDrawable = context.getDrawable(R.drawable.switch_thumb)
                setOnCheckedChangeListener { _, c -> onChange(c) }
            })
        }

    private fun spinnerRow(
        label: String, desc: String?, items: List<String>, selected: Int,
        onChange: (Int) -> Unit,
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 12.d(), 0, 4.d())
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = label
                setTextColor(textHi)
                textSize = 15f
            })
            if (desc != null) addView(TextView(context).apply {
                text = desc
                setTextColor(textLo)
                textSize = 11f
            })
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(Spinner(context).apply {
            adapter = object : ArrayAdapter<String>(
                context, android.R.layout.simple_spinner_item, items,
            ) {
                override fun getView(pos: Int, cv: View?, parent: android.view.ViewGroup): View {
                    val t = (super.getView(pos, cv, parent) as TextView)
                    t.setTextColor(accent)
                    t.textSize = 14f
                    t.setPadding(16.d(), 8.d(), 8.d(), 8.d())
                    return t
                }
                override fun getDropDownView(pos: Int, cv: View?, parent: android.view.ViewGroup): View {
                    val t = (super.getDropDownView(pos, cv, parent) as TextView)
                    t.setTextColor(textHi)
                    t.setBackgroundColor(0xFF0A1B24.toInt())
                    t.setPadding(20.d(), 14.d(), 20.d(), 14.d())
                    return t
                }
            }
            setSelection(selected)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    if (pos != selected) onChange(pos)
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })
    }

    private fun aboutRow(): View {
        val ver = packageManager.getPackageInfo(packageName, 0).versionName
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12.d(), 0, 8.d())
        }
        row.addView(TextView(this).apply {
            text = "Version $ver"
            setTextColor(textHi)
            textSize = 15f
            // easter egg: tap the version 7 times to unlock the hidden theme
            var taps = 0
            var lastTap = 0L
            setOnClickListener {
                val now = System.currentTimeMillis()
                taps = if (now - lastTap < 1200) taps + 1 else 1
                lastTap = now
                if (taps == 4) toast("keep going…")
                if (taps >= 7) {
                    taps = 0
                    if (!GibsonSettings.secretUnlocked(this@SettingsActivity)) {
                        prefs.edit().putBoolean(GibsonSettings.KEY_SECRET, true).apply()
                        prefs.edit().putInt(GibsonSettings.KEY_THEME,
                            GibsonSettings.THEMES.size - 1).apply()
                        toast("▓ HACK THE PLANET ▓\nsecret theme unlocked: PH4NT0M")
                        recreate()
                    } else {
                        toast("the gibson sees you")
                    }
                }
            }
        })
        val status = TextView(this).apply {
            setTextColor(textLo)
            textSize = 12f
            setPadding(0, 4.d(), 0, 0)
        }
        row.addView(status)
        row.addView(TextView(this).apply {
            text = "CHECK FOR UPDATES"
            setTextColor(accent)
            textSize = 13f
            letterSpacing = 0.2f
            setPadding(0, 14.d(), 0, 6.d())
            setOnClickListener {
                text = "CHECKING…"
                checkForUpdate(status) { text = "CHECK FOR UPDATES" }
            }
        })

        fun link(label: String, url: String) = TextView(this).apply {
            text = label
            setTextColor(accentDim)
            textSize = 13f
            setPadding(0, 10.d(), 0, 4.d())
            setOnClickListener {
                startActivity(android.content.Intent(
                    android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            }
        }
        row.addView(link("GitHub — MarshMeadow/GibsonScreensaver",
            "https://github.com/MarshMeadow/GibsonScreensaver"))
        row.addView(link("Releases & downloads",
            "https://github.com/MarshMeadow/GibsonScreensaver/releases"))
        row.addView(link("Report an issue",
            "https://github.com/MarshMeadow/GibsonScreensaver/issues"))
        row.addView(TextView(this).apply {
            text = "Gibson Screensaver Reborn — an inspired port of the ~2005 original (author unknown)\n" +
                "Maintained by MarshMeadow · ports for Android, Android TV, Linux & web\n" +
                "Also see: paulkiernan's Rust port · jwz's XScreenSaver \"Gibson\""
            setTextColor(textLo)
            textSize = 11f
            setPadding(0, 12.d(), 0, 4.d())
        })
        return row
    }

    private fun toast(msg: String) =
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()

    private fun checkForUpdate(status: TextView, done: () -> Unit) {
        Thread {
            try {
                val conn = java.net.URL(
                    "https://api.github.com/repos/MarshMeadow/GibsonScreensaver/releases/latest",
                ).openConnection() as java.net.HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                val json = org.json.JSONObject(conn.inputStream.bufferedReader().readText())
                conn.disconnect()
                val tag = json.getString("tag_name").removePrefix("v")
                val cur = packageManager.getPackageInfo(packageName, 0).versionName
                var apk: String? = null
                val assets = json.getJSONArray("assets")
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name").endsWith(".apk")) {
                        apk = a.getString("browser_download_url"); break
                    }
                }
                runOnUiThread {
                    done()
                    if (tag == cur) {
                        status.text = "You're on the latest version."
                        toast("v$cur is the latest release")
                    } else if (apk == null) {
                        status.text = "v$tag is out but has no APK attached."
                    } else {
                        val req = android.app.DownloadManager.Request(android.net.Uri.parse(apk))
                            .setTitle("Gibson Reborn v$tag")
                            .setDescription("Downloading update…")
                            .setMimeType("application/vnd.android.package-archive")
                            .setNotificationVisibility(
                                android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                            )
                            .setDestinationInExternalPublicDir(
                                android.os.Environment.DIRECTORY_DOWNLOADS, "gibson-v$tag.apk",
                            )
                        getSystemService(android.app.DownloadManager::class.java).enqueue(req)
                        status.text = "Downloading v$tag — open it from the notification to install."
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { done(); status.text = "Update check failed: ${e.message}" }
            }
        }.start()
    }

    private fun themeRow(): View {
        val themes = GibsonSettings.visibleThemes(this)
        val selected = prefs.getInt(GibsonSettings.KEY_THEME, 0)
            .coerceIn(0, themes.size - 1)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12.d(), 0, 8.d())
        }
        val name = TextView(this).apply {
            setTextColor(accent)
            textSize = 14f
            text = themes[selected].name
        }
        val dots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10.d(), 0, 0)
        }
        val swatches = ArrayList<FrameLayout>()
        themes.forEachIndexed { i, t ->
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
