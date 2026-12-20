package com.beatlyd.presentation.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatlyd.playback.SynchronizedLyrics

/**
 * Main entry point of the modular Now Playing architecture.
 *
 * Integrates:
 *  - 9 interchangeable visual styles via [AnimatedContent].
 *  - Swipe-left/right on the artwork area to skip tracks with haptic feedback.
 *  - Reactive system volume (physical buttons update the in-screen slider).
 *  - Artist picker [ModalBottomSheet] when the user taps the artist name.
 *  - Themed lyrics screen [BeatlydLyricsScreen] overlaid per style.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BeatlydNowPlayingScreen(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    modifier: Modifier = Modifier,
    onAtTopChanged: (Boolean) -> Unit = {},
) {
    val palette = rememberAnimatedAlbumPalette(
        sourceUri = state.sourceUri,
        artworkUri = state.artworkUri,
        cacheKey = state.songId?.toString() ?: state.sourceUri,
    )
    var lyricsActive by remember(state.songId) { mutableStateOf(false) }
    var artistPickerOpen by remember { mutableStateOf(false) }
    // Strict separation: Apple Music animated artwork lives strictly in APPLE_IMMERSIVE;
    // Spotify Canvas never mixes into APPLE_IMMERSIVE, and Apple motion never leaks into Spotify.
    val allowSpotifyCanvasForStyle = state.spotifyCanvasEnabled && state.style == PlayerThemeStyle.SPOTIFY_CANVAS
    var canvasAvailable by remember(state.songId, allowSpotifyCanvasForStyle) { mutableStateOf(false) }
    val canvasActive = allowSpotifyCanvasForStyle && canvasAvailable && !lyricsActive
    val lyricsDisplayStyle = state.style
    var canvasFullscreen by remember(state.songId) { mutableStateOf(false) }
    var artworkExpanded by remember(state.songId) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val mainScrollState = androidx.compose.foundation.rememberScrollState()

    LaunchedEffect(state.coverSizePercent) {
        artworkExpanded = false
    }

    LaunchedEffect(allowSpotifyCanvasForStyle) {
        if (!allowSpotifyCanvasForStyle) canvasAvailable = false
    }

    LaunchedEffect(canvasActive) {
        if (!canvasActive) canvasFullscreen = false
    }

    BackHandler(enabled = lyricsActive || canvasFullscreen) {
        if (lyricsActive) {
            lyricsActive = false
        } else if (canvasFullscreen) {
            canvasFullscreen = false
        }
    }

    LaunchedEffect(mainScrollState.value, lyricsActive, canvasFullscreen, state.style) {
        val atTop = when {
            lyricsActive || canvasFullscreen -> false
            state.style == PlayerThemeStyle.MATERIAL_YOU || state.style == PlayerThemeStyle.SPOTIFY_CANVAS ->
                mainScrollState.value == 0
            else -> true
        }
        onAtTopChanged(atTop)
    }

    // Reactive system volume (physical buttons → slider updates in real time)
    val systemVolume by rememberSystemVolume()

    // Wi-Fi gate: the Apple-immersive video only streams over Wi-Fi.
    val isWifi = rememberIsWifiConnected()
    // Suspend all background motion video while lyrics are being drawn; static covers remain visible.
    val effectiveState = state.copy(
        isWifiConnected = isWifi && !lyricsActive,
        showAnimatedArtwork = state.showAnimatedArtwork && !lyricsActive,
    )

    Box(modifier.fillMaxSize()) {
        // ── Shared full-bleed Spotify Canvas layer (non-Apple styles) ────────────
        if (allowSpotifyCanvasForStyle && isWifi) {
            SpotifyCanvasBackground(
                enabled = isWifi && !lyricsActive,
                title = state.title,
                artist = state.artist,
                album = state.album,
                durationMs = state.durationMs,
                // Spotify Canvas is an independent ambient loop; pausing the song must not pause it.
                isPlaying = true,
                spDcOrToken = state.spotifySpDcCookie,
                modifier = Modifier.fillMaxSize(),
                onCanvasAvailabilityChanged = { available -> canvasAvailable = available },
            )
        }

        // ── Style router (fades out cleanly in immersive fullscreen Canvas mode) ──
        if (!lyricsActive) {
        AnimatedVisibility(
            visible = !canvasFullscreen,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = state.style,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(220)) },
                label = "playerStyleTransition",
                modifier = Modifier
                    .fillMaxSize(),
            ) { style ->
                CompositionLocalProvider(
                    LocalArtworkSwipeModifier provides Modifier.songSwipeGesture(
                        onNext = actions.onNext,
                        onPrevious = actions.onPrevious,
                        hapticFeedback = haptic,
                    ),
                ) {
                // Build an actions copy that also exposes artist-picker opening.
                val enrichedActions = actions.copy(
                    onGoArtist = {
                        if (state.artists.size > 1) artistPickerOpen = true
                        else state.artists.firstOrNull()?.let { actions.onNavigateToArtist(it.id) }
                            ?: actions.onGoArtist()
                    },
                )
                val enterCanvasFullscreen: () -> Unit = {
                    if (canvasActive) canvasFullscreen = true
                }
                PlayerStyleFinish(style, palette) {
                PlayerStyleFinish(style, palette) {
                when (style) {
                    PlayerThemeStyle.APPLE_IMMERSIVE -> AppleImmersiveLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.AURORA_GLOW -> AuroraGlowLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.WARM_WAVY -> WarmWavyLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = { artworkExpanded = !artworkExpanded },
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.MATERIAL_YOU, PlayerThemeStyle.EDITORIAL, PlayerThemeStyle.EDITORIAL_BLUR -> EditorialPlayerLayout(
                        state = effectiveState, palette = palette, actions = enrichedActions,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        mode = when (style) {
                            PlayerThemeStyle.MATERIAL_YOU -> EditorialMode.MATERIAL
                            PlayerThemeStyle.EDITORIAL_BLUR -> EditorialMode.BLUR
                            else -> EditorialMode.EDITORIAL
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.SPOTIFY_CANVAS -> MaterialYouNowPlayingLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        scrollState = mainScrollState,
                        canvasActive = canvasActive,
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.VINYL_TURNTABLE -> VinylTurntableLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = { artworkExpanded = !artworkExpanded },
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.GLASSMORPHISM_FROST -> GlassmorphismFrostLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = { artworkExpanded = !artworkExpanded },
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.MINIMAL_ZEN -> MinimalZenLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = { artworkExpanded = !artworkExpanded },
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.RETRO_CASSETTE_HUD -> RetroCassetteHudLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions,
                        lyricsActive = lyricsActive,
                        onToggleLyrics = { lyricsActive = !lyricsActive },
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = { artworkExpanded = !artworkExpanded },
                        onEnterCanvasFullscreen = enterCanvasFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PlayerThemeStyle.YTM -> YtmPlayerLayout(
                        state = effectiveState,
                        palette = palette,
                        actions = enrichedActions.copy(onOpenLyrics = { lyricsActive = true }),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                }
                }
                }
            }
        }
        }

        // ── Immersive full-screen Canvas mode ──────────────────────────────────
        // Shows ONLY title, artist, and live playback time; tapping anywhere returns.
        AnimatedVisibility(
            visible = canvasActive && canvasFullscreen && !lyricsActive,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            val smoothPositionMs by rememberSmoothPlaybackPositionMs(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
            )
            val exitInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = exitInteraction,
                        indication = null,
                        onClick = { canvasFullscreen = false },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.36f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.56f),
                                    1f to Color.Black.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = state.title,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.artist,
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${formatCanvasClock(smoothPositionMs.toLong())} / ${formatCanvasClock(state.durationMs)}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // ── Themed lyrics overlay ─────────────────────────────────────────
        AnimatedVisibility(
            visible = lyricsActive,
            enter = slideInVertically(tween(280)) { it / 4 } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { it / 4 } + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            BeatlydLyricsScreen(
                lyricsText = state.lyricsText,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
                style = lyricsDisplayStyle,
                palette = palette,
                sourceUri = state.sourceUri,
                artworkUri = state.artworkUri,
                onSeek = actions.onSeek,
                onDismiss = { lyricsActive = false },
                onTogglePlay = actions.onToggle,
                onEdit = actions.onEditLyrics,
                title = state.title,
                artist = state.artist,
                lookupRunning = state.lyricsLookupRunning,
                onFindLyrics = actions.onFindLyrics,
                lyricsAlignment = state.lyricsAlignment,
                lyricsParagraphMode = state.lyricsParagraphMode,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    // ── Artist picker bottom sheet ────────────────────────────────────────
    if (artistPickerOpen && state.artists.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { artistPickerOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "Artistas en esta pista",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                state.artists.forEach { artist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                artistPickerOpen = false
                                actions.onNavigateToArtist(artist.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape),
                        ) {
                            SongArtwork(
                                audioUri = null,
                                albumArtworkUri = artist.imageUri,
                                modifier = Modifier.fillMaxSize(),
                                thumbnailPx = 220,
                                placeholderIcon = Icons.Outlined.PersonOutline,
                            )
                        }
                        Text(
                            artist.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun formatCanvasClock(positionMs: Long): String {
    val total = (positionMs.coerceAtLeast(0L) / 1_000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
