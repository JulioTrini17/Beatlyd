package com.beatlyd.presentation.library

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeomSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

// ---------------------------------------------------------------------------
// Private helpers
// ---------------------------------------------------------------------------

/** Multiplies each RGB channel by [factor] (0–1) to darken the color. */
private fun Color.darken(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

/** Tapping the song title navigates to its album (or the caller's album resolver). */
internal fun Modifier.titleClick(state: BeatlydNowPlayingUiState, actions: NowPlayingActions): Modifier =
    this.clickable { state.albumId?.let { actions.onNavigateToAlbum(it) } ?: actions.onGoAlbum() }

/** Tapping the artist name opens the involved-artists picker (or navigates directly). */
internal fun Modifier.artistClick(actions: NowPlayingActions): Modifier =
    this.clickable { actions.onGoArtist() }

private fun formatMs(positionMs: Long): String {
    val total = (positionMs.coerceAtLeast(0L) / 1_000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

// ---------------------------------------------------------------------------
// 5. SPOTIFY_CANVAS
// ---------------------------------------------------------------------------

@Composable
internal fun SpotifyCanvasLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
    onEnterCanvasFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val accent = palette.vibrantAccent
    // This style renders on a dark, palette-tinted surface even when Android's theme is light.
    // Keeping a fixed high-contrast foreground prevents controls disappearing on pale covers.
    val ink = Color.White
    val bgTop = accent.darken(0.45f)
    val bgBottom = Color(0xFF121212)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (canvasActive) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.56f),
                                0.34f to Color.Transparent,
                                0.62f to Color.Black.copy(alpha = 0.55f),
                                1f to Color.Black.copy(alpha = 0.92f),
                            ),
                        ),
                    )
                } else {
                    Modifier.background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                },
            ),
    ) {
        val capturedMaxWidth = maxWidth
        val landscape = capturedMaxWidth > maxHeight
        val capturedMaxHeight = maxHeight
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                // Left pane: artwork or open Canvas tap target
                Box(
                    Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxSize()
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth * 0.36f, capturedMaxHeight * 0.78f)
                        InteractivePlayerArtwork(
                            sourceUri = state.sourceUri,
                            artworkUri = state.artworkUri,
                            isPlaying = state.isPlaying,
                            expanded = false,
                            onToggleExpand = {},
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                            cornerRadiusNormal = 12.dp,
                            cornerRadiusExpanded = 18.dp,
                            thumbnailPx = 512,
                        )
                    }
                }
                // Right pane: header + controls
                Column(
                    Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .padding(end = 24.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpotifyHeader(state = state, actions = actions, ink = ink)
                    Spacer(Modifier.height(8.dp))
                    SpotifyMetadataRow(state = state, actions = actions, ink = ink, accent = accent)
                    MinimalScrubber(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        isPlaying = state.isPlaying,
                        qualityLabel = state.qualityLabel,
                        onSeek = actions.onSeek,
                        accent = ink,
                        track = ink.copy(alpha = 0.30f),
                        labelColor = ink.copy(alpha = 0.6f),
                        showQualityLabel = state.showSongData,
                    )
                    SpotifyTransportRow(state = state, actions = actions, accent = accent, ink = ink)
                    if (state.showVolumeSlider) SystemVolumeSlider(accent = ink, contentColor = ink)
                    SpotifyOutputQueueRow(actions = actions, ink = ink)
                    SpotifyLyricsQuickCard(state, ink, onToggleLyrics)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp)
                    .offset(y = (-8).dp),
            ) {
                SpotifyHeader(state = state, actions = actions, ink = ink)
                Spacer(Modifier.height(12.dp))
                if (canvasActive) {
                    val tapSource = remember { MutableInteractionSource() }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .weight(0.96f)
                            .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(0.96f),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 48.dp, 336.dp)
                        InteractivePlayerArtwork(
                            sourceUri = state.sourceUri,
                            artworkUri = state.artworkUri,
                            isPlaying = state.isPlaying,
                            expanded = false,
                            onToggleExpand = {},
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                            cornerRadiusNormal = 12.dp,
                            cornerRadiusExpanded = 18.dp,
                            thumbnailPx = 512,
                        )
                    }
                }
                Spacer(Modifier.weight(0.04f))
                Spacer(Modifier.height(12.dp))
                SpotifyMetadataRow(state = state, actions = actions, ink = ink, accent = accent)
                Spacer(Modifier.height(4.dp))
                MinimalScrubber(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    qualityLabel = state.qualityLabel,
                    onSeek = actions.onSeek,
                    accent = ink,
                    track = ink.copy(alpha = 0.30f),
                    labelColor = ink.copy(alpha = 0.6f),
                    showQualityLabel = state.showSongData,
                )
                SpotifyTransportRow(state = state, actions = actions, accent = accent, ink = ink)
                if (state.showVolumeSlider) SystemVolumeSlider(accent = ink, contentColor = ink)
                SpotifyOutputQueueRow(actions = actions, ink = ink)
                SpotifyLyricsQuickCard(state, ink, onToggleLyrics)
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun SpotifyLyricsQuickCard(state: BeatlydNowPlayingUiState, ink: Color, onOpenLyrics: () -> Unit) {
    if (state.lyricsText.orEmpty().isBlank()) return
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLyrics),
        shape = RoundedCornerShape(14.dp),
        color = ink.copy(alpha = .10f),
        contentColor = ink,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FormatQuote, contentDescription = "Letras", tint = ink)
            Spacer(Modifier.width(8.dp))
            Text("Letras", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text("Expandir", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .75f))
        }
    }
}

@Composable
private fun SpotifyHeader(state: BeatlydNowPlayingUiState, actions: NowPlayingActions, ink: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Colapsar", tint = ink)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val originLabel = state.sourceLabel.orEmpty().ifBlank {
                if (state.album.isNotBlank()) "REPRODUCIENDO DESDE ÁLBUM" else "REPRODUCIENDO DESDE BIBLIOTECA"
            }
            val originName = state.sourceName.ifBlank { state.album.ifBlank { state.artist } }
            Text(originLabel, color = ink.copy(alpha = .7f), fontSize = 10.sp, letterSpacing = 1.2.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(originName, color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "Más opciones", tint = ink)
        }
    }
}

@Composable
private fun SpotifyMetadataRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    ink: Color,
    accent: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = state.title,
                color = ink,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.titleClick(state, actions),
            )
            Text(
                text = state.artist,
                color = ink.copy(alpha = 0.70f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.artistClick(actions),
            )
        }
        IconButton(onClick = actions.onToggleFavorite) {
            Icon(
                imageVector = if (state.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                tint = if (state.isFavorite) accent else ink.copy(alpha = 0.70f),
            )
        }
    }
}

@Composable
private fun SpotifyTransportRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    accent: Color,
    ink: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Shuffle button (no active state tracked in state; wire to onToggleShuffle)
        IconButton(onClick = actions.onToggleShuffle, modifier = Modifier.clip(CircleShape).background(ink.copy(alpha = .12f))) {
            Icon(
                Icons.Outlined.Shuffle,
                contentDescription = "Aleatorio",
                tint = ink.copy(alpha = 0.80f),
            )
        }

        SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }, modifier = Modifier.clip(CircleShape).background(ink.copy(alpha = .12f))) {
            Icon(
                Icons.Outlined.SkipPrevious,
                contentDescription = "Anterior",
                tint = ink,
                modifier = Modifier.size(36.dp),
            )
        }

        // Solid white circular play button with dark icon
        Surface(
            shape = CircleShape,
            color = Color.White,
            modifier = Modifier
                .size(64.dp)
                .clickable(onClick = actions.onToggle),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                    // Dark icon color: darken the vibrant accent to stay readable on white
                    tint = accent.darken(0.35f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }, modifier = Modifier.clip(CircleShape).background(ink.copy(alpha = .12f))) {
            Icon(
                Icons.Outlined.SkipNext,
                contentDescription = "Siguiente",
                tint = ink,
                modifier = Modifier.size(36.dp),
            )
        }

        // Repeat with active dot indicator below icon
        Box(contentAlignment = Alignment.BottomCenter) {
            IconButton(onClick = actions.onCycleRepeat, modifier = Modifier.clip(CircleShape).background(ink.copy(alpha = .12f))) {
                Icon(
                    imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                    contentDescription = "Repetir",
                    tint = if (state.repeatMode != RepeatMode.OFF) accent else ink.copy(alpha = 0.80f),
                )
            }
            if (state.repeatMode != RepeatMode.OFF) {
                Box(
                    Modifier
                        .padding(bottom = 4.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}

@Composable
private fun SpotifyOutputQueueRow(actions: NowPlayingActions, ink: Color) {
    val outputName = rememberAudioOutputName()
    Row(
        Modifier
            .fillMaxWidth()
            .animateContentSize(tween(180))
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.clickable(onClick = actions.onOpenCast).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Cast,
                contentDescription = "Salida de audio",
                tint = ink.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(outputName, color = ink.copy(alpha = .78f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.clickable(onClick = actions.onOpenQueue).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = "Cola",
                tint = ink.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Cola de reproducción", color = ink.copy(alpha = .78f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun rememberAudioOutputName(): String {
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var outputName by remember { mutableStateOf("Este dispositivo") }
    DisposableEffect(audioManager) {
        fun refresh() {
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val preferred = outputs.firstOrNull { device ->
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_REMOTE_SUBMIX
            }
            outputName = when (preferred?.type) {
                AudioDeviceInfo.TYPE_REMOTE_SUBMIX -> "Chromecast"
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                    preferred.productName.toString().takeIf(String::isNotBlank) ?: "Dispositivo conectado"
                else -> "Este dispositivo"
            }
        }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refresh()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refresh()
        }
        refresh()
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }
    return outputName
}

// ---------------------------------------------------------------------------
// 6. VINYL_TURNTABLE
// ---------------------------------------------------------------------------

@Composable
internal fun VinylTurntableLayout(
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (canvasActive) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.50f),
                                0.35f to Color.Transparent,
                                0.66f to Color.Black.copy(alpha = 0.56f),
                                1f to Color.Black.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                } else {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.warmSurface.darken(0.4f),
                                Color(0xFF0D0A07),
                            ),
                        ),
                    )
                },
            ),
    ) {
        val capturedMaxWidth = maxWidth
        val landscape = capturedMaxWidth > maxHeight
        val capturedMaxHeight = maxHeight
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                // Left: header + vinyl disc (or open Canvas tap target)
                Column(
                    Modifier
                        .weight(0.50f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VinylHeader(actions = actions, ink = ink)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (canvasActive) {
                            val tapSource = remember { MutableInteractionSource() }
                            Spacer(
                                Modifier
                                    .fillMaxSize()
                                    .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                            )
                        } else {
                            val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                            val maxSide = minOf(capturedMaxWidth * 0.38f, capturedMaxHeight * 0.78f)
                            InteractivePlayerArtwork(
                                sourceUri = state.sourceUri,
                                artworkUri = state.artworkUri,
                                isPlaying = state.isPlaying,
                                expanded = artworkExpanded,
                                onToggleExpand = onToggleArtworkExpanded,
                                normalSize = maxSide * sizeFraction,
                                expandedSize = maxSide,
                                circular = true,
                                shadowElevationNormal = 10.dp,
                                shadowElevationExpanded = 20.dp,
                            ) {
                                VinylDisc(state = state)
                            }
                        }
                    }
                }
                // Right: metadata + controls
                Column(
                    Modifier
                        .weight(0.50f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .padding(end = 24.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VinylMetadata(state = state, actions = actions, ink = ink)
                    WavyProgressSlider(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        isPlaying = state.isPlaying,
                        onSeek = actions.onSeek,
                        accent = accent,
                        track = ink.copy(alpha = 0.28f),
                        glowThumb = accent,
                    )
                    VinylTransportRow(state = state, actions = actions, ink = ink)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VinylHeader(actions = actions, ink = ink)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxSize()
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 48.dp, 326.dp)
                        InteractivePlayerArtwork(
                            sourceUri = state.sourceUri,
                            artworkUri = state.artworkUri,
                            isPlaying = state.isPlaying,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                            circular = true,
                            shadowElevationNormal = 10.dp,
                            shadowElevationExpanded = 20.dp,
                        ) {
                            VinylDisc(state = state)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                VinylMetadata(state = state, actions = actions, ink = ink)
                Spacer(Modifier.height(8.dp))
                WavyProgressSlider(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    onSeek = actions.onSeek,
                    accent = accent,
                    track = ink.copy(alpha = 0.28f),
                    glowThumb = accent,
                )
                VinylTransportRow(state = state, actions = actions, ink = ink)
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun VinylHeader(actions: NowPlayingActions, ink: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Colapsar", tint = ink)
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "Más opciones", tint = ink)
        }
    }
}

@Composable
private fun VinylMetadata(state: BeatlydNowPlayingUiState, actions: NowPlayingActions, ink: Color) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = state.title,
            color = ink,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.titleClick(state, actions),
        )
        Text(
            text = state.artist,
            color = ink.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.artistClick(actions),
        )
        SongTechnicalDataBadge(
            label = state.qualityLabel,
            visible = state.showSongData,
            textColor = ink.copy(alpha = 0.85f),
            containerColor = ink.copy(alpha = 0.12f),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun VinylDisc(state: BeatlydNowPlayingUiState) {
    val transition = rememberInfiniteTransition(label = "vinylRotation")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8_000, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "vinylAngle",
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Determine artwork size as 60% of the disc outer diameter
        val discDiameterDp = min(maxWidth.value, maxHeight.value)
        val artworkSizeDp = (discDiameterDp * 0.60f).dp

        // Vinyl canvas with rotation
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = if (state.isPlaying) angle else 0f
                },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f

            // Vinyl disc base
            drawCircle(color = Color(0xFF111111), radius = outerR, center = center)

            // Grooves (concentric rings at increasing radii)
            for (i in 1..10) {
                val r = outerR * (0.30f + 0.65f * i / 10f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1f),
                )
            }

            // Soft light reflection in upper-right quadrant
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = outerR * 0.72f,
                center = Offset(center.x + outerR * 0.15f, center.y - outerR * 0.15f),
            )
        }

        // Album artwork clipped to circle, centered at 60% disc diameter
        Box(
            Modifier
                .size(artworkSizeDp)
                .clip(CircleShape),
        ) {
            SongArtwork(
                audioUri = state.sourceUri,
                albumArtworkUri = state.artworkUri,
                modifier = Modifier.fillMaxSize(),
                thumbnailPx = 512,
            )
        }
    }
}

@Composable
private fun VinylTransportRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    ink: Color,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }) {
            Icon(
                Icons.Outlined.SkipPrevious,
                contentDescription = "Anterior",
                tint = ink,
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(Modifier.width(24.dp))
        Box(
            Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(ink.copy(alpha = 0.12f))
                .clickable(onClick = actions.onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                tint = ink,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.width(24.dp))
        SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) {
            Icon(
                Icons.Outlined.SkipNext,
                contentDescription = "Siguiente",
                tint = ink,
                modifier = Modifier.size(38.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 7. GLASSMORPHISM_FROST
// ---------------------------------------------------------------------------

@Composable
internal fun GlassmorphismFrostLayout(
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val capturedMaxWidth = maxWidth
        val landscape = capturedMaxWidth > maxHeight
        val capturedMaxHeight = maxHeight

        if (!canvasActive) {
            // Full-bleed blurred artwork backdrop
            SongArtwork(
                audioUri = state.sourceUri,
                albumArtworkUri = state.artworkUri,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(32.dp),
                thumbnailPx = 256,
                blurredBackground = true,
            )

            // Gradient color overlay
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = 0.35f),
                                palette.dominantDark.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.48f),
                                0.34f to Color.Transparent,
                                0.65f to Color.Black.copy(alpha = 0.56f),
                                1f to Color.Black.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
            )
        }

        if (landscape) {
            Row(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxSize()
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth * 0.38f, capturedMaxHeight * 0.78f)
                        InteractivePlayerArtwork(
                            sourceUri = state.sourceUri,
                            artworkUri = state.artworkUri,
                            isPlaying = state.isPlaying,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                            circular = true,
                            shadowElevationNormal = 12.dp,
                            shadowElevationExpanded = 22.dp,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .glow(accent, cornerRadius = 200.dp, glowRadius = 24.dp, alpha = 0.50f),
                            ) {
                                SongArtwork(
                                    audioUri = state.sourceUri,
                                    albumArtworkUri = state.artworkUri,
                                    modifier = Modifier.fillMaxSize(),
                                    thumbnailPx = 512,
                                )
                            }
                        }
                    }
                }

                GlassCard(
                    state = state,
                    palette = palette,
                    actions = actions,
                    lyricsActive = lyricsActive,
                    onToggleLyrics = onToggleLyrics,
                    canvasActive = canvasActive,
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GlassHeader(actions = actions, ink = ink)
                Spacer(Modifier.height(8.dp))
                if (canvasActive) {
                    val tapSource = remember { MutableInteractionSource() }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 72.dp, 268.dp)
                        InteractivePlayerArtwork(
                            sourceUri = state.sourceUri,
                            artworkUri = state.artworkUri,
                            isPlaying = state.isPlaying,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                            circular = true,
                            shadowElevationNormal = 12.dp,
                            shadowElevationExpanded = 22.dp,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .glow(accent, cornerRadius = 200.dp, glowRadius = 24.dp, alpha = 0.50f),
                            ) {
                                SongArtwork(
                                    audioUri = state.sourceUri,
                                    albumArtworkUri = state.artworkUri,
                                    modifier = Modifier.fillMaxSize(),
                                    thumbnailPx = 512,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlassCard(
                    state = state,
                    palette = palette,
                    actions = actions,
                    lyricsActive = lyricsActive,
                    onToggleLyrics = onToggleLyrics,
                    canvasActive = canvasActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                )
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun GlassHeader(actions: NowPlayingActions, ink: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Colapsar", tint = ink)
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.onMore) {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "Más opciones", tint = ink)
        }
    }
}

@Composable
private fun GlassCard(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    canvasActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = palette.vibrantAccent
    val ink = if (canvasActive) Color.White else palette.onSurfaceContent

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = if (canvasActive) Color.Black.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = state.title,
                color = ink,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.titleClick(state, actions),
            )
            Text(
                text = state.artist,
                color = ink.copy(alpha = 0.70f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.artistClick(actions),
            )
            SongTechnicalDataBadge(
                label = state.qualityLabel,
                visible = state.showSongData,
                textColor = ink.copy(alpha = 0.88f),
                containerColor = Color.White.copy(alpha = 0.14f),
            )

            WavyProgressSlider(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
                onSeek = actions.onSeek,
                accent = Color.White,
                track = Color.White.copy(alpha = 0.30f),
                glowThumb = Color.White,
            )

            // Transport controls
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(onClick = actions.onPrevious) {
                    Icon(
                        Icons.Outlined.SkipPrevious,
                        contentDescription = "Anterior",
                        tint = ink,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                GlassCircleButton(onClick = actions.onToggle, size = 60.dp) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                        tint = ink,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                GlassCircleButton(onClick = actions.onNext) {
                    Icon(
                        Icons.Outlined.SkipNext,
                        contentDescription = "Siguiente",
                        tint = ink,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Optional volume slider
            if (state.showVolumeSlider) {
                if (state.showVolumeSlider) SystemVolumeSlider(accent = Color.White, contentColor = ink)
            }

            // Bottom quick actions
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = actions.onToggleFavorite) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (state.isFavorite) accent else ink.copy(alpha = 0.70f),
                    )
                }
                IconButton(onClick = onToggleLyrics) {
                    Icon(
                        Icons.Outlined.FormatQuote,
                        contentDescription = if (lyricsActive) "Ocultar letras" else "Mostrar letras",
                        tint = if (lyricsActive) accent else ink.copy(alpha = 0.70f),
                    )
                }
                IconButton(onClick = actions.onOpenQueue) {
                    Icon(
                        Icons.AutoMirrored.Outlined.QueueMusic,
                        contentDescription = "Cola",
                        tint = ink.copy(alpha = 0.70f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCircleButton(
    onClick: () -> Unit,
    size: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

// ---------------------------------------------------------------------------
// 8. MINIMAL_ZEN
// ---------------------------------------------------------------------------

@Composable
internal fun MinimalZenLayout(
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
    val primaryInk = if (canvasActive) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (canvasActive) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (canvasActive) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.50f),
                                0.35f to Color.Transparent,
                                0.65f to Color.Black.copy(alpha = 0.55f),
                                1f to Color.Black.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background)
                },
            ),
    ) {
        val capturedMaxWidth = maxWidth
        val capturedMaxHeight = maxHeight
        val landscape = capturedMaxWidth > capturedMaxHeight
        if (landscape) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                val containerWidth = capturedMaxWidth * 0.60f
                Column(
                    Modifier
                        .fillMaxWidth(0.60f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ZenHeader(actions = actions, ink = secondaryInk)
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(containerWidth * 0.76f, capturedMaxHeight * 0.66f)
                        ZenArtwork(
                            state = state,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                    ZenMetadata(state = state, actions = actions, primaryInk = primaryInk, secondaryInk = secondaryInk)
                    ZenProgressBar(state = state, primaryInk = primaryInk, secondaryInk = secondaryInk)
                    ZenTransportRow(state = state, actions = actions, primaryInk = primaryInk)
                    ZenBottomRow(state = state, actions = actions, lyricsActive = lyricsActive, onToggleLyrics = onToggleLyrics, secondaryInk = secondaryInk)
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ZenHeader(actions = actions, ink = secondaryInk)
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxSize()
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 48.dp, 326.dp)
                        ZenArtwork(
                            state = state,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ZenMetadata(state = state, actions = actions, primaryInk = primaryInk, secondaryInk = secondaryInk)
                Spacer(Modifier.height(14.dp))
                ZenProgressBar(state = state, primaryInk = primaryInk, secondaryInk = secondaryInk)
                Spacer(Modifier.height(8.dp))
                ZenTransportRow(state = state, actions = actions, primaryInk = primaryInk)
                Spacer(Modifier.height(12.dp))
                ZenBottomRow(state = state, actions = actions, lyricsActive = lyricsActive, onToggleLyrics = onToggleLyrics, secondaryInk = secondaryInk)
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun ZenHeader(actions: NowPlayingActions, ink: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Colapsar",
                tint = ink,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.onMore) {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = "Más opciones",
                tint = ink,
            )
        }
    }
}

@Composable
private fun ZenArtwork(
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
        cornerRadiusNormal = 8.dp,
        cornerRadiusExpanded = 14.dp,
        shadowElevationNormal = 4.dp,
        shadowElevationExpanded = 14.dp,
        thumbnailPx = 512,
    )
}

@Composable
private fun ZenMetadata(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    primaryInk: Color,
    secondaryInk: Color,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Light,
            color = primaryInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.titleClick(state, actions),
        )
        Text(
            text = state.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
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
}

@Composable
private fun ZenProgressBar(state: BeatlydNowPlayingUiState, primaryInk: Color, secondaryInk: Color) {
    val activeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    val inactiveColor = primaryInk.copy(alpha = 0.14f)
    val duration = state.durationMs.coerceAtLeast(1L)
    val progress = (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val centerY = size.height / 2f
        drawLine(
            color = inactiveColor,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 2.dp.toPx(),
        )
        if (progress > 0f) {
            drawLine(
                color = activeColor,
                start = Offset(0f, centerY),
                end = Offset(size.width * progress, centerY),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatMs(state.positionMs),
            style = MaterialTheme.typography.labelSmall,
            color = secondaryInk,
        )
        Text(
            text = formatMs(state.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = secondaryInk,
        )
    }
}

@Composable
private fun ZenTransportRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    primaryInk: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkipGestureButton(enabled = state.hasPrevious, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }) {
            Icon(
                Icons.Outlined.SkipPrevious,
                contentDescription = "Anterior",
                tint = primaryInk,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = actions.onToggle) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                tint = primaryInk,
                modifier = Modifier.size(44.dp),
            )
        }
        SkipGestureButton(enabled = state.hasNext, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) {
            Icon(
                Icons.Outlined.SkipNext,
                contentDescription = "Siguiente",
                tint = primaryInk,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun ZenBottomRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    secondaryInk: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onToggleFavorite) {
            Icon(
                imageVector = if (state.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favorito",
                tint = secondaryInk,
            )
        }
        IconButton(onClick = onToggleLyrics) {
            Icon(
                Icons.Outlined.FormatQuote,
                contentDescription = if (lyricsActive) "Ocultar letras" else "Mostrar letras",
                tint = if (lyricsActive) MaterialTheme.colorScheme.primary else secondaryInk,
            )
        }
        IconButton(onClick = actions.onOpenQueue) {
            Icon(
                Icons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = "Cola",
                tint = secondaryInk,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 9. RETRO_CASSETTE_HUD
// ---------------------------------------------------------------------------

@Composable
internal fun RetroCassetteHudLayout(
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
    val phosphorGreen = Color(0xFF4AFF91)
    val phosphorDim = phosphorGreen.copy(alpha = 0.70f)
    val hudSurface = Color(0xFF0D1A0D)
    val buttonSurface = Color(0xFF1A2A1A)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (canvasActive) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.56f),
                                0.35f to Color.Transparent,
                                0.65f to Color.Black.copy(alpha = 0.58f),
                                1f to Color.Black.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                } else {
                    Modifier.background(Color.Black)
                },
            ),
    ) {
        val capturedMaxWidth = maxWidth
        val landscape = capturedMaxWidth > maxHeight
        if (landscape) {
            Row(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: HUD visor
                Column(
                    Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RetroHeader(actions = actions, phosphorGreen = phosphorGreen)
                    RetroVisor(
                        state = state,
                        phosphorGreen = phosphorGreen,
                        phosphorDim = phosphorDim,
                        hudSurface = if (canvasActive) hudSurface.copy(alpha = 0.72f) else hudSurface,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
                // Right: artwork (or Canvas tap target) + metadata + controls
                Column(
                    Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (canvasActive) {
                        val tapSource = remember { MutableInteractionSource() }
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                        )
                    } else {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = 216.dp
                        RetroArtwork(
                            state = state,
                            phosphorGreen = phosphorGreen,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                    RetroMetadata(state = state, actions = actions, phosphorGreen = phosphorGreen)
                    RetroButtonRow(
                        state = state,
                        actions = actions,
                        phosphorGreen = phosphorGreen,
                        buttonSurface = buttonSurface,
                    )
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RetroHeader(actions = actions, phosphorGreen = phosphorGreen)
                RetroVisor(
                    state = state,
                    phosphorGreen = phosphorGreen,
                    phosphorDim = phosphorDim,
                    hudSurface = if (canvasActive) hudSurface.copy(alpha = 0.72f) else hudSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (canvasActive) {
                    val tapSource = remember { MutableInteractionSource() }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable(interactionSource = tapSource, indication = null, onClick = onEnterCanvasFullscreen),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sizeFraction = state.coverSizePercent.coerceIn(62, 100) / 100f
                        val maxSide = minOf(capturedMaxWidth - 48.dp, 260.dp)
                        RetroArtwork(
                            state = state,
                            phosphorGreen = phosphorGreen,
                            expanded = artworkExpanded,
                            onToggleExpand = onToggleArtworkExpanded,
                            normalSize = maxSide * sizeFraction,
                            expandedSize = maxSide,
                        )
                    }
                }
                RetroMetadata(state = state, actions = actions, phosphorGreen = phosphorGreen)
                RetroButtonRow(
                    state = state,
                    actions = actions,
                    phosphorGreen = phosphorGreen,
                    buttonSurface = buttonSurface,
                )
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun RetroHeader(actions: NowPlayingActions, phosphorGreen: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Colapsar",
                tint = phosphorGreen,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.onMore) {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = "Más opciones",
                tint = phosphorGreen,
            )
        }
    }
}

@Composable
private fun RetroVisor(
    state: BeatlydNowPlayingUiState,
    phosphorGreen: Color,
    phosphorDim: Color,
    hudSurface: Color,
    modifier: Modifier = Modifier,
) {
    val duration = state.durationMs.coerceAtLeast(1L)
    val progress = (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val elapsed = formatMs(state.positionMs)
    val total = formatMs(state.durationMs)

    Surface(
        modifier = modifier,
        color = hudSurface,
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$elapsed / $total",
                fontFamily = FontFamily.Monospace,
                fontSize = 18.sp,
                color = phosphorGreen,
                fontWeight = FontWeight.Bold,
            )
            if (state.showSongData && state.qualityLabel.isNotBlank()) {
                Text(
                    text = state.qualityLabel.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = phosphorDim,
                )
            }
            RetroSegmentedBar(
                progress = progress,
                accent = phosphorGreen,
                dim = phosphorDim,
            )
        }
    }
}

@Composable
private fun RetroSegmentedBar(progress: Float, accent: Color, dim: Color) {
    val segmentCount = 20
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val gap = 2.dp.toPx()
        val segW = (size.width - gap * (segmentCount - 1)) / segmentCount
        val activeSegments = (progress * segmentCount).toInt()
        for (i in 0 until segmentCount) {
            val left = i * (segW + gap)
            val color = if (i < activeSegments) accent else dim.copy(alpha = 0.30f)
            drawRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = GeomSize(segW, size.height),
            )
        }
    }
}

@Composable
private fun RetroArtwork(
    state: BeatlydNowPlayingUiState,
    phosphorGreen: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    normalSize: Dp,
    expandedSize: Dp,
    modifier: Modifier = Modifier,
) {
    InteractivePlayerArtwork(
        sourceUri = state.sourceUri,
        artworkUri = state.artworkUri,
        isPlaying = state.isPlaying,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        normalSize = normalSize,
        expandedSize = expandedSize,
        cornerRadiusNormal = 4.dp,
        cornerRadiusExpanded = 6.dp,
        shadowElevationNormal = 6.dp,
        shadowElevationExpanded = 14.dp,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            SongArtwork(
                audioUri = state.sourceUri,
                albumArtworkUri = state.artworkUri,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp)),
                thumbnailPx = 512,
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(4.dp)),
            ) {
                drawRect(
                    color = phosphorGreen,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun RetroMetadata(state: BeatlydNowPlayingUiState, actions: NowPlayingActions, phosphorGreen: Color) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = state.title,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            color = phosphorGreen,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.titleClick(state, actions),
        )
        Text(
            text = state.artist,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = phosphorGreen.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.artistClick(actions),
        )
    }
}

@Composable
private fun RetroButtonRow(
    state: BeatlydNowPlayingUiState,
    actions: NowPlayingActions,
    phosphorGreen: Color,
    buttonSurface: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RetroHardwareButton(
            label = "PREV",
            phosphorGreen = phosphorGreen,
            buttonSurface = buttonSurface,
            onClick = actions.onPrevious,
        ) {
            Icon(
                Icons.Outlined.SkipPrevious,
                contentDescription = null,
                tint = phosphorGreen,
                modifier = Modifier.size(20.dp),
            )
        }
        RetroHardwareButton(
            label = if (state.isPlaying) "PAUSE" else "PLAY",
            phosphorGreen = phosphorGreen,
            buttonSurface = buttonSurface,
            onClick = actions.onToggle,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = phosphorGreen,
                modifier = Modifier.size(20.dp),
            )
        }
        RetroHardwareButton(
            label = "NEXT",
            phosphorGreen = phosphorGreen,
            buttonSurface = buttonSurface,
            onClick = actions.onNext,
        ) {
            Icon(
                Icons.Outlined.SkipNext,
                contentDescription = null,
                tint = phosphorGreen,
                modifier = Modifier.size(20.dp),
            )
        }
        RetroHardwareButton(
            label = "QUEUE",
            phosphorGreen = phosphorGreen,
            buttonSurface = buttonSurface,
            onClick = actions.onOpenQueue,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = null,
                tint = phosphorGreen,
                modifier = Modifier.size(20.dp),
            )
        }
        RetroHardwareButton(
            label = "FAV",
            phosphorGreen = phosphorGreen,
            buttonSurface = buttonSurface,
            onClick = actions.onToggleFavorite,
        ) {
            Icon(
                imageVector = if (state.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = phosphorGreen,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RetroHardwareButton(
    label: String,
    phosphorGreen: Color,
    buttonSurface: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = buttonSurface,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = phosphorGreen.copy(alpha = 0.80f),
            )
        }
    }
}
