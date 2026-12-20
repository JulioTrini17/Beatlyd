package com.beatlyd.presentation.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Animated Heart (Favorites) button with spring pop + filled/outline transition.
 * Replaces any brand-conflicting `+` / check / arrow / star action icons.
 */
@Composable
fun AnimatedFavoriteHeartButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    activeTint: Color,
    inactiveTint: Color,
    modifier: Modifier = Modifier,
) {
    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f),
        label = "favoriteHeartScale",
    )
    val tint by animateColorAsState(
        targetValue = if (isFavorite) activeTint else inactiveTint,
        animationSpec = tween(220),
        label = "favoriteHeartTint",
    )

    IconButton(onClick = onToggle, modifier = modifier) {
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.55f, stiffness = 500f)) + fadeIn(tween(150))) togetherWith
                    (scaleOut(tween(120)) + fadeOut(tween(120)))
            },
            label = "favoriteHeartContent",
        ) { fav ->
            Icon(
                imageVector = if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (fav) "Quitar de favoritos" else "Añadir a favoritos",
                tint = tint,
                modifier = Modifier
                    .size(26.dp)
                    .scale(if (fav) heartScale else 1f),
            )
        }
    }
}

/**
 * Redesigned Material You Now Playing screen supporting two distinct visual states:
 *
 * - **Estado 1 (Estándar)**: Dynamic Material You + Album Palette gradient, centered playback
 *   origin header, interactive resizable rounded album art (smoothly toggles normal/expanded on
 *   tap without interfering with vertical dismiss drags), bold title + artist + animated Heart,
 *   Material 3 seekable progress bar, Shuffle/Prev/Play-Pause(Primary)/Next/Repeat row, bottom
 *   output device indicator + Share + Queue row, and the `accompanist-lyrics-core` preview card.
 *
 * - **Estado 2 (Spotify Canvas Activo)**: When enabled in Settings and available for the track,
 *   plays the Canvas MP4 loop full-bleed (`fillMaxSize()`) with top and bottom dark scrims
 *   (`Brush.verticalGradient`) for contrast, hides the large centered cover, and places a square
 *   cover thumbnail to the left of the title and artist above the controls.
 */
@Composable
internal fun MaterialYouNowPlayingLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    onToggleLyrics: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    canvasActive: Boolean = false,
    onEnterCanvasFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    // Harmonized Material You + Palette color tokens (zero static Spotify green)
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f
    val dynamicAccent = remember(palette.vibrantAccent, colorScheme.primary) {
        lerp(colorScheme.primary, palette.vibrantAccent, 0.35f)
    }
    val standardBgTop = remember(palette.vibrantAccent, palette.dominantDark, colorScheme.surfaceContainerHigh, isDarkTheme) {
        if (isDarkTheme) {
            lerp(palette.dominantDark, palette.vibrantAccent, 0.28f)
        } else {
            lerp(colorScheme.surfaceContainerHigh, palette.vibrantAccent, 0.22f)
        }
    }
    val standardBgMid = remember(palette.dominantDark, palette.supportingAccent, colorScheme.surface, isDarkTheme) {
        if (isDarkTheme) {
            lerp(palette.dominantDark, palette.supportingAccent, 0.32f)
        } else {
            lerp(colorScheme.surface, palette.supportingAccent, 0.16f)
        }
    }
    val standardBgBottom = if (isDarkTheme) lerp(colorScheme.surfaceContainerLowest, palette.supportingAccent, 0.16f) else colorScheme.surfaceContainerLowest

    val foregroundInk = if (canvasActive) Color.White else if (isDarkTheme) palette.onSurfaceContent else colorScheme.onSurface
    val secondaryInk = if (canvasActive) Color.White.copy(alpha = 0.78f) else foregroundInk.copy(alpha = 0.76f)
    val activeAccent = if (canvasActive) {
        lerp(colorScheme.primaryContainer, palette.vibrantAccent, 0.35f)
    } else {
        lerp(palette.dominantDark, palette.vibrantAccent, 0.72f).let { brighter ->
            if (brighter.luminance() < 0.20f) lerp(brighter, Color.White, 0.22f) else brighter
        }
    }
    val playContainerColor = activeAccent
    val playContentColor = if (playContainerColor.luminance() > 0.5f) Color.Black else Color.White

    val lyricsCardContainer = if (canvasActive) {
        Color.Black.copy(alpha = 0.62f)
    } else {
        lerp(colorScheme.surfaceContainerHigh, palette.vibrantAccent, 0.14f)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val outerMaxWidth = maxWidth
        val outerMaxHeight = maxHeight
        val isLandscape = outerMaxWidth > outerMaxHeight
        val viewportHeight = outerMaxHeight

        // ── Background layer (Material You gradient when Canvas is inactive) ───────
        if (!canvasActive) {
            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                SongArtwork(
                    audioUri = state.sourceUri,
                    albumArtworkUri = state.artworkUri,
                    modifier = Modifier.fillMaxSize().blur(68.dp).graphicsLayer { alpha = 0.36f },
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colors = listOf(
                                standardBgTop.copy(alpha = 0.82f),
                                standardBgMid.copy(alpha = 0.88f),
                                palette.warmSurface.copy(alpha = 0.88f),
                                standardBgBottom.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
                )
            }
        }

        // ── Canvas top & bottom gradient scrims for crisp readability ─────────
        if (canvasActive) {
            // Subtle top scrim behind header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.68f),
                                Color.Black.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            // Deep bottom scrim behind metadata, progress, controls & lyrics card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.58f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.30f to Color.Black.copy(alpha = 0.44f),
                                0.65f to Color.Black.copy(alpha = 0.78f),
                                1f to Color.Black.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )
        }

        // ── Foreground content ────────────────────────────────────────────────
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NowPlayingHeader(
                        state = state,
                        actions = actions,
                        primaryInk = foregroundInk,
                        secondaryInk = secondaryInk,
                        showCollapseButton = false,
                    )
                    if (!canvasActive) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                            val maxLandscapeSide = minOf(outerMaxWidth * 0.38f, outerMaxHeight * 0.76f)
                            val menuLandscapeSide = maxLandscapeSide * sizeFraction
                            InteractivePlayerArtwork(
                                sourceUri = state.sourceUri,
                                artworkUri = state.artworkUri,
                                isPlaying = state.isPlaying,
                                expanded = false,
                                onToggleExpand = {},
                                normalSize = menuLandscapeSide,
                                expandedSize = menuLandscapeSide,
                            )
                        }
                    } else {
                        val canvasTapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = canvasTapSource,
                                    indication = null,
                                    onClick = onEnterCanvasFullscreen,
                                ),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .verticalScroll(scrollState)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TrackInfoRow(
                        state = state,
                        actions = actions,
                        showMiniThumbnail = canvasActive,
                        primaryInk = foregroundInk,
                        secondaryInk = secondaryInk,
                        accentColor = activeAccent,
                    )
                    MaterialYouProgressSection(
                        songId = state.songId,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        onSeek = actions.onSeek,
                        activeColor = activeAccent,
                        inactiveTrackColor = foregroundInk.copy(alpha = 0.24f),
                        timeLabelColor = secondaryInk,
                        showLightBorder = !isDarkTheme && !canvasActive,
                        isPlaying = state.isPlaying,
                    )
                    MaterialYouTransportRow(
                        state = state,
                        actions = actions,
                        primaryInk = foregroundInk,
                        secondaryInk = secondaryInk,
                        activeAccent = activeAccent,
                        playContainerColor = playContainerColor,
                        playContentColor = playContentColor,
                        showLightBorder = !isDarkTheme && !canvasActive,
                    )
                    if (state.showVolumeSlider) {
                        SystemVolumeSlider(accent = activeAccent, contentColor = foregroundInk)
                    }
                    AccompanistLyricsPreviewCard(
                        lyricsText = state.lyricsText,
                        title = state.title,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        isPlaying = state.isPlaying,
                        lookupRunning = state.lyricsLookupRunning,
                        containerColor = lyricsCardContainer,
                        contentColor = foregroundInk,
                        accentColor = activeAccent,
                        onSeek = actions.onSeek,
                        onExpandFullscreen = onToggleLyrics,
                        onFindLyrics = actions.onFindLyrics,
                        onEditLyrics = actions.onEditLyrics,
                        lyricsAlignment = state.lyricsAlignment,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // First viewport holds the full Now Playing controls cleanly; scrolling down reveals
                // the full Material You Accompanist Lyrics preview card right below.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .heightIn(min = (viewportHeight - 158.dp).coerceAtLeast(480.dp)),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    NowPlayingHeader(
                        state = state,
                        actions = actions,
                        primaryInk = foregroundInk,
                        secondaryInk = secondaryInk,
                        showCollapseButton = false,
                    )

                    if (canvasActive) {
                        // State 2: large central artwork disappears so the Canvas shines through;
                        // tapping the open Canvas enters fullscreen immersive mode.
                        val canvasTapSource = remember { MutableInteractionSource() }
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 210.dp)
                                .clickable(
                                    interactionSource = canvasTapSource,
                                    indication = null,
                                    onClick = onEnterCanvasFullscreen,
                                ),
                        )
                    } else {
                        // State 1: interactive rounded album artwork driven cleanly by menu/Settings size
                        // (coverSizePercent) + temporary tap toggle, completely decoupled from pause scale.
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxPortraitSide = minOf(outerMaxWidth - 36.dp, 348.dp)
                        val menuPortraitSide = maxPortraitSide * sizeFraction
                        // Tapping the cover must not unexpectedly collapse it.
                        val tapPortraitSide = maxPortraitSide
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-28).dp)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            InteractivePlayerArtwork(
                                sourceUri = state.sourceUri,
                                artworkUri = state.artworkUri,
                                isPlaying = state.isPlaying,
                                expanded = false,
                                onToggleExpand = {},
                                normalSize = menuPortraitSide,
                                expandedSize = tapPortraitSide,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TrackInfoRow(
                            state = state,
                            actions = actions,
                            showMiniThumbnail = canvasActive,
                            primaryInk = foregroundInk,
                            secondaryInk = secondaryInk,
                            accentColor = activeAccent,
                        )

                        MaterialYouProgressSection(
                            songId = state.songId,
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            onSeek = actions.onSeek,
                            activeColor = activeAccent,
                            inactiveTrackColor = foregroundInk.copy(alpha = 0.24f),
                            timeLabelColor = secondaryInk,
                            showLightBorder = !isDarkTheme && !canvasActive,
                            isPlaying = state.isPlaying,
                        )

                        MaterialYouTransportRow(
                            state = state,
                            actions = actions,
                            primaryInk = foregroundInk,
                            secondaryInk = secondaryInk,
                            activeAccent = activeAccent,
                            playContainerColor = playContainerColor,
                            playContentColor = playContentColor,
                            showLightBorder = !isDarkTheme && !canvasActive,
                        )

                    }
                }

                MaterialYouBottomDock(
                    state = state,
                    actions = actions,
                    onToggleLyrics = onToggleLyrics,
                    ink = foregroundInk,
                    accent = activeAccent,
                    container = if (canvasActive) Color.Black.copy(alpha = .58f) else lerp(standardBgBottom, palette.supportingAccent, .34f),
                )

                Spacer(Modifier.height(14.dp))

                // Bottom synchronized lyrics preview card (accompanist-lyrics-core)
                AccompanistLyricsPreviewCard(
                    lyricsText = state.lyricsText,
                    title = state.title,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    lookupRunning = state.lyricsLookupRunning,
                    containerColor = lyricsCardContainer,
                    contentColor = foregroundInk,
                    accentColor = activeAccent,
                    onSeek = actions.onSeek,
                    onExpandFullscreen = onToggleLyrics,
                    onFindLyrics = actions.onFindLyrics,
                    onEditLyrics = actions.onEditLyrics,
                    lyricsAlignment = state.lyricsAlignment,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingHeader(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    primaryInk: Color,
    secondaryInk: Color,
    showCollapseButton: Boolean = true,
) {
    val originLabel = state.sourceLabel.ifBlank {
        if (state.album.isNotBlank()) "REPRODUCIENDO DESDE ÁLBUM" else "REPRODUCIENDO DESDE BIBLIOTECA"
    }
    val originName = state.sourceName.ifBlank {
        state.album.ifBlank { state.artist }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showCollapseButton) IconButton(onClick = actions.onBack) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Colapsar reproductor", tint = primaryInk, modifier = Modifier.size(28.dp))
        } else Spacer(Modifier.size(48.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = originLabel.uppercase(),
                color = secondaryInk,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (originName.isNotBlank()) {
                Text(
                    text = originName,
                    color = primaryInk,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "Más opciones", tint = primaryInk, modifier = Modifier.size(24.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackInfoRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    showMiniThumbnail: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    accentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = showMiniThumbnail,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.8f),
        ) {
            Row {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() },
                ) {
                    SongArtwork(
                        audioUri = state.sourceUri,
                        albumArtworkUri = state.artworkUri,
                        modifier = Modifier.fillMaxSize(),
                        thumbnailPx = 220,
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = state.title,
                color = primaryInk,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .basicMarquee()
                    .titleClick(state, actions),
            )
            Text(
                text = state.artist,
                color = secondaryInk,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.artistClick(actions),
            )
            SongTechnicalDataBadge(
                label = state.qualityLabel,
                visible = state.showSongData,
                textColor = secondaryInk,
                containerColor = primaryInk.copy(alpha = 0.08f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        AnimatedFavoriteHeartButton(
            isFavorite = state.isFavorite,
            onToggle = actions.onToggleFavorite,
            activeTint = accentColor,
            inactiveTint = secondaryInk,
            modifier = if (MaterialTheme.colorScheme.surface.luminance() >= 0.5f) Modifier.border(1.dp, secondaryInk.copy(alpha = .30f), CircleShape) else Modifier,
        )
    }
}

@Composable
private fun MaterialYouProgressSection(
    songId: Long?,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    activeColor: Color,
    inactiveTrackColor: Color,
    timeLabelColor: Color,
    showLightBorder: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    WavyProgressSlider(
        positionMs, durationMs, isPlaying, onSeek, activeColor, inactiveTrackColor,
        modifier.fillMaxWidth(), showTimes = true, trackThickness = 2.dp, draggingThickness = 2.dp,
    )
}

@Composable
private fun MaterialYouBottomDock(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    onToggleLyrics: () -> Unit,
    ink: Color,
    accent: Color,
    container: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        color = container.copy(alpha = .92f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (state.showVolumeSlider) {
                SystemVolumeSlider(accent = accent, contentColor = ink, modifier = Modifier.padding(horizontal = 18.dp).height(34.dp))
            }
            Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleLyrics, modifier = Modifier.weight(1f).height(56.dp)) { Icon(Icons.AutoMirrored.Outlined.QueueMusic, "Letras", tint = ink, modifier = Modifier.size(26.dp)) }
                IconButton(onClick = actions.onToggleShuffle, modifier = Modifier.weight(1f).height(56.dp)) { Icon(Icons.Outlined.Shuffle, "Aleatorio", tint = if (state.shuffleEnabled) accent else ink.copy(alpha = .72f), modifier = Modifier.size(26.dp)) }
                IconButton(onClick = actions.onOpenSleepTimer, modifier = Modifier.weight(1f).height(56.dp)) { Icon(Icons.Outlined.Timer, "Temporizador", tint = ink, modifier = Modifier.size(26.dp)) }
                IconButton(onClick = actions.onCycleRepeat, modifier = Modifier.weight(1f).height(56.dp)) { Icon(if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, "Repetir", tint = if (state.repeatMode != RepeatMode.OFF) accent else ink.copy(alpha = .72f), modifier = Modifier.size(26.dp)) }
                IconButton(onClick = actions.onMore, modifier = Modifier.weight(1f).height(56.dp)) { Icon(Icons.Outlined.MoreVert, "Más opciones", tint = ink, modifier = Modifier.size(26.dp)) }
            }
        }
    }
}

@Composable
private fun MaterialYouTransportRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    primaryInk: Color,
    secondaryInk: Color,
    activeAccent: Color,
    playContainerColor: Color,
    playContentColor: Color,
    showLightBorder: Boolean,
) {
    val playCorner by animateDpAsState(
        targetValue = if (state.isPlaying) 24.dp else 39.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "materialYouPlayShape",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val inverseTone = complementaryTone(activeAccent)
        val inverseInk = if (inverseTone.luminance() > 0.48f) Color.Black else Color.White
        SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }, modifier = Modifier.size(56.dp).clip(CircleShape).background(inverseTone)) {
            Icon(
                imageVector = Icons.Outlined.SkipPrevious,
                contentDescription = "Anterior",
                tint = if (state.hasPrevious) inverseInk else inverseInk.copy(alpha = 0.45f),
                modifier = Modifier.size(34.dp),
            )
        }

        // Prominent circular Play/Pause button using Material You Primary
        Surface(
            shape = RoundedCornerShape(playCorner),
            color = playContainerColor,
            contentColor = playContentColor,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(playCorner))
                .clickable(onClick = actions.onToggle),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = state.isPlaying,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "playPauseIcon",
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Pausar" else "Reproducir",
                        tint = playContentColor,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        }

        SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }, modifier = Modifier.size(56.dp).clip(CircleShape).background(inverseTone)) {
            Icon(
                imageVector = Icons.Outlined.SkipNext,
                contentDescription = "Siguiente",
                tint = if (state.hasNext) inverseInk else inverseInk.copy(alpha = 0.45f),
                modifier = Modifier.size(34.dp),
            )
        }

    }
}

private fun formatPlaybackTime(positionMs: Long): String {
    val total = (positionMs.coerceAtLeast(0L) / 1_000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

private fun complementaryTone(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt(), hsv,
    )
    hsv[0] = (hsv[0] + 180f) % 360f
    hsv[1] = (hsv[1] * 0.72f + 0.18f).coerceIn(0.28f, 0.82f)
    hsv[2] = 0.28f
    return Color(android.graphics.Color.HSVToColor(hsv))
}
