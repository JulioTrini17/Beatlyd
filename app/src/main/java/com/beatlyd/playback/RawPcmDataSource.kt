package com.beatlyd.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.common.MediaItem
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal const val RAW_PCM_MIME = "audio/x-beatlyd-pcm"

internal data class RawPcmFormat(val rate: Int, val channels: Int, val bits: Int) {
    companion object {
        private const val PREFS = "raw_pcm_format"
        fun read(context: Context): RawPcmFormat {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val rate = prefs.getInt("rate", 44100).takeIf { it in listOf(22050, 44100, 48000, 96000, 192000) } ?: 44100
            val channels = prefs.getInt("channels", 2).takeIf { it in 1..2 } ?: 2
            val bits = prefs.getInt("bits", 16).takeIf { it in listOf(16, 24, 32) } ?: 16
            return RawPcmFormat(rate, channels, bits)
        }
        fun save(context: Context, format: RawPcmFormat) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("rate", format.rate).putInt("channels", format.channels).putInt("bits", format.bits).apply()
        }
    }

    fun wavHeader(dataSize: Long): ByteArray {
        val size = dataSize.coerceIn(0L, 0xffff_ffdbL)
        val block = channels * (bits / 8)
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt((size + 36).toInt()); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(channels.toShort()); putInt(rate)
            putInt(rate * block); putShort(block.toShort()); putShort(bits.toShort())
            put("data".toByteArray()); putInt(size.toInt())
        }.array()
    }
}

/** Presents little-endian raw PCM as a seekable WAV stream without copying the track. */
private class RawPcmDataSource(
    private val upstream: DataSource,
    private val format: RawPcmFormat,
) : DataSource {
    private var uri: Uri? = null
    private var header = ByteArray(0)
    private var headerOffset = 0
    private var remaining = C.LENGTH_UNSET.toLong()
    override fun addTransferListener(transferListener: TransferListener) = upstream.addTransferListener(transferListener)
    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        val offset = (dataSpec.position - 44L).coerceAtLeast(0L)
        val length = upstream.open(dataSpec.buildUpon().setPosition(offset).setLength(C.LENGTH_UNSET.toLong()).build())
        val total = if (length >= 0) length + offset else -1L
        header = format.wavHeader(if (total >= 0) total else 0xffff_ffdbL)
        headerOffset = dataSpec.position.coerceIn(0L, 44L).toInt()
        val available = if (total >= 0) (44L + total - dataSpec.position).coerceAtLeast(0L) else -1L
        remaining = when {
            dataSpec.length >= 0 && available >= 0 -> minOf(dataSpec.length, available)
            dataSpec.length >= 0 -> dataSpec.length
            else -> available
        }
        return remaining
    }
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        val max = if (remaining > 0) minOf(length.toLong(), remaining).toInt() else length
        val count = if (headerOffset < header.size) {
            val n = minOf(max, header.size - headerOffset)
            header.copyInto(buffer, offset, headerOffset, headerOffset + n)
            headerOffset += n
            n
        } else upstream.read(buffer, offset, max)
        if (count > 0 && remaining > 0) remaining -= count
        return count
    }
    override fun getUri(): Uri? = uri
    override fun close() {
        try { upstream.close() } finally { uri = null; headerOffset = 0; remaining = -1 }
    }
}

@androidx.media3.common.util.UnstableApi
internal class BeatlydMediaSourceFactory(
    private val context: Context,
    private val fallback: DefaultMediaSourceFactory = DefaultMediaSourceFactory(context),
) : MediaSource.Factory by fallback {
    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        if (mediaItem.localConfiguration?.mimeType != RAW_PCM_MIME) return fallback.createMediaSource(mediaItem)
        val format = RawPcmFormat.read(context)
        val upstream = DefaultDataSource.Factory(context)
        val factory = DataSource.Factory { RawPcmDataSource(upstream.createDataSource(), format) }
        return ProgressiveMediaSource.Factory(factory).createMediaSource(mediaItem)
    }
}
