package com.beatlyd.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** Applies ReplayGain on decoded PCM, before the platform audio track and crossfade envelope. */
class ReplayGainAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var gain: Float = 1f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding in SUPPORTED_ENCODINGS) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val encoding = inputAudioFormat.encoding
        val output = replaceOutputBuffer(inputBuffer.remaining()).order(ByteOrder.LITTLE_ENDIAN)
        val currentGain = gain.coerceIn(0f, MAX_GAIN)
        when (encoding) {
            C.ENCODING_PCM_8BIT -> process8Bit(inputBuffer, output, currentGain)
            C.ENCODING_PCM_16BIT -> process16Bit(inputBuffer, output, currentGain)
            C.ENCODING_PCM_24BIT -> process24Bit(inputBuffer, output, currentGain)
            C.ENCODING_PCM_32BIT -> process32Bit(inputBuffer, output, currentGain)
            C.ENCODING_PCM_FLOAT -> processFloat(inputBuffer, output, currentGain)
            else -> output.put(inputBuffer)
        }
        output.flip()
    }

    private fun process8Bit(input: ByteBuffer, output: ByteBuffer, gain: Float) {
        while (input.hasRemaining()) {
            val sample = (input.get().toInt() and 0xFF) - 128
            output.put((sample * gain).roundToInt().coerceIn(-128, 127).plus(128).toByte())
        }
    }

    private fun process16Bit(input: ByteBuffer, output: ByteBuffer, gain: Float) {
        input.order(ByteOrder.LITTLE_ENDIAN)
        while (input.remaining() >= 2) {
            output.putShort((input.short * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
        }
    }

    private fun process24Bit(input: ByteBuffer, output: ByteBuffer, gain: Float) {
        while (input.remaining() >= 3) {
            val raw = (input.get().toInt() and 0xFF) or
                ((input.get().toInt() and 0xFF) shl 8) or
                (input.get().toInt() shl 16)
            val sample = if (raw and 0x800000 != 0) raw or -0x1000000 else raw
            val scaled = (sample * gain).roundToInt().coerceIn(-0x800000, 0x7FFFFF)
            output.put(scaled.toByte())
            output.put((scaled shr 8).toByte())
            output.put((scaled shr 16).toByte())
        }
    }

    private fun process32Bit(input: ByteBuffer, output: ByteBuffer, gain: Float) {
        input.order(ByteOrder.LITTLE_ENDIAN)
        while (input.remaining() >= 4) {
            val scaled = (input.int.toDouble() * gain).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
            output.putInt(scaled)
        }
    }

    private fun processFloat(input: ByteBuffer, output: ByteBuffer, gain: Float) {
        input.order(ByteOrder.LITTLE_ENDIAN)
        while (input.remaining() >= 4) {
            val sample = input.float
            output.putFloat((sample * gain).coerceIn(-1f, 1f))
        }
    }

    private companion object {
        const val MAX_GAIN = 4f
        val SUPPORTED_ENCODINGS = setOf(
            C.ENCODING_PCM_8BIT,
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_24BIT,
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_FLOAT,
        )
    }
}
