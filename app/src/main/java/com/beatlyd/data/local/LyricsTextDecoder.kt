package com.beatlyd.data.local

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

/** Decodes common lyric sidecar encodings without replacing accented Latin characters with �. */
object LyricsTextDecoder {
    fun decode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val (charset, offset) = when {
            bytes.startsWith(0xEF, 0xBB, 0xBF) -> StandardCharsets.UTF_8 to 3
            bytes.startsWith(0xFF, 0xFE) -> StandardCharsets.UTF_16LE to 2
            bytes.startsWith(0xFE, 0xFF) -> StandardCharsets.UTF_16BE to 2
            hasUtf16LittleEndianSignature(bytes) -> StandardCharsets.UTF_16LE to 0
            else -> null to 0
        }
        val decoded = if (charset != null) {
            runCatching { charset.newDecoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString() }
                .getOrDefault("")
        } else {
            runCatching { StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString() }
                .getOrElse { decodeFallback8Bit(bytes) }
        }
        return (MetadataTextNormalizer.clean(decoded.removePrefix("\uFEFF")) ?: "")
            .replace("\u0000", "").replace("\r\n", "\n").replace('\r', '\n')
    }

    /**
     * Chooses ISO-8859-1 whenever C1 bytes include values unassigned in Windows-1252
     * (`0x81, 0x8D, 0x8F, 0x90, 0x9D` — such as UTF-8 `Í` = `0xC3 0x8D`) so
     * [MetadataTextNormalizer] can recover mojibake instead of losing bytes to U+FFFD.
     */
    private fun decodeFallback8Bit(bytes: ByteArray): String {
        val hasUndefinedWin1252 = bytes.any { b ->
            val u = b.toInt() and 0xFF
            u == 0x81 || u == 0x8D || u == 0x8F || u == 0x90 || u == 0x9D
        }
        return if (hasUndefinedWin1252) {
            String(bytes, StandardCharsets.ISO_8859_1)
        } else {
            CharsetForLegacyWindows.decode(bytes)
        }
    }

    private fun hasUtf16LittleEndianSignature(bytes: ByteArray): Boolean {
        val inspected = minOf(bytes.size, 64)
        if (inspected < 4) return false
        var oddNulls = 0
        var evenNulls = 0
        for (index in 0 until inspected) if (bytes[index].toInt() == 0) {
            if (index % 2 == 0) evenNulls++ else oddNulls++
        }
        return oddNulls > evenNulls * 2 && oddNulls >= 2
    }

    private object CharsetForLegacyWindows {
        private val windows1252 = java.nio.charset.Charset.forName("windows-1252")
        fun decode(bytes: ByteArray): String = windows1252.decode(ByteBuffer.wrap(bytes)).toString()
    }

    private fun ByteArray.startsWith(vararg prefix: Int): Boolean = size >= prefix.size && prefix.indices.all { (this[it].toInt() and 0xFF) == prefix[it] }
}
