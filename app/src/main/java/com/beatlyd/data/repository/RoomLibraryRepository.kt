package com.beatlyd.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.beatlyd.data.local.ArtistCreditParser
import com.beatlyd.data.local.BeatlydDatabase
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.entity.AlbumEntity
import com.beatlyd.data.local.entity.SongArtistCrossRef
import com.beatlyd.data.local.entity.SongEntity
import com.beatlyd.data.local.entity.PlaylistEntity
import com.beatlyd.data.local.relation.AlbumSummary
import com.beatlyd.data.local.relation.ArtistSummary
import com.beatlyd.data.local.relation.GenreSummary
import com.beatlyd.data.local.relation.ListeningHistory
import com.beatlyd.data.local.relation.ListeningStats
import com.beatlyd.domain.model.Song
import com.beatlyd.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.combine
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RoomLibraryRepository(private val database: BeatlydDatabase) : LibraryRepository {
    private val songDao = database.songDao()

    suspend fun repairStoredMetadataText() {
        val candidates = songDao.allSongsRaw().filter { song ->
            !song.isMetadataEdited && (
                com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.title) ||
                    com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.artistDisplay) ||
                    com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.albumTitle) ||
                    com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.albumArtistDisplay) ||
                    com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.composer) ||
                    com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(song.genreDisplay) ||
                    song.searchIndex.isBlank()
                )
        }
        candidates.chunked(200).forEach { batch ->
            val repaired = batch.map { song ->
                val title = com.beatlyd.data.local.MetadataTextNormalizer.clean(song.title) ?: song.title
                val artist = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(song.artistDisplay) ?: song.artistDisplay
                val album = com.beatlyd.data.local.MetadataTextNormalizer.clean(song.albumTitle)
                val albumArtist = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(song.albumArtistDisplay)
                val composer = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(song.composer)
                val genre = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(song.genreDisplay) ?: song.genreDisplay
                song.copy(
                    title = title,
                    artistDisplay = artist,
                    albumTitle = album,
                    albumArtistDisplay = albumArtist,
                    composer = composer,
                    genreDisplay = genre,
                    searchIndex = com.beatlyd.data.local.MetadataTextNormalizer.searchKey("$title $artist ${album.orEmpty()} ${albumArtist.orEmpty()} $genre"),
                )
            }
            importSongs(repaired, System.currentTimeMillis())
        }
        val corruptedAlbums = database.albumDao().allAlbums().mapNotNull { album ->
            val cleanTitle = com.beatlyd.data.local.MetadataTextNormalizer.clean(album.title) ?: album.title
            val cleanArtist = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(album.artistDisplay) ?: album.artistDisplay
            if (cleanTitle != album.title || cleanArtist != album.artistDisplay) {
                album.copy(title = cleanTitle, artistDisplay = cleanArtist)
            } else null
        }
        if (corruptedAlbums.isNotEmpty()) database.albumDao().updateAll(corruptedAlbums)
    }

    /**
     * Re-reads fast embedded header tags for non-edited tracks so UTF-8 / Windows-1252 accents
     * and multi-artist credits (e.g. \u0000-separated TPE1 or repeated ARTIST Vorbis frames)
     * are repaired and linked in [song_artists] for existing library entries without needing a rescan.
     */
    suspend fun refreshStoredEmbeddedMetadataAndArtists(context: android.content.Context) = withContext(Dispatchers.IO) {
        val allSongs = songDao.allSongsRaw()
        if (allSongs.isEmpty()) return@withContext
        val updates = ArrayList<SongEntity>(100)
        val scanStamp = System.currentTimeMillis()
        allSongs.forEach { song ->
            if (song.isMetadataEdited) return@forEach
            val parsedUri = runCatching { Uri.parse(song.contentUri) }.getOrNull() ?: return@forEach
            val fast = com.beatlyd.data.local.EmbeddedAudioTagReader.readFast(context, parsedUri)

            fun pickBetterText(current: String?, embedded: String?): String? {
                val curClean = com.beatlyd.data.local.MetadataTextNormalizer.clean(current)
                val embClean = com.beatlyd.data.local.MetadataTextNormalizer.clean(embedded)
                if (embClean.isNullOrBlank()) return curClean
                if (curClean.isNullOrBlank()) return embClean
                return if (com.beatlyd.data.local.MetadataTextNormalizer.textQualityScore(embClean) >
                    com.beatlyd.data.local.MetadataTextNormalizer.textQualityScore(curClean)
                ) embClean else curClean
            }

            fun pickBetterArtists(current: String?, embedded: String?): String? {
                val curClean = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(current)
                val embClean = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(embedded)
                    ?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
                if (embClean.isNullOrBlank()) return curClean
                if (curClean.isNullOrBlank()) return embClean
                val curCount = ArtistCreditParser.parse(curClean).size
                val embCount = ArtistCreditParser.parse(embClean).size
                return when {
                    embCount > curCount && !com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(embClean) -> embClean
                    com.beatlyd.data.local.MetadataTextNormalizer.textQualityScore(embClean) >
                        com.beatlyd.data.local.MetadataTextNormalizer.textQualityScore(curClean) -> embClean
                    else -> curClean
                }
            }

            val nextTitle = pickBetterText(song.title, fast.title) ?: song.title
            val nextArtist = pickBetterArtists(song.artistDisplay, fast.artist) ?: song.artistDisplay
            val nextAlbum = pickBetterText(song.albumTitle, fast.album)
            val nextAlbumArtist = pickBetterArtists(song.albumArtistDisplay, fast.albumArtist)
            val nextComposer = pickBetterText(song.composer, fast.composer)
            val nextGenre = pickBetterText(song.genreDisplay, fast.genre) ?: song.genreDisplay

            val metadataChanged = nextTitle != song.title ||
                nextArtist != song.artistDisplay ||
                nextAlbum != song.albumTitle ||
                nextAlbumArtist != song.albumArtistDisplay ||
                nextComposer != song.composer ||
                nextGenre != song.genreDisplay ||
                (fast.discNumber != null && fast.discNumber != song.discNumber) ||
                (fast.trackNumber != null && fast.trackNumber != song.trackNumber)

            val existingArtistsCount = songDao.getWithArtists(song.id)?.artists?.size ?: 0
            val expectedArtistsCount = ArtistCreditParser.parse(nextArtist)
                .filterNot { com.beatlyd.data.local.ArtistNameFilter.isNonArtistOrGenre(it, nextGenre) }
                .size

            if (metadataChanged || existingArtistsCount != expectedArtistsCount) {
                updates += song.copy(
                    title = nextTitle,
                    trackNumber = fast.trackNumber ?: song.trackNumber,
                    discNumber = fast.discNumber ?: song.discNumber,
                    artistDisplay = nextArtist,
                    albumTitle = nextAlbum,
                    albumArtistDisplay = nextAlbumArtist,
                    composer = nextComposer,
                    genreDisplay = nextGenre,
                    searchIndex = com.beatlyd.data.local.MetadataTextNormalizer.searchKey("$nextTitle $nextArtist ${nextAlbum.orEmpty()} ${nextAlbumArtist.orEmpty()} $nextGenre"),
                )
            }
            if (updates.size >= 80) {
                importSongs(updates.toList(), scanStamp)
                updates.clear()
            }
        }
        if (updates.isNotEmpty()) {
            importSongs(updates, scanStamp)
        }
    }

    suspend fun consolidateArtists() = database.withTransaction {
        val dao = database.artistDao()
        val allGenres = songDao.allGenreSummaries()
            .flatMap { com.beatlyd.data.local.GenreCreditParser.parse(it.genreDisplay) }
            .map(com.beatlyd.data.local.MetadataTextNormalizer::searchKey)
            .filter(String::isNotBlank)
            .toSet()

        val validArtists = mutableListOf<ArtistEntity>()
        dao.allArtists().forEach { artist ->
            val cleanName = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.name) ?: artist.name
            val normalized = ArtistCreditParser.normalize(cleanName)
            val songsForCandidate = songDao.songsForArtist(artist.id)
            val appearsOnlyAsGenre = com.beatlyd.data.local.ArtistNameFilter.isKnownGenreOrPlaceholder(cleanName) ||
                (normalized in allGenres && songsForCandidate.isNotEmpty() && songsForCandidate.all { song ->
                    val songGenres = com.beatlyd.data.local.GenreCreditParser.parse(song.genreDisplay)
                        .map(com.beatlyd.data.local.MetadataTextNormalizer::searchKey)
                    normalized in songGenres &&
                        ArtistCreditParser.parse(song.artistDisplay).none {
                            ArtistCreditParser.normalize(it) == normalized && !com.beatlyd.data.local.ArtistNameFilter.isKnownGenreOrPlaceholder(it)
                        }
                })
            if (normalized.isBlank() || appearsOnlyAsGenre) {
                dao.deleteSongLinks(artist.id)
                dao.deleteAlbumLinks(artist.id)
                dao.deleteArtist(artist.id)
            } else {
                validArtists += artist
            }
        }

        val groups = validArtists.groupBy {
            ArtistCreditParser.normalize(com.beatlyd.data.local.MetadataTextNormalizer.clean(it.name) ?: it.name)
        }
        groups.forEach { (normalizedName, group) ->
            if (normalizedName.isBlank()) return@forEach
            val ranked = group.sortedByDescending { artist ->
                (if (!artist.imageUri.isNullOrBlank()) 8 else 0) +
                    (if (!artist.biography.isNullOrBlank()) 4 else 0) +
                    (if (!artist.tagsDisplay.isNullOrBlank()) 2 else 0) +
                    artist.name.count { it.code > 127 && it.isLetter() } -
                    (if (com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(artist.name)) 100 else 0)
            }
            var keeper = ranked.first().let { artist ->
                val cleanName = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.name) ?: artist.name
                artist.copy(name = cleanName, normalizedName = ArtistCreditParser.normalize(cleanName))
            }
            ranked.drop(1).forEach { duplicate ->
                dao.copySongLinks(duplicate.id, keeper.id)
                dao.copyAlbumLinks(duplicate.id, keeper.id)
                keeper = keeper.copy(
                    imageUri = keeper.imageUri ?: duplicate.imageUri,
                    suggestedImageUri = keeper.suggestedImageUri ?: duplicate.suggestedImageUri,
                    biography = keeper.biography ?: duplicate.biography,
                    wikipediaUrl = keeper.wikipediaUrl ?: duplicate.wikipediaUrl,
                    tagsDisplay = keeper.tagsDisplay ?: duplicate.tagsDisplay,
                    similarArtistsDisplay = keeper.similarArtistsDisplay ?: duplicate.similarArtistsDisplay,
                )
                dao.deleteSongLinks(duplicate.id)
                dao.deleteAlbumLinks(duplicate.id)
                dao.deleteArtist(duplicate.id)
            }
            val originalKeeper = ranked.first()
            if (group.size > 1 || keeper.name != originalKeeper.name || keeper.normalizedName != originalKeeper.normalizedName) {
                dao.update(keeper.copy(normalizedName = normalizedName))
            }
        }
        dao.deleteOrphanArtists()
    }

    private val pagingConfig = PagingConfig(pageSize = 60, initialLoadSize = 120, prefetchDistance = 20, enablePlaceholders = true, jumpThreshold = 200)

    suspend fun rebuildMissingSearchIndex() = withContext(Dispatchers.IO) {
        var afterId = 0L
        while (true) {
            val rows = songDao.songsMissingSearchIndex(afterId, 400)
            if (rows.isEmpty()) break
            database.withTransaction {
                rows.forEach { row ->
                    val key = com.beatlyd.data.local.MetadataTextNormalizer.searchKey("${row.title} ${row.artistDisplay} ${row.albumTitle.orEmpty()}")
                    songDao.updateSearchIndex(row.id, key)
                }
            }
            afterId = rows.last().id
        }
    }

    fun pagedSongs(query: String = "", sortMode: Int = 0, ascending: Boolean = true): Flow<PagingData<Song>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = { songDao.searchPagingSource(com.beatlyd.data.local.MetadataTextNormalizer.searchKey(query), query.trim().lowercase(), sortMode, ascending) },
    ).flow.map { page ->
        page.map { row -> row.toDomain() }
    }

    fun pagedAlbums(sortMode: Int = 0, ascending: Boolean = true): Flow<PagingData<AlbumSummary>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = { database.albumDao().pagingSummaries(sortMode, ascending) },
    ).flow
    fun pagedArtists(sortMode: Int = 1, ascending: Boolean = false): Flow<PagingData<ArtistSummary>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = { database.artistDao().pagingSummaries(sortMode, ascending) },
    ).flow
    suspend fun searchSongsNow(query: String, limit: Int = 12): List<Song> {
        val raw = query.trim().lowercase()
        val normalized = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(query)
        return songDao.searchNow(normalized, raw, limit.coerceIn(1, 40)).map { it.toDomain() }
    }
    suspend fun searchAlbumsNow(query: String, limit: Int = 12): List<AlbumSummary> =
        database.albumDao().searchSummaries(query.trim().lowercase(), limit.coerceIn(1, 30))
    suspend fun searchArtistsNow(query: String, limit: Int = 12): List<ArtistSummary> =
        database.artistDao().searchSummaries(com.beatlyd.data.local.MetadataTextNormalizer.searchKey(query), query.trim().lowercase(), limit.coerceIn(1, 30))
    suspend fun searchPlaylistsNow(query: String, limit: Int = 12): List<PlaylistEntity> =
        database.playlistDao().search(query.trim().lowercase(), limit.coerceIn(1, 30))
    suspend fun genreArtworkSongs(genre: String): List<Song> = songDao.genreArtworkSongs(genre, 3).map { it.toDomain() }
    fun observeRecentlyPlayedArtists(limit: Int = 12): Flow<List<ArtistSummary>> = database.artistDao().observeRecentlyPlayed(limit)
    fun pagedGenres(): Flow<PagingData<GenreSummary>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = { songDao.pagingGenres() },
    ).flow

    suspend fun allGenres(): List<GenreSummary> {
        val counts = linkedMapOf<String, Int>()
        songDao.allGenreSummaries().forEach { summary ->
            com.beatlyd.data.local.GenreCreditParser.parse(summary.genreDisplay).forEach { name ->
                counts[name] = (counts[name] ?: 0) + summary.songCount
            }
        }
        return counts.map { (name, count) -> GenreSummary(name, count) }
            .sortedWith(compareByDescending<GenreSummary> { it.songCount }.thenBy { it.genreDisplay.lowercase() })
    }
    suspend fun songIndexForLetter(letter: Char, query: String): Int = if (letter == '#') 0 else songDao.indexForLetter(letter.toString(), query.trim())
    suspend fun albumIndexForLetter(letter: Char): Int = if (letter == '#') 0 else database.albumDao().indexForLetter(letter.toString())
    suspend fun artistIndexForLetter(letter: Char): Int = if (letter == '#') 0 else database.artistDao().indexForLetter(letter.toString())
    suspend fun playlistIndexForLetter(letter: Char): Int = if (letter == '#') 0 else database.playlistDao().indexForLetter(letter.toString())
    fun observePlaylists(): Flow<List<PlaylistEntity>> = database.playlistDao().observeAll()

    fun observeCount(): Flow<Int> = songDao.observeCount()
    suspend fun songCountNow(): Int = songDao.countNow()
    suspend fun newestSongAddedAt(): Long = songDao.newestMediaStoreDateAddedEpochMs()
    suspend fun allSourcePathKeys(): Set<String> = songDao.allSourcePathKeys().toSet()

    fun observeListeningStats(): Flow<ListeningStats> = songDao.observeListeningStats()
    fun observeListeningSessionStats(startEpochMs: Long, endEpochMs: Long) = database.listeningSessionDao().observeStats(startEpochMs, endEpochMs)
    fun observeListeningHeatmap(startEpochMs: Long, endEpochMs: Long) = database.listeningSessionDao().observeHeatmap(startEpochMs, endEpochMs)
    fun observeSong(id: Long): Flow<Song?> = songDao.observeById(id).map { it?.toDomain() }
    fun observeHomeAlbums() = database.albumDao().observeMostListened(12)
    fun observeHomeArtists() = database.artistDao().observeMostListened(12)
    fun observeTopListeningArtists(limit: Int = 5) = songDao.observeTopListeningArtists(limit)
    fun observeTopListeningAlbums(limit: Int = 5) = songDao.observeTopListeningAlbums(limit)
    fun observeTopListeningGenres(limit: Int = 8) = songDao.observeTopListeningGenres(limit)
    fun observeWrappedTime(start: Long, end: Long) = database.listeningSessionDao().observeSince(start).map { allSessions ->
        val sessions = allSessions.filter { it.startedAtEpochMs < end }
        val calendar = java.util.Calendar.getInstance()
        sessions.groupBy {
            calendar.timeInMillis = it.startedAtEpochMs
            (calendar.get(java.util.Calendar.MONTH) + 1) to calendar.get(java.util.Calendar.HOUR_OF_DAY)
        }.map { (key, rows) ->
            com.beatlyd.data.local.relation.WrappedTimeBucket(key.first, key.second, rows.sumOf { it.listenedMillis }, rows.size.toLong())
        }
    }.flowOn(Dispatchers.Default)

    fun observeWrapped(startEpochMs: Long, endEpochMs: Long): Flow<com.beatlyd.data.local.relation.WrappedSnapshot> = combine(
        songDao.observeWrappedTotals(startEpochMs, endEpochMs),
        songDao.observeWrappedTracks(startEpochMs, endEpochMs, 5),
        songDao.observeWrappedArtists(startEpochMs, endEpochMs, 5),
        songDao.observeWrappedAlbums(startEpochMs, endEpochMs, 5),
        songDao.observeWrappedGenres(startEpochMs, endEpochMs, 8),
    ) { totals, songs, artists, albums, genres ->
        com.beatlyd.data.local.relation.WrappedSnapshot(totals, songs, artists, albums.map { album ->
            if (album.artworkUri == null && album.albumId != null) album.copy(artworkUri = "content://media/external/audio/albumart/${album.albumId}") else album
        }, genres)
    }
    suspend fun songsListenedBetween(startEpochMs: Long, endEpochMs: Long): List<Song> =
        withContext(Dispatchers.Default) { songDao.songsListenedBetween(startEpochMs, endEpochMs).map { it.toDomain() } }
    fun observeRecentlyPlayed(limit: Int = 8): Flow<List<Song>> = songDao.observeRecentlyPlayed(limit).map { rows -> rows.map { it.toDomain() } }
    fun observeRecentlyAdded(limit: Int = 25): Flow<List<Song>> = songDao.observeRecentlyAdded(limit).map { rows -> rows.map { it.toDomain() } }
    fun observeMostPlayed(limit: Int = 25): Flow<List<Song>> = songDao.observeMostPlayed(limit).map { rows -> rows.map { it.toDomain() } }
    fun observeRepeatedSongs(sinceEpochMs: Long, limit: Int = 25): Flow<List<Song>> = songDao.observeRepeatedSongs(sinceEpochMs, limit).map { rows -> rows.map { it.toDomain() } }
    fun observeRediscover(before: Long, limit: Int = 25): Flow<List<Song>> = songDao.observeRediscover(before, limit).map { rows -> rows.map { it.toDomain() } }

    suspend fun allSongsForQueue(): List<Song> {
        val rows = songDao.allForQueue()
        return withContext(Dispatchers.Default) { rows.map { it.toDomain() } }
    }
    suspend fun fillYear(id: Long, year: Int) = songDao.fillYear(id, year)
    suspend fun songById(id: Long): Song? = songDao.getWithArtists(id)?.let { row ->
        row.song.toDomain().copy(artistIds = row.artists.map { it.id })
    }
    suspend fun forgetSong(id: Long) { songDao.deleteSongById(id) }

    suspend fun excludePath(prefix: String) { songDao.deleteBySourcePathPrefix(prefix) }
    suspend fun sourcePathKeysBelow(prefix: String): Set<String> = songDao.sourcePathKeysBelow(prefix).toSet()

    suspend fun lyricsForSong(songId: Long): String? = songDao.getLyrics(songId)
    suspend fun saveLyrics(songId: Long, lyrics: String) = songDao.updateLyrics(songId, lyrics)
    suspend fun updateSongMetadata(songId: Long, title: String, artist: String, album: String, albumArtist: String, composer: String, genre: String, year: Int?, track: Int?, disc: Int?) {
        val existing = songDao.getById(songId) ?: return
        val cleanTitle = com.beatlyd.data.local.MetadataTextNormalizer.clean(title) ?: existing.title
        val cleanArtist = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(artist) ?: existing.artistDisplay
        val cleanAlbum = com.beatlyd.data.local.MetadataTextNormalizer.clean(album)
        val cleanAlbumArtist = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(albumArtist)
        val cleanComposer = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(composer)
        val cleanGenre = com.beatlyd.data.local.MetadataTextNormalizer.cleanMultiValue(genre) ?: "Sin género"
        importSongs(listOf(existing.copy(
            title = cleanTitle,
            artistDisplay = cleanArtist,
            albumTitle = cleanAlbum,
            albumArtistDisplay = cleanAlbumArtist,
            composer = cleanComposer,
            genreDisplay = cleanGenre,
            searchIndex = com.beatlyd.data.local.MetadataTextNormalizer.searchKey("$cleanTitle $cleanArtist ${cleanAlbum.orEmpty()}"),
            year = year,
            trackNumber = track,
            discNumber = disc,
            isMetadataEdited = true,
        )), System.currentTimeMillis())
    }
    suspend fun updateSongArtwork(songId: Long, artworkUri: String?) {
        songDao.getById(songId)?.let { song ->
            songDao.update(song.copy(artworkOverrideUri = artworkUri, isMetadataEdited = true))
            song.albumId?.takeIf { it > 0L }?.let { albumId ->
                database.albumDao().updateArtwork(albumId, artworkUri)
                songDao.updateArtworkForAlbumId(albumId, artworkUri)
            } ?: song.albumTitle?.takeIf(String::isNotBlank)?.let { albumTitle ->
                songDao.updateArtworkForAlbum(albumTitle, song.albumArtistDisplay?.takeIf(String::isNotBlank) ?: song.artistDisplay, artworkUri)
            }
        }
    }
    suspend fun artistById(id: Long): ArtistEntity? = database.artistDao().findById(id)
    fun observeArtistsByIds(ids: List<Long>): Flow<List<ArtistEntity>> =
        if (ids.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyList())
        else database.artistDao().observeByIds(ids.distinct()).map { list ->
            val order = ids.withIndex().associate { (index, id) -> id to index }
            list.sortedBy { order[it.id] ?: Int.MAX_VALUE }
        }

    suspend fun artistsByDisplay(value: String): List<ArtistEntity> {
        val names = ArtistCreditParser.parse(value)
            .filterNot { com.beatlyd.data.local.ArtistNameFilter.isNonArtistOrGenre(it) }
            .map(ArtistCreditParser::normalize)
            .distinct()
        if (names.isEmpty()) return emptyList()
        return names.chunked(500).flatMap { database.artistDao().findByNormalizedNames(it) }
            .sortedBy { names.indexOf(it.normalizedName) }
    }

    /**
     * Resolves all participating artists for a song in display order, parsing multi-artist
     * credits even when [Song.artistIds] is empty or separators changed, and ensures
     * corresponding [ArtistEntity] rows exist so the multi-artist sheet always has IDs.
     */
    suspend fun resolveArtistsForSong(song: Song): List<ArtistEntity> = database.withTransaction {
        val dao = database.artistDao()
        val parsedNames = ArtistCreditParser.parse(song.artistDisplay)
            .filterNot { com.beatlyd.data.local.ArtistNameFilter.isNonArtistOrGenre(it, song.genreDisplay) }
        if (parsedNames.isEmpty()) {
            return@withTransaction if (song.artistIds.isNotEmpty()) {
                song.artistIds.distinct().mapNotNull { dao.findById(it) }
            } else {
                emptyList()
            }
        }
        val normalizedNames = parsedNames.map(ArtistCreditParser::normalize).distinct()
        val existingByNorm = dao.findByNormalizedNames(normalizedNames).associateBy(ArtistEntity::normalizedName)
        val missing = parsedNames.filter { ArtistCreditParser.normalize(it) !in existingByNorm }
        if (missing.isNotEmpty()) {
            dao.insertIgnoreAll(missing.map { ArtistEntity(name = it, normalizedName = ArtistCreditParser.normalize(it)) })
        }
        val resolvedByNorm = dao.findByNormalizedNames(normalizedNames).associateBy(ArtistEntity::normalizedName)
        val ordered = parsedNames.mapNotNull { resolvedByNorm[ArtistCreditParser.normalize(it)] }.distinctBy(ArtistEntity::id)
        if (ordered.isNotEmpty() && song.id > 0L) {
            songDao.deleteArtists(song.id)
            songDao.insertArtists(ordered.mapIndexed { idx, artist -> SongArtistCrossRef(song.id, artist.id, idx) })
        }
        ordered
    }
    suspend fun albumById(id: Long): AlbumEntity? = database.albumDao().findById(id)
    suspend fun albumReleaseTypes(ids: List<Long>): Map<Long, String> = if (ids.isEmpty()) emptyMap() else database.albumDao().albumsByIds(ids).mapNotNull { album -> album.releaseType?.let { album.id to it } }.toMap()
    suspend fun albumSummaryByTitle(title: String, artist: String = ""): AlbumSummary? = database.albumDao().summaryByTitle(title, artist)
    suspend fun saveAlbumDescription(id: Long, description: String) = database.albumDao().updateDescription(id, description)
    suspend fun saveAlbumReleaseType(id: Long, releaseType: String?) = database.albumDao().updateReleaseType(id, releaseType)
    suspend fun saveArtistMetadata(id: Long, imageUri: String?, biography: String?, wikipediaUrl: String?, tags: String?, similarArtists: String?) =
        database.artistDao().updateMetadata(id, imageUri, imageUri, biography, wikipediaUrl, tags, similarArtists)
    suspend fun addArtistTag(id: Long, tag: String) {
        val artist = database.artistDao().findById(id) ?: return
        val tags = artist.tagsDisplay.orEmpty().split(" · ").filter(String::isNotBlank)
        if (tags.any { it.equals(tag.trim(), ignoreCase = true) }) return
        database.artistDao().updateMetadata(id, null, null, null, null, (tags + tag.trim()).joinToString(" · "), null)
    }
    suspend fun removeArtistTag(id: Long, tag: String) {
        val artist = database.artistDao().findById(id) ?: return
        val tags = artist.tagsDisplay.orEmpty().split(" · ").filter(String::isNotBlank)
            .filterNot { it.equals(tag.trim(), ignoreCase = true) }
        database.artistDao().updateMetadata(id, null, null, null, null, tags.joinToString(" · "), null)
    }
    suspend fun chooseArtistImage(id: Long, imageUri: String) = database.artistDao().updateImage(id, imageUri)
    suspend fun saveAlbumArtwork(albumTitle: String, artistDisplay: String, artworkUri: String) =
        songDao.updateAlbumArtwork(albumTitle, artistDisplay, artworkUri)
    suspend fun toggleFavorite(songId: Long) = songDao.toggleFavorite(songId)
    suspend fun setSongPinned(songId: Long, pinned: Boolean) = songDao.setPinned(songId, pinned)
    suspend fun setSongBlacklisted(songId: Long, blacklisted: Boolean) = songDao.setBlacklisted(songId, blacklisted)
    fun observeFavorites(): Flow<List<Song>> = songDao.observeFavorites().map { rows -> rows.map { it.toDomain() } }
    fun observePinned(): Flow<List<Song>> = songDao.observePinned().map { rows -> rows.map { it.toDomain() } }
    fun observeBlacklisted(): Flow<List<Song>> = songDao.observeBlacklisted().map { rows -> rows.map { it.toDomain() } }
    suspend fun setPlaylistArtwork(playlistId: Long, uri: String) = database.playlistDao().updateArtwork(playlistId, uri)

    suspend fun songsForAlbum(albumTitle: String): List<Song> =
        songDao.songsForAlbum(albumTitle).map { it.toDomain() }

    suspend fun songsForAlbum(album: AlbumSummary): List<Song> {
        val identitySongs = songDao.songsForAlbumIdentity(
            album.albumTitle,
            album.albumArtistDisplay?.takeIf(String::isNotBlank) ?: album.artistDisplay,
        ).map { it.toDomain() }
        if (identitySongs.isNotEmpty()) return identitySongs
        val byTitle = songDao.songsForAlbum(album.albumTitle).map { it.toDomain() }
        return album.albumId?.let { targetId ->
            byTitle.filter { it.albumId == targetId }.ifEmpty { byTitle }
        } ?: byTitle
    }

    suspend fun songsForArtist(artistId: Long): List<Song> =
        songDao.songsForArtist(artistId).map { it.toDomain() }

    suspend fun songsForGenre(genre: String): List<Song> =
        songDao.genreCandidates(genre)
            .filter { com.beatlyd.data.local.GenreCreditParser.contains(it.genreDisplay, genre) }
            .map { it.toDomain() }

    suspend fun songsForPlaylist(playlistId: Long): List<Song> =
        database.playlistDao().listSongsInOrder(playlistId).map { it.toDomain() }

    suspend fun playlistPreview(playlistId: Long, limit: Int = 4): Pair<List<Song>, Int> {
        val dao = database.playlistDao()
        val preview = dao.previewSongsInOrder(playlistId, limit).map { it.toDomain() }
        return preview to dao.countSongs(playlistId)
    }

    suspend fun createPlaylist(name: String): Long {
        val now = System.currentTimeMillis()
        return database.playlistDao().insert(PlaylistEntity(name = name.trim(), createdAtEpochMs = now, updatedAtEpochMs = now))
    }

    suspend fun deletePlaylist(playlistId: Long) = database.playlistDao().deletePlaylist(playlistId)

    suspend fun addToPlaylist(playlistId: Long, songs: List<Song>) {
        if (songs.isEmpty()) return
        val current = database.playlistDao().listSongsInOrder(playlistId)
        val start = current.size
        val now = System.currentTimeMillis()
        database.playlistDao().addSongs(songs.mapIndexed { index, song ->
            com.beatlyd.data.local.entity.PlaylistSongCrossRef(playlistId, song.id, start + index, now)
        })
    }
    suspend fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) = addToPlaylist(playlistId, songs)
    suspend fun removeFromPlaylist(playlistId: Long, songId: Long) = database.playlistDao().removeSong(playlistId, songId)

    /** Writes one small batch in a single Room transaction; memory use stays bounded during large scans. */
    suspend fun importSongs(batch: List<SongEntity>, scanStartedAtEpochMs: Long): Int {
        if (batch.isEmpty()) return 0
        val uniqueBatch = batch.distinctBy { it.sourcePathKey ?: it.contentUri }
            .map { it.copy(lastScannedEpochMs = scanStartedAtEpochMs) }
        val uris = uniqueBatch.map(SongEntity::contentUri)
        val sourceKeys = uniqueBatch.mapNotNull(SongEntity::sourcePathKey).distinct()

        return database.withTransaction {
            // MediaStore's ALBUM_ID is used as the stable Room albums primary key, so create
            // every referenced parent row before songs to satisfy the declared FK constraint.
            val albums = uniqueBatch.mapNotNull { song ->
                val mediaStoreAlbumId = song.albumId?.takeIf { it > 0L } ?: return@mapNotNull null
                AlbumEntity(
                    id = mediaStoreAlbumId,
                    title = song.albumTitle?.takeIf(String::isNotBlank) ?: "Sin álbum",
                    artistDisplay = song.albumArtistDisplay?.takeIf(String::isNotBlank) ?: song.artistDisplay,
                    year = song.year,
                    artworkUri = song.artworkOverrideUri,
                )
            }.distinctBy(AlbumEntity::id)
            if (albums.isNotEmpty()) database.albumDao().insertAll(albums)

            val oldByUri = songDao.findByUris(uris).associateBy(SongEntity::contentUri)
            val oldBySourceKey = if (sourceKeys.isEmpty()) emptyMap() else {
                songDao.findBySourcePathKeys(sourceKeys).associateBy { it.sourcePathKey }
            }
            fun existingFor(fresh: SongEntity): SongEntity? =
                oldByUri[fresh.contentUri] ?: fresh.sourcePathKey?.let(oldBySourceKey::get)

            val updates = uniqueBatch.mapNotNull { fresh ->
                existingFor(fresh)?.let { old ->
                    fresh.copy(
                        id = old.id,
                        title = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.title else fresh.title,
                        artistDisplay = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.artistDisplay else fresh.artistDisplay,
                        albumTitle = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.albumTitle else fresh.albumTitle,
                        albumArtistDisplay = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.albumArtistDisplay else fresh.albumArtistDisplay,
                        searchIndex = fresh.searchIndex.ifBlank { old.searchIndex },
                        composer = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.composer else fresh.composer,
                        trackNumber = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.trackNumber else fresh.trackNumber,
                        discNumber = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.discNumber else fresh.discNumber,
                        genreDisplay = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.genreDisplay else fresh.genreDisplay,
                        year = if (old.isMetadataEdited && !fresh.isMetadataEdited) old.year else fresh.year ?: old.year,
                        playCount = old.playCount,
                        lastPlayedEpochMs = old.lastPlayedEpochMs,
                        rating = old.rating,
                        lyricsText = fresh.lyricsText ?: old.lyricsText,
                        artworkOverrideUri = old.artworkOverrideUri,
                        isFavorite = old.isFavorite,
                        isMetadataEdited = old.isMetadataEdited || fresh.isMetadataEdited,
                        isPinned = old.isPinned,
                        isBlacklisted = old.isBlacklisted,
                    )
                }
            }
            if (updates.isNotEmpty()) songDao.updateAll(updates)

            val newSongs = uniqueBatch.filter { existingFor(it) == null }
            val insertedCount = if (newSongs.isNotEmpty()) songDao.insertAll(newSongs).count { it != -1L } else 0

            val persistedSongs = (songDao.findByUris(uris) + if (sourceKeys.isEmpty()) emptyList() else songDao.findBySourcePathKeys(sourceKeys))
                .distinctBy(SongEntity::id)
            val persistedByUri = persistedSongs.associateBy(SongEntity::contentUri)
            val persistedBySourceKey = persistedSongs.mapNotNull { song -> song.sourcePathKey?.let { it to song } }.toMap()
            val incomingToPersisted = uniqueBatch.mapNotNull { incoming ->
                val persisted = persistedByUri[incoming.contentUri]
                    ?: incoming.sourcePathKey?.let(persistedBySourceKey::get)
                persisted?.let { incoming to it }
            }
            val songIds = persistedSongs.map(SongEntity::id)
            if (songIds.isEmpty()) return@withTransaction insertedCount

            val creditsBySongId = incomingToPersisted.associate { (_, persisted) ->
                val parsed = ArtistCreditParser.parse(persisted.artistDisplay)
                    .filterNot { com.beatlyd.data.local.ArtistNameFilter.isNonArtistOrGenre(it, persisted.genreDisplay) }
                persisted.id to parsed
            }
            val albumCreditsBySongId = incomingToPersisted.associate { (_, persisted) ->
                val parsed = ArtistCreditParser.parse(persisted.albumArtistDisplay)
                    .filterNot { com.beatlyd.data.local.ArtistNameFilter.isNonArtistOrGenre(it, persisted.genreDisplay) }
                persisted.id to parsed
            }
            val names = (creditsBySongId.values.flatten() + albumCreditsBySongId.values.flatten())
                .distinctBy(ArtistCreditParser::normalize)
            val artistsToInsert = names.map { name ->
                ArtistEntity(name = name, normalizedName = ArtistCreditParser.normalize(name))
            }
            if (artistsToInsert.isNotEmpty()) database.artistDao().insertIgnoreAll(artistsToInsert)

            val normalizedNames = names.map(ArtistCreditParser::normalize).distinct()
            val persistedArtists = mutableListOf<ArtistEntity>()
            for (nameChunk in normalizedNames.chunked(500)) {
                persistedArtists += database.artistDao().findByNormalizedNames(nameChunk)
            }
            val artistByNormalizedName = persistedArtists.associateBy(ArtistEntity::normalizedName)

            songDao.deleteArtistsForSongs(songIds)
            val refs = persistedSongs.flatMap { persisted ->
                creditsBySongId[persisted.id].orEmpty().mapIndexedNotNull { position, artistName ->
                    artistByNormalizedName[ArtistCreditParser.normalize(artistName)]?.let { artist ->
                        SongArtistCrossRef(persisted.id, artist.id, position)
                    }
                }
            }
            for (refChunk in refs.chunked(500)) songDao.insertArtists(refChunk)
            val albumArtistNames = incomingToPersisted.flatMap { (_, persisted) ->
                val albumId = persisted.albumId ?: return@flatMap emptyList()
                albumCreditsBySongId[persisted.id].orEmpty().mapNotNull { artistName ->
                    artistByNormalizedName[ArtistCreditParser.normalize(artistName)]?.let { albumId to it.id }
                }
            }
            val albumIds = albumArtistNames.map { it.first }.distinct()
            if (albumIds.isNotEmpty()) database.albumDao().deleteArtistsForAlbums(albumIds)
            if (albumArtistNames.isNotEmpty()) database.albumDao().insertArtists(albumArtistNames.distinct().mapIndexed { position, (albumId, artistId) ->
                com.beatlyd.data.local.entity.AlbumArtistCrossRef(albumId, artistId, position)
            })
            if (albums.isNotEmpty()) {
                val existingAlbums = albums.map(AlbumEntity::id).chunked(500)
                    .flatMap { database.albumDao().albumsByIds(it) }
                    .associateBy(AlbumEntity::id)
                val albumUpdates = albums.mapNotNull { freshAlbum ->
                    val current = existingAlbums[freshAlbum.id] ?: return@mapNotNull null
                    if (com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(current.title) ||
                        com.beatlyd.data.local.MetadataTextNormalizer.looksCorrupted(current.artistDisplay) ||
                        (ArtistCreditParser.parse(freshAlbum.artistDisplay).size > ArtistCreditParser.parse(current.artistDisplay).size)
                    ) {
                        current.copy(title = freshAlbum.title, artistDisplay = freshAlbum.artistDisplay)
                    } else null
                }
                if (albumUpdates.isNotEmpty()) database.albumDao().updateAll(albumUpdates)
            }
            insertedCount
        }
    }

    suspend fun finishScan(scanStartedAtEpochMs: Long): Int =
        database.withTransaction { songDao.deleteNotSeenInScan(scanStartedAtEpochMs) }

    override fun observeSongs(): Flow<List<Song>> = songDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun recordPlay(songId: Long, playedAtEpochMs: Long) = songDao.recordPlay(songId, playedAtEpochMs)
    suspend fun startListeningSession(songId: Long, startedAtEpochMs: Long): Long =
        database.listeningSessionDao().insert(com.beatlyd.data.local.entity.ListeningSessionEntity(songId = songId, startedAtEpochMs = startedAtEpochMs))
    suspend fun addListenedTime(sessionId: Long, deltaMillis: Long) {
        if (deltaMillis > 0L) database.listeningSessionDao().addListenedTime(sessionId, deltaMillis)
    }
    fun observeListeningSessionsSince(sinceEpochMs: Long) = database.listeningSessionDao().observeSince(sinceEpochMs)

    override suspend fun songsNotPlayedSince(beforeEpochMs: Long, limit: Int): List<Song> =
        songDao.findLongUnplayed(beforeEpochMs, limit.coerceIn(1, 500)).map { it.toDomain() }

    private fun SongEntity.toDomain() = Song(
        id = id,
        title = title,
        albumId = albumId,
        artistIds = emptyList(),
        durationMs = durationMs,
        trackNumber = trackNumber,
        discNumber = discNumber,
        year = year,
        mimeType = mimeType,
        bitrate = bitrate,
        sampleRate = sampleRate,
        channels = channels,
        contentUri = contentUri,
        dateAddedEpochMs = dateAddedEpochMs,
        dateModifiedEpochMs = dateModifiedEpochMs,
        artistDisplay = artistDisplay,
        albumTitle = albumTitle,
        genreDisplay = genreDisplay,
        playCount = playCount,
        artworkUri = artworkOverrideUri ?: albumId?.let { id ->
            val volume = Uri.parse(contentUri).pathSegments.firstOrNull() ?: "external"
            Uri.Builder().scheme("content").authority("media").appendPath(volume).appendPath("audio").appendPath("albumart").appendPath(id.toString()).build().toString()
        },
        isFavorite = isFavorite,
        isPinned = isPinned,
        isBlacklisted = isBlacklisted,
        albumArtistDisplay = albumArtistDisplay,
        composer = composer,
    )
}
