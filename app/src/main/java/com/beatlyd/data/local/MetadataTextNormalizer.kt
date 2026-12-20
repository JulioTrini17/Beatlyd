package com.beatlyd.data.local

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.util.Locale

/**
 * Preserves readable Unicode tags (NFC) for display while repairing common ID3/MediaStore
 * mojibake (ISO-8859-1 C1 bytes, Windows-1252, double-encoded UTF-8, and percent-encoded UTF-8),
 * and produces accent-stripped NFD search keys without corrupting visible text.
 */
object MetadataTextNormalizer {
    private val suspiciousRegex = Regex("(?:Ã[\\u0080-\\u00BF\\u20AC\\u201A\\u0192\\u201E\\u2026\\u2020\\u2021\\u02C6\\u2030\\u0160\\u2039\\u0152\\u017D\\u2018\\u2019\\u201C\\u201D\\u2022\\u2013\\u2014\\u02DC\\u2122\\u0161\\u203A\\u0153\\u017E\\u0178]|Â[\\u0080-\\u00BF]|â€|[\\u0080-\\u009F]|\\uFFFD|[\\u0143\\u0144])", RegexOption.DOT_MATCHES_ALL)
    private val percentUtf8RunRegex = Regex("(?:%[0-9A-Fa-f]{2})+")

    fun looksCorrupted(value: String?): Boolean {
        val text = value?.trim().orEmpty()
        if (text.isEmpty()) return false
        return suspiciousRegex.containsMatchIn(text) ||
            (text.contains('%') && hasValidPercentUtf8(text))
    }

    fun clean(value: String?): String? {
        val raw = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val source = raw.replace("\u0000", "").trim().takeIf(String::isNotEmpty) ?: return null
        val percentFixed = decodePercentUtf8Runs(source)
        val repaired = repairCommonMojibake(percentFixed)
        // Beatlyd's metadata is Spanish-first. Some imported tags incorrectly encode ñ/Ñ as ń/Ń;
        // repair these before persisting or deriving the search index.
        val enyeRepaired = repaired.replace('\u0144', 'ñ').replace('\u0143', 'Ñ')
        val sanitized = enyeRepaired.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]"), "")
        return Normalizer.normalize(sanitized, Normalizer.Form.NFC).trim().takeIf(String::isNotEmpty)
    }

    /**
     * Preserves NUL-delimited multi-value tags (such as ID3v2.4 `TPE1` frames) by cleaning each
     * entry individually and joining distinct non-blank entries with [joinSeparator].
     */
    fun cleanMultiValue(value: String?, joinSeparator: String = "; "): String? {
        val raw = value ?: return null
        if (!raw.contains('\u0000')) return clean(raw)
        val parts = raw.split('\u0000')
            .mapNotNull(::clean)
            .distinctBy(::searchKey)
        return parts.takeIf { it.isNotEmpty() }?.joinToString(joinSeparator)
    }

    /** Heuristic score preferring cleaner accented strings when choosing between duplicate tag sources. */
    fun textQualityScore(value: String?): Int {
        val cleaned = clean(value) ?: return -1000
        var score = 0
        if (looksCorrupted(value)) score -= 50
        if (looksCorrupted(cleaned)) score -= 100
        if (cleaned.contains('\uFFFD')) score -= 120
        score += cleaned.count { it.code in 0x00C0..0x024F && it.isLetter() } * 6
        return score
    }

    /** Unicode-aware key for accent- and punctuation-tolerant local search. */
    fun searchKey(value: String?): String {
        val cleaned = clean(value).orEmpty()
        if (cleaned.isEmpty()) return ""
        return removeDiacriticsPreservingEnye(cleaned)
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), "")
    }

    /** Normalized matching text with accents folded, preserving the Spanish ñ/Ñ distinction. */
    fun removeDiacriticsPreservingEnye(value: String): String {
        // Strip accents for tolerant search while keeping Spanish ñ distinct from n.
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        val searchText = buildString(decomposed.length) {
            decomposed.forEachIndexed { index, ch ->
                val isTildeOnN = ch == '\u0303' && index > 0 && decomposed[index - 1] in "nN"
                if (!Character.getType(ch).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() || it == Character.ENCLOSING_MARK.toInt() } || isTildeOnN) append(ch)
            }
        }
        return Normalizer.normalize(searchText, Normalizer.Form.NFC)
    }

    private fun hasValidPercentUtf8(text: String): Boolean {
        return percentUtf8RunRegex.findAll(text).any { match ->
            val bytes = decodeHexBytes(match.value) ?: return@any false
            bytes.any { (it.toInt() and 0x80) != 0 } && decodeStrictUtf8(bytes) != null
        }
    }

    private fun decodePercentUtf8Runs(text: String): String {
        if (!text.contains('%')) return text
        return percentUtf8RunRegex.replace(text) { match ->
            val bytes = decodeHexBytes(match.value) ?: return@replace match.value
            val hasMultiByte = bytes.any { (it.toInt() and 0x80) != 0 }
            if (!hasMultiByte) return@replace match.value
            decodeStrictUtf8(bytes) ?: match.value
        }
    }

    private fun decodeHexBytes(run: String): ByteArray? {
        if (run.length % 3 != 0) return null
        val out = ByteArray(run.length / 3)
        for (i in out.indices) {
            val hi = run[i * 3 + 1].digitToIntOrNull(16) ?: return null
            val lo = run[i * 3 + 2].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun repairCommonMojibake(value: String): String {
        var current = value
            .replace("â€œ", "“")
            .replace("â€ ", "”")
            .replace("â€ś", "“")
            .replace("â€ť", "”")
            .replace("â€š", "‘")
            .replace("â€™", "’")
            .replace("â€“", "–")
            .replace("â€”", "—")
            .replace("â€¦", "…")
            .replace("Ã‰", "É")
            .replace("Ã\u0089", "É")
            .replace("Ã\u0081", "Á")
            .replace("Ã\u008D", "Í")
            .replace("Ã\u0093", "Ó")
            .replace("Ã\u009A", "Ú")
            .replace("Ã\u0091", "Ñ")

        // Run up to 2 passes to recover double-encoded UTF-8 segment by segment,
        // without aborting when non-Latin-1 characters (like emoji/symbols) coexist in the string.
        repeat(2) {
            if (!suspiciousRegex.containsMatchIn(current)) return current
            val next = repairSegments(current)
            if (next == current) return current
            current = next
        }
        return current
    }

    private fun repairSegments(input: String): String {
        val result = StringBuilder(input.length)
        val buffer = ArrayList<Byte>(input.length)
        val rawSegment = StringBuilder()

        fun flushSegment() {
            if (buffer.isEmpty()) return
            val original = rawSegment.toString()
            val bytes = ByteArray(buffer.size) { buffer[it] }
            val decoded = if (suspiciousRegex.containsMatchIn(original)) {
                decodeStrictUtf8(bytes)
            } else null
            if (decoded != null &&
                !decoded.contains('\uFFFD') &&
                suspiciousRegex.findAll(decoded).count() < suspiciousRegex.findAll(original).count()
            ) {
                result.append(decoded)
            } else {
                result.append(original)
            }
            buffer.clear()
            rawSegment.clear()
        }

        for (ch in input) {
            val mappedByte = toSingleByte(ch)
            if (mappedByte != null) {
                buffer.add(mappedByte.toByte())
                rawSegment.append(ch)
            } else {
                flushSegment()
                result.append(ch)
            }
        }
        flushSegment()
        return result.toString()
    }

    private fun decodeStrictUtf8(bytes: ByteArray): String? = runCatching {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    }.getOrNull()

    /**
     * Maps both ISO-8859-1 (including C1 control bytes 0x80..0x9F emitted by MediaStore/ID3)
     * and Windows-1252 printable 0x80..0x9F characters back to their exact single-byte values.
     */
    private fun toSingleByte(ch: Char): Int? = when (val code = ch.code) {
        in 0x00..0xFF -> code
        0x20AC -> 0x80 // €
        0x201A -> 0x82 // ‚
        0x0192 -> 0x83 // ƒ
        0x201E -> 0x84 // „
        0x2026 -> 0x85 // …
        0x2020 -> 0x86 // †
        0x2021 -> 0x87 // ‡
        0x02C6 -> 0x88 // ˆ
        0x2030 -> 0x89 // ‰
        0x0160 -> 0x8A // Š
        0x2039 -> 0x8B // ‹
        0x0152 -> 0x8C // Œ
        0x017D -> 0x8E // Ž
        0x2018 -> 0x91 // ‘
        0x2019 -> 0x92 // ’
        0x201C -> 0x93 // “
        0x201D -> 0x94 // ”
        0x2022 -> 0x95 // •
        0x2013 -> 0x96 // –
        0x2014 -> 0x97 // —
        0x02DC -> 0x98 // ˜
        0x2122 -> 0x99 // ™
        0x0161 -> 0x9A // š
        0x203A -> 0x9B // ›
        0x0153 -> 0x9C // œ
        0x017E -> 0x9E // ž
        0x0178 -> 0x9F // Ÿ
        else -> null
    }
}
