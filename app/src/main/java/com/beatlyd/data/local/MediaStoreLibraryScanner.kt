package com.beatlyd.data.local

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import com.beatlyd.data.local.entity.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class ScanProgress(
    val processed: Int = 0,
    val total: Int = 0,
    val currentFolder: String = "Preparando el escaneo",
)

/** Streams MediaStore rows in bounded batches; it never builds a 10k-item in-memory library. */
class MediaStoreLibraryScanner(context: Context) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    suspend fun scan(
        scanStartedAtEpochMs: Long,
        incrementalSinceEpochMs: Long? = null,
        excludedPathKeys: List<String> = emptyList(),
        knownSourcePathKeys: Set<String> = emptySet(),
        onProgress: (ScanProgress) -> Unit,
        onBatch: suspend (List<SongEntity>) -> Int,
    ): Int = withContext(Dispatchers.IO) {
        val volumes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.getExternalVolumeNames(appContext).sorted()
        } else {
            listOf(MediaStore.VOLUME_EXTERNAL)
        }
        val collections = volumes.map { volume ->
            volume to if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(volume)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
        }
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.AudioColumns.ALBUM_ARTIST)
            add(MediaStore.Audio.AudioColumns.COMPOSER)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add(MediaStore.Audio.AudioColumns.BITRATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()
        // IS_MUSIC omits valid tracks in Downloads and user-created folders; the audio collection itself
        // already limits the query to audio media, so include every titled file with a positive duration.
        val selection = buildString {
            append("${MediaStore.Audio.Media.DURATION} > 0 AND ${MediaStore.Audio.Media.TITLE} IS NOT NULL")
            if (incrementalSinceEpochMs != null) append(" AND ${MediaStore.Audio.Media.DATE_ADDED} >= ?")
        }
        val selectionArgs = incrementalSinceEpochMs?.let { arrayOf((it / 1_000L).coerceAtLeast(0L).toString()) }

        val total = collections.sumOf { (_, collection) ->
            resolver.query(collection, arrayOf(MediaStore.Audio.Media._ID), selection, selectionArgs, null)?.use { it.count }
                ?: error("Android no pudo consultar la biblioteca de audio del dispositivo.")
        }
        if (incrementalSinceEpochMs == null) onProgress(ScanProgress(0, total, "Biblioteca de audio"))
        if (total == 0) return@withContext 0
        var processed = 0
        var imported = 0
        val batch = ArrayList<SongEntity>(BATCH_SIZE)
        var batchFolder = "Almacenamiento de música"

        suspend fun persistBatch() {
            if (batch.isEmpty()) return
            val toPersist = batch.toList()
            imported += onBatch(toPersist)
            processed += toPersist.size
            onProgress(ScanProgress(processed, if (incrementalSinceEpochMs != null || excludedPathKeys.isNotEmpty()) 0 else total, batchFolder))
            batch.clear()
        }

        collections.forEach { (volume, collection) ->
            coroutineContext.ensureActive()
            val genreByAudioId = readGenres(volume)
            val cursor = resolver.query(collection, projection, selection, selectionArgs, "${MediaStore.Audio.Media._ID} ASC")
                ?: error("Android no pudo leer el volumen $volume.")
            cursor.use { rows ->
            val idColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val albumArtistColumn = rows.getColumnIndex(MediaStore.Audio.AudioColumns.ALBUM_ARTIST)
            val composerColumn = rows.getColumnIndex(MediaStore.Audio.AudioColumns.COMPOSER)
            val displayNameColumn = rows.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val mimeColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val addedColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val bitrateColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                rows.getColumnIndex(MediaStore.Audio.AudioColumns.BITRATE)
            } else -1
            val folderColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                rows.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            } else -1

            while (rows.moveToNext()) {
                coroutineContext.ensureActive()
                val id = rows.getLong(idColumn)
                val rawMediaTitle = rows.getString(titleColumn)
                val mediaTitleClean = MetadataTextNormalizer.clean(rawMediaTitle).orEmpty()
                if (mediaTitleClean.isEmpty()) continue

                val folder = if (folderColumn >= 0) {
                    rows.getString(folderColumn)?.trim()?.trimEnd('/')?.takeIf(String::isNotEmpty)
                } else null
                val pathKey = SourcePathKey.fromMediaStore(
                    volume = volume,
                    relativePath = folder,
                    displayName = rows.getString(displayNameColumn)?.takeIf(String::isNotBlank) ?: mediaTitleClean,
                )
                if (excludedPathKeys.any { excluded -> pathKey == excluded || pathKey.startsWith("$excluded/") }) continue
                if (incrementalSinceEpochMs != null && pathKey in knownSourcePathKeys) continue
                if (incrementalSinceEpochMs != null && processed == 0 && batch.isEmpty()) onProgress(ScanProgress(0, 0, "Nuevas canciones"))
                val volumeLabel = if (volume == MediaStore.VOLUME_EXTERNAL_PRIMARY || volume == MediaStore.VOLUME_EXTERNAL) {
                    ""
                } else {
                    "Tarjeta SD · "
                }
                val displayFolder = "$volumeLabel${folder ?: "Almacenamiento de música"}"
                if (batch.isNotEmpty() && (batch.size >= BATCH_SIZE || displayFolder != batchFolder)) persistBatch()
                if (batch.isEmpty()) batchFolder = displayFolder

                val rawMediaArtist = rows.getString(artistColumn)
                val rawMediaAlbum = rows.getString(albumColumn)
                val mediaAlbumArtist = if (albumArtistColumn >= 0) rows.getString(albumArtistColumn) else null
                val mediaComposer = if (composerColumn >= 0) rows.getString(composerColumn) else null
                val contentUri = ContentUris.withAppendedId(collection, id)

                // Always read fast header tags to preserve multi-artist frames (\u0000 / duplicate Vorbis)
                // and UTF-8 / Windows-1252 accents that Android MediaStore sometimes truncates or mojibakes.
                val fastTags = EmbeddedAudioTagReader.readFast(appContext, contentUri)
                // MediaMetadataRetriever opens/decodes the media container and is expensive. Missing
                // optional fields (composer, genre, album artist) are common, so only invoke it when
                // MediaStore text is corrupt and the fast header reader could not repair it.
                val needsEmbeddedFallback =
                    (MetadataTextNormalizer.looksCorrupted(rawMediaTitle) && fastTags.title.isNullOrBlank()) ||
                    (MetadataTextNormalizer.looksCorrupted(rawMediaArtist) && fastTags.artist.isNullOrBlank()) ||
                    (MetadataTextNormalizer.looksCorrupted(rawMediaAlbum) && fastTags.album.isNullOrBlank()) ||
                    (rows.getInt(yearColumn) <= 0 && fastTags.year == null)

                val mmrFallback = if (needsEmbeddedFallback) EmbeddedAudioTagReader.read(appContext, contentUri) else null
                val embeddedTitle = fastTags.title ?: mmrFallback?.title
                val embeddedArtist = pickCleanArtistTag(fastTags.artist, mmrFallback?.artist)
                val embeddedAlbum = fastTags.album ?: mmrFallback?.album
                val embeddedAlbumArtist = pickCleanArtistTag(fastTags.albumArtist, mmrFallback?.albumArtist)
                val embeddedComposer = fastTags.composer ?: mmrFallback?.composer
                val embeddedGenre = fastTags.genre ?: mmrFallback?.genre

                val title = pickCleanTag(rawMediaTitle, embeddedTitle) ?: mediaTitleClean
                val rawArtist = pickCleanArtistTag(rawMediaArtist, embeddedArtist).orEmpty()
                val artist = if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                    "Artista desconocido"
                } else rawArtist
                val albumTitle = pickCleanTag(rawMediaAlbum, embeddedAlbum)
                val albumArtistDisplay = pickCleanArtistTag(mediaAlbumArtist, embeddedAlbumArtist)
                val composer = pickCleanTag(mediaComposer, embeddedComposer)
                val rawGenres = genreByAudioId[id].orEmpty().ifEmpty {
                    embeddedGenre?.let(::listOf).orEmpty()
                }
                val bitrateRaw = if (bitrateColumn >= 0) rows.getInt(bitrateColumn) else 0
                val bitrateKbps = when {
                    bitrateRaw >= 1_000 -> bitrateRaw / 1_000
                    bitrateRaw > 0 -> bitrateRaw
                    else -> null
                }

                val encodedTrack = rows.getInt(trackColumn).takeIf { it > 0 }
                batch += SongEntity(
                    title = title,
                    albumTitle = albumTitle,
                    albumId = rows.getLong(albumIdColumn).takeIf { it > 0L },
                    artistDisplay = artist,
                    albumArtistDisplay = albumArtistDisplay,
                    composer = composer,
                    searchIndex = MetadataTextNormalizer.searchKey("$title $artist ${albumTitle.orEmpty()}"),
                    genreDisplay = GenreCreditParser.normalize(rawGenres.joinToString("; ")),
                    durationMs = rows.getLong(durationColumn).coerceAtLeast(0L),
                    trackNumber = fastTags.trackNumber ?: encodedTrack?.let { if (it >= 1_000) it % 1_000 else it },
                    discNumber = fastTags.discNumber ?: encodedTrack?.takeIf { it >= 1_000 }?.div(1_000),
                    year = fastTags.year ?: mmrFallback?.year ?: rows.getInt(yearColumn).takeIf { it > 0 },
                    mimeType = com.beatlyd.playback.detectAudioMime(
                        appContext.contentResolver, contentUri,
                        rows.getString(displayNameColumn).orEmpty(), rows.getString(mimeColumn),
                    ),
                    bitrate = bitrateKbps,
                    contentUri = contentUri.toString(),
                    sourcePathKey = pathKey,
                    dateAddedEpochMs = rows.getLong(addedColumn) * 1_000L,
                    dateModifiedEpochMs = rows.getLong(modifiedColumn) * 1_000L,
                    lastScannedEpochMs = scanStartedAtEpochMs,
                )
            }
            }
        }
        persistBatch()
        imported
    }

    private fun readGenres(volume: String): Map<Long, List<String>> {
        val result = HashMap<Long, MutableList<String>>()
        val genresUri = MediaStore.Audio.Genres.getContentUri(volume)
        resolver.query(genresUri, arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME), null, null, null)?.use { genres ->
            val idColumn = genres.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
            val nameColumn = genres.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
            while (genres.moveToNext()) {
                val genreId = genres.getLong(idColumn)
                val name = MetadataTextNormalizer.clean(genres.getString(nameColumn)) ?: continue
                val membersUri = MediaStore.Audio.Genres.Members.getContentUri(volume, genreId)
                resolver.query(membersUri, arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID), null, null, null)?.use { members ->
                    val audioIdColumn = members.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                    while (members.moveToNext()) result.getOrPut(members.getLong(audioIdColumn), ::mutableListOf).add(name)
                }
            }
        }
        return result
    }

    private fun pickCleanTag(mediaStoreRaw: String?, embedded: String?): String? {
        val mediaClean = MetadataTextNormalizer.clean(mediaStoreRaw)
        val embeddedClean = MetadataTextNormalizer.clean(embedded)
        if (embeddedClean.isNullOrBlank()) return mediaClean
        if (mediaClean.isNullOrBlank()) return embeddedClean
        if (mediaStoreRaw != null && MetadataTextNormalizer.looksCorrupted(mediaStoreRaw) && !MetadataTextNormalizer.looksCorrupted(embeddedClean)) {
            return embeddedClean
        }
        return if (MetadataTextNormalizer.textQualityScore(embeddedClean) > MetadataTextNormalizer.textQualityScore(mediaClean)) {
            embeddedClean
        } else mediaClean
    }

    private fun pickCleanArtistTag(mediaStoreRaw: String?, embedded: String?): String? {
        val mediaClean = MetadataTextNormalizer.cleanMultiValue(mediaStoreRaw)
            ?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
        val embeddedClean = MetadataTextNormalizer.cleanMultiValue(embedded)
            ?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
        if (embeddedClean.isNullOrBlank()) return mediaClean
        if (mediaClean.isNullOrBlank()) return embeddedClean
        val mediaCount = ArtistCreditParser.parse(mediaClean).size
        val embeddedCount = ArtistCreditParser.parse(embeddedClean).size
        return when {
            embeddedCount > mediaCount && !MetadataTextNormalizer.looksCorrupted(embeddedClean) -> embeddedClean
            mediaCount > embeddedCount && !MetadataTextNormalizer.looksCorrupted(mediaClean) -> mediaClean
            MetadataTextNormalizer.textQualityScore(embeddedClean) > MetadataTextNormalizer.textQualityScore(mediaClean) -> embeddedClean
            else -> mediaClean
        }
    }

    private companion object {
        const val BATCH_SIZE = 250
    }
}
