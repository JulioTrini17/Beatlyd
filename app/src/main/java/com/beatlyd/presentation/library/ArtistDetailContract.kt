package com.beatlyd.presentation.library

import androidx.compose.runtime.Immutable
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.relation.AlbumSummary
import com.beatlyd.domain.model.Song

/**
 * Sections available inside [ArtistDetailScreen].
 * [OVERVIEW] displays the full vertical artist screen; the other entries open
 * dedicated "Ver todo" views for each section.
 */
enum class ArtistDetailSection(val label: String) {
    OVERVIEW("Artista"),
    SONGS("Canciones"),
    ALBUMS("Álbumes"),
    SINGLES("Sencillos"),
    APPEARS_IN("Aparece en"),
}

enum class ArtistAlbumSortMode(val label: String) {
    NAME("Nombre"), TRACKS("Número de canciones"), YEAR("Año"), DURATION("Duración"),
}

/** Sort modes for the artist's song list. */
enum class ArtistSongSortMode(val label: String) {
    TITLE("Nombre"),
    ALBUM("Álbum"),
    DURATION("Duración"),
    YEAR("Año"),
    PLAY_COUNT("Reproducciones"),
}

/**
 * Biography card state sourced from the external metadata APIs and local cache.
 */
@Immutable
sealed interface ArtistBioUiState {
    data object Loading : ArtistBioUiState

    @Immutable
    data class Content(
        val summary: String,
        val fullBiography: String,
        val origin: String? = null,
        val genre: String? = null,
        val activeYears: String? = null,
        val tags: List<String> = emptyList(),
        val sourceUrl: String? = null,
        val isExpanded: Boolean = false,
    ) : ArtistBioUiState {
        val hasExpandableDetails: Boolean
            get() = fullBiography.trim() != summary.trim() ||
                !origin.isNullOrBlank() ||
                !genre.isNullOrBlank() ||
                !activeYears.isNullOrBlank() ||
                tags.isNotEmpty() ||
                !sourceUrl.isNullOrBlank()
    }

    data object Empty : ArtistBioUiState

    @Immutable
    data class Error(
        val message: String = "No se pudo obtener la biografía del artista.",
    ) : ArtistBioUiState
}

/**
 * Represents a release (album or 1-track single) owned by the selected artist.
 */
@Immutable
data class ArtistAlbumItem(
    val key: String,
    val albumId: Long?,
    val title: String,
    val artistDisplay: String,
    val year: Int?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val artworkUri: String?,
    val contentUri: String?,
    val tracks: List<Song>,
    val releaseType: String? = null,
) {
    fun toAlbumSummary(): AlbumSummary = AlbumSummary(
        albumTitle = title,
        artistDisplay = artistDisplay,
        trackCount = trackCount,
        albumId = albumId,
        artworkUri = artworkUri,
        contentUri = contentUri,
        albumArtistDisplay = artistDisplay,
    )
}

/**
 * Represents a track belonging to the selected artist's detail view.
 */
@Immutable
data class ArtistSongItem(
    val song: Song,
    val id: Long = song.id,
    val title: String,
    val albumTitle: String,
    val artistDisplay: String,
    val durationMs: Long,
    val durationFormatted: String,
    val artworkUri: String?,
    val contentUri: String,
    val isFavorite: Boolean,
    val year: Int?,
    val playCount: Long,
)

/**
 * Represents an external album (collaboration, guest appearance, or compilation)
 * where the selected artist appears, strictly excluding the artist's own releases.
 */
@Immutable
data class AppearsInAlbumItem(
    val key: String,
    val albumId: Long?,
    val albumTitle: String,
    val primaryArtist: String,
    val year: Int?,
    val artistTrackCount: Int,
    val artworkUri: String?,
    val contentUri: String?,
    val tracks: List<Song>,
) {
    fun toAlbumSummary(): AlbumSummary = AlbumSummary(
        albumTitle = albumTitle,
        artistDisplay = primaryArtist,
        trackCount = artistTrackCount,
        albumId = albumId,
        artworkUri = artworkUri,
        contentUri = contentUri,
        albumArtistDisplay = primaryArtist,
    )
}

/**
 * Single immutable UI state for [ArtistDetailScreen] and all of its "Ver todo" sub-views.
 */
@Immutable
data class ArtistDetailUiState(
    val artistId: Long? = null,
    val artist: ArtistEntity? = null,
    val artistName: String = "",
    val artistImageUri: String? = null,
    val representativeArtworkUri: String? = null,
    val representativeContentUri: String? = null,
    val isLoading: Boolean = false,
    val albumCount: Int = 0,
    val singleCount: Int = 0,
    val songCount: Int = 0,
    val appearsInCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val selectedSection: ArtistDetailSection = ArtistDetailSection.OVERVIEW,
    val bioState: ArtistBioUiState = ArtistBioUiState.Loading,
    val albums: List<ArtistAlbumItem> = emptyList(),
    val singles: List<ArtistAlbumItem> = emptyList(),
    val songs: List<ArtistSongItem> = emptyList(),
    val appearsInAlbums: List<AppearsInAlbumItem> = emptyList(),
    val genres: List<String> = emptyList(),
    val selectedGenreFilter: String? = null,
    val songSortMode: ArtistSongSortMode = ArtistSongSortMode.TITLE,
    val songSortAscending: Boolean = true,
    val sortAlbumsByCount: Boolean = true,
    val albumSortMode: ArtistAlbumSortMode = ArtistAlbumSortMode.TRACKS,
    val albumSortAscending: Boolean = false,
    val tags: List<String> = emptyList(),
    val similarArtists: List<String> = emptyList(),
)
