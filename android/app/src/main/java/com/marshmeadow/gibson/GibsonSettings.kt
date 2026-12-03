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
}
