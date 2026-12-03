package com.marshmeadow.gibson

import android.content.Context
import android.content.SharedPreferences

/**
 * Shared, user-tunable settings for all three hosts (activity, daydream,
 * live wallpaper). Mirrored from the original .scr's settings dialog
 * (Reflections / Show FPS / Number of Pulses) where practical.
 */
object GibsonSettings {

    const val PREFS = "gibson_settings"

    const val KEY_SPEED = "fly_speed"            // 2..25, default 9
    const val KEY_DENSITY = "tower_density"      // 0.2..0.9, default 0.62
    const val KEY_SCROLL = "scroll_speed"        // 0.05..1.0, default 0.35
    const val KEY_PULSES = "pulse_count"         // 0..40, default 18
    const val KEY_SURVEY = "survey_camera"       // rise & survey the skyline
    const val KEY_THEME = "theme"                // palette index
    const val KEY_BRIGHTNESS = "brightness"      // 0.5..2.0, default 1.0
    const val KEY_FPS = "fps_limit"              // 0=display rate, 30, 60
    const val KEY_SHOWFPS = "show_fps"           // FPS overlay (the original had this)
    const val KEY_STRAIGHT = "straight_flight"   // no lane drifting
    const val KEY_ORIENTATION = "orientation"    // 0 system, 1 portrait, 2 landscape
    const val KEY_QUALITY = "quality"            // 0 custom, 1 low, 2 medium, 3 high, 4 ultra
    const val KEY_SCALE = "render_scale"         // 0.5..1.0
    const val KEY_AA = "msaa"                    // 0, 2, 4 samples
    const val KEY_FOG = "fog"                    // distance fog on/off
    const val KEY_FREEROAM = "free_roam"         // manual flight mode
    const val KEY_SECRET = "secret_theme"        // PH4NT0M swatch unlocked

    val THEMES = arrayOf(
        // name, sideLo, sideHi, floorTint, pulseColor
        Theme("Classic Cyan",
            floatArrayOf(0.05f, 0.72f, 0.82f), floatArrayOf(0.25f, 0.95f, 1.0f),
            floatArrayOf(1.0f, 1.0f, 1.0f),    floatArrayOf(0.15f, 0.9f, 1.0f)),
        Theme("Matrix Green",
            floatArrayOf(0.05f, 0.55f, 0.15f), floatArrayOf(0.35f, 1.0f, 0.45f),
            floatArrayOf(0.7f, 1.0f, 0.7f),    floatArrayOf(0.3f, 1.0f, 0.5f)),
        Theme("Amber Terminal",
            floatArrayOf(0.8f, 0.45f, 0.08f),  floatArrayOf(1.0f, 0.8f, 0.3f),
            floatArrayOf(1.0f, 0.85f, 0.6f),   floatArrayOf(1.0f, 0.75f, 0.25f)),
        Theme("Da Vinci Magenta",
            floatArrayOf(0.65f, 0.15f, 0.5f),  floatArrayOf(1.0f, 0.4f, 0.8f),
            floatArrayOf(0.9f, 0.7f, 1.0f),    floatArrayOf(1.0f, 0.35f, 0.8f)),
        Theme("Ice White",
            floatArrayOf(0.5f, 0.6f, 0.72f),   floatArrayOf(0.9f, 0.97f, 1.0f),
            floatArrayOf(0.8f, 0.9f, 1.0f),    floatArrayOf(0.7f, 0.9f, 1.0f)),
        // hidden theme — unlocked by tapping the version number 7 times
        Theme("PH4NT0M",
            floatArrayOf(0.3f, 0.06f, 0.5f),   floatArrayOf(0.75f, 0.4f, 1.0f),
            floatArrayOf(0.55f, 0.45f, 0.85f), floatArrayOf(0.85f, 0.55f, 1.0f)),
    )

    class Theme(
        val name: String,
        val sideLo: FloatArray,
        val sideHi: FloatArray,
        val floorTint: FloatArray,
        val pulseColor: FloatArray,
    )

    fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun speed(ctx: Context) = prefs(ctx).getFloat(KEY_SPEED, 9f).coerceIn(2f, 25f)
    fun density(ctx: Context) = prefs(ctx).getFloat(KEY_DENSITY, 0.62f).coerceIn(0.2f, 0.9f)
    fun scrollSpeed(ctx: Context) = prefs(ctx).getFloat(KEY_SCROLL, 0.35f).coerceIn(0.05f, 1f)
    fun pulseCount(ctx: Context) = prefs(ctx).getInt(KEY_PULSES, 18).coerceIn(0, 40)
    fun survey(ctx: Context) = prefs(ctx).getBoolean(KEY_SURVEY, true)
    fun theme(ctx: Context) = THEMES[prefs(ctx).getInt(KEY_THEME, 0).coerceIn(0, THEMES.size - 1)]
    fun brightness(ctx: Context) = prefs(ctx).getFloat(KEY_BRIGHTNESS, 1f).coerceIn(0.5f, 2f)
    fun fpsLimit(ctx: Context) = prefs(ctx).getInt(KEY_FPS, 0).let { if (it in intArrayOf(0, 30, 45, 60, 90, 120)) it else 0 }
    fun showFps(ctx: Context) = prefs(ctx).getBoolean(KEY_SHOWFPS, false)
    fun straight(ctx: Context) = prefs(ctx).getBoolean(KEY_STRAIGHT, false)
    fun orientation(ctx: Context) = prefs(ctx).getInt(KEY_ORIENTATION, 0).coerceIn(0, 2)
    fun quality(ctx: Context) = prefs(ctx).getInt(KEY_QUALITY, 0).coerceIn(0, 4)
    fun renderScale(ctx: Context) = prefs(ctx).getFloat(KEY_SCALE, 1f).coerceIn(0.5f, 1f)
    fun msaa(ctx: Context) = prefs(ctx).getInt(KEY_AA, 0).let { if (it in intArrayOf(0, 2, 4)) it else 0 }
    fun fog(ctx: Context) = prefs(ctx).getBoolean(KEY_FOG, true)
    fun freeRoam(ctx: Context) = prefs(ctx).getBoolean(KEY_FREEROAM, false)
    fun secretUnlocked(ctx: Context) = prefs(ctx).getBoolean(KEY_SECRET, false)
    fun visibleThemes(ctx: Context) =
        if (secretUnlocked(ctx)) THEMES else THEMES.copyOfRange(0, THEMES.size - 1)

    fun reset(ctx: Context) = prefs(ctx).edit().clear().apply()

    /** Apply a quality preset — writes the underlying knobs, marks custom if 0. */
    fun applyQuality(ctx: Context, q: Int) {
        val (d, p, s, a) = when (q) {
            1 -> Quad(0.35f, 10, 0.75f, 0)   // Low
            2 -> Quad(0.55f, 16, 0.85f, 2)   // Medium
            3 -> Quad(0.62f, 18, 1.0f, 2)    // High (recommended)
            4 -> Quad(0.85f, 30, 1.0f, 4)    // Ultra
            else -> return
        }
        prefs(ctx).edit()
            .putInt(KEY_QUALITY, q)
            .putFloat(KEY_DENSITY, d)
            .putInt(KEY_PULSES, p)
            .putFloat(KEY_SCALE, s)
            .putInt(KEY_AA, a)
            .apply()
    }

    private data class Quad(val d: Float, val p: Int, val s: Float, val a: Int)
}
