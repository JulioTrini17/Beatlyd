package com.beatlyd.playback

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.beatlyd.presentation.theme.BeatlydTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A separate, floating player for audio opened by another app. It uses its own ExoPlayer and
 * never changes Beatlyd's media session, queue, background player, or notification. */
class ExternalAudioPlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private var title by mutableStateOf("Audio externo")
    private var artist by mutableStateOf("Archivo de audio")
    private var cover by mutableStateOf<Bitmap?>(null)
    private var positionMs by mutableStateOf(0L)
    private var durationMs by mutableStateOf(0L)
    private var playing by mutableStateOf(false)
    private var seekPreview by mutableStateOf<Float?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data
        if (uri == null) {
            finish()
            return
        }
        window.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { gravity = Gravity.CENTER; dimAmount = .68f }
        }
        lifecycleScope.launch {
            val fileMetadata = withContext(Dispatchers.IO) { readMetadata(uri) }
            title = fileMetadata.first
            artist = fileMetadata.second
            cover = fileMetadata.third
        }
        val audioPlayer = ExoPlayer.Builder(this).build()
        player = audioPlayer
        audioPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = audioPlayer.duration.takeIf { it > 0L } ?: 0L
            }
        })
        audioPlayer.setMediaItem(MediaItem.fromUri(uri))
        audioPlayer.prepare()
        audioPlayer.play()
        lifecycleScope.launch {
            while (isActive) {
                positionMs = audioPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = audioPlayer.duration.takeIf { it > 0L } ?: 0L
                delay(250L)
            }
        }
        setContent {
            BeatlydTheme {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(30.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 4.dp,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("REPRODUCIENDO DESDE ARCHIVOS", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { finish() }) { Icon(Icons.Default.Close, contentDescription = "Cerrar reproductor") }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val image = cover
                            if (image != null) {
                                Image(image.asImageBitmap(), contentDescription = "Carátula", modifier = Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)))
                            } else {
                                androidx.compose.foundation.layout.Box(Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                }
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val displayedPosition = seekPreview?.toLong() ?: positionMs
                        Slider(
                            value = displayedPosition.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                            onValueChange = { seekPreview = it },
                            onValueChangeFinished = {
                                seekPreview?.let { player?.seekTo(it.toLong()) }
                                seekPreview = null
                            },
                            valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatClock(displayedPosition), style = MaterialTheme.typography.labelLarge)
                            Text("-${formatClock((durationMs - displayedPosition).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { player?.let { it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L)) } }, modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)) {
                                Icon(Icons.Default.Replay10, contentDescription = "Retroceder 10 segundos", modifier = Modifier.size(28.dp))
                            }
                            FilledIconButton(onClick = { player?.let { if (it.isPlaying) it.pause() else it.play() } }, modifier = Modifier.padding(horizontal = 26.dp).size(78.dp)) {
                                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Pausar" else "Reproducir", modifier = Modifier.size(38.dp))
                            }
                            IconButton(onClick = { player?.let { it.seekTo((it.currentPosition + 10_000L).coerceAtMost(durationMs)) } }, modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)) {
                                Icon(Icons.Default.Forward10, contentDescription = "Adelantar 10 segundos", modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun readMetadata(uri: Uri): Triple<String, String, Bitmap?> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(this, uri)
            val name = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0)?.substringBeforeLast('.') else null }
                ?: "Audio externo"
            val by = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                ?: "Archivo de audio"
            Triple(name, by, retriever.embeddedPicture?.let { bytes -> android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) })
        } catch (_: Exception) {
            Triple(uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Audio externo", "Archivo de audio", null)
        } finally {
            runCatching { retriever.release() }
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        cover?.recycle()
        cover = null
        super.onDestroy()
    }

    private fun formatClock(ms: Long): String {
        val total = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(total / 60L, total % 60L)
    }
}
