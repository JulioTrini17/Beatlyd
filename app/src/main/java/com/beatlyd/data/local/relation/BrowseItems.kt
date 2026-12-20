package com.beatlyd.data.local.relation

import androidx.room.Embedded
import com.beatlyd.data.local.entity.ArtistEntity

data class AlbumSummary(
    val albumTitle: String,
    val artistDisplay: String,
    val trackCount: Int,
    val albumId: Long?,
    val artworkUri: String? = null,
    val contentUri: String? = null,
    val albumArtistDisplay: String? = null,
)

data class ArtistSummary(
    @Embedded val artist: ArtistEntity,
    val songCount: Int,
)

data class GenreSummary(
    val genreDisplay: String,
    val songCount: Int,
)

data class SearchIndexRow(val id: Long, val title: String, val artistDisplay: String, val albumTitle: String?)
