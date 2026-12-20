package com.beatlyd.presentation.library

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beatlyd.playback.PlaybackEqualizer
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PlaybackEqualizer.PREFS, Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    val bands = remember { mutableStateListOf<Float>().apply { addAll(PlaybackEqualizer.FREQUENCIES.indices.map { prefs.getFloat("band_$it", 0f) }) } }
    fun saveBands() {
        prefs.edit().apply { bands.forEachIndexed { i, value -> putFloat("band_$i", value) } }.apply()
    }
    val presets = listOf(
        "Plano" to List(10) { 0f },
        "Acústico" to listOf(4f, 3f, 2f, 1f, 2f, 2f, 3f, 3f, 2f, 1f),
        "Graves" to listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Voz" to listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 2f, 0f, -1f),
        "Brillo" to listOf(0f, 0f, 0f, 0f, 1f, 2f, 3f, 4f, 4f, 3f),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
            Spacer(Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = { enabled = it; prefs.edit().putBoolean("enabled", it).apply() })
        }
        Text("Ecualizador", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text("10 bandas · ±12 dB", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        val accent = MaterialTheme.colorScheme.primary
        val track = MaterialTheme.colorScheme.outlineVariant
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Column(Modifier.height(210.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        listOf("+12", "0", "−12").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
                    }
                    bands.forEachIndexed { i, value ->
                        Column(Modifier.width(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(210.dp).pointerInput(i, enabled) {
                                if (enabled) detectVerticalDragGestures(onDragEnd = { saveBands() }, onDragCancel = { saveBands() }) { change, _ ->
                                    bands[i] = (12f - 24f * (change.position.y / size.height).coerceIn(0f, 1f)).roundToInt().toFloat()
                                    change.consume()
                                }
                            }) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val x = size.width / 2
                                    val y = size.height * (12f - value) / 24f
                                    drawLine(track, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx(), StrokeCap.Round)
                                    drawLine(track, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
                                    drawLine(accent, Offset(x, size.height / 2), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
                                    drawCircle(accent, 8.dp.toPx(), Offset(x, y.coerceIn(8.dp.toPx(), size.height - 8.dp.toPx())))
                                }
                            }
                            val hz = PlaybackEqualizer.FREQUENCIES[i].toInt()
                            Text(if (hz >= 1000) "${hz / 1000}k" else "$hz", style = MaterialTheme.typography.labelSmall)
                            Text("${value.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Text("Preajustes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { (name, values) ->
                FilterChip(selected = bands.toList() == values, onClick = {
                    values.forEachIndexed { i, v -> bands[i] = v }
                    saveBands()
                }, label = { Text(name) })
            }
        }
        Text("La curva se adapta a las bandas disponibles del dispositivo durante la reproducción local.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
