package com.beatlyd.presentation.library

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.asExecutor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.beatlyd.playback.BeatlydCastOptionsProvider
import com.beatlyd.playback.PlaybackUiState
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastState

data class CastConnection(val connected: Boolean, val deviceName: String?)

@Composable
fun rememberCastConnection(): CastConnection {
    val context = LocalContext.current
    var connection by remember { mutableStateOf(CastConnection(false, null)) }
    DisposableEffect(context) {
        var disposed = false
        var manager: com.google.android.gms.cast.framework.SessionManager? = null
        fun update(session: com.google.android.gms.cast.framework.CastSession?) {
            if (!disposed) connection = if (session?.isConnected == true)
                CastConnection(true, session.castDevice?.friendlyName) else CastConnection(false, null)
        }
        val listener = object : com.google.android.gms.cast.framework.SessionManagerListener<com.google.android.gms.cast.framework.CastSession> {
            override fun onSessionStarting(session: com.google.android.gms.cast.framework.CastSession) = Unit
            override fun onSessionStarted(session: com.google.android.gms.cast.framework.CastSession, sessionId: String) = update(session)
            override fun onSessionStartFailed(session: com.google.android.gms.cast.framework.CastSession, error: Int) = update(null)
            override fun onSessionEnding(session: com.google.android.gms.cast.framework.CastSession) = Unit
            override fun onSessionEnded(session: com.google.android.gms.cast.framework.CastSession, error: Int) = update(null)
            override fun onSessionResuming(session: com.google.android.gms.cast.framework.CastSession, sessionId: String) = Unit
            override fun onSessionResumed(session: com.google.android.gms.cast.framework.CastSession, wasSuspended: Boolean) = update(session)
            override fun onSessionResumeFailed(session: com.google.android.gms.cast.framework.CastSession, error: Int) = update(null)
            override fun onSessionSuspended(session: com.google.android.gms.cast.framework.CastSession, reason: Int) = update(null)
        }
        runCatching {
            CastContext.getSharedInstance(context.applicationContext, kotlinx.coroutines.Dispatchers.IO.asExecutor())
                .addOnSuccessListener(androidx.core.content.ContextCompat.getMainExecutor(context)) { cast ->
                    if (!disposed) {
                        runCatching {
                            manager = cast.sessionManager
                            manager?.addSessionManagerListener(listener, com.google.android.gms.cast.framework.CastSession::class.java)
                            update(manager?.currentCastSession)
                        }.onFailure { update(null) }
                    }
                }
        }
        onDispose {
            disposed = true
            runCatching { manager?.removeSessionManagerListener(listener, com.google.android.gms.cast.framework.CastSession::class.java) }
        }
    }
    return connection
}

private data class CastDevice(val id: String, val name: String, val description: String?)

@Composable
private fun CastDevicePicker() {
    val context = LocalContext.current
    val castRouteSelector = remember(context) {
        MediaRouteSelector.Builder()
            .addControlCategory(CastMediaControlIntent.categoryForCast(
                BeatlydCastOptionsProvider.receiverApplicationId(context)))
            .build()
    }
    var devices by remember { mutableStateOf(emptyList<CastDevice>()) }
    var connecting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    val connection = rememberCastConnection()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(connection.connected) {
        if (connection.connected) { connecting = null; error = false }
    }
    var searched by remember { mutableStateOf(false) }
    var scanAttempt by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(scanAttempt) {
        searched = false
        kotlinx.coroutines.delay(8_000)
        searched = true
    }
    val router = remember(context) { MediaRouter.getInstance(context.applicationContext) }
    DisposableEffect(router, scanAttempt) {
        fun refresh() {
            devices = router.routes.filter { !it.isDefault && it.isEnabled && it.matchesSelector(castRouteSelector) }
                .map { CastDevice(it.id, it.name.toString(), it.description?.toString()) }
        }
        val callback = object : MediaRouter.Callback() {
            override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo) {
                refresh()
            }
        }
        refresh()
        runCatching { router.addCallback(castRouteSelector, callback, MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN) }
        onDispose { runCatching { router.removeCallback(callback) } }
    }
    androidx.compose.runtime.LaunchedEffect(connecting) {
        if (connecting != null) {
            kotlinx.coroutines.delay(120_000)
            connecting = null
            error = true
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dispositivos disponibles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (devices.isEmpty() && searched) {
            Text("No se encontraron dispositivos. Comprueba que el teléfono y el televisor estén en la misma red.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton(onClick = { scanAttempt++ }) { Text("Buscar de nuevo") }
        } else if (devices.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BeatlydLoadingIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Buscando dispositivos en tu red…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        devices.forEach { device ->
            Surface(
                onClick = {
                    error = false
                    connecting = device.id
                    scope.launch {
                        val ready = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.beatlyd.playback.LocalCastStreamServer.prepare(context.applicationContext)
                        }
                        if (connecting != device.id) return@launch
                        val route = router.routes.firstOrNull { it.id == device.id && it.isEnabled }
                        if (!ready || route == null || runCatching { router.selectRoute(route) }.isFailure) {
                            connecting = null
                            error = true
                        }
                    }
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Outlined.Cast, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.titleSmall)
                        Text(device.description ?: "Google Cast", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (connecting == device.id) BeatlydLoadingIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        }
        if (error) Text("No se pudo preparar el audio o confirmar la conexión. Inténtalo de nuevo.",
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

private fun stopCasting(context: Context) {
    runCatching<Unit> {
        androidx.media3.cast.Cast.getSingletonInstance(context).endCurrentSession(true)
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastControlSheet(
    state: PlaybackUiState,
    artworkUri: String?,
    onDismiss: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connection = rememberCastConnection()
    val castMessage by com.beatlyd.playback.CastPlaybackFeedback.message.collectAsStateWithLifecycle()
    val preparingCast by com.beatlyd.playback.CastPlaybackFeedback.preparing.collectAsStateWithLifecycle()
    val loadingCast by com.beatlyd.playback.CastPlaybackFeedback.loading.collectAsStateWithLifecycle()

    // Cast session volume
    var castVolume by remember { mutableFloatStateOf(1f) }
    DisposableEffect(connection.connected) {
        if (connection.connected) {
            val vol = runCatching {
                androidx.media3.cast.Cast.getSingletonInstance(context).currentCastSession?.volume?.toFloat()
            }.getOrNull()
            if (vol != null) castVolume = vol
        }
        onDispose {}
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        scrimColor = Color.Black.copy(alpha = .52f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (preparingCast != null || loadingCast) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BeatlydLoadingIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(if (preparingCast != null) "Preparando audio para el televisor…" else "Cargando en el televisor…",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            castMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            // Header
            AnimatedContent(
                targetState = connection.connected,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "castHeaderTransition",
            ) { connected ->
                if (!connected) {
                    // Scanning state
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Conectar a un dispositivo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Buscando dispositivos Chromecast en tu red…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Spacer(Modifier.height(10.dp))
                        CastDevicePicker()
                    }
                } else {
                    // Connected state
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.CastConnected,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Transmitiendo en",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    connection.deviceName ?: "Chromecast",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FilledTonalButton(
                                onClick = { stopCasting(context); onDismiss() },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("  Detener", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Centered now-playing details.
            if (state.songId != null) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SongArtwork(state.sourceUri, artworkUri, Modifier.size(112.dp))
                    Text(
                        state.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        state.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Cast volume slider (only when connected)
                if (connection.connected) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = castVolume,
                            onValueChange = { castVolume = it },
                            onValueChangeFinished = {
                                runCatching {
                                    androidx.media3.cast.Cast.getSingletonInstance(context).currentCastSession?.volume = castVolume.toDouble()
                                }
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
