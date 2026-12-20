package com.beatlyd.presentation.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun Color.darken(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

/**
 * Full-screen synchronized lyrics overlay powered globally by `accompanist-lyrics-core`
 * (`AutoParser` + `SyncedLyrics`) and `accompanist-lyrics-ui` (`KaraokeLyricsView`),
 * harmonized with Material You colors and the current album palette.
 */
@Composable
fun BeatlydLyricsScreen(
    lyricsText: String?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    style: PlayerThemeStyle,
    palette: AlbumPalette,
    sourceUri: String?,
    artworkUri: String?,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "",
    artist: String = "",
    lookupRunning: Boolean = false,
    onFindLyrics: () -> Unit = {},
    lyricsAlignment: String = "LEFT",
    lyricsParagraphMode: Boolean = false,
) {
    val parsedLyrics by produceState(
        initialValue = AccompanistLyricsParser.cached(lyricsText, durationMs, title)
            ?: com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics(emptyList(), title = title),
        lyricsText, durationMs, title,
    ) {
        value = withContext(Dispatchers.Default) {
            runCatching { AccompanistLyricsParser.parse(lyricsText, durationMs, title) }
                .getOrElse { com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics(emptyList(), title = title) }
        }
    }
    val smoothPosState = rememberSmoothPlaybackPositionMs(positionMs, durationMs, isPlaying)
    val listState = remember(parsedLyrics) { androidx.compose.foundation.lazy.LazyListState() }
    val userNavigatedLyrics = remember(listState) { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) userNavigatedLyrics.value = true
        }
    }
    val lyricsScrollScope = rememberCoroutineScope()
    // The full-screen lyric renderer is already updating timed text. A second infinite
    // animation loop for the decorative equalizer only adds frame work, especially on older
    // devices, so keep the bars static while lyrics are in the foreground.
    val equalizerPhase = 0f

    val isLightSurfaceStyle = style == PlayerThemeStyle.MINIMAL_ZEN || style == PlayerThemeStyle.MATERIAL_YOU
    val useDarkMaterialYouSurface = style == PlayerThemeStyle.MATERIAL_YOU &&
        MaterialTheme.colorScheme.surface.red * 0.299f +
        MaterialTheme.colorScheme.surface.green * 0.587f +
        MaterialTheme.colorScheme.surface.blue * 0.114f < 0.5f

    val textColor: Color = when (style) {
        PlayerThemeStyle.MINIMAL_ZEN -> MaterialTheme.colorScheme.onBackground
        PlayerThemeStyle.MATERIAL_YOU -> MaterialTheme.colorScheme.onSurface
        PlayerThemeStyle.WARM_WAVY, PlayerThemeStyle.VINYL_TURNTABLE -> palette.onSurfaceContent
        PlayerThemeStyle.RETRO_CASSETTE_HUD -> MaterialTheme.colorScheme.primary
        else -> Color.White
    }

    val fontFamily = when (style) {
        PlayerThemeStyle.WARM_WAVY, PlayerThemeStyle.VINYL_TURNTABLE -> FontFamily.Serif
        PlayerThemeStyle.RETRO_CASSETTE_HUD -> FontFamily.Monospace
        else -> FontFamily.Default
    }

    val blendMode = if (isLightSurfaceStyle && !useDarkMaterialYouSurface) {
        BlendMode.SrcOver
    } else if (style == PlayerThemeStyle.MATERIAL_YOU) {
        BlendMode.SrcOver
    } else {
        BlendMode.Plus
    }

    Box(modifier = modifier.fillMaxSize()) {
        // ---- Dynamic Material You / Palette background per style ----
        when (style) {
            PlayerThemeStyle.APPLE_IMMERSIVE -> {
                SongArtwork(
                    audioUri = sourceUri,
                    albumArtworkUri = artworkUri,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.35f },
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.dominantDark.copy(alpha = 0.88f),
                                    Color.Black.copy(alpha = 0.92f),
                                ),
                            ),
                        ),
                )
            }

            PlayerThemeStyle.SPOTIFY_CANVAS -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.vibrantAccent.darken(0.42f),
                                    palette.dominantDark.darken(0.68f),
                                    MaterialTheme.colorScheme.surfaceContainerLowest.darken(0.55f),
                                ),
                            ),
                        ),
                )
            }

            PlayerThemeStyle.AURORA_GLOW -> {
                AuroraLiquidBackground(
                    colors = listOf(
                        palette.vibrantAccent,
                        palette.warmSurface,
                        palette.dominantDark,
                    ),
                    modifier = Modifier
                        .fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                )
            }

            PlayerThemeStyle.WARM_WAVY, PlayerThemeStyle.VINYL_TURNTABLE -> {
                SongArtwork(
                    audioUri = sourceUri,
                    albumArtworkUri = artworkUri,
                    modifier = Modifier
                        .fillMaxSize(),
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.warmSurface.copy(alpha = 0.78f)),
                )
            }

            PlayerThemeStyle.GLASSMORPHISM_FROST -> {
                SongArtwork(
                    audioUri = sourceUri,
                    albumArtworkUri = artworkUri,
                    modifier = Modifier
                        .fillMaxSize(),
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.vibrantAccent.copy(alpha = 0.38f)),
                )
            }

            PlayerThemeStyle.MATERIAL_YOU, PlayerThemeStyle.EDITORIAL, PlayerThemeStyle.EDITORIAL_BLUR, PlayerThemeStyle.YTM -> {
                SongArtwork(
                    audioUri = sourceUri,
                    albumArtworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.48f },
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            palette.dominantDark.copy(alpha = 0.72f),
                        ),
                )
            }

            PlayerThemeStyle.MINIMAL_ZEN -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                )
            }

            PlayerThemeStyle.RETRO_CASSETTE_HUD -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                )
            }
        }

        // ---- Main content ----
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with song context & collapse button
            if (title.isNotBlank() || artist.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SongArtwork(
                        audioUri = sourceUri,
                        albumArtworkUri = artworkUri,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                        thumbnailPx = 128,
                    )
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (artist.isNotBlank()) {
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                      androidx.compose.foundation.Canvas(Modifier.size(width = 30.dp, height = 28.dp)) {
                        val heights = listOf(0.35f, 0.85f, 0.55f, 1f, 0.42f)
                        heights.forEachIndexed { index, base ->
                            val h = if (isPlaying) base * (0.45f + 0.55f * kotlin.math.abs(kotlin.math.sin((equalizerPhase * 6.28f + index * 0.9f).toDouble())).toFloat()) else 0.3f
                            drawLine(textColor, androidx.compose.ui.geometry.Offset(index * size.width / 5f + 3f, size.height * (1f - h) / 2f), androidx.compose.ui.geometry.Offset(index * size.width / 5f + 3f, size.height * (1f + h) / 2f), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                      }
                    }
                }
            }

            if (style == PlayerThemeStyle.RETRO_CASSETTE_HUD) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    drawCassetteProgressBar(
                        progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                        segmentCount = 48,
                        activeColor = textColor,
                        inactiveColor = textColor.copy(alpha = 0.25f),
                    )
                }
            }

            val lyricsBodyModifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 64.dp)

            if (style == PlayerThemeStyle.GLASSMORPHISM_FROST) {
                Surface(
                    modifier = lyricsBodyModifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                ) {
                    LyricsViewportBody(
                        parsedLyrics = parsedLyrics,
                        currentPositionProvider = { smoothPosState.value },
                        listState = listState,
                        textColor = textColor,
                        fontFamily = fontFamily,
                        blendMode = blendMode,
                        lyricsAlignment = lyricsAlignment,
                        paragraphMode = lyricsParagraphMode,
                        lookupRunning = lookupRunning,
                        onSeek = onSeek,
                        onFindLyrics = onFindLyrics,
                        onEdit = onEdit,
                    )
                }
            } else {
                LyricsViewportBody(
                    parsedLyrics = parsedLyrics,
                    currentPositionProvider = { smoothPosState.value },
                    listState = listState,
                    textColor = textColor,
                    fontFamily = fontFamily,
                    blendMode = blendMode,
                    lyricsAlignment = lyricsAlignment,
                    paragraphMode = lyricsParagraphMode,
                    lookupRunning = lookupRunning,
                    onSeek = onSeek,
                    onFindLyrics = onFindLyrics,
                    onEdit = onEdit,
                    modifier = lyricsBodyModifier,
                )
            }
        }

        // ---- Floating mini-controls (bottom-right) ----
        FloatingLyricsControls(
            isPlaying = isPlaying,
            lookupRunning = lookupRunning,
            onTogglePlay = onTogglePlay,
            onFindLyrics = onFindLyrics,
            onEdit = onEdit,
            onDismiss = onDismiss,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 16.dp),
        )
        AnimatedVisibility(
            visible = userNavigatedLyrics.value && parsedLyrics.lines.isNotEmpty(),
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 16.dp, end = 12.dp, bottom = 16.dp),
        ) {
        FilledTonalButton(
            onClick = {
                val currentPosition = smoothPosState.value
                val currentLineIndex = visibleLyricIndexAt(lyricDisplayTimeline(parsedLyrics), currentPosition)
                    .coerceAtLeast(0)
                lyricsScrollScope.launch {
                    listState.animateScrollToItem(currentLineIndex)
                    userNavigatedLyrics.value = false
                }
            },
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .graphicsLayer { clip = true; shape = RoundedCornerShape(50.dp) },
            shape = RoundedCornerShape(50.dp),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
            ),
        ) {
            Text("Sincronizar letra actual", maxLines = 1)
        }
        }
    }
}

@Composable
private fun LyricsViewportBody(
    parsedLyrics: com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics,
    currentPositionProvider: () -> Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    textColor: Color,
    fontFamily: FontFamily,
    blendMode: BlendMode,
    lyricsAlignment: String,
    lookupRunning: Boolean,
    onSeek: (Long) -> Unit,
    onFindLyrics: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    useBlurEffect: Boolean = LocalLyricsBlur.current && !LocalPerformanceMode.current,
    paragraphMode: Boolean = false,
) {
    if (parsedLyrics.lines.isEmpty()) {
        EmptyLyricsPlaceholder(
            textColor = textColor,
            lookupRunning = lookupRunning,
            onFindLyrics = onFindLyrics,
            onEdit = onEdit,
            modifier = modifier,
        )
    } else {
        AccompanistKaraokeLyricsView(
            lyrics = parsedLyrics,
            currentPositionMs = currentPositionProvider,
            onSeekMs = onSeek,
            listState = listState,
            textColor = textColor,
            normalLineTextStyle = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 28.sp,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                textMotion = TextMotion.Static,
            ),
            accompanimentLineTextStyle = MaterialTheme.typography.titleLarge.copy(
                fontSize = 19.sp,
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                textMotion = TextMotion.Static,
            ),
            blendMode = blendMode,
            textAlign = lyricsTextAlign(lyricsAlignment),
            useBlurEffect = useBlurEffect,
            paragraphMode = paragraphMode,
            offset = 32.dp,
            modifier = modifier,
        )
    }
}

@Composable
private fun FloatingLyricsControls(
    isPlaying: Boolean,
    lookupRunning: Boolean,
    onTogglePlay: () -> Unit,
    onFindLyrics: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(50),
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onFindLyrics, enabled = !lookupRunning, modifier = Modifier.size(40.dp)) {
                if (lookupRunning) {
                    BeatlydLoadingIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ManageSearch,
                        contentDescription = "Buscar letra en línea",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Editar letras",
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Cerrar letras",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyLyricsPlaceholder(
    textColor: Color,
    lookupRunning: Boolean,
    onFindLyrics: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.FormatQuote,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "Sin letras para esta pista",
                color = textColor.copy(alpha = 0.72f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onFindLyrics, enabled = !lookupRunning) {
                    Text(if (lookupRunning) "Buscando…" else "Buscar en línea")
                }
                OutlinedButton(onClick = onEdit) {
                    Text("Editar", color = textColor)
                }
            }
        }
    }
}

private fun DrawScope.drawCassetteProgressBar(
    progress: Float,
    segmentCount: Int,
    activeColor: Color,
    inactiveColor: Color,
) {
    val segmentWidth = size.width / segmentCount
    val gap = (segmentWidth * 0.18f).coerceAtLeast(1.5f)
    val filled = (segmentCount * progress).toInt()
    for (index in 0 until segmentCount) {
        val x = index * segmentWidth
        val color = if (index < filled) activeColor else inactiveColor
        drawRect(
            color = color,
            topLeft = Offset(x + gap / 2f, 0f),
            size = Size(segmentWidth - gap, size.height),
        )
    }
}
