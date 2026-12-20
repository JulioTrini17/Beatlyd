package com.beatlyd.domain.model

data class Song(
    val id: Long,
    val title: String,
    val albumId: Long?,
    val artistIds: List<Long>,
    val durationMs: Long,
    val trackNumber: Int?,
    val discNumber: Int?,
    val year: Int?,
    val mimeType: String?,
    val bitrate: Int?,
    val sampleRate: Int?,
    val channels: Int?,
    val contentUri: String,
    val dateAddedEpochMs: Long,
    val dateModifiedEpochMs: Long,
    val artistDisplay: String = "",
    val albumTitle: String? = null,
    val genreDisplay: String = "Sin género",
    val playCount: Long = 0,
    val artworkUri: String? = null,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isBlacklisted: Boolean = false,
    val albumArtistDisplay: String? = null,
    val composer: String? = null,
)

data class Album(
    val id: Long,
    val title: String,
    val artistIds: List<Long>,
    val year: Int?,
    val artworkUri: String?,
)

data class Artist(
    val id: Long,
    val name: String,
    val normalizedName: String,
    val imageUri: String?,
)

data class Playlist(
    val id: Long,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val isSmart: Boolean,
)
