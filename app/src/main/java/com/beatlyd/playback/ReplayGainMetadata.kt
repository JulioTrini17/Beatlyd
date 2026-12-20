package com.beatlyd.playback

import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.id3.CommentFrame
import androidx.media3.extractor.metadata.id3.InternalFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import androidx.media3.extractor.mp3.Mp3InfoReplayGain

data class ReplayGainValues(
    val trackDb: Float? = null,
    val albumDb: Float? = null,
    val trackPeak: Float? = null,
    val albumPeak: Float? = null,
) {
    fun gain(mode: ReplayGainMode): Float {
        if (mode == ReplayGainMode.OFF) return 1f
        val selected = when (mode) {
            ReplayGainMode.OFF -> return 1f
            ReplayGainMode.TRACK -> (trackDb ?: albumDb) to (trackPeak ?: albumPeak)
            ReplayGainMode.ALBUM -> (albumDb ?: trackDb) to (albumPeak ?: trackPeak)
        }
        val decibels = selected.first ?: return 1f
        val peak = selected.second
        val linear = Math.pow(10.0, decibels.coerceIn(-24f, 12f).toDouble() / 20.0).toFloat()
        val peakLimit = peak?.takeIf { it > 0f }?.let { 1f / it } ?: 1f
        return linear.coerceIn(0f, 4f).coerceAtMost(peakLimit.coerceIn(0f, 4f))
    }
}

object ReplayGainMetadata {
    fun parse(metadata: Metadata): ReplayGainValues {
        var track: Float? = null
        var album: Float? = null
        var trackPeak: Float? = null
        var albumPeak: Float? = null
        for (index in 0 until metadata.length()) {
            when (val entry = metadata[index]) {
                is VorbisComment -> assign(entry.key, entry.value, { isTrack, value ->
                    if (isTrack) track = value else album = value
                }, { isTrack, value ->
                    if (isTrack) trackPeak = value else albumPeak = value
                }
                )
                is TextInformationFrame -> {
                    val key = entry.description ?: entry.id
                    assign(key, entry.values.firstOrNull().orEmpty(), { isTrack, value ->
                        if (isTrack) track = value else album = value
                    }, { isTrack, value ->
                        if (isTrack) trackPeak = value else albumPeak = value
                    }
                    )
                }
                is CommentFrame -> assign(entry.description, entry.text, { isTrack, value ->
                    if (isTrack) track = value else album = value
                }, { isTrack, value ->
                    if (isTrack) trackPeak = value else albumPeak = value
                }
                )
                is InternalFrame -> assign(entry.description, entry.text, { isTrack, value ->
                    if (isTrack) track = value else album = value
                }, { isTrack, value ->
                    if (isTrack) trackPeak = value else albumPeak = value
                }
                )
                is Mp3InfoReplayGain -> {
                    listOfNotNull(entry.field1, entry.field2).forEach { field ->
                        when (field.name) {
                            Mp3InfoReplayGain.GainField.NAME_RADIO -> track = field.gain
                            Mp3InfoReplayGain.GainField.NAME_AUDIOPHILE -> album = field.gain
                        }
                    }
                    if (entry.peak > 0f) trackPeak = entry.peak
                }
            }
        }
        return ReplayGainValues(track, album, trackPeak, albumPeak)
    }

    private fun assign(key: String?, raw: String, onGain: (Boolean, Float) -> Unit, onPeak: (Boolean, Float) -> Unit) {
        val normalized = key?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return
        val isTrack = normalized.contains("TRACK_GAIN") || normalized.contains("TRACKGAIN") || normalized == "R128_TRACK_GAIN"
        val isAlbum = normalized.contains("ALBUM_GAIN") || normalized.contains("ALBUMGAIN") || normalized == "R128_ALBUM_GAIN"
        val trackPeak = normalized.contains("TRACK_PEAK") || normalized.contains("TRACKPEAK")
        val albumPeak = normalized.contains("ALBUM_PEAK") || normalized.contains("ALBUMPEAK")
        if (!isTrack && !isAlbum && !trackPeak && !albumPeak) return
        val numeric = Regex("[-+]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)").find(raw)?.value?.toFloatOrNull() ?: return
        when {
            trackPeak || albumPeak -> onPeak(trackPeak, numeric)
            normalized.startsWith("R128_") -> onGain(isTrack, numeric / 256f)
            else -> onGain(isTrack, numeric)
        }
    }
}
