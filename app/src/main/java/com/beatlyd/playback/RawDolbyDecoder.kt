package com.beatlyd.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.net.Uri
import androidx.media3.common.util.ParsableBitArray
import androidx.media3.extractor.Ac3Util
import androidx.media3.extractor.Ac4Util
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.DataInputStream
import java.io.File
import java.io.RandomAccessFile

/** Decode elementary Dolby streams when the platform extractor cannot open the file. */
@androidx.media3.common.util.UnstableApi
internal suspend fun decodeRawDolby(context: Context, source: Uri, output: File): Boolean {
    var codec: MediaCodec? = null
    var complete = false
    try {
        val stream = context.contentResolver.openInputStream(source)?.buffered() ?: return false
        stream.use { raw ->
            val header = ByteArray(64)
            raw.mark(128)
            val headerSize = raw.read(header)
            raw.reset()
            if (headerSize < 7) return false
            val ac4 = header[0] == 0xac.toByte() && (header[1] == 0x40.toByte() || header[1] == 0x41.toByte())
            val dolby = header[0] == 0x0b.toByte() && header[1] == 0x77.toByte()
            if (!ac4 && !dolby) return false
            val bits = ParsableBitArray(header.copyOf(headerSize))
            val ac4Info = if (ac4) Ac4Util.parseAc4SyncframeInfo(bits) else null
            val ac3Info = if (dolby) Ac3Util.parseAc3SyncframeInfo(bits) else null
            val rate = ac4Info?.sampleRate ?: ac3Info?.sampleRate ?: return false
            val channels = ac4Info?.channelCount?.takeIf { it > 0 } ?: ac3Info?.channelCount ?: 2
            val mime = if (ac4) "audio/ac4" else ac3Info?.mimeType ?: "audio/eac3"
            if (rate <= 0 || channels <= 0) return false
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            val format = MediaFormat.createAudioFormat(mime, rate, channels)
            format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 256 * 1024)
            decoder.configure(format, null, null, 0)
            decoder.start()
            val input = DataInputStream(raw)
            output.parentFile?.mkdirs()
            RandomAccessFile(output, "rw").use { file ->
                file.setLength(0)
                file.write(ByteArray(44))
                val info = MediaCodec.BufferInfo()
                var eos = false
                var done = false
                var timeUs = 0L
                var outRate = rate
                var outChannels = channels
                var stalled = 0
                val transfer = ByteArray(32768)
                while (!done) {
                    currentCoroutineContext().ensureActive()
                    var progress = false
                    if (!eos) {
                        val index = decoder.dequeueInputBuffer(1000)
                        if (index >= 0) {
                            val buf = decoder.getInputBuffer(index) ?: return false
                            buf.clear()
                            raw.mark(128)
                            val n = raw.read(header)
                            raw.reset()
                            if (n < 7) {
                                decoder.queueInputBuffer(index, 0, 0, timeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                eos = true
                            } else {
                                val frame = header.copyOf(n)
                                val size = if (ac4) Ac4Util.parseAc4SyncframeSize(frame, ((frame[0].toInt() and 255) shl 8) or (frame[1].toInt() and 255))
                                    else Ac3Util.parseAc3SyncframeSize(frame)
                                if (size <= 0 || size > buf.remaining()) return false
                                val data = ByteArray(size)
                                input.readFully(data)
                                buf.put(data)
                                decoder.queueInputBuffer(index, 0, size, timeUs, 0)
                                val count = if (ac4) Ac4Util.parseAc4SyncframeAudioSampleCount(java.nio.ByteBuffer.wrap(data))
                                    else Ac3Util.parseAc3SyncframeAudioSampleCount(java.nio.ByteBuffer.wrap(data))
                                timeUs += (count.takeIf { it > 0 } ?: 1024) * 1_000_000L / rate
                            }
                            progress = true
                        }
                    }
                    val index = decoder.dequeueOutputBuffer(info, 1000)
                    if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val out = decoder.outputFormat
                        outRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        outChannels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        if (out.containsKey("pcm-encoding") && out.getInteger("pcm-encoding") != 2) return false
                        progress = true
                    } else if (index >= 0) {
                        val buf = decoder.getOutputBuffer(index)
                        if (buf != null && info.size > 0) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            while (buf.hasRemaining()) {
                                val count = minOf(buf.remaining(), transfer.size)
                                buf.get(transfer, 0, count)
                                file.write(transfer, 0, count)
                            }
                        }
                        done = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        decoder.releaseOutputBuffer(index, false)
                        progress = true
                    }
                    stalled = if (progress) 0 else stalled + 1
                    if (stalled > 15000) return false
                }
                val size = file.length() - 44
                if (size <= 0 || size > 0xffff_ffdbL || outRate <= 0 || outChannels <= 0) return false
                file.seek(0)
                file.write(RawPcmFormat(outRate, outChannels, 16).wavHeader(size))
                complete = true
            }
        }
        return complete
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return false
    } finally {
        runCatching { codec?.stop() }
        codec?.release()
        if (!complete) output.delete()
    }
}
