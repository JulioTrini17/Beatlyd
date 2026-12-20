package com.beatlyd.presentation.library

import androidx.compose.animation.core.animateFloat
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatlyd.playback.SynchronizedLyrics
import com.mocharealm.accompanist.lyrics.core.model.ISyncedLine
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import com.mocharealm.accompanist.lyrics.core.parser.AutoParser
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeBreathingDotsDefaults
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeLyricsView

internal val LocalLyricsBlur = androidx.compose.runtime.compositionLocalOf { true }
internal val LocalPerformanceMode = androidx.compose.runtime.compositionLocalOf { false }
internal val LocalLyricsParagraphMode = androidx.compose.runtime.compositionLocalOf { false }

internal fun lyricsTextAlign(value: String): TextAlign = when (value) {
    "CENTER" -> TextAlign.Center
    "RIGHT" -> TextAlign.End
    else -> TextAlign.Start
}

/**
 * Parses raw lyrics text (LRC, Enhanced LRC, TTML, KRC, YRC, Lyricify, SRT, VTT, or plain text)
 * into `accompanist-lyrics-core`'s [SyncedLyrics] model.
 */
internal object AccompanistLyricsParser {

    private data class CacheKey(val text: String, val durationMs: Long, val title: String)
    private val parsedCache = object : LinkedHashMap<CacheKey, SyncedLyrics>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, SyncedLyrics>?): Boolean = size > 12
    }

    fun cached(rawLyrics: String?, durationMs: Long, title: String): SyncedLyrics? {
        if (rawLyrics.isNullOrBlank()) return null
        return synchronized(parsedCache) { parsedCache[CacheKey(rawLyrics, durationMs, title)] }
    }

    fun parse(
        rawLyrics: String?,
        durationMs: Long,
        title: String = "",
    ): SyncedLyrics {
        if (rawLyrics.isNullOrBlank()) return SyncedLyrics(emptyList(), title = title)
        val key = CacheKey(rawLyrics, durationMs, title)
        synchronized(parsedCache) { parsedCache[key]?.let { return it } }
        val parsed = parseUncached(rawLyrics, durationMs, title)
        synchronized(parsedCache) { parsedCache[key] = parsed }
        return parsed
    }

    private fun parseUncached(
        rawLyrics: String?,
        durationMs: Long,
        title: String,
    ): SyncedLyrics {
        if (rawLyrics.isNullOrBlank()) return SyncedLyrics(emptyList(), title = title)
        val normalizedRaw = if (com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(rawLyrics)) {
            com.beatlyd.data.local.MetadataTextNormalizer.clean(rawLyrics) ?: rawLyrics
        } else {
            rawLyrics.removePrefix("\uFEFF")
        }

        val preprocessed = preprocessForWordSync(normalizedRaw)
        // Parser instances are not shared across compositions; TTML parsing can retain internal
        // XML state, so a fresh instance also avoids races during rapid track/view changes.
        val autoParsed = runCatching { AutoParser().parse(preprocessed) }.getOrNull()
        val autoHasRealTimestamps = autoParsed != null &&
            autoParsed.lines.isNotEmpty() &&
            (autoParsed.lines.size == 1 || autoParsed.lines.any { it.start > 0 })
        if (autoParsed != null && autoHasRealTimestamps) {
            val normalizedLines = normalizeLineAndSyllableTimings(autoParsed.lines, durationMs)
            return autoParsed.copy(
                lines = normalizedLines,
                title = autoParsed.title.ifBlank { title },
            )
        }

        // Fallback for single-digit LRC timestamps ([0:12.34]), SRT/VTT/ASS, or plain unsynced lyrics
        val effectiveDuration = if (durationMs > 0L) durationMs else 180_000L
        val fallbackLines = SynchronizedLyrics.parse(normalizedRaw, effectiveDuration)
        if (fallbackLines.isEmpty()) return SyncedLyrics(emptyList(), title = title)

        val maxTime = Int.MAX_VALUE - 10_000
        val safeDuration = effectiveDuration.coerceIn(1L, maxTime.toLong()).toInt()
        val mapped: List<ISyncedLine> = fallbackLines.mapIndexed { index, line ->
            val start = line.startMs.coerceIn(0L, (maxTime - 5_000).toLong()).toInt()
            val nextStart = fallbackLines.getOrNull(index + 1)?.startMs?.coerceIn(start.toLong() + 500L, maxTime.toLong())?.toInt()
            val end = (nextStart ?: maxOf(safeDuration, start + 4_000)).coerceIn(start + 500, maxTime)
            if (line.words.isNotEmpty()) {
                val syllables = line.words.mapIndexed { wIdx, word ->
                    val wStart = word.startMs.coerceIn(start.toLong(), end.toLong()).toInt()
                    val wEnd = (line.words.getOrNull(wIdx + 1)?.startMs?.coerceIn(wStart.toLong(), end.toLong())?.toInt() ?: end)
                        .coerceIn(wStart, end)
                    KaraokeSyllable(
                        content = word.text,
                        start = wStart,
                        end = wEnd,
                    )
                }
                KaraokeLine.MainKaraokeLine(
                    syllables = syllables,
                    translation = null,
                    alignment = KaraokeAlignment.Start,
                    start = start,
                    end = end,
                )
            } else {
                SyncedLine(
                    content = line.text,
                    translation = null,
                    start = start,
                    end = end,
                )
            }
        }
        return SyncedLyrics(lines = mapped, title = title)
    }

    private val singleDigitLineTagRegex = Regex("\\[(\\d):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val colonMsLineTagRegex = Regex("\\[(\\d{1,2}):(\\d{2}):(\\d{1,3})]")
    private val singleDigitAngleTagRegex = Regex("<(\\d):(\\d{2})(?:[.:](\\d{1,3}))?>")
    private val colonMsAngleTagRegex = Regex("<(\\d{1,2}):(\\d{2}):(\\d{1,3})>")
    private val leadingBracketRegex = Regex("^(\\[(\\d{2}:\\d{2}\\.\\d{2,3})])+\\s*(.*)$")
    private val innerBracketWordRegex = Regex("\\[(\\d{2}:\\d{2}\\.\\d{2,3})]")
    private val angleTagRegex = Regex("<\\d{2}:\\d{2}\\.\\d{2,3}>")

    /**
     * Normalizes Enhanced LRC timestamps so `accompanist-lyrics-core`'s [EnhancedLrcParser] parses
     * every word cleanly (1-digit minutes, colon ms, square-bracket word tags, and missing first `<tag>`).
     */
    private fun prepareLineForWordSync(line: String): String {
        var out = line
        out = singleDigitLineTagRegex.replace(out) { m ->
            val min = m.groupValues[1].padStart(2, '0')
            val sec = m.groupValues[2]
            val frac = m.groupValues[3].ifEmpty { "00" }
            "[$min:$sec.$frac]"
        }
        out = colonMsLineTagRegex.replace(out) { m ->
            val min = m.groupValues[1].padStart(2, '0')
            "[${min}:${m.groupValues[2]}.${m.groupValues[3]}]"
        }
        out = singleDigitAngleTagRegex.replace(out) { m ->
            val min = m.groupValues[1].padStart(2, '0')
            val sec = m.groupValues[2]
            val frac = m.groupValues[3].ifEmpty { "00" }
            "<$min:$sec.$frac>"
        }
        out = colonMsAngleTagRegex.replace(out) { m ->
            val min = m.groupValues[1].padStart(2, '0')
            "<${min}:${m.groupValues[2]}.${m.groupValues[3]}>"
        }

        val lineMatch = leadingBracketRegex.matchEntire(out.trim()) ?: return out
        val lineTimeStr = lineMatch.groupValues[2]
        var body = lineMatch.groupValues[3]

        // Convert inline word timestamps written as `[mm:ss.xx]` (e.g. `[00:12.00]word [00:12.40]next`) into `<mm:ss.xx>`
        val innerSquareTags = innerBracketWordRegex.findAll(body).toList()
        if (innerSquareTags.isNotEmpty() && body.any { !it.isWhitespace() && it != '[' && it != ']' }) {
            body = innerBracketWordRegex.replace(body) { m -> "<${m.groupValues[1]}>" }
        }

        // If the line uses inline `<mm:ss.xx>` word tags, ensure the leading text before the first
        // `<...>` tag inherits `<lineTimeStr>` so the first word isn't dropped from KaraokeLine.
        val firstAngle = angleTagRegex.find(body)
        if (firstAngle != null && firstAngle.range.first > 0) {
            body = "<$lineTimeStr>$body"
        }

        return "[$lineTimeStr]$body"
    }

    private fun preprocessForWordSync(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("<tt", ignoreCase = true) || trimmed.startsWith("<?xml", ignoreCase = true)) {
            return raw
        }
        return raw.lineSequence().joinToString("\n", transform = ::prepareLineForWordSync)
    }

    private fun normalizeLineAndSyllableTimings(lines: List<ISyncedLine>, durationMs: Long): List<ISyncedLine> {
        // TTML can contain missing, negative, or wildly out-of-range clock values. Keep
        // arithmetic away from Int overflow before handing timings to the Compose renderer.
        val maxTime = Int.MAX_VALUE - 10_000
        val safeDuration = durationMs.coerceIn(1L, maxTime.toLong()).toInt()
        return lines.mapIndexed { index, line ->
            val start = line.start.coerceIn(0, maxTime - 5_000)
            val nextStart = lines.getOrNull(index + 1)?.start?.coerceIn(start + 400, maxTime)
            val fallbackEnd = (nextStart ?: maxOf(safeDuration, start + 4_000)).coerceIn(start + 400, maxTime)
            val resolvedEnd = if (line.end > start) line.end.coerceIn(start + 1, maxTime) else fallbackEnd
            when (line) {
                is SyncedLine -> line.copy(start = start, end = resolvedEnd)
                is KaraokeLine.MainKaraokeLine -> {
                    val fixedSyllables = normalizeSyllables(line.syllables, start, resolvedEnd)
                    val fixedStart = fixedSyllables.firstOrNull()?.start ?: start
                    val fixedEnd = fixedSyllables.lastOrNull()?.end?.coerceAtLeast(fixedStart + 100) ?: resolvedEnd
                    line.copy(syllables = fixedSyllables, start = fixedStart, end = fixedEnd)
                }
                is KaraokeLine.AccompanimentKaraokeLine -> {
                    val fixedSyllables = normalizeSyllables(line.syllables, start, resolvedEnd)
                    val fixedStart = fixedSyllables.firstOrNull()?.start ?: start
                    val fixedEnd = fixedSyllables.lastOrNull()?.end?.coerceAtLeast(fixedStart + 100) ?: resolvedEnd
                    line.copy(syllables = fixedSyllables, start = fixedStart, end = fixedEnd)
                }
                else -> line
            }
        }
    }

    private fun normalizeSyllables(
        syllables: List<KaraokeSyllable>,
        lineStart: Int,
        lineEnd: Int,
    ): List<KaraokeSyllable> {
        if (syllables.isEmpty()) return syllables
        val out = ArrayList<KaraokeSyllable>(syllables.size)
        val safeLineStart = lineStart.coerceIn(0, Int.MAX_VALUE - 10_001)
        val safeLineEnd = lineEnd.coerceIn(safeLineStart + 100, Int.MAX_VALUE - 10_000)
        var cursor = safeLineStart
        for (i in syllables.indices) {
            val s = syllables[i]
            val sStart = s.start.coerceIn(cursor.coerceAtMost(safeLineEnd - 80), safeLineEnd - 80)
            val nextStart = syllables.getOrNull(i + 1)?.start?.coerceIn(sStart, safeLineEnd)
            val defaultEnd = (nextStart ?: safeLineEnd).coerceIn(sStart + 80, safeLineEnd)
            val sEnd = if (s.end > sStart) s.end.coerceIn(sStart + 1, safeLineEnd) else defaultEnd
            out += s.copy(start = sStart, end = sEnd)
            cursor = sStart
        }
        return out
    }

    fun extractPlainText(line: ISyncedLine): String = when (line) {
        is SyncedLine -> line.content
        is KaraokeLine -> line.syllables.joinToString("") { it.content }
        else -> ""
    }
}

/**
 * Produces a Compose snapshot [State<Int>] interpolated at display frame rate while playing so
 * `KaraokeLyricsView` (which remembers its `currentPosition` lambda once and reads it inside
 * `derivedStateOf`) tracks playback in real time without parent recomposition.
 */
@Composable
fun rememberSmoothPlaybackPositionMs(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
): State<Int> {
    // Isolate the karaoke ticker and avoid driving a full text/blur pass at 40+ fps.
    // 30 fps still keeps syllable highlighting fluid while leaving time for rendering.
    val refreshDelay = if (LocalPerformanceMode.current) 52L else 33L
    val positionState = remember { mutableIntStateOf(positionMs.coerceAtLeast(0L).toInt()) }
    LaunchedEffect(positionMs, durationMs, isPlaying, refreshDelay) {
        val clampedStart = if (durationMs > 0L) {
            positionMs.coerceIn(0L, durationMs)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        positionState.intValue = clampedStart.toInt()
        if (!isPlaying) return@LaunchedEffect
        val anchorMs = android.os.SystemClock.elapsedRealtime()
        while (true) {
            delay(refreshDelay)
            val elapsedMs = android.os.SystemClock.elapsedRealtime() - anchorMs
            val current = (clampedStart + elapsedMs).coerceAtMost(if (durationMs > 0L) durationMs else Int.MAX_VALUE.toLong())
            positionState.intValue = current.toInt()
            if (durationMs > 0L && current >= durationMs) break
        }
    }
    return positionState
}

/**
 * Shared wrapper around `accompanist-lyrics-ui`'s [KaraokeLyricsView] adapted to Material You
 * typography, colors, and click-to-seek / long-press-to-copy interactions.
 */
internal data class LyricDisplayEntry(
    val start: Int, val end: Int, val lineIndex: Int?, val intro: Boolean = false,
)

// Build vocal intervals first so simultaneous voices do not create false breaks.
internal fun lyricDisplayTimeline(lyrics: SyncedLyrics): List<LyricDisplayEntry> {
    val lines = lyrics.lines
    if (lines.isEmpty()) return emptyList()
    val nextStarts = arrayOfNulls<Int>(lines.size)
    var nextDistinct: Int? = null
    for (index in lines.indices.reversed()) {
        if (index + 1 < lines.size && lines[index + 1].start > lines[index].start) {
            nextDistinct = lines[index + 1].start
        }
        nextStarts[index] = nextDistinct
    }
    val vocals = ArrayList<LyricDisplayEntry>(lines.size)
    for ((index, line) in lines.withIndex()) {
        val text = AccompanistLyricsParser.extractPlainText(line).trim()
        if (text.isEmpty()) continue
        val next = nextStarts[index]
        val estimated = (line.start.toLong() + (text.split(' ').count { it.isNotBlank() } * 320L + 900L)
            .coerceIn(1400L, 4500L)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val sharesStart = (index > 0 && lines[index - 1].start == line.start) ||
            (index + 1 < lines.size && lines[index + 1].start == line.start)
        val end = when {
            sharesStart && line.end - line.start <= 500 && next != null -> estimated.coerceAtMost(next)
            line.end > line.start && (next == null || line.end < next - 500 || line.end > next + 500) -> line.end
            next != null && next - line.start >= 8000 -> estimated.coerceAtMost(next)
            line.end > line.start -> line.end
            next != null -> next
            else -> estimated
        }
        vocals.add(LyricDisplayEntry(line.start, end.coerceAtLeast(line.start + 1), index))
    }
    if (vocals.isEmpty()) return emptyList()
    val entries = ArrayList<LyricDisplayEntry>(vocals.size + 8)
    entries.addAll(vocals)
    var coveredUntil = 0
    for (voice in vocals.sortedBy { it.start }) {
        if (voice.start - coveredUntil >= 5000) {
            entries.add(LyricDisplayEntry(coveredUntil, voice.start, null, coveredUntil == 0))
        }
        coveredUntil = maxOf(coveredUntil, voice.end)
    }
    return entries.sortedWith(compareBy<LyricDisplayEntry> { it.start }.thenBy { it.lineIndex ?: Int.MAX_VALUE })
}

internal fun lyricDisplayIndexAt(entries: List<LyricDisplayEntry>, position: Int): Int {
    if (entries.isEmpty()) return -1
    var low = 0
    var high = entries.size
    while (low < high) {
        val middle = (low + high) ushr 1
        if (entries[middle].start <= position) low = middle + 1 else high = middle
    }
    val latestStarted = low - 1
    var index = latestStarted
    while (index >= 0 && entries[index].start <= position) {
        if (position < entries[index].end) return index
        index--
    }
    return latestStarted
}

internal fun visibleLyricEntries(entries: List<LyricDisplayEntry>, position: Int): List<LyricDisplayEntry> =
    entries.filter { it.lineIndex != null || position >= it.start && position < it.end }

internal fun visibleLyricIndexAt(entries: List<LyricDisplayEntry>, position: Int): Int {
    val visible = visibleLyricEntries(entries, position)
    return lyricDisplayIndexAt(visible, position).coerceAtLeast(0)
}

private fun lyricGraphemes(text: String): List<String> {
    val iterator = java.text.BreakIterator.getCharacterInstance(java.util.Locale.ROOT)
    iterator.setText(text)
    val result = ArrayList<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != java.text.BreakIterator.DONE) {
        result.add(text.substring(start, end))
        start = end
        end = iterator.next()
    }
    return result
}

@Composable
private fun InstrumentalDots(entry: LyricDisplayEntry, position: Int, color: Color, align: TextAlign) {
    val progress = ((position - entry.start).toFloat() / (entry.end - entry.start).coerceAtLeast(1))
        .coerceIn(0f, 1f) * 3f
    val alignment = when (align) {
        TextAlign.Center -> Alignment.Center
        TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), contentAlignment = alignment) {
        Row(
            modifier = Modifier.semantics {
                contentDescription = if (entry.intro) "Introducción instrumental" else "Intermedio instrumental"
            },
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                val filled = (progress - index).coerceIn(0f, 1f)
                Box(Modifier.size(12.dp).background(color.copy(alpha = 0.25f + 0.75f * filled), CircleShape))
            }
        }
    }
}

@Composable
fun AccompanistKaraokeLyricsView(
    lyrics: SyncedLyrics,
    currentPositionMs: () -> Int,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    normalLineTextStyle: TextStyle = MaterialTheme.typography.headlineMedium.copy(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        textMotion = TextMotion.Animated,
    ),
    accompanimentLineTextStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        textMotion = TextMotion.Animated,
    ),
    useBlurEffect: Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && LocalLyricsBlur.current && !LocalPerformanceMode.current,
    paragraphMode: Boolean = LocalLyricsParagraphMode.current,
    blendMode: BlendMode = BlendMode.SrcOver,
    offset: Dp = 28.dp,
    blurDelta: Float = 4.8f,
    textAlign: TextAlign = TextAlign.Start,
) {
    val context = LocalContext.current
    val performance = LocalPerformanceMode.current
    val entries = remember(lyrics) { lyricDisplayTimeline(lyrics) }
    val activeMarker by remember(entries, currentPositionMs) {
        derivedStateOf {
            val position = currentPositionMs()
            val candidate = entries.getOrNull(lyricDisplayIndexAt(entries, position))
            candidate?.takeIf { it.lineIndex == null && position < it.end }
        }
    }
    val visible = remember(entries, activeMarker) {
        entries.filter { it.lineIndex != null || it == activeMarker }
    }
    val active by remember(visible, currentPositionMs) {
        derivedStateOf { lyricDisplayIndexAt(visible, currentPositionMs()) }
    }
    androidx.compose.runtime.LaunchedEffect(active, visible) {
        if (active >= 0 && visible.isNotEmpty()) {
            val viewport = listState.layoutInfo.viewportSize.height
            val target = (viewport * 0.08f).toInt()
            if (performance) {
                listState.scrollToItem(active, -target)
            } else {
                // animateScrollToItem also handles the final lyric, which may be outside the
                // visible window and cannot be reached by scrolling only its measured offset.
                listState.animateScrollToItem(active, scrollOffset = -target)
            }
        }
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, top = 24.dp, end = 12.dp, bottom = 220.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(visible) { index, entry ->
            val highlighted by remember(entry, currentPositionMs) {
                derivedStateOf { currentPositionMs() in entry.start until entry.end }
            }
            val line = entry.lineIndex?.let { lyrics.lines[it] }
            if (line == null) {
                if (highlighted) {
                    InstrumentalDots(entry, currentPositionMs(), textColor, textAlign)
                }
                return@itemsIndexed
            }
            val position = if (highlighted) currentPositionMs() else 0
            val distance = if (active < 0) 0 else kotlin.math.abs(index - active)
            val alpha by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (highlighted || active < 0) 1f else (0.68f - distance * 0.08f).coerceAtLeast(0.28f),
                animationSpec = if (performance) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(220), label = "lyric opacity")
            val scale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (highlighted) 1f else 0.94f,
                animationSpec = if (performance) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(220), label = "lyric scale")
            // Keep the blur radius stable between frames to avoid rebuilding render effects.
            val blur = if (useBlurEffect && !highlighted && active >= 0 && distance > 0)
                (blurDelta * if (distance == 1) 0.78f else 1.65f) else 0f
            val text = AccompanistLyricsParser.extractPlainText(line)
            val timedParts = remember(line, entry) {
                if (line is KaraokeLine && line.syllables.isNotEmpty()) {
                    line.syllables.map { Triple(lyricGraphemes(it.content), it.start, it.end) }
                } else listOf(Triple(lyricGraphemes(text), entry.start, entry.end))
            }
            val annotated = if (highlighted && !paragraphMode) androidx.compose.ui.text.buildAnnotatedString {
                for ((characters, start, end) in timedParts) {
                    val duration = (end - start).coerceAtLeast(1)
                    val fraction = ((position - start).toFloat() / duration).coerceIn(0f, 1f)
                    val filledCharacters = fraction * characters.size
                    characters.forEachIndexed { charIndex, character ->
                        val fill = (filledCharacters - charIndex).coerceIn(0f, 1f)
                        pushStyle(androidx.compose.ui.text.SpanStyle(
                            color = textColor.copy(alpha = 0.48f + 0.52f * fill)
                        ))
                        append(character)
                        pop()
                    }
                }
            } else androidx.compose.ui.text.AnnotatedString(text)
            val lineStyle = (if (line is KaraokeLine.AccompanimentKaraokeLine) accompanimentLineTextStyle else normalLineTextStyle)
                .copy(textAlign = textAlign)
            val lineModifier = Modifier.fillMaxWidth()
                .androidxLyricLayer(1f, scale)
                .lyricActions(line.start.toLong(), onSeekMs) {
                    if (text.isNotBlank()) {
                        copyTextToClipboard(context, text)
                        Toast.makeText(context, "Línea copiada al portapapeles", Toast.LENGTH_SHORT).show()
                    }
                }
            if (blur > 0f) {
                CachedBlurredLyric(text, lineStyle, textColor, textAlign, blur, alpha, lineModifier)
            } else {
                androidx.compose.material3.Text(
                    text = annotated,
                    modifier = lineModifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = lineStyle,
                    color = textColor.copy(alpha = alpha),
                    textAlign = textAlign,
                )
            }
        }
    }
}

/**
 * Bottom lyrics preview card displayed below the output/share/queue bar in the Now Playing screen.
 * Uses Material You colors + `accompanist-lyrics-core`/`lyrics-ui` with an expand-to-fullscreen button.
 */
@Composable
fun AccompanistLyricsPreviewCard(
    lyricsText: String?,
    title: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    lookupRunning: Boolean,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    onExpandFullscreen: () -> Unit,
    onFindLyrics: () -> Unit,
    onEditLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = contentColor.copy(alpha = 0.14f),
    lyricsAlignment: String = "LEFT",
) {
    val parsedLyrics by produceState(
        initialValue = AccompanistLyricsParser.cached(lyricsText, durationMs, title)
            ?: SyncedLyrics(emptyList(), title = title), lyricsText, durationMs, title,
    ) {
        value = withContext(Dispatchers.Default) {
            runCatching { AccompanistLyricsParser.parse(lyricsText, durationMs, title) }
                .getOrElse { SyncedLyrics(emptyList(), title = title) }
        }
    }
    val smoothPosState = rememberSmoothPlaybackPositionMs(positionMs, durationMs, isPlaying)
    val listState = remember(parsedLyrics) { LazyListState() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onExpandFullscreen),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatQuote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Letras",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                }

                FilledTonalIconButton(
                    onClick = onEditLyrics,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = contentColor.copy(alpha = 0.12f),
                        contentColor = contentColor,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar letras",
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.size(8.dp))
                FilledTonalIconButton(
                    onClick = onExpandFullscreen,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accentColor.copy(alpha = 0.22f),
                        contentColor = contentColor,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInFull,
                        contentDescription = "Expandir letras a pantalla completa",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (parsedLyrics.lines.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "No hay letras sincronizadas para esta pista",
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onFindLyrics,
                            enabled = !lookupRunning,
                        ) {
                            if (lookupRunning) {
                                BeatlydLoadingIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ManageSearch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(if (lookupRunning) "  Buscando…" else "  Buscar en línea")
                        }
                        OutlinedButton(onClick = onEditLyrics) {
                            Text("Editar", color = contentColor)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                ) {
                    AccompanistKaraokeLyricsView(
                        lyrics = parsedLyrics,
                        currentPositionMs = { smoothPosState.value },
                        onSeekMs = onSeek,
                        listState = listState,
                        textColor = contentColor,
                        textAlign = lyricsTextAlign(lyricsAlignment),
                        normalLineTextStyle = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textMotion = TextMotion.Animated,
                        ),
                        accompanimentLineTextStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textMotion = TextMotion.Animated,
                        ),
                        useBlurEffect = LocalLyricsBlur.current && !LocalPerformanceMode.current && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S,
                        blendMode = BlendMode.SrcOver,
                        offset = 14.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Letras", text))
}

private fun Modifier.lyricBlur(radius: Dp): Modifier = this.then(this.blur(radius))

private fun Modifier.androidxLyricLayer(alpha: Float, scale: Float): Modifier =
    this.graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.lyricActions(start: Long, seek: (Long) -> Unit, copy: () -> Unit): Modifier =
    this.combinedClickable(onClick = { if (start >= 0) seek(start) }, onLongClick = copy)
