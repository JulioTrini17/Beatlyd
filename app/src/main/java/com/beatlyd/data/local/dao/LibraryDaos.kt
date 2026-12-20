package com.beatlyd.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.paging.PagingSource
import com.beatlyd.data.local.entity.AlbumArtistCrossRef
import com.beatlyd.data.local.entity.AlbumEntity
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.entity.PlaylistEntity
import com.beatlyd.data.local.entity.PlaylistSongCrossRef
import com.beatlyd.data.local.entity.SongArtistCrossRef
import com.beatlyd.data.local.entity.SongEntity
import com.beatlyd.data.local.entity.ListeningSessionEntity
import com.beatlyd.data.local.relation.PlaylistWithSongs
import com.beatlyd.data.local.relation.AlbumSummary
import com.beatlyd.data.local.relation.ArtistSummary
import com.beatlyd.data.local.relation.GenreSummary
import com.beatlyd.data.local.relation.SongWithArtists
import com.beatlyd.data.local.relation.ListeningStats
import com.beatlyd.data.local.relation.ListeningRank
import com.beatlyd.data.local.relation.SearchIndexRow
import kotlinx.coroutines.flow.Flow

private const val ARTIST_NAME_GROUP = "CASE WHEN instr('!¡\"“”‘’¿?-–—_()[]{}#@\$%&*+.,:;/\\|<>=~`''', substr(trim(name),1,1)) > 0 THEN 0 WHEN substr(normalizedName,1,1) GLOB '[0-9]' THEN 1 ELSE 2 END"
private const val MUSIC_INITIAL_GROUP = "CASE WHEN lower(substr(trim(title),1,1)) GLOB '[a-z]' OR lower(substr(trim(title),1,1)) IN ('á','é','í','ó','ú','à','è','ì','ò','ù','ä','ë','ï','ö','ü','â','ê','î','ô','û','ñ') THEN 1 ELSE 0 END"
private const val MUSIC_TITLE_SORT = "replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(lower(trim(title)), 'á','a'), 'à','a'), 'ä','a'), 'â','a'), 'é','e'), 'è','e'), 'ë','e'), 'ê','e'), 'í','i'), 'ì','i'), 'ï','i'), 'ó','o'), 'ò','o'), 'ö','o'), 'ô','o'), 'ú','u'), 'ù','u'), 'ü','u'), 'û','u'), 'ñ','n~')"
private const val ALBUM_INITIAL_GROUP = "CASE WHEN lower(substr(trim(albumTitle),1,1)) GLOB '[a-z]' OR lower(substr(trim(albumTitle),1,1)) IN ('á','é','í','ó','ú','à','è','ì','ò','ù','ä','ë','ï','ö','ü','â','ê','î','ô','û','ñ') THEN 1 ELSE 0 END"
private const val ALBUM_TITLE_SORT = "replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(lower(trim(albumTitle)), 'á','a'), 'à','a'), 'ä','a'), 'â','a'), 'é','e'), 'è','e'), 'ë','e'), 'ê','e'), 'í','i'), 'ì','i'), 'ï','i'), 'ó','o'), 'ò','o'), 'ö','o'), 'ô','o'), 'ú','u'), 'ù','u'), 'ü','u'), 'û','u'), 'ñ','n~')"
private const val ALBUM_LABEL_INITIAL_GROUP = "CASE WHEN lower(substr(trim(label),1,1)) GLOB '[a-z]' OR lower(substr(trim(label),1,1)) IN ('á','é','í','ó','ú','à','è','ì','ò','ù','ä','ë','ï','ö','ü','â','ê','î','ô','û','ñ') THEN 1 ELSE 0 END"
private const val ALBUM_LABEL_SORT = "replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(lower(trim(label)), 'á','a'), 'à','a'), 'ä','a'), 'â','a'), 'é','e'), 'è','e'), 'ë','e'), 'ê','e'), 'í','i'), 'ì','i'), 'ï','i'), 'ó','o'), 'ò','o'), 'ö','o'), 'ô','o'), 'ú','u'), 'ù','u'), 'ü','u'), 'û','u'), 'ñ','n~')"
private const val PLAYLIST_INITIAL_GROUP = "CASE WHEN lower(substr(trim(name),1,1)) GLOB '[a-z]' OR lower(substr(trim(name),1,1)) IN ('á','é','í','ó','ú','à','è','ì','ò','ù','ä','ë','ï','ö','ü','â','ê','î','ô','û','ñ') THEN 1 ELSE 0 END"
private const val PLAYLIST_NAME_SORT = "replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(lower(trim(name)), 'á','a'), 'à','a'), 'ä','a'), 'â','a'), 'é','e'), 'è','e'), 'ë','e'), 'ê','e'), 'í','i'), 'ì','i'), 'ï','i'), 'ó','o'), 'ò','o'), 'ö','o'), 'ô','o'), 'ú','u'), 'ù','u'), 'ü','u'), 'û','u'), 'ñ','n~')"

@Dao
interface ArtistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(artist: ArtistEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnoreAll(artists: List<ArtistEntity>): List<Long>
    @androidx.room.Update suspend fun update(artist: ArtistEntity)
    @Query("SELECT * FROM artists ORDER BY id") suspend fun allArtists(): List<ArtistEntity>
    @Query("INSERT OR IGNORE INTO song_artists(songId, artistId, position) SELECT songId, :targetId, position FROM song_artists WHERE artistId = :sourceId") suspend fun copySongLinks(sourceId: Long, targetId: Long)
    @Query("DELETE FROM song_artists WHERE artistId = :artistId") suspend fun deleteSongLinks(artistId: Long)
    @Query("INSERT OR IGNORE INTO album_artists(albumId, artistId, position) SELECT albumId, :targetId, position FROM album_artists WHERE artistId = :sourceId") suspend fun copyAlbumLinks(sourceId: Long, targetId: Long)
    @Query("DELETE FROM album_artists WHERE artistId = :artistId") suspend fun deleteAlbumLinks(artistId: Long)
    @Query("DELETE FROM artists WHERE id = :artistId") suspend fun deleteArtist(artistId: Long)
    @Query("DELETE FROM artists WHERE NOT EXISTS (SELECT 1 FROM song_artists WHERE song_artists.artistId = artists.id) AND NOT EXISTS (SELECT 1 FROM album_artists WHERE album_artists.artistId = artists.id)") suspend fun deleteOrphanArtists()
    @Query("SELECT * FROM artists WHERE normalizedName = :normalizedName LIMIT 1") suspend fun findByNormalizedName(normalizedName: String): ArtistEntity?
    @Query("SELECT * FROM artists WHERE id = :id LIMIT 1") suspend fun findById(id: Long): ArtistEntity?
    @Query("UPDATE artists SET imageUri = COALESCE(:imageUri, imageUri), suggestedImageUri = COALESCE(:suggestedImageUri, suggestedImageUri), biography = COALESCE(:biography, biography), wikipediaUrl = COALESCE(:wikipediaUrl, wikipediaUrl), tagsDisplay = COALESCE(:tagsDisplay, tagsDisplay), similarArtistsDisplay = COALESCE(:similarArtistsDisplay, similarArtistsDisplay) WHERE id = :id") suspend fun updateMetadata(id: Long, imageUri: String?, suggestedImageUri: String?, biography: String?, wikipediaUrl: String?, tagsDisplay: String?, similarArtistsDisplay: String?)
    @Query("UPDATE artists SET imageUri = :imageUri WHERE id = :id") suspend fun updateImage(id: Long, imageUri: String)
    @Query("SELECT * FROM artists WHERE id IN (:ids)") fun observeByIds(ids: List<Long>): Flow<List<ArtistEntity>>
    @Query("SELECT * FROM artists WHERE normalizedName IN (:normalizedNames)") suspend fun findByNormalizedNames(normalizedNames: List<String>): List<ArtistEntity>
    @Query("SELECT artists.*, COUNT(DISTINCT songs.id) AS songCount FROM artists INNER JOIN song_artists ON artists.id = song_artists.artistId INNER JOIN songs ON songs.id = song_artists.songId WHERE songs.isBlacklisted = 0 GROUP BY artists.id HAVING SUM(songs.playCount) > 0 ORDER BY SUM(songs.playCount) DESC, MAX(songs.lastPlayedEpochMs) DESC LIMIT :limit")
    fun observeMostListened(limit: Int): Flow<List<ArtistSummary>>
    @Query("SELECT * FROM artists ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<ArtistEntity>>
    @Query("SELECT artists.*, COUNT(DISTINCT songs.id) AS songCount FROM artists INNER JOIN song_artists ON artists.id = song_artists.artistId INNER JOIN songs ON songs.id = song_artists.songId WHERE artists.normalizedName != '' AND songs.isBlacklisted = 0 GROUP BY artists.id ORDER BY CASE WHEN :sortMode = 0 THEN " + ARTIST_NAME_GROUP + " END ASC, CASE WHEN :sortMode = 0 AND " + ARTIST_NAME_GROUP + " = 0 AND :ascending = 1 THEN name END COLLATE NOCASE ASC, CASE WHEN :sortMode = 0 AND " + ARTIST_NAME_GROUP + " = 0 AND :ascending = 0 THEN name END COLLATE NOCASE DESC, CASE WHEN :sortMode = 0 AND :ascending = 1 THEN replace(normalizedName, 'ñ', 'n~') END ASC, CASE WHEN :sortMode = 0 AND :ascending = 0 THEN replace(normalizedName, 'ñ', 'n~') END DESC, CASE WHEN :sortMode = 1 AND :ascending = 1 THEN songCount END ASC, CASE WHEN :sortMode = 1 AND :ascending = 0 THEN songCount END DESC, normalizedName ASC, name COLLATE NOCASE ASC, artists.id ASC")
    fun pagingSummaries(sortMode: Int = 1, ascending: Boolean = false): PagingSource<Int, ArtistSummary>
    @Query("SELECT artists.*, COUNT(DISTINCT songs.id) AS songCount FROM artists INNER JOIN song_artists ON artists.id = song_artists.artistId INNER JOIN songs ON songs.id = song_artists.songId WHERE artists.normalizedName != '' AND songs.isBlacklisted = 0 AND (artists.normalizedName LIKE '%' || :query || '%' OR lower(artists.name) LIKE '%' || :rawQuery || '%') GROUP BY artists.id ORDER BY artists.name COLLATE NOCASE LIMIT :limit")
    suspend fun searchSummaries(query: String, rawQuery: String, limit: Int = 12): List<ArtistSummary>
    @Query("SELECT COUNT(*) FROM artists WHERE EXISTS (SELECT 1 FROM song_artists INNER JOIN songs ON songs.id = song_artists.songId WHERE song_artists.artistId = artists.id AND songs.isBlacklisted = 0) AND normalizedName != '' AND (" + ARTIST_NAME_GROUP + " < 2 OR (" + ARTIST_NAME_GROUP + " = 2 AND replace(normalizedName, 'ñ', 'n~') < lower(:letter)))") suspend fun indexForLetter(letter: String): Int
    @Query("SELECT artists.*, COUNT(DISTINCT songs.id) AS songCount FROM artists INNER JOIN song_artists ON artists.id = song_artists.artistId INNER JOIN songs ON songs.id = song_artists.songId WHERE songs.lastPlayedEpochMs IS NOT NULL GROUP BY artists.id ORDER BY MAX(songs.lastPlayedEpochMs) DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int): Flow<List<ArtistSummary>>
}

@Dao
interface AlbumDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(album: AlbumEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(albums: List<AlbumEntity>): List<Long>
    @Update suspend fun updateAll(albums: List<AlbumEntity>)
    @Query("SELECT * FROM albums") suspend fun allAlbums(): List<AlbumEntity>
    @Query("SELECT * FROM albums WHERE id IN (:ids)") suspend fun albumsByIds(ids: List<Long>): List<AlbumEntity>
    @Query("SELECT * FROM albums WHERE id = :id LIMIT 1") suspend fun findById(id: Long): AlbumEntity?
    @Query("UPDATE albums SET artworkUri = :artworkUri WHERE id = :albumId") suspend fun updateArtwork(albumId: Long, artworkUri: String?)
    @Query("UPDATE albums SET description = :description WHERE id = :id") suspend fun updateDescription(id: Long, description: String)
    @Query("UPDATE albums SET releaseType = :releaseType WHERE id = :id") suspend fun updateReleaseType(id: Long, releaseType: String?)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertArtists(refs: List<AlbumArtistCrossRef>)
    @Query("DELETE FROM album_artists WHERE albumId IN (:albumIds)") suspend fun deleteArtistsForAlbums(albumIds: List<Long>)
    @Query("SELECT * FROM albums ORDER BY title COLLATE NOCASE") fun observeAll(): Flow<List<AlbumEntity>>
    @Query("SELECT COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum') AS albumTitle, COALESCE(NULLIF(MIN(NULLIF(TRIM(albumArtistDisplay), '')), ''), MIN(artistDisplay), 'Artista desconocido') AS artistDisplay, COUNT(*) AS trackCount, MIN(albumId) AS albumId, MIN(artworkOverrideUri) AS artworkUri, MIN(contentUri) AS contentUri, MIN(NULLIF(TRIM(albumArtistDisplay), '')) AS albumArtistDisplay FROM songs GROUP BY COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum'), lower(COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay)) ORDER BY CASE WHEN :sortMode = 0 THEN " + ALBUM_INITIAL_GROUP + " END ASC, CASE WHEN :sortMode = 0 AND :ascending = 1 THEN " + ALBUM_TITLE_SORT + " END COLLATE NOCASE ASC, CASE WHEN :sortMode = 0 AND :ascending = 0 THEN " + ALBUM_TITLE_SORT + " END COLLATE NOCASE DESC, CASE WHEN :sortMode = 1 AND :ascending = 1 THEN artistDisplay END COLLATE NOCASE ASC, CASE WHEN :sortMode = 1 AND :ascending = 0 THEN artistDisplay END COLLATE NOCASE DESC, CASE WHEN :sortMode = 2 AND :ascending = 1 THEN trackCount END ASC, CASE WHEN :sortMode = 2 AND :ascending = 0 THEN trackCount END DESC, albumTitle COLLATE NOCASE, artistDisplay COLLATE NOCASE")
    fun pagingSummaries(sortMode: Int = 0, ascending: Boolean = true): PagingSource<Int, AlbumSummary>
    @Query("SELECT COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum') AS albumTitle, COALESCE(NULLIF(MIN(NULLIF(TRIM(albumArtistDisplay), '')), ''), MIN(artistDisplay), 'Artista desconocido') AS artistDisplay, COUNT(*) AS trackCount, MIN(albumId) AS albumId, MIN(artworkOverrideUri) AS artworkUri, MIN(contentUri) AS contentUri, MIN(NULLIF(TRIM(albumArtistDisplay), '')) AS albumArtistDisplay FROM songs WHERE isBlacklisted = 0 GROUP BY COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum'), lower(COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay)) HAVING SUM(playCount) > 0 ORDER BY SUM(playCount) DESC, MAX(lastPlayedEpochMs) DESC LIMIT :limit")
    fun observeMostListened(limit: Int): Flow<List<AlbumSummary>>
    @Query("SELECT COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum') AS albumTitle, COALESCE(NULLIF(MIN(NULLIF(TRIM(albumArtistDisplay), '')), ''), MIN(artistDisplay), 'Artista desconocido') AS artistDisplay, COUNT(*) AS trackCount, MIN(albumId) AS albumId, MIN(artworkOverrideUri) AS artworkUri, MIN(contentUri) AS contentUri, MIN(NULLIF(TRIM(albumArtistDisplay), '')) AS albumArtistDisplay FROM songs WHERE albumTitle = :title AND (:artist = '' OR COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay) = :artist) GROUP BY COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum'), lower(COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay)) ORDER BY trackCount DESC LIMIT 1")
    suspend fun summaryByTitle(title: String, artist: String = ""): AlbumSummary?
    @Query("SELECT COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum') AS albumTitle, COALESCE(NULLIF(MIN(NULLIF(TRIM(albumArtistDisplay), '')), ''), MIN(artistDisplay), 'Artista desconocido') AS artistDisplay, COUNT(*) AS trackCount, MIN(albumId) AS albumId, MIN(artworkOverrideUri) AS artworkUri, MIN(contentUri) AS contentUri, MIN(NULLIF(TRIM(albumArtistDisplay), '')) AS albumArtistDisplay FROM songs WHERE lower(COALESCE(albumTitle, '')) LIKE '%' || :rawQuery || '%' OR lower(COALESCE(albumArtistDisplay, '')) LIKE '%' || :rawQuery || '%' OR lower(artistDisplay) LIKE '%' || :rawQuery || '%' GROUP BY COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum'), lower(COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay)) ORDER BY albumTitle COLLATE NOCASE LIMIT :limit")
    suspend fun searchSummaries(rawQuery: String, limit: Int = 12): List<AlbumSummary>
    @Query("SELECT COUNT(*) FROM (SELECT COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum') AS label FROM songs GROUP BY COALESCE(NULLIF(TRIM(albumTitle), ''), 'Sin álbum'), lower(COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay))) WHERE " + ALBUM_LABEL_INITIAL_GROUP + " = 0 OR (" + ALBUM_LABEL_INITIAL_GROUP + " = 1 AND " + ALBUM_LABEL_SORT + " < lower(:letter) COLLATE NOCASE)") suspend fun indexForLetter(letter: String): Int
}

@Dao
interface SongDao {
    @Query("SELECT songs.* FROM songs INNER JOIN listening_sessions ON listening_sessions.songId = songs.id WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs GROUP BY songs.id ORDER BY SUM(listening_sessions.listenedMillis) DESC, COUNT(listening_sessions.id) DESC, songs.title COLLATE NOCASE")
    suspend fun songsListenedBetween(startEpochMs: Long, endEpochMs: Long): List<SongEntity>
    @Query("SELECT id, title, artistDisplay, albumTitle FROM songs WHERE id > :afterId AND searchIndex = '' ORDER BY id LIMIT :limit") suspend fun songsMissingSearchIndex(afterId: Long, limit: Int): List<SearchIndexRow>
    @Query("SELECT * FROM songs WHERE isMetadataEdited = 0") suspend fun songsWithMojibake(): List<SongEntity>
    @Query("SELECT * FROM songs") suspend fun allSongsRaw(): List<SongEntity>
    @Query("UPDATE songs SET searchIndex = :searchIndex WHERE id = :id") suspend fun updateSearchIndex(id: Long, searchIndex: String)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(song: SongEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(songs: List<SongEntity>): List<Long>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertArtists(refs: List<SongArtistCrossRef>)
    @Query("DELETE FROM song_artists WHERE songId = :songId") suspend fun deleteArtists(songId: Long)
    @Query("DELETE FROM song_artists WHERE songId IN (:songIds)") suspend fun deleteArtistsForSongs(songIds: List<Long>)
    @Update suspend fun update(song: SongEntity)
    @Update suspend fun updateAll(songs: List<SongEntity>)
    @Query("SELECT * FROM songs WHERE id = :id") fun observeById(id: Long): Flow<SongEntity?>
    @Query("SELECT * FROM songs WHERE id = :id") suspend fun getById(id: Long): SongEntity?
    @Query("SELECT * FROM songs WHERE contentUri = :uri LIMIT 1") suspend fun findByUri(uri: String): SongEntity?
    @Query("SELECT * FROM songs WHERE contentUri IN (:uris)") suspend fun findByUris(uris: List<String>): List<SongEntity>
    @Query("SELECT * FROM songs WHERE sourcePathKey IN (:keys)") suspend fun findBySourcePathKeys(keys: List<String>): List<SongEntity>
    @Query("SELECT sourcePathKey FROM songs WHERE sourcePathKey = :prefix OR sourcePathKey LIKE :prefix || '/%'") suspend fun sourcePathKeysBelow(prefix: String): List<String>
    @Query("SELECT sourcePathKey FROM songs WHERE sourcePathKey IS NOT NULL") suspend fun allSourcePathKeys(): List<String>
    @Query("DELETE FROM songs WHERE sourcePathKey = :prefix OR sourcePathKey LIKE :prefix || '/%'") suspend fun deleteBySourcePathPrefix(prefix: String): Int
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 ORDER BY isPinned DESC, title COLLATE NOCASE") fun observeAll(): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 1 ORDER BY title COLLATE NOCASE") fun observeBlacklisted(): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 ORDER BY " + MUSIC_INITIAL_GROUP + ", " + MUSIC_TITLE_SORT + " COLLATE NOCASE, id") fun pagingSource(): PagingSource<Int, SongEntity>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 ORDER BY " + MUSIC_INITIAL_GROUP + ", " + MUSIC_TITLE_SORT + " COLLATE NOCASE, id") suspend fun allForQueue(): List<SongEntity>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND (:query = '' OR searchIndex LIKE '%' || :query || '%' OR lower(title || ' ' || artistDisplay || ' ' || COALESCE(albumTitle, '')) LIKE '%' || :rawQuery || '%') ORDER BY CASE WHEN :sortMode = 0 THEN " + MUSIC_INITIAL_GROUP + " END ASC, CASE WHEN :sortMode = 0 AND :ascending = 1 THEN " + MUSIC_TITLE_SORT + " END COLLATE NOCASE ASC, CASE WHEN :sortMode = 0 AND :ascending = 0 THEN " + MUSIC_TITLE_SORT + " END COLLATE NOCASE DESC, CASE WHEN :sortMode = 1 AND :ascending = 1 THEN artistDisplay END COLLATE NOCASE ASC, CASE WHEN :sortMode = 1 AND :ascending = 0 THEN artistDisplay END COLLATE NOCASE DESC, CASE WHEN :sortMode = 2 AND :ascending = 1 THEN albumTitle END COLLATE NOCASE ASC, CASE WHEN :sortMode = 2 AND :ascending = 0 THEN albumTitle END COLLATE NOCASE DESC, CASE WHEN :sortMode = 3 AND :ascending = 1 THEN durationMs END ASC, CASE WHEN :sortMode = 3 AND :ascending = 0 THEN durationMs END DESC, CASE WHEN :sortMode = 4 AND :ascending = 1 THEN dateAddedEpochMs END ASC, CASE WHEN :sortMode = 4 AND :ascending = 0 THEN dateAddedEpochMs END DESC, CASE WHEN :sortMode = 5 AND :ascending = 1 THEN playCount END ASC, CASE WHEN :sortMode = 5 AND :ascending = 0 THEN playCount END DESC, " + MUSIC_TITLE_SORT + " COLLATE NOCASE, id")
    fun searchPagingSource(query: String, rawQuery: String, sortMode: Int = 0, ascending: Boolean = true): PagingSource<Int, SongEntity>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND (searchIndex LIKE '%' || :query || '%' OR lower(title || ' ' || artistDisplay || ' ' || COALESCE(albumTitle, '')) LIKE '%' || :rawQuery || '%') ORDER BY isPinned DESC, title COLLATE NOCASE LIMIT :limit")
    suspend fun searchNow(query: String, rawQuery: String, limit: Int = 12): List<SongEntity>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND lower(genreDisplay) LIKE '%' || lower(:genre) || '%' ORDER BY playCount DESC, title COLLATE NOCASE LIMIT :limit")
    suspend fun genreArtworkSongs(genre: String, limit: Int = 3): List<SongEntity>
    @Query("SELECT COUNT(*) FROM songs WHERE isBlacklisted = 0 AND (" + MUSIC_INITIAL_GROUP + " = 0 OR (" + MUSIC_INITIAL_GROUP + " = 1 AND " + MUSIC_TITLE_SORT + " < lower(:letter) COLLATE NOCASE)) AND (:query = '' OR searchIndex LIKE '%' || :query || '%')") suspend fun indexForLetter(letter: String, query: String): Int
    @Query("SELECT * FROM songs WHERE albumTitle = :albumTitle ORDER BY COALESCE(discNumber, 1), COALESCE(trackNumber, 2147483647), title COLLATE NOCASE, id")
    suspend fun songsForAlbum(albumTitle: String): List<SongEntity>
    @Query("SELECT * FROM songs WHERE albumTitle = :title AND COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay) = :artist ORDER BY COALESCE(discNumber, 1), COALESCE(trackNumber, 2147483647), title COLLATE NOCASE, id")
    suspend fun songsForAlbumIdentity(title: String, artist: String): List<SongEntity>
    @Query("SELECT songs.* FROM songs INNER JOIN song_artists ON songs.id = song_artists.songId WHERE song_artists.artistId = :artistId ORDER BY songs.title COLLATE NOCASE")
    suspend fun songsForArtist(artistId: Long): List<SongEntity>
    @Query("SELECT COALESCE(NULLIF(TRIM(genreDisplay), ''), 'Sin género') AS genreDisplay, COUNT(*) AS songCount FROM songs GROUP BY COALESCE(NULLIF(TRIM(genreDisplay), ''), 'Sin género') ORDER BY songCount DESC, genreDisplay COLLATE NOCASE")
    fun pagingGenres(): PagingSource<Int, GenreSummary>
    @Query("SELECT COALESCE(NULLIF(TRIM(genreDisplay), ''), 'Sin género') AS genreDisplay, COUNT(*) AS songCount FROM songs WHERE isBlacklisted = 0 GROUP BY COALESCE(NULLIF(TRIM(genreDisplay), ''), 'Sin género') ORDER BY songCount DESC, genreDisplay COLLATE NOCASE")
    suspend fun allGenreSummaries(): List<GenreSummary>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND genreDisplay LIKE '%' || :genre || '%' ORDER BY title COLLATE NOCASE")
    suspend fun genreCandidates(genre: String): List<SongEntity>
    @Query("SELECT * FROM songs WHERE COALESCE(NULLIF(TRIM(genreDisplay), ''), 'Sin género') = :genre ORDER BY title COLLATE NOCASE")
    suspend fun songsForGenre(genre: String): List<SongEntity>
    @Query("SELECT COUNT(*) FROM songs") fun observeCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM songs") suspend fun countNow(): Int
    @Query("SELECT COALESCE(MAX(dateAddedEpochMs), 0) FROM songs WHERE contentUri LIKE 'content://media/%'") suspend fun newestMediaStoreDateAddedEpochMs(): Long
    @Query("SELECT lyricsText FROM songs WHERE id = :songId LIMIT 1") suspend fun getLyrics(songId: Long): String?
    @Query("UPDATE songs SET lyricsText = :lyrics WHERE id = :songId") suspend fun updateLyrics(songId: Long, lyrics: String)
    @Query("UPDATE songs SET artworkOverrideUri = :artworkUri WHERE albumTitle = :albumTitle AND artistDisplay = :artistDisplay") suspend fun updateAlbumArtwork(albumTitle: String, artistDisplay: String, artworkUri: String)
    @Query("UPDATE songs SET artworkOverrideUri = :artworkUri WHERE albumId = :albumId") suspend fun updateArtworkForAlbumId(albumId: Long, artworkUri: String?)
    @Query("UPDATE songs SET artworkOverrideUri = :artworkUri WHERE albumTitle = :albumTitle AND COALESCE(NULLIF(TRIM(albumArtistDisplay), ''), artistDisplay) = :albumArtist") suspend fun updateArtworkForAlbum(albumTitle: String, albumArtist: String, artworkUri: String?)
    @Query("UPDATE songs SET isFavorite = CASE WHEN isFavorite = 1 THEN 0 ELSE 1 END WHERE id = :songId") suspend fun toggleFavorite(songId: Long)
    @Query("UPDATE songs SET isPinned = :pinned WHERE id = :songId") suspend fun setPinned(songId: Long, pinned: Boolean)
    @Query("UPDATE songs SET isBlacklisted = :blacklisted WHERE id = :songId") suspend fun setBlacklisted(songId: Long, blacklisted: Boolean)
    @Query("SELECT * FROM songs WHERE isFavorite = 1 AND isBlacklisted = 0 ORDER BY isPinned DESC, lastPlayedEpochMs DESC, title COLLATE NOCASE") fun observeFavorites(): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE isPinned = 1 AND isBlacklisted = 0 ORDER BY lastPlayedEpochMs DESC, title COLLATE NOCASE") fun observePinned(): Flow<List<SongEntity>>
    @Query("SELECT COUNT(*) AS totalSongs, COALESCE(SUM(playCount), 0) AS totalPlays, (SELECT COALESCE(SUM(listenedMillis), 0) FROM listening_sessions) AS listenedMillis FROM songs")
    fun observeListeningStats(): Flow<ListeningStats>
    @Query("SELECT artists.name AS label, SUM(songs.playCount) AS plays, artists.imageUri AS artworkUri, NULL AS albumId FROM songs INNER JOIN song_artists ON songs.id = song_artists.songId INNER JOIN artists ON artists.id = song_artists.artistId WHERE songs.isBlacklisted = 0 GROUP BY artists.id ORDER BY plays DESC, artists.name COLLATE NOCASE LIMIT :limit")
    fun observeTopListeningArtists(limit: Int): Flow<List<ListeningRank>>
    @Query("SELECT COUNT(*) AS totalPlays, COUNT(DISTINCT listening_sessions.songId) AS uniqueSongs, COALESCE(SUM(listening_sessions.listenedMillis), 0) AS listenedMillis, COUNT(DISTINCT songs.artistDisplay) AS uniqueArtists, COUNT(DISTINCT songs.albumTitle) AS uniqueAlbums FROM listening_sessions INNER JOIN songs ON songs.id = listening_sessions.songId WHERE listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs")
    fun observeWrappedTotals(startEpochMs: Long, endEpochMs: Long): Flow<com.beatlyd.data.local.relation.ListeningPeriodTotals>
    @Query("SELECT songs.id AS songId, songs.title AS title, songs.artistDisplay AS artistDisplay, songs.contentUri AS contentUri, COALESCE(songs.artworkOverrideUri, albums.artworkUri, CASE WHEN songs.albumId IS NOT NULL THEN 'content://media/external/audio/albumart/' || songs.albumId END) AS artworkUri, songs.albumTitle AS albumTitle, songs.albumId AS albumId, COUNT(listening_sessions.id) AS plays, COALESCE(SUM(listening_sessions.listenedMillis), 0) AS listenedMillis FROM listening_sessions INNER JOIN songs ON songs.id = listening_sessions.songId LEFT JOIN albums ON albums.id = songs.albumId WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs GROUP BY songs.id ORDER BY plays DESC, listenedMillis DESC, songs.title COLLATE NOCASE LIMIT :limit")
    fun observeWrappedTracks(startEpochMs: Long, endEpochMs: Long, limit: Int = 5): Flow<List<com.beatlyd.data.local.relation.WrappedTrackRank>>
    @Query("SELECT artists.id AS artistId, artists.name AS label, artists.imageUri AS artworkUri, COUNT(listening_sessions.id) AS plays, COALESCE(SUM(listening_sessions.listenedMillis), 0) AS listenedMillis FROM listening_sessions INNER JOIN songs ON songs.id = listening_sessions.songId INNER JOIN song_artists ON song_artists.songId = songs.id INNER JOIN artists ON artists.id = song_artists.artistId WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs GROUP BY artists.id ORDER BY listenedMillis DESC, plays DESC, artists.name COLLATE NOCASE LIMIT :limit")
    fun observeWrappedArtists(startEpochMs: Long, endEpochMs: Long, limit: Int = 5): Flow<List<com.beatlyd.data.local.relation.WrappedArtistRank>>
    @Query("SELECT songs.albumTitle AS label, songs.artistDisplay AS artistDisplay, MIN(songs.artworkOverrideUri) AS artworkUri, MIN(songs.albumId) AS albumId, COUNT(*) AS plays, SUM(listening_sessions.listenedMillis) AS listenedMillis FROM listening_sessions INNER JOIN songs ON songs.id = listening_sessions.songId WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs AND songs.albumTitle IS NOT NULL GROUP BY songs.albumTitle, songs.artistDisplay ORDER BY plays DESC, listenedMillis DESC LIMIT :limit")
    fun observeWrappedAlbums(startEpochMs: Long, endEpochMs: Long, limit: Int = 5): Flow<List<com.beatlyd.data.local.relation.WrappedAlbumRank>>
    @Query("SELECT COALESCE(NULLIF(TRIM(songs.genreDisplay), ''), 'Sin género') AS label, COUNT(listening_sessions.id) AS plays FROM listening_sessions INNER JOIN songs ON songs.id = listening_sessions.songId WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :startEpochMs AND listening_sessions.startedAtEpochMs < :endEpochMs GROUP BY COALESCE(NULLIF(TRIM(songs.genreDisplay), ''), 'Sin género') ORDER BY plays DESC, label COLLATE NOCASE LIMIT :limit")
    fun observeWrappedGenres(startEpochMs: Long, endEpochMs: Long, limit: Int = 8): Flow<List<com.beatlyd.data.local.relation.WrappedGenreRank>>
    @Query("SELECT COALESCE(NULLIF(TRIM(songs.albumTitle), ''), 'Sin álbum') AS label, SUM(songs.playCount) AS plays, MIN(songs.artworkOverrideUri) AS artworkUri, MIN(songs.albumId) AS albumId FROM songs WHERE songs.isBlacklisted = 0 GROUP BY COALESCE(NULLIF(TRIM(songs.albumTitle), ''), 'Sin álbum') ORDER BY plays DESC, label COLLATE NOCASE LIMIT :limit")
    fun observeTopListeningAlbums(limit: Int): Flow<List<ListeningRank>>
    @Query("SELECT COALESCE(NULLIF(TRIM(songs.genreDisplay), ''), 'Sin género') AS label, SUM(songs.playCount) AS plays, NULL AS artworkUri, NULL AS albumId FROM songs WHERE songs.isBlacklisted = 0 GROUP BY COALESCE(NULLIF(TRIM(songs.genreDisplay), ''), 'Sin género') ORDER BY plays DESC, label COLLATE NOCASE LIMIT :limit")
    fun observeTopListeningGenres(limit: Int): Flow<List<ListeningRank>>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND lastPlayedEpochMs IS NOT NULL ORDER BY lastPlayedEpochMs DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 ORDER BY dateAddedEpochMs DESC, id DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE isBlacklisted = 0 AND playCount > 0 ORDER BY playCount DESC, lastPlayedEpochMs DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int): Flow<List<SongEntity>>
    @Query("SELECT songs.* FROM songs INNER JOIN listening_sessions ON listening_sessions.songId = songs.id WHERE songs.isBlacklisted = 0 AND listening_sessions.startedAtEpochMs >= :sinceEpochMs GROUP BY songs.id HAVING COUNT(listening_sessions.id) >= 2 ORDER BY COUNT(listening_sessions.id) DESC, MAX(listening_sessions.startedAtEpochMs) DESC LIMIT :limit")
    fun observeRepeatedSongs(sinceEpochMs: Long, limit: Int): Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE lastPlayedEpochMs IS NULL OR lastPlayedEpochMs < :before ORDER BY playCount DESC, dateAddedEpochMs DESC LIMIT :limit")
    fun observeRediscover(before: Long, limit: Int): Flow<List<SongEntity>>
    @Transaction @Query("SELECT * FROM songs WHERE id = :id") suspend fun getWithArtists(id: Long): SongWithArtists?
    @Transaction @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE") fun observeAllWithArtists(): Flow<List<SongWithArtists>>
    @Query("UPDATE songs SET year = :year WHERE id = :id AND (year IS NULL OR year = 0)") suspend fun fillYear(id: Long, year: Int)
    @Query("UPDATE songs SET playCount = MAX(playCount, (SELECT COUNT(*) FROM listening_sessions WHERE songId = :id)), lastPlayedEpochMs = MAX(COALESCE(lastPlayedEpochMs, 0), COALESCE((SELECT MAX(startedAtEpochMs) FROM listening_sessions WHERE songId = :id), 0)) WHERE id = :id")
    suspend fun reconcileListeningHistory(id: Long)
    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedEpochMs = :playedAt WHERE id = :id") suspend fun recordPlay(id: Long, playedAt: Long)
    @Query("DELETE FROM songs WHERE contentUri LIKE 'content://media/%' AND lastScannedEpochMs < :scanStartedAt") suspend fun deleteNotSeenInScan(scanStartedAt: Long): Int
    @Query("DELETE FROM songs WHERE id = :id") suspend fun deleteSongById(id: Long): Int
    @Query("SELECT * FROM songs WHERE lastPlayedEpochMs IS NULL OR lastPlayedEpochMs < :before ORDER BY playCount ASC, dateAddedEpochMs DESC LIMIT :limit") suspend fun findLongUnplayed(before: Long, limit: Int): List<SongEntity>
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists") suspend fun allPlaylists(): List<PlaylistEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(playlist: PlaylistEntity): Long
    @Query("DELETE FROM playlists WHERE id = :playlistId") suspend fun deletePlaylist(playlistId: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addSongs(refs: List<PlaylistSongCrossRef>)
    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId") suspend fun removeSong(playlistId: Long, songId: Long)
    @Query("UPDATE playlist_songs SET position = :position WHERE playlistId = :playlistId AND songId = :songId") suspend fun moveSong(playlistId: Long, songId: Long, position: Int)
    @Query("SELECT songs.* FROM songs INNER JOIN playlist_songs ON songs.id = playlist_songs.songId WHERE playlist_songs.playlistId = :playlistId ORDER BY playlist_songs.position ASC")
    suspend fun listSongsInOrder(playlistId: Long): List<SongEntity>
    @Query("SELECT songs.* FROM songs INNER JOIN playlist_songs ON songs.id = playlist_songs.songId WHERE playlist_songs.playlistId = :playlistId ORDER BY playlist_songs.position ASC LIMIT :limit")
    suspend fun previewSongsInOrder(playlistId: Long, limit: Int = 4): List<SongEntity>
    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun countSongs(playlistId: Long): Int
    @Transaction @Query("SELECT * FROM playlists WHERE id = :id") fun observeWithSongs(id: Long): Flow<PlaylistWithSongs?>
    @Query("SELECT * FROM playlists ORDER BY " + PLAYLIST_INITIAL_GROUP + ", " + PLAYLIST_NAME_SORT + " COLLATE NOCASE") fun observeAll(): Flow<List<PlaylistEntity>>
    @Query("SELECT * FROM playlists WHERE lower(name) LIKE '%' || :query || '%' ORDER BY name COLLATE NOCASE LIMIT :limit") suspend fun search(query: String, limit: Int = 12): List<PlaylistEntity>
    @Query("SELECT COUNT(*) FROM playlists WHERE " + PLAYLIST_INITIAL_GROUP + " = 0 OR (" + PLAYLIST_INITIAL_GROUP + " = 1 AND " + PLAYLIST_NAME_SORT + " < lower(:letter) COLLATE NOCASE)") suspend fun indexForLetter(letter: String): Int
    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1") suspend fun getById(playlistId: Long): PlaylistEntity?
    @Query("UPDATE playlists SET artworkUri = :artworkUri WHERE id = :playlistId") suspend fun updateArtwork(playlistId: Long, artworkUri: String)
}

@Dao
interface ListeningSessionDao {
    @Query("SELECT * FROM listening_sessions") suspend fun allSessions(): List<ListeningSessionEntity>
    @Insert suspend fun insert(session: ListeningSessionEntity): Long
    @Query("UPDATE listening_sessions SET listenedMillis = listenedMillis + :deltaMillis WHERE id = :sessionId") suspend fun addListenedTime(sessionId: Long, deltaMillis: Long)
    @Query("SELECT * FROM listening_sessions WHERE startedAtEpochMs >= :sinceEpochMs ORDER BY startedAtEpochMs DESC") fun observeSince(sinceEpochMs: Long): Flow<List<ListeningSessionEntity>>
    @Query("SELECT COUNT(*) AS total, COALESCE(AVG(listenedMillis), 0) AS averageMillis, COALESCE(MAX(listenedMillis), 0) AS longestMillis FROM listening_sessions WHERE startedAtEpochMs >= :startEpochMs AND startedAtEpochMs < :endEpochMs")
    fun observeStats(startEpochMs: Long, endEpochMs: Long): Flow<com.beatlyd.data.local.relation.ListeningSessionStats>
    @Query("SELECT ((CAST(strftime('%w', startedAtEpochMs / 1000, 'unixepoch', 'localtime') AS INTEGER) + 6) % 7) AS dayIndex, (CAST(strftime('%H', startedAtEpochMs / 1000, 'unixepoch', 'localtime') AS INTEGER) / 4) AS timeSlot, COALESCE(SUM(listenedMillis), 0) AS listenedMillis FROM listening_sessions WHERE startedAtEpochMs >= :startEpochMs AND startedAtEpochMs < :endEpochMs GROUP BY dayIndex, timeSlot")
    fun observeHeatmap(startEpochMs: Long, endEpochMs: Long): Flow<List<com.beatlyd.data.local.relation.ListeningHeatmapCell>>
}
