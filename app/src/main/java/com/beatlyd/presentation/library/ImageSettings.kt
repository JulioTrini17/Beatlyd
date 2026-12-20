package com.beatlyd.presentation.library

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun ImageSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("beatlyd_images", Context.MODE_PRIVATE) }
    var complete by remember { mutableStateOf(prefs.getBoolean("auto_complete_tags", true)) }
    var cache by remember { mutableStateOf(prefs.getBoolean("cache", true)) }
    var cover by remember { mutableStateOf(prefs.getBoolean("auto_cover", false)) }
    var policy by remember { mutableStateOf(prefs.getString("metadata_policy", "Nunca") ?: "Nunca") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Completar etiquetas automáticamente")
            Switch(complete, { complete = it; prefs.edit().putBoolean("auto_complete_tags", it).apply() })
        }
        Text("Busca coincidencias en Deezer y MusicBrainz por Wi-Fi. Escribe solo campos vacíos cuando el archivo permite cambios.", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Caché de imágenes")
            Switch(cache, { cache = it; prefs.edit().putBoolean("cache", it).apply() })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Buscar portada al faltar")
            Switch(cover, { cover = it; prefs.edit().putBoolean("auto_cover", it).apply() })
        }
        Text("Descarga automática de metadatos", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (option in listOf("Siempre", "Wi-Fi", "Nunca")) FilterChip(
                selected = policy == option, onClick = { policy = option; prefs.edit().putString("metadata_policy", option).apply() },
                label = { Text(option) })
        }
        Text("YouTube Music", style = MaterialTheme.typography.titleMedium)
        Text("Deezer sigue siendo la fuente principal. YouTube aparece al buscar fotos manualmente.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SystemPlaybackSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("player_settings", Context.MODE_PRIVATE) }
    var favorite by remember { mutableStateOf(prefs.getBoolean("system_favorite", true)) }
    var repeat by remember { mutableStateOf(prefs.getBoolean("system_repeat", true)) }
    var artwork by remember { mutableStateOf(prefs.getString("system_artwork", "cover") ?: "cover") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Carátula del sistema", style = MaterialTheme.typography.titleMedium)
        for ((value, label) in listOf("cover" to "Original", "blur" to "Desenfocada", "hidden" to "Oculta")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label)
                RadioButton(selected = artwork == value, onClick = {
                    artwork = value
                    prefs.edit().putString("system_artwork", value).apply()
                })
            }
        }
        Text("La carátula se actualiza al cambiar de pista. Android decide la presentación de la pantalla bloqueada.", style = MaterialTheme.typography.bodySmall)
        Text("Controles del sistema", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mostrar Me gusta")
            Switch(favorite, { favorite = it; prefs.edit().putBoolean("system_favorite", it).apply() })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mostrar repetición")
            Switch(repeat, { repeat = it; prefs.edit().putBoolean("system_repeat", it).apply() })
        }
        Text("Android decide la disposición final en la pantalla de bloqueo y las notificaciones.", style = MaterialTheme.typography.bodySmall)
    }
}
