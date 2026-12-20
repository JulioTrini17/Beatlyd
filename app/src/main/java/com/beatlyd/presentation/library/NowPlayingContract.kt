package com.beatlyd.presentation.library

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.beatlyd.domain.model.Song

/**
 * Contract for the modular Now Playing architecture. Every visual style
 * [PlayerThemeStyle] shares this single UI state, the same dynamic color
 * extraction and the same grouped action callbacks.
 */

/** The nine interchangeable player styles. */
enum class PlayerThemeStyle(val label: String, val tag: String) {
    APPLE_IMMERSIVE("Apple Inmersivo", "apple"),
    AURORA_GLOW("Aurora Glow", "aurora"),
    WARM_WAVY("Warm Wavy", "warm"),
    MATERIAL_YOU("Material You", "monet"),
    SPOTIFY_CANVAS("Spotify Canvas", "spotify"),
    EDITORIAL("Editorial", "editorial"),
    EDITORIAL_BLUR("Editorial Blur", "editorial_blur"),
    VINYL_TURNTABLE("Vinilo", "vinyl"),
    GLASSMORPHISM_FROST("Glassmorfismo", "glass"),
    MINIMAL_ZEN("Minimal Zen", "zen"),
    RETRO_CASSETTE_HUD("Retro Cassette", "retro"),
    YTM("Ytm", "ytm"),
    ;

    companion object {
        fun fromTag(tag: String?): PlayerThemeStyle =
            entries.firstOrNull { it.tag == tag } ?: MATERIAL_YOU
    }
}

/** Mirrors androidx.media3 Player repeat modes without leaking Media3 types into UI state. */
enum class RepeatMode {
    OFF, ALL, ONE;

    companion object {
        fun fromPlayer(repeatMode: Int): RepeatMode = when (repeatMode) {
            1 -> ONE
            2 -> ALL
            else -> OFF
        }
    }
}

/** Lightweight artist reference used in the Now Playing screen. */
@Immutable
data class ArtistInfo(
    val id: Long,
    val name: String,
    val imageUri: String? = null,
)

/**
 * Dynamic album palette extracted from the artwork with WCAG-safe content color.
 * [onSurfaceContent] is guaranteed to keep at least 4.5:1 contrast on [dominantDark].
 */
@Immutable
data class AlbumPalette(
    val dominantDark: Color,
    val vibrantAccent: Color,
    val warmSurface: Color,
    val onSurfaceContent: Color,
    val supportingAccent: Color = vibrantAccent,
) {
    companion object {
        val Fallback = AlbumPalette(
            dominantDark = Color(0xFF14151B),
            vibrantAccent = Color(0xFF6257E8),
            warmSurface = Color(0xFF26211B),
            onSurfaceContent = Color.White,
            supportingAccent = Color(0xFF4C88C7),
        )
    }
}

/** Single shared state consumed by every [PlayerThemeStyle] layout. */
@Immutable
data class BeatlydNowPlayingUiState(
    val songId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    val sourceUri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val isFavorite: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    /** Standardized technical track data label (e.g. "FLAC · 48 kHz", "MP3 · 320 kbps"). */
    val qualityLabel: String = "",
    /** Whether Settings -> Reproducción -> "Mostrar datos de la canción" is enabled. */
    val showSongData: Boolean = true,
    val lyricsAlignment: String = "LEFT",
    val lyricsParagraphMode: Boolean = false,
    val lyricsText: String? = null,
    val lyricsLookupRunning: Boolean = false,
    val style: PlayerThemeStyle = PlayerThemeStyle.MATERIAL_YOU,
    /** Cover base size percentage configured in Settings / Player menu (62–100). */
    val coverSizePercent: Int = 94,
    /** Whether Apple Music animated artwork is enabled in Settings. */
    val showAnimatedArtwork: Boolean = true,
    /** Whether the inline volume slider overlay is visible. */
    val showVolumeSlider: Boolean = false,
    /** Current Wi-Fi connectivity, used to gate high-quality streaming UI. */
    val isWifiConnected: Boolean = true,
    /** URL of an animated artwork (e.g. Spotify Canvas video loop). */
    val animatedArtworkUrl: String? = null,
    /** Whether Spotify Canvas is enabled in Settings. */
    val spotifyCanvasEnabled: Boolean = true,
    /** Optional Spotify sp_dc cookie or Bearer token configured in Settings. */
    val spotifySpDcCookie: String = "",
    /** Playback origin label & name (e.g. "REPRODUCIENDO DESDE ÁLBUM", album name). */
    val sourceLabel: String = "",
    val sourceName: String = "",
    /** Album identifier for deep-link navigation. */
    val albumId: Long? = null,
    /** Ordered list of artists contributing to the current track. */
    val artists: List<ArtistInfo> = emptyList(),
    val queueSongs: List<Song> = emptyList(),
    val relatedSongs: List<Song> = emptyList(),
)

/** All player callbacks grouped in one immutable holder. */
@Immutable
data class NowPlayingActions(
    val onToggle: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onCycleRepeat: () -> Unit = {},
    val onOpenSleepTimer: () -> Unit = {},
    val onOpenQueue: () -> Unit = {},
    val onOpenCast: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onOpenEqualizer: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onGoAlbum: () -> Unit = {},
    val onGoArtist: () -> Unit = {},
    val onEditLyrics: () -> Unit = {},
    val onFindLyrics: () -> Unit = {},
    val onSaveLyrics: (String) -> Unit = {},
    val onSelectStyle: (PlayerThemeStyle) -> Unit = {},
    /** Navigate to the full album screen by album ID. */
    val onNavigateToAlbum: (Long) -> Unit = {},
    /** Navigate to the full artist screen by artist ID. */
    val onNavigateToArtist: (Long) -> Unit = {},
    /** Seek playback to the timestamp of a tapped lyric line (ms). */
    val onSeekToLyric: (Long) -> Unit = {},
    /** Toggle shuffle mode on/off. */
    val onToggleShuffle: () -> Unit = {},
    /** Update base cover size percentage (62–100) from Settings or Player menu. */
    val onSetCoverSizePercent: (Int) -> Unit = {},
    val onOpenLyrics: () -> Unit = {},
    val onPlaySong: (Song) -> Unit = {},
)
