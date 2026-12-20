package com.beatlyd.presentation.library

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal val LocalArtworkSwipeModifier = compositionLocalOf<Modifier> { Modifier }

@Composable
internal fun SkipGestureButton(
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).combinedClickable(
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick,
        ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// ---------------------------------------------------------------------------
// Animated artwork background (Media3 video with Bitmap crossfade fallback)
// ---------------------------------------------------------------------------

/**
 * Full-bleed animated artwork: plays the Apple-Music community motion video in a
 * silent loop (RESIZE_MODE_ZOOM) and crossfades to the static cover when the
 * track has no video. ExoPlayer is paused on lifecycle ON_PAUSE and released
 * on dispose to avoid battery drain and leaks.
 */
@Composable
fun AnimatedArtworkBackground(
    artist: String,
    album: String,
    fallbackSourceUri: String?,
    fallbackArtworkUri: String?,
    modifier: Modifier = Modifier,
    allowVideo: Boolean = true,
    onVideoAvailabilityChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var videoUrl by remember(artist, album, allowVideo) {
        mutableStateOf(if (allowVideo) AppleMotionArtworkClient.findCached(context, artist, album) else null)
    }
    LaunchedEffect(artist, album, allowVideo) {
        videoUrl = if (allowVideo) AppleMotionArtworkClient.lookup(context, artist, album) else null
    }
    // Notify caller whenever availability changes so it can show/hide the cover.
    LaunchedEffect(videoUrl) {
        onVideoAvailabilityChanged(!videoUrl.isNullOrBlank())
    }
    Crossfade(
        targetState = videoUrl,
        animationSpec = tween(600),
        modifier = modifier,
        label = "artworkCrossfade",
    ) { url ->
        if (url.isNullOrBlank()) {
            Box(Modifier.fillMaxSize().background(Color(0xFF101116))) {
                SongArtwork(
                    audioUri = fallbackSourceUri,
                    albumArtworkUri = fallbackArtworkUri,
                    modifier = Modifier.fillMaxSize().blur(6.dp),
                    thumbnailPx = 256,
                    blurredBackground = true,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = .25f), Color.Black.copy(alpha = .55f)),
                        ),
                    ),
                )
            }
        } else {
            CanvasLoopVideoSurface(url = url, modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Interactive album artwork supporting smooth tap-to-enlarge / tap-to-minimize animations AND a
 * smooth scale-down animation when paused (returning smoothly to either normal or enlarged scale
 * upon resuming playback). Uses gesture-safe `.clickable` so parent vertical dismiss drags and
 * horizontal skip gestures never conflict.
 */
@Composable
fun InteractivePlayerArtwork(
    sourceUri: String?,
    artworkUri: String?,
    isPlaying: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    normalSize: Dp,
    expandedSize: Dp,
    modifier: Modifier = Modifier,
    cornerRadiusNormal: Dp = 20.dp,
    cornerRadiusExpanded: Dp = 28.dp,
    circular: Boolean = false,
    shadowElevationNormal: Dp = 12.dp,
    shadowElevationExpanded: Dp = 24.dp,
    thumbnailPx: Int = 768,
    customContent: (@Composable () -> Unit)? = null,
) {
    val targetSide by animateDpAsState(
        targetValue = if (expanded) expandedSize else normalSize,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
        label = "artworkSide",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) cornerRadiusExpanded else cornerRadiusNormal,
        animationSpec = tween(260),
        label = "artworkCornerRadius",
    )
    val shape = if (circular) CircleShape else RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .then(LocalArtworkSwipeModifier.current)
            .size(targetSide)
            .aspectRatio(1f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggleExpand,
            ),
    ) {
        if (customContent != null) {
            customContent()
        } else {
            SongArtwork(
                audioUri = sourceUri,
                albumArtworkUri = artworkUri,
                modifier = Modifier.fillMaxSize(),
                thumbnailPx = thumbnailPx,
            )
        }
    }
}

/**
 * Standardized technical song data badge shown across all player layouts when
 * Settings -> Reproducción -> "Mostrar datos de la canción" is active.
 */
@Composable
fun SongTechnicalDataBadge(
    label: String,
    visible: Boolean,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    if (!visible || label.isBlank()) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(0.75.dp, textColor.copy(alpha = 0.16f)),
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Glow modifier
// ---------------------------------------------------------------------------

/**
 * Soft outer glow drawn behind the content. Implemented with drawBehind plus a
 * framework BlurMaskFilter, which stays hardware accelerated on modern devices
 * and is silently ignored (no crash) where unsupported.
 */
fun Modifier.glow(
    glowColor: Color,
    cornerRadius: Dp = 24.dp,
    glowRadius: Dp = 18.dp,
    alpha: Float = 0.55f,
): Modifier = this.drawBehind {
    val frameworkPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        setARGB(
            (alpha * 255).toInt().coerceIn(0, 255),
            (glowColor.red * 255).toInt().coerceIn(0, 255),
            (glowColor.green * 255).toInt().coerceIn(0, 255),
            (glowColor.blue * 255).toInt().coerceIn(0, 255),
        )
        maskFilter = android.graphics.BlurMaskFilter(
            glowRadius.toPx(),
            android.graphics.BlurMaskFilter.Blur.NORMAL,
        )
    }
    val radius = cornerRadius.toPx()
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawRoundRect(
            0f,
            0f,
            size.width,
            size.height,
            radius,
            radius,
            frameworkPaint,
        )
    }
}

// ---------------------------------------------------------------------------
// Aurora liquid background (AGSL on 33+, Canvas fallback below)
// ---------------------------------------------------------------------------

private val AGSL_AURORA = """
uniform float2 resolution;
uniform float time;
uniform half3 colorA;
uniform half3 colorB;
uniform half3 colorC;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float x = uv.x;
    float y = uv.y;
    float w1 = 0.45 + 0.18 * sin(x * 4.0 + time * 0.7) + 0.08 * sin(time * 0.35 + x * 9.0);
    float w2 = 0.62 + 0.15 * sin(x * 6.0 - time * 0.5 + 1.7);
    float d1 = smoothstep(0.16, 0.0, abs(y - w1));
    float d2 = smoothstep(0.22, 0.0, abs(y - w2));
    half3 base = mix(colorC, colorA, clamp(d1, 0.0, 1.0));
    base = mix(base, colorB, clamp(d2 * 0.5, 0.0, 1.0));
    float vignette = smoothstep(1.25, 0.35, length(uv - float2(0.5, 0.45)));
    base *= 0.72 + 0.45 * vignette;
    return half4(base, 1.0);
}
""".trim()

/**
 * Continuously animated aurora background. On Android 13+ (API 33) it runs an
 * AGSL RuntimeShader; older devices get an animated multi-radial-gradient
 * Canvas blurred with Modifier.blur().
 */
@Composable
fun AuroraLiquidBackground(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    speed: Float = 0.9f,
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraTime",
    )
    val accent = colors.getOrElse(0) { Color(0xFF6257E8) }
    val secondary = colors.getOrElse(1) { accent }
    val dark = colors.getOrElse(2) { Color(0xFF101116) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { android.graphics.RuntimeShader(AGSL_AURORA) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("time", time * 30f * speed)
            shader.setFloatUniform("colorA", accent.red, accent.green, accent.blue)
            shader.setFloatUniform("colorB", secondary.red, secondary.green, secondary.blue)
            shader.setFloatUniform("colorC", dark.red, dark.green, dark.blue)
            drawRect(brush = ShaderBrush(shader))
        }
    } else {
        // Fallback: drifting radial blobs, blurred.
        Canvas(modifier = modifier.blur(42.dp)) {
            val t = time * 6.28f * speed
            val w = size.width
            val h = size.height
            fun blob(cx: Float, cy: Float, radius: Float, color: Color) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
            blob(
                w * (0.30f + 0.12f * sin(t)),
                h * (0.35f + 0.10f * sin(t * 1.4f)),
                max(w, h) * 0.55f,
                accent,
            )
            blob(
                w * (0.72f + 0.10f * sin(t * 0.8f + 2f)),
                h * (0.60f + 0.12f * sin(t * 0.6f + 1f)),
                max(w, h) * 0.50f,
                secondary,
            )
            blob(
                w * 0.5f,
                h * (0.5f + 0.08f * sin(t * 0.5f + 3f)),
                max(w, h) * 0.7f,
                dark,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared drag-safe progress plumbing
// ---------------------------------------------------------------------------

private class DragSafeProgressState(positionMs: Long) {
    var isDragging by mutableStateOf(false)
    var dragPosition by mutableLongStateOf(positionMs)
    var renderedPosition by mutableLongStateOf(positionMs)
}

/**
 * Drives smooth interpolation only while playing and NOT dragging, so the bar
 * never trembles or jumps backwards while the user holds it. Seeks exclusively
 * from onDragEnd / tap.
 */
@Composable
private fun rememberInterpolatedPosition(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    drag: DragSafeProgressState,
): Long {
    LaunchedEffect(positionMs, isPlaying, durationMs) {
        if (!isPlaying || drag.isDragging) {
            drag.renderedPosition = positionMs.coerceIn(0L, durationMs)
            return@LaunchedEffect
        }
        val anchorNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            drag.renderedPosition = (positionMs + (frameNanos - anchorNanos) / 1_000_000L).coerceIn(0L, durationMs)
        }
    }
    return if (drag.isDragging) drag.dragPosition else drag.renderedPosition
}

// ---------------------------------------------------------------------------
// WavyProgressSlider
// ---------------------------------------------------------------------------

/**
 * Progress slider whose played segment is an animated sine wave (only while
 * [isPlaying]) and whose remaining segment is a straight line. Drag-safe:
 * internal isDragging + dragPosition, onSeek on release only.
 */
@Composable
fun WavyProgressSlider(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    accent: Color,
    track: Color,
    modifier: Modifier = Modifier,
    showTimes: Boolean = true,
    glowThumb: Color? = null,
    trackThickness: Dp = 3.dp,
    draggingThickness: Dp = 5.dp,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val drag = remember { DragSafeProgressState(positionMs) }
    var showTotalDuration by remember(durationMs) { mutableStateOf(false) }
    val displayMs = rememberInterpolatedPosition(positionMs, duration, isPlaying, drag)
    val progress = (displayMs.toFloat() / duration).coerceIn(0f, 1f)
    val waveTransition = rememberInfiniteTransition(label = "wavyWave")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_800, easing = LinearEasing), RepeatMode.Restart),
        label = "wavyPhase",
    )
    val waveAmp = if (isPlaying) 4.dp else 0.dp

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .pointerInput(duration) {
                    detectTapGestures { tap ->
                        val target = (duration * (tap.x / size.width).coerceIn(0f, 1f)).toLong()
                        drag.dragPosition = target
                        onSeek(target)
                    }
                }
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag.isDragging = true },
                        onDragEnd = { drag.isDragging = false; onSeek(drag.dragPosition) },
                        onDragCancel = { drag.isDragging = false },
                    ) { change, _ ->
                        drag.dragPosition = (duration * (change.position.x / size.width).coerceIn(0f, 1f)).toLong()
                        change.consume()
                    }
                },
        ) {
            val centerY = size.height / 2f
            val barHeight = (if (drag.isDragging) draggingThickness else trackThickness).toPx()
            val endX = size.width * progress

            // Remaining (straight)
            drawLine(
                color = track,
                start = Offset(endX, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = barHeight,
                cap = StrokeCap.Round,
            )

            // Played (wavy path)
            val playedPath = Path().apply {
                val samples = max(8, (endX / 3.dp.toPx()).toInt().coerceAtMost(360)
                    .coerceAtLeast(8))
                for (index in 0..samples) {
                    val x = endX * index / samples
                    val envelope = (index.toFloat() / samples).coerceIn(0.15f, 1f)
                    val y = centerY + sin(index * 0.42f + phase) * waveAmp.toPx() * envelope
                    if (index == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                playedPath,
                color = accent,
                style = Stroke(width = barHeight, cap = StrokeCap.Round),
            )

            // Thumb while dragging
            if (drag.isDragging) {
                drawCircle(color = accent, radius = 7.dp.toPx(), center = Offset(endX, centerY))
                if (glowThumb != null) {
                    drawCircle(color = glowThumb.copy(alpha = 0.35f), radius = 13.dp.toPx(), center = Offset(endX, centerY))
                }
            }
        }
        if (showTimes) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    formatProgress(displayMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = track,
                )
                Text(
                    if (showTotalDuration) formatProgress(durationMs) else "-" + formatProgress((duration - displayMs).coerceAtLeast(0L)),
                    style = MaterialTheme.typography.labelSmall,
                    color = track,
                    modifier = Modifier.clickable { showTotalDuration = !showTotalDuration },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// MinimalScrubber
// ---------------------------------------------------------------------------

/**
 * Apple-style ultra-minimal scrubber: a 4.dp line with no thumb at rest that
 * grows on drag. Shows elapsed time, a central offline-quality label and
 * negative remaining time.
 */
@Composable
fun MinimalScrubber(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    qualityLabel: String,
    onSeek: (Long) -> Unit,
    accent: Color,
    track: Color,
    modifier: Modifier = Modifier,
    labelColor: Color = Color.White.copy(alpha = 0.62f),
    showQualityLabel: Boolean = true,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val drag = remember { DragSafeProgressState(positionMs) }
    var showTotalDuration by remember(durationMs) { mutableStateOf(false) }
    val displayMs = rememberInterpolatedPosition(positionMs, duration, isPlaying, drag)
    val progress = (displayMs.toFloat() / duration).coerceIn(0f, 1f)

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(duration) {
                    detectTapGestures { tap ->
                        val target = (duration * (tap.x / size.width).coerceIn(0f, 1f)).toLong()
                        drag.dragPosition = target
                        onSeek(target)
                    }
                }
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag.isDragging = true },
                        onDragEnd = { drag.isDragging = false; onSeek(drag.dragPosition) },
                        onDragCancel = { drag.isDragging = false },
                    ) { change, _ ->
                        drag.dragPosition = (duration * (change.position.x / size.width).coerceIn(0f, 1f)).toLong()
                        change.consume()
                    }
                },
        ) {
            val centerY = size.height / 2f
            val barHeight = (if (drag.isDragging) 8.dp else 4.dp).toPx()
            drawLine(track, Offset(0f, centerY), Offset(size.width, centerY), barHeight, cap = StrokeCap.Round)
            drawLine(accent, Offset(0f, centerY), Offset(size.width * progress, centerY), barHeight, cap = StrokeCap.Round)
            if (drag.isDragging) {
                drawCircle(accent, radius = 6.dp.toPx(), center = Offset(size.width * progress, centerY))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatProgress(displayMs), style = MaterialTheme.typography.labelSmall, color = labelColor)
            if (showQualityLabel && qualityLabel.isNotBlank()) {
                Text(qualityLabel, style = MaterialTheme.typography.labelSmall, color = labelColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (showTotalDuration) formatProgress(durationMs) else "-" + formatProgress((duration - displayMs).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier.clickable { showTotalDuration = !showTotalDuration },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// System volume slider
// ---------------------------------------------------------------------------

@Composable
fun SystemVolumeSlider(
    accent: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    // Reactive: physical volume buttons animate the slider via VOLUME_CHANGED_ACTION.
    val volume by rememberSystemVolume(AudioManager.STREAM_MUSIC)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            Icons.AutoMirrored.Outlined.VolumeDown,
            contentDescription = "Bajar volumen",
            tint = accent,
            modifier = Modifier
                .clickable {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (volume - 1).coerceAtLeast(0), 0)
                }
                .padding(5.dp),
        )
        Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().height(32.dp)) {
                val centerY = size.height / 2f
                val endX = size.width * (volume.toFloat() / maxVolume).coerceIn(0f, 1f)
                drawLine(contentColor.copy(alpha = .25f), Offset(0f, centerY), Offset(size.width, centerY), 2.dp.toPx(), StrokeCap.Round)
                if (endX > 0f) drawLine(accent, Offset(0f, centerY), Offset(endX, centerY), 2.dp.toPx(), StrokeCap.Round)
            }
            Slider(
                value = volume.toFloat(),
                onValueChange = { value ->
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value.roundToInt().coerceIn(0, maxVolume), 0)
                },
                valueRange = 0f..maxVolume.toFloat(),
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = "Subir volumen",
            tint = accent,
            modifier = Modifier
                .clickable {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (volume + 1).coerceAtMost(maxVolume), 0)
                }
                .padding(5.dp),
        )
    }
}

private fun formatProgress(positionMs: Long): String {
    val total = (positionMs.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
