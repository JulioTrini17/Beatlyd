package com.beatlyd.presentation.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimationRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class YtmSheet { NEXT, LYRICS, RELATED }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun YtmPlayerLayout(
    state: BeatlydNowPlayingUiState,
    palette: AlbumPalette,
    actions: NowPlayingActions,
    modifier: Modifier = Modifier,
) {
    var selectedSheet by remember(state.songId) { mutableStateOf<YtmSheet?>(null) }
    var showTotalDuration by remember(state.songId) { mutableStateOf(false) }
    val base by animateColorAsState(palette.dominantDark, tween(700), label = "ytmSurface")
    val accent by animateColorAsState(palette.vibrantAccent, tween(700), label = "ytmAccent")
    val ink = palette.onSurfaceContent
    val muted = ink.copy(alpha = .74f)
    val playingWidth by animateDpAsState(if (state.isPlaying) 116.dp else 86.dp, tween(260), label = "ytmPlayWidth")
    val playingHeight by animateDpAsState(if (state.isPlaying) 78.dp else 86.dp, tween(260), label = "ytmPlayHeight")
    val blurMotion by rememberInfiniteTransition(label = "ytmArtworkDrift").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), AnimationRepeatMode.Reverse),
        label = "ytmDrift",
    )

    BoxWithConstraints(modifier.fillMaxSize().background(base)) {
        SongArtwork(
            state.sourceUri,
            state.artworkUri,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = 1.45f
                scaleY = 1.45f
                translationX = (blurMotion - .5f) * 100f
                translationY = (.5f - blurMotion) * 42f
            }.blur(58.dp),
            thumbnailPx = 256,
            blurredBackground = true,
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(base.copy(.54f), base.copy(.76f), base.copy(.94f)))))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.onBack) { Icon(Icons.Outlined.VerticalAlignBottom, "Cerrar reproductor", tint = ink) }
                Surface(
                    onClick = actions.onOpenCast,
                    modifier = Modifier.weight(1f, fill = false),
                    color = accent.copy(alpha = .22f),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Speaker, null, tint = ink, modifier = Modifier.size(18.dp))
                        Text("  Reproduciendo en este dispositivo", color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = actions.onMore) { Icon(Icons.Outlined.MoreVert, "Más opciones", tint = ink) }
            }

            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false), contentAlignment = Alignment.Center) {
                val artSide = minOf(maxWidth * .84f, maxHeight * .92f, 440.dp)
                SongArtwork(
                    state.sourceUri,
                    state.artworkUri,
                    Modifier.size(artSide).clip(RoundedCornerShape(18.dp)),
                    thumbnailPx = 1024,
                )
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(state.title, color = ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                    Text(state.artist, color = muted, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                }
                IconButton(onClick = actions.onToggleFavorite, modifier = Modifier.size(52.dp).clip(CircleShape).background(accent.copy(alpha = .20f)).border(1.dp, ink.copy(alpha = .18f), CircleShape)) {
                    Icon(if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Me gusta", tint = ink)
                }
            }

            val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
            Column {
                Slider(
                    value = progress,
                    onValueChange = { actions.onSeek((it * state.durationMs).toLong()) },
                    colors = SliderDefaults.colors(thumbColor = ink, activeTrackColor = ink, inactiveTrackColor = ink.copy(alpha = .28f)),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ytmTime(state.positionMs), color = muted, style = MaterialTheme.typography.labelMedium)
                    Text(
                        if (showTotalDuration) ytmTime(state.durationMs) else "-${ytmTime((state.durationMs - state.positionMs).coerceAtLeast(0L))}",
                        color = muted,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.clickable { showTotalDuration = !showTotalDuration },
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                YtmControl(Icons.Outlined.Shuffle, "Aleatorio", accent, ink, active = state.shuffleEnabled, onClick = actions.onToggleShuffle)
                YtmControl(Icons.Outlined.SkipPrevious, "Anterior", accent, ink, onClick = actions.onPrevious, onLongClick = { actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) })
                Surface(
                    onClick = actions.onToggle,
                    modifier = Modifier.width(playingWidth).height(playingHeight),
                    shape = if (state.isPlaying) RoundedCornerShape(50) else RoundedCornerShape(26.dp),
                    color = accent.copy(alpha = .40f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ink.copy(alpha = .16f)),
                    shadowElevation = 8.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (state.isPlaying) "Pausar" else "Reproducir", tint = if (accent.luminance() > .48f) Color.Black else ink, modifier = Modifier.size(36.dp))
                    }
                }
                YtmControl(Icons.Outlined.SkipNext, "Siguiente", accent, ink, onClick = actions.onNext, onLongClick = { actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) })
                YtmControl(if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, "Repetir", accent, ink, active = state.repeatMode != RepeatMode.OFF, onClick = actions.onCycleRepeat)
            }

            Surface(
                color = accent.copy(alpha = .24f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    YtmSheetTab("UP NEXT", selectedSheet == YtmSheet.NEXT) { selectedSheet = YtmSheet.NEXT }
                    YtmSheetTab("LYRICS", false) { selectedSheet = null; actions.onOpenLyrics() }
                    YtmSheetTab("RELATED", selectedSheet == YtmSheet.RELATED) { selectedSheet = YtmSheet.RELATED }
                }
            }
        }
    }

    selectedSheet?.let { sheet ->
        ModalBottomSheet(onDismissRequest = { selectedSheet = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 520.dp).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(when (sheet) { YtmSheet.NEXT -> "A continuación"; YtmSheet.LYRICS -> "Letras"; YtmSheet.RELATED -> "Relacionado" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                when (sheet) {
                    YtmSheet.NEXT -> {
                        if (state.queueSongs.isEmpty()) Text("La cola está vacía.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.queueSongs.take(30).forEach { song -> YtmTrackRow(song, onClick = actions.onOpenQueue) }
                        TextButton(onClick = { selectedSheet = null; actions.onOpenQueue() }) { Icon(Icons.Outlined.QueueMusic, null); Spacer(Modifier.width(8.dp)); Text("Abrir cola de reproducción") }
                    }
                    YtmSheet.LYRICS -> Unit
                    YtmSheet.RELATED -> {
                        Text("Más de ${state.artist}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (state.relatedSongs.isEmpty()) Text("No hay más canciones de este artista en tu biblioteca.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.relatedSongs.forEach { song -> YtmTrackRow(song) { actions.onPlaySong(song); selectedSheet = null } }
                        TextButton(onClick = { selectedSheet = null; state.artists.firstOrNull()?.let { actions.onNavigateToArtist(it.id) } ?: actions.onGoArtist() }) { Text("Ver artista") }
                        if (state.album.isNotBlank()) {
                            Text("Álbum · ${state.album}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { selectedSheet = null; state.albumId?.let(actions.onNavigateToAlbum) ?: actions.onGoAlbum() }) { Text("Abrir álbum") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YtmTrackRow(song: com.beatlyd.domain.model.Song, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), thumbnailPx = 96)
        Column(Modifier.weight(1f)) {
            Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(song.artistDisplay, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Text(ytmTime(song.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun YtmControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    ink: Color,
    active: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (active) accent.copy(alpha = .40f) else ink.copy(alpha = .08f)).combinedClickable(onClick = onClick, onLongClick = onLongClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = ink.copy(alpha = if (active) 1f else .92f), modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun YtmSheetTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 1f else .70f),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        fontSize = 12.sp,
    )
}

private fun ytmTime(millis: Long): String {
    val seconds = millis.coerceAtLeast(0L) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
