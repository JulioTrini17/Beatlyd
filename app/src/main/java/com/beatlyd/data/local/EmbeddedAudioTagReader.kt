package com.beatlyd.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

/**
 * Reads embedded audio tags directly from the container header (`ID3v2.2`/`2.3`/`2.4`,
 * `FLAC`/`Ogg` Vorbis Comments, and `MP4`/`M4A` `ilst` atoms) with strict UTF-8 / BOM-aware UTF-16 /
 * Windows-1252 / ISO-8859-1 decoding and multi-value tag preservation (`\u0000`-delimited or
 * repeated `TPE1`/`ARTIST` tags), falling back to [MediaMetadataRetriever] when needed.
 */
object EmbeddedAudioTagReader {
    data class EmbeddedTags(
        val title: String? = null,
        val artist: String? = null,
        val album: String? = null,
        val albumArtist: String? = null,
        val composer: String? = null,
        val genre: String? = null,
        val trackNumber: Int? = null,
        val discNumber: Int? = null,
        val year: Int? = null,
    )

    private const val MAX_HEADER_BYTES = 256 * 1024
    private val windows1252: Charset = Charset.forName("windows-1252")

    /** Reads container header tags without invoking MediaMetadataRetriever (fast enough for every track during scan). */
    fun readFast(context: Context, contentUri: Uri): EmbeddedTags {
        val header = readHeaderBytes(context, contentUri) ?: return EmbeddedTags()
        if (header.size >= 10 && header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) {
            return parseId3v2Frames(header)
        }
        if (header.size >= 4 && header[0] == 'f'.code.toByte() && header[1] == 'L'.code.toByte() && header[2] == 'a'.code.toByte() && header[3] == 'C'.code.toByte()) {
            return parseFlacVorbisComments(header)
        }
        if (header.size >= 4 && header[0] == 'O'.code.toByte() && header[1] == 'g'.code.toByte() && header[2] == 'g'.code.toByte() && header[3] == 'S'.code.toByte()) {
            return parseOggVorbisComments(header)
        }
        if (header.size >= 8 && header[4] == 'f'.code.toByte() && header[5] == 't'.code.toByte() && header[6] == 'y'.code.toByte() && header[7] == 'p'.code.toByte()) {
            val tags = parseMp4IlstAtoms(header)
            val ilst = indexOfSubarray(header, "ilst".toByteArray(StandardCharsets.US_ASCII))
            val complete = ilst >= 4 && bigEndianInt(header, ilst - 4).let { it >= 8 && it <= header.size - ilst + 4 }
            if (complete) return tags
            return readMp4MovieAtom(context, contentUri)?.let(::parseMp4IlstAtoms) ?: tags
        }
        return EmbeddedTags()
    }

    /**
     * Reads binary ID3v2 `SYLT` synchronized lyrics frames (which Android/Media3 skips) and formats
     * multi-syllable or line-level timestamps cleanly into Enhanced LRC (`[mm:ss.xxx]<mm:ss.xxx>word`).
     */
    fun readSynchronizedLyrics(context: Context, contentUri: Uri): String? {
        val header = readHeaderBytes(context, contentUri) ?: return null
        if (header.size < 10 || header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
            return null
        }
        val majorVersion = header[3].toInt() and 0xFF
        if (majorVersion !in 3..4) return null
        val flags = header[5].toInt() and 0xFF
        val declaredSize = syncSafeInt(header, 6)
        val endOffset = (10 + declaredSize).coerceAtMost(header.size)
        var offset = 10
        if ((flags and 0x40) != 0 && offset + 4 <= endOffset) {
            val extSize = if (majorVersion == 4) syncSafeInt(header, offset) else bigEndianInt(header, offset)
            if (extSize >= 4) offset += if (majorVersion == 4) extSize else (4 + extSize)
        }
        while (offset + 10 <= endOffset) {
            if (header[offset] == 0.toByte()) break
            val frameId = String(header, offset, 4, StandardCharsets.US_ASCII)
            if (!frameId.all { it in 'A'..'Z' || it in '0'..'9' }) break
            val frameSize = if (majorVersion == 4) syncSafeInt(header, offset + 4) else bigEndianInt(header, offset + 4)
            if (frameSize <= 0 || offset + 10 + frameSize > endOffset) break
            if (frameId == "SYLT" && frameSize > 7) {
                decodeId3SyltFrame(header, offset + 10, frameSize)?.let { return it }
            }
            offset += 10 + frameSize
        }
        return null
    }

    private fun decodeId3SyltFrame(data: ByteArray, start: Int, length: Int): String? {
        val end = start + length
        val encoding = data[start].toInt() and 0xFF
        // Header: encoding (1) + lang (3) + timestampFormat (1) + contentType (1) + null-terminated contentDescriptor
        if (start + 6 >= end) return null
        val timestampFormat = data[start + 4].toInt() and 0xFF
        if (timestampFormat != 2) return null // 2 = milliseconds
        var cursor = skipNullTerminatedString(data, start + 6, end, encoding) ?: return null
        val entries = ArrayList<Pair<Long, String>>()
        while (cursor < end) {
            val textEnd = findNullTerminator(data, cursor, end, encoding) ?: end
            val rawText = if (textEnd > cursor) {
                decodeId3Slice(data.copyOfRange(cursor, textEnd), encoding)
            } else {
                ""
            }
            cursor = textEnd + if (encoding == 1 || encoding == 2) 2 else 1
            if (cursor + 4 > end) break
            val tsMs = bigEndianInt(data, cursor).toLong() and 0xFFFFFFFFL
            cursor += 4
            entries += tsMs to rawText
        }
        if (entries.isEmpty()) return null

        // Group syllables into lines whenever an entry contains or starts with newline
        val lines = ArrayList<List<Pair<Long, String>>>()
        var currentLine = ArrayList<Pair<Long, String>>()
        for ((ts, txt) in entries) {
            val cleaned = MetadataTextNormalizer.clean(txt.replace("\r\n", "\n").replace('\r', '\n')) ?: txt
            if (cleaned.startsWith('\n') && currentLine.isNotEmpty()) {
                lines += currentLine
                currentLine = ArrayList()
            }
            val body = cleaned.trim('\n')
            if (body.isNotEmpty()) currentLine += ts to body
            if (cleaned.endsWith('\n') && currentLine.isNotEmpty()) {
                lines += currentLine
                currentLine = ArrayList()
            }
        }
        if (currentLine.isNotEmpty()) lines += currentLine
        if (lines.isEmpty()) return null

        val sb = StringBuilder()
        val hasWordSegments = lines.any { it.size > 1 }
        for (line in lines) {
            val lineStart = line.first().first
            sb.append('[').append(formatLrcMs(lineStart)).append(']')
            if (hasWordSegments) {
                for ((idx, seg) in line.withIndex()) {
                    val text = if (idx > 0 && !seg.second.startsWith(' ')) " ${seg.second}" else seg.second
                    sb.append('<').append(formatLrcMs(seg.first)).append('>').append(text)
                }
            } else {
                sb.append(line.joinToString(" ") { it.second })
            }
            sb.append('\n')
        }
        return sb.toString().trim().takeIf(String::isNotBlank)
    }

    private fun skipNullTerminatedString(data: ByteArray, start: Int, end: Int, encoding: Int): Int? {
        val nullPos = findNullTerminator(data, start, end, encoding) ?: return null
        return nullPos + if (encoding == 1 || encoding == 2) 2 else 1
    }

    private fun findNullTerminator(data: ByteArray, start: Int, end: Int, encoding: Int): Int? {
        var i = start
        if (encoding == 1 || encoding == 2) {
            while (i + 1 < end) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) return i
                i += 2
            }
        } else {
            while (i < end) {
                if (data[i] == 0.toByte()) return i
                i++
            }
        }
        return null
    }

    private fun decodeId3Slice(chunk: ByteArray, encoding: Int): String = when (encoding) {
        0 -> {
            val hasHighBit = chunk.any { (it.toInt() and 0x80) != 0 }
            if (hasHighBit) decodeStrictUtf8(chunk) ?: decodeLegacyEightBit(chunk)
            else String(chunk, StandardCharsets.ISO_8859_1)
        }
        1 -> decodeUtf16WithBomHint(chunk)
        2 -> String(chunk, StandardCharsets.UTF_16BE).removePrefix("\uFEFF")
        else -> decodeStrictUtf8(chunk) ?: decodeLegacyEightBit(chunk)
    }

    private fun formatLrcMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val min = safe / 60_000L
        val sec = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return "%02d:%02d.%03d".format(java.util.Locale.ROOT, min, sec, millis)
    }

    fun read(context: Context, contentUri: Uri): EmbeddedTags {
        val direct = readFast(context, contentUri)
        val retriever = MediaMetadataRetriever()
        val mmr = try {
            retriever.setDataSource(context, contentUri)
            EmbeddedTags(
                title = MetadataTextNormalizer.clean(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)),
                artist = MetadataTextNormalizer.cleanMultiValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
                    ?: MetadataTextNormalizer.cleanMultiValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)),
                album = MetadataTextNormalizer.clean(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)),
                albumArtist = MetadataTextNormalizer.cleanMultiValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)),
                composer = MetadataTextNormalizer.cleanMultiValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)),
                genre = MetadataTextNormalizer.cleanMultiValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)),
                year = tagYear(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)),
            )
        } catch (_: RuntimeException) {
            EmbeddedTags()
        } finally {
            runCatching { retriever.release() }
        }

        return EmbeddedTags(
            title = pickBetter(direct.title, mmr.title),
            artist = pickBetterArtist(direct.artist, mmr.artist),
            album = pickBetter(direct.album, mmr.album),
            albumArtist = pickBetterArtist(direct.albumArtist, mmr.albumArtist),
            composer = pickBetter(direct.composer, mmr.composer),
            genre = pickBetter(direct.genre, mmr.genre),
            year = direct.year ?: mmr.year,
            trackNumber = direct.trackNumber,
            discNumber = direct.discNumber,
        )
    }

    private fun pickBetter(preferred: String?, fallback: String?): String? = when {
        preferred != null && !MetadataTextNormalizer.looksCorrupted(preferred) &&
            MetadataTextNormalizer.textQualityScore(preferred) >= MetadataTextNormalizer.textQualityScore(fallback) -> preferred
        fallback != null && !MetadataTextNormalizer.looksCorrupted(fallback) -> fallback
        else -> preferred ?: fallback
    }

    private fun pickBetterArtist(preferred: String?, fallback: String?): String? {
        if (preferred.isNullOrBlank()) return fallback
        if (fallback.isNullOrBlank()) return preferred
        val preferredCount = ArtistCreditParser.parse(preferred).size
        val fallbackCount = ArtistCreditParser.parse(fallback).size
        return when {
            preferredCount > fallbackCount && !MetadataTextNormalizer.looksCorrupted(preferred) -> preferred
            fallbackCount > preferredCount && !MetadataTextNormalizer.looksCorrupted(fallback) -> fallback
            else -> pickBetter(preferred, fallback)
        }
    }

    // MP4 files often place moov after the audio data. Seek over top-level atoms instead
    // of reading the entire file or assuming ilst is in the first header buffer.
    private fun readMp4MovieAtom(context: Context, uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { asset ->
            java.io.FileInputStream(asset.fileDescriptor).use { stream ->
                val channel = stream.channel
                val base = asset.startOffset
                val end = if (asset.length >= 0) base + asset.length else channel.size()
                var offset = base
                val prefix = ByteArray(8)
                var count = 0
                while (offset + 8 <= end && count++ < 4096) {
                    channel.position(offset)
                    val buffer = ByteBuffer.wrap(prefix)
                    while (buffer.hasRemaining() && channel.read(buffer) > 0) Unit
                    if (buffer.hasRemaining()) break
                    var size = bigEndianInt(prefix, 0).toLong() and 0xffffffffL
                    val type = String(prefix, 4, 4, StandardCharsets.US_ASCII)
                    var headerSize = 8
                    if (size == 1L) {
                        val extended = ByteBuffer.allocate(8)
                        while (extended.hasRemaining() && channel.read(extended) > 0) Unit
                        if (extended.hasRemaining()) break
                        extended.flip()
                        size = extended.long
                        headerSize = 16
                    } else if (size == 0L) size = end - offset
                    if (size < headerSize || size > end - offset) break
                    if (type == "moov" && size <= 8 * 1024 * 1024) {
                        val bytes = ByteArray(size.toInt())
                        channel.position(offset)
                        val body = ByteBuffer.wrap(bytes)
                        while (body.hasRemaining() && channel.read(body) > 0) Unit
                        if (!body.hasRemaining()) return@runCatching bytes
                    }
                    offset += size
                }
            }
        }
        null
    }.getOrNull()

    private fun readHeaderBytes(context: Context, uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            readUpTo(stream, MAX_HEADER_BYTES)
        }
    }.getOrNull()

    private fun readUpTo(stream: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val count = stream.read(buffer, total, maxBytes - total)
            if (count <= 0) break
            total += count
        }
        return if (total == buffer.size) buffer else buffer.copyOf(total)
    }

    // -------------------------------------------------------------------------
    // ID3v2.2 / v2.3 / v2.4
    // -------------------------------------------------------------------------

    private fun parseId3v2Frames(headerAndBody: ByteArray): EmbeddedTags {
        if (headerAndBody.size < 10) return EmbeddedTags()
        val majorVersion = headerAndBody[3].toInt() and 0xFF
        if (majorVersion !in 2..4) return EmbeddedTags()
        val flags = headerAndBody[5].toInt() and 0xFF
        val declaredSize = syncSafeInt(headerAndBody, 6)
        val endOffset = (10 + declaredSize).coerceAtMost(headerAndBody.size)
        var offset = 10

        // Skip optional v2.3/v2.4 extended header if present
        if (majorVersion >= 3 && (flags and 0x40) != 0 && offset + 4 <= endOffset) {
            val extSize = if (majorVersion == 4) syncSafeInt(headerAndBody, offset) else bigEndianInt(headerAndBody, offset)
            if (extSize >= 4) {
                offset += if (majorVersion == 4) extSize else (4 + extSize)
            }
        }

        val frameValues = HashMap<String, MutableList<String>>(8)
        while (offset < endOffset) {
            if (headerAndBody[offset] == 0.toByte()) break
            if (majorVersion == 2) {
                if (offset + 6 > endOffset) break
                val shortId = String(headerAndBody, offset, 3, StandardCharsets.US_ASCII)
                if (!shortId.all { it in 'A'..'Z' || it in '0'..'9' }) break
                val frameSize = ((headerAndBody[offset + 3].toInt() and 0xFF) shl 16) or
                    ((headerAndBody[offset + 4].toInt() and 0xFF) shl 8) or
                    (headerAndBody[offset + 5].toInt() and 0xFF)
                if (frameSize <= 0 || offset + 6 + frameSize > endOffset) break
                val mappedId = V2_TO_V3_FRAME_MAP[shortId]
                if (mappedId != null && frameSize > 1) {
                    val values = decodeId3TextValues(headerAndBody, offset + 6, frameSize)
                    if (values.isNotEmpty()) frameValues.getOrPut(mappedId, ::mutableListOf).addAll(values)
                }
                offset += 6 + frameSize
            } else {
                if (offset + 10 > endOffset) break
                val frameId = String(headerAndBody, offset, 4, StandardCharsets.US_ASCII)
                if (!frameId.all { it in 'A'..'Z' || it in '0'..'9' }) break
                val frameSize = if (majorVersion == 4) {
                    syncSafeInt(headerAndBody, offset + 4)
                } else {
                    bigEndianInt(headerAndBody, offset + 4)
                }
                if (frameSize <= 0 || offset + 10 + frameSize > endOffset) break
                if (frameId in TARGET_FRAMES && frameSize > 1) {
                    val values = decodeId3TextValues(headerAndBody, offset + 10, frameSize)
                    if (values.isNotEmpty()) frameValues.getOrPut(frameId, ::mutableListOf).addAll(values)
                }
                offset += 10 + frameSize
            }
        }

        fun joined(key: String): String? = frameValues[key]
            ?.mapNotNull { MetadataTextNormalizer.clean(it) }
            ?.distinctBy(MetadataTextNormalizer::searchKey)
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("; ")

        return EmbeddedTags(
            year = tagYear(joined("TDRC") ?: joined("TYER")),
            trackNumber = tagNumber(joined("TRCK")),
            discNumber = tagNumber(joined("TPOS")),
            title = joined("TIT2"),
            artist = joined("TPE1"),
            album = joined("TALB"),
            albumArtist = joined("TPE2"),
            composer = joined("TCOM"),
            genre = frameValues["TCON"]
                ?.mapNotNull { MetadataTextNormalizer.clean(normalizeId3v1GenreToken(it)) }
                ?.distinctBy(MetadataTextNormalizer::searchKey)
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString("; "),
        )
    }

    /**
     * Decodes a text frame while preserving internal NUL delimiters (`\u0000` in UTF-8/ISO-8859-1 or
     * double `\u0000\u0000` in UTF-16) as separate multi-value strings.
     */
    private fun decodeId3TextValues(data: ByteArray, start: Int, length: Int): List<String> {
        if (length <= 1) return emptyList()
        val encoding = data[start].toInt() and 0xFF
        val payloadStart = start + 1
        val payloadEnd = trimTrailingNulls(data, payloadStart, start + length, encoding)
        if (payloadEnd <= payloadStart) return emptyList()
        val slice = data.copyOfRange(payloadStart, payloadEnd)

        val chunks: List<ByteArray> = if (encoding == 1 || encoding == 2) {
            splitUtf16NullChunks(slice)
        } else {
            splitSingleByteNullChunks(slice)
        }

        return chunks.mapNotNull { chunk ->
            if (chunk.isEmpty()) return@mapNotNull null
            val decoded = when (encoding) {
                0 -> {
                    val hasHighBit = chunk.any { (it.toInt() and 0x80) != 0 }
                    if (hasHighBit) {
                        decodeStrictUtf8(chunk) ?: decodeLegacyEightBit(chunk)
                    } else {
                        String(chunk, StandardCharsets.ISO_8859_1)
                    }
                }
                1 -> decodeUtf16WithBomHint(chunk)
                2 -> String(chunk, StandardCharsets.UTF_16BE).removePrefix("\uFEFF")
                3 -> decodeStrictUtf8(chunk) ?: decodeLegacyEightBit(chunk)
                else -> decodeStrictUtf8(chunk) ?: decodeLegacyEightBit(chunk)
            }
            MetadataTextNormalizer.clean(decoded)
        }
    }

    private fun decodeUtf16WithBomHint(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) {
                return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16LE).removePrefix("\uFEFF")
            }
            if (b0 == 0xFE && b1 == 0xFF) {
                return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE).removePrefix("\uFEFF")
            }
        }
        val charset = if (hasUtf16LittleEndianSignature(bytes)) StandardCharsets.UTF_16LE else StandardCharsets.UTF_16
        return String(bytes, charset).removePrefix("\uFEFF")
    }

    private fun hasUtf16LittleEndianSignature(bytes: ByteArray): Boolean {
        val inspected = minOf(bytes.size, 64)
        if (inspected < 4) return false
        var oddNulls = 0
        var evenNulls = 0
        for (i in 0 until inspected) {
            if (bytes[i] == 0.toByte()) {
                if (i % 2 == 0) evenNulls++ else oddNulls++
            }
        }
        return oddNulls > evenNulls * 2 && oddNulls >= 2
    }

    private fun splitSingleByteNullChunks(slice: ByteArray): List<ByteArray> {
        val out = ArrayList<ByteArray>(2)
        var start = 0
        for (i in slice.indices) {
            if (slice[i] == 0.toByte()) {
                if (i > start) out += slice.copyOfRange(start, i)
                start = i + 1
            }
        }
        if (start < slice.size) out += slice.copyOfRange(start, slice.size)
        return out
    }

    private fun splitUtf16NullChunks(slice: ByteArray): List<ByteArray> {
        val out = ArrayList<ByteArray>(2)
        var start = 0
        var i = 0
        while (i + 1 < slice.size) {
            if (slice[i] == 0.toByte() && slice[i + 1] == 0.toByte()) {
                if (i > start) out += slice.copyOfRange(start, i)
                i += 2
                start = i
            } else {
                i += 2
            }
        }
        if (start < slice.size) out += slice.copyOfRange(start, slice.size)
        return out
    }

    private fun trimTrailingNulls(data: ByteArray, start: Int, end: Int, encoding: Int): Int {
        var cursor = end
        if (encoding == 1 || encoding == 2) {
            while (cursor - start >= 2 && data[cursor - 1] == 0.toByte() && data[cursor - 2] == 0.toByte()) {
                cursor -= 2
            }
        } else {
            while (cursor > start && data[cursor - 1] == 0.toByte()) {
                cursor--
            }
        }
        return cursor
    }

    // -------------------------------------------------------------------------
    // FLAC & Ogg Vorbis/Opus Comments
    // -------------------------------------------------------------------------

    private fun parseFlacVorbisComments(data: ByteArray): EmbeddedTags {
        var offset = 4
        while (offset + 4 <= data.size) {
            val headerByte = data[offset].toInt() and 0xFF
            val isLast = (headerByte and 0x80) != 0
            val blockType = headerByte and 0x7F
            val blockSize = ((data[offset + 1].toInt() and 0xFF) shl 16) or
                ((data[offset + 2].toInt() and 0xFF) shl 8) or
                (data[offset + 3].toInt() and 0xFF)
            offset += 4
            if (blockSize < 0 || offset + blockSize > data.size) break
            if (blockType == 4) {
                return parseVorbisCommentBlock(data, offset, offset + blockSize)
            }
            offset += blockSize
            if (isLast) break
        }
        return EmbeddedTags()
    }

    private fun parseOggVorbisComments(data: ByteArray): EmbeddedTags {
        // Search for Vorbis comment packet marker: "\x03vorbis" or "OpusTags"
        val vorbisMarker = "\u0003vorbis".toByteArray(StandardCharsets.US_ASCII)
        val opusMarker = "OpusTags".toByteArray(StandardCharsets.US_ASCII)
        val vorbisIdx = indexOfSubarray(data, vorbisMarker)
        if (vorbisIdx >= 0) {
            return parseVorbisCommentBlock(data, vorbisIdx + vorbisMarker.size, data.size)
        }
        val opusIdx = indexOfSubarray(data, opusMarker)
        if (opusIdx >= 0) {
            return parseVorbisCommentBlock(data, opusIdx + opusMarker.size, data.size)
        }
        return EmbeddedTags()
    }

    private fun parseVorbisCommentBlock(data: ByteArray, start: Int, end: Int): EmbeddedTags {
        var cursor = start
        if (cursor + 4 > end) return EmbeddedTags()
        val vendorLen = littleEndianInt(data, cursor)
        cursor += 4
        if (vendorLen < 0 || cursor + vendorLen + 4 > end) return EmbeddedTags()
        cursor += vendorLen
        val count = littleEndianInt(data, cursor)
        cursor += 4
        if (count <= 0 || count > 2048) return EmbeddedTags()

        val fields = HashMap<String, MutableList<String>>(8)
        for (i in 0 until count) {
            if (cursor + 4 > end) break
            val commentLen = littleEndianInt(data, cursor)
            cursor += 4
            if (commentLen <= 0 || cursor + commentLen > end) break
            val commentBytes = data.copyOfRange(cursor, cursor + commentLen)
            cursor += commentLen
            val raw = decodeStrictUtf8(commentBytes) ?: decodeLegacyEightBit(commentBytes)
            val eqIdx = raw.indexOf('=')
            if (eqIdx > 0 && eqIdx < raw.lastIndex) {
                val key = raw.substring(0, eqIdx).trim().uppercase(java.util.Locale.ROOT)
                val value = MetadataTextNormalizer.clean(raw.substring(eqIdx + 1)) ?: continue
                fields.getOrPut(key, ::mutableListOf).add(value)
            }
        }

        fun joined(vararg keys: String): String? = keys
            .flatMap { fields[it].orEmpty() }
            .distinctBy(MetadataTextNormalizer::searchKey)
            .takeIf { it.isNotEmpty() }
            ?.joinToString("; ")

        return EmbeddedTags(
            year = tagYear(joined("DATE", "YEAR", "ORIGINALDATE")),
            trackNumber = tagNumber(joined("TRACKNUMBER", "TRACK")),
            discNumber = tagNumber(joined("DISCNUMBER", "DISC")),
            title = joined("TITLE"),
            artist = joined("ARTIST", "ARTISTS", "AUTHOR"),
            album = joined("ALBUM"),
            albumArtist = joined("ALBUMARTIST", "ALBUM ARTIST"),
            composer = joined("COMPOSER"),
            genre = joined("GENRE"),
        )
    }

    // -------------------------------------------------------------------------
    // MP4 / M4A `ilst` Atoms
    // -------------------------------------------------------------------------

    private fun parseMp4IlstAtoms(data: ByteArray): EmbeddedTags {
        val ilstMarker = "ilst".toByteArray(StandardCharsets.US_ASCII)
        val ilstIdx = indexOfSubarray(data, ilstMarker)
        if (ilstIdx < 4) return EmbeddedTags()
        val ilstSize = bigEndianInt(data, ilstIdx - 4)
        val ilstEnd = if (ilstSize > 8 && ilstIdx - 4 + ilstSize <= data.size) ilstIdx - 4 + ilstSize else data.size
        var cursor = ilstIdx + 4
        val values = HashMap<String, MutableList<String>>(8)
        val numbers = HashMap<String, Int>()

        while (cursor + 8 <= ilstEnd) {
            val atomSize = bigEndianInt(data, cursor)
            if (atomSize < 8 || cursor + atomSize > ilstEnd) break
            val atomType = String(data, cursor + 4, 4, StandardCharsets.ISO_8859_1)
            val mappedKey = when (atomType) {
                "\u00A9nam" -> "TITLE"
                "\u00A9ART" -> "ARTIST"
                "\u00A9alb" -> "ALBUM"
                "aART" -> "ALBUMARTIST"
                "trkn" -> "TRACKNUMBER"
                "disk" -> "DISCNUMBER"
                "\u00A9day" -> "DATE"
                "\u00A9wrt" -> "COMPOSER"
                "\u00A9gen", "gnre" -> "GENRE"
                else -> null
            }
            if (mappedKey != null) {
                var sub = cursor + 8
                val atomEnd = cursor + atomSize
                while (sub + 16 <= atomEnd) {
                    val dataAtomSize = bigEndianInt(data, sub)
                    if (dataAtomSize < 16 || sub + dataAtomSize > atomEnd) break
                    val subType = String(data, sub + 4, 4, StandardCharsets.US_ASCII)
                    if (subType == "data") {
                        val typeIndicator = bigEndianInt(data, sub + 8) and 0x00FFFFFF
                        val payload = data.copyOfRange(sub + 16, sub + dataAtomSize)
                        if (mappedKey == "TRACKNUMBER" || mappedKey == "DISCNUMBER") {
                            if (payload.size >= 4) {
                                val n = ((payload[2].toInt() and 255) shl 8) or (payload[3].toInt() and 255)
                                if (n > 0) numbers[mappedKey] = n
                            }
                            sub += dataAtomSize
                            continue
                        }
                        val text = when (typeIndicator) {
                            1 -> decodeStrictUtf8(payload) ?: decodeLegacyEightBit(payload)
                            2 -> String(payload, StandardCharsets.UTF_16BE)
                            else -> null
                        }
                        MetadataTextNormalizer.cleanMultiValue(text)?.let { cleaned ->
                            values.getOrPut(mappedKey, ::mutableListOf).add(cleaned)
                        }
                    }
                    sub += dataAtomSize
                }
            }
            cursor += atomSize
        }

        fun joined(key: String): String? = values[key]
            ?.distinctBy(MetadataTextNormalizer::searchKey)
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("; ")

        return EmbeddedTags(
            year = tagYear(joined("DATE")),
            trackNumber = numbers["TRACKNUMBER"],
            discNumber = numbers["DISCNUMBER"],
            title = joined("TITLE"),
            artist = joined("ARTIST"),
            album = joined("ALBUM"),
            albumArtist = joined("ALBUMARTIST"),
            composer = joined("COMPOSER"),
            genre = joined("GENRE"),
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun decodeStrictUtf8(bytes: ByteArray): String? = runCatching {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    }.getOrNull()

    private fun decodeLegacyEightBit(bytes: ByteArray): String {
        val hasUndefinedWin1252 = bytes.any { b ->
            val u = b.toInt() and 0xFF
            u == 0x81 || u == 0x8D || u == 0x8F || u == 0x90 || u == 0x9D
        }
        return String(bytes, if (hasUndefinedWin1252) StandardCharsets.ISO_8859_1 else windows1252)
    }

    private fun indexOfSubarray(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun syncSafeInt(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0x7F) shl 21) or
            ((data[offset + 1].toInt() and 0x7F) shl 14) or
            ((data[offset + 2].toInt() and 0x7F) shl 7) or
            (data[offset + 3].toInt() and 0x7F)

    private fun bigEndianInt(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun littleEndianInt(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun tagYear(value: String?): Int? = value?.trim()?.take(4)?.toIntOrNull()?.takeIf { it in 1000..2999 }

    private fun tagNumber(value: String?): Int? = value?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it > 0 }

    private fun normalizeId3v1GenreToken(raw: String): String {
        val match = Regex("^\\((\\d{1,3})\\)(.*)$").find(raw.trim()) ?: return raw
        val trailing = match.groupValues[2].trim()
        if (trailing.isNotEmpty()) return trailing
        val index = match.groupValues[1].toIntOrNull() ?: return raw
        return ID3V1_GENRES.getOrNull(index) ?: raw
    }

    private val TARGET_FRAMES = setOf("TIT2", "TPE1", "TALB", "TPE2", "TCOM", "TCON", "TRCK", "TPOS", "TYER", "TDRC")
    private val V2_TO_V3_FRAME_MAP = mapOf(
        "TT2" to "TIT2",
        "TRK" to "TRCK",
        "TPA" to "TPOS",
        "TYE" to "TYER",
        "TP1" to "TPE1",
        "TAL" to "TALB",
        "TP2" to "TPE2",
        "TCM" to "TCOM",
        "TCO" to "TCON",
    )
    private val ID3V1_GENRES = listOf(
        "Blues", "Classic Rock", "Country", "Dance", "Disco", "Funk", "Grunge", "Hip-Hop",
        "Jazz", "Metal", "New Age", "Oldies", "Other", "Pop", "R&B", "Rap", "Reggae",
        "Rock", "Techno", "Industrial", "Alternative", "Ska", "Death Metal", "Pranks",
        "Soundtrack", "Euro-Techno", "Ambient", "Trip-Hop", "Vocal", "Jazz+Funk", "Fusion",
        "Trance", "Classical", "Instrumental", "Acid", "House", "Game", "Sound Clip",
        "Gospel", "Noise", "AlternRock", "Bass", "Soul", "Punk", "Space", "Meditative",
        "Instrumental Pop", "Instrumental Rock", "Ethnic", "Gothic", "Darkwave",
        "Techno-Industrial", "Electronic", "Pop-Folk", "Eurodance", "Dream",
        "Southern Rock", "Comedy", "Cult", "Gangsta", "Top 40", "Christian Rap",
        "Pop/Funk", "Jungle", "Native American", "Cabaret", "New Wave", "Psychedelic",
        "Rave", "Showtunes", "Trailer", "Lo-Fi", "Tribal", "Acid Punk", "Acid Jazz",
        "Polka", "Retro", "Musical", "Rock & Roll", "Hard Rock",
    )
}
