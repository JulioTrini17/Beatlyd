package com.beatlyd.data.local.relation

data class ListeningPeriodTotals(
    val totalPlays: Long = 0,
    val uniqueSongs: Long = 0,
    val listenedMillis: Long = 0,
    val uniqueArtists: Long = 0,
    val uniqueAlbums: Long = 0,
)

data class ListeningSessionStats(
    val total: Long = 0,
    val averageMillis: Long = 0,
    val longestMillis: Long = 0,
)

data class ListeningHeatmapCell(
    val dayIndex: Int,
    val timeSlot: Int,
    val listenedMillis: Long,
)

data class WrappedTrackRank(
    val songId: Long,
    val title: String,
    val artistDisplay: String,
    val contentUri: String,
    val artworkUri: String?,
    val albumTitle: String?,
    val albumId: Long?,
    val plays: Long,
    val listenedMillis: Long,
)

data class WrappedArtistRank(
    val artistId: Long,
    val label: String,
    val artworkUri: String?,
    val plays: Long,
    val listenedMillis: Long,
)

data class WrappedAlbumRank(
    val label: String,
    val artistDisplay: String,
    val artworkUri: String?,
    val albumId: Long?,
    val plays: Long,
    val listenedMillis: Long,
)

data class WrappedGenreRank(val label: String, val plays: Long)

data class WrappedSnapshot(
    val totals: ListeningPeriodTotals = ListeningPeriodTotals(),
    val songs: List<WrappedTrackRank> = emptyList(),
    val artists: List<WrappedArtistRank> = emptyList(),
    val albums: List<WrappedAlbumRank> = emptyList(),
    val genres: List<WrappedGenreRank> = emptyList(),
)

data class WrappedTimeBucket(val month: Int, val hour: Int, val listenedMillis: Long, val plays: Long)

