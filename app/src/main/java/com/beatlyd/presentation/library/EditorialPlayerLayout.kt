package com.beatlyd.presentation.library

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class EditorialMode { MATERIAL, EDITORIAL, BLUR }

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun EditorialPlayerLayout(
    state: BeatlydNowPlayingUiState, palette: AlbumPalette, actions: NowPlayingActions,
    onToggleLyrics: () -> Unit, mode: EditorialMode, modifier: Modifier = Modifier,
) {
    val audioOutput = rememberAudioOutputDevice()
    var showTotalDuration by remember(state.songId) { mutableStateOf(false) }
    val material = mode == EditorialMode.MATERIAL
    val animatedCoverEnabled = !material && state.showAnimatedArtwork && state.isWifiConnected
    val background by androidx.compose.animation.animateColorAsState(
        lerp(Color.Black, palette.dominantDark, .82f), tween(650), label = "player background")
    val accent by androidx.compose.animation.animateColorAsState(palette.vibrantAccent, tween(650), label = "player accent")
    val ink = if (material) lerp(Color.White, accent, .23f) else lerp(Color.White, palette.onSurfaceContent, .15f)
    val muted = ink.copy(alpha = .72f)
    val panel = lerp(background, accent, .19f)
    val playColor = if (material) accent else lerp(Color.White, accent, .22f)
    val playInk = if (playColor.luminance() > .45f) Color.Black else Color.White
    BoxWithConstraints(modifier.fillMaxSize().background(background)) {
        val landscape = maxWidth > maxHeight
        if (mode == EditorialMode.BLUR) {
            val motion by rememberInfiniteTransition(label = "editorial").animateFloat(
                0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse), label = "drift")
            val driftX = with(androidx.compose.ui.platform.LocalDensity.current) { ((motion - .5f) * 150f).dp.toPx() }
            val driftY = with(androidx.compose.ui.platform.LocalDensity.current) { ((.5f - motion) * 74f).dp.toPx() }
            SongArtwork(state.sourceUri, state.artworkUri,
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.62f; scaleY = 1.62f
                    translationX = driftX
                    translationY = driftY
                }.blur(38.dp), thumbnailPx = 384, blurredBackground = true)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(background.copy(.42f), background.copy(.68f)))))
        } else Box(Modifier.fillMaxSize().background(background))
        val cover: @Composable (Modifier) -> Unit = { m ->
            val coverShape = RoundedCornerShape(if (material) 24.dp else 14.dp)
            if (animatedCoverEnabled) {
                AppleMotionArtwork(
                    artist = state.artist,
                    album = state.album,
                    fallbackSourceUri = state.sourceUri,
                    fallbackArtworkUri = state.artworkUri,
                    modifier = m.aspectRatio(1f).clip(coverShape),
                    showStaticCoverWhenUnavailable = true,
                )
            } else {
                SongArtwork(state.sourceUri, state.artworkUri,
                    m.aspectRatio(1f).clip(coverShape), thumbnailPx = 768)
            }
        }
        val header: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.onBack) { Icon(Icons.Outlined.KeyboardArrowDown, "Colapsar", tint = ink) }
                Spacer(Modifier.weight(1f))
                if (!material) {
                    val outputShape = RoundedCornerShape(18.dp)
                    Row(
                        Modifier.clip(outputShape)
                            .background(ink.copy(alpha = .09f))
                            .clickable(onClick = actions.onOpenCast)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(audioOutput.icon, null, tint = ink, modifier = Modifier.size(18.dp))
                        Text("  ${audioOutput.label}", color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = actions.onOpenCast) { Icon(Icons.Outlined.Cast, "Enviar audio", tint = ink) }
                    IconButton(onClick = actions.onMore) { Icon(Icons.Outlined.MoreVert, "Más opciones", tint = ink) }
                }
            }
        }
        val controls: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (material) 12.dp else 10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(state.title, color = ink, style = if (material) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable { state.albumId?.let(actions.onNavigateToAlbum) ?: actions.onGoAlbum() })
                        Text(state.artist, color = muted, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                            overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable { actions.onGoArtist() })
                    }
                    if (material) IconButton(onClick = actions.onToggleFavorite, modifier = Modifier.size(52.dp).background(panel, CircleShape)) {
                        Icon(if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorito", tint = accent)
                    }
                }
                val fraction = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                Column {
                    Slider(value = fraction, onValueChange = { actions.onSeek((it * state.durationMs).toLong()) },
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = ink.copy(.20f)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(editorialTime(state.positionMs), color = muted, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        Text(
                            if (showTotalDuration) editorialTime(state.durationMs) else "-" + editorialTime((state.durationMs - state.positionMs).coerceAtLeast(0)),
                            color = muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { showTotalDuration = !showTotalDuration },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = if (material) Arrangement.SpaceEvenly else Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(Icons.Outlined.SkipPrevious, if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, Icons.Outlined.SkipNext).forEachIndexed { index, icon ->
                        val click = when (index) { 0 -> actions.onPrevious; 1 -> actions.onToggle; else -> actions.onNext }
                        val center = index == 1
                        val buttonModifier = if (material) Modifier.size(if (center) 82.dp else 54.dp)
                            else Modifier.weight(1f).height(92.dp)
                        Surface(modifier = buttonModifier.combinedClickable(
                            onClick = click,
                            onLongClick = if (index == 0) ({ actions.onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) })
                                else if (index == 2) ({ actions.onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) else null,
                        ),
                            shape = if (material) CircleShape else if (center && !state.isPlaying) RoundedCornerShape(24.dp) else RoundedCornerShape(50),
                            color = if (center) playColor else if (material) lerp(background, accent, .35f) else ink.copy(alpha = .10f),
                            border = null,
                            shadowElevation = if (material) 0.dp else 8.dp) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, when(index) { 0 -> "Anterior"; 1 -> "Reproducir o pausar"; else -> "Siguiente" },
                                    tint = if (center) playInk else ink, modifier = Modifier.size(if (center) 34.dp else 25.dp))
                            }
                        }
                    }
                }
                if (material) {
                    if (state.showVolumeSlider) SystemVolumeSlider(accent = accent, contentColor = ink)
                    Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleLyrics) { Icon(Icons.Outlined.FormatQuote, "Letras", tint = ink) }
                        IconButton(onClick = actions.onToggleShuffle) { Icon(Icons.Outlined.Shuffle, "Aleatorio", tint = if (state.shuffleEnabled) accent else muted) }
                        IconButton(onClick = actions.onOpenSleepTimer) { Icon(Icons.Outlined.Bedtime, "Temporizador", tint = ink) }
                        IconButton(onClick = actions.onCycleRepeat) { Icon(if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, "Bucle", tint = ink) }
                        IconButton(onClick = actions.onMore) { Icon(Icons.Outlined.MoreHoriz, "Más opciones", tint = ink) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().background(ink.copy(alpha = .09f), RoundedCornerShape(22.dp)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SystemVolumeSlider(accent = accent, contentColor = ink) }
                        IconButton(onClick = actions.onToggleShuffle) { Icon(Icons.Outlined.Shuffle, "Aleatorio", tint = if (state.shuffleEnabled) accent else muted) }
                        IconButton(onClick = actions.onCycleRepeat) { Icon(if (state.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, "Bucle", tint = ink) }
                        IconButton(onClick = actions.onToggleFavorite) { Icon(if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorito", tint = ink) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialGlassAction(Icons.Outlined.QueueMusic, "Cola", ink, actions.onOpenQueue)
                        EditorialGlassAction(Icons.Outlined.FormatQuote, "Letras", ink, onToggleLyrics)
                        EditorialGlassAction(Icons.Outlined.Bedtime, "Temporizador", ink, actions.onOpenSleepTimer)
                        EditorialGlassAction(Icons.Outlined.Equalizer, "Ecualizador", ink, actions.onOpenEqualizer)
                        EditorialGlassAction(Icons.Outlined.Share, "Compartir", ink, actions.onShare)
                    }
                }
            }
        }
        if (landscape) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
                header()
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(.46f).fillMaxHeight(), contentAlignment = Alignment.Center) { cover(Modifier.fillMaxHeight(.86f)) }
                    Column(Modifier.weight(.54f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) { controls() }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                header()
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { cover(Modifier.fillMaxWidth(state.coverSizePercent.coerceIn(62, 100) / 100f)) }
                controls()
            }
        }
    }
}

@Composable
private fun EditorialGlassAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, ink: Color, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(18.dp)).background(ink.copy(alpha = .09f)).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp))
            Text(label, color = ink, style = MaterialTheme.typography.labelLarge)
    }
}

private fun editorialTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
