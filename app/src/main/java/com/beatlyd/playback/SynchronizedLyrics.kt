package com.beatlyd.playback

data class LyricWord(val startMs: Long, val text: String)
data class LyricLine(val startMs: Long, val text: String, val words: List<LyricWord>)

object SynchronizedLyrics {
    private val lineTime = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val wordTime = Regex("<(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?>")
    private val subtitleTime = Regex("(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})[,.](\\d{1,3})")
    private val offsetTag = Regex("(?im)^\\s*\\[offset\\s*:\\s*([+-]?\\d+)\\s*]\\s*$")
    private val metadataTag = Regex("(?i)^\\[(?:ar|al|ti|au|by|re|ve|length|la|id|kana|tool|la|offset):.*]$")
    private val markupTag = Regex("<[^>]+>")

    fun parse(source: String?, durationMs: Long = 0L): List<LyricLine> {
        if (source.isNullOrBlank()) return emptyList()
        val cleanSource = source.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val offset = offsetTag.find(cleanSource)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val result = ArrayList<LyricLine>()
        val sourceLines = cleanSource.lineSequence().toList()
        var index = 0
        while (index < sourceLines.size) {
            val rawLine = sourceLines[index].trim()
            if (rawLine.isBlank() || rawLine.equals("WEBVTT", ignoreCase = true) || metadataTag.matches(rawLine)) { index++; continue }
            if (rawLine.startsWith("Dialogue:", ignoreCase = true)) {
                val fields = rawLine.substringAfter(':').split(',', limit = 10)
                val start = fields.getOrNull(1)?.let(::parseTimestamp)
                val text = fields.getOrNull(9)?.replace("\\N", " ", ignoreCase = true)?.replace(Regex("\\{[^}]*}"), "")?.trim()
                if (start != null && !text.isNullOrBlank()) result += LyricLine((start + offset).coerceAtLeast(0L), text, emptyList())
                index++
                continue
            }
            if (rawLine.startsWith("Comment:", ignoreCase = true) || rawLine.startsWith("[Script Info]", ignoreCase = true) || rawLine.startsWith("[V4", ignoreCase = true) || rawLine.startsWith("Format:", ignoreCase = true) || rawLine.startsWith("Style:", ignoreCase = true)) { index++; continue }
            if (rawLine.matches(Regex("\\d+")) && sourceLines.getOrNull(index + 1)?.contains("-->") == true) { index++; continue }
            val subtitle = rawLine.substringBefore("-->", missingDelimiterValue = "").trim()
            if (subtitle.isNotEmpty()) {
                val start = parseTimestamp(subtitle)
                if (start != null) {
                    val body = buildList {
                        index++
                        while (index < sourceLines.size && sourceLines[index].isNotBlank()) add(cleanSubtitleText(sourceLines[index++]))
                    }.joinToString(" ").trim()
                    if (body.isNotBlank()) result += LyricLine((start + offset).coerceAtLeast(0L), body, emptyList())
                    index++
                    continue
                }
            }
            val timestamps = lineTime.findAll(rawLine).toList()
            val body = if (timestamps.isEmpty()) rawLine.trim() else rawLine.substring(timestamps.first().range.last + 1).trim()
            val lineStartMs = timestamps.firstOrNull()?.let { (parseTime(it.groupValues) + offset).coerceAtLeast(0L) } ?: 0L
            val words = parseWords(body, lineStartMs, offset)
            val plainText = if (words.isEmpty()) lineTime.replace(body, "").trim() else words.joinToString("") { it.text }.trim()
            if (timestamps.isEmpty()) {
                if (plainText.isNotBlank() && !plainText.startsWith("[")) result += LyricLine(0L, cleanSubtitleText(plainText), words)
            } else if (plainText.isNotBlank()) {
                if (words.isNotEmpty() || timestamps.size == 1) {
                    result += LyricLine(lineStartMs, cleanSubtitleText(plainText), words)
                } else {
                    timestamps.forEach { timestamp ->
                        result += LyricLine((parseTime(timestamp.groupValues) + offset).coerceAtLeast(0L), cleanSubtitleText(plainText), words)
                    }
                }
            }
            index++
        }
        val sorted = result.sortedWith(compareBy(LyricLine::startMs, LyricLine::text))
        if (sorted.size > 1 && sorted.all { it.startMs == 0L } && durationMs > 0L) {
            val interval = durationMs / sorted.size
            return sorted.mapIndexed { lineIndex, line -> line.copy(startMs = interval * lineIndex) }
        }
        return sorted
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (lines.all { it.startMs == 0L }) return 0
        var low = 0
        var high = lines.lastIndex
        var active = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (lines[middle].startMs <= positionMs) {
                active = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return active
    }

    private fun parseWords(body: String, lineStartMs: Long, offsetMs: Long): List<LyricWord> {
        val angleMatches = wordTime.findAll(body).toList()
        val squareMatches = if (angleMatches.isEmpty()) lineTime.findAll(body).toList() else emptyList()
        val times = if (angleMatches.isNotEmpty()) angleMatches else squareMatches
        if (times.isEmpty()) return emptyList()
        val out = ArrayList<LyricWord>(times.size + 1)
        val firstRangeStart = times.first().range.first
        if (firstRangeStart > 0) {
            val prefix = body.substring(0, firstRangeStart)
            if (prefix.isNotEmpty()) out += LyricWord(lineStartMs, prefix)
        }
        times.forEachIndexed { index, match ->
            val end = times.getOrNull(index + 1)?.range?.first ?: body.length
            val text = body.substring(match.range.last + 1, end)
            if (text.isNotEmpty()) {
                out += LyricWord((parseTime(match.groupValues) + offsetMs).coerceAtLeast(0L), text)
            }
        }
        return out
    }

    private fun parseTime(groups: List<String>): Long {
        val minutes = groups.getOrNull(1)?.toLongOrNull() ?: return 0L
        val seconds = groups.getOrNull(2)?.toLongOrNull() ?: return 0L
        val fraction = groups.getOrNull(3).orEmpty()
        val millis = when (fraction.length) {
            1 -> fraction.toLongOrNull()?.times(100L)
            2 -> fraction.toLongOrNull()?.times(10L)
            else -> fraction.take(3).toLongOrNull()
        } ?: 0L
        return minutes * 60_000L + seconds * 1_000L + millis
    }

    private fun parseTimestamp(value: String): Long? {
        val groups = subtitleTime.find(value.trim())?.groupValues ?: return null
        val hours = groups[1].toLongOrNull() ?: 0L
        val minutes = groups[2].toLongOrNull() ?: return null
        val seconds = groups[3].toLongOrNull() ?: return null
        val fraction = groups[4]
        val millis = fraction.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
    }

    private fun cleanSubtitleText(value: String): String = markupTag.replace(value, "").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").trim()
}
