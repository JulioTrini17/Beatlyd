package com.beatlyd.playback

import android.content.Context
import android.media.audiofx.Equalizer
import kotlin.math.ln
import kotlin.math.roundToInt

/** Applies the saved curve to each local playback session, including the standby deck. */
class PlaybackEqualizer(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val effects = mutableMapOf<Int, Equalizer>()

    private var lastSessions = emptySet<Int>()
    private var lastSettings: Map<String, Any?> = emptyMap()

    fun update(sessionIds: Set<Int>) {
        val settings = preferences.all
        if (sessionIds == lastSessions && settings == lastSettings) return
        lastSessions = sessionIds.toSet()
        lastSettings = settings
        val valid = sessionIds.filter { it > 0 }.toSet()
        (effects.keys - valid).forEach { id -> effects.remove(id)?.release() }
        if (!preferences.getBoolean("enabled", false)) {
            effects.values.forEach { runCatching { it.enabled = false } }
            return
        }
        valid.forEach { id ->
            val effect = effects[id] ?: runCatching { Equalizer(0, id) }.getOrNull()?.also { effects[id] = it }
            if (effect != null) runCatching {
                val range = effect.bandLevelRange
                for (band in 0 until effect.numberOfBands.toInt()) {
                    val frequency = (effect.getCenterFreq(band.toShort()) / 1000f).coerceIn(FREQUENCIES.first(), FREQUENCIES.last())
                    val upper = FREQUENCIES.indexOfFirst { it >= frequency }.coerceAtLeast(0)
                    val lower = (upper - 1).coerceAtLeast(0)
                    val fraction = if (upper == lower) 0f else (ln(frequency / FREQUENCIES[lower]) / ln(FREQUENCIES[upper] / FREQUENCIES[lower])).coerceIn(0f, 1f)
                    val low = preferences.getFloat("band_$lower", 0f)
                    val high = preferences.getFloat("band_$upper", 0f)
                    val level = ((low + (high - low) * fraction) * 100).roundToInt().coerceIn(range[0].toInt(), range[1].toInt())
                    effect.setBandLevel(band.toShort(), level.toShort())
                }
                effect.enabled = true
            }
        }
    }

    fun release() {
        effects.values.forEach { runCatching { it.release() } }
        effects.clear()
    }

    companion object {
        const val PREFS = "beatlyd_equalizer"
        val FREQUENCIES = listOf(32f, 64f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    }
}
