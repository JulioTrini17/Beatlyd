package com.beatlyd.presentation.library

import android.util.Xml
import org.xmlpull.v1.XmlPullParser

data class LyricExcerpt(val text: String, val startMs: Long?)

object LyricExcerpts {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val wordStamp = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private val whitespace = Regex("""\s+""")
    private fun clean(s: String) = s.replace(whitespace, " ").trim()
    private fun time(s: String): Long? {
        val parts = s.removeSuffix("s").split(':')
        if (parts.size == 1) return parts[0].toDoubleOrNull()?.let { (it * 1000).toLong() }
        val sec = parts.last().replace(',', '.').toDoubleOrNull() ?: return null
        val min = parts[parts.lastIndex - 1].toLongOrNull() ?: return null
        val hours = if (parts.size > 2) parts[0].toLongOrNull() ?: 0 else 0
        return ((hours * 3600 + min * 60 + sec) * 1000).toLong()
    }
    fun parse(raw: String?): List<LyricExcerpt> {
        if (raw.isNullOrBlank()) return emptyList()
        if (raw.contains("<tt", ignoreCase = true) && !raw.contains("<!DOCTYPE", ignoreCase = true)) {
            val parsed = runCatching {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                parser.setInput(raw.reader())
                val result = mutableListOf<LyricExcerpt>()
                var inLine = false
                var start: Long? = null
                val text = StringBuilder()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> if (parser.name.substringAfter(':') == "p") {
                            inLine = true
                            start = parser.getAttributeValue(null, "begin")?.let(::time)
                            text.clear()
                        } else if (inLine && parser.name.substringAfter(':') == "br") text.append(' ')
                        XmlPullParser.TEXT -> if (inLine) text.append(parser.text)
                        XmlPullParser.END_TAG -> if (parser.name.substringAfter(':') == "p" && inLine) {
                            clean(text.toString()).takeIf(String::isNotBlank)?.let { result.add(LyricExcerpt(it, start)) }
                            inLine = false
                        }
                    }
                    event = parser.next()
                }
                result
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return raw.lineSequence().mapNotNull { line ->
            val matches = stamp.findAll(line).toList()
            val text = clean(wordStamp.replace(stamp.replace(line, ""), "").replace(Regex("""<[^>]+>"""), ""))
            if (text.isBlank() || text.matches(Regex("""\[[a-zA-Z]+:.*]"""))) null else {
                val m = matches.firstOrNull()
                val ms = m?.let { (it.groupValues[1].toLong() * 60 + it.groupValues[2].toLong()) * 1000 +
                    it.groupValues[3].padEnd(3, '0').take(3).toLong() }
                LyricExcerpt(text, ms)
            }
        }.toList()
    }
}
