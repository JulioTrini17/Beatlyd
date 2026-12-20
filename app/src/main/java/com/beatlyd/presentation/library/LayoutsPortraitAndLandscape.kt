package com.beatlyd.presentation.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Shared building blocks
// ---------------------------------------------------------------------------

/** Discreet runtime style selector shown in the top area of every layout. */
@Composable
internal fun StyleMenuButton(
    currentStyle: PlayerThemeStyle,
    onSelect: (PlayerThemeStyle) -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.Palette, contentDescription = "Cambiar estilo del reproductor", tint = tint)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PlayerThemeStyle.entries.forEach { style ->
                DropdownMenuItem(
                    text = { Text(if (style == currentStyle) "✓ ${style.label}" else style.label) },
                    onClick = { onSelect(style); expanded = false },
                )
            }
        }
    }
}

/** Translucent circular action button (Apple style). */
@Composable
private fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    container: Color = Color.White.copy(alpha = 0.15f),
) {
    Box(
        Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Flat icon that springs down in scale while pressed. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PressableScaleIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 700f),
        label = "pressScale",
    )
    Icon(
        icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(iconSize)
            .scale(scale)
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLongClick),
    )
}

/** Speech-bubble pill with quotes used as the lyrics toggle (Apple style). */
@Composable
private fun LyricsQuotePill(active: Boolean, onToggle: () -> Unit, tint: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (active) tint.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (active) tint else tint.copy(alpha = 0.45f)),
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onToggle),
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Outlined.FormatQuote, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            Text("Letras", color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeTitle(title: String, color: Color, fontSize: Int, modifier: Modifier = Modifier) {
    Text(
        title,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.basicMarquee(),
    )
}

// ---------------------------------------------------------------------------
// 1. APPLE_IMMERSIVE
// ---------------------------------------------------------------------------

@Composable
internal fun AppleImmersiveLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
    artworkExpanded: Boolean = false,
    onToggleArtworkExpanded: () -> Unit = {},
    onEnterCanvasFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(if (canvasActive) Color.Transparent else palette.dominantDark),
    ) {
        val capturedMaxWidth = maxWidth
        val capturedMaxHeight = maxHeight
        val landscape = capturedMaxWidth > capturedMaxHeight
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                AppleArtworkPane(
                    state, palette, actions,
                    canvasActive = canvasActive,
                    artworkExpanded = artworkExpanded,
                    onToggleArtworkExpanded = onToggleArtworkExpanded,
                    onEnterCanvasFullscreen = onEnterCanvasFullscreen,
                    maxPaneWidth = capturedMaxWidth * 0.45f,
                    maxPaneHeight = capturedMaxHeight,
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                )
                AppleControlsPane(state, palette, actions, lyricsActive, onToggleLyrics, Modifier.weight(0.55f).fillMaxHeight().verticalScroll(rememberScrollState()))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(if (artworkExpanded && !canvasActive) 0.62f else 0.56f)) {
                    AppleArtworkContent(
                        state, palette, actions,
                        canvasActive = canvasActive,
                        artworkExpanded = artworkExpanded,
                        onToggleArtworkExpanded = onToggleArtworkExpanded,
                        onEnterCanvasFullscreen = onEnterCanvasFullscreen,
                        maxPaneWidth = capturedMaxWidth,
                        maxPaneHeight = capturedMaxHeight * 0.56f,
                    )
                }
                AppleControlsContent(state, palette, actions, lyricsActive, onToggleLyrics, Modifier.weight(if (artworkExpanded && !canvasActive) 0.38f else 0.44f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AppleArtworkPane(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    canvasActive: Boolean,
    artworkExpanded: Boolean,
    onToggleArtworkExpanded: () -> Unit,
    onEnterCanvasFullscreen: () -> Unit,
    maxPaneWidth: Dp,
    maxPaneHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        AppleArtworkContent(
            state, palette, actions,
            canvasActive = canvasActive,
            artworkExpanded = artworkExpanded,
            onToggleArtworkExpanded = onToggleArtworkExpanded,
            onEnterCanvasFullscreen = onEnterCanvasFullscreen,
            maxPaneWidth = maxPaneWidth,
            maxPaneHeight = maxPaneHeight,
        )
    }
}

@Composable
private fun AppleArtworkContent(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    canvasActive: Boolean,
    artworkExpanded: Boolean,
    onToggleArtworkExpanded: () -> Unit,
    onEnterCanvasFullscreen: () -> Unit,
    maxPaneWidth: Dp,
    maxPaneHeight: Dp,
) {
    // Track whether a motion video is actually available so we can show the
    // static artwork cover when it isn't (offline or no animated art found).
    var videoAvailable by remember(state.songId, state.isWifiConnected, canvasActive) { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        if (!canvasActive) {
            AnimatedArtworkBackground(
                artist = state.artist,
                album = state.album,
                fallbackSourceUri = state.sourceUri,
                fallbackArtworkUri = state.artworkUri,
                modifier = Modifier.fillMaxSize(),
                allowVideo = state.showAnimatedArtwork && state.isWifiConnected,
                onVideoAvailabilityChanged = { available -> videoAvailable = available },
            )
            // Vertical gradient fusing the artwork into the dominant dark color.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.10f),
                            0.62f to palette.dominantDark.copy(alpha = 0.35f),
                            1f to palette.dominantDark,
                        ),
                    ),
                ),
            )
        } else {
            val tapSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.42f),
                                0.35f to Color.Transparent,
                                0.72f to Color.Black.copy(alpha = 0.45f),
                                1f to Color.Black.copy(alpha = 0.88f),
                            ),
                        ),
                    )
                    .clickable(
                        interactionSource = tapSource,
                        indication = null,
                        onClick = onEnterCanvasFullscreen,
                    ),
            )
        }
        // Static album artwork shown centred when neither Canvas nor Apple motion video is active.
        AnimatedVisibility(
            visible = !canvasActive && (!state.showAnimatedArtwork || !videoAvailable),
            enter = fadeIn(tween(400)),
            exit = fadeOut(tween(400)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .align(Alignment.Center)
                .padding(top = 24.dp, bottom = 8.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val baseCap = minOf(maxPaneWidth - 40.dp, maxPaneHeight * 0.70f).coerceAtLeast(1.dp)
                val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                InteractivePlayerArtwork(
                    sourceUri = state.sourceUri,
                    artworkUri = state.artworkUri,
                    isPlaying = state.isPlaying,
                    expanded = artworkExpanded,
                    onToggleExpand = onToggleArtworkExpanded,
                    normalSize = baseCap * sizeFraction,
                    expandedSize = baseCap,
                    cornerRadiusNormal = 20.dp,
                    cornerRadiusExpanded = 26.dp,
                    thumbnailPx = 512,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = actions.onBack) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Colapsar reproductor", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = actions.onMore) {
                Icon(Icons.Outlined.MoreHoriz, contentDescription = "Más opciones", tint = Color.White)
            }
        }
    }
}

@Composable
private fun AppleControlsPane(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        AppleControlsContent(state, palette, actions, lyricsActive, onToggleLyrics, Modifier.fillMaxSize())
    }
}

@Composable
private fun AppleControlsContent(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = palette.onSurfaceContent
    Column(
        modifier.padding(horizontal = 20.dp, vertical = 6.dp).padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Metadata + translucent round actions
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                MarqueeTitle(
                    state.title, color = contentColor, fontSize = 20,
                    modifier = Modifier.clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() },
                )
                Text(
                    state.artist,
                    color = contentColor.copy(alpha = 0.7f),
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { actions.onGoArtist() },
                )
            }
            CircleIconButton(
                icon = if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                onClick = actions.onToggleFavorite,
                tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else contentColor,
            )
            Spacer(Modifier.size(10.dp))
            CircleIconButton(
                icon = Icons.Outlined.MoreHoriz,
                contentDescription = "Más opciones",
                onClick = actions.onMore,
                tint = contentColor,
            )
        }
        MinimalScrubber(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            isPlaying = state.isPlaying,
            qualityLabel = state.qualityLabel,
            onSeek = actions.onSeek,
            accent = contentColor,
            track = contentColor.copy(alpha = 0.22f),
            labelColor = contentColor.copy(alpha = 0.62f),
            showQualityLabel = state.showSongData,
        )
        // Flat center controls with spring press scale
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PressableScaleIcon(Icons.Outlined.Shuffle, "Aleatorio", if (state.shuffleEnabled) palette.vibrantAccent else contentColor, 28.dp, actions.onToggleShuffle)
            PressableScaleIcon(Icons.Outlined.FastRewind, "Anterior", contentColor, 40.dp, actions.onPrevious) { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }
            PressableScaleIcon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                if (state.isPlaying) "Pausar" else "Reproducir",
                contentColor,
                48.dp,
                actions.onToggle,
            )
            PressableScaleIcon(Icons.Outlined.FastForward, "Siguiente", contentColor, 40.dp, actions.onNext) { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }
            PressableScaleIcon(if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, "Bucle", if (state.repeatMode != RepeatMode.OFF) palette.vibrantAccent else contentColor, 28.dp, actions.onCycleRepeat)
        }
        if (state.showVolumeSlider) SystemVolumeSlider(accent = contentColor, contentColor = contentColor)
        // Bottom bar: lyrics bubble, audio output, queue
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LyricsQuotePill(active = lyricsActive, onToggle = onToggleLyrics, tint = contentColor)
            Spacer(Modifier.size(16.dp))
            CircleIconButton(Icons.Outlined.Cast, "Salida de audio / Chromecast", actions.onOpenCast, tint = contentColor, buttonSize = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.size(10.dp))
            CircleIconButton(Icons.AutoMirrored.Outlined.QueueMusic, "Cola de reproducción", actions.onOpenQueue, tint = contentColor, buttonSize = 42.dp, iconSize = 20.dp)
        }
    }
}

// ---------------------------------------------------------------------------
// 2. AURORA_GLOW
// ---------------------------------------------------------------------------

@Composable
internal fun AuroraGlowLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
    artworkExpanded: Boolean = false,
    onToggleArtworkExpanded: () -> Unit = {},
    onEnterCanvasFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val accent = palette.vibrantAccent
    val ink = if (canvasActive) Color.White else palette.onSurfaceContent
    BoxWithConstraints(modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val capturedMaxWidth = maxWidth
        val capturedMaxHeight = maxHeight
        if (!canvasActive) {
            AuroraLiquidBackground(
                colors = listOf(accent, palette.warmSurface, palette.dominantDark),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.50f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Black.copy(alpha = 0.56f),
                            1f to Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
                ),
            )
        }
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                AuroraCoverPane(
                    state, palette, actions,
                    canvasActive = canvasActive,
                    artworkExpanded = artworkExpanded,
                    onToggleArtworkExpanded = onToggleArtworkExpanded,
                    onEnterCanvasFullscreen = onEnterCanvasFullscreen,
                    maxCoverSide = minOf(capturedMaxWidth * 0.36f, capturedMaxHeight * 0.74f),
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                )
                AuroraControlsPane(state, palette, actions, lyricsActive, onToggleLyrics, Modifier.weight(0.55f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(18.dp))
            }
        } else {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "AURORA",
                        color = ink.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = actions.onBack) { Icon(Icons.Outlined.KeyboardArrowDown, "Colapsar", tint = ink) }
                    IconButton(onClick = actions.onMore) { Icon(Icons.Outlined.MoreHoriz, "Más", tint = ink) }
                }
                if (canvasActive) {
                    val tapSource = remember { MutableInteractionSource() }
                    Spacer(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                    )
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 40.dp, 326.dp)
                        AuroraCover(
                            state = state,
                            palette = palette,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.title,
                            color = ink,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .glow(accent, cornerRadius = 8.dp, glowRadius = 14.dp, alpha = 0.4f)
                                .clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() },
                        )
                        Text(
                            state.artist,
                            color = ink.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { actions.onGoArtist() },
                        )
                        SongTechnicalDataBadge(
                            label = state.qualityLabel,
                            visible = state.showSongData,
                            textColor = ink.copy(alpha = 0.82f),
                            containerColor = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    // Glowing heart
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .glow(accent, cornerRadius = 26.dp, glowRadius = 16.dp, alpha = 0.55f)
                            .clickable(onClick = actions.onToggleFavorite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (state.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (state.isFavorite) accent else ink,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                WavyProgressSlider(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    onSeek = actions.onSeek,
                    accent = accent,
                    track = ink.copy(alpha = 0.32f),
                    glowThumb = accent,
                )
                AuroraTransportRow(state, palette, actions)
                if (state.showVolumeSlider) SystemVolumeSlider(accent = accent, contentColor = ink)
                AuroraBottomBar(state, actions, lyricsActive, onToggleLyrics, accent, ink)
            }
        }
    }
}

@Composable
private fun AuroraCoverPane(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    canvasActive: Boolean,
    artworkExpanded: Boolean,
    onToggleArtworkExpanded: () -> Unit,
    onEnterCanvasFullscreen: () -> Unit,
    maxCoverSide: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (canvasActive) {
                val tapSource = remember { MutableInteractionSource() }
                Spacer(
                    Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                )
            } else {
                val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                AuroraCover(
                    state = state,
                    palette = palette,
                    expanded = artworkExpanded,
                    onToggleExpand = onToggleArtworkExpanded,
                    normalSize = maxCoverSide * sizeFraction,
                    expandedSize = maxCoverSide,
                )
            }
        }
        Row(Modifier.align(Alignment.TopStart)) {
            IconButton(onClick = actions.onBack) { Icon(Icons.Outlined.KeyboardArrowDown, "Colapsar", tint = palette.onSurfaceContent) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = actions.onMore) { Icon(Icons.Outlined.MoreHoriz, "Más", tint = palette.onSurfaceContent) }
        }
    }
}

@Composable
private fun AuroraCover(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    normalSize: Dp,
    expandedSize: Dp,
) {
    InteractivePlayerArtwork(
        sourceUri = state.sourceUri,
        artworkUri = state.artworkUri,
        isPlaying = state.isPlaying,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        normalSize = normalSize,
        expandedSize = expandedSize,
        cornerRadiusNormal = 24.dp,
        cornerRadiusExpanded = 30.dp,
        modifier = Modifier.glow(palette.vibrantAccent, cornerRadius = 28.dp, glowRadius = 26.dp, alpha = 0.55f),
        thumbnailPx = 512,
    )
}

@Composable
private fun AuroraControlsPane(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = palette.vibrantAccent
    val ink = palette.onSurfaceContent
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(state.title, color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.glow(accent, cornerRadius = 8.dp, glowRadius = 14.dp, alpha = 0.4f).clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() })
        Text(state.artist, color = ink.copy(alpha = 0.65f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { actions.onGoArtist() })
        SongTechnicalDataBadge(
            label = state.qualityLabel,
            visible = state.showSongData,
            textColor = ink.copy(alpha = 0.82f),
            containerColor = Color.White.copy(alpha = 0.10f),
        )
        WavyProgressSlider(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            isPlaying = state.isPlaying,
            onSeek = actions.onSeek,
            accent = accent,
            track = ink.copy(alpha = 0.32f),
            glowThumb = accent,
        )
        AuroraTransportRow(state, palette, actions)
        if (state.showVolumeSlider) SystemVolumeSlider(accent = accent, contentColor = ink)
        AuroraBottomBar(state, actions, lyricsActive, onToggleLyrics, accent, ink)
    }
}

@Composable
private fun AuroraTransportRow(state: BeatlydNowPlayingUiState, palette: AlbumPalette, actions: NowPlayingActions) {
    val accent = palette.vibrantAccent
    val ink = palette.onSurfaceContent
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.4f, stiffness = 700f), label = "auroraPlayScale")
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }) {
            Icon(Icons.Outlined.SkipPrevious, "Anterior", tint = ink, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.size(20.dp))
        // Luminous squircle play button
        Box(
            Modifier
                .size(66.dp)
                .scale(scale)
                .clip(RoundedCornerShape(24.dp))
                .background(accent.copy(alpha = 0.30f))
                .glow(accent, cornerRadius = 24.dp, glowRadius = 22.dp, alpha = 0.6f)
                .clickable(interactionSource = interaction, indication = null, onClick = actions.onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                tint = ink,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.size(20.dp))
        SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) {
            Icon(Icons.Outlined.SkipNext, "Siguiente", tint = ink, modifier = Modifier.size(38.dp))
        }
    }
}

@Composable
private fun AuroraBottomBar(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    accent: Color,
    ink: Color,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onCycleRepeat) {
            Icon(
                if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                contentDescription = "Repetición",
                tint = if (state.repeatMode != RepeatMode.OFF) accent else ink.copy(alpha = 0.7f),
            )
        }
        IconButton(onClick = actions.onOpenSleepTimer) {
            Icon(Icons.Outlined.Bedtime, "Temporizador de sueño", tint = ink.copy(alpha = 0.8f))
        }
        IconButton(onClick = { /* shuffle delegated to more sheet */ actions.onMore() }) {
            Icon(Icons.Outlined.Shuffle, "Aleatorio", tint = ink.copy(alpha = 0.8f))
        }
        IconButton(onClick = onToggleLyrics) {
            Icon(
                Icons.Outlined.FormatQuote,
                if (lyricsActive) "Ocultar letras" else "Mostrar letras",
                tint = if (lyricsActive) accent else ink.copy(alpha = 0.8f),
            )
        }
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreHoriz, "Más opciones", tint = ink.copy(alpha = 0.8f))
        }
    }
}

// ---------------------------------------------------------------------------
// 3. WARM_WAVY
// ---------------------------------------------------------------------------

@Composable
internal fun WarmWavyLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
    artworkExpanded: Boolean = false,
    onToggleArtworkExpanded: () -> Unit = {},
    onEnterCanvasFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ink = if (canvasActive) Color.White else palette.onSurfaceContent
    val accent = palette.vibrantAccent
    BoxWithConstraints(modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val capturedMaxWidth = maxWidth
        val capturedMaxHeight = maxHeight
        if (!canvasActive) {
            // Blurred artwork backdrop + warm gradient overlay
            Box(Modifier.fillMaxSize()) {
                SongArtwork(
                    audioUri = state.sourceUri,
                    albumArtworkUri = state.artworkUri,
                    modifier = Modifier.fillMaxSize().blurWarm(),
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to palette.warmSurface.copy(alpha = 0.72f),
                                0.55f to palette.warmSurface.copy(alpha = 0.88f),
                                1f to palette.dominantDark,
                            ),
                        ),
                    ),
                )
            }
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.50f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Black.copy(alpha = 0.56f),
                            1f to Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
                ),
            )
        }
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(0.45f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(Modifier.fillMaxSize().clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen))
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth * 0.40f, capturedMaxHeight * 0.80f)
                        WarmCover(
                            state = state,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                }
                Column(
                    Modifier.weight(0.55f).fillMaxHeight().verticalScroll(rememberScrollState()).statusBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WarmHeader(state, actions, ink, accent)
                    WarmControls(state, palette, actions, lyricsActive, onToggleLyrics, canvasActive)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WarmHeader(state, actions, ink, accent)
                if (canvasActive) {
                    val tapSource = remember { MutableInteractionSource() }
                    Spacer(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                    )
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 40.dp, 326.dp)
                        WarmCover(
                            state = state,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                }
                WarmControls(state, palette, actions, lyricsActive, onToggleLyrics, canvasActive)
            }
        }
    }
}

private fun Modifier.blurWarm(): Modifier = this.then(
    Modifier.blur(30.dp),
)

@Composable
private fun WarmHeader(state: BeatlydNowPlayingUiState, actions: NowPlayingActions, ink: Color, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onBack) {
            Icon(Icons.Outlined.KeyboardArrowDown, "Colapsar", tint = ink)
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreHoriz, "Más opciones", tint = ink)
        }
    }
}

@Composable
private fun WarmCover(
    state: BeatlydNowPlayingUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    normalSize: Dp,
    expandedSize: Dp,
) {
    InteractivePlayerArtwork(
        sourceUri = state.sourceUri,
        artworkUri = state.artworkUri,
        isPlaying = state.isPlaying,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        normalSize = normalSize,
        expandedSize = expandedSize,
        cornerRadiusNormal = 24.dp,
        cornerRadiusExpanded = 30.dp,
        shadowElevationNormal = 14.dp,
        shadowElevationExpanded = 22.dp,
        thumbnailPx = 512,
    )
}

@Composable
private fun WarmControls(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
) {
    val ink = if (canvasActive) Color.White else palette.onSurfaceContent
    val accent = palette.vibrantAccent
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.42f, stiffness = 640f), label = "warmPlayScale")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MarqueeTitle(state.title, color = ink, fontSize = 22, modifier = Modifier.fillMaxWidth().clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() })
        Text(state.artist, color = ink.copy(alpha = 0.65f), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { actions.onGoArtist() })
        SongTechnicalDataBadge(
            label = state.qualityLabel,
            visible = state.showSongData,
            textColor = ink.copy(alpha = 0.85f),
            containerColor = ink.copy(alpha = 0.12f),
        )
        WavyProgressSlider(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            isPlaying = state.isPlaying,
            onSeek = actions.onSeek,
            accent = accent,
            track = ink.copy(alpha = 0.30f),
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }) {
                Icon(Icons.Outlined.SkipPrevious, "Anterior", tint = ink, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.size(26.dp))
            // Big high-contrast squircle play
            Box(
                Modifier
                    .size(84.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(30.dp))
                    .background(ink)
                    .clickable(interactionSource = interaction, indication = null, onClick = actions.onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                    tint = palette.dominantDark,
                    modifier = Modifier.size(42.dp),
                )
            }
            Spacer(Modifier.size(26.dp))
            SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) {
                Icon(Icons.Outlined.SkipNext, "Siguiente", tint = ink, modifier = Modifier.size(40.dp))
            }
        }
        if (state.showVolumeSlider) SystemVolumeSlider(accent = accent, contentColor = ink)
        // Rounded quick-actions container
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.28f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleLyrics) {
                    Icon(
                        Icons.Outlined.FormatQuote,
                        if (lyricsActive) "Ocultar letras" else "Mostrar letras",
                        tint = if (lyricsActive) accent else ink.copy(alpha = 0.75f),
                    )
                }
                IconButton(onClick = actions.onOpenQueue) {
                    Icon(Icons.AutoMirrored.Outlined.QueueMusic, "Cola", tint = ink.copy(alpha = 0.75f))
                }
                IconButton(onClick = actions.onOpenCast) {
                    Icon(Icons.Outlined.Cast, "Chromecast", tint = ink.copy(alpha = 0.75f))
                }
                IconButton(onClick = actions.onOpenSleepTimer) {
                    Icon(Icons.Outlined.Bedtime, "Temporizador", tint = ink.copy(alpha = 0.75f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. MATERIAL_YOU
// ---------------------------------------------------------------------------

@Composable
internal fun MaterialYouLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        val landscape = maxWidth > maxHeight
        val cover: @Composable () -> Unit = {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(0.86f).aspectRatio(1f),
                shape = RoundedCornerShape(28.dp),
                elevation = androidx.compose.material3.CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
            ) {
                SongArtwork(
                    audioUri = state.sourceUri,
                    albumArtworkUri = state.artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailPx = 512,
                )
            }
        }
        val controls: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    state.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() },
                )
                Text(
                    state.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { actions.onGoArtist() },
                )
                MaterialProgressSlider(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    onSeek = actions.onSeek,
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }, modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)) {
                        Icon(Icons.Outlined.SkipPrevious, "Anterior")
                    }
                    Spacer(Modifier.size(18.dp))
                    FloatingActionButton(
                        onClick = actions.onToggle,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(Modifier.size(18.dp))
                    SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }, modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)) {
                        Icon(Icons.Outlined.SkipNext, "Siguiente")
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(onClick = onToggleLyrics) {
                        Icon(
                            Icons.Outlined.FormatQuote,
                            if (lyricsActive) "Ocultar letras" else "Mostrar letras",
                            tint = if (lyricsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(onClick = actions.onOpenQueue) {
                        Icon(Icons.AutoMirrored.Outlined.QueueMusic, "Cola")
                    }
                    FilledTonalIconButton(onClick = actions.onOpenCast) {
                        Icon(Icons.Outlined.Cast, "Chromecast")
                    }
                    FilledTonalIconButton(onClick = actions.onOpenSleepTimer) {
                        Icon(Icons.Outlined.Bedtime, "Temporizador")
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalIconButton(onClick = actions.onToggleFavorite) {
                        Icon(
                            if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            if (state.isFavorite) "Quitar de favoritos" else "Favorito",
                            tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (landscape) {
            Box(Modifier.fillMaxSize().padding(20.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(0.45f).fillMaxHeight(), contentAlignment = Alignment.Center) { cover() }
                    Column(
                        Modifier.weight(0.55f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 20.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        controls()
                    }
                }
                IconButton(
                    onClick = actions.onMore,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Icon(Icons.Outlined.MoreHoriz, "Más opciones", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.Outlined.KeyboardArrowDown, "Colapsar", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = actions.onMore) {
                        Icon(Icons.Outlined.MoreHoriz, "Más opciones", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { cover() }
                controls()
                Spacer(Modifier.navigationBarsPadding().height(4.dp))
            }
        }
    }
}

/** Material 3 slider with the same drag-safe pattern (seek on release only). */
@Composable
private fun MaterialProgressSlider(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
) {
    val duration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val fraction = if (isDragging) dragFraction else (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    Column {
        Slider(
            value = fraction,
            onValueChange = {
                isDragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                if (isDragging) {
                    onSeek((duration * dragFraction).toLong())
                    isDragging = false
                }
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val elapsed = (duration * fraction).toLong()
            Text(formatWarmTime(elapsed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("-" + formatWarmTime((duration - elapsed).coerceAtLeast(0L)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatWarmTime(positionMs: Long): String {
    val total = (positionMs.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
