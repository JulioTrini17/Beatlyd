package com.beatlyd.presentation.library

import android.graphics.Matrix
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.beatlyd.data.metadata.SpotifyCanvasClient

/**
 * Queries Spotify Canvas via [SpotifyCanvasClient] (Wolframe-spotify-canvas architecture) ONLY when
 * [enabled] is true, and renders the looping video full-bleed (`fillMaxSize()`) on a Compose-safe
 * [TextureView] so gradient scrims, animations, and bottom-sheet transforms composite cleanly.
 *
 * When [enabled] is false, this composable never queries Spotify nor creates a video player, and
 * immediately reports `onCanvasAvailabilityChanged(false)`.
 */
@Composable
fun SpotifyCanvasBackground(
    enabled: Boolean,
    title: String,
    artist: String,
    durationMs: Long,
    isPlaying: Boolean,
    spDcOrToken: String,
    modifier: Modifier = Modifier,
    album: String = "",
    onCanvasAvailabilityChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current

    if (!enabled) {
        LaunchedEffect(Unit) { onCanvasAvailabilityChanged(false) }
        return
    }

    var canvasUrl by remember(enabled, title, artist, album, spDcOrToken) { mutableStateOf<String?>(null) }
    var playbackFailed by remember(canvasUrl) { mutableStateOf(false) }

    LaunchedEffect(enabled, title, artist, album, durationMs, spDcOrToken) {
        if (!enabled) {
            canvasUrl = null
            onCanvasAvailabilityChanged(false)
            return@LaunchedEffect
        }
        // Cache access touches the filesystem; keep it off the Compose/main thread.
        val cached = withContext(Dispatchers.IO) {
            SpotifyCanvasClient.findCached(
                context = context,
                title = title,
                artist = artist,
                album = album,
                spDcOrToken = spDcOrToken,
            )
        }
        canvasUrl = cached
        if (!cached.isNullOrBlank()) onCanvasAvailabilityChanged(true)
        val fetched = try {
            SpotifyCanvasClient.lookupForTrack(
                context = context,
                title = title,
                artist = artist,
                durationMs = durationMs,
                spDcOrToken = spDcOrToken,
                album = album,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("BeatlydCanvas", "Canvas lookup failed for current track", failure)
            null
        }
        canvasUrl = fetched
        playbackFailed = false
        onCanvasAvailabilityChanged(!fetched.isNullOrBlank())
    }

    LaunchedEffect(canvasUrl, playbackFailed) {
        onCanvasAvailabilityChanged(!canvasUrl.isNullOrBlank() && !playbackFailed)
    }

    val activeUrl = canvasUrl
    AnimatedVisibility(
        visible = !activeUrl.isNullOrBlank() && !playbackFailed,
        enter = fadeIn(tween(450)),
        exit = fadeOut(tween(300)),
        modifier = modifier,
    ) {
        if (!activeUrl.isNullOrBlank()) {
            CanvasLoopVideoSurface(
                url = activeUrl,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize(),
                onPlaybackError = {
                    playbackFailed = true
                    onCanvasAvailabilityChanged(false)
                },
            )
        }
    }
}

@Composable
internal fun CanvasLoopVideoSurface(
    url: String,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
    onPlaybackError: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsPlaying = androidx.compose.runtime.rememberUpdatedState(isPlaying)
    val player = remember(url) {
        val trackSelector = DefaultTrackSelector(context)
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setMaxVideoSize(720, 1280)
                .setMaxVideoFrameRate(30)
                .build(),
        )
        ExoPlayer.Builder(context).setTrackSelector(trackSelector).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = isPlaying
            setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            prepare()
        }
    }

    LaunchedEffect(player, isPlaying) {
        if (isPlaying && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            player.playWhenReady = true
            player.play()
        } else {
            player.pause()
        }
    }

    var videoWidth by remember(url) { mutableIntStateOf(0) }
    var videoHeight by remember(url) { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner, player) {
        val playerListener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val swapped = videoSize.unappliedRotationDegrees % 180 != 0
                videoWidth = if (swapped) videoSize.height else videoSize.width
                videoHeight = if (swapped) videoSize.width else videoSize.height
            }

            override fun onPlayerError(error: PlaybackException) {
                onPlaybackError()
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME -> {
                    if (currentIsPlaying.value) {
                        player.playWhenReady = true
                        player.play()
                    } else {
                        player.pause()
                    }
                }
                else -> Unit
            }
        }
        player.addListener(playerListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            player.removeListener(playerListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.setVideoTextureView(null)
            player.release()
        }
    }

    Box(modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    tag = player
                    player.setVideoTextureView(this)
                    addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                        applyCenterCropTransform(view as TextureView, videoWidth, videoHeight)
                    }
                }
            },
            update = { textureView ->
                if (textureView.tag !== player) {
                    textureView.tag = player
                    player.setVideoTextureView(textureView)
                }
                applyCenterCropTransform(textureView, videoWidth, videoHeight)
            },
        )
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
) {
    val viewWidth = textureView.width.toFloat()
    val viewHeight = textureView.height.toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val viewAspect = viewWidth / viewHeight
    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    }

    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    }
    textureView.setTransform(matrix)
}
