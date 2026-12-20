package com.beatlyd.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.beatlyd.data.local.entity.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.ArrayDeque
import java.util.Locale
import kotlin.coroutines.coroutineContext

/** Streams a user-granted Storage Access Framework tree; works with folders MediaStore did not index. */
class FolderTreeScanner(context: Context) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    suspend fun scan(
        treeUri: Uri,
        scanStartedAtEpochMs: Long,
        excludedPathKeys: List<String> = emptyList(),
        knownSourcePathKeys: Set<String> = emptySet(),
        onProgress: (ScanProgress) -> Unit,
        onBatch: suspend (List<SongEntity>) -> Int,
    ): Int = withContext(Dispatchers.IO) {
        val rootDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val pending = ArrayDeque<Pair<String, String>>()
        pending.add(rootDocumentId to rootDocumentId.substringAfter(':').substringAfterLast('/'))
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val batch = ArrayList<SongEntity>(BATCH_SIZE)
        var processed = 0
        var imported = 0
        var currentFolder = rootDocumentId.substringAfter(':').ifBlank { "Carpeta seleccionada" }

        suspend fun persistBatch() {
            if (batch.isEmpty()) return
            val chunk = batch.toList()
            imported += onBatch(chunk)
            processed += chunk.size
            onProgress(ScanProgress(processed, 0, currentFolder))
            batch.clear()
        }

        onProgress(ScanProgress(currentFolder = currentFolder))
        while (pending.isNotEmpty()) {
            coroutineContext.ensureActive()
            val (parentDocumentId, folderName) = pending.removeFirst()
            val folderKey = SourcePathKey.fromDocumentId(parentDocumentId)
            if (excludedPathKeys.any { excluded -> folderKey == excluded || folderKey.startsWith("$excluded/") }) continue
            currentFolder = folderName.ifBlank { "Carpeta seleccionada" }
            val lyricsByTrackName = readSidecarLyrics(treeUri, parentDocumentId, excludedPathKeys)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
            val cursor = resolver.query(childrenUri, projection, null, null, null)
                ?: throw IllegalStateException("No se pudo leer la carpeta $currentFolder.")

            cursor.use { rows ->
                val idColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modifiedColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                while (rows.moveToNext()) {
                    coroutineContext.ensureActive()
                    val documentId = rows.getString(idColumn) ?: continue
                    val pathKey = SourcePathKey.fromDocumentId(documentId)
                    if (excludedPathKeys.any { excluded -> pathKey == excluded || pathKey.startsWith("$excluded/") }) continue
                    val displayName = rows.getString(nameColumn)?.trim().orEmpty()
                    val mimeType = rows.getString(mimeColumn).orEmpty()
                    if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending.addLast(documentId to displayName)
                        continue
                    }
                    if (!isAudioFile(displayName, mimeType) || rows.getLong(sizeColumn) <= 0L) continue
                    val relativeKey = SourcePathKey.fromDocumentId(documentId)
                    if (relativeKey in knownSourcePathKeys) continue

                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                    val metadata = readAudioMetadata(fileUri, displayName) ?: continue
                    val parentPath = documentId.substringBeforeLast('/', rootDocumentId.substringAfter(':'))
                    currentFolder = parentPath.substringAfter(':').ifBlank { folderName.ifBlank { "Carpeta seleccionada" } }
                    batch += SongEntity(
                        title = metadata.title,
                        albumTitle = metadata.album,
                        albumArtistDisplay = metadata.albumArtist,
                        composer = metadata.composer,
                        searchIndex = MetadataTextNormalizer.searchKey("${metadata.title} ${metadata.artist} ${metadata.album.orEmpty()}"),
                        artistDisplay = metadata.artist,
                        durationMs = metadata.durationMs,
                        trackNumber = metadata.trackNumber,
                        year = metadata.year,
                        mimeType = com.beatlyd.playback.detectAudioMime(resolver, fileUri, displayName, mimeType.ifBlank { resolver.getType(fileUri) }),
                        bitrate = metadata.bitrate,
                        sampleRate = metadata.sampleRate,
                        contentUri = fileUri.toString(),
                        dateAddedEpochMs = rows.getLong(modifiedColumn).takeIf { it > 0L } ?: scanStartedAtEpochMs,
                        dateModifiedEpochMs = rows.getLong(modifiedColumn).coerceAtLeast(0L),
                        lastScannedEpochMs = scanStartedAtEpochMs,
                        genreDisplay = GenreCreditParser.normalize(metadata.genre),
                        sourcePathKey = relativeKey,
                        lyricsText = lyricsByTrackName[displayName.substringBeforeLast('.', displayName).lowercase(Locale.ROOT)],
                    )
                    if (batch.size >= BATCH_SIZE) persistBatch()
                }
            }
            onProgress(ScanProgress(processed, 0, currentFolder))
        }
        persistBatch()
        imported
    }

    fun rootLastModified(treeUri: Uri): Long {
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return 0L
        val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId)
        return runCatching {
            resolver.query(rootUri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { rows ->
                if (rows.moveToFirst()) rows.getLong(0).coerceAtLeast(0L) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun readAudioMetadata(uri: Uri, fallbackName: String): AudioMetadata? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (duration <= 0L) return null
            val fallbackTitle = fallbackName.substringBeforeLast('.', fallbackName).ifBlank { fallbackName }
            val rawTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val rawArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val rawAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val rawAlbumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            val rawComposer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)
            val rawGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
            val bitrateRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
            val bitrateKbps = when {
                bitrateRaw != null && bitrateRaw >= 1_000 -> bitrateRaw / 1_000
                bitrateRaw != null && bitrateRaw > 0 -> bitrateRaw
                else -> null
            }
            val sampleRateHz = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.takeIf { it > 0 }
            } else null
            val rawTrackTag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            val encodedTrack = rawTrackTag?.substringBefore('/')?.trim()?.toIntOrNull()
            val explicitDisc = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it > 0 }

            val fastTags = EmbeddedAudioTagReader.readFast(appContext, uri)
            val artistClean = pickBetterArtist(fastTags.artist, rawArtist) ?: "Artista desconocido"
            val albumArtistClean = pickBetterArtist(fastTags.albumArtist, rawAlbumArtist)

            AudioMetadata(
                title = pickBetterText(fastTags.title, rawTitle) ?: MetadataTextNormalizer.clean(fallbackTitle) ?: fallbackTitle,
                artist = artistClean,
                album = pickBetterText(fastTags.album, rawAlbum),
                albumArtist = albumArtistClean,
                composer = pickBetterText(fastTags.composer, rawComposer),
                genre = pickBetterText(fastTags.genre, rawGenre),
                durationMs = duration,
                trackNumber = fastTags.trackNumber ?: encodedTrack?.let { if (it >= 1_000) it % 1_000 else it }?.takeIf { it > 0 },
                discNumber = fastTags.discNumber ?: explicitDisc ?: encodedTrack?.takeIf { it >= 1_000 }?.div(1_000),
                year = fastTags.year ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.take(4)?.toIntOrNull(),
                bitrate = bitrateKbps,
                sampleRate = sampleRateHz,
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun readSidecarLyrics(treeUri: Uri, parentDocumentId: String, excludedPathKeys: List<String>): Map<String, String> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val sidecars = LinkedHashMap<String, String>()
        resolver.query(childrenUri, arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        ), null, null, null)?.use { rows ->
            val idColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeColumn = rows.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            while (rows.moveToNext()) {
                val name = rows.getString(nameColumn)?.trim().orEmpty()
                val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (extension !in LYRICS_EXTENSIONS) continue
                if (rows.getString(mimeColumn) == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val size = rows.getLong(sizeColumn)
                if (size <= 0L || size > MAX_LRC_BYTES) continue
                val documentId = rows.getString(idColumn) ?: continue
                val pathKey = SourcePathKey.fromDocumentId(documentId)
                if (excludedPathKeys.any { excluded -> pathKey == excluded || pathKey.startsWith("$excluded/") }) continue
                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                val lyrics = runCatching {
                    resolver.openInputStream(fileUri)?.use { LyricsTextDecoder.decode(it.readBytes()).take(MAX_LRC_CHARS) }
                }.getOrNull()?.takeIf(String::isNotBlank) ?: continue
                val trackName = name.substringBeforeLast('.', name).lowercase(Locale.ROOT)
                if (extension == "lrc" || trackName !in sidecars) sidecars[trackName] = lyrics
            }
        }
        return sidecars
    }

    private fun isAudioFile(name: String, mimeType: String): Boolean {
        if (mimeType.startsWith("audio/", ignoreCase = true)) return true
        val extension = name.substringAfterLast('.', "").lowercase()
        return extension in AUDIO_EXTENSIONS
    }

    private fun pickBetterText(preferred: String?, rawFallback: String?): String? {
        val prefClean = MetadataTextNormalizer.clean(preferred)
        val fbClean = MetadataTextNormalizer.clean(rawFallback)
        if (prefClean.isNullOrBlank()) return fbClean
        if (fbClean.isNullOrBlank()) return prefClean
        return if (MetadataTextNormalizer.textQualityScore(prefClean) >= MetadataTextNormalizer.textQualityScore(fbClean)) {
            prefClean
        } else fbClean
    }

    private fun pickBetterArtist(preferred: String?, rawFallback: String?): String? {
        val prefClean = MetadataTextNormalizer.cleanMultiValue(preferred)?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
        val fbClean = MetadataTextNormalizer.cleanMultiValue(rawFallback)?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
        if (prefClean.isNullOrBlank()) return fbClean
        if (fbClean.isNullOrBlank()) return prefClean
        val prefCount = ArtistCreditParser.parse(prefClean).size
        val fbCount = ArtistCreditParser.parse(fbClean).size
        return when {
            prefCount > fbCount && !MetadataTextNormalizer.looksCorrupted(prefClean) -> prefClean
            fbCount > prefCount && !MetadataTextNormalizer.looksCorrupted(fbClean) -> fbClean
            MetadataTextNormalizer.textQualityScore(prefClean) >= MetadataTextNormalizer.textQualityScore(fbClean) -> prefClean
            else -> fbClean
        }
    }

    private data class AudioMetadata(
        val title: String,
        val artist: String,
        val album: String?,
        val albumArtist: String?,
        val composer: String?,
        val genre: String?,
        val durationMs: Long,
        val trackNumber: Int?,
        val discNumber: Int?,
        val year: Int?,
        val bitrate: Int? = null,
        val sampleRate: Int? = null,
    )

    private companion object {
        // Persist in larger transactions to reduce Room/SQLite overhead on libraries with
        // thousands of files, while keeping peak memory bounded to roughly one hundred rows.
        const val BATCH_SIZE = 250
        const val MAX_LRC_BYTES = 128 * 1024L
        const val MAX_LRC_CHARS = 128 * 1024
        val LYRICS_EXTENSIONS = setOf("lrc", "srt", "vtt", "txt", "ass", "ssa")
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "mp4", "aac", "flac", "alac", "ogg", "oga", "opus", "wav", "aiff", "aif", "wma", "ape", "dsf", "dff", "ac3", "eac3", "ec3", "ac4", "eac4", "raw", "pcm", "m4b")
    }
}
