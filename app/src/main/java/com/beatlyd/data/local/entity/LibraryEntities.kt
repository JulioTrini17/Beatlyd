package com.beatlyd.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "artists", indices = [Index(value = ["normalizedName"], unique = true), Index(value = ["name"], name = "index_artists_name_sort")])
data class ArtistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val imageUri: String? = null,
    val biography: String? = null,
    val wikipediaUrl: String? = null,
    val suggestedImageUri: String? = null,
    val tagsDisplay: String? = null,
    val similarArtistsDisplay: String? = null,
)

@Entity(tableName = "albums", indices = [Index("title"), Index("artistDisplay")])
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artistDisplay: String,
    val year: Int? = null,
    val artworkUri: String? = null,
    val description: String? = null,
    val releaseType: String? = null,
)

@Entity(
    tableName = "songs",
    foreignKeys = [ForeignKey(
        entity = AlbumEntity::class,
        parentColumns = ["id"],
        childColumns = ["albumId"],
        onDelete = ForeignKey.SET_NULL,
    )],
    indices = [Index("title"), Index("albumId"), Index("albumTitle", "albumArtistDisplay"), Index("searchIndex"), Index("isPinned"), Index("isBlacklisted"), Index("contentUri", unique = true), Index("sourcePathKey", unique = true), Index(value = ["title"], name = "index_songs_title_sort"), Index(value = ["artistDisplay"], name = "index_songs_artist_sort"), Index(value = ["albumTitle"], name = "index_songs_album_sort"), Index(value = ["dateAddedEpochMs"], name = "index_songs_added_sort"), Index(value = ["playCount"], name = "index_songs_play_count_sort"), Index(value = ["lastPlayedEpochMs"], name = "index_songs_last_played_sort")],
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val albumId: Long? = null,
    val artistDisplay: String,
    val durationMs: Long,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    val mimeType: String? = null,
    val bitrate: Int? = null,
    val sampleRate: Int? = null,
    val channels: Int? = null,
    val contentUri: String,
    val dateAddedEpochMs: Long,
    val dateModifiedEpochMs: Long,
    val lastScannedEpochMs: Long = 0,
    val albumTitle: String? = null,
    val albumArtistDisplay: String? = null,
    val composer: String? = null,
    val searchIndex: String = "",
    val genreDisplay: String = "Sin género",
    val sourcePathKey: String? = null,
    val playCount: Long = 0,
    val lastPlayedEpochMs: Long? = null,
    val rating: Float? = null,
    val lyricsText: String? = null,
    val artworkOverrideUri: String? = null,
    val isFavorite: Boolean = false,
    val isMetadataEdited: Boolean = false,
    val isPinned: Boolean = false,
    val isBlacklisted: Boolean = false,
)

@Entity(
    tableName = "song_artists",
    primaryKeys = ["songId", "artistId"],
    foreignKeys = [
        ForeignKey(entity = SongEntity::class, parentColumns = ["id"], childColumns = ["songId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ArtistEntity::class, parentColumns = ["id"], childColumns = ["artistId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("artistId")],
)
data class SongArtistCrossRef(val songId: Long, val artistId: Long, val position: Int)

@Entity(
    tableName = "album_artists",
    primaryKeys = ["albumId", "artistId"],
    foreignKeys = [
        ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ArtistEntity::class, parentColumns = ["id"], childColumns = ["artistId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("artistId")],
)
data class AlbumArtistCrossRef(val albumId: Long, val artistId: Long, val position: Int)

@Entity(tableName = "playlists", indices = [Index("name"), Index(value = ["name"], name = "index_playlists_name_sort")])
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val isSmart: Boolean = false,
    val artworkUri: String? = null,
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(entity = PlaylistEntity::class, parentColumns = ["id"], childColumns = ["playlistId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SongEntity::class, parentColumns = ["id"], childColumns = ["songId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("songId")],
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val position: Int,
    val addedAtEpochMs: Long,
)

@Entity(
    tableName = "listening_sessions",
    foreignKeys = [ForeignKey(entity = SongEntity::class, parentColumns = ["id"], childColumns = ["songId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("songId"), Index("startedAtEpochMs")],
)
data class ListeningSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val startedAtEpochMs: Long,
    val listenedMillis: Long = 0,
)
