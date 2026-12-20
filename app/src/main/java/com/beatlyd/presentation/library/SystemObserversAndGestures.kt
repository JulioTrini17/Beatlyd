package com.beatlyd.presentation.library

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectHorizontalDragGestures

// ─────────────────────────────────────────────────────────────────────────────
// 1. rememberIsWifiConnected
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Returns `true` when the device has an active network that uses Wi-Fi transport.
 *
 * On API 21+ it registers a [ConnectivityManager.NetworkCallback] via
 * [DisposableEffect] and cleans up on leaving composition.  The initial value
 * is derived synchronously from [ConnectivityManager.activeNetwork] so there
 * is no flash of wrong state on first composition.
 */
@Composable
fun rememberIsWifiConnected(): Boolean {
    val context = LocalContext.current
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    // Derive the initial value synchronously to avoid a first-frame flicker.
    val initialValue = remember(connectivityManager) {
        val network = connectivityManager.activeNetwork ?: return@remember false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return@remember false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    var isWifiConnected by remember { mutableStateOf(initialValue) }

    DisposableEffect(connectivityManager) {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = connectivityManager.getNetworkCapabilities(network)
                isWifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onLost(network: Network) {
                // Re-check: another Wi-Fi network may still be active.
                val caps = connectivityManager.getNetworkCapabilities(
                    connectivityManager.activeNetwork ?: return
                )
                isWifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                isWifiConnected = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }

        connectivityManager.registerNetworkCallback(request, callback)

        onDispose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }

    return isWifiConnected
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. rememberSystemVolume
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Observes the system volume for [streamType] (defaults to [AudioManager.STREAM_MUSIC])
 * and returns a smoothly animated [State]<[Int]> that updates when the user
 * presses the physical volume buttons.
 *
 * The underlying raw value is kept in a plain [mutableIntStateOf] that is
 * updated inside a [BroadcastReceiver] registered for
 * `android.media.VOLUME_CHANGED_ACTION`.  The public [State] is an
 * [animateIntAsState] with a 150 ms linear tween so UI elements that reflect
 * the volume level transition without jarring jumps.
 */
@Composable
fun rememberSystemVolume(streamType: Int = AudioManager.STREAM_MUSIC): State<Int> {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    // Raw (non-animated) state updated by the receiver.
    var rawVolume by remember {
        mutableIntStateOf(audioManager.getStreamVolume(streamType))
    }

    DisposableEffect(context, streamType) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == "android.media.VOLUME_CHANGED_ACTION") {
                    val changedStream = intent.getIntExtra(
                        "android.media.EXTRA_VOLUME_STREAM_TYPE", -1
                    )
                    if (changedStream == streamType || changedStream == -1) {
                        rawVolume = audioManager.getStreamVolume(streamType)
                    }
                }
            }
        }

        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        context.registerReceiver(receiver, filter)

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    // Smooth the value over 150 ms so progress bars / icons animate naturally.
    return animateIntAsState(
        targetValue = rawVolume,
        animationSpec = tween(durationMillis = 150),
        label = "systemVolume",
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. Modifier.songSwipeGesture
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Adds a horizontal-swipe gesture to any composable:
 * - Swipe **left** beyond [swipeThresholdDp] → [onNext]
 * - Swipe **right** beyond [swipeThresholdDp] → [onPrevious]
 *
 * While the finger is down the content translates by up to ±48 dp (clamped)
 * to give tactile feedback.  When the finger lifts the offset springs back to
 * zero via [animateFloatAsState].
 *
 * An optional [HapticFeedback] instance may be passed; when provided, a
 * [HapticFeedbackType.LongPress] pulse fires at the moment the threshold is
 * crossed (once per crossing — the accumulator resets immediately).
 */
fun Modifier.songSwipeGesture(
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    hapticFeedback: HapticFeedback? = null,
    swipeThresholdDp: Dp = 60.dp,
): Modifier = composed {
        // Accumulated drag distance (resets after a threshold crossing).
        var dragAccumulator by remember { mutableFloatStateOf(0f) }
        // Raw offset for the visual translation (resets to 0 when finger lifts).
        var rawOffset by remember { mutableFloatStateOf(0f) }
        // Whether the finger is currently down — drives the animation target.
        var isDragging by remember { mutableStateOf(false) }

        // Animated translation: follows rawOffset while dragging, springs to 0 on release.
        val animatedOffset by animateFloatAsState(
            targetValue = if (isDragging) rawOffset else 0f,
            animationSpec = tween(durationMillis = 120),
            label = "swipeOffset",
        )
        val swipeClampPx = with(LocalDensity.current) { 48.dp.toPx() }
        val swipeProgress = (kotlin.math.abs(animatedOffset) / swipeClampPx).coerceIn(0f, 1f)

        this
            .pointerInput(onNext, onPrevious, swipeThresholdDp) {
                val thresholdPx = swipeThresholdDp.toPx()
                val clampPx = 48.dp.toPx()

                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragAccumulator = 0f
                        rawOffset = 0f
                    },
                    onDragEnd = {
                        isDragging = false
                        dragAccumulator = 0f
                        rawOffset = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        dragAccumulator = 0f
                        rawOffset = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        // Clamp visual feedback to ±48 dp.
                        rawOffset = dragAccumulator.coerceIn(-clampPx, clampPx)

                        when {
                            dragAccumulator < -thresholdPx -> {
                                hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNext()
                                dragAccumulator = 0f
                                rawOffset = 0f
                            }

                            dragAccumulator > thresholdPx -> {
                                hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPrevious()
                                dragAccumulator = 0f
                                rawOffset = 0f
                            }
                        }
                    },
                )
            }
            .graphicsLayer {
                translationX = animatedOffset.coerceIn(-48.dp.toPx(), 48.dp.toPx())
                scaleX = 1f - swipeProgress * .055f
                scaleY = 1f - swipeProgress * .055f
                alpha = 1f - swipeProgress * .12f
            }
    }

// The standard Modifier.composed is available in androidx.compose.ui:ui.
// This file uses it directly — no wrapper needed.
