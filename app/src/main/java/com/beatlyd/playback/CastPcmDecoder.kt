package com.beatlyd.playback

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.decoder.ffmpeg.FfmpegAudioDecoder
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.RandomAccessFile

/** Decode supported compressed audio into PCM when the platform transcoder cannot decode it. */
@androidx.media3.common.util.UnstableApi
internal suspend fun decodeCastPcm(context: Context, source: Uri, output: File): Boolean {
    val extractor = MediaExtractor()
    var decoder: FfmpegAudioDecoder? = null
    var written = false
    try {
        extractor.setDataSource(context, source, null)
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return false
        val trackFormat = extractor.getTrackFormat(track)
        val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return false
        if (!FfmpegLibrary.isAvailable() || !FfmpegLibrary.supportsFormat(mime)) return false
        val initialization = (0..3).mapNotNull { index ->
            val buffer = runCatching { trackFormat.getByteBuffer("csd-$index")?.duplicate() }.getOrNull()
            buffer?.let { buf -> ByteArray(buf.remaining()).also { bytes -> buf.get(bytes) } }
        }
        val inputSize = if (trackFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE))
            trackFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(4096, 4 * 1024 * 1024) else 1024 * 1024
        val format = Format.Builder().setSampleMimeType(mime)
            .setSampleRate(if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) else Format.NO_VALUE)
            .setChannelCount(if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else Format.NO_VALUE)
            .setMaxInputSize(inputSize).setInitializationData(initialization).build()
        decoder = FfmpegAudioDecoder(format, 16, 16, inputSize, false)
        extractor.selectTrack(track)
        output.parentFile?.mkdirs()
        RandomAccessFile(output, "rw").use { file ->
            file.setLength(0)
            file.write(ByteArray(44))
            var inputEnded = false
            var outputEnded = false
            var lastProgress = SystemClock.elapsedRealtime()
            val bytes = ByteArray(32 * 1024)
            while (!outputEnded) {
                currentCoroutineContext().ensureActive()
                var progress = false
                if (!inputEnded) {
                    val input = decoder.dequeueInputBuffer()
                    if (input != null) {
                        val data = input.data ?: return false
                        data.clear()
                        val size = extractor.readSampleData(data, 0)
                        if (size < 0) {
                            input.setFlags(C.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            data.position(size)
                            input.flip()
                            input.timeUs = extractor.sampleTime.coerceAtLeast(0L)
                            extractor.advance()
                        }
                        decoder.queueInputBuffer(input)
                        progress = true
                    }
                }
                val decoded = decoder.dequeueOutputBuffer()
                if (decoded != null) {
                    try {
                        outputEnded = decoded.isEndOfStream
                        val data = decoded.data
                        if (data != null && !outputEnded) {
                            while (data.hasRemaining()) {
                                val count = minOf(data.remaining(), bytes.size)
                                data.get(bytes, 0, count)
                                file.write(bytes, 0, count)
                            }
                        }
                    } finally { decoded.release() }
                    progress = true
                }
                if (progress) lastProgress = SystemClock.elapsedRealtime()
                else {
                    if (SystemClock.elapsedRealtime() - lastProgress > 15000L) return false
                    kotlinx.coroutines.delay(1)
                }
            }
            val size = file.length() - 44
            val rate = decoder.sampleRate
            val channels = decoder.channelCount
            if (size <= 0 || size > 0xffff_ffdbL || rate <= 0 || channels <= 0 ||
                decoder.encoding != C.ENCODING_PCM_16BIT) return false
            file.seek(0)
            file.write(RawPcmFormat(rate, channels, 16).wavHeader(size))
            written = true
        }
        return written
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return false
    } finally {
        decoder?.release()
        extractor.release()
        if (!written) output.delete()
    }
}
