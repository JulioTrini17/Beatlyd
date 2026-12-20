package com.beatlyd.presentation.library

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatlyd.domain.model.Song
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ShareCardSheet(
    song: Song,
    artistArtworkUri: String?,
    lyrics: String?,
    onDismiss: () -> Unit,
    onShare: (android.graphics.Bitmap) -> Unit,
    onSave: (android.graphics.Bitmap) -> Unit,
    onVideo: (android.graphics.Bitmap, Long, Long) -> Unit,
    initialPositionMs: Long = 0L,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var content by remember(song.id) { mutableStateOf(ShareCardContent.SONG) }
    var colorIndex by remember(song.id) { mutableIntStateOf(0) }
    var blurred by remember(song.id) { mutableStateOf(true) }
    var aspect by remember(song.id) { mutableStateOf(ShareCardAspect.PHONE) }
    var includeArtistPhoto by remember(song.id) { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }
    val lines = remember(lyrics) { LyricExcerpts.parse(lyrics) }
    var selectedLines by remember(song.id, lyrics) { mutableStateOf(setOf<Int>()) }
    var clipStart by remember(song.id) { mutableStateOf(initialPositionMs.coerceIn(0L, (song.durationMs - 1000).coerceAtLeast(0L)).toFloat()) }
    var lyricAlignment by remember(song.id) { mutableStateOf("CENTER") }
    var customColorHex by remember(song.id) { mutableStateOf("") }
    val selectedText = selectedLines.sorted().mapNotNull { lines.getOrNull(it)?.text }.joinToString("\n")
    val cardLyrics = if (content == ShareCardContent.LYRICS) selectedText else null
    val canGenerate = !generating && (content != ShareCardContent.LYRICS || selectedLines.isNotEmpty())

    val swatches = remember { listOf(Color(0xFF263C75), Color(0xFF762B4C), Color(0xFF805122), Color(0xFF145D58), Color(0xFF3B344D)) }
    val background = customColorHex.trim().removePrefix("#").takeIf { it.length == 6 }?.let { runCatching { Color(android.graphics.Color.parseColor("#$it")) }.getOrNull() } ?: swatches[colorIndex]
    val header = when (content) {
        ShareCardContent.SONG, ShareCardContent.LYRICS -> song.title
        ShareCardContent.ARTIST -> song.artistDisplay
        ShareCardContent.ALBUM -> song.albumTitle?.takeIf(String::isNotBlank) ?: song.title
    }
    val subhead = when (content) {
        ShareCardContent.ARTIST -> "Artista en Beatlyd"
        ShareCardContent.ALBUM -> song.albumArtistDisplay?.takeIf(String::isNotBlank) ?: song.artistDisplay
        else -> song.artistDisplay
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tarjeta para compartir", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().height(if (aspect == ShareCardAspect.SQUARE) 236.dp else 320.dp).clip(RoundedCornerShape(26.dp)).background(background)) {
                if (blurred) SongArtwork(song.contentUri, song.artworkUri, Modifier.fillMaxSize(), blurredBackground = true)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (blurred) .52f else .16f)))
                Column(Modifier.fillMaxSize().padding(19.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BEATLYD", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .82f), letterSpacing = 2.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(if (aspect == ShareCardAspect.SQUARE) 110.dp else 142.dp).clip(RoundedCornerShape(19.dp)))
                        if (includeArtistPhoto && !artistArtworkUri.isNullOrBlank()) SongArtwork(null, artistArtworkUri, Modifier.size(if (aspect == ShareCardAspect.SQUARE) 72.dp else 88.dp).clip(CircleShape))
                    }
                    Text(header, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subhead, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (content == ShareCardContent.LYRICS && selectedText.isNotBlank()) {
                        Text(selectedText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = when (lyricAlignment) { "LEFT" -> TextAlign.Start; "RIGHT" -> TextAlign.End; else -> TextAlign.Center }, color = Color.White.copy(alpha = .96f), maxLines = 5, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Text("Formato", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = aspect == ShareCardAspect.SQUARE, onClick = { aspect = ShareCardAspect.SQUARE }, label = { Text("Cuadrada") })
                FilterChip(selected = aspect == ShareCardAspect.PHONE, onClick = { aspect = ShareCardAspect.PHONE }, label = { Text("Pantalla") })
                if (!artistArtworkUri.isNullOrBlank()) FilterChip(selected = includeArtistPhoto, onClick = { includeArtistPhoto = !includeArtistPhoto }, label = { Text("Foto artista") })
            }
            Text("Contenido", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ShareCardContent.entries.forEach { option ->
                    FilterChip(selected = content == option, onClick = { content = option }, label = { Text(when (option) { ShareCardContent.SONG -> "Canción"; ShareCardContent.LYRICS -> "Letra"; ShareCardContent.ARTIST -> "Artista"; ShareCardContent.ALBUM -> "Álbum" }) })
                }
            }
            if (content == ShareCardContent.LYRICS) {
                Text("Selecciona hasta 5 versos · ${selectedLines.size}/5", style = MaterialTheme.typography.titleSmall)
                if (lines.isEmpty()) Text("No hay letra disponible para esta canción.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.fillMaxWidth().height(170.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    lines.forEachIndexed { index, line ->
                        val selected = index in selectedLines
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                if (selected) selectedLines = selectedLines - index
                                else if (selectedLines.size < 5) {
                                    selectedLines = selectedLines + index
                                    selectedLines.mapNotNull { lines.getOrNull(it)?.startMs }.minOrNull()?.let {
                                        clipStart = it.toFloat().coerceAtMost((song.durationMs - 1000).coerceAtLeast(0L).toFloat())
                                    }
                                }
                            }.padding(12.dp)) {
                            MaterialText(line.text, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Text("Alineación de la letra", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("LEFT" to "Izquierda", "CENTER" to "Centro", "RIGHT" to "Derecha").forEach { (key, label) ->
                        FilterChip(selected = lyricAlignment == key, onClick = { lyricAlignment = key }, label = { Text(label) })
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Fondo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                swatches.forEachIndexed { index, color ->
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(color)
                            .then(if (index == colorIndex) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable { colorIndex = index },
                    )
                }
            }
            androidx.compose.material3.OutlinedTextField(
                value = customColorHex,
                onValueChange = { customColorHex = it.filter { c -> c.isDigit() || c.lowercaseChar() in 'a'..'f' }.take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Color personalizado · HEX") },
                placeholder = { Text("RRGGBB") },
                leadingIcon = { Box(Modifier.size(22.dp).clip(CircleShape).background(background)) },
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = blurred, onClick = { blurred = true }, label = { Text("Portada difuminada") })
                FilterChip(selected = !blurred, onClick = { blurred = false }, label = { Text("Color sólido") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    colorIndex = (colorIndex + 1) % swatches.size
                }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Cambiar color") }
                Button(onClick = {
                    if (generating) return@Button
                    generating = true
                    scope.launch {
                        val bitmap = ShareCardRenderer.render(context, song, cardLyrics, content, background.toArgb(), blurred, aspect, includeArtistPhoto, artistArtworkUri, lyricAlignment)
                        generating = false
                        if (bitmap != null) onSave(bitmap)
                    }
                }, enabled = canGenerate, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    if (generating) BeatlydLoadingIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Guardar PNG")
                }
                Button(onClick = {
                    if (generating) return@Button
                    generating = true
                    scope.launch {
                        val bitmap = ShareCardRenderer.render(context, song, cardLyrics, content, background.toArgb(), blurred, aspect, includeArtistPhoto, artistArtworkUri, lyricAlignment)
                        generating = false
                        if (bitmap != null) onShare(bitmap)
                    }
                }, enabled = canGenerate, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    if (generating) BeatlydLoadingIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Compartir")
                }
            }
            if (content == ShareCardContent.LYRICS) {
                Button(onClick = {
                    generating = true
                    scope.launch {
                        val bitmap = ShareCardRenderer.render(context, song, cardLyrics, content, background.toArgb(), blurred, aspect, includeArtistPhoto, artistArtworkUri, lyricAlignment)
                        generating = false
                        if (bitmap != null) {
                            val start = clipStart.toLong()
                            val lastIndex = selectedLines.maxOrNull() ?: -1
                            val nextTime = lines.drop(lastIndex + 1).firstNotNullOfOrNull { it.startMs }
                            val end = nextTime?.takeIf { it > start } ?: (start + 12_000L)
                            onVideo(bitmap, start, minOf(end - start, 30_000L, song.durationMs - start).coerceAtLeast(1L))
                        }
                    }
                }, enabled = canGenerate && song.durationMs > 1000, modifier = Modifier.fillMaxWidth()) {
                    MaterialText("Crear video con audio")
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}
