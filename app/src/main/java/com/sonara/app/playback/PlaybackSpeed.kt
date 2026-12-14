package com.sonara.app.playback

import android.content.Context
import kotlin.math.roundToInt

object PlaybackSpeed {
    const val MIN = 0.5f
    const val MAX = 2.0f
    const val DEFAULT = 1.0f
    val PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    private const val STEP = 0.05f
    private const val PREFS = "playback"
    private const val KEY = "speed"

    fun snap(raw: Float): Float {
        if (raw.isNaN()) return DEFAULT
        return ((raw.coerceIn(MIN, MAX) / STEP).roundToInt() * STEP).coerceIn(MIN, MAX)
    }

    fun load(context: Context): Float =
        snap(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY, DEFAULT))

    fun save(context: Context, speed: Float) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY, snap(speed)).apply()
}
