package com.beatlyd.backup

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

object BackupSchedule {
    fun schedule(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(JobScheduler::class.java)
        if (!enabled) { scheduler.cancel(7041); return }
        val job = JobInfo.Builder(7041, ComponentName(context, BackupJob::class.java))
            .setPeriodic(24 * 60 * 60 * 1000L).setPersisted(true).build()
        scheduler.schedule(job)
    }
    suspend fun automatic(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("backup_schedule", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return@withContext
        val tree = prefs.getString("tree", null)?.let(Uri::parse) ?: return@withContext
        val interval = when (prefs.getString("frequency", "Diaria")) {
            "Semanal" -> 7L
            "Mensual" -> 30L
            else -> 1L
        } * 86_400_000L
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last", 0) < interval) return@withContext
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val file = DocumentsContract.createDocument(resolver, parent, "application/octet-stream", "Beatlyd-$now.back")
            ?: error("No se pudo crear el archivo")
        resolver.openOutputStream(file)?.use { BeatlydBackup.write(context, it) } ?: error("No se pudo abrir el archivo")
        prefs.edit().putLong("last", now).apply()
    }
}

class BackupJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        job = scope.launch {
            val result = runCatching { BackupSchedule.automatic(applicationContext) }
            jobFinished(params, result.isFailure)
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { job?.cancel(); return true }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

@Composable
fun BackupSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("backup_schedule", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var frequency by remember { mutableStateOf(prefs.getString("frequency", "Diaria") ?: "Diaria") }
    var tree by remember { mutableStateOf(prefs.getString("tree", null)) }
    var pending by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var restored by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            tree = uri.toString()
            prefs.edit().putString("tree", tree).apply()
        } else if (tree == null) {
            enabled = false
            prefs.edit().putBoolean("enabled", false).apply()
            BackupSchedule.schedule(context, false)
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            message = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { BeatlydBackup.write(context, it) } ?: error("No se pudo abrir el archivo")
                    "Copia guardada"
                }.getOrElse { it.message ?: "No se pudo guardar" }
            }
            busy = false
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use(BeatlydBackup::read) ?: error("No se pudo abrir") }
            }.onSuccess { pending = it }.onFailure { message = it.message ?: "Copia no válida" }
            busy = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Copias automáticas", style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                prefs.edit().putBoolean("enabled", it).apply()
                BackupSchedule.schedule(context, it)
                if (it && tree == null) folder.launch(null)
            })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (option in listOf("Diaria", "Semanal", "Mensual")) FilterChip(
                selected = frequency == option, onClick = {
                    frequency = option
                    prefs.edit().putString("frequency", option).apply()
                }, label = { Text(option) })
        }
        OutlinedButton(onClick = { folder.launch(tree?.let(Uri::parse)) }) { Text(if (tree == null) "Elegir carpeta automática" else "Cambiar carpeta automática") }
        Button(onClick = { save.launch("Beatlyd.back") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Crear copia") }
        OutlinedButton(onClick = { open.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Restaurar copia") }
        Text("Incluye listas, ajustes e historial. Las canciones deben existir en la biblioteca del dispositivo.", style = MaterialTheme.typography.bodySmall)
        if (busy) Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            com.beatlyd.presentation.library.BeatlydLoadingIndicator(Modifier.size(34.dp))
        }
    }
    pending?.let { data ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Restaurar copia") },
            text = { Text("Se añadirán listas e historial y se aplicarán los ajustes guardados. Las listas con nombres repetidos se conservarán como copias.") },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancelar") } },
            confirmButton = { TextButton(onClick = {
                pending = null
                scope.launch {
                    busy = true
                    message = withContext(Dispatchers.IO) {
                        runCatching {
                            val result = BeatlydBackup.restore(context, data)
                            withContext(Dispatchers.Main) { restored = true }
                            "Restauradas " + result.playlists + " listas y " + result.sessions + " escuchas. Referencias ausentes: " + result.missing
                        }.getOrElse { it.message ?: "No se pudo restaurar" }
                    }
                    busy = false
                }
            }) { Text("Restaurar") } })
    }
    message?.let { AlertDialog(onDismissRequest = { message = null }, title = { Text("Copia de seguridad") },
        text = { Text(it + if (restored) " Se recargará la interfaz para aplicar los ajustes." else "") }, confirmButton = { TextButton(onClick = {
            message = null
            if (restored) {
                restored = false
                var current: Context = context
                while (current is android.content.ContextWrapper && current !is android.app.Activity) current = current.baseContext
                (current as? android.app.Activity)?.recreate()
            }
        }) { Text("Aceptar") } }) }
}
