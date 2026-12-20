package com.beatlyd.presentation.library

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album as FilledAlbumIcon
import androidx.compose.material.icons.filled.BarChart as FilledBarChartIcon
import androidx.compose.material.icons.filled.Category as FilledCategoryIcon
import androidx.compose.material.icons.filled.Favorite as FilledFavoriteIcon
import androidx.compose.material.icons.filled.Home as FilledHomeIcon
import androidx.compose.material.icons.filled.LibraryMusic as FilledLibraryMusicIcon
import androidx.compose.material.icons.filled.Person as FilledPersonIcon
import androidx.compose.material.icons.filled.Tune as FilledTuneIcon
import androidx.compose.material.icons.automirrored.filled.QueueMusic as FilledQueueMusicIcon
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.House
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.LibraryAddCheck
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.OpenInNew
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Language
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SuggestionChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.beatlyd.data.local.relation.AlbumSummary
import com.beatlyd.data.local.relation.ArtistSummary
import com.beatlyd.data.local.relation.GenreSummary
import com.beatlyd.domain.model.Song
import com.beatlyd.playback.PlaybackUiState
import com.beatlyd.playback.PlaybackViewModel
import com.beatlyd.playback.PlayerTheme
import com.beatlyd.presentation.theme.AppPalette
import com.beatlyd.presentation.theme.AppThemeMode
import com.beatlyd.presentation.theme.LocalBeatlydThemeStore
import com.beatlyd.playback.ReplayGainMode
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import android.provider.OpenableColumns

private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Outlined.House),
    FAVORITES("Favoritos", Icons.Outlined.FavoriteBorder),
    ALBUMS("Álbumes", Icons.Outlined.Album),
    SONGS("Canciones", Icons.Outlined.LibraryMusic),
    PLAYLISTS("Listas", Icons.Outlined.QueueMusic),
    ARTISTS("Artistas", Icons.Outlined.PersonOutline),
    GENRES("Géneros", Icons.Outlined.Category),
    STATISTICS("Estadísticas", Icons.Outlined.BarChart),
    SETTINGS("Ajustes", Icons.Outlined.Tune),
}

private val DefaultNavigationTabs = listOf(Destination.HOME, Destination.ALBUMS, Destination.SONGS, Destination.PLAYLISTS, Destination.ARTISTS, Destination.GENRES)
private val LocalDrawerIcons = compositionLocalOf { true }

private fun navigationTabs(value: String?): List<Destination> =
    value.orEmpty().split(",").mapNotNull { name -> Destination.entries.firstOrNull { it.name == name && it != Destination.SETTINGS } }
        .distinct().take(6).takeIf { it.size >= 2 && it.first() == Destination.HOME } ?: DefaultNavigationTabs

private val DefaultArtistSeparators = setOf(";", "/", "&", ",", "feat", "ft", "vs", "x", "and", "with", "y", "e", "con")
private val DefaultGenreSeparators = setOf(";", "/", "&", ",", "+")

private fun Destination.navigationIcon(selected: Boolean): ImageVector = if (!selected) icon else when (this) {
    Destination.HOME -> Icons.Filled.FilledHomeIcon
    Destination.FAVORITES -> Icons.Filled.FilledFavoriteIcon
    Destination.ALBUMS -> Icons.Filled.FilledAlbumIcon
    Destination.SONGS -> Icons.Filled.FilledLibraryMusicIcon
    Destination.PLAYLISTS -> Icons.AutoMirrored.Filled.FilledQueueMusicIcon
    Destination.ARTISTS -> Icons.Filled.FilledPersonIcon
    Destination.GENRES -> Icons.Filled.FilledCategoryIcon
    Destination.STATISTICS -> Icons.Filled.FilledBarChartIcon
    Destination.SETTINGS -> Icons.Filled.FilledTuneIcon
}

private val LocalHomeScale = compositionLocalOf { 1f }

private data class TrackTechnicalInfo(
    val fileName: String,
    val fileSizeBytes: Long?,
    val mimeType: String?,
    val codec: String?,
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val channels: Int?,
    val embeddedArtwork: Boolean,
)

private suspend fun inspectTrack(context: android.content.Context, song: Song): TrackTechnicalInfo = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val uri = Uri.parse(song.contentUri)
    var name = song.contentUri.substringAfterLast('/').substringBefore('?').ifBlank { song.title }
    var size: Long? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = cursor.getString(it) ?: name }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { cursor.getLong(it).takeIf { bytes -> bytes >= 0L }?.let { size = it } }
            }
        }
        if (size == null) context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd -> afd.length.takeIf { it >= 0L }?.let { size = it } }
    }
    var mime = song.mimeType
    var codec: String? = null
    var bitrate = song.bitrate
    var sampleRate = song.sampleRate
    var channels = song.channels
    runCatching {
        val extractor = MediaExtractor()
        try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd -> extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length) }
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val trackMime = format.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                if (!trackMime.startsWith("audio/")) continue
                mime = trackMime
                codec = trackMime.substringAfter('/').uppercase(Locale.ROOT)
                if (format.containsKey(android.media.MediaFormat.KEY_BIT_RATE)) bitrate = format.getInteger(android.media.MediaFormat.KEY_BIT_RATE) / 1_000
                if (format.containsKey(android.media.MediaFormat.KEY_SAMPLE_RATE)) sampleRate = format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE)
                if (format.containsKey(android.media.MediaFormat.KEY_CHANNEL_COUNT)) channels = format.getInteger(android.media.MediaFormat.KEY_CHANNEL_COUNT)
                break
            }
        } finally { extractor.release() }
    }
    var embeddedArt = false
    runCatching {
        val retriever = MediaMetadataRetriever()
        try { retriever.setDataSource(context, uri); embeddedArt = retriever.embeddedPicture != null } finally { retriever.release() }
    }
    TrackTechnicalInfo(name, size, mime, codec, bitrate, sampleRate, channels, embeddedArt)
}

private suspend fun probeSongTechnicalHeader(context: android.content.Context, song: Song): Triple<String?, Int?, Int?> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    var mime = song.mimeType
    var bitrate = song.bitrate?.let { raw -> if (raw > 10_000) raw / 1_000 else raw }
    var sampleRate = song.sampleRate
    if (bitrate != null && sampleRate != null && !mime.isNullOrBlank()) {
        return@withContext Triple(mime, bitrate, sampleRate)
    }
    val uri = Uri.parse(song.contentUri)
    runCatching {
        val extractor = MediaExtractor()
        try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val trackMime = format.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                if (!trackMime.startsWith("audio/")) continue
                if (mime.isNullOrBlank()) mime = trackMime
                if (bitrate == null && format.containsKey(android.media.MediaFormat.KEY_BIT_RATE)) {
                    bitrate = (format.getInteger(android.media.MediaFormat.KEY_BIT_RATE) / 1_000).takeIf { it > 0 }
                }
                if (sampleRate == null && format.containsKey(android.media.MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRate = format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE).takeIf { it > 0 }
                }
                break
            }
        } finally {
            extractor.release()
        }
    }
    Triple(mime, bitrate, sampleRate)
}

private fun formatSongTechnicalDataLabel(
    song: Song?,
    sourceUri: String?,
    probed: Triple<String?, Int?, Int?>?,
): String {
    val mime = (probed?.first ?: song?.mimeType).orEmpty().lowercase(Locale.ROOT)
    val path = (sourceUri ?: song?.contentUri).orEmpty().substringBefore('?').lowercase(Locale.ROOT)
    val format = when {
        mime.contains("flac") || path.endsWith(".flac") -> "FLAC"
        mime.contains("alac") -> "ALAC"
        mime.contains("wav") || mime.contains("pcm") || mime.contains("x-wav") || path.endsWith(".wav") -> "WAV"
        mime.contains("aiff") || path.endsWith(".aif") || path.endsWith(".aiff") -> "AIFF"
        mime.contains("opus") || path.endsWith(".opus") -> "OPUS"
        mime.contains("ogg") || mime.contains("vorbis") || path.endsWith(".ogg") -> "OGG"
        mime.contains("mp4") || mime.contains("aac") || path.endsWith(".m4a") || path.endsWith(".aac") -> "AAC"
        mime.contains("mpeg") || mime.contains("mp3") || path.endsWith(".mp3") -> "MP3"
        else -> mime.substringAfter('/', "").uppercase(Locale.ROOT).takeIf { it.isNotBlank() && it != "AUDIO" } ?: ""
    }
    val parts = mutableListOf<String>()
    if (format.isNotBlank()) parts += format
    val sampleRate = probed?.third ?: song?.sampleRate
    if (sampleRate != null && sampleRate > 0) {
        parts += if (sampleRate % 1000 == 0) "${sampleRate / 1000} kHz" else "%.1f kHz".format(Locale.US, sampleRate / 1000.0)
    }
    val bitrate = probed?.second ?: song?.bitrate?.let { raw -> if (raw > 10_000) raw / 1_000 else raw }
    if (bitrate != null && bitrate > 0) {
        parts += "$bitrate kbps"
    }
    if (parts.isEmpty()) return ""
    if (parts.size == 1 && format in setOf("FLAC", "ALAC", "WAV", "AIFF")) {
        parts += "Lossless"
    }
    return parts.joinToString(" · ")
}

private val englishLabels = mapOf(
    "Inicio" to "Home", "Favoritos" to "Favorites", "Álbumes" to "Albums", "Canciones" to "Songs", "Listas" to "Playlists", "Artistas" to "Artists", "Géneros" to "Genres", "Estadísticas" to "Statistics", "Ajustes" to "Settings",
    "Tu música local" to "Your local music", "Excluir carpeta de música" to "Exclude music folder", "Añadir carpeta de música" to "Add music folder", "Analizar almacenamiento" to "Scan storage", "No se pudo abrir la carpeta" to "Could not open folder", "Biblioteca actualizada" to "Library updated", "Listo" to "Done",
    "Nueva lista" to "New playlist", "Nombre de la lista" to "Playlist name", "Crear" to "Create", "Cancelar" to "Cancel", "Cerrar" to "Close", "Añadir a una lista" to "Add to a playlist", "Crear lista nueva" to "Create a new playlist", "Guardar en favoritos" to "Save to favorites", "Quitar de favoritos" to "Remove from favorites", "Añadir a favoritos" to "Add to favorites", "Añadir a lista de reproducción" to "Add to playlist", "Quitar de esta lista" to "Remove from this playlist",
    "¿Cómo te llamas?" to "What is your name?", "Tu nombre" to "Your name", "Continuar" to "Continue", "Buscar canciones, álbumes o artistas" to "Search songs, albums, or artists", "Empieza tu biblioteca" to "Start your library", "Tu música, siempre contigo" to "Your music, always with you", "Actualizar" to "Refresh", "Carpeta" to "Folder", "Perfil del artista" to "Artist profile", "Usar foto sugerida" to "Use suggested photo", "Elegir de galería" to "Choose from gallery", "Buscando biografía e imagen…" to "Loading biography and photo…", "Biografía" to "Biography", "No se encontró una biografía para este artista." to "No biography was found for this artist.", "Fuente y bibliografía" to "Source and references",
    "Lista personal" to "Personal playlist", "Canciones" to "Songs", "Reproducir" to "Play", "Añade canciones desde el menú de tres puntos de cada pista." to "Add songs from each track's three-dot menu.", "Aún no tienes favoritos" to "No favorites yet", "Abre el menú de tres puntos de una canción para guardarla." to "Use a song's three-dot menu to save it.", "Racha de escucha" to "Listening streak", "día" to "day", "días" to "days", "Tiempo por momento del día" to "Listening by time of day", "Mañana" to "Morning", "Tarde" to "Afternoon", "Noche" to "Night", "Escucha diaria · últimos 7 días" to "Daily listening · last 7 days",
    "Controles flotantes" to "Floating controls", "Personaliza botones de navegación del reproductor" to "Customize player navigation buttons", "Anterior y siguiente en el mini reproductor" to "Previous and next in mini player", "Muestra controles para cambiar de pista" to "Show track skip controls", "Botón volver en el reproductor" to "Back button in player", "Muestra el control para regresar a la biblioteca" to "Show a button to return to the library", "Apariencia del reproductor" to "Player appearance", "El estilo seleccionado se conserva" to "Your selected style is saved", "Reproducción gapless" to "Gapless playback", "Reproduce pistas consecutivas sin pausa añadida" to "Play consecutive tracks without an added pause", "Duración del solapamiento entre pistas" to "Track overlap duration", "ReplayGain" to "ReplayGain", "Temporizador de sueño" to "Sleep timer", "Cancelar temporizador" to "Cancel timer", "Buscar en línea" to "Search online", "Editar" to "Edit", "Buscar otra letra" to "Search for other lyrics", "Sin álbum" to "No album", "Artista desconocido" to "Unknown artist", "REPRODUCIENDO" to "NOW PLAYING", "Español" to "Spanish", "English" to "English",
    "Configuración" to "Settings", "Buscar un ajuste" to "Search settings", "ASPECTO" to "APPEARANCE", "CONTENIDO" to "CONTENT", "REPRODUCCIÓN" to "PLAYBACK", "APLICACIÓN" to "APP", "Temas y colores" to "Themes and colors", "Tema, contraste y relieve de tarjetas" to "Theme, contrast, and card relief", "En reproducción" to "Now playing", "Controles y tamaño de carátula" to "Controls and artwork size", "Personalización" to "Personalization", "Idioma y opciones de presentación" to "Language and display options", "Biblioteca" to "Library", "Artistas, géneros, filtros y carpetas" to "Artists, genres, filters, and folders", "Listas de reproducción" to "Playlists", "Tus listas guardadas" to "Your saved playlists", "Imágenes" to "Artwork", "Carátulas y actualización de metadatos" to "Artwork and metadata", "Audio" to "Audio", "Fundidos, ReplayGain y temporizador" to "Fades, ReplayGain, and timer", "Copia de seguridad y restauración" to "Backup and restore", "Respaldo local de la biblioteca" to "Local library backup", "Acerca de" to "About", "Versión, licencias y créditos" to "Version, licenses, and credits", "Editar perfil" to "Edit profile", "Guardar" to "Save", "Cambiar foto" to "Change photo", "Soporte para varios artistas" to "Multiple artist support", "Créditos compartidos" to "Shared credits", "Símbolos para separar artistas" to "Artist separators", "Ir siempre al primer artista" to "Always open the first artist", "Soporte para varios géneros" to "Multiple genre support", "Símbolos para separar géneros" to "Genre separators", "Lista negra" to "Blacklist", "Filtrar canciones por duración" to "Filter songs by duration", "Rutas de música" to "Music folders", "Incluir ruta" to "Include folder", "Excluir ruta" to "Exclude folder", "Analizar rutas" to "Scan folders", "Separadores de artistas" to "Artist separators", "Separadores de géneros" to "Genre separators", "Artistas de la canción" to "Track artists", "Tiempo de escucha" to "Listening time", "Semana" to "Week", "Mes" to "Month", "Año" to "Year", "Mostrar datos de la canción" to "Show song data", "Muestra formato, frecuencia y tasa de bits en el reproductor" to "Show audio format, sample rate, and bitrate in player", "Activar o desactivar Canvas de Spotify" to "Enable or disable Spotify Canvas", "Carátulas animadas" to "Animated artwork", "Pequeña" to "Small", "Normal" to "Normal", "Grande" to "Large",
)

private val frenchLabels = mapOf(
    "Inicio" to "Accueil", "Favoritos" to "Favoris", "Álbumes" to "Albums", "Canciones" to "Morceaux", "Listas" to "Playlists", "Artistas" to "Artistes", "Géneros" to "Genres", "Estadísticas" to "Statistiques", "Ajustes" to "Réglages",
    "Buscar" to "Rechercher", "Buscar un ajuste" to "Rechercher un réglage", "Configuración" to "Configuration", "Personalización" to "Personnalisation", "Temas y colores" to "Thèmes et couleurs", "En reproducción" to "Lecture en cours", "Reproducción" to "Lecture", "Biblioteca" to "Bibliothèque", "Listas de reproducción" to "Playlists", "Imágenes" to "Pochettes", "Idioma" to "Langue", "Acerca de" to "À propos", "Acerca de Beatlyd" to "À propos de Beatlyd",
    "Español" to "Espagnol", "English" to "Anglais", "Français" to "Français", "Guardar" to "Enregistrer", "Cancelar" to "Annuler", "Cerrar" to "Fermer", "Listo" to "Terminé", "Aceptar" to "OK", "Volver" to "Retour", "Eliminar" to "Supprimer", "Importar" to "Importer", "Crear" to "Créer", "Nueva lista" to "Nouvelle playlist", "Nombre de la lista" to "Nom de la playlist", "Crear lista" to "Créer une playlist",
    "Me gusta" to "J’aime", "Historial" to "Historique", "Más oídas" to "Les plus écoutés", "Aleatorio" to "Aléatoire", "Accesos rápidos" to "Accès rapides", "Organiza y explora" to "Organisez et explorez", "Tus destinos favoritos, a un toque" to "Vos destinations favorites en un geste", "Estadísticas de escucha" to "Statistiques d’écoute", "Escucha total" to "Écoute totale", "Sesiones" to "Sessions", "Cuándo escuchas" to "Quand vous écoutez", "Canciones más escuchadas" to "Morceaux les plus écoutés", "Álbumes más escuchados" to "Albums les plus écoutés", "Géneros" to "Genres", "Artista principal" to "Artiste principal", "DÍAS SEGUIDOS" to "JOURS CONSÉCUTIFS",
    "Personalizar inicio" to "Personnaliser l’accueil", "Activa los apartados que quieras y ordénalos con las flechas." to "Activez les sections souhaitées et réorganisez-les avec les flèches.", "Tamaño de Inicio" to "Taille de l’accueil", "PANTALLA PRINCIPAL" to "ÉCRAN D’ACCUEIL", "Foto de perfil" to "Photo de profil", "Saludo" to "Message d’accueil", "Nombre" to "Nom", "Botón de personalización" to "Bouton de personnalisation", "TAMAÑO POR APARTADO" to "TAILLE PAR SECTION", "Álbumes" to "Albums", "Canciones" to "Morceaux", "Listas" to "Playlists", "Artistas" to "Artistes", "Géneros" to "Genres",
    "Accesos rápidos" to "Accès rapides", "Estadísticas" to "Statistiques", "Tu historial local" to "Votre historique local", "Explora tu colección" to "Parcourir votre collection", "Toda tu biblioteca" to "Toute votre bibliothèque", "Explora por artista" to "Parcourir par artiste", "Explora por género" to "Parcourir par genre", "Añadidas recientemente" to "Ajoutés récemment", "Más reproducidas" to "Les plus écoutés", "Mezclar toda la biblioteca" to "Mélanger toute la bibliothèque", "Agregar" to "Ajouter", "Listo" to "Terminé",
    "Hecho para tu momento" to "Pour votre moment", "Mezclas según tu historial y la hora" to "Mix selon votre historique et l’heure", "Mejores álbumes" to "Meilleurs albums", "Álbumes de tu colección" to "Albums de votre collection", "Mejores artistas" to "Meilleurs artistes", "Artistas que más escuchas" to "Artistes les plus présents dans votre bibliothèque", "Más reproducidas" to "Les plus écoutés", "Canciones con más escuchas registradas" to "Morceaux les plus écoutés", "Canciones agregadas recientemente" to "Morceaux ajoutés récemment", "Novedades de tu biblioteca" to "Nouveautés de votre bibliothèque", "Artistas recientes" to "Artistes récents", "Artistas que has escuchado" to "Artistes que vous avez écoutés", "Tus favoritos" to "Vos favoris", "Canciones que guardaste" to "Morceaux enregistrés", "Tu música escuchada, guardada localmente" to "Votre écoute, enregistrée localement", "Tus listas" to "Vos playlists", "Selecciones personales" to "Vos sélections personnelles",
    "La música no duerme" to "La musique ne dort jamais", "Hola, desvelado" to "Bonsoir, noctambule", "Una madrugada tranquila" to "Une nuit tranquille", "Que la noche suene bonito" to "Que la nuit soit en musique", "Buenos días" to "Bonjour", "Una mañana con música" to "Une matinée en musique", "Qué gusto verte temprano" to "Heureux de vous voir si tôt", "Tu día empieza con ritmo" to "Votre journée commence en rythme", "Buen día" to "Bonne journée", "Que siga bonita la mañana" to "Que cette matinée soit belle", "¿Listo para otra canción?" to "Prêt pour un autre morceau ?", "Un ritmo para continuar" to "Un rythme pour continuer", "Buenas, ya es mediodía" to "Bonjour, c’est déjà midi", "Una pausa con música" to "Une pause en musique", "La tarde empieza aquí" to "L’après-midi commence ici", "Hola, qué gusto verte" to "Bonjour, ravi de vous revoir", "Buenas tardes" to "Bon après-midi", "Que suene esta tarde" to "Que l’après-midi soit en musique", "Una tarde para disfrutar" to "Un après-midi à savourer", "Qué buena hora para música" to "Quelle belle heure pour écouter", "Ya cae la tarde" to "Le soir approche", "Una canción para el atardecer" to "Un morceau pour le coucher du soleil", "Buenas tardes-noches" to "Bonsoir", "Cierra el día con música" to "Terminez la journée en musique", "Buenas noches" to "Bonsoir", "Que suene la noche" to "Que la nuit soit en musique", "Una noche con buena música" to "Une belle nuit en musique", "Qué gusto tenerte por aquí" to "Heureux de vous retrouver",
    "Écoute totale" to "Écoute totale", "Total" to "Total", "reproducciones" to "écoutes", "canciones" to "morceaux", "tiempo escuchado" to "temps d’écoute", "reproducciones" to "écoutes", "reproducciones" to "écoutes",
    "BEATLYD" to "BEATLYD", "Música local y código abierto" to "Musique locale et open source", "Tu música, siempre contigo" to "Votre musique, partout avec vous", "DESARROLLADOR" to "DÉVELOPPEUR", "Creado con música por Julio Trini17" to "Créé en musique par Julio Trini17", "Julio Trini17" to "Julio Trini17", "Desarrollador de Beatlyd" to "Développeur de Beatlyd", "GitHub" to "GitHub", "Instagram" to "Instagram", "SOPORTE Y TRANSPARENCIA" to "AIDE ET TRANSPARENCE", "Historial de cambios" to "Historique des versions", "Versiones y novedades de Beatlyd" to "Versions et nouveautés de Beatlyd", "Donar" to "Faire un don", "Enviar comentarios" to "Envoyer un commentaire", "Calificar Beatlyd" to "Évaluer Beatlyd", "Licencias de código abierto" to "Licences open source", "Gracias por escuchar con Beatlyd." to "Merci d’écouter avec Beatlyd.",
    "En desarrollo" to "En développement", "Próximamente" to "Bientôt disponible", "Reproducir" to "Lire", "Reproducir todo" to "Tout lire", "No hay listas" to "Aucune playlist", "Buscar canciones, álbumes o artistas" to "Rechercher des morceaux, albums ou artistes", "Buenos días" to "Bonjour", "Buenas tardes" to "Bon après-midi", "Buenas noches" to "Bonsoir",
)

internal fun localizedText(value: String, language: String): String {
    val leading = value.takeWhile(Char::isWhitespace)
    val trailing = value.takeLastWhile(Char::isWhitespace)
    val repaired = com.beatlyd.data.local.MetadataTextNormalizer.clean(value) ?: value.trim()
    val translated = when {
        language == "fr" && repaired.startsWith("Bienvenido, ") -> "Bienvenue, ${repaired.removePrefix("Bienvenido, ")}"
        language == "fr" -> frenchLabels[repaired.trim()] ?: repaired
        language == "en" && repaired.startsWith("Bienvenido, ") -> "Welcome, ${repaired.removePrefix("Bienvenido, ")}"
        language == "en" -> englishLabels[repaired.trim()] ?: repaired
        else -> repaired
    }
    return leading + translated + trailing
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
fun LibraryScreen(
    viewModel: LibraryViewModel,
    playbackViewModel: PlaybackViewModel,
    openNowPlayingFromWidget: Boolean = false,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val isLandscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val songCount by viewModel.songCount.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val folderRules by viewModel.folderRules.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val playback by playbackViewModel.summaryState.collectAsStateWithLifecycle()
    val embeddedLyrics by playbackViewModel.embeddedLyrics.collectAsStateWithLifecycle()
    val playerSettings by playbackViewModel.settings.collectAsStateWithLifecycle()
    val lyricsText by viewModel.lyricsText.collectAsStateWithLifecycle()
    val lyricsLookupRunning by viewModel.lyricsLookupRunning.collectAsStateWithLifecycle()
    val metadataSuggestion by viewModel.metadataSuggestion.collectAsStateWithLifecycle()
    val metadataLookupRunning by viewModel.metadataLookupRunning.collectAsStateWithLifecycle()
    val coverOptions by viewModel.coverOptions.collectAsStateWithLifecycle()
    val artworkLookupRunning by viewModel.artworkLookupRunning.collectAsStateWithLifecycle()
    val downloadedArtwork by viewModel.downloadedArtwork.collectAsStateWithLifecycle()
    val artistDetail by viewModel.artistDetail.collectAsStateWithLifecycle()
    val artistDetailUiState by viewModel.artistDetailUiState.collectAsStateWithLifecycle()
    val multiArtistPickerArtists by viewModel.multiArtistPickerArtists.collectAsStateWithLifecycle()
    val nowPlayingArtists by viewModel.nowPlayingArtists.collectAsStateWithLifecycle()
    var ytmRelatedSongs by remember { mutableStateOf(emptyList<Song>()) }
    LaunchedEffect(playback.songId, nowPlayingArtists.firstOrNull()?.id) {
        val songIdAtRequest = playback.songId
        val artistId = nowPlayingArtists.firstOrNull()?.id
        ytmRelatedSongs = emptyList()
        if (artistId != null) viewModel.playSongsForArtist(artistId) { related ->
            if (playback.songId == songIdAtRequest) ytmRelatedSongs = related.filterNot { it.id == songIdAtRequest }.take(40)
        }
    }
    val artistPhotoOptions by viewModel.artistPhotoOptions.collectAsStateWithLifecycle()
    val artistPhotoSearchRunning by viewModel.artistPhotoSearchRunning.collectAsStateWithLifecycle()
    val artistSongs by viewModel.artistSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recentlyPlayedSongs by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val recentlyPlayedArtists by viewModel.recentlyPlayedArtists.collectAsStateWithLifecycle()
    val bestAlbums by viewModel.homeAlbums.collectAsStateWithLifecycle()
    val bestArtists by viewModel.homeArtists.collectAsStateWithLifecycle()
    val recentlyAddedSongs by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayedSongs by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val rediscoverSongs by viewModel.rediscover.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlistSongs by viewModel.playlistSongs.collectAsStateWithLifecycle()
    val albumDescription by viewModel.albumDescription.collectAsStateWithLifecycle()
    val albumSongs by viewModel.albumSongs.collectAsStateWithLifecycle()
    val navigationPreferences = remember { context.getSharedPreferences("beatlyd_navigation", android.content.Context.MODE_PRIVATE) }
    var navigationRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(navigationPreferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> navigationRevision++ }
        navigationPreferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { navigationPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val tabs = remember(navigationRevision) { navigationTabs(navigationPreferences.getString("tabs", null)) }
    val floatingTabs = remember(navigationRevision) { navigationPreferences.getBoolean("floating_tabs", false) }
    val floatingPlayer = remember(navigationRevision) { navigationPreferences.getBoolean("floating_player", false) }
    val drawerIcons = remember(navigationRevision) { navigationPreferences.getBoolean("drawer_icons", true) }

    var selected by remember { mutableStateOf(Destination.HOME) }
    var homeCollection by remember { mutableStateOf<String?>(null) }
    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val screenScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var equalizerOpen by rememberSaveable { mutableStateOf(false) }
    var nowPlayingOpen by remember { mutableStateOf(false) }
    LaunchedEffect(openNowPlayingFromWidget) {
        if (!openNowPlayingFromWidget) {
            nowPlayingOpen = false
        } else {
            // On a cold widget launch, let Media3 reconnect before composing the heavier
            // player and Cast route controls. Do not key this effect to songId: a track
            // transition must never reopen a player the user just dismissed.
            val restoredSongId = kotlinx.coroutines.withTimeoutOrNull(2_500L) {
                androidx.compose.runtime.snapshotFlow { playback.songId }
                    .first { it != null }
            }
            if (restoredSongId != null && openNowPlayingFromWidget) nowPlayingOpen = true
        }
    }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchBarVisible by rememberSaveable { mutableStateOf(true) }
    var notificationsOpen by remember { mutableStateOf(false) }
    var releaseCheck by remember { mutableStateOf<ReleaseCheck?>(null) }
    var updateInstallMessage by remember { mutableStateOf<String?>(null) }
    var updateInstalling by remember { mutableStateOf(false) }
    var pendingCrash by remember { mutableStateOf(com.beatlyd.diagnostics.CrashReportStore.pending(context)) }
    LaunchedEffect(Unit) {
        // Consulta al iniciar para que la campana marque la actualización sin abrirla.
        releaseCheck = fetchLatestRelease()
    }
    LaunchedEffect(notificationsOpen) {
        if (notificationsOpen && releaseCheck == null) {
            releaseCheck = ReleaseCheck.Loading
            releaseCheck = fetchLatestRelease()
        }
    }
    val searchPreferences = remember { context.getSharedPreferences("beatlyd_search", android.content.Context.MODE_PRIVATE) }
    val sortPreferences = remember { context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE) }
    var recentSearches by remember { mutableStateOf(searchPreferences.getString("recent", "").orEmpty().split("\u001f").filter(String::isNotBlank).take(5)) }
    var queueDialogOpen by remember { mutableStateOf(false) }
    var queueDialogSongs by remember { mutableStateOf(emptyList<Song>()) }
    var settingsPageRequested by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsPageActive by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionDenied by remember { mutableStateOf(false) }
    var playlistDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var selectedArtistId by remember { mutableStateOf<Long?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }
    var searchGenreRequested by remember { mutableStateOf<String?>(null) }
    var albumFullView by rememberSaveable { mutableStateOf(false) }
    var userName by remember { mutableStateOf(context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getString("name", "").orEmpty()) }
    var nameDialogOpen by remember { mutableStateOf(false) }
    var profileDialogOpen by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(userName) }
    var appLanguage by remember { mutableStateOf(context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getString("language", "es") ?: "es") }
    var monthlyPlaylistEnabled by remember { mutableStateOf(context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE).getBoolean("monthly_listening_playlist", false)) }
    LaunchedEffect(monthlyPlaylistEnabled) {
        if (monthlyPlaylistEnabled) {
            val calendar = java.util.Calendar.getInstance()
            calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
            calendar.set(java.util.Calendar.HOUR_OF_DAY, 0); calendar.set(java.util.Calendar.MINUTE, 0)
            calendar.set(java.util.Calendar.SECOND, 0); calendar.set(java.util.Calendar.MILLISECOND, 0)
            calendar.add(java.util.Calendar.MONTH, -1)
            val start = calendar.timeInMillis
            val periodKey = java.text.SimpleDateFormat("yyyy-MM", Locale.ROOT).format(calendar.time)
            val prefs = context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE)
            if (prefs.getString("monthly_playlist_generated", null) != periodKey) {
                val label = java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)
                calendar.add(java.util.Calendar.MONTH, 1)
                viewModel.createMonthlyListeningPlaylist("Escuchadas · $label", start, calendar.timeInMillis) { created ->
                    if (created) prefs.edit().putString("monthly_playlist_generated", periodKey).apply()
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.setSongSort(sortPreferences.getInt("songs_mode", 0).coerceIn(0, 5))
        viewModel.setSongAscending(sortPreferences.getBoolean("songs_ascending", true))
        viewModel.setAlbumSort(sortPreferences.getInt("albums_mode", 2).coerceIn(0, 2))
        viewModel.setAlbumAscending(sortPreferences.getBoolean("albums_ascending", false))
        viewModel.setArtistSort(sortPreferences.getInt("artists_mode", 0).coerceIn(0, 1))
        viewModel.setArtistAscending(sortPreferences.getBoolean("artists_ascending", true))
        val libraryPrefs = context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE)
        com.beatlyd.data.local.ArtistCreditParser.configure(
            libraryPrefs.getBoolean("multiple_artists", true),
            libraryPrefs.getStringSet("artist_separators", DefaultArtistSeparators) ?: DefaultArtistSeparators,
        )
        com.beatlyd.data.local.GenreCreditParser.configure(
            libraryPrefs.getBoolean("multiple_genres", true),
            libraryPrefs.getStringSet("genre_separators", DefaultGenreSeparators) ?: DefaultGenreSeparators,
        )
    }
    var songCardRelief by remember { mutableStateOf(context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true)) }
    val homeCustomizationPreferences = remember { context.getSharedPreferences("beatlyd_home", android.content.Context.MODE_PRIVATE) }
    var homeCustomizationRevision by remember { mutableIntStateOf(0) }
    var pendingArtistPhoto by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistPhoto by remember { mutableStateOf<Long?>(null) }
    var pendingProfilePhoto by remember { mutableStateOf(false) }
    var profilePhotoUri by remember { mutableStateOf(context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getString("profile_photo", null)) }
    var hasVisitedBefore by remember { mutableStateOf(context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("has_visited", false)) }
    LaunchedEffect(selected, homeCollection) {
        navigationPreferences.edit()
            .putString("destination", selected.name)
            .putString("home_collection", homeCollection)
            .apply()
    }
    var songOptions by remember { mutableStateOf<Song?>(null) }
    var songOptionsRemoveFromPlaylist by remember { mutableStateOf<(() -> Unit)?>(null) }
    var shareActionsSong by remember { mutableStateOf<Song?>(null) }
    var shareCardSong by remember { mutableStateOf<Song?>(null) }
    var shareCardArtistArtwork by remember { mutableStateOf<String?>(null) }
    var pendingShareBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var songBeingEdited by remember { mutableStateOf<Song?>(null) }
    var songArtworkDraft by remember(songBeingEdited?.id) { mutableStateOf(songBeingEdited?.artworkUri) }
    var songDetails by remember { mutableStateOf<Song?>(null) }
    var technicalDetails by remember { mutableStateOf<Pair<Long, TrackTechnicalInfo>?>(null) }
    var tagDetails by remember { mutableStateOf<com.beatlyd.data.metadata.LocalTagDetails?>(null) }
    LaunchedEffect(songDetails?.id) {
        val selectedSong = songDetails ?: return@LaunchedEffect
        technicalDetails = null
        tagDetails = null
        technicalDetails = selectedSong.id to runCatching { inspectTrack(context, selectedSong) }.getOrElse {
            TrackTechnicalInfo(selectedSong.contentUri.substringAfterLast('/').substringBefore('?').ifBlank { selectedSong.title }, null, selectedSong.mimeType, null, selectedSong.bitrate, selectedSong.sampleRate, selectedSong.channels, false)
        }
        val info = technicalDetails?.second
        if (info != null) tagDetails = com.beatlyd.data.metadata.AudioTagReader.read(context, selectedSong.contentUri, info.fileName)
    }
    var songLyricsBeingEdited by remember { mutableStateOf<Song?>(null) }
    var lyricsEditorDraft by remember { mutableStateOf("") }
    var shareLyricsDraft by remember { mutableStateOf("") }
    LaunchedEffect(songLyricsBeingEdited?.id) {
        val song = songLyricsBeingEdited
        lyricsEditorDraft = if (song == null) "" else viewModel.lyricsForDraft(song.id)
    }
    LaunchedEffect(currentSong?.id) {
        currentSong?.let(viewModel::loadAutomaticImages)
    }
    LaunchedEffect(shareCardSong?.id) {
        val song = shareCardSong
        shareLyricsDraft = if (song == null) "" else viewModel.lyricsForDraft(song.id)
    }
    var pendingSongArtwork by remember { mutableStateOf<Long?>(null) }
    var ringtonePendingSong by remember { mutableStateOf<Song?>(null) }
    var pendingDeleteSongIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var albumOptions by remember { mutableStateOf<AlbumSummary?>(null) }
    var albumActionSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var albumPlaylistPickerOpen by remember { mutableStateOf(false) }
    var albumBeingEdited by remember { mutableStateOf<AlbumSummary?>(null) }
    var editingAlbumSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var pendingTagAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingTagDeniedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var albumEditTitle by remember { mutableStateOf("") }
    var albumEditArtist by remember { mutableStateOf("") }
    var confirmAlbumDelete by remember { mutableStateOf(false) }
    var songToAddOnCreate by remember { mutableStateOf<Song?>(null) }
    var queueToSave by remember { mutableStateOf<List<Song>?>(null) }
    var pendingPlaylistExport by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
    var sleepTimerDialogOpen by remember { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableFloatStateOf(15f) }
    var sleepFinishCurrent by remember { mutableStateOf(true) }
    var sleepFadeOut by remember { mutableStateOf(false) }
    var playerMoreMenuOpen by remember { mutableStateOf(false) }
    var playerStyle by remember { mutableStateOf(PlayerThemeStyle.fromTag(context.getSharedPreferences("beatlyd_player_style", android.content.Context.MODE_PRIVATE).getString("style", null))) }
    var castSheetOpen by remember { mutableStateOf(false) }
    var playerArtistPickerOpen by remember { mutableStateOf(false) }
    LaunchedEffect(playback.songId) {
        currentSong = null
        viewModel.setNowPlayingSongId(playback.songId)
        playback.songId?.let { id -> viewModel.observeSong(id).collect { currentSong = it } }
    }
    LaunchedEffect(shareCardSong?.id) {
        val song = shareCardSong ?: return@LaunchedEffect
        shareCardArtistArtwork = null
        viewModel.loadArtistsByDisplay(song.artistDisplay) { artists ->
            if (shareCardSong?.id == song.id) shareCardArtistArtwork = artists.firstOrNull()?.imageUri
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val artistId = pendingArtistPhoto
        val songArtworkId = pendingSongArtwork
        val playlistId = pendingPlaylistPhoto
        val isProfilePhoto = pendingProfilePhoto
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (artistId != null) viewModel.chooseArtistImage(artistId, uri)
            if (songArtworkId != null) { songArtworkDraft = uri.toString() }
            if (playlistId != null) viewModel.setPlaylistArtwork(playlistId, uri)
            if (isProfilePhoto) {
                profilePhotoUri = uri.toString()
                context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putString("profile_photo", profilePhotoUri).apply()
            }
        }
        pendingArtistPhoto = null
        pendingSongArtwork = null
        pendingPlaylistPhoto = null
        pendingProfilePhoto = false
    }
    val shareCardSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val bitmap = pendingShareBitmap
        pendingShareBitmap = null
        if (uri != null && bitmap != null) screenScope.launch {
            val saved = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                        check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output))
                    } ?: error("No se pudo abrir el destino de guardado")
                }
            }.isSuccess
            bitmap.recycle()
            android.widget.Toast.makeText(context, if (saved) "Tarjeta guardada" else "No se pudo guardar la tarjeta", android.widget.Toast.LENGTH_SHORT).show()
        } else bitmap?.recycle()
    }
    val lyricsFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = songLyricsBeingEdited ?: return@rememberLauncherForActivityResult
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val text = com.beatlyd.data.local.LyricsTextDecoder.decode(stream.readBytes())
                lyricsEditorDraft = text
            }
        }
    }
    val playlistImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) screenScope.launch {
            val (importedText, documentName) = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                    text to name
                }
            }.getOrNull() ?: (null to null)
            if (importedText.isNullOrBlank()) {
                snackbarHostState.showSnackbar("No se pudo leer la lista seleccionada")
            } else {
                val embeddedName = importedText.lineSequence().firstOrNull { it.startsWith("#PLAYLIST:", ignoreCase = true) }?.substringAfter(':')?.trim()
                val providerName = documentName?.substringAfterLast('/')?.substringBeforeLast('.')?.trim()
                    ?.takeUnless { it.isNullOrBlank() || it.all(Char::isDigit) }
                val fallbackName = uri.lastPathSegment.orEmpty().substringAfterLast('/').substringBeforeLast('.')
                    .takeUnless { it.isBlank() || it.all(Char::isDigit) }
                val name = embeddedName?.takeIf(String::isNotBlank) ?: providerName ?: fallbackName ?: "Lista importada"
                viewModel.importPlaylist(name, importedText) { count ->
                    screenScope.launch { snackbarHostState.showSnackbar("Lista importada: $count canciones encontradas") }
                }
            }
        }
    }
    val playlistExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val export = pendingPlaylistExport
        pendingPlaylistExport = null
        if (uri != null && export != null) screenScope.launch {
            val saved = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                        writer.appendLine("#EXTM3U")
                        writer.appendLine("#PLAYLIST:${export.first}")
                        export.second.forEach { song ->
                            writer.appendLine("#EXTINF:${(song.durationMs.coerceAtLeast(0L) / 1_000L)},${song.title}")
                            writer.appendLine(song.contentUri)
                        }
                    } ?: error("No se pudo abrir el destino")
                }
            }.isSuccess
            snackbarHostState.showSnackbar(if (saved) "Lista exportada con ${export.second.size} canciones" else "No se pudo exportar la lista")
        }
    }
    var pendingStorageAction by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val storagePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingStorageAction
        pendingStorageAction = null
        action?.invoke(granted)
    }
    fun withLegacyStorage(action: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT >= 29 || ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) action(true)
        else {
            pendingStorageAction = action
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    val tagPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val action = pendingTagAction
        val deniedAction = pendingTagDeniedAction
        pendingTagAction = null
        pendingTagDeniedAction = null
        if (result.resultCode == android.app.Activity.RESULT_OK) action?.invoke() else deniedAction?.invoke()
    }
    fun requestTagAccess(songs: List<Song>, action: () -> Unit, onDenied: () -> Unit = action) {
        val media = songs.map { Uri.parse(it.contentUri) }.filter { it.authority == "media" }.distinct()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && media.isNotEmpty()) {
            runCatching {
                val request = android.provider.MediaStore.createWriteRequest(context.contentResolver, media)
                pendingTagAction = action
                pendingTagDeniedAction = onDenied
                tagPermissionLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
            }.onFailure {
                pendingTagAction = null
                pendingTagDeniedAction = null
                onDenied()
            }
        } else if (Build.VERSION.SDK_INT == 29 && media.isNotEmpty()) {
            fun checkNext(index: Int) {
                if (index >= media.size) { action(); return }
                try {
                    context.contentResolver.openFileDescriptor(media[index], "rw")?.close() ?: error("Archivo no disponible")
                    checkNext(index + 1)
                } catch (e: android.app.RecoverableSecurityException) {
                    pendingTagAction = { checkNext(index + 1) }
                    pendingTagDeniedAction = onDenied
                    tagPermissionLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
                } catch (_: Exception) {
                    onDenied()
                }
            }
            checkNext(0)
        } else if (media.isNotEmpty()) withLegacyStorage { granted ->
            if (granted) action() else onDenied()
        } else action()
    }
    val deleteRequestLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) pendingDeleteSongIds.forEach(viewModel::forgetSong)
        pendingDeleteSongIds = emptyList()
    }
    val ringtoneSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val song = ringtonePendingSong
        ringtonePendingSong = null
        if (song != null && android.provider.Settings.System.canWrite(context)) {
            screenScope.launch {
                val ringtoneUri = copySongToRingtones(context, song)
                if (ringtoneUri != null) runCatching {
                    android.media.RingtoneManager.setActualDefaultRingtoneUri(context, android.media.RingtoneManager.TYPE_RINGTONE, ringtoneUri)
                }
                else android.widget.Toast.makeText(context, "No se pudo copiar el audio a Tonos", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putBoolean("notifications_enabled", granted).apply()
    }
    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val preferences = context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE)
        if (preferences.getBoolean("notifications_permission_requested", false)) return
        preferences.edit().putBoolean("notifications_permission_requested", true).apply()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) { viewModel.checkForNewSongs(); requestNotificationPermissionIfNeeded() }
    }
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                viewModel.scanSelectedFolder(uri)
            }.onFailure { permissionDenied = true }
        }
    }
    val excludeTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                viewModel.excludeFolder(uri)
            }.onFailure { permissionDenied = true }
        }
    }

    fun requestMediaScan() {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.scanLibrary() else permissionLauncher.launch(audioPermission)
    }

    LaunchedEffect(Unit) {
        if (userName.isBlank()) nameDialogOpen = true
        val preferences = context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE)
        hasVisitedBefore = preferences.getBoolean("has_visited", false)
        preferences.edit().putBoolean("has_visited", true).apply()
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.checkForNewSongs() else permissionLauncher.launch(audioPermission)
        if (granted) requestNotificationPermissionIfNeeded()
    }

    DisposableEffect(viewModel) {
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val pendingCheck = Runnable { viewModel.checkForNewSongs() }
        val observer = object : android.database.ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                handler.removeCallbacks(pendingCheck)
                handler.postDelayed(pendingCheck, 1_200L)
            }
        }
        val collection = android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        context.contentResolver.registerContentObserver(collection, true, observer)
        onDispose {
            handler.removeCallbacks(pendingCheck)
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    DisposableEffect(viewModel, folderRules) {
        val resolver = context.contentResolver
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val registrations = folderRules.filterNot { it.excluded }.map { rule ->
            val pending = Runnable { viewModel.checkChangedFolder(rule.uri) }
            val observer = object : android.database.ContentObserver(handler) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    handler.removeCallbacks(pending)
                    handler.postDelayed(pending, 1_200L)
                }
            }
            runCatching { resolver.registerContentObserver(rule.uri, true, observer) }
            observer to pending
        }
        onDispose {
            registrations.forEach { (observer, pending) ->
                handler.removeCallbacks(pending)
                runCatching { resolver.unregisterContentObserver(observer) }
            }
        }
    }

    LaunchedEffect(playback.songId) {
        viewModel.setCurrentLyricsTrack(playback.title, playback.artist, playback.album, playback.durationMs)
        viewModel.loadLyrics(playback.songId)
    }

    LaunchedEffect(embeddedLyrics, playback.songId) {
        embeddedLyrics?.takeIf { it.first == playback.songId && lyricsText.isNullOrBlank() }?.let { (_, value) -> playback.songId?.let { viewModel.saveLyrics(it, value) } }
    }

    fun playQueue(
        queue: List<Song>,
        selectedSong: Song,
        sourceLabel: String = "",
        sourceName: String = "",
    ) {
        val containsSelected = queue.any { it.id == selectedSong.id }
        val effectiveQueue = if (containsSelected) queue else listOf(selectedSong)
        playbackViewModel.playQueue(effectiveQueue, selectedSong.id, sourceLabel, sourceName)
        nowPlayingOpen = true
    }

    fun enqueueWithUndo(song: Song) {
        val queueMediaId = playbackViewModel.enqueueSongForUndo(song) ?: return
        screenScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "${song.title} añadida a la cola",
                actionLabel = "Deshacer",
                withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && !playbackViewModel.undoEnqueue(queueMediaId)) {
                snackbarHostState.showSnackbar("La pista ya comenzó a reproducirse")
            }
        }
    }

    fun openAlbum(album: AlbumSummary) {
        keyboardController?.hide()
        focusManager.clearFocus()
        viewModel.updateSearchQuery("")
        searchExpanded = false
        searchBarVisible = true
        homeCollection = null
        selectedAlbum = album
        albumFullView = false
        viewModel.openAlbum(album)
    }

    fun saveRecentSearch(value: String) {
        val term = value.trim()
        if (term.isBlank()) return
        recentSearches = (listOf(term) + recentSearches.filterNot { it.equals(term, ignoreCase = true) }).take(5)
        searchPreferences.edit().putString("recent", recentSearches.joinToString("\u001f")).apply()
    }

    val searchScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (available.y < -8f) searchBarVisible = false
                    else if (available.y > 8f) searchBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    fun playLibraryQueue(selectedSong: Song) {
        viewModel.playAllSongs { songs ->
            val queue = songs.takeIf { it.any { item -> item.id == selectedSong.id } } ?: listOf(selectedSong)
            playQueue(queue, selectedSong)
        }
    }

    fun showAlbumActions(album: AlbumSummary) {
        albumOptions = album
        albumActionSongs = emptyList()
        viewModel.playSongsForAlbum(album) { albumActionSongs = it }
    }

    fun openAlbumArtist() {
        val firstSong = albumActionSongs.firstOrNull()
        albumOptions = null
        if (firstSong != null) {
            val firstOnly = context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE).getBoolean("first_artist_only", false)
            viewModel.resolveSongArtistsForNavigation(
                song = firstSong,
                firstOnly = firstOnly,
                onSingle = { artist ->
                    selectedArtistId = artist.id
                    selected = Destination.ARTISTS
                    viewModel.openArtist(artist.id)
                },
                onMultiple = {
                    playerArtistPickerOpen = true
                },
            )
        }
    }

    fun openSongArtist(song: Song) {
        val firstOnly = context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE).getBoolean("first_artist_only", false)
        viewModel.resolveSongArtistsForNavigation(
            song = song,
            firstOnly = firstOnly,
            onSingle = { artist ->
                selectedArtistId = artist.id
                selected = Destination.ARTISTS
                viewModel.openArtist(artist.id)
                nowPlayingOpen = false
            },
            onMultiple = {
                playerArtistPickerOpen = true
            },
        )
    }

    var previousDestination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var lastDestination by rememberSaveable { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected != lastDestination) {
            previousDestination = lastDestination
            lastDestination = selected
        }
    }
    val isPrimaryDestination = selected in setOf(Destination.HOME, Destination.ALBUMS, Destination.SONGS, Destination.PLAYLISTS, Destination.ARTISTS, Destination.GENRES)
    BackHandler(enabled = equalizerOpen || searchExpanded || nowPlayingOpen || selectedArtistId != null || selectedPlaylistId != null || selectedAlbum != null || homeCollection != null || !isPrimaryDestination) {
        when {
            equalizerOpen -> equalizerOpen = false
            nowPlayingOpen -> nowPlayingOpen = false
            searchExpanded -> { searchExpanded = false; searchBarVisible = true }
            homeCollection != null -> homeCollection = null
            selectedAlbum != null && albumFullView -> albumFullView = false
            selectedAlbum != null -> selectedAlbum = null
            selectedPlaylistId != null -> selectedPlaylistId = null
            selectedArtistId != null && artistDetailUiState.selectedSection != ArtistDetailSection.OVERVIEW -> {
                viewModel.selectArtistSection(ArtistDetailSection.OVERVIEW)
            }
            selectedArtistId != null -> {
                selectedArtistId = null
                if (selected == Destination.ARTISTS && previousDestination != Destination.ARTISTS) selected = previousDestination
            }
            selected == Destination.SETTINGS || selected == Destination.STATISTICS || selected == Destination.FAVORITES -> selected = previousDestination
            else -> Unit
        }
    }

    androidx.compose.animation.SharedTransitionLayout {
    CompositionLocalProvider(LocalBeatlydSharedTransitionScope provides this) {
    CompositionLocalProvider(LocalBeatlydLanguage provides appLanguage,
        LocalReleasePlayback provides { tracks ->
            tracks.firstOrNull()?.let { playQueue(tracks, it, "REPRODUCIENDO DESDE ÁLBUM", it.albumTitle.orEmpty()) }
        },
    ) {
    Box(Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            CompositionLocalProvider(LocalDrawerIcons provides drawerIcons) {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow, drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)) {
                Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerLow))).padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            Text("Beatlyd", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                ProfileAvatar(profilePhotoUri, Modifier.size(52.dp).clip(CircleShape))
                                Column(Modifier.weight(1f)) {
                                    Text(userName.ifBlank { "Tu perfil" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Perfil y preferencias", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { nameDraft = userName; profileDialogOpen = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Cambiar foto de perfil", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { nowPlayingOpen = playback.songId != null }.padding(vertical = 4.dp)) {
                                SongArtwork(playback.sourceUri, playback.artworkUri, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text(playback.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(playback.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Abrir reproductor", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    DrawerAction(Icons.Outlined.LibraryMusic, "Biblioteca", count = songCount, selected = selected == Destination.SONGS && selectedArtistId == null && selectedAlbum == null && homeCollection == null) {
                        selected = Destination.SONGS; viewModel.updateSearchQuery(""); selectedArtistId = null; selectedAlbum = null; searchExpanded = false; searchBarVisible = true; screenScope.launch { drawerState.close() }
                    }
                    DrawerAction(Icons.Outlined.FolderOpen, "Carpetas", count = folderRules.count { !it.excluded }, selected = false) {
                        settingsPageRequested = "Biblioteca"; selected = Destination.SETTINGS; selectedArtistId = null; selectedAlbum = null; searchExpanded = false; screenScope.launch { drawerState.close() }
                    }
                    DrawerAction(Icons.Outlined.QueueMusic, "Cola de reproducción", count = playback.queueItemCount, selected = false) {
                        queueDialogSongs = playbackViewModel.currentQueue(); queueDialogOpen = true; screenScope.launch { drawerState.close() }
                    }
                    DrawerAction(Icons.Outlined.Equalizer, "Ecualizador") {
                        equalizerOpen = true
                        screenScope.launch { drawerState.close() }
                    }
                    DrawerAction(Icons.Outlined.QueryStats, "Estadísticas de escucha", selected = selected == Destination.STATISTICS) { selected = Destination.STATISTICS; searchExpanded = false; searchBarVisible = true; screenScope.launch { drawerState.close() } }
                    DrawerAction(Icons.Outlined.Sync, "Escanear medios", count = if (scanState.isRunning) scanState.progress.processed else null) { screenScope.launch { drawerState.close() }; requestMediaScan() }
                    DrawerAction(Icons.Outlined.Tune, "Configuración", selected = selected == Destination.SETTINGS && settingsPageActive != "Acerca de") { settingsPageRequested = null; settingsPageActive = null; selected = Destination.SETTINGS; searchExpanded = false; screenScope.launch { drawerState.close() } }
                    DrawerAction(Icons.Outlined.Info, "Acerca de", selected = selected == Destination.SETTINGS && settingsPageActive == "Acerca de") { settingsPageRequested = "Acerca de"; settingsPageActive = "Acerca de"; selected = Destination.SETTINGS; screenScope.launch { drawerState.close() } }
                    DrawerAction(Icons.Outlined.CardGiftcard, "Donar") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ko-fi.com/juliotrinidad17"))) }
                        screenScope.launch { drawerState.close() }
                    }
                }
            }
            }
        },
        gesturesEnabled = !nowPlayingOpen,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                val showBottomNavigation = selectedArtistId == null && selectedPlaylistId == null && selectedAlbum == null && homeCollection == null
                val reserveSystemNavigationSpace = floatingTabs || !showBottomNavigation || isLandscape
                Column(Modifier.fillMaxWidth().then(if (reserveSystemNavigationSpace) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)) {
                    if (playback.songId != null) {
                        AnimatedVisibility(visible = !nowPlayingOpen, enter = fadeIn(tween(140)), exit = fadeOut(tween(120))) {
                            CompositionLocalProvider(LocalBeatlydAnimatedVisibilityScope provides this) {
                                MiniPlayer(playback, playbackViewModel, playerSettings.miniPlayerSkipButtons, floating = floatingPlayer, onOpen = { nowPlayingOpen = true }, onToggle = playbackViewModel::togglePlayPause, onPrevious = playbackViewModel::skipPrevious, onNext = playbackViewModel::skipNext)
                            }
                        }
                    }
                    if (showBottomNavigation) {
                        if (!isLandscape) NavigationBar(
                            modifier = if (floatingTabs) Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp).clip(RoundedCornerShape(24.dp)).height(72.dp) else Modifier,
                            windowInsets = if (floatingTabs) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.material3.NavigationBarDefaults.windowInsets,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            tabs.forEach { destination ->
                                NavigationBarItem(
                                    selected = selected == destination,
                                    onClick = { homeCollection = null; selected = destination; selectedArtistId = null; selectedPlaylistId = null; selectedAlbum = null; albumFullView = false; if (destination == Destination.SONGS) viewModel.updateSearchQuery(""); searchExpanded = false; searchBarVisible = true },
                                    icon = { Icon(destination.navigationIcon(selected == destination), contentDescription = null) },
                                    label = { Text(destination.label, fontSize = 10.sp, letterSpacing = (-0.2).sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    alwaysShowLabel = selected == destination,
                                )
                            }
                        }
                }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (isLandscape && selectedArtistId == null && selectedPlaylistId == null && selectedAlbum == null) {
                    NavigationRail(
                        modifier = if (floatingTabs) Modifier.padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(24.dp)) else Modifier,
                        containerColor = if (floatingTabs) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
                        windowInsets = if (floatingTabs) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.material3.NavigationRailDefaults.windowInsets) {
                        Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                        tabs.forEach { destination ->
                            NavigationRailItem(
                                selected = selected == destination,
                                onClick = { homeCollection = null; selected = destination; selectedArtistId = null; selectedPlaylistId = null; selectedAlbum = null; albumFullView = false; if (destination == Destination.SONGS) viewModel.updateSearchQuery(""); searchExpanded = false; searchBarVisible = true },
                                icon = { Icon(destination.navigationIcon(selected == destination), contentDescription = destination.label) },
                                label = if (selected == destination) ({ Text(destination.label) }) else null,
                                alwaysShowLabel = false,
                            )
                        }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().nestedScroll(searchScrollConnection)) {
                if (!equalizerOpen && selected != Destination.SETTINGS && selectedArtistId == null && selectedPlaylistId == null && selectedAlbum == null) {
                    AnimatedVisibility(visible = searchBarVisible || searchExpanded, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                        LibraryHeader(
                            scanState = scanState,
                            hasUpdate = (releaseCheck as? ReleaseCheck.Available)?.tag?.let {
                                !it.removePrefix("v").equals(com.beatlyd.BuildConfig.VERSION_NAME.removePrefix("v"), true)
                            } == true,
                            query = query,
                            onQueryChange = { value ->
                                viewModel.updateSearchQuery(value)
                                if (value.isNotBlank()) { homeCollection = null; selected = Destination.SONGS; searchExpanded = false }
                                else searchExpanded = true
                            },
                            onMenu = { screenScope.launch { drawerState.open() } },
                            onOpenCast = { castSheetOpen = true },
                            onOpenNotifications = { notificationsOpen = true },
                            onExpandSearch = { searchExpanded = true; searchBarVisible = true },
                            onSubmitSearch = { value -> saveRecentSearch(value); homeCollection = null; selected = Destination.SONGS; searchExpanded = false },
                        )
                    }
                }
                if (equalizerOpen) {
                    EqualizerScreen(onBack = { equalizerOpen = false })
                } else if (query.isNotBlank() && selected == Destination.SONGS && !nowPlayingOpen) {
                    GlobalSearchScreen(
                        viewModel = viewModel,
                        query = query,
                        onPlaySong = { playLibraryQueue(it) },
                        onMoreSong = { songOptionsRemoveFromPlaylist = null; songOptions = it },
                        onOpenArtist = { artist -> viewModel.updateSearchQuery(""); keyboardController?.hide(); focusManager.clearFocus(); searchExpanded = false; selectedArtistId = artist.id; selected = Destination.ARTISTS; viewModel.openArtist(artist.id) },
                        onOpenAlbum = ::openAlbum,
                        onOpenPlaylist = { playlist -> viewModel.updateSearchQuery(""); keyboardController?.hide(); focusManager.clearFocus(); searchExpanded = false; selectedPlaylistId = playlist.id; selected = Destination.PLAYLISTS; viewModel.openPlaylist(playlist.id) },
                        onOpenGenre = { genre -> searchGenreRequested = genre; homeCollection = null; selected = Destination.GENRES; viewModel.updateSearchQuery("") },
                        onClear = { viewModel.updateSearchQuery("") },
                    )
                } else if (searchExpanded && query.isBlank() && !nowPlayingOpen && selected != Destination.SETTINGS) {
                    SearchLandingScreen(
                        recentSearches = recentSearches,
                        recentSongs = recentlyPlayedSongs,
                        recentArtists = recentlyPlayedArtists,
                        onClearRecentSearches = { recentSearches = emptyList(); searchPreferences.edit().remove("recent").apply() },
                        onRemoveRecentSearch = { term -> recentSearches = recentSearches.filterNot { it == term }; searchPreferences.edit().putString("recent", recentSearches.joinToString("\u001f")).apply() },
                        onSelectSearch = { term -> keyboardController?.hide(); focusManager.clearFocus(); viewModel.updateSearchQuery(term); homeCollection = null; selected = Destination.SONGS; searchExpanded = false; searchBarVisible = true },
                        onSelectDestination = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.updateSearchQuery("")
                            homeCollection = null
                            selected = it
                            searchExpanded = false
                            searchBarVisible = true
                        },
                        onPlaySong = { playLibraryQueue(it) },
                        onOpenArtist = { summary -> selectedArtistId = summary.artist.id; viewModel.openArtist(summary.artist.id); selected = Destination.ARTISTS; searchExpanded = false },
                        onOpenAlbum = { title, artist -> viewModel.loadAlbumSummary(title, artist) { summary -> if (summary != null) { openAlbum(summary); searchExpanded = false } } },
                    )
                } else if (homeCollection != null) {
                    val collection = homeCollection!!
                    val collectionSongs = when (collection) {
                        "Más reproducidas" -> mostPlayedSongs
                        "En bucle" -> viewModel.mostRepeated.value
                        "Fijadas" -> viewModel.pinnedSongs.value
                        "Canciones agregadas recientemente" -> recentlyAddedSongs
                        "Me gusta" -> favorites
                        "Historial", "Tu pasado" -> recentlyPlayedSongs
                        "Para ti ahora" -> (mostPlayedSongs + recentlyPlayedSongs + favorites).distinctBy(Song::id).take(30)
                        "Ajustado al momento" -> (if (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) in 5..11) recentlyPlayedSongs else mostPlayedSongs).distinctBy(Song::id).take(30)
                        "Redescubre" -> rediscoverSongs
                        else -> emptyList()
                    }
                    when (collection) {
                    "Artistas recientes", "Mejores artistas" -> HomeArtistCollectionScreen(
                        title = collection,
                        subtitle = if (collection == "Mejores artistas") "Artistas que más escuchas" else "Artistas que has escuchado recientemente",
                        artists = if (collection == "Mejores artistas") bestArtists else recentlyPlayedArtists,
                        onBack = { homeCollection = null },
                        onOpenArtist = { artist -> homeCollection = null; selectedArtistId = artist.artist.id; viewModel.openArtist(artist.artist.id); selected = Destination.ARTISTS },
                        onPrefetch = { artist -> viewModel.prefetchArtistMetadata(artist.artist.id, artist.artist.name) },
                    )
                    "Mejores álbumes" -> HomeAlbumCollectionScreen(
                        albums = bestAlbums,
                        onBack = { homeCollection = null },
                        onOpen = { openAlbum(it) },
                        onPlay = { album -> viewModel.playSongsForAlbum(album) { songs -> if (songs.isNotEmpty()) playQueue(songs, songs.first(), "REPRODUCIENDO DESDE ÁLBUM", album.albumTitle) } },
                        onMore = ::showAlbumActions,
                    )
                    else -> HomeSongCollectionScreen(
                        title = collection,
                        songs = collectionSongs,
                        onBack = { homeCollection = null },
                        onPlay = { song -> playQueue(collectionSongs, song, "REPRODUCIENDO DESDE COLECCIÓN", collection) },
                        onMore = { songOptionsRemoveFromPlaylist = null; songOptions = it },
                    )
                    }
                } else if (selectedPlaylistId != null) {
                    playlists.firstOrNull { it.id == selectedPlaylistId }?.let { playlist ->
                        PlaylistDetailScreen(playlist, playlistSongs, onBack = { selectedPlaylistId = null }, onExport = {
                            if (playlistSongs.isNotEmpty()) {
                                pendingPlaylistExport = playlist.name to playlistSongs.toList()
                                playlistExportPicker.launch("${playlist.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_")}.m3u")
                            } else screenScope.launch { snackbarHostState.showSnackbar("Esta lista no tiene canciones para exportar") }
                        }, onPlaySong = { song -> playQueue(playlistSongs, song, "REPRODUCIENDO DESDE LISTA", playlist.name) }, onPlayAll = { playlistSongs.firstOrNull()?.let { playQueue(playlistSongs, it, "REPRODUCIENDO DESDE LISTA", playlist.name) } }, onShuffle = { val shuffled = playlistSongs.shuffled(); shuffled.firstOrNull()?.let { playQueue(shuffled, it, "REPRODUCIENDO DESDE LISTA", playlist.name) } }, onMoreSong = { song -> songOptionsRemoveFromPlaylist = { viewModel.removeSongFromPlaylist(playlist.id, song.id) }; songOptions = song }, onRemove = { viewModel.removeSongFromPlaylist(playlist.id, it.id) })
                    }
                } else if (selectedArtistId != null && selectedAlbum == null) {
                    var artistMenuOpen by remember { mutableStateOf(false) }
                    var artistAddTagOpen by remember { mutableStateOf(false) }
                    val orderedSongsForPlayback = remember(artistDetailUiState.songs) {
                        artistDetailUiState.songs.map(ArtistSongItem::song)
                    }
                    ArtistDetailScreen(
                        uiState = artistDetailUiState,
                        onBack = { selectedArtistId = null },
                        onArtistMenuClick = { artistMenuOpen = true },
                        onPlayAll = {
                            orderedSongsForPlayback.firstOrNull()?.let { first ->
                                playQueue(orderedSongsForPlayback, first, "REPRODUCIENDO DESDE ARTISTA", artistDetailUiState.artistName)
                            }
                        },
                        onShuffleAll = {
                            val shuffled = orderedSongsForPlayback.shuffled()
                            shuffled.firstOrNull()?.let { first -> playQueue(shuffled, first, "REPRODUCIENDO DESDE ARTISTA", artistDetailUiState.artistName) }
                        },
                        onToggleBioExpanded = viewModel::toggleArtistBioExpanded,
                        onRetryBio = viewModel::retryArtistBio,
                        onAlbumClick = { albumItem ->
                            val summary = albumItem.toAlbumSummary()
                            selectedAlbum = summary
                            albumFullView = false
                            viewModel.openAlbumFromTracks(summary, albumItem.tracks)
                        },
                        onAlbumMenuClick = { albumItem ->
                            showAlbumActions(albumItem.toAlbumSummary())
                        },
                        onSingleClick = { singleItem ->
                            val summary = singleItem.toAlbumSummary()
                            selectedAlbum = summary
                            albumFullView = false
                            viewModel.openAlbumFromTracks(summary, singleItem.tracks)
                        },
                        onSingleMenuClick = { singleItem ->
                            showAlbumActions(singleItem.toAlbumSummary())
                        },
                        onSongClick = { songItem ->
                            playQueue(orderedSongsForPlayback, songItem.song, "REPRODUCIENDO DESDE ARTISTA", artistDetailUiState.artistName)
                        },
                        onSongMenuClick = { songItem ->
                            songOptionsRemoveFromPlaylist = null
                            songOptions = songItem.song
                        },
                        onAppearsInAlbumClick = { appearsInItem ->
                            openAlbum(appearsInItem.toAlbumSummary())
                        },
                        onAppearsInMenuClick = { appearsInItem ->
                            showAlbumActions(appearsInItem.toAlbumSummary())
                        },
                        onSelectSection = viewModel::selectArtistSection,
                        onSelectGenreFilter = viewModel::selectArtistGenreFilter,
                        onChangeSongSort = viewModel::setArtistSongSort,
                        onChangeAlbumSort = viewModel::setArtistAlbumSort,
                        onAddTagClick = { artistAddTagOpen = true },
                        onSimilarArtistClick = { name ->
                            viewModel.loadArtistsByDisplay(name) { matches ->
                                matches.firstOrNull()?.let { match ->
                                    selectedArtistId = match.id
                                    viewModel.openArtist(match.id)
                                }
                            }
                        },
                        onOpenBioSource = { url ->
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                    )
                    ArtistDetailActionModals(
                        uiState = artistDetailUiState,
                        playlists = playlists,
                        photoOptions = artistPhotoOptions,
                        photoSearchRunning = artistPhotoSearchRunning,
                        actionsOpen = artistMenuOpen,
                        isPinned = artistDetailUiState.artistId?.let { it in viewModel.pinnedArtistIds.collectAsStateWithLifecycle().value } == true,
                        onTogglePinned = { id -> viewModel.setArtistPinned(id, id !in viewModel.pinnedArtistIds.value) },
                        onDismissActions = { artistMenuOpen = false },
                        addTagOpen = artistAddTagOpen,
                        onDismissAddTag = { artistAddTagOpen = false },
                        onShufflePlay = {
                            val shuffled = orderedSongsForPlayback.shuffled()
                            shuffled.firstOrNull()?.let { first -> playQueue(shuffled, first, "REPRODUCIENDO DESDE ARTISTA", artistDetailUiState.artistName) }
                        },
                        onPlayNext = { playbackViewModel.addToQueue(orderedSongsForPlayback, true) },
                        onEnqueue = { playbackViewModel.addToQueue(orderedSongsForPlayback, false) },
                        onAddToPlaylist = { playlistId -> viewModel.addSongsToPlaylist(playlistId, orderedSongsForPlayback) },
                        onPickPhoto = { artist -> pendingArtistPhoto = artist.id; photoPicker.launch(arrayOf("image/*")) },
                        onSearchPhotos = viewModel::searchArtistPhotos,
                        onSelectPhoto = { option -> artistDetailUiState.artistId?.let { viewModel.chooseOnlineArtistPhoto(it, option) } },
                        onChangeSongSort = viewModel::setArtistSongSort,
                        onChangeAlbumSort = viewModel::setArtistAlbumSort,
                        onAddTag = { tag -> artistDetailUiState.artistId?.let { viewModel.addArtistTag(it, tag) } },
                        onRemoveTag = { tag -> artistDetailUiState.artistId?.let { viewModel.removeArtistTag(it, tag) } },
                    )
                } else if (selectedAlbum != null) {
                    AnimatedContent(
                        targetState = albumFullView,
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        transitionSpec = {
                            if (targetState) {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 14 } + fadeIn(tween(190)) + androidx.compose.animation.scaleIn(initialScale = .985f, animationSpec = tween(240, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 24 } + fadeOut(tween(130)) + androidx.compose.animation.scaleOut(targetScale = .992f, animationSpec = tween(170)))
                            } else {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 14 } + fadeIn(tween(190)) + androidx.compose.animation.scaleIn(initialScale = .985f, animationSpec = tween(240, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { it / 24 } + fadeOut(tween(130)) + androidx.compose.animation.scaleOut(targetScale = .992f, animationSpec = tween(170)))
                            }
                        },
                        label = "albumPreviewToFull",
                    ) { fullView ->
                        AlbumDetailScreen(
                            viewModel = viewModel,
                            album = selectedAlbum!!,
                            songs = albumSongs,
                            description = albumDescription,
                            fullView = fullView,
                            onViewFull = { albumFullView = true },
                            onViewPreview = { albumFullView = false },
                            onOpenOtherAlbum = ::openAlbum,
                            onMoreOtherAlbum = ::showAlbumActions,
                            onMoreAlbum = { showAlbumActions(selectedAlbum!!) },
                            onBack = { if (albumFullView) albumFullView = false else selectedAlbum = null },
                            onPlay = { song -> playQueue(albumSongs, song, "REPRODUCIENDO DESDE ÁLBUM", selectedAlbum?.albumTitle.orEmpty()) },
                            onMore = { songOptionsRemoveFromPlaylist = null; songOptions = it },
                            onOpenArtist = { artistName ->
                                viewModel.loadArtistsByDisplay(artistName) { matches ->
                                    matches.firstOrNull()?.let { artist ->
                                        selectedAlbum = null
                                        selectedArtistId = artist.id
                                        selected = Destination.ARTISTS
                                        viewModel.openArtist(artist.id)
                                    }
                                }
                            },
                        )
                    }
                } else {
                    AnimatedContent(
                        targetState = selected,
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        transitionSpec = {
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 14 } + fadeIn(tween(190)) + androidx.compose.animation.scaleIn(initialScale = .985f, animationSpec = tween(240, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 24 } + fadeOut(tween(130)) + androidx.compose.animation.scaleOut(targetScale = .992f, animationSpec = tween(170)))
                        },
                        label = "libraryScreenTransition",
                    ) { destination ->
                        val sectionScaleKey = when (destination) {
                            Destination.ALBUMS -> "albums"
                            Destination.SONGS -> "songs"
                            Destination.PLAYLISTS -> "playlists"
                            Destination.ARTISTS -> "artists"
                            Destination.GENRES -> "genres"
                            else -> null
                        }
                        val destinationDensity = LocalDensity.current
                        val sectionScale = remember(destination, homeCustomizationRevision) {
                            sectionScaleKey?.let { homeCustomizationPreferences.getFloat("scale_$it", 1f) } ?: 1f
                        }
                        CompositionLocalProvider(LocalDensity provides Density(destinationDensity.density * sectionScale, destinationDensity.fontScale)) {
                        when (destination) {
                        Destination.HOME -> HomeScreen(userName, profilePhotoUri, hasVisitedBefore, homeCustomizationRevision, viewModel, onChooseProfilePhoto = { pendingProfilePhoto = true; photoPicker.launch(arrayOf("image/*")) }, onPlayMix = { songs -> songs.firstOrNull()?.let { playQueue(songs, it) } }, onShuffle = { viewModel.playAllSongs { songs -> if (songs.isNotEmpty()) { val shuffled = songs.shuffled(); playQueue(shuffled, shuffled.first()) } } }, onOpenStatistics = { selected = Destination.STATISTICS }, onOpenPlaylists = { selected = Destination.PLAYLISTS }, onOpenPlaylist = { playlist -> selectedPlaylistId = playlist.id; viewModel.openPlaylist(playlist.id) }, onOpenFavorites = { selected = Destination.FAVORITES }, onOpenAlbums = { selected = Destination.ALBUMS }, onOpenAlbum = ::openAlbum, onMoreAlbum = ::showAlbumActions, onOpenArtist = { artist -> selectedArtistId = artist.artist.id; viewModel.openArtist(artist.artist.id); selected = Destination.ARTISTS }, onOpenPinnedArtist = { id -> selectedArtistId = id; selected = Destination.ARTISTS; viewModel.openArtist(id) }, onOpenArtistList = { selected = Destination.ARTISTS }, onOpenSongs = { selected = Destination.SONGS }, onOpenGenres = { selected = Destination.GENRES }, onOpenHomeCollection = { homeCollection = it }, onOpenSleepTimer = { sleepTimerDialogOpen = true }, onCancelSleepTimer = playbackViewModel::cancelSleepTimer)
                        Destination.SONGS -> SongsScreen(viewModel, songCardRelief, onPlay = { loadedSongs, song -> playQueue(loadedSongs, song) }, onCreatePlaylist = { playlistDialog = true }, onMore = { songOptionsRemoveFromPlaylist = null; songOptions = it }, onShuffle = { viewModel.playAllSongs { songs -> if (songs.isNotEmpty()) { val shuffled = songs.shuffled(); playQueue(shuffled, shuffled.first()) } } }, onSwipeEnqueue = ::enqueueWithUndo)
                        Destination.ALBUMS -> AlbumsScreen(
                            viewModel,
                            onOpenAlbum = ::openAlbum,
                            onMoreAlbum = ::showAlbumActions,
                        )
                        Destination.ARTISTS -> ArtistsScreen(viewModel, onPlaySongId = { id -> viewModel.loadSong(id) { song -> song?.let { playQueue(listOf(it), it, "REPRODUCIENDO DESDE TU WRAPPED", "Tus canciones principales") } } }, onOpenArtist = { artist ->
                            selectedArtistId = artist.artist.id
                            viewModel.openArtist(artist.artist.id)
                        })
                        Destination.GENRES -> GenresScreen(viewModel, onPlay = ::playQueue, onMore = { songOptionsRemoveFromPlaylist = null; songOptions = it }, initialGenre = searchGenreRequested)
                        Destination.PLAYLISTS -> PlaylistsScreen(viewModel, onCreate = { playlistDialog = true }, onImport = { playlistImportPicker.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/csv", "text/plain", "application/octet-stream")) }, onOpenFavorites = { selected = Destination.FAVORITES }, onOpenHistory = { selected = Destination.STATISTICS }, onPickArtwork = { playlist -> pendingPlaylistPhoto = playlist.id; photoPicker.launch(arrayOf("image/*")) }, onDeletePlaylist = viewModel::deletePlaylist, onOpenPlaylist = { playlist ->
                            selectedPlaylistId = playlist.id
                            viewModel.openPlaylist(playlist.id)
                        })
                        Destination.FAVORITES -> FavoritesScreen(viewModel, onPlay = { song -> playQueue(favorites, song, "REPRODUCIENDO DESDE FAVORITOS", "Tus me gusta") }, onMore = { songOptionsRemoveFromPlaylist = null; songOptions = it })
                        Destination.STATISTICS -> StatisticsScreen(viewModel, onPlaySongId = { id -> viewModel.loadSong(id) { song -> song?.let { playQueue(listOf(it), it, "REPRODUCIENDO DESDE TU WRAPPED", "Tus canciones principales") } } })
                        Destination.SETTINGS -> SettingsHub(
                            viewModel = viewModel,
                            playbackViewModel = playbackViewModel,
                            playback = playback,
                            settings = playerSettings,
                            language = appLanguage,
                            onLanguageChange = { appLanguage = it; context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putString("language", it).apply() },
                            songCardRelief = songCardRelief,
                            monthlyPlaylistEnabled = monthlyPlaylistEnabled,
                            onMonthlyPlaylistEnabledChange = { enabled -> monthlyPlaylistEnabled = enabled; context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE).edit().putBoolean("monthly_listening_playlist", enabled).apply() },
                            onSongCardReliefChange = { enabled -> songCardRelief = enabled; context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putBoolean("song_card_relief", enabled).apply() },
                            onMiniSkipChange = playbackViewModel::setMiniPlayerSkipButtons,
                            onBackButtonChange = playbackViewModel::setPlayerBackButton,
                            onStartSleepTimer = playbackViewModel::startSleepTimer,
                            onCancelSleepTimer = playbackViewModel::cancelSleepTimer,
                            onScan = ::requestMediaScan,
                            onAddFolder = { treeLauncher.launch(primaryStorageInitialUri()) },
                            onExcludeFolder = { excludeTreeLauncher.launch(primaryStorageInitialUri()) },
                            onHomeCustomizationChanged = { homeCustomizationRevision++ },
                            requestedPage = settingsPageRequested,
                            onRequestedPageConsumed = { settingsPageRequested = null },
                            onPageChanged = { settingsPageActive = it },
                            onBackFromAbout = { settingsPageRequested = null; settingsPageActive = null; selected = previousDestination },
                            playerStyle = playerStyle,
                            onPlayerStyleChange = { style ->
                                playerStyle = style
                                context.getSharedPreferences("beatlyd_player_style", android.content.Context.MODE_PRIVATE)
                                    .edit().putString("style", style.tag).apply()
                            },
                        )
                    } }
                        }
                    }
                }
            }
            }
        }
    }

    }
    val goAlbumAction: () -> Unit = {
        playback.songId?.let { id -> viewModel.loadSong(id) { song ->
            song?.albumTitle?.takeIf(String::isNotBlank)?.let { title -> viewModel.loadAlbumSummary(title, song.albumArtistDisplay ?: song.artistDisplay) { summary ->
                if (summary != null) { selectedAlbum = summary; viewModel.openAlbum(summary); nowPlayingOpen = false }
            } }
        } }
    }
    val goArtistAction: () -> Unit = {
        playback.songId?.let { id ->
            viewModel.loadSong(id) { song ->
                if (song != null) {
                    val firstOnly = context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE).getBoolean("first_artist_only", false)
                    viewModel.resolveSongArtistsForNavigation(
                        song = song,
                        firstOnly = firstOnly,
                        onSingle = { artist ->
                            selectedArtistId = artist.id
                            viewModel.openArtist(artist.id)
                            selected = Destination.ARTISTS
                            nowPlayingOpen = false
                        },
                        onMultiple = {
                            playerArtistPickerOpen = true
                        },
                    )
                }
            }
        }
    }
    val deleteCurrentAction: () -> Unit = {
        val id = playback.songId
        val uri = playback.sourceUri?.let(Uri::parse)
        if (id != null && uri != null) runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val request = android.provider.MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                pendingDeleteSongIds = listOf(id)
                deleteRequestLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
            } else {
                context.contentResolver.delete(uri, null, null)
                viewModel.forgetSong(id)
            }
        }
    }
    var probedSongHeader by remember(currentSong?.id) {
        mutableStateOf<Pair<Long, Triple<String?, Int?, Int?>>?>(null)
    }
    LaunchedEffect(currentSong?.id, playerSettings.showSongData) {
        val song = currentSong
        if (song != null && playerSettings.showSongData && (song.bitrate == null || song.sampleRate == null || song.mimeType.isNullOrBlank())) {
            val probed = probeSongTechnicalHeader(context, song)
            probedSongHeader = song.id to probed
        }
    }
    val qualityLabel = remember(currentSong?.id, currentSong?.mimeType, currentSong?.bitrate, currentSong?.sampleRate, playback.sourceUri, probedSongHeader) {
        val probed = probedSongHeader?.takeIf { it.first == currentSong?.id }?.second
        formatSongTechnicalDataLabel(currentSong, playback.sourceUri, probed)
    }
    if (playback.songId != null || nowPlayingOpen) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val dismissThresholdPx = with(density) { 88.dp.toPx() }
        val dragAnimation = remember { androidx.compose.animation.core.Animatable(0f) }
        val playerDragScope = rememberCoroutineScope()
        var playerDragOffset by remember { mutableFloatStateOf(0f) }
        var nowPlayingAtTop by remember { mutableStateOf(true) }
        val nowPlayingNestedScroll = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (playerDragOffset > 0f && source == NestedScrollSource.UserInput) {
                        val next = (playerDragOffset + available.y).coerceAtLeast(0f)
                        val consumedY = next - playerDragOffset
                        playerDragOffset = next
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput && nowPlayingAtTop && available.y > 0f) {
                        playerDragOffset = (playerDragOffset + available.y).coerceAtLeast(0f)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                    if (playerDragOffset > 0f) {
                        if (playerDragOffset > dismissThresholdPx || available.y > 1400f) {
                            nowPlayingOpen = false
                            playerDragOffset = 0f
                        } else {
                            dragAnimation.snapTo(playerDragOffset)
                            dragAnimation.animateTo(0f, androidx.compose.animation.core.spring(stiffness = 520f)) {
                                playerDragOffset = value
                            }
                        }
                        return available
                    }
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }
        AnimatedVisibility(
            visible = nowPlayingOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize().clipToBounds(),
        ) {
            CompositionLocalProvider(LocalBeatlydAnimatedVisibilityScope provides this) {
            Box(
                Modifier.fillMaxSize().beatlydSharedElement("player-container")
                    .graphicsLayer { translationY = playerDragOffset }
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .nestedScroll(nowPlayingNestedScroll)
                    .pointerInput(playback.songId, nowPlayingAtTop) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                if (nowPlayingAtTop && (dragAmount > 0f || playerDragOffset > 0f)) {
                                    playerDragOffset = (playerDragOffset + dragAmount).coerceAtLeast(0f)
                                    change.consume()
                                }
                            },
                            onDragEnd = {
                                if (playerDragOffset > dismissThresholdPx) {
                                    nowPlayingOpen = false
                                    playerDragOffset = 0f
                                } else if (playerDragOffset > 0f) {
                                    playerDragScope.launch {
                                        dragAnimation.snapTo(playerDragOffset)
                                        dragAnimation.animateTo(0f, androidx.compose.animation.core.spring(stiffness = 520f)) { playerDragOffset = value }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (playerDragOffset > 0f) {
                                    playerDragScope.launch {
                                        dragAnimation.snapTo(playerDragOffset)
                                        dragAnimation.animateTo(0f, androidx.compose.animation.core.spring(stiffness = 520f)) { playerDragOffset = value }
                                    }
                                }
                            },
                        )
                    },
            ) {
                CompositionLocalProvider(LocalLyricsBlur provides playerSettings.lyricsBlur, LocalPerformanceMode provides playerSettings.performanceMode, LocalLyricsParagraphMode provides playerSettings.lyricsParagraphMode) {
                val livePlayback by playbackViewModel.state.collectAsStateWithLifecycle()
                BeatlydNowPlayingScreen(
                    state = BeatlydNowPlayingUiState(
                        songId = playback.songId,
                        title = currentSong?.title ?: playback.title,
                        artist = currentSong?.artistDisplay ?: playback.artist,
                        album = currentSong?.albumTitle ?: playback.album,
                        artworkUri = downloadedArtwork?.takeIf { it.first == playback.songId }?.second ?: currentSong?.artworkUri ?: playback.artworkUri,
                        sourceUri = playback.sourceUri,
                        positionMs = livePlayback.positionMs,
                        durationMs = playback.durationMs,
                        isPlaying = playback.isPlaying,
                        hasNext = playback.hasQueue,
                        hasPrevious = playback.hasQueue,
                        isFavorite = favorites.any { it.id == playback.songId },
                        repeatMode = com.beatlyd.presentation.library.RepeatMode.fromPlayer(playback.repeatMode),
                        shuffleEnabled = playback.shuffleEnabled,
                        qualityLabel = qualityLabel,
                        showSongData = playerSettings.showSongData,
                        lyricsAlignment = playerSettings.lyricsAlignment,
                        lyricsParagraphMode = playerSettings.lyricsParagraphMode,
                        lyricsText = lyricsText,
                        lyricsLookupRunning = lyricsLookupRunning,
                        style = playerStyle,
                        coverSizePercent = playerSettings.coverSizePercent,
                        showAnimatedArtwork = playerSettings.showVideoArtwork && !playerSettings.performanceMode,
                        showVolumeSlider = playerSettings.showVolumeSlider,
                        spotifyCanvasEnabled = playerSettings.spotifyCanvasEnabled && !playerSettings.performanceMode,
                        spotifySpDcCookie = playerSettings.spotifySpDcCookie,
                        sourceLabel = playback.sourceLabel,
                        sourceName = playback.sourceName,
                        artists = nowPlayingArtists,
                        queueSongs = playbackViewModel.currentQueue(),
                        relatedSongs = ytmRelatedSongs,
                    ),
                    actions = NowPlayingActions(
                        onToggle = playbackViewModel::togglePlayPause,
                        onSeek = playbackViewModel::seekTo,
                        onPrevious = playbackViewModel::skipPrevious,
                        onNext = playbackViewModel::skipNext,
                        onToggleFavorite = { playback.songId?.let(viewModel::toggleFavorite) },
                        onCycleRepeat = playbackViewModel::cycleRepeatMode,
                        onToggleShuffle = playbackViewModel::toggleShuffle,
                        onOpenSleepTimer = { sleepTimerDialogOpen = true },
                        onOpenQueue = { queueDialogSongs = playbackViewModel.currentQueue(); queueDialogOpen = true },
                        onOpenCast = { castSheetOpen = true },
                        onShare = { playback.songId?.let { id -> viewModel.loadSong(id) { shareActionsSong = it } } },
                        onOpenEqualizer = { nowPlayingOpen = false; equalizerOpen = true },
                        onMore = { playerMoreMenuOpen = true },
                        onBack = { nowPlayingOpen = false },
                        onGoAlbum = goAlbumAction,
                        onGoArtist = goArtistAction,
                        onNavigateToArtist = { artistId ->
                            selectedArtistId = artistId
                            viewModel.openArtist(artistId)
                            selected = Destination.ARTISTS
                            nowPlayingOpen = false
                        },
                        onEditLyrics = { currentSong?.let { songLyricsBeingEdited = it } },
                        onFindLyrics = {
                            playback.songId?.let { id ->
                                viewModel.findLyrics(id, playback.title, playback.artist, playback.album, playback.durationMs)
                            }
                        },
                        onSaveLyrics = { text ->
                            playback.songId?.let { id -> viewModel.saveLyrics(id, text) }
                        },
                        onPlaySong = { song -> playbackViewModel.playQueue(ytmRelatedSongs, song.id, "ARTISTA", playback.artist) },
                        onSelectStyle = { style ->
                            playerStyle = style
                            context.getSharedPreferences("beatlyd_player_style", android.content.Context.MODE_PRIVATE).edit().putString("style", style.tag).apply()
                        },
                        onSetCoverSizePercent = playbackViewModel::setCoverSizePercent,
                    ),
                    onAtTopChanged = { nowPlayingAtTop = it },
                )
                }
            }
            }
        }
    }

    if (playerMoreMenuOpen) ModalBottomSheet(
        onDismissRequest = { playerMoreMenuOpen = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .96f),
        scrimColor = Color.Black.copy(alpha = .48f),
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * .78f)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SongArtwork(
                    playback.sourceUri,
                    downloadedArtwork?.takeIf { it.first == playback.songId }?.second ?: playback.artworkUri,
                    Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                    thumbnailPx = 160,
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(playback.title, modifier = Modifier.clickable(onClick = { playerMoreMenuOpen = false; goAlbumAction() }), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(playback.artist, modifier = Modifier.clickable(onClick = { playerMoreMenuOpen = false; goArtistAction() }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { playback.songId?.let(viewModel::toggleFavorite) }) {
                    Icon(
                        if (favorites.any { it.id == playback.songId }) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (favorites.any { it.id == playback.songId }) "Quitar de me gusta" else "Me gusta",
                        tint = if (favorites.any { it.id == playback.songId }) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tamaño de carátula · ${playerSettings.coverSizePercent}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Pequeña" to 68, "Normal" to 85, "Grande" to 100).forEach { (label, pct) ->
                        val selectedChip = kotlin.math.abs(playerSettings.coverSizePercent - pct) <= 6
                        FilterChip(
                            selected = selectedChip,
                            onClick = { playbackViewModel.setCoverSizePercent(pct) },
                            label = { Text(label) },
                        )
                    }
                }
                Slider(
                    value = playerSettings.coverSizePercent.toFloat(),
                    onValueChange = { playbackViewModel.setCoverSizePercent(it.toInt()) },
                    valueRange = 62f..100f,
                )
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.PlayCircleOutline, "Reproducir a continuación", { currentSong?.let { playbackViewModel.addToQueue(listOf(it), true) }; playerMoreMenuOpen = false })
            PlayerAction(Icons.AutoMirrored.Outlined.QueueMusic, "Agregar a la cola", { currentSong?.let { playbackViewModel.addToQueue(listOf(it), false) }; playerMoreMenuOpen = false })
            PlayerAction(Icons.AutoMirrored.Outlined.QueueMusic, "Ver cola de reproducción", { queueDialogSongs = playbackViewModel.currentQueue(); queueDialogOpen = true; playerMoreMenuOpen = false })
            PlayerAction(Icons.Outlined.Cast, "Control de Chromecast", { castSheetOpen = true; playerMoreMenuOpen = false })
            PlayerAction(Icons.Outlined.Bedtime, "Temporizador de reposo", { playerMoreMenuOpen = false; sleepTimerDialogOpen = true })
            PlayerAction(Icons.Outlined.PlaylistAdd, "Agregar a lista de reproducción", { playerMoreMenuOpen = false; playback.songId?.let { id -> viewModel.loadSong(id) { songOptions = it } } })
            PlayerAction(if (currentSong?.isPinned == true) Icons.Filled.Favorite else Icons.Outlined.PushPin, if (currentSong?.isPinned == true) "Quitar fijado al inicio" else "Fijar al inicio", { currentSong?.let { viewModel.setSongPinned(it.id, !it.isPinned) }; playerMoreMenuOpen = false })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.Album, "Ir al álbum", onClick = { playerMoreMenuOpen = false; goAlbumAction() })
            PlayerAction(Icons.Outlined.PersonOutline, "Ir al artista", onClick = { playerMoreMenuOpen = false; goArtistAction() })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.Edit, "Editar información", { playerMoreMenuOpen = false; playback.songId?.let { id -> viewModel.loadSong(id) { songBeingEdited = it } } })
            PlayerAction(Icons.Outlined.MusicNote, "Editar letras", { playerMoreMenuOpen = false; currentSong?.let { songLyricsBeingEdited = it } })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(
                if (currentSong?.isBlacklisted == true) Icons.Outlined.LibraryAddCheck else Icons.Outlined.Block,
                if (currentSong?.isBlacklisted == true) "Quitar de lista negra" else "Lista negra",
                { currentSong?.let { viewModel.setSongBlacklisted(it.id, !it.isBlacklisted) }; playerMoreMenuOpen = false },
            )
            PlayerAction(Icons.Outlined.Info, "Detalles", onClick = { playerMoreMenuOpen = false; playback.songId?.let { id -> viewModel.loadSong(id) { songDetails = it } } })
            PlayerAction(Icons.Outlined.Share, "Compartir", { playerMoreMenuOpen = false; playback.songId?.let { id -> viewModel.loadSong(id) { shareActionsSong = it } } })
            PlayerAction(Icons.Outlined.DeleteOutline, "Eliminar del dispositivo", { playerMoreMenuOpen = false; deleteCurrentAction() }, tint = MaterialTheme.colorScheme.error)
        }
    }

    if (scanState.isRunning && scanState.showProgress) ScanProgressDialog(scanState = scanState, onCancel = viewModel::cancelScan)

    val resultMessage = when {
        scanState.errorMessage != null -> scanState.errorMessage
        scanState.completed && scanState.scannedTracks == 0 && !scanState.incremental -> "No encontramos archivos de audio compatibles en las carpetas seleccionadas."
        scanState.completed && scanState.scannedTracks == 0 -> null
        scanState.completed && scanState.incremental -> "Se agregaron ${formatCount(scanState.scannedTracks)} canciones nuevas."
        scanState.completed -> "Se analizaron ${formatCount(scanState.scannedTracks)} archivos de audio. La biblioteca está actualizada."
        permissionDenied -> "No se pudo leer una carpeta. Comprueba el permiso de almacenamiento y vuelve a seleccionarla."
        else -> null
    }
    if (resultMessage != null && !scanState.isRunning && (scanState.showProgress || permissionDenied)) {
        AlertDialog(
            onDismissRequest = { permissionDenied = false; viewModel.dismissScanMessage() },
            icon = { Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(if (permissionDenied) "No se pudo abrir la carpeta" else "Biblioteca actualizada") },
            text = { Text(resultMessage) },
            confirmButton = {
                Button(onClick = { permissionDenied = false; viewModel.dismissScanMessage() }) { Text("Listo") }
            },
        )
    }

    if (playlistDialog) {
        AlertDialog(
            onDismissRequest = { playlistDialog = false; playlistName = "" },
            title = { Text("Nueva lista") },
            text = {
                TextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    singleLine = true,
                    label = { Text("Nombre de la lista") },
                )
            },
            confirmButton = {
                    Button(onClick = {
                        val queued = queueToSave
                        if (queued != null) viewModel.createPlaylist(playlistName, queued) else viewModel.createPlaylist(playlistName, songToAddOnCreate)
                        queueToSave = null; playlistDialog = false; playlistName = ""; songToAddOnCreate = null
                    }, enabled = playlistName.isNotBlank()) {
                    Text("Crear")
                }
            },
            dismissButton = { TextButton(onClick = { playlistDialog = false; playlistName = "" }) { Text("Cancelar") } },
        )
    }
    if (sleepTimerDialogOpen) ModalBottomSheet(
        onDismissRequest = { sleepTimerDialogOpen = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp).padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("REPRODUCCIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, letterSpacing = 1.5.sp)
            Text("Temporizador de reposo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            val timerTrack = MaterialTheme.colorScheme.surfaceContainerHighest
            val timerProgress = MaterialTheme.colorScheme.primary
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(190.dp)) {
                    drawArc(timerTrack, -225f, 270f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(12.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(timerProgress, -225f, 270f * (sleepTimerMinutes / 240f), false, style = androidx.compose.ui.graphics.drawscope.Stroke(12.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(sleepTimerMinutes.toInt().toString(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Text("min", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Slider(value = sleepTimerMinutes, onValueChange = { sleepTimerMinutes = it }, valueRange = 1f..240f, steps = 238)
            Text("SE DETIENE A LAS ${java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(System.currentTimeMillis() + sleepTimerMinutes.toLong() * 60_000L))}", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(listOf(5, 10, 15, 30, 45, 60, 90)) { min -> FilterChip(selected = sleepTimerMinutes.toInt() == min, onClick = { sleepTimerMinutes = min.toFloat() }, label = { Text(if (min >= 60) "${min / 60}h${if (min % 60 > 0) " ${min % 60}m" else ""}" else "${min}m") }) }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column {
                    SettingToggle("Terminar la canción actual", "No cortar a mitad de pista", sleepFinishCurrent) { sleepFinishCurrent = it }
                    androidx.compose.material3.HorizontalDivider()
                    SettingToggle("Fundido de salida", "Últimos 10 segundos", sleepFadeOut) { sleepFadeOut = it }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { playbackViewModel.cancelSleepTimer(); sleepTimerDialogOpen = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(onClick = { playbackViewModel.startSleepTimer(sleepTimerMinutes.toInt(), sleepFinishCurrent, sleepFadeOut); sleepTimerDialogOpen = false }, modifier = Modifier.weight(1f)) { Text("Iniciar reposo") }
            }
        }
    }
    if (castSheetOpen) {
        CastControlSheet(
            state = playback,
            artworkUri = downloadedArtwork?.takeIf { it.first == playback.songId }?.second ?: playback.artworkUri,
            onDismiss = { castSheetOpen = false },
            onToggle = playbackViewModel::togglePlayPause,
            onPrevious = playbackViewModel::skipPrevious,
            onNext = playbackViewModel::skipNext,
            onSeek = playbackViewModel::seekTo,
        )
    }
    if (queueDialogOpen) AlertDialog(
        onDismissRequest = { queueDialogOpen = false },
        title = { Text("Cola de reproducción · ${queueDialogSongs.size}") },
        text = {
            if (queueDialogSongs.isEmpty()) Text("La cola está vacía. Reproduce una canción para empezar.")
            else LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                itemsIndexed(queueDialogSongs, key = { index, song -> "${song.id}:$index" }) { index, song ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { playQueue(queueDialogSongs, song); queueDialogOpen = false }.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                        Column(Modifier.weight(1f)) { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { queueDialogSongs = playbackViewModel.currentQueue(); queueToSave = queueDialogSongs; playlistDialog = true; queueDialogOpen = false }) { Text("Guardar como lista") } },
        dismissButton = { Row { TextButton(onClick = { playbackViewModel.clearQueue(); queueDialogSongs = emptyList() }) { Text("Limpiar") }; TextButton(onClick = { queueDialogOpen = false }) { Text("Cerrar") } } },
    )
    if (notificationsOpen) {
        val result = releaseCheck
        val currentVersion = com.beatlyd.BuildConfig.VERSION_NAME.removePrefix("v")
        val updateAvailable = result is ReleaseCheck.Available && result.tag.removePrefix("v") != currentVersion
        ModalBottomSheet(onDismissRequest = { notificationsOpen = false }) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Actualizaciones", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                when (result) {
                    null, ReleaseCheck.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BeatlydLoadingIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("Buscando versiones nuevas…")
                    }
                    is ReleaseCheck.Error -> Text(result.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    is ReleaseCheck.Available -> if (updateAvailable) {
                        Text(result.name.ifBlank { "Beatlyd ${result.tag}" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(result.notes.ifBlank { "Hay una nueva versión disponible para Android." }, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 8, overflow = TextOverflow.Ellipsis)
                        Text("Instalada: $currentVersion  ·  Disponible: ${result.tag.removePrefix("v")}", style = MaterialTheme.typography.bodySmall)
                        if (result.apkUrl.isNullOrBlank()) Text("El borrador publicado aún no incluye el APK.", color = MaterialTheme.colorScheme.error)
                        updateInstallMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        Button(
                            enabled = !updateInstalling && !result.apkUrl.isNullOrBlank(),
                            onClick = {
                                screenScope.launch {
                                    updateInstalling = true
                                    updateInstallMessage = null
                                    val outcome = runCatching {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                                            context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                                            error("Permite instalar APK de Beatlyd en Ajustes y vuelve a tocar Actualizar.")
                                        }
                                        val apkUrl = result.apkUrl ?: error("Este release aún no incluye un APK.")
                                        val apkFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            val connection = java.net.URL(apkUrl).openConnection() as java.net.HttpURLConnection
                                            try {
                                                connection.connectTimeout = 15_000
                                                connection.readTimeout = 60_000
                                                connection.setRequestProperty("User-Agent", "Beatlyd-Android")
                                                check(connection.responseCode in 200..299) { "No se pudo descargar el APK." }
                                                val dir = java.io.File(context.cacheDir, "updates").apply { mkdirs() }
                                                java.io.File(dir, "Beatlyd-${result.tag}.apk").also { file ->
                                                    connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                                                }
                                            } finally { connection.disconnect() }
                                        }
                                        val apkUri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
                                        val installer = Intent(Intent.ACTION_VIEW).setDataAndType(apkUri, "application/vnd.android.package-archive")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(installer)
                                    }
                                    updateInstallMessage = outcome.exceptionOrNull()?.message ?: "Abriendo el instalador de Android…"
                                    updateInstalling = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (updateInstalling) "Descargando actualización…" else "Descargar e instalar") }
                    } else {
                        Text("Beatlyd está actualizado", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("Versión ${com.beatlyd.BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = { notificationsOpen = false }, modifier = Modifier.align(Alignment.End)) { Text("Cerrar") }
            }
        }
    }
    pendingCrash?.let { report ->
        AlertDialog(
            onDismissRequest = { com.beatlyd.diagnostics.CrashReportStore.clear(context); pendingCrash = null },
            title = { Text("Beatlyd detectó un cierre inesperado") },
            text = { Text("¿Quieres enviar el informe al desarrollador para ayudar a corregirlo? El informe contiene el error técnico y no se envía sin tu autorización.") },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:trinidadgarciajuliocesar@gmail.com"))
                            .putExtra(Intent.EXTRA_SUBJECT, "Informe de error de Beatlyd")
                            .putExtra(Intent.EXTRA_TEXT, report)
                        runCatching { context.startActivity(intent) }
                        com.beatlyd.diagnostics.CrashReportStore.clear(context)
                        pendingCrash = null
                    }) { Text("Correo") }
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_SUBJECT, "Informe de error de Beatlyd")
                            .putExtra(Intent.EXTRA_TEXT, report)
                        runCatching { context.startActivity(Intent.createChooser(intent, "Compartir informe")) }
                        com.beatlyd.diagnostics.CrashReportStore.clear(context)
                        pendingCrash = null
                    }) { Text("Compartir") }
                }
            },
            dismissButton = {
                TextButton(onClick = { com.beatlyd.diagnostics.CrashReportStore.clear(context); pendingCrash = null }) { Text("Ahora no") }
            },
        )
    }
    songOptions?.let { song ->
        var markedFavorite by remember(song.id) { mutableStateOf(song.isFavorite) }
        ModalBottomSheet(onDismissRequest = { songOptions = null; songOptionsRemoveFromPlaylist = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().heightIn(max = 660.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 22.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SongArtwork(song.contentUri, song.artworkUri, Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { markedFavorite = !markedFavorite; viewModel.toggleFavorite(song.id) }) {
                        AnimatedContent(targetState = markedFavorite, label = "favoriteMark") { marked ->
                            Icon(if (marked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (marked) "Quitar de favoritos" else "Me gusta",
                                tint = if (marked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AlbumActionRow(Icons.Outlined.PlayCircleOutline, "Reproducir a continuación") { playbackViewModel.addToQueue(listOf(song), true); songOptions = null }
                AlbumActionRow(Icons.Outlined.QueueMusic, "Añadir a la cola") { playbackViewModel.addToQueue(listOf(song), false); songOptions = null }
                AlbumActionRow(if (song.isPinned) Icons.Outlined.PushPin else Icons.Outlined.PushPin, if (song.isPinned) "Quitar fijado al inicio" else "Fijar al inicio") { viewModel.setSongPinned(song.id, !song.isPinned); songOptions = null }
                AlbumActionRow(Icons.Outlined.PlaylistAdd, "Crear playlist nueva") { songToAddOnCreate = song; songOptions = null; playlistDialog = true }
                if (playlists.isNotEmpty()) {
                    Text("Añadir a playlist", Modifier.padding(start = 16.dp, top = 4.dp, bottom = 3.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    playlists.forEach { playlist -> AlbumActionRow(Icons.Outlined.QueueMusic, playlist.name) { viewModel.addSongToPlaylist(playlist.id, song); songOptions = null } }
                }
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 5.dp), color = MaterialTheme.colorScheme.outlineVariant)
                AlbumActionRow(Icons.Outlined.Album, "Ir al álbum") {
                    songOptions = null
                    song.albumTitle?.takeIf(String::isNotBlank)?.let { title -> viewModel.loadAlbumSummary(title, song.albumArtistDisplay ?: song.artistDisplay) { summary -> summary?.let(::openAlbum) } }
                }
                AlbumActionRow(Icons.Outlined.PersonOutline, "Ir al artista") { songOptions = null; openSongArtist(song) }
                if (!song.albumArtistDisplay.isNullOrBlank() && !song.albumArtistDisplay.equals(song.artistDisplay, ignoreCase = true)) {
                    AlbumActionRow(Icons.Outlined.PeopleOutline, "Ver artista del álbum") {
                        songOptions = null
                        viewModel.loadArtistsByDisplay(song.albumArtistDisplay) { matches -> matches.firstOrNull()?.let { artist -> selectedArtistId = artist.id; selected = Destination.ARTISTS; viewModel.openArtist(artist.id) } }
                    }
                }
                AlbumActionRow(Icons.Outlined.FolderOpen, "Ir a la carpeta") { songOptions = null; songDetails = song }
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 5.dp), color = MaterialTheme.colorScheme.outlineVariant)
                AlbumActionRow(Icons.Outlined.Edit, "Editar etiquetas") { songOptions = null; songBeingEdited = song }
                AlbumActionRow(Icons.Outlined.MusicNote, "Editar letras") { songOptions = null; songLyricsBeingEdited = song; viewModel.loadLyrics(song.id) }
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 5.dp), color = MaterialTheme.colorScheme.outlineVariant)
                AlbumActionRow(if (song.isBlacklisted) Icons.Outlined.LibraryAddCheck else Icons.Outlined.Block, if (song.isBlacklisted) "Quitar de lista negra" else "Lista negra") { viewModel.setSongBlacklisted(song.id, !song.isBlacklisted); songOptions = null }
                songOptionsRemoveFromPlaylist?.let { removeFromPlaylist ->
                    AlbumActionRow(Icons.Outlined.RemoveCircleOutline, "Quitar de esta lista") { removeFromPlaylist(); songOptions = null; songOptionsRemoveFromPlaylist = null }
                }
                AlbumActionRow(Icons.Outlined.Info, "Detalles") { songOptions = null; songDetails = song }
                AlbumActionRow(Icons.Outlined.Share, "Compartir archivo") {
                    songOptions = null
                    shareAudioFile(context, song)
                }
                AlbumActionRow(Icons.Outlined.AutoAwesome, "Crear tarjeta para redes") { songOptions = null; shareCardSong = song }
                AlbumActionRow(Icons.Outlined.Alarm, "Establecer como tono") {
                    songOptions = null
                    if (android.provider.Settings.System.canWrite(context)) {
                        screenScope.launch {
                            val ringtoneUri = copySongToRingtones(context, song)
                            if (ringtoneUri != null) runCatching { android.media.RingtoneManager.setActualDefaultRingtoneUri(context, android.media.RingtoneManager.TYPE_RINGTONE, ringtoneUri) }
                            else android.widget.Toast.makeText(context, "No se pudo copiar el audio a Tonos", android.widget.Toast.LENGTH_LONG).show()
                        }
                    } else {
                        ringtonePendingSong = song
                        val intent = Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                        runCatching { ringtoneSettingsLauncher.launch(intent) }.onFailure { songDetails = song }
                    }
                }
                AlbumActionRow(Icons.Outlined.DeleteOutline, "Eliminar del dispositivo", MaterialTheme.colorScheme.error) {
                    songOptions = null
                    val uri = Uri.parse(song.contentUri)
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val request = android.provider.MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                            pendingDeleteSongIds = listOf(song.id)
                            deleteRequestLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                        } else {
                            val deleted = context.contentResolver.delete(uri, null, null)
                            if (deleted > 0) viewModel.forgetSong(song.id) else songDetails = song
                        }
                    }.onFailure { songDetails = song }
                }
            }
        }
    }
    shareActionsSong?.let { song ->
        ModalBottomSheet(onDismissRequest = { shareActionsSong = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SongArtwork(song.contentUri, song.artworkUri, Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                AlbumActionRow(Icons.Outlined.Share, "Compartir archivo de audio") { shareActionsSong = null; shareAudioFile(context, song) }
                AlbumActionRow(Icons.Outlined.AutoAwesome, "Crear tarjeta para redes") { shareActionsSong = null; shareCardSong = song }
            }
        }
    }
    shareCardSong?.let { song ->
        ShareCardSheet(
            song = song,
            artistArtworkUri = shareCardArtistArtwork,
            lyrics = shareLyricsDraft,
            onDismiss = { shareCardSong = null },
            onShare = { bitmap ->
                shareCardSong = null
                val uri = ShareCardRenderer.createShareUri(context, bitmap)
                if (uri != null) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artistDisplay} · Beatlyd")
                        clipData = android.content.ClipData.newUri(context.contentResolver, "Tarjeta Beatlyd", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Compartir tarjeta")) }
                }
                bitmap.recycle()
            },
            initialPositionMs = if (playback.songId == song.id) playbackViewModel.state.value.positionMs else 0L,
            onSave = { bitmap ->
                shareCardSong = null
                val safeName = "Beatlyd - ${song.title}".replace(Regex("[\\/:*?\"<>|]"), "_").take(90)
                withLegacyStorage { granted ->
                    if (!granted) bitmap.recycle()
                    else screenScope.launch {
                        val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ShareCardExport.saveImage(context, bitmap, safeName) }
                        bitmap.recycle()
                        snackbarHostState.showSnackbar(if (saved) "Guardado en Pictures/Beatlyd" else "No se pudo guardar la tarjeta")
                    }
                }
            },
            onVideo = { bitmap, start, duration ->
                shareCardSong = null
                withLegacyStorage { granted ->
                    if (!granted) bitmap.recycle()
                    else screenScope.launch {
                        val saved = ShareCardExport.saveVideo(context, bitmap, song, start, duration, "Beatlyd - ${song.title}".replace(Regex("[\\/:*?\"<>|]"), "_").take(90))
                        snackbarHostState.showSnackbar(if (saved) "Video guardado en Movies/Beatlyd" else "No se pudo crear el video")
                    }
                }
            },
        )
    }
    albumOptions?.let { album ->
        ModalBottomSheet(
            onDismissRequest = { albumOptions = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    SongArtwork(album.contentUri, album.albumId?.let(::albumArtworkUri) ?: album.artworkUri, Modifier.size(56.dp).clip(RoundedCornerShape(13.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(album.albumTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(album.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (albumActionSongs.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() }
                } else {
                    AlbumActionRow(Icons.Outlined.SkipNext, "Reproducir a continuación") {
                        playbackViewModel.addToQueue(albumActionSongs, true); albumOptions = null
                    }
                    AlbumActionRow(Icons.AutoMirrored.Outlined.QueueMusic, "Agregar a la cola") {
                        playbackViewModel.addToQueue(albumActionSongs, false); albumOptions = null
                    }
                    AlbumActionRow(Icons.Outlined.PlaylistAdd, "Agregar a lista de reproducción") {
                        albumOptions = null; albumPlaylistPickerOpen = true
                    }
                    val albumIsPinned = viewModel.pinnedAlbums.value.any { it.albumId != null && it.albumId == album.albumId || it.albumTitle == album.albumTitle && it.artistDisplay == album.artistDisplay }
                    AlbumActionRow(Icons.Outlined.PushPin, if (albumIsPinned) "Quitar álbum de Fijadas" else "Fijar álbum en Inicio") {
                        viewModel.setAlbumPinned(album, !albumIsPinned); albumOptions = null
                    }
                    androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AlbumActionRow(Icons.Outlined.PersonOutline, "Ir al artista", onClick = ::openAlbumArtist)
                    AlbumActionRow(Icons.Outlined.Edit, "Editar información") {
                        editingAlbumSongs = albumActionSongs
                        songBeingEdited = albumActionSongs.firstOrNull()
                        albumOptions = null
                    }
                    AlbumActionRow(Icons.Outlined.Share, "Compartir") {
                        val text = "${album.albumTitle} — ${album.artistDisplay}"
                        runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartir álbum")) }
                        albumOptions = null
                    }
                    androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AlbumActionRow(Icons.Outlined.DeleteOutline, "Eliminar del dispositivo", tint = MaterialTheme.colorScheme.error) {
                        albumOptions = null
                        val mediaSongs = albumActionSongs.filter { Uri.parse(it.contentUri).authority == "media" }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mediaSongs.isNotEmpty() && mediaSongs.size == albumActionSongs.size) {
                            runCatching {
                                val request = android.provider.MediaStore.createDeleteRequest(context.contentResolver, mediaSongs.map { Uri.parse(it.contentUri) })
                                pendingDeleteSongIds = mediaSongs.map(Song::id)
                                deleteRequestLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                            }.onFailure { confirmAlbumDelete = true }
                        } else confirmAlbumDelete = true
                    }
                }
            }
        }
    }
    if (albumPlaylistPickerOpen) AlertDialog(
        onDismissRequest = { albumPlaylistPickerOpen = false },
        title = { Text("Agregar a una lista") },
        text = {
            if (playlists.isEmpty()) Text("No tienes listas todavía.")
            else Column(Modifier.heightIn(max = 380.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                playlists.forEach { playlist ->
                    TextButton(onClick = { viewModel.addSongsToPlaylist(playlist.id, albumActionSongs); albumPlaylistPickerOpen = false }) {
                        Text(playlist.name, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { albumPlaylistPickerOpen = false }) { Text("Cerrar") } },
    )
    if (confirmAlbumDelete) AlertDialog(
        onDismissRequest = { confirmAlbumDelete = false },
        title = { Text("Eliminar álbum") },
        text = { Text("Se eliminarán del dispositivo las ${albumActionSongs.size} canciones de «${albumActionSongs.firstOrNull()?.albumTitle ?: "este álbum"}». Esta acción no se puede deshacer.") },
        confirmButton = {
            TextButton(onClick = {
                albumActionSongs.forEach { song ->
                    val uri = Uri.parse(song.contentUri)
                    runCatching {
                        if (uri.authority == "media") context.contentResolver.delete(uri, null, null)
                        else android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
                    }
                    viewModel.forgetSong(song.id)
                }
                confirmAlbumDelete = false
            }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirmAlbumDelete = false }) { Text("Cancelar") } },
    )
    songBeingEdited?.let { song ->
        var title by remember(song.id) { mutableStateOf(song.title) }
        var artist by remember(song.id) { mutableStateOf(song.artistDisplay) }
        var album by remember(song.id) { mutableStateOf(song.albumTitle.orEmpty()) }
        var albumArtist by remember(song.id) { mutableStateOf(song.albumArtistDisplay.orEmpty()) }
        var composer by remember(song.id) { mutableStateOf(song.composer.orEmpty()) }
        var genre by remember(song.id) { mutableStateOf(song.genreDisplay) }
        var year by remember(song.id) { mutableStateOf(song.year?.toString().orEmpty()) }
        var trackTotal by remember(song.id, editingAlbumSongs.size) { mutableStateOf(editingAlbumSongs.size.takeIf { it > 0 }?.toString().orEmpty()) }
        var discTotal by remember(song.id, editingAlbumSongs.size) { mutableStateOf(editingAlbumSongs.mapNotNull { it.discNumber }.maxOrNull()?.toString() ?: "1") }
        var releaseType by remember(song.id) { mutableStateOf("None") }
        var releaseTypeMenu by remember(song.id) { mutableStateOf(false) }
        var track by remember(song.id) { mutableStateOf(song.trackNumber?.toString().orEmpty()) }
        var disc by remember(song.id) { mutableStateOf(song.discNumber?.toString().orEmpty()) }
        var metadataSheet by remember(song.id) { mutableStateOf(false) }
        var coverSheet by remember(song.id) { mutableStateOf(false) }
        var selectedMetadata by remember(song.id) { mutableStateOf<com.beatlyd.data.metadata.SongMetadataSuggestion?>(null) }
        var selectedCover by remember(song.id) { mutableStateOf<com.beatlyd.data.metadata.ArtistPhotoOption?>(null) }
        var saving by remember(song.id) { mutableStateOf(false) }
        LaunchedEffect(song.id, editingAlbumSongs.size) {
            viewModel.loadAlbumReleaseType(editingAlbumSongs.firstOrNull()?.albumId ?: song.albumId) { releaseType = it }
        }
        androidx.compose.ui.window.Dialog(onDismissRequest = { if (!saving) { songBeingEdited = null; editingAlbumSongs = emptyList() } },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { songBeingEdited = null; editingAlbumSongs = emptyList() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Cancelar") }
                            Text("Editar información", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(230.dp).clip(RoundedCornerShape(24.dp))) {
                                    SongArtwork(song.contentUri, songArtworkDraft, Modifier.fillMaxSize(), thumbnailPx = 512)
                                    Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = { pendingSongArtwork = song.id; photoPicker.launch(arrayOf("image/*")) }, modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = .85f), CircleShape)) { Icon(Icons.Outlined.Edit, "Galería") }
                                        IconButton(onClick = { selectedCover = null; coverSheet = true; viewModel.searchSongCovers(song.id, album.ifBlank { title }, artist) }, modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = .85f), CircleShape)) { Icon(Icons.Outlined.ImageSearch, "Buscar portada") }
                                        IconButton(onClick = { songArtworkDraft = null }, modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = .85f), CircleShape)) { Icon(Icons.Outlined.DeleteOutline, "Quitar portada") }
                                    }
                                }
                            }
                            Button(onClick = {
                                selectedMetadata = null
                                metadataSheet = true
                                if (editingAlbumSongs.isEmpty()) viewModel.findSongMetadata(song.id, title, artist, song.durationMs)
                                else viewModel.findAlbumMetadata(song.id, album, albumArtist.ifBlank { artist })
                            },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Icon(Icons.Outlined.CloudDownload, null); Text("  Buscar etiquetas")
                            }
                            Text("METADATOS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.4.sp)
                            if (editingAlbumSongs.isEmpty()) OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título") }, singleLine = true)
                            OutlinedTextField(album, { album = it }, Modifier.fillMaxWidth(), label = { Text("Álbum") }, singleLine = true)
                            if (editingAlbumSongs.isEmpty()) {
                            OutlinedTextField(artist, { artist = it }, Modifier.fillMaxWidth(), label = { Text("Artista") }, singleLine = true)
                            OutlinedTextField(albumArtist, { albumArtist = it }, Modifier.fillMaxWidth(), label = { Text("Artista del álbum") }, singleLine = true)
                            OutlinedTextField(composer, { composer = it }, Modifier.fillMaxWidth(), label = { Text("Compositor(es)") }, singleLine = true)
                            OutlinedTextField(genre, { genre = it }, Modifier.fillMaxWidth(), label = { Text("Géneros") }, singleLine = true)
                            OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth(), label = { Text("Año") }, singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(track, { track = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Número de pista") }, singleLine = true)
                                OutlinedTextField(disc, { disc = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Número de disco") }, singleLine = true)
                            }
                            } else {
                                OutlinedTextField(albumArtist, { albumArtist = it }, Modifier.fillMaxWidth(), label = { Text("Artista del álbum") }, singleLine = true)
                                OutlinedTextField(composer, { composer = it }, Modifier.fillMaxWidth(), label = { Text("Compositor(es)") }, singleLine = true)
                                OutlinedTextField(genre, { genre = it }, Modifier.fillMaxWidth(), label = { Text("Géneros") }, singleLine = true)
                                OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth(), label = { Text("Año") }, singleLine = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(trackTotal, { trackTotal = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Total de pistas") }, singleLine = true)
                                    OutlinedTextField(discTotal, { discTotal = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Total de discos") }, singleLine = true)
                                }
                                Text("Estos datos y la portada se guardarán en los archivos de las ${editingAlbumSongs.size} pistas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().height(64.dp).clickable { releaseTypeMenu = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (releaseTypeMenu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                ) {
                                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Release type", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(releaseType, style = MaterialTheme.typography.bodyLarge)
                                        }
                                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Elegir tipo de lanzamiento")
                                    }
                                }
                                DropdownMenu(expanded = releaseTypeMenu, onDismissRequest = { releaseTypeMenu = false }) {
                                    listOf("None", "Album", "EP", "Single", "Compilation", "Soundtrack", "Live", "Remix", "Remix Single", "DJ-mix", "Mixtape/Street", "Demo", "Broadcast", "Other").forEach { type ->
                                        DropdownMenuItem(text = { Text(type) }, onClick = { releaseType = type; releaseTypeMenu = false })
                                    }
                                }
                            }
                        }
                    }
                    FloatingActionButton(onClick = {
                        if (!saving) {
                            val targets = editingAlbumSongs.ifEmpty { listOf(song) }
                            val artChanged = songArtworkDraft != song.artworkUri
                            val edits = targets.map { target ->
                                target.id to com.beatlyd.data.metadata.AudioTagEdit(
                                    if (editingAlbumSongs.isEmpty()) title else target.title,
                                    if (editingAlbumSongs.isEmpty()) artist else target.artistDisplay,
                                    album, albumArtist, composer,
                                    genre,
                                    year.toIntOrNull(),
                                    if (editingAlbumSongs.isEmpty()) track.toIntOrNull() else target.trackNumber,
                                    if (editingAlbumSongs.isEmpty()) disc.toIntOrNull() else target.discNumber,
                                    artChanged, songArtworkDraft,
                                    if (editingAlbumSongs.isNotEmpty()) trackTotal.toIntOrNull() else null,
                                    if (editingAlbumSongs.isNotEmpty()) discTotal.toIntOrNull() else null)
                            }
                            fun saveMetadata(writeFileTags: Boolean) {
                                saving = true
                                viewModel.saveAudioTagsBatch(edits, writeFileTags) { result ->
                                    saving = false
                                    if (result.metadataSaved == targets.size) {
                                        viewModel.saveAlbumReleaseType(editingAlbumSongs.firstOrNull()?.albumId ?: song.albumId, releaseType)
                                        songBeingEdited = null; editingAlbumSongs = emptyList()
                                    }
                                    val tagSummary = result.fileTagsWritten?.let { "Tags escritos en $it de ${targets.size} archivos." }
                                        ?: "Etiquetas de los archivos sin cambios; se guardaron los datos de Beatlyd."
                                    val message = if (result.metadataSaved == targets.size) {
                                        "Metadatos guardados en Beatlyd. $tagSummary"
                                    } else {
                                        "Metadatos de Beatlyd guardados en ${result.metadataSaved} de ${targets.size} pistas. $tagSummary"
                                    }
                                    screenScope.launch { snackbarHostState.showSnackbar(message) }
                                }
                            }
                            requestTagAccess(
                                targets,
                                action = { saveMetadata(true) },
                                onDenied = { saveMetadata(false) },
                            )
                        }
                    }, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp), shape = RoundedCornerShape(18.dp)) {
                        if (saving) BeatlydLoadingIndicator(Modifier.size(22.dp)) else Icon(Icons.Outlined.Save, "Guardar cambios")
                    }
                }
            }
            if (metadataSheet) ModalBottomSheet(onDismissRequest = { metadataSheet = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Elegir fuente de metadatos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    val options = metadataSuggestion?.takeIf { it.first == song.id }?.second.orEmpty()
                    Text("${options.size} resultados · Deezer, TheAudioDB y MusicBrainz", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (metadataLookupRunning) BeatlydLoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(34.dp))
                    Column(Modifier.heightIn(max = 440.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { option ->
                            val chosen = selectedMetadata == option
                            Surface(onClick = { selectedMetadata = option }, shape = RoundedCornerShape(18.dp),
                                color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (chosen) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        (option.coverUrl ?: option.releaseId?.let { "https://coverartarchive.org/release/$it/front-250" })?.let { cover ->
                                            SongArtwork(null, cover, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(option.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                            Text(listOf(option.artist, option.album, option.year?.toString().orEmpty(), option.source).filter(String::isNotBlank).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    val changes = listOfNotNull(
                                        "Título".takeIf { option.title != title }, "Artista".takeIf { option.artist != artist },
                                        "Álbum".takeIf { option.album.isNotBlank() && option.album != album },
                                        "Artista del álbum".takeIf { option.albumArtist.isNotBlank() && option.albumArtist != albumArtist },
                                        "Año".takeIf { option.year != null && option.year.toString() != year })
                                    Text(if (changes.isEmpty()) "Sin cambios" else changes.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { metadataSheet = false }) { Text("Cancelar") }
                        Button(enabled = selectedMetadata != null, onClick = {
                            selectedMetadata?.let { option ->
                                title = option.title; artist = option.artist
                                if (option.album.isNotBlank()) album = option.album
                                if (option.albumArtist.isNotBlank()) albumArtist = option.albumArtist
                                option.year?.let { year = it.toString() }
                                option.genre?.let { genre = it }
                            }
                            metadataSheet = false
                        }) { Text("Aplicar al borrador") }
                    }
                }
            }
            if (coverSheet) ModalBottomSheet(onDismissRequest = { coverSheet = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Elegir portada", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    val options = coverOptions?.takeIf { it.first == song.id }?.second.orEmpty()
                    Text("${options.size} opciones · Deezer, TheAudioDB y Cover Art Archive", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (artworkLookupRunning) BeatlydLoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(34.dp))
                    LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.heightIn(max = 420.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        gridItems(options) { option ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { selectedCover = option }) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                    SongArtwork(null, option.imageUrl, Modifier.fillMaxSize())
                                    if (selectedCover == option) Box(Modifier.fillMaxSize().border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)))
                                }
                                Text(option.source, Modifier.padding(6.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { coverSheet = false }) { Text("Cancelar") }
                        Button(enabled = selectedCover != null && !artworkLookupRunning, onClick = {
                            selectedCover?.let { option -> viewModel.stageSongCover(song.id, option.imageUrl) { uri -> if (uri != null) songArtworkDraft = uri } }
                            coverSheet = false
                        }) { Text("Usar portada") }
                    }
                }
            }
        }
    }
    songDetails?.let { original ->
        val liveFlow = remember(original.id) { viewModel.observeSong(original.id) }
        val live by liveFlow.collectAsStateWithLifecycle(initialValue = original)
        val song = live ?: original
        val info = technicalDetails?.takeIf { it.first == song.id }?.second
        val cached = viewModel.cachedExtendedTags(song.id)
        val tags = tagDetails?.tags
        fun text(value: String?) = value?.takeIf(String::isNotBlank) ?: "—"
        ModalBottomSheet(onDismissRequest = { songDetails = null }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SongArtwork(song.contentUri, song.artworkUri, Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(listOfNotNull(song.artistDisplay, song.year?.toString()).joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Formato" to (info?.codec ?: info?.mimeType ?: "—"),
                        "Frecuencia" to (info?.sampleRateHz?.let { (it / 1000.0).toString() + " kHz" } ?: "—"),
                        "Canales" to (info?.channels?.toString() ?: "—"),
                        "Tasa" to (info?.bitrateKbps?.let { "$it kb/s" } ?: "—")).forEach { (label, value) ->
                        Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                DetailSection("ARCHIVO") {
                    DetailField("Nombre del archivo", info?.fileName ?: "—")
                    DetailField("Ruta o identificador", song.contentUri)
                    Row { DetailField("Tamaño", info?.fileSizeBytes?.let(::formatFileSize) ?: "—", Modifier.weight(1f))
                        DetailField("Duración", formatDuration(song.durationMs), Modifier.weight(1f)) }
                    Row { DetailField("Fecha agregada", formatTimestamp(song.dateAddedEpochMs), Modifier.weight(1f))
                        DetailField("Última modificación", formatTimestamp(song.dateModifiedEpochMs), Modifier.weight(1f)) }
                }
                DetailSection("CARÁTULA") {
                    val art = tagDetails?.artwork
                    if (art == null) DetailField("Imagen incrustada", if (info?.embeddedArtwork == true) "Sí" else "—")
                    else Row {
                        DetailField("Dimensiones", art.width.toString() + " × " + art.height, Modifier.weight(1f))
                        DetailField("Formato", art.mime, Modifier.weight(1f))
                        DetailField("Tamaño", formatFileSize(art.bytes.toLong()), Modifier.weight(1f))
                    }
                }
                DetailSection("ETIQUETAS") {
                    DetailField("Álbum", text(song.albumTitle))
                    Row { DetailField("Artista", text(song.artistDisplay), Modifier.weight(1f))
                        DetailField("Artista del álbum", text(song.albumArtistDisplay), Modifier.weight(1f)) }
                    Row { DetailField("Género", text(song.genreDisplay), Modifier.weight(1f))
                        DetailField("Compositor", text(song.composer), Modifier.weight(1f)) }
                    Row { DetailField("Año", (song.year ?: tags?.year ?: cached.year)?.toString() ?: "—", Modifier.weight(1f))
                        DetailField("Pista", song.trackNumber?.toString() ?: "—", Modifier.weight(1f))
                        DetailField("Disco", song.discNumber?.toString() ?: "—", Modifier.weight(1f)) }
                    DetailField("Copyright", text(tags?.copyright ?: cached.copyright))
                    DetailField("ISRC", text(tags?.isrc ?: cached.isrc))
                    DetailField("Sello", text(tags?.label ?: cached.label))
                    DetailField("UPC / código de barras", text(tags?.upc ?: cached.upc))
                }
                TextButton(onClick = { songDetails = null }, modifier = Modifier.align(Alignment.End)) { Text("Cerrar") }
            }
        }
    }
    songLyricsBeingEdited?.let { song ->
        SongLyricsEditor(
            song = song,
            initialLyrics = lyricsEditorDraft,
            isSearching = lyricsLookupRunning,
            positionMs = playbackViewModel.state.collectAsStateWithLifecycle().value.positionMs,
            onSearch = {
                screenScope.launch {
                    val found = viewModel.searchLyricsForDraft(song)
                    if (found != null) lyricsEditorDraft = found
                    else snackbarHostState.showSnackbar("No se encontraron letras")
                }
            },
            onImport = { lyricsFilePicker.launch(arrayOf("text/*", "application/octet-stream")) },
            onSave = { value -> viewModel.saveLyrics(song.id, value); songLyricsBeingEdited = null },
            onDismiss = { songLyricsBeingEdited = null },
        )
    }
    if (nameDialogOpen) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¿Cómo te llamas?") },
            text = { TextField(value = nameDraft, onValueChange = { nameDraft = it.take(40) }, singleLine = true, label = { Text("Tu nombre") }) },
            confirmButton = {
                Button(onClick = {
                    userName = nameDraft.trim()
                    context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putString("name", userName).apply()
                    nameDialogOpen = false
                }, enabled = nameDraft.isNotBlank()) { Text("Continuar") }
            },
        )
    }
    if (profileDialogOpen) {
        ModalBottomSheet(onDismissRequest = { profileDialogOpen = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Editar perfil", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ProfileAvatar(profilePhotoUri, Modifier.size(72.dp).clip(CircleShape).clickable {
                        profileDialogOpen = false; pendingProfilePhoto = true; photoPicker.launch(arrayOf("image/*"))
                    })
                    Column(Modifier.weight(1f)) {
                        Text("Foto de perfil", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { profileDialogOpen = false; pendingProfilePhoto = true; photoPicker.launch(arrayOf("image/*")) }) {
                            Icon(Icons.Outlined.ImageSearch, null); Text("  Cambiar foto")
                        }
                    }
                }
                TextField(value = nameDraft, onValueChange = { nameDraft = it.take(40) }, singleLine = true,
                    label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
                SettingToggle("Iconos del menú", "Mostrar iconos junto a las secciones", drawerIcons) { enabled ->
                    navigationPreferences.edit().putBoolean("drawer_icons", enabled).apply()
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { profileDialogOpen = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                    Button(onClick = {
                        userName = nameDraft.trim()
                        context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).edit().putString("name", userName).apply()
                        profileDialogOpen = false
                    }, modifier = Modifier.weight(1f), enabled = nameDraft.isNotBlank()) { Text("Guardar") }
                }
            }
        }
    }
    if (playerArtistPickerOpen) {
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { playerArtistPickerOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Artistas de la canción",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                if (multiArtistPickerArtists.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                        BeatlydLoadingIndicator()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        multiArtistPickerArtists.forEach { artist ->
                            val cleanName = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.name) ?: artist.name
                            val photoUri = artist.imageUri ?: artist.suggestedImageUri
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        playerArtistPickerOpen = false
                                        selectedArtistId = artist.id
                                        viewModel.openArtist(artist.id)
                                        selected = Destination.ARTISTS
                                        nowPlayingOpen = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                SongArtwork(
                                    audioUri = null,
                                    albumArtworkUri = photoUri,
                                    modifier = Modifier.size(52.dp).clip(CircleShape),
                                    thumbnailPx = 220,
                                    placeholderIcon = Icons.Outlined.PersonOutline,
                                )
                                Text(
                                    text = cleanName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
    }

private sealed interface ReleaseCheck {
    data object Loading : ReleaseCheck
    data class Available(val tag: String, val name: String, val notes: String, val pageUrl: String, val apkUrl: String?) : ReleaseCheck
    data class Error(val message: String) : ReleaseCheck
}

private suspend fun fetchLatestRelease(): ReleaseCheck = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    runCatching {
        val connection = java.net.URL("https://api.github.com/repos/JulioTrini17/Beatlyd/releases/latest")
            .openConnection() as java.net.HttpURLConnection
        try {
            connection.connectTimeout = 7000
            connection.readTimeout = 7000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Beatlyd-Android")
            if (connection.responseCode !in 200..299) error("No se pudo consultar las versiones publicadas.")
            val json = org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets")
            val apk = assets?.let { array ->
                (0 until array.length()).map { array.getJSONObject(it) }
                    .firstOrNull { it.optString("name").equals("app-release.apk", true) }
                    ?.optString("browser_download_url")
                    ?.takeIf(String::isNotBlank)
            }
            ReleaseCheck.Available(
                tag = json.optString("tag_name"),
                name = json.optString("name"),
                notes = json.optString("body"),
                pageUrl = json.optString("html_url"),
                apkUrl = apk,
            )
        } finally { connection.disconnect() }
    }.getOrElse { ReleaseCheck.Error(it.message ?: "No se pudo consultar GitHub.") }
}

@Composable
private fun LibraryHeader(
    scanState: LibraryScanState,
    hasUpdate: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onMenu: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenNotifications: () -> Unit,
    onExpandSearch: () -> Unit,
    onSubmitSearch: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(
            modifier = Modifier.weight(1f).clickable(onClick = onExpandSearch),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMenu) { Icon(Icons.Outlined.Menu, contentDescription = "Abrir menú") }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester).onFocusChanged { if (it.isFocused) onExpandSearch() },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query); keyboardController?.hide() }),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Buscar", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Cancel, contentDescription = "Limpiar búsqueda", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onOpenCast, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Outlined.Cast, contentDescription = "Conectar a Chromecast")
                }
                if (scanState.isRunning && (scanState.showProgress || scanState.progress.total > 0 || scanState.progress.processed > 0 || scanState.progress.currentFolder == "Nuevas canciones")) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 5.dp)) {
                        BeatlydLoadingIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                        Text("${formatCount(scanState.progress.processed)}${if (scanState.progress.total > 0) "/${formatCount(scanState.progress.total)}" else ""}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
        Box {
            IconButton(onClick = onOpenNotifications, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Outlined.NotificationsNone, contentDescription = if (hasUpdate) "Actualización disponible" else "Notificaciones")
            }
            if (hasUpdate) Box(Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 7.dp).size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
        }
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun SongLyricsEditor(
    song: Song,
    initialLyrics: String,
    isSearching: Boolean,
    positionMs: Long,
    onSearch: () -> Unit,
    onImport: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(song.id, initialLyrics) { mutableStateOf(initialLyrics) }
    var editing by remember(song.id, initialLyrics) { mutableStateOf(initialLyrics.isNotBlank()) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().height(LocalConfiguration.current.screenHeightDp.dp * .82f).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Cerrar editor") }
                Text("Editar letras", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SongArtwork(song.contentUri, song.artworkUri, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
                Column(Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artistDisplay, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!editing) {
                Surface(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(Icons.Outlined.ContentPaste, "Pegar del portapapeles", "Texto o .lrc"),
                            Triple(Icons.Outlined.Search, "Buscar en línea", "TTML, sincronizada o texto"),
                            Triple(Icons.Outlined.FolderOpen, "Abrir archivo", ".lrc / .ttml / .txt"),
                            Triple(Icons.Outlined.Edit, "Empezar de cero", "Escribir letras")
                        ).forEachIndexed { index, (icon, label, description) ->
                            Surface(onClick = {
                                when (index) {
                                    0 -> {
                                        val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                        if (text.isNotBlank()) { draft = text; editing = true }
                                    }
                                    1 -> if (!isSearching) onSearch()
                                    2 -> onImport()
                                    3 -> { draft = ""; editing = true }
                                }
                            }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(Modifier.weight(1f)) {
                                        Text(label, fontWeight = FontWeight.SemiBold)
                                        Text(if (index == 1 && isSearching) "Buscando…" else description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                                }
                            }
                        }
                    }
                }
                Text("0 líneas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                TextField(draft, { draft = it }, Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    placeholder = { Text("Pega o escribe aquí las letras…") })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { editing = false }) { Text("Fuentes") }
                    TextButton(onClick = {
                        val ms = positionMs.coerceAtLeast(0)
                        val stamp = "[%02d:%02d.%02d]".format(Locale.ROOT, ms / 60000, ms / 1000 % 60, ms % 1000 / 10)
                        val start = draft.lastIndexOf('\n') + 1
                        draft = draft.substring(0, start) + stamp + draft.substring(start)
                    }) { Text("Marcar verso") }
                    Button(onClick = { onSave(draft) }) { Text("Guardar") }
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchScreen(
    viewModel: LibraryViewModel,
    query: String,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onOpenArtist: (com.beatlyd.data.local.entity.ArtistEntity) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenPlaylist: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit,
    onOpenGenre: (String) -> Unit,
    onClear: () -> Unit,
) {
    var results by remember(query) { mutableStateOf(LibrarySearchResults()) }
    var loading by remember(query) { mutableStateOf(true) }
    var category by remember(query) { mutableStateOf("Todo") }
    var expandedSection by remember(query) { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        delay(180)
        results = viewModel.searchLibrary(query)
        loading = false
    }
    val hasResults = results.songs.isNotEmpty() || results.albums.isNotEmpty() || results.artists.isNotEmpty() || results.playlists.isNotEmpty() || results.genres.isNotEmpty()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Todo", "Canciones", "Álbumes", "Artistas", "Listas", "Géneros")) { tag ->
                    FilterChip(selected = category == tag, onClick = { category = tag }, label = { Text(tag) })
                }
            }
        }
        if (loading) item { Box(Modifier.fillMaxWidth().padding(vertical = 35.dp), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator(Modifier.size(28.dp), strokeWidth = 2.dp) } }
        if (!loading && !hasResults) item {
            Column(Modifier.fillMaxWidth().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(34.dp))
                }
                Text("Sin coincidencias", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Prueba otro título, artista o álbum.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onClear) { Text("Borrar búsqueda") }
            }
        }
        if (category in listOf("Todo", "Canciones") && results.songs.isNotEmpty()) {
            item { SearchSectionTitle("Canciones", results.songs.size, expandedSection == "songs", onToggle = { expandedSection = if (expandedSection == "songs") null else "songs" }) }
            items(results.songs.take(if (expandedSection == "songs") results.songs.size else 5), key = { "search-song-${it.id}" }) { song ->
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.fillMaxWidth().clickable { onPlaySong(song) }.padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f)) {
                            HighlightSearchText(song.title, query, MaterialTheme.typography.titleSmall)
                            HighlightSearchText(song.artistDisplay, query, MaterialTheme.typography.bodySmall, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onMoreSong(song) }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones de ${song.title}") }
                    }
                }
            }
        }
        if (category in listOf("Todo", "Álbumes") && results.albums.isNotEmpty()) {
            item { SearchSectionTitle("Álbumes", results.albums.size, expandedSection == "albums", onToggle = { expandedSection = if (expandedSection == "albums") null else "albums" }) }
            items(results.albums.take(if (expandedSection == "albums") results.albums.size else 5), key = { "search-album-${it.albumTitle}-${it.artistDisplay}" }) { album ->
                Card(Modifier.fillMaxWidth().clickable { onOpenAlbum(album) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        SongArtwork(album.contentUri.orEmpty(), album.artworkUri, Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f)) { HighlightSearchText(album.albumTitle, query, MaterialTheme.typography.titleSmall); HighlightSearchText(album.artistDisplay, query, MaterialTheme.typography.bodySmall, MaterialTheme.colorScheme.onSurfaceVariant) }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Abrir álbum", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (category in listOf("Todo", "Artistas") && results.artists.isNotEmpty()) {
            item { SearchSectionTitle("Artistas", results.artists.size, expandedSection == "artists", onToggle = { expandedSection = if (expandedSection == "artists") null else "artists" }) }
            items(results.artists.take(if (expandedSection == "artists") results.artists.size else 5), key = { "search-artist-${it.id}" }) { artist ->
                Card(Modifier.fillMaxWidth().clickable { onOpenArtist(artist) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SongArtwork(null, artist.imageUri, Modifier.size(50.dp).clip(CircleShape))
                        HighlightSearchText(artist.name, query, MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Abrir artista", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (category in listOf("Todo", "Listas") && results.playlists.isNotEmpty()) {
            item { SearchSectionTitle("Listas de reproducción", results.playlists.size, expandedSection == "playlists", onToggle = { expandedSection = if (expandedSection == "playlists") null else "playlists" }) }
            items(results.playlists.take(if (expandedSection == "playlists") results.playlists.size else 5), key = { "search-playlist-${it.id}" }) { playlist ->
                Card(Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        SongArtwork(null, playlist.artworkUri, Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)))
                        HighlightSearchText(playlist.name, query, MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Abrir lista", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (category in listOf("Todo", "Géneros") && results.genres.isNotEmpty()) {
            item { SearchSectionTitle("Géneros", results.genres.size, expandedSection == "genres", onToggle = { expandedSection = if (expandedSection == "genres") null else "genres" }) }
            items(results.genres.take(if (expandedSection == "genres") results.genres.size else 5), key = { "search-genre-${it.genreDisplay}" }) { genre ->
                Card(Modifier.fillMaxWidth().clickable { onOpenGenre(genre.genreDisplay) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Category, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        HighlightSearchText(genre.genreDisplay, query, MaterialTheme.typography.titleSmall, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f).padding(start = 10.dp))
                        Text("${genre.songCount}", color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(title: String, count: Int, expanded: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onToggle, contentPadding = PaddingValues(start = 8.dp, end = 0.dp)) { Text(if (expanded) "Menos" else "Ver todo") }
    }
}

@Composable
private fun HighlightSearchText(text: String, query: String, style: androidx.compose.ui.text.TextStyle, muted: Color = MaterialTheme.colorScheme.onSurface, modifier: Modifier = Modifier) {
    val normalizedText = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(text)
    val normalizedQuery = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(query)
    val start = if (normalizedQuery.isBlank()) -1 else normalizedText.indexOf(normalizedQuery)
    val annotated = androidx.compose.ui.text.buildAnnotatedString {
        append(text)
        if (start >= 0) {
            val from = start.coerceAtMost(text.length)
            val to = (from + normalizedQuery.length).coerceAtMost(text.length)
            if (from < to) addStyle(androidx.compose.ui.text.SpanStyle(color = MaterialTheme.colorScheme.primary, background = MaterialTheme.colorScheme.primary.copy(alpha = .18f), fontWeight = FontWeight.Bold), from, to)
        }
    }
    Text(annotated, modifier = modifier, style = style, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun SearchLandingScreen(
    recentSearches: List<String>,
    recentSongs: List<Song>,
    recentArtists: List<com.beatlyd.data.local.relation.ArtistSummary>,
    onClearRecentSearches: () -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onSelectSearch: (String) -> Unit,
    onSelectDestination: (Destination) -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenArtist: (com.beatlyd.data.local.relation.ArtistSummary) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
) {
    val recentAlbums = remember(recentSongs) { recentSongs.filter { !it.albumTitle.isNullOrBlank() }.distinctBy { "${it.albumTitle}:${it.albumArtistDisplay ?: it.artistDisplay}" } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Explora tu música", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Filtra la biblioteca o continúa donde te quedaste.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Todo" to Destination.SONGS, "Canciones" to Destination.SONGS, "Álbumes" to Destination.ALBUMS, "Artistas" to Destination.ARTISTS, "Géneros" to Destination.GENRES, "Listas de reproducción" to Destination.PLAYLISTS)) { (label, destination) ->
                    FilterChip(selected = false, onClick = { onSelectDestination(destination) }, label = { Text(label) })
                }
            }
        }
        if (recentSearches.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Búsquedas recientes", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                recentSearches.take(5).forEach { term ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).clickable { onSelectSearch(term) }.padding(start = 11.dp, end = 2.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(term, Modifier.weight(1f).padding(horizontal = 11.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { onRemoveRecentSearch(term) }) { Icon(Icons.Outlined.Cancel, contentDescription = "Eliminar búsqueda $term") }
                    }
                }
                TextButton(onClick = onClearRecentSearches, modifier = Modifier.align(Alignment.Start)) { Text("Borrar todo") }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Reproducidas recientemente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Vuelve rápido a álbumes, canciones y artistas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (recentAlbums.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Álbumes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentAlbums, key = { "search-recent-album-${it.albumTitle}" }) { song ->
                        Column(Modifier.width(142.dp).clickable { onOpenAlbum(song.albumTitle.orEmpty(), song.albumArtistDisplay ?: song.artistDisplay) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SongArtwork(song.contentUri, song.artworkUri, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)))
                            Text(song.albumTitle.orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        if (recentSongs.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Canciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(recentSongs, key = { "search-recent-song-${it.id}" }) { song ->
                        Card(Modifier.width(255.dp).clickable { onPlaySong(song) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SongArtwork(song.contentUri, song.artworkUri, Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (recentArtists.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Artistas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(recentArtists, key = { "search-recent-artist-${it.artist.id}" }) { artist ->
                        Column(Modifier.width(102.dp).clickable { onOpenArtist(artist) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SongArtwork(null, artist.artist.imageUri, Modifier.size(76.dp).clip(CircleShape))
                            Text(artist.artist.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.motionClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val performance = LocalContext.current.getSharedPreferences("player_settings", android.content.Context.MODE_PRIVATE).getBoolean("performance_mode", false)
    val scale by animateFloatAsState(if (pressed) .98f else 1f,
        animationSpec = if (performance) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = .8f, stiffness = 550f), label = "pressScale")
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun HomeScreen(
    userName: String,
    profilePhotoUri: String?,
    returning: Boolean,
    customizationRevision: Int,
    viewModel: LibraryViewModel,
    onPlayMix: (List<Song>) -> Unit,
    onShuffle: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenPlaylist: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenAlbums: () -> Unit,
    onChooseProfilePhoto: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onMoreAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (com.beatlyd.data.local.relation.ArtistSummary) -> Unit,
    onOpenPinnedArtist: (Long) -> Unit,
    onOpenArtistList: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenHomeCollection: (String) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onCancelSleepTimer: () -> Unit,
) {
    val context = LocalContext.current
    val homePrefs = remember { context.getSharedPreferences("beatlyd_home", android.content.Context.MODE_PRIVATE) }
    val sectionNames = remember { mapOf("primary" to "Accesos principales", "mixes" to "Mezclas y descubrimiento", "albums" to "Mejores álbumes", "artists" to "Mejores artistas", "loops" to "Más reproducidas", "recent_songs" to "Canciones agregadas recientemente", "recent_artists" to "Artistas recientes", "favorites" to "Me gusta", "stats" to "Estadísticas", "shortcuts" to "Accesos rápidos", "playlists" to "Listas", "discovery" to "Descubrimiento", "forgotten" to "Olvidadas", "on_repeat" to "En bucle", "hidden_gems" to "Joyas ocultas", "pinned" to "Fijadas") }
    val defaultOrder = remember { listOf("primary", "mixes", "albums", "artists", "loops", "recent_songs", "recent_artists", "forgotten", "on_repeat", "hidden_gems", "pinned", "favorites", "stats", "shortcuts", "playlists", "discovery") }
    var sectionOrder by remember(customizationRevision) {
        mutableStateOf(homePrefs.getString("order", null)?.split(',')?.filter { it in defaultOrder }?.distinct()?.let { (if ("primary" in it) it else listOf("primary") + it) + defaultOrder.filterNot { key -> key in it || key == "primary" } } ?: defaultOrder)
    }
    var visibleSections by remember(customizationRevision) {
        mutableStateOf(homePrefs.getString("visible", null)?.split(',')?.filter { it in defaultOrder }?.distinct()?.toSet()?.let { if (!homePrefs.getBoolean("primary_configured", false)) it + "primary" else it } ?: defaultOrder.toSet())
    }
    val primaryDefault = listOf("history", "favorites", "popular", "shuffle")
    var primaryOrder by remember(customizationRevision) {
        mutableStateOf(homePrefs.getString("primary_order", null)?.split(',')?.filter { it in primaryDefault }?.distinct() ?: primaryDefault)
    }
    var primaryVisible by remember(customizationRevision) {
        mutableStateOf(homePrefs.getStringSet("primary_visible", primaryDefault.toSet())?.toSet() ?: primaryDefault.toSet())
    }
    var primaryCircles by remember(customizationRevision) { mutableStateOf(homePrefs.getBoolean("primary_circles", false)) }
    var customizeHome by remember { mutableStateOf(false) }
    var customizeQuickAccess by remember { mutableStateOf(false) }
    var quickAccessItems by remember(customizationRevision) {
        mutableStateOf(homePrefs.getString("quick_access", "statistics,playlists")?.split(',')?.filter(String::isNotBlank)?.distinct() ?: listOf("statistics", "playlists"))
    }
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val popular by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val repeated by viewModel.mostRepeated.collectAsStateWithLifecycle()
    val rediscover by viewModel.rediscover.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val pinnedSongs by viewModel.pinnedSongs.collectAsStateWithLifecycle()
    val pinnedAlbums by viewModel.pinnedAlbums.collectAsStateWithLifecycle()
    val pinnedArtistIds by viewModel.pinnedArtistIds.collectAsStateWithLifecycle()
    val pinnedPlaylistIds by viewModel.pinnedPlaylistIds.collectAsStateWithLifecycle()
    val pinnedArtists by androidx.compose.runtime.produceState(initialValue = emptyList<com.beatlyd.data.local.entity.ArtistEntity>(), pinnedArtistIds) {
        if (pinnedArtistIds.isEmpty()) value = emptyList()
        else viewModel.observeArtistsByIds(pinnedArtistIds.toList()).collect { value = it }
    }
    val listeningStats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val albums by viewModel.homeAlbums.collectAsStateWithLifecycle()
    val artists by viewModel.homeArtists.collectAsStateWithLifecycle()
    val recentArtists by viewModel.recentlyPlayedArtists.collectAsStateWithLifecycle()
    var sleepTimerRemainingMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val timerPrefs = context.getSharedPreferences("beatlyd_sleep_timer", android.content.Context.MODE_PRIVATE)
        while (true) {
            sleepTimerRemainingMs = (timerPrefs.getLong("deadline_epoch_ms", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
            kotlinx.coroutines.delay(if (sleepTimerRemainingMs > 0L) 1_000L else 2_500L)
        }
    }
    var profileChoicesOpen by remember { mutableStateOf(false) }
    var profileGlyph by remember { mutableStateOf(homePrefs.getString("profile_glyph", "person") ?: "person") }
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val homeScale = remember(customizationRevision) { homePrefs.getFloat("scale", 1f).coerceIn(.82f, 1.18f) }
    val showProfilePhoto = homePrefs.getBoolean("show_profile_photo", true)
    val showGreeting = homePrefs.getBoolean("show_greeting", true)
    val showProfileName = homePrefs.getBoolean("show_profile_name", true)
    val showHomeCustomizeButton = homePrefs.getBoolean("show_customize_button", true)
    val baseDensity = LocalDensity.current
    val greetingOptions = when (hour) {
        in 0..4 -> listOf("La música no duerme", "Hola, desvelado", "Una madrugada tranquila", "Que la noche suene bonito")
        in 5..8 -> listOf("Buenos días", "Una mañana con música", "Qué gusto verte temprano", "Tu día empieza con ritmo")
        in 9..11 -> listOf("Buen día", "Que siga bonita la mañana", "¿Listo para otra canción?", "Un ritmo para continuar")
        in 12..13 -> listOf("Buenas, ya es mediodía", "Una pausa con música", "La tarde empieza aquí", "Hola, qué gusto verte")
        in 14..17 -> listOf("Buenas tardes", "Que suene esta tarde", "Una tarde para disfrutar", "Qué buena hora para música")
        in 18..20 -> listOf("Ya cae la tarde", "Una canción para el atardecer", "Buenas tardes-noches", "Cierra el día con música")
        else -> listOf("Buenas noches", "Que suene la noche", "Una noche con buena música", "Qué gusto tenerte por aquí")
    }
    val greeting = remember(returning, hour) { greetingOptions.random() }
    val forYouNow = remember(popular, recent, favorites) { (popular + recent + favorites).distinctBy(Song::id).take(24) }
    val momentSelection = remember(hour, popular, recent, rediscover) {
        val selection = when (hour) {
            in 5..10 -> recent + popular
            in 11..17 -> popular + recent
            else -> rediscover + recent + popular
        }
        selection.distinctBy(Song::id).take(24)
    }
    val colors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.errorContainer)
    val onColors = listOf(MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, MaterialTheme.colorScheme.onErrorContainer)
    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density * homeScale, baseDensity.fontScale),
        LocalHomeScale provides homeScale,
    ) { LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        if (showProfilePhoto || showGreeting || showProfileName || showHomeCustomizeButton) item {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                if (showProfilePhoto) ProfileAvatar(profilePhotoUri, Modifier.size(64.dp).aspectRatio(1f).clip(CircleShape).clickable { profileChoicesOpen = true }, profileGlyph)
                Column(Modifier.weight(1f)) {
                    if (showGreeting) Text(greeting, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showProfileName) Text(userName.ifBlank { "Tu biblioteca musical" }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (showHomeCustomizeButton) IconButton(onClick = { customizeHome = true }) { Icon(Icons.Outlined.Tune, contentDescription = "Personalizar inicio") }
            }
        }
        if (sleepTimerRemainingMs > 0L) item(key = "home-active-sleep-timer") {
            val seconds = sleepTimerRemainingMs / 1_000L
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).clickable(onClick = onOpenSleepTimer),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Bedtime, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Column(Modifier.weight(1f)) {
                        Text("Temporizador de reposo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Se detiene en ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} · ${java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(System.currentTimeMillis() + sleepTimerRemainingMs))}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onCancelSleepTimer) { Text("Detener") }
                }
            }
        }
        items(sectionOrder.filter { it in visibleSections }, key = { "home-section-$it" }) { section ->
            when (section) {
                "primary" -> Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val keys = primaryOrder.filter { it in primaryVisible }
                    val actions: Map<String, () -> Unit> = mapOf("history" to onOpenStatistics, "favorites" to onOpenFavorites,
                        "popular" to { onPlayMix(popular) }, "shuffle" to onShuffle)
                    val titles = mapOf("history" to "Historial", "favorites" to "Me gusta", "popular" to "Más oídas", "shuffle" to "Aleatorio")
                    val subtitles = mapOf("history" to "Lo que sonó hace poco", "favorites" to "Tu selección guardada", "popular" to "Tus favoritas de siempre", "shuffle" to "Mezcla tu biblioteca")
                    val icons = mapOf("history" to Icons.Outlined.History, "favorites" to Icons.Outlined.FavoriteBorder, "popular" to Icons.Outlined.BarChart, "shuffle" to Icons.Outlined.Shuffle)
                    keys.chunked(if (primaryCircles) 4 else 2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { key ->
                                val colorIndex = primaryDefault.indexOf(key)
                                if (primaryCircles) {
                                    Column(Modifier.weight(1f).motionClick(actions.getValue(key)), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Surface(shape = CircleShape, color = colors[colorIndex], modifier = Modifier.size(58.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Icon(icons.getValue(key), null, tint = onColors[colorIndex]) }
                                        }
                                        Text(titles.getValue(key), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                } else HomeQuickActionTile(icons.getValue(key), titles.getValue(key), subtitles.getValue(key), colors[colorIndex], onColors[colorIndex], actions.getValue(key), Modifier.weight(1f))
                            }
                            if (!primaryCircles && row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                "mixes" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeadingAction("Hecho para tu momento", "Mezclas según tu historial y la hora", Icons.Outlined.AutoAwesome, onClick = { customizeHome = true }, modifier = Modifier.padding(horizontal = 18.dp))
                    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { MixCarouselCard(Icons.Outlined.History, "Tu pasado", "Canciones que escuchaste", recent, colors[0], onColors[0], onOpen = { onOpenHomeCollection("Tu pasado") }, onPlay = onPlayMix) }
                        item { MixCarouselCard(Icons.Outlined.AutoAwesome, "Para ti ahora", "Una selección de tu biblioteca", forYouNow, colors[1], onColors[1], onOpen = { onOpenHomeCollection("Para ti ahora") }, onPlay = onPlayMix) }
                        item { MixCarouselCard(if (hour in 5..10) Icons.Outlined.WbSunny else if (hour in 11..17) Icons.Outlined.LightMode else Icons.Outlined.NightsStay, "Ajustado al momento", if (hour in 5..10) "Para empezar el día" else if (hour in 11..17) "Para esta tarde" else "Para cerrar el día", momentSelection, colors[2], onColors[2], onOpen = { onOpenHomeCollection("Ajustado al momento") }, onPlay = onPlayMix) }
                        item { MixCarouselCard(Icons.Outlined.Sync, "Redescubre", "Vuelve a escuchar estas canciones", rediscover, colors[3], onColors[3], onOpen = { onOpenHomeCollection("Redescubre") }, onPlay = onPlayMix) }
                    }
                }
                "albums" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeadingAction("Mejores álbumes", "Tus discos más escuchados", Icons.Outlined.Album, { onOpenHomeCollection("Mejores álbumes") }, Modifier.padding(horizontal = 18.dp))
                    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(albums.indices.toList(), key = { index -> "home-album-$index" }) { index ->
                            albums[index]?.let { album ->
                                HomeAlbumCard(album, onOpen = { onOpenAlbum(album) }, onPlay = { viewModel.playSongsForAlbum(album) { songs -> if (songs.isNotEmpty()) onPlayMix(songs) } }, onMore = { onMoreAlbum(album) })
                            }
                        }
                    }
                }
                "artists" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeadingAction("Mejores artistas", "Artistas que más escuchas", Icons.Outlined.PersonOutline, { onOpenHomeCollection("Mejores artistas") }, Modifier.padding(horizontal = 18.dp))
                    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(artists.indices.toList(), key = { "home-artist-$it" }) { index ->
                            artists[index]?.let { artist ->
                                LaunchedEffect(artist.artist.id, artist.artist.imageUri) {
                                    if (artist.artist.imageUri.isNullOrBlank()) viewModel.prefetchArtistMetadata(artist.artist.id, artist.artist.name)
                                }
                                Column(Modifier.width(144.dp).clickable { onOpenArtist(artist) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    SongArtwork(null, artist.artist.imageUri, Modifier.size(140.dp).clip(CircleShape), thumbnailPx = 420, placeholderIcon = Icons.Outlined.PersonOutline)
                                    Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.artist.name) ?: artist.artist.name, Modifier.fillMaxWidth().height(48.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                "loops" -> HomeSongCarousel("Más reproducidas", "Canciones con más escuchas registradas", Icons.Outlined.RepeatOne, popular, { onOpenHomeCollection("Más reproducidas") }) { song -> onPlayMix(listOf(song) + popular.filterNot { it.id == song.id }) }
                "recent_songs" -> HomeSongCarousel("Canciones agregadas recientemente", "Novedades de tu biblioteca", Icons.Outlined.Sync, recentlyAdded, { onOpenHomeCollection("Canciones agregadas recientemente") }) { song -> onPlayMix(listOf(song) + recentlyAdded.filterNot { it.id == song.id }) }
                "forgotten" -> HomeSongCarousel("Olvidadas", "Canciones que llevan tiempo sin sonar", Icons.Outlined.History, rediscover, { onOpenHomeCollection("Olvidadas") }) { song -> onPlayMix(listOf(song) + rediscover.filterNot { it.id == song.id }) }
                "on_repeat" -> HomeSongCarousel("En bucle", "Canciones reproducidas varias veces en los últimos 60 días", Icons.Outlined.RepeatOne, repeated, { onOpenHomeCollection("En bucle") }) { song -> onPlayMix(listOf(song) + repeated.filterNot { it.id == song.id }) }
                "hidden_gems" -> {
                    val hiddenGems = recentlyAdded.filter { it.playCount <= 1L }.take(16)
                    HomeSongCarousel("Joyas ocultas", "Novedades con pocas reproducciones", Icons.Outlined.AutoAwesome, hiddenGems, { onOpenHomeCollection("Joyas ocultas") }) { song -> onPlayMix(listOf(song) + hiddenGems.filterNot { it.id == song.id }) }
                }
                "pinned" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeadingAction("Fijadas", "Canciones, álbumes, artistas y listas", Icons.Outlined.PushPin, { onOpenHomeCollection("Fijadas") }, Modifier.padding(horizontal = 18.dp))
                    val pinnedPlaylists = playlists.filter { it.id in pinnedPlaylistIds }
                    val hasPinnedItems = pinnedSongs.isNotEmpty() || pinnedAlbums.isNotEmpty() || pinnedArtists.isNotEmpty() || pinnedPlaylists.isNotEmpty()
                    if (hasPinnedItems) LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        items(pinnedAlbums, key = { "pinned-album-${it.albumId ?: it.albumTitle.hashCode()}" }) { album ->
                            PinnedItemCard(album.albumTitle, album.artistDisplay, album.artworkUri, Modifier.width(176.dp), { onOpenAlbum(album) }, sourceUri = album.contentUri)
                        }
                        items(pinnedArtists, key = { "pinned-artist-${it.id}" }) { artist ->
                            PinnedItemCard(artist.name, "Artista", artist.imageUri, Modifier.width(176.dp), { onOpenPinnedArtist(artist.id) }, isArtist = true)
                        }
                        items(pinnedPlaylists, key = { "pinned-playlist-${it.id}" }) { playlist ->
                            PinnedItemCard(playlist.name, "Lista de reproducción", playlist.artworkUri, Modifier.width(176.dp), { onOpenPlaylist(playlist) })
                        }
                        items(pinnedSongs, key = { "pinned-song-${it.id}" }) { song ->
                            PinnedItemCard(song.title, song.artistDisplay, song.artworkUri, Modifier.width(176.dp), { onPlayMix(listOf(song) + pinnedSongs.filterNot { it.id == song.id }) }, sourceUri = song.contentUri)
                        }
                    } else Text("Usa el menú de canciones, álbumes, artistas o listas para fijarlos aquí.", Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                "recent_artists" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeadingAction("Artistas recientes", "Artistas que has escuchado", Icons.Outlined.History, onClick = { onOpenHomeCollection("Artistas recientes") }, modifier = Modifier.padding(horizontal = 18.dp))
                    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(recentArtists, key = { "recent-artist-${it.artist.id}" }) { artist ->
                            LaunchedEffect(artist.artist.id, artist.artist.imageUri) {
                                if (artist.artist.imageUri.isNullOrBlank()) viewModel.prefetchArtistMetadata(artist.artist.id, artist.artist.name)
                            }
                            Column(Modifier.width(144.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                SongArtwork(null, artist.artist.imageUri, Modifier.size(128.dp).clip(CircleShape).clickable { onOpenArtist(artist) }, thumbnailPx = 384, placeholderIcon = Icons.Outlined.PersonOutline)
                                Text(artist.artist.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().height(48.dp).clickable { onOpenArtist(artist) })
                            }
                        }
                    }
                }
                "favorites" -> if (favorites.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeadingAction("Tus favoritos", "Canciones que guardaste", Icons.Outlined.FavoriteBorder, onOpenFavorites, Modifier.padding(horizontal = 18.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(favorites.take(8), key = { "fav-${it.id}" }) { song -> MixSongTile(song) { onPlayMix(listOf(song) + favorites.filterNot { it.id == song.id }) } } }
                }
                "stats" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeadingAction("Estadísticas", "Tu música escuchada, guardada localmente", Icons.Outlined.BarChart, onOpenStatistics, Modifier.padding(horizontal = 18.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { DashboardMetric(formatCount(listeningStats.totalPlays.toInt()), "reproducciones", Icons.Outlined.History, Modifier.width(150.dp), colors[0], onColors[0]) }
                        item { DashboardMetric(formatCount(listeningStats.totalSongs), "canciones", Icons.Outlined.LibraryMusic, Modifier.width(150.dp), colors[1], onColors[1]) }
                        item { DashboardMetric(formatListeningTime(listeningStats.listenedMillis), "tiempo escuchado", Icons.Outlined.BarChart, Modifier.width(180.dp), colors[2], onColors[2]) }
                    }
                }
                "shortcuts" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeadingAction("Accesos rápidos", "Tus destinos favoritos, a un toque", Icons.Outlined.Tune, onClick = { customizeQuickAccess = true }, modifier = Modifier.padding(horizontal = 18.dp))
                    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(start = 18.dp, end = 18.dp)) {
                        itemsIndexed(quickAccessItems, key = { _, key -> "quick-$key" }) { index, key ->
                            val title = when (key) { "statistics" -> "Estadísticas"; "playlists" -> "Listas"; "favorites" -> "Me gusta"; "albums" -> "Álbumes"; "songs" -> "Canciones"; "artists" -> "Artistas"; "genres" -> "Géneros"; "recent" -> "Agregadas"; "popular" -> "Más oídas"; "shuffle" -> "Aleatorio"; else -> key }
                            val subtitle = when (key) { "statistics" -> "Tu historial local"; "playlists" -> "${playlists.size} listas"; "favorites" -> "Tus canciones favoritas"; "albums" -> "Explora tu colección"; "songs" -> "Toda tu biblioteca"; "artists" -> "Explora por artista"; "genres" -> "Explora por género"; "recent" -> "Añadidas recientemente"; "popular" -> "Tus canciones más reproducidas"; else -> "Mezcla tu biblioteca" }
                            val icon = when (key) { "statistics" -> Icons.Outlined.BarChart; "playlists" -> Icons.Outlined.QueueMusic; "favorites" -> Icons.Outlined.FavoriteBorder; "albums" -> Icons.Outlined.Album; "songs" -> Icons.Outlined.LibraryMusic; "artists" -> Icons.Outlined.PersonOutline; "genres" -> Icons.Outlined.Category; "recent" -> Icons.Outlined.History; "popular" -> Icons.Outlined.RepeatOne; else -> Icons.Outlined.Shuffle }
                            val action: () -> Unit = when (key) {
                                "statistics" -> onOpenStatistics
                                "playlists" -> onOpenPlaylists
                                "favorites" -> onOpenFavorites
                                "albums" -> onOpenAlbums
                                "songs" -> onOpenSongs
                                "artists" -> onOpenArtistList
                                "genres" -> onOpenGenres
                                "recent" -> ({ onOpenHomeCollection("Canciones agregadas recientemente") })
                                "popular" -> ({ onOpenHomeCollection("Más reproducidas") })
                                else -> onShuffle
                            }
                            DashboardAction(title, subtitle, icon, Modifier.width(178.dp), colors[index % colors.size], onColors[index % onColors.size], action)
                        }
                        item(key = "quick-add") {
                            OutlinedCard(Modifier.width(84.dp).height(132.dp).clickable { customizeQuickAccess = true }, shape = RoundedCornerShape(25.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Agregar acceso rápido", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                    Text("Agregar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                "playlists" -> if (playlists.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeadingAction("Tus listas", "Selecciones personales", Icons.Outlined.QueueMusic, onOpenPlaylists, Modifier.padding(horizontal = 18.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(playlists.take(8), key = { "playlist-${it.id}" }) { playlist ->
                            var preview by remember(playlist.id) { mutableStateOf<List<Song>>(emptyList()) }
                            LaunchedEffect(playlist.id) { viewModel.loadPlaylistPreview(playlist.id) { songs, _ -> preview = songs } }
                            Card(Modifier.width(164.dp).clickable { onOpenPlaylist(playlist) }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(Modifier.padding(9.dp)) {
                                    if (!playlist.artworkUri.isNullOrBlank()) SongArtwork(null, playlist.artworkUri, Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(15.dp)))
                                    else PlaylistArtworkCollage(preview.mapNotNull { it.artworkUri ?: it.albumId?.let(::albumArtworkUri) }.distinct(), Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(15.dp)))
                                    Text(playlist.name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                "discovery" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeadingAction("Descubrimiento", "Accesos directos a tu biblioteca", Icons.Outlined.Explore, onOpenSongs, Modifier.padding(horizontal = 18.dp))
                    LazyRow(contentPadding = PaddingValues(start = 18.dp, end = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { HomeQuickActionTile(Icons.Outlined.Album, "Álbumes", "Explorar colección", colors[0], onColors[0], onOpenAlbums, Modifier.width(164.dp)) }
                        item { HomeQuickActionTile(Icons.Outlined.LibraryMusic, "Canciones", "Toda tu música", colors[1], onColors[1], onOpenSongs, Modifier.width(164.dp)) }
                        item { HomeQuickActionTile(Icons.Outlined.PersonOutline, "Artistas", "Ver biblioteca", colors[2], onColors[2], onOpenArtistList, Modifier.width(164.dp)) }
                    }
                }
            }
        }
    } }
    if (customizeHome) {
        AlertDialog(
            onDismissRequest = { customizeHome = false },
            title = { Text("Personalizar inicio") },
            text = {
                Column(Modifier.heightIn(max = 400.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Activa los apartados que quieras y ordénalos con las flechas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    sectionOrder.forEachIndexed { index, key ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                IconButton(enabled = index > 0, onClick = {
                                    val changed = sectionOrder.toMutableList().apply { add(index - 1, removeAt(index)) }
                                    sectionOrder = changed
                                    homePrefs.edit().putString("order", changed.joinToString(",")).apply()
                                }, modifier = Modifier.size(34.dp)) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Subir sección") }
                                IconButton(enabled = index < sectionOrder.lastIndex, onClick = {
                                    val changed = sectionOrder.toMutableList().apply { add(index + 1, removeAt(index)) }
                                    sectionOrder = changed
                                    homePrefs.edit().putString("order", changed.joinToString(",")).apply()
                                }, modifier = Modifier.size(34.dp)) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Bajar sección") }
                            }
                            Text(sectionNames[key].orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = key in visibleSections, onCheckedChange = { checked ->
                                visibleSections = if (checked) visibleSections + key else visibleSections - key
                                homePrefs.edit().putString("visible", visibleSections.joinToString(",")).putBoolean("primary_configured", true).apply()
                            })
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("Accesos principales", style = MaterialTheme.typography.titleMedium)
                    SettingToggle("Mostrar círculos", "Cambia la forma de los accesos", primaryCircles) {
                        primaryCircles = it; homePrefs.edit().putBoolean("primary_circles", it).apply()
                    }
                    val names = mapOf("history" to "Historial", "favorites" to "Me gusta", "popular" to "Más oídas", "shuffle" to "Aleatorio")
                    primaryOrder.forEachIndexed { index, key ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(enabled = index > 0, onClick = {
                                primaryOrder = primaryOrder.toMutableList().apply { add(index - 1, removeAt(index)) }
                                homePrefs.edit().putString("primary_order", primaryOrder.joinToString(",")).apply()
                            }) { Icon(Icons.Outlined.KeyboardArrowUp, "Subir") }
                            IconButton(enabled = index < primaryOrder.lastIndex, onClick = {
                                primaryOrder = primaryOrder.toMutableList().apply { add(index + 1, removeAt(index)) }
                                homePrefs.edit().putString("primary_order", primaryOrder.joinToString(",")).apply()
                            }) { Icon(Icons.Outlined.KeyboardArrowDown, "Bajar") }
                            Text(names[key].orEmpty(), Modifier.weight(1f))
                            Switch(key in primaryVisible, { enabled ->
                                primaryVisible = if (enabled) primaryVisible + key else primaryVisible - key
                                homePrefs.edit().putStringSet("primary_visible", primaryVisible).apply()
                            })
                        }
                    }
                    Text("${visibleSections.size} de ${defaultOrder.size} apartados activos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { customizeHome = false }) { Text("Listo") } },
        )
    }
    if (customizeQuickAccess) {
        val choices = listOf(
            Triple("statistics", "Estadísticas", "Tu historial de escucha"),
            Triple("playlists", "Listas", "Tus listas de reproducción"),
            Triple("favorites", "Me gusta", "Canciones favoritas"),
            Triple("albums", "Álbumes", "Explorar álbumes"),
            Triple("songs", "Canciones", "Toda la biblioteca"),
            Triple("artists", "Artistas", "Explorar artistas"),
            Triple("genres", "Géneros", "Explorar por género"),
            Triple("recent", "Agregadas", "Añadidas recientemente"),
            Triple("popular", "Más oídas", "Más reproducidas"),
            Triple("shuffle", "Aleatorio", "Mezclar toda la biblioteca"),
        )
        ModalBottomSheet(onDismissRequest = { customizeQuickAccess = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Accesos rápidos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Activa las tarjetas que quieras tener en Inicio.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                choices.forEach { (key, title, description) ->
                    SettingToggle(title, description, key in quickAccessItems) { enabled ->
                        quickAccessItems = if (enabled) (quickAccessItems + key).distinct() else quickAccessItems - key
                        homePrefs.edit().putString("quick_access", quickAccessItems.joinToString(",")).apply()
                    }
                }
                TextButton(onClick = { customizeQuickAccess = false }, modifier = Modifier.align(Alignment.End)) { Text("Listo") }
            }
        }
    }
    if (profileChoicesOpen) {
        AlertDialog(
            onDismissRequest = { profileChoicesOpen = false },
            title = { Text("Perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Elige un icono o usa una foto de tu galería.", style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("person", "music", "album", "sparkle").forEach { glyph ->
                            val glyphIcon = when (glyph) { "music" -> Icons.Outlined.MusicNote; "album" -> Icons.Outlined.Album; "sparkle" -> Icons.Outlined.AutoAwesome; else -> Icons.Outlined.PersonOutline }
                            IconButton(onClick = { profileGlyph = glyph; homePrefs.edit().putString("profile_glyph", glyph).apply(); profileChoicesOpen = false }) {
                                Icon(glyphIcon, contentDescription = "Usar icono $glyph", tint = if (profileGlyph == glyph) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { profileChoicesOpen = false; onChooseProfilePhoto() }) { Text("Elegir foto") } },
            dismissButton = { TextButton(onClick = { profileChoicesOpen = false }) { Text("Listo") } },
        )
    }
}

@Composable
private fun PinnedItemCard(title: String, subtitle: String, artworkUri: String?, modifier: Modifier = Modifier, onClick: () -> Unit, isArtist: Boolean = false, sourceUri: String? = null) {
    Card(modifier.height(176.dp).clickable { onClick() }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SongArtwork(sourceUri, artworkUri, Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(13.dp)), thumbnailPx = 384, placeholderIcon = if (isArtist) Icons.Outlined.PersonOutline else Icons.Outlined.Album)
            Text(title, Modifier.fillMaxWidth().height(40.dp), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeQuickActionTile(icon: ImageVector, title: String, subtitle: String, background: Color, foreground: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .965f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = .72f, stiffness = 520f),
        label = "homeQuickActionPress",
    )
    Card(
        modifier = modifier.height(78.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = background),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = foreground.copy(alpha = .14f), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(23.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = foreground.copy(alpha = .78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HomeAlbumCard(album: AlbumSummary, onOpen: () -> Unit, onPlay: () -> Unit, onMore: () -> Unit) {
    val artwork = album.artworkUri ?: album.albumId?.let(::albumArtworkUri)
    val relief = LocalContext.current.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true)
    Card(
        Modifier.width(166.dp).clickable(onClick = onOpen),
        shape = RoundedCornerShape(if (relief) 22.dp else 14.dp),
        colors = CardDefaults.cardColors(containerColor = if (relief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (relief) 2.dp else 0.dp),
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))) {
                SongArtwork(album.contentUri.orEmpty(), artwork, Modifier.fillMaxSize().clickable(onClick = onOpen))
                Surface(Modifier.align(Alignment.BottomStart).padding(7.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f), tonalElevation = 3.dp) {
                    IconButton(onClick = onPlay, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Reproducir ${album.albumTitle}", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Surface(Modifier.align(Alignment.TopEnd).padding(5.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f), tonalElevation = 3.dp) {
                    IconButton(onClick = onMore, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones de ${album.albumTitle}", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Text(album.albumTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(album.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlaylistArtworkCollage(artworkUris: List<String>, modifier: Modifier = Modifier) {
    val covers = if (artworkUris.isEmpty()) emptyList() else List(4) { index -> artworkUris[index % artworkUris.size] }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (covers.isEmpty()) {
            Icon(Icons.Outlined.QueueMusic, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.Center).size(36.dp))
        } else Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f)) { covers.take(2).forEach { uri -> SongArtwork(null, uri, Modifier.weight(1f).fillMaxHeight()) } }
            Row(Modifier.weight(1f)) { covers.drop(2).forEach { uri -> SongArtwork(null, uri, Modifier.weight(1f).fillMaxHeight()) } }
        }
    }
}

@Composable
private fun HomeSongCollectionScreen(title: String, songs: List<Song>, onBack: () -> Unit, onPlay: (Song) -> Unit, onMore: (Song) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BrowseHeader(title, "${formatCount(songs.size)} canciones", onBack = onBack)
        if (songs.isEmpty()) EmptyCollection(title, "Todavía no hay canciones para mostrar.", Icons.Outlined.LibraryMusic, onBack)
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(songs, key = { "home-collection-${title.hashCode()}-${it.id}" }) { song ->
                SongRow(song, onClick = { onPlay(song) }, onMore = { onMore(song) })
            }
        }
    }
}

@Composable
private fun HomeAlbumCollectionScreen(
    albums: List<AlbumSummary>,
    onBack: () -> Unit,
    onOpen: (AlbumSummary) -> Unit,
    onPlay: (AlbumSummary) -> Unit,
    onMore: (AlbumSummary) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        BrowseHeader("Mejores álbumes", "Tus discos más escuchados", onBack = onBack)
        if (albums.isEmpty()) EmptyCollection("Mejores álbumes", "Escucha música para crear tu selección de álbumes.", Icons.Outlined.Album, onBack)
        else LazyVerticalGrid(
            columns = GridCells.Adaptive(166.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            gridItems(albums, key = { "best-album-${it.albumId}-${it.albumTitle}-${it.artistDisplay}" }) { album ->
                HomeAlbumCard(album, onOpen = { onOpen(album) }, onPlay = { onPlay(album) }, onMore = { onMore(album) })
            }
        }
    }
}

@Composable
private fun HomeArtistCollectionScreen(
    title: String,
    subtitle: String = "Artistas que has escuchado recientemente",
    artists: List<com.beatlyd.data.local.relation.ArtistSummary>,
    onBack: () -> Unit,
    onOpenArtist: (com.beatlyd.data.local.relation.ArtistSummary) -> Unit,
    onPrefetch: (com.beatlyd.data.local.relation.ArtistSummary) -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        BrowseHeader(title, subtitle, onBack = onBack)
        if (artists.isEmpty()) EmptyCollection(title, "Aún no hay artistas recientes.", Icons.Outlined.PersonOutline, onBack)
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(artists, key = { "recent-artist-detail-${it.artist.id}" }) { artist ->
                LaunchedEffect(artist.artist.id, artist.artist.imageUri) {
                    if (artist.artist.imageUri.isNullOrBlank()) onPrefetch(artist)
                }
                Card(Modifier.fillMaxWidth().clickable { onOpenArtist(artist) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SongArtwork(null, artist.artist.imageUri, Modifier.size(58.dp).clip(CircleShape))
                        Column(Modifier.weight(1f)) {
                            Text(artist.artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${artist.songCount} canciones", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Abrir ${artist.artist.name}", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(imageUri: String?, modifier: Modifier = Modifier, glyph: String = "person") {
    if (imageUri.isNullOrBlank()) {
        Box(modifier.background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer))), contentAlignment = Alignment.Center) {
            val icon = when (glyph) { "music" -> Icons.Outlined.MusicNote; "album" -> Icons.Outlined.Album; "sparkle" -> Icons.Outlined.AutoAwesome; else -> Icons.Outlined.PersonOutline }
            Icon(icon, contentDescription = "Icono de perfil", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.fillMaxSize(.48f))
        }
    } else SongArtwork(null, imageUri, modifier)
}

@Composable
private fun SectionHeadingAction(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onClick) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Ver $title", tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun MixCarouselCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    songs: List<Song>,
    background: Color,
    foreground: Color,
    onOpen: () -> Unit,
    onPlay: (List<Song>) -> Unit,
) {
    Card(Modifier.width(292.dp).height(142.dp).clickable(onClick = onOpen), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = background)) {
        Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(Modifier.size(82.dp).clip(RoundedCornerShape(19.dp)).background(foreground.copy(alpha = .12f))) {
                val cover = songs.firstOrNull()
                if (cover != null) SongArtwork(cover.contentUri, cover.artworkUri, Modifier.fillMaxSize())
                else Icon(icon, null, tint = foreground, modifier = Modifier.align(Alignment.Center).size(36.dp))
                Surface(Modifier.align(Alignment.BottomEnd).padding(5.dp), shape = CircleShape, color = background.copy(alpha = .92f)) {
                    Icon(icon, null, tint = foreground, modifier = Modifier.padding(5.dp).size(15.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = foreground, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (songs.isEmpty()) "Aún sin canciones" else "$subtitle · ${songs.size} canciones", style = MaterialTheme.typography.bodySmall, color = foreground.copy(alpha = .82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { if (songs.isNotEmpty()) onPlay(songs) }, enabled = songs.isNotEmpty()) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Reproducir $title", tint = if (songs.isNotEmpty()) foreground else foreground.copy(alpha = .4f), modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun MixSongTile(song: Song, onClick: () -> Unit) {
    Column(Modifier.width(138.dp).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(138.dp).clip(RoundedCornerShape(18.dp)))
        Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeSongCarousel(title: String, subtitle: String, icon: ImageVector, songs: List<Song>, onMore: () -> Unit, onPlay: (Song) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeadingAction(title, subtitle, icon, onMore, Modifier.padding(horizontal = 18.dp))
        if (songs.isEmpty()) {
            Text("Aún no hay canciones para mostrar.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs.take(12).chunked(2), key = { group -> "home-${title.hashCode()}-${group.first().id}" }) { pair ->
                Column(Modifier.width(310.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { song ->
                        Card(Modifier.fillMaxWidth().height(68.dp).clickable { onPlay(song) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                SongArtwork(song.contentUri, song.artworkUri, Modifier.size(50.dp).aspectRatio(1f).clip(RoundedCornerShape(13.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Reproducir ${song.title}", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardMetric(value: String, label: String, icon: ImageVector, modifier: Modifier = Modifier, background: Color = MaterialTheme.colorScheme.surfaceContainerLow, foreground: Color = MaterialTheme.colorScheme.onSurface) {
    Card(modifier, shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = background)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = foreground)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, color = foreground)
            Text(label, style = MaterialTheme.typography.bodySmall, color = foreground.copy(alpha = .82f))
        }
    }
}

@Composable
private fun DashboardAction(title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier, background: Color, foreground: Color, onClick: () -> Unit) {
    Card(modifier.width(178.dp).height(132.dp).clickable(onClick = onClick), shape = RoundedCornerShape(25.dp), colors = CardDefaults.cardColors(containerColor = background)) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(foreground.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(21.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = foreground)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = foreground.copy(alpha = .82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ActionMixCard(icon: ImageVector, title: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (enabled) description else "Se activará cuando reproduzcas música", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Reproducir $title", tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeHero(songCount: Int, onScan: () -> Unit, onPickFolder: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(58.dp).clip(RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
            Column(Modifier.weight(1f)) {
                Text(if (songCount == 0) "Empieza tu biblioteca" else "Tu música, siempre contigo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${formatCount(songCount)} pistas locales · sin conexión", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onScan, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp)) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(17.dp)); Text("  Actualizar")
                    }
                    OutlinedButton(onClick = onPickFolder, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp)) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp)); Text("  Carpeta")
                    }
                }
            }
        }
    }
}

@Composable
private fun SongsScreen(viewModel: LibraryViewModel, cardRelief: Boolean, onPlay: (List<Song>, Song) -> Unit, onCreatePlaylist: () -> Unit, onMore: (Song) -> Unit, onShuffle: () -> Unit, onSwipeEnqueue: (Song) -> Unit) {
    val context = LocalContext.current
    val layoutPreferences = remember { context.getSharedPreferences("beatlyd_layout", android.content.Context.MODE_PRIVATE) }
    val songs = viewModel.songs.collectAsLazyPagingItems()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortMode by viewModel.songSort.collectAsStateWithLifecycle()
    val ascending by viewModel.songAscending.collectAsStateWithLifecycle()
    var gridLayout by rememberSaveable { mutableStateOf(layoutPreferences.getBoolean("songs_grid", false)) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = layoutPreferences.getInt("songs_list_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("songs_list_offset", 0))
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = layoutPreferences.getInt("songs_grid_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("songs_grid_offset", 0))
    LaunchedEffect(listState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("songs_list_scroll", listState.firstVisibleItemIndex).apply() }
    LaunchedEffect(gridState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("songs_grid_scroll", gridState.firstVisibleItemIndex).apply() }
    DisposableEffect(listState, gridState) { onDispose { layoutPreferences.edit().putInt("songs_list_scroll", listState.firstVisibleItemIndex).putInt("songs_list_offset", listState.firstVisibleItemScrollOffset).putInt("songs_grid_scroll", gridState.firstVisibleItemIndex).putInt("songs_grid_offset", gridState.firstVisibleItemScrollOffset).apply() } }
    // Paging exposes itemCount before the first page is committed. Never peek an
    // empty ItemSnapshotList (peek(0) throws while the initial page is loading).
    val visibleSong = if (songs.itemCount == 0) {
        null
    } else {
        runCatching {
            val visibleIndex = if (gridLayout) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
            songs.peek(visibleIndex.coerceIn(0, songs.itemCount - 1))
        }.getOrNull()
    }
    val visibleLetter = visibleSong?.title?.firstOrNull()?.toAlphabetIndexLetter()
    val scope = rememberCoroutineScope()
    val indexCache = remember(query, songs.itemCount) { mutableMapOf<Char, Int>() }
    var indexScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    Column(Modifier.fillMaxSize()) {
        val atTop = if (gridLayout) gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 else listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        AnimatedVisibility(visible = atTop, enter = fadeIn(tween(140)), exit = fadeOut(tween(100))) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SongSortButton(
                    sortMode = sortMode,
                    ascending = ascending,
                    labels = listOf("Nombre", "Artista", "Álbum", "Duración", "Fecha agregada", "Reproducciones"),
                    onSort = { mode -> viewModel.setSongSort(mode); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("songs_mode", mode).apply() },
                    onAscending = { value -> viewModel.setSongAscending(value); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putBoolean("songs_ascending", value).apply() },
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onShuffle, modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = "Reproducir canciones en aleatorio", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { gridLayout = !gridLayout; layoutPreferences.edit().putBoolean("songs_grid", gridLayout).apply() }) {
                    Icon(if (gridLayout) Icons.Outlined.ViewList else Icons.Outlined.ViewModule, contentDescription = if (gridLayout) "Mostrar lista" else "Mostrar cuadrícula", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            SongPagingList(songs, onPlay, onMore, onSwipeEnqueue, cardRelief, gridLayout, listState, gridState, query)
            AlphabetIndexRail(listState.isScrollInProgress || gridState.isScrollInProgress, { letter ->
                indexScrollJob?.cancel()
                indexScrollJob = scope.launch {
                    if (songs.itemCount == 0) return@launch
                    if (sortMode != 0 || !ascending) {
                        viewModel.setSongSort(0)
                        viewModel.setSongAscending(true)
                        context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("songs_mode", 0).putBoolean("songs_ascending", true).apply()
                        delay(120)
                    }
                    val index = indexCache[letter] ?: viewModel.indexForSongs(letter).also { indexCache[letter] = it }
                    val target = index.coerceIn(0, songs.itemCount - 1)
                    if (gridLayout) gridState.scrollToItem(target) else listState.scrollToItem(target)
                }
            }, Modifier.align(Alignment.CenterEnd), visibleLetter)
        }
    }
}

@Composable
private fun SongPagingList(
    songs: androidx.paging.compose.LazyPagingItems<Song>,
    onPlay: (List<Song>, Song) -> Unit,
    onMore: (Song) -> Unit,
    onSwipeEnqueue: (Song) -> Unit,
    cardRelief: Boolean,
    gridLayout: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    searchQuery: String,
) {
    val refreshState = songs.loadState.refresh
    if (refreshState is LoadState.Error) {
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(38.dp))
            Text("No se pudieron cargar las canciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(refreshState.error.localizedMessage ?: "Error al leer la biblioteca local", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button(onClick = songs::retry) { Text("Reintentar") }
        }
    } else if (refreshState is LoadState.Loading && songs.itemCount == 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() }
    } else if (songs.itemCount == 0) {
        val searching = searchQuery.isNotBlank()
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(104.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(if (searching) Icons.Outlined.ManageSearch else Icons.Outlined.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(42.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(if (searching) "No encontramos “${searchQuery.trim()}”" else "Tu biblioteca está vacía", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(if (searching) "Prueba otro nombre o busca por artista, canción o álbum." else "Añade música o revisa el acceso a tus carpetas.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    } else if (!gridLayout) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(count = songs.itemCount, key = { index -> songs.peek(index)?.id ?: "song-$index" }) { index ->
                songs[index]?.let { song -> SongRow(song, onClick = { onPlay(songs.itemSnapshotList.items, song) }, onMore = { onMore(song) }, onSwipeRight = { onSwipeEnqueue(song) }, cardRelief = false, showArtwork = true, compact = true) }
            }
            when (val append = songs.loadState.append) {
                is LoadState.Loading -> item { LoadingFooter() }
                is LoadState.Error -> item { Button(onClick = songs::retry, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text("No se cargaron más canciones · Reintentar") } }
                else -> Unit
            }
        }
    } else {
        LazyVerticalGrid(state = gridState, columns = GridCells.Adaptive(156.dp), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(count = songs.itemCount, key = { index -> songs.peek(index)?.id ?: "song-grid-$index" }) { index ->
                songs[index]?.let { song ->
                    Card(Modifier.fillMaxWidth().pointerInput(song.id) {
                        var dragDistance = 0f
                        detectHorizontalDragGestures(onDragEnd = { if (dragDistance > 64.dp.toPx()) onSwipeEnqueue(song) }, onHorizontalDrag = { change, amount -> dragDistance += amount; change.consume() })
                    }.clickable { onPlay(songs.itemSnapshotList.items, song) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box {
                                SongArtwork(song.contentUri, song.artworkUri, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(13.dp)))
                                IconButton(onClick = { onMore(song) }, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(36.dp).background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = .88f), CircleShape)) { Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones de ${song.title}") }
                            }
                            Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            when (val append = songs.loadState.append) {
                is LoadState.Loading -> item { LoadingFooter() }
                is LoadState.Error -> item { Button(onClick = songs::retry, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text("Reintentar carga") } }
                else -> Unit
            }
        }
    }
}

@Composable
private fun AlbumsScreen(
    viewModel: LibraryViewModel,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onMoreAlbum: (AlbumSummary) -> Unit,
) {
    val playRelease = LocalReleasePlayback.current
    val context = LocalContext.current
    val layoutPreferences = remember { context.getSharedPreferences("beatlyd_layout", android.content.Context.MODE_PRIVATE) }
    val albums = viewModel.albums.collectAsLazyPagingItems()
    val sortMode by viewModel.albumSort.collectAsStateWithLifecycle()
    val ascending by viewModel.albumAscending.collectAsStateWithLifecycle()
    var grid by rememberSaveable { mutableStateOf(layoutPreferences.getBoolean("albums_grid", false)) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = layoutPreferences.getInt("albums_list_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("albums_list_offset", 0))
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = layoutPreferences.getInt("albums_grid_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("albums_grid_offset", 0))
    LaunchedEffect(listState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("albums_list_scroll", listState.firstVisibleItemIndex).apply() }
    LaunchedEffect(gridState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("albums_grid_scroll", gridState.firstVisibleItemIndex).apply() }
    DisposableEffect(listState, gridState) { onDispose { layoutPreferences.edit().putInt("albums_list_scroll", listState.firstVisibleItemIndex).putInt("albums_list_offset", listState.firstVisibleItemScrollOffset).putInt("albums_grid_scroll", gridState.firstVisibleItemIndex).putInt("albums_grid_offset", gridState.firstVisibleItemScrollOffset).apply() } }
    val visibleAlbum = if (albums.itemCount == 0) null else runCatching {
        val index = if (grid) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
        albums.peek(index.coerceIn(0, albums.itemCount - 1))
    }.getOrNull()
    val visibleAlbumLetter = visibleAlbum?.albumTitle?.firstOrNull()?.toAlphabetIndexLetter()
    val scope = rememberCoroutineScope()
    val indexCache = remember(albums.itemCount) { mutableMapOf<Char, Int>() }
    var indexScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    Column(Modifier.fillMaxSize()) {
    val atTop = if (grid) gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 else listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
    AnimatedVisibility(visible = atTop, enter = fadeIn(tween(120)), exit = fadeOut(tween(100))) {
    BrowseControls(
        sortMode, ascending, listOf("Nombre", "Artista", "Número de canciones"), "ÁLBUMES",
        onSort = { viewModel.setAlbumSort(it); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("albums_mode", it).apply() },
        onAscending = { viewModel.setAlbumAscending(it); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putBoolean("albums_ascending", it).apply() },
        onShuffle = {
            albums.itemSnapshotList.items.randomOrNull()?.let { album ->
                viewModel.playSongsForAlbum(album) { playRelease(it.shuffled()) }
            }
        },
        grid = grid, onGrid = { grid = !grid; layoutPreferences.edit().putBoolean("albums_grid", grid).apply() },
    )
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
    if (grid) LazyVerticalGrid(state = gridState, columns = GridCells.Adaptive(156.dp), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(count = albums.itemCount, key = { index -> albums.peek(index)?.let { "album-${it.albumTitle}-${it.albumArtistDisplay ?: it.artistDisplay}" } ?: "album-grid-$index" }) { index -> albums[index]?.let { album ->
            AlbumArtworkCard(
                album = album,
                grid = true,
                onOpen = { onOpenAlbum(album) },
                onMore = { onMoreAlbum(album) },
                onPlay = { viewModel.playSongsForAlbum(album) { playRelease(it) } },
            )
        } }
        if (albums.loadState.append is LoadState.Loading) item { LoadingFooter() }
    } else LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(count = albums.itemCount, key = { index -> albums.peek(index)?.let { "album-${it.albumTitle}-${it.albumArtistDisplay ?: it.artistDisplay}" } ?: "album-$index" }) { index ->
            albums[index]?.let { album ->
                AlbumArtworkCard(album, grid = false, onOpen = { onOpenAlbum(album) }, onMore = { onMoreAlbum(album) },
                    onPlay = { viewModel.playSongsForAlbum(album) { playRelease(it) } })
            }
        }
        if (albums.loadState.append is LoadState.Loading) item { LoadingFooter() }
    }
    if (albums.itemCount == 0) when (val load = albums.loadState.refresh) {
        is LoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() }
        is LoadState.Error -> Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("No se pudieron cargar los álbumes", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(load.error.localizedMessage ?: "Error al leer la biblioteca", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button(onClick = albums::retry) { Text("Reintentar") }
        }
        else -> Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Aún no hay álbumes", style = MaterialTheme.typography.titleMedium)
            Text("Los álbumes aparecerán cuando termine el análisis de tu música.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
    AlphabetIndexRail(listState.isScrollInProgress || gridState.isScrollInProgress, { letter ->
        indexScrollJob?.cancel()
        indexScrollJob = scope.launch {
            if (albums.itemCount == 0) return@launch
            if (sortMode != 0 || !ascending) {
                viewModel.setAlbumSort(0)
                viewModel.setAlbumAscending(true)
                context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("albums_mode", 0).putBoolean("albums_ascending", true).apply()
                delay(120)
            }
            val index = indexCache[letter] ?: viewModel.indexForAlbums(letter).also { indexCache[letter] = it }
            val target = index.coerceIn(0, albums.itemCount - 1)
            if (grid) gridState.scrollToItem(target) else listState.scrollToItem(target)
        }
    }, Modifier.align(Alignment.CenterEnd), visibleAlbumLetter)
    }
    }
}

@Composable
private fun AlbumDetailScreen(
    viewModel: LibraryViewModel,
    album: AlbumSummary,
    songs: List<Song>,
    description: String?,
    fullView: Boolean,
    onViewFull: () -> Unit,
    onViewPreview: () -> Unit,
    onOpenOtherAlbum: (AlbumSummary) -> Unit,
    onMoreOtherAlbum: (AlbumSummary) -> Unit,
    onMoreAlbum: (AlbumSummary) -> Unit,
    onBack: () -> Unit,
    onPlay: (Song) -> Unit,
    onMore: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val art = songs.firstNotNullOfOrNull { it.artworkUri } ?: album.artworkUri ?: album.albumId?.let(::albumArtworkUri)
    var albumArtistPhoto by remember(album.albumId, album.albumArtistDisplay, album.artistDisplay) { mutableStateOf<String?>(null) }
    var albumArtistHasMoreAlbums by remember(album.albumId, album.albumArtistDisplay, album.artistDisplay) { mutableStateOf(false) }
    var otherArtistAlbums by remember(album.albumId, album.albumArtistDisplay, album.artistDisplay) { mutableStateOf(emptyList<AlbumSummary>()) }
    val albumArtistName = album.albumArtistDisplay?.takeIf(String::isNotBlank) ?: album.artistDisplay
    LaunchedEffect(album.albumId, albumArtistName) {
        if (fullView) return@LaunchedEffect
        viewModel.loadArtistWithMetadata(albumArtistName) { artist ->
            albumArtistPhoto = artist?.imageUri
            if (artist != null) viewModel.playSongsForArtist(artist.id) { artistSongs ->
                val groups = artistSongs.asSequence()
                    .filter { !it.albumTitle.isNullOrBlank() }
                    .groupBy { "${it.albumTitle!!.trim().lowercase()}|${(it.albumArtistDisplay ?: it.artistDisplay).trim().lowercase()}" }
                    .values
                    .filter { group -> group.none { it.albumTitle.equals(album.albumTitle, ignoreCase = true) && (it.albumArtistDisplay ?: it.artistDisplay).equals(albumArtistName, ignoreCase = true) } }
                    .sortedBy { it.first().albumTitle.orEmpty().lowercase() }
                otherArtistAlbums = groups.map { group ->
                    val first = group.first()
                    AlbumSummary(first.albumTitle.orEmpty(), first.artistDisplay, group.size, null, first.artworkUri, first.contentUri, first.albumArtistDisplay)
                }
                albumArtistHasMoreAlbums = otherArtistAlbums.isNotEmpty()
            }
        }
    }
    val totalDuration = remember(songs) { songs.sumOf { it.durationMs } }
    val orderedTracks = remember(songs) {
        songs.sortedWith(compareBy<Song>({ it.discNumber ?: 1 }, { it.trackNumber ?: Int.MAX_VALUE }, { it.title.lowercase() }))
    }
    if (fullView) {
        val groupedDiscs = remember(orderedTracks) { orderedTracks.groupBy { it.discNumber ?: 1 }.toSortedMap() }
        val showDiscHeaders = orderedTracks.any { it.discNumber != null } || groupedDiscs.size > 1
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver al álbum") }
                Text(album.albumTitle, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { onMoreAlbum(album) }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones del álbum") }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                groupedDiscs.forEach { (disc, tracks) ->
                    if (showDiscHeaders) item(key = "disc-heading-$disc") {
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("DISCO $disc", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.1.sp, fontWeight = FontWeight.SemiBold)
                            Text("${tracks.size} PISTAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .8.sp)
                        }
                    }
                    itemsIndexed(tracks, key = { _, song -> "album-full-${disc}-${song.id}" }) { _, song ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Text(song.trackNumber?.toString() ?: "—", Modifier.width(32.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            Box(Modifier.weight(1f)) {
                                SongRow(song, onClick = { onPlay(song) }, onMore = { onMore(song) }, cardRelief = false, showArtwork = false, compact = true)
                            }
                        }
                    }
                }
                if (orderedTracks.isEmpty() && album.trackCount > 0) item { LoadingFooter() }
            }
        }
        return
    }
    val ambientMotion = rememberInfiniteTransition(label = "albumAmbientShape").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "albumAmbientShapeProgress",
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(520.dp).clipToBounds()) {
                if (art != null) SongArtwork(album.contentUri.orEmpty(), art, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.12f
                    scaleY = 1.12f
                }.blur(38.dp).alpha(.42f), blurredBackground = true)
                val ambientPrimary = MaterialTheme.colorScheme.primary.copy(alpha = .16f)
                val ambientTertiary = MaterialTheme.colorScheme.tertiary.copy(alpha = .12f)
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize().blur(42.dp).alpha(.75f)) {
                    val radius = size.minDimension * .22f
                    val progress = ambientMotion.value
                    drawCircle(ambientPrimary, radius, center = androidx.compose.ui.geometry.Offset(size.width * (.22f + .48f * progress), size.height * .34f))
                    drawCircle(ambientTertiary, radius * .82f, center = androidx.compose.ui.geometry.Offset(size.width * (.76f - .42f * progress), size.height * .66f))
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background.copy(alpha = .18f), MaterialTheme.colorScheme.background.copy(alpha = .72f), MaterialTheme.colorScheme.background))))
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver") }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onMoreAlbum(album) }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones del álbum") }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.fillMaxHeight(.88f).aspectRatio(1f)
                                .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .68f), MaterialTheme.colorScheme.tertiary.copy(alpha = .36f), Color.Transparent)), RoundedCornerShape(32.dp))
                                .blur(26.dp),
                        )
                        SongArtwork(album.contentUri.orEmpty(), art, Modifier.fillMaxHeight(.92f).aspectRatio(1f).shadow(22.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)))
                    }
                    Text(album.albumTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(buildString {
                        songs.firstOrNull()?.year?.let { append(it); append("  ·  ") }
                        append("${songs.size} canciones")
                        if (totalDuration > 0) { append("  ·  "); append(formatAlbumDuration(totalDuration)) }
                    }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { songs.firstOrNull()?.let(onPlay) }, enabled = songs.isNotEmpty(), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null); Text("  Reproducir")
                        }
                        IconButton(onClick = { songs.shuffled().firstOrNull()?.let(onPlay) }, enabled = songs.isNotEmpty(), modifier = Modifier.size(52.dp)) {
                            Icon(Icons.Outlined.Shuffle, contentDescription = "Reproducir aleatoriamente", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 18.dp).clickable { onOpenArtist(album.albumArtistDisplay ?: album.artistDisplay) }, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    SongArtwork(null, albumArtistPhoto, Modifier.size(54.dp).clip(CircleShape))
                    Column(Modifier.weight(1f)) {
                        Text("ARTISTA DEL ÁLBUM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.2.sp)
                        Text(album.albumArtistDisplay ?: album.artistDisplay, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Canciones", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            songs.isEmpty() && album.trackCount > 0 -> "Cargando pistas…"
                            fullView -> "${album.trackCount} pistas · álbum completo"
                            else -> "Primeras ${minOf(album.trackCount, 5)} pistas"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = if (fullView) onViewPreview else onViewFull, enabled = songs.isNotEmpty()) {
                    Text(if (fullView) "Vista previa" else "Ver todo")
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
        itemsIndexed(if (fullView) songs else songs.take(5), key = { _, song -> "album-track-${song.id}" }) { index, song ->
            Column(Modifier.fillMaxWidth()) {
                val previousDisc = (if (index > 0) songs.getOrNull(index - 1)?.discNumber else null) ?: 1
                val currentDisc = song.discNumber ?: 1
                if (fullView && currentDisc != previousDisc || fullView && index == 0 && songs.map { it.discNumber ?: 1 }.distinct().size > 1) {
                    Text("Disco $currentDisc", Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp, bottom = 5.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(song.trackNumber?.toString() ?: (index + 1).toString(), modifier = Modifier.width(30.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Box(Modifier.weight(1f)) {
                        SongRow(song, onClick = { onPlay(song) }, onMore = { onMore(song) }, cardRelief = false, showArtwork = false, leadingIndex = null, compact = true)
                    }
                }
            }
        }
        if (songs.isEmpty() && album.trackCount > 0) item { LoadingFooter() }
        if (!description.isNullOrBlank()) item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Acerca de este álbum", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (albumArtistHasMoreAlbums && otherArtistAlbums.isNotEmpty()) item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Más álbumes de $albumArtistName", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Otros discos de este artista", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onOpenArtist(albumArtistName) }) { Text("Ver más"); Icon(Icons.Outlined.ChevronRight, null) }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(otherArtistAlbums, key = { "more-${it.albumTitle}-${it.albumArtistDisplay}" }) { other ->
                        Column(
                            Modifier.width(148.dp).clip(RoundedCornerShape(18.dp)).clickable { onOpenOtherAlbum(other) }.padding(7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))) {
                                SongArtwork(other.contentUri.orEmpty(), other.artworkUri, Modifier.fillMaxSize())
                                val playRelease = LocalReleasePlayback.current
                                Surface(Modifier.align(Alignment.BottomStart).padding(6.dp), shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    IconButton(onClick = { viewModel.playSongsForAlbum(other) { playRelease(it) } }, modifier = Modifier.size(38.dp)) {
                                        Icon(Icons.Outlined.PlayArrow, "Reproducir álbum", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Surface(Modifier.align(Alignment.TopEnd).padding(6.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    IconButton(onClick = { onMoreOtherAlbum(other) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Outlined.MoreVert, "Opciones del álbum")
                                    }
                                }
                            }
                            Text(other.albumTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(other.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistWrappedScreen(viewModel: LibraryViewModel, onBack: () -> Unit, onPlaySongId: (Long) -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WrappedStoryContent(viewModel, onBack, onPlaySongId)
        }
    }
}

@Composable
private fun WrappedStoryContent(viewModel: LibraryViewModel, onBack: () -> Unit, onPlaySongId: (Long) -> Unit) {
    val host = LocalContext.current
    androidx.compose.runtime.DisposableEffect(host) {
        var current: android.content.Context = host
        while (current is android.content.ContextWrapper && current !is android.app.Activity) current = current.baseContext
        val activity = current as? android.app.Activity
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { if (previous != null) activity?.requestedOrientation = previous }
    }
    val range = remember {
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_YEAR, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        val start = calendar.timeInMillis
        calendar.add(java.util.Calendar.YEAR, 1)
        start to calendar.timeInMillis
    }
    val wrappedFlow = remember(viewModel, range) { viewModel.observeWrapped(range.first, range.second) }
    val data by wrappedFlow.collectAsStateWithLifecycle(initialValue = com.beatlyd.data.local.relation.WrappedSnapshot())
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val timeFlow = remember(viewModel, range) { viewModel.observeWrappedTime(range.first, range.second) }
    val timeBuckets by timeFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val peakHour = remember(timeBuckets) { timeBuckets.groupBy { it.hour }.maxByOrNull { (_, rows) -> rows.sumOf { it.listenedMillis } }?.key }
    val peakMonth = remember(timeBuckets) { timeBuckets.groupBy { it.month }.maxByOrNull { (_, rows) -> rows.sumOf { it.listenedMillis } }?.key }
    val stories = remember { (0..7).toList() }
    val pager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { stories.size })
    val context = LocalContext.current
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val bitmap = ShareCardRenderer.renderWrapped(context, data, year.toString(), android.graphics.Color.rgb(36, 67, 112))
            if (bitmap != null) runCatching { context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            bitmap?.recycle()
        }
    }
    var storyHeld by remember { mutableStateOf(false) }
    val storyScope = rememberCoroutineScope()
    val progress = remember(pager.settledPage) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(pager.settledPage, pager.isScrollInProgress, storyHeld) {
        val page = pager.settledPage
        if (!storyHeld && !pager.isScrollInProgress && page < stories.lastIndex) {
            progress.animateTo(1f, tween(((1f - progress.value) * 8000).toInt().coerceAtLeast(1), easing = LinearEasing))
            storyScope.launch { if (pager.settledPage == page) pager.animateScrollToPage(page + 1) }
        }
    }
    val currentStory by androidx.compose.runtime.rememberUpdatedState(pager.currentPage)
    var lastStorySong by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(pager.currentPage, data.songs.isNotEmpty()) {
        val page = pager.currentPage
        fun playStorySong(id: Long?) {
            if (currentStory == page && id != null && id != lastStorySong) {
                lastStorySong = id
                onPlaySongId(id)
            }
        }
        when (page) {
            3 -> data.artists.firstOrNull()?.let { artist ->
                val ranked = data.songs.firstOrNull { it.artistDisplay.contains(artist.label, true) }
                if (ranked != null) playStorySong(ranked.songId)
                else viewModel.playSongsForArtist(artist.artistId) { playStorySong(it.firstOrNull()?.id) }
            }
            5 -> data.albums.firstOrNull()?.let { album ->
                val ranked = data.songs.firstOrNull { it.albumId == album.albumId && album.albumId != null }
                if (ranked != null) playStorySong(ranked.songId)
                else viewModel.playSongsForAlbum(album.label) { playStorySong(it.firstOrNull()?.id) }
            }
            else -> playStorySong(data.songs.firstOrNull()?.songId)
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver a estadísticas") }
            Text("Wrapped · $year", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                    val bitmap = ShareCardRenderer.renderWrapped(context, data, year.toString(), android.graphics.Color.rgb(36, 67, 112)) ?: return@launch
                    val uri = ShareCardRenderer.createShareUri(context, bitmap); bitmap.recycle()
                    if (uri != null) runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, "Compartir Wrapped")) }
                }
            }) { Icon(Icons.Outlined.Share, "Compartir Wrapped") }
            IconButton(onClick = { saveLauncher.launch("Beatlyd-Wrapped-$year.png") }) { Icon(Icons.Outlined.Download, "Guardar Wrapped") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(stories.size) { i ->
                Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    val fraction = when { i < pager.currentPage -> 1f; i == pager.currentPage -> progress.value; else -> 0f }
                    Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
        androidx.compose.foundation.pager.HorizontalPager(state = pager, modifier = Modifier.weight(1f), pageSpacing = 8.dp) { page ->
            val topSong = data.songs.firstOrNull()
            val topArtist = data.artists.firstOrNull()
            Card(Modifier.fillMaxSize().pointerInput(pager, page) {
                detectTapGestures(
                    onPress = {
                        storyHeld = true
                        try { tryAwaitRelease() } finally { storyHeld = false }
                    },
                    onTap = { tap ->
                        val target = if (tap.x < size.width * .35f) page - 1 else page + 1
                        if (target in stories.indices) storyScope.launch { pager.animateScrollToPage(target) }
                    },
                )
            }, shape = RoundedCornerShape(0.dp), colors = CardDefaults.cardColors(containerColor = listOf(Color(0xFF17233C), Color(0xFF4B2146), Color(0xFF16443D), Color(0xFF492B23))[page % 4])) {
                Box(Modifier.fillMaxSize()) {
                    val storyArt = if (page == 3) topArtist?.artworkUri else topSong?.artworkUri
                    if (storyArt != null) {
                        val drift by rememberInfiniteTransition(label = "wrapped artwork").animateFloat(
                            0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "drift")
                        SongArtwork(null, storyArt, Modifier.fillMaxSize().graphicsLayer {
                            scaleX = 1.05f + drift * .08f
                            scaleY = 1.05f + drift * .08f
                        })
                    }
                    val storyColors = listOf(Color(0xFF24497A), Color(0xFF703352), Color(0xFF803D27), Color(0xFF176358), Color(0xFF49347B), Color(0xFF833341), Color(0xFF285D73), Color(0xFF65441F))
                    val storyColor = storyColors[page % storyColors.size]
                    val animatedColor by androidx.compose.animation.animateColorAsState(storyColor, tween(650), label = "storyColor")
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(animatedColor.copy(alpha = .56f), animatedColor.copy(alpha = .78f), Color(0xFF11131F))))) 
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.Start) {
                    Text("BEATLYD · TU AÑO EN MÚSICA", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.5.sp)
                    when (page) {
                        0 -> { Text("Tu año tuvo\nuna banda sonora", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black); Text("$year · tus momentos musicales", style = MaterialTheme.typography.titleMedium) }
                        1 -> { Text("Así escuchaste", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text(data.totals.listenedMillis.toWrappedTime(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black); Text("${data.totals.totalPlays} reproducciones · ${data.totals.uniqueSongs} canciones · ${data.totals.uniqueArtists} artistas") }
                        2 -> { Text("Tu canción número uno", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); topSong?.let { SongArtwork(it.contentUri, it.artworkUri, Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))); Text(it.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("${it.artistDisplay} · ${it.plays} reproducciones"); FilledTonalButton(onClick = { onPlaySongId(it.songId) }) { Icon(Icons.Outlined.PlayArrow, null); Text("  Escuchar") } } ?: Text("Sigue escuchando para crear tu resumen.") }
                        3 -> { Text("Tu artista principal", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); topArtist?.let { SongArtwork(null, it.artworkUri, Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))); Text(it.label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("${it.listenedMillis.toWrappedTime()} · ${it.plays} reproducciones") } ?: Text("Aún no hay suficientes reproducciones.") }
                        4 -> { Text("Tus 5 canciones", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); data.songs.take(5).forEachIndexed { i, song -> Row(Modifier.fillMaxWidth().clickable { onPlaySongId(song.songId) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text("${i + 1}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); SongArtwork(song.contentUri, song.artworkUri, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))); Column(Modifier.weight(1f)) { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold); Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall) }; Text(song.plays.toString(), fontWeight = FontWeight.Bold) } } }
                        6 -> {
                            Text("Tu horario musical", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(peakHour?.let { "%02d:00".format(it) } ?: "Sin datos", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black)
                            Text("Tu hora con más tiempo de escucha")
                        }
                        7 -> {
                            Text("Las estaciones de tu año", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            val season = peakMonth?.let { listOf("Invierno", "Primavera", "Verano", "Otoño")[(it % 12) / 3] }
                            Text(season ?: "Sin datos", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
                            Text("Estación con más tiempo de escucha")
                            Text("Tus sonidos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            data.genres.take(4).forEach { Text("${it.label} · ${it.plays} reproducciones") }
                        }
                        else -> { Text("Álbumes que te acompañaron", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); data.albums.take(4).forEach { album -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { SongArtwork(null, album.artworkUri, Modifier.size(62.dp).clip(RoundedCornerShape(14.dp))); Column { Text(album.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${album.artistDisplay} · ${album.plays} reproducciones", style = MaterialTheme.typography.bodySmall) } } }; Text("Tus géneros: ${data.genres.take(4).joinToString(" · ") { it.label }}") }
                    }
                    }
                    }
                }
            }
        }
        Text("Mantén para pausar · ${pager.currentPage + 1}/${stories.size}", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}

private data class WrappedLine(val number: String, val title: String, val subtitle: String, val contentUri: String?, val artworkUri: String?, val plays: Long, val songId: Long? = null)

@Composable
private fun WrappedRankingCard(title: String, rows: List<WrappedLine>, onPlaySongId: ((Long) -> Unit)?) {
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            rows.forEach { row -> Row(Modifier.fillMaxWidth().then(if (row.songId != null && onPlaySongId != null) Modifier.clickable { row.songId?.let { id -> onPlaySongId.invoke(id) } } else Modifier), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(row.number, modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SongArtwork(row.contentUri, row.artworkUri, Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)))
                Column(Modifier.weight(1f)) { Text(row.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(row.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Text(row.plays.toString(), fontWeight = FontWeight.Bold)
            } }
        }
    }
}

private fun Long.toWrappedTime(): String {
    val minutes = (this / 60_000L).coerceAtLeast(0)
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
}

@Composable
private fun ArtistsScreen(viewModel: LibraryViewModel, onPlaySongId: (Long) -> Unit, onOpenArtist: (ArtistSummary) -> Unit) {
    val context = LocalContext.current
    val layoutPreferences = remember { context.getSharedPreferences("beatlyd_layout", android.content.Context.MODE_PRIVATE) }
    val artists = viewModel.artists.collectAsLazyPagingItems()
    val sortMode by viewModel.artistSort.collectAsStateWithLifecycle()
    val ascending by viewModel.artistAscending.collectAsStateWithLifecycle()
    var grid by rememberSaveable { mutableStateOf(layoutPreferences.getBoolean("artists_grid", false)) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = layoutPreferences.getInt("artists_list_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("artists_list_offset", 0))
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = layoutPreferences.getInt("artists_grid_scroll", 0), initialFirstVisibleItemScrollOffset = layoutPreferences.getInt("artists_grid_offset", 0))
    LaunchedEffect(listState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("artists_list_scroll", listState.firstVisibleItemIndex).apply() }
    LaunchedEffect(gridState.firstVisibleItemIndex) { layoutPreferences.edit().putInt("artists_grid_scroll", gridState.firstVisibleItemIndex).apply() }
    DisposableEffect(listState, gridState) { onDispose { layoutPreferences.edit().putInt("artists_list_scroll", listState.firstVisibleItemIndex).putInt("artists_list_offset", listState.firstVisibleItemScrollOffset).putInt("artists_grid_scroll", gridState.firstVisibleItemIndex).putInt("artists_grid_offset", gridState.firstVisibleItemScrollOffset).apply() } }
    val visibleArtist = if (artists.itemCount == 0) null else runCatching {
        val index = if (grid) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
        artists.peek(index.coerceIn(0, artists.itemCount - 1))
    }.getOrNull()
    val visibleArtistLetter = visibleArtist?.artist?.name?.firstOrNull()?.toAlphabetIndexLetter()
    val scope = rememberCoroutineScope()
    val indexCache = remember(artists.itemCount) { mutableMapOf<Char, Int>() }
    var indexScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    Column(Modifier.fillMaxSize()) {
    val atTop = if (grid) gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 else listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
    AnimatedVisibility(visible = atTop, enter = fadeIn(tween(120)), exit = fadeOut(tween(100))) {
    val playRelease = LocalReleasePlayback.current
    BrowseControls(
        sortMode, ascending, listOf("Nombre", "Número de canciones"), "ARTISTAS",
        onSort = { viewModel.setArtistSort(it); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("artists_mode", it).apply() },
        onAscending = { viewModel.setArtistAscending(it); context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putBoolean("artists_ascending", it).apply() },
        onShuffle = {
            artists.itemSnapshotList.items.randomOrNull()?.let { artist ->
                viewModel.playSongsForArtist(artist.artist.id) { playRelease(it.shuffled()) }
            }
        },
        grid = grid, onGrid = { grid = !grid; layoutPreferences.edit().putBoolean("artists_grid", grid).apply() },
    )
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
    if (artists.itemCount == 0 && artists.loadState.refresh is LoadState.Loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() }
    } else if (artists.itemCount == 0 && artists.loadState.refresh is LoadState.Error) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(10.dp))
            Text("No se pudo cargar la lista", style = MaterialTheme.typography.titleMedium)
            Text("Conservamos tu biblioteca. Intenta cargarla de nuevo.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { artists.retry() }) { Text("Reintentar") }
        }
    } else if (artists.itemCount == 0 && artists.loadState.refresh is LoadState.NotLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyCollection("Aún no hay artistas", "Los artistas aparecerán al cargar la biblioteca.", Icons.Outlined.PersonOutline) { } }
    } else if (grid) LazyVerticalGrid(state = gridState, columns = GridCells.Adaptive(156.dp), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(count = artists.itemCount, key = { index -> artists.peek(index)?.artist?.id ?: "artist-grid-$index" }) { index -> artists[index]?.let { artist ->
            LaunchedEffect(artist.artist.id, artist.artist.imageUri, artist.artist.biography) {
                if (artist.artist.imageUri.isNullOrBlank() || artist.artist.biography.isNullOrBlank()) viewModel.prefetchArtistMetadata(artist.artist.id, artist.artist.name)
            }
            BrowseGridCard(artist.artist.name, "", artist.artist.imageUri, true, centerTitle = true) { onOpenArtist(artist) }
        } }
        if (artists.loadState.append is LoadState.Loading) item { LoadingFooter() }
    } else LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(count = artists.itemCount, key = { index -> artists.peek(index)?.artist?.id ?: "artist-$index" }) { index ->
            artists[index]?.let { artist ->
                LaunchedEffect(artist.artist.id, artist.artist.imageUri, artist.artist.biography) {
                    if (artist.artist.imageUri.isNullOrBlank() || artist.artist.biography.isNullOrBlank()) viewModel.prefetchArtistMetadata(artist.artist.id, artist.artist.name)
                }
                SimpleBrowseCard(Icons.Outlined.PersonOutline, artist.artist.name, "", onClick = { onOpenArtist(artist) }, artworkUri = artist.artist.imageUri, circularArtwork = true)
            }
        }
        if (artists.loadState.append is LoadState.Loading) item { LoadingFooter() }
    }
    AlphabetIndexRail(listState.isScrollInProgress || gridState.isScrollInProgress, { letter ->
        indexScrollJob?.cancel()
        indexScrollJob = scope.launch {
            if (artists.itemCount == 0) return@launch
            if (sortMode != 0 || !ascending) {
                viewModel.setArtistSort(0)
                viewModel.setArtistAscending(true)
                context.getSharedPreferences("beatlyd_sort", android.content.Context.MODE_PRIVATE).edit().putInt("artists_mode", 0).putBoolean("artists_ascending", true).apply()
                delay(120)
            }
            val index = indexCache[letter] ?: viewModel.indexForArtists(letter).also { indexCache[letter] = it }
            val target = index.coerceIn(0, artists.itemCount - 1)
            if (grid) gridState.scrollToItem(target) else listState.scrollToItem(target)
        }
    }, Modifier.align(Alignment.CenterEnd), visibleArtistLetter)
    }
    }
}

@Composable
private fun AlbumArtworkCard(
    album: AlbumSummary,
    grid: Boolean,
    onOpen: () -> Unit,
    onMore: () -> Unit,
    onPlay: () -> Unit,
) {
    val image = album.artworkUri ?: album.albumId?.let(::albumArtworkUri)
    val cardRelief = LocalContext.current.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true)
    Card(
        modifier = Modifier.fillMaxWidth().motionClick(onOpen),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        if (grid) {
            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(15.dp))) {
                    SongArtwork(album.contentUri.orEmpty(), image, Modifier.fillMaxSize().clickable(onClick = onOpen), thumbnailPx = 384)
                    Surface(Modifier.align(Alignment.BottomStart).padding(7.dp), shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f), tonalElevation = 3.dp) {
                        IconButton(onClick = onPlay, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Outlined.PlayArrow, "Reproducir ${album.albumTitle}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(Modifier.align(Alignment.TopEnd).padding(5.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f), tonalElevation = 3.dp) {
                        IconButton(onClick = onMore, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones de ${album.albumTitle}", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(album.albumTitle, Modifier.clickable(onClick = onOpen), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(album.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SongArtwork(album.contentUri.orEmpty(), image, Modifier.size(72.dp).clip(RoundedCornerShape(15.dp)).clickable(onClick = onOpen), thumbnailPx = 240)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(album.albumTitle, Modifier.clickable(onClick = onOpen), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(album.artistDisplay, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onMore, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones de ${album.albumTitle}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BrowseGridCard(title: String, subtitle: String, imageUri: String?, circular: Boolean, audioUri: String? = null, centerTitle: Boolean = false, onClick: () -> Unit) {
    val cardRelief = LocalContext.current.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true)
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp), colors = CardDefaults.cardColors(containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SongArtwork(audioUri, imageUri, Modifier.fillMaxWidth().aspectRatio(1f).clip(if (circular) CircleShape else RoundedCornerShape(15.dp)), thumbnailPx = 384, placeholderIcon = if (circular) Icons.Outlined.PersonOutline else Icons.Outlined.MusicNote)
            Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(title) ?: title, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(subtitle) ?: subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BrowseControls(
    sortMode: Int, ascending: Boolean, labels: List<String>, section: String,
    onSort: (Int) -> Unit, onAscending: (Boolean) -> Unit, onShuffle: () -> Unit,
    grid: Boolean, onGrid: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        SongSortButton(sortMode, ascending, labels, onSort, onAscending, section)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onShuffle, modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Icon(Icons.Outlined.Shuffle, "Reproducir aleatoriamente", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onGrid) {
            Icon(if (grid) Icons.Outlined.ViewList else Icons.Outlined.ViewModule, if (grid) "Mostrar lista" else "Mostrar cuadrícula")
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun SongSortButton(
    sortMode: Int,
    ascending: Boolean,
    labels: List<String>,
    onSort: (Int) -> Unit,
    onAscending: (Boolean) -> Unit,
    section: String = "CANCIONES",
) {
    var open by remember { mutableStateOf(false) }
    val activeLabel = labels.getOrNull(sortMode).orEmpty().uppercase()
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(activeLabel, style = MaterialTheme.typography.labelLarge, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold)
            Icon(if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward, contentDescription = if (ascending) "Ascendente" else "Descendente", modifier = Modifier.size(18.dp))
        }
    }
    if (open) ModalBottomSheet(
        onDismissRequest = { open = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(section, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    Text("Ordenar por", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(true, false).forEach { direction ->
                        Surface(onClick = { onAscending(direction) }, shape = RoundedCornerShape(18.dp),
                            color = if (ascending == direction) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(if (direction) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward, if (direction) "Ascendente" else "Descendente", Modifier.size(16.dp))
                                Text(if (direction) "ASC" else "DESC", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                labels.forEachIndexed { index, label ->
                    val selected = index == sortMode
                    Surface(
                        onClick = { onSort(index); open = false },
                        shape = RoundedCornerShape(17.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            if (selected) Icon(Icons.Outlined.Check, contentDescription = "Seleccionado", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortMenuButton(sortMode: Int, onSort: (Int) -> Unit, ascending: Boolean, onAscending: (Boolean) -> Unit, labels: List<String>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(if (ascending) "↑ Asc" else "↓ Desc", color = MaterialTheme.colorScheme.primary)
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Opciones de orden", tint = MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            labels.forEachIndexed { index, label ->
                DropdownMenuItem(
                    text = { Text(if (index == sortMode) "✓ $label" else label) },
                    onClick = { onSort(index); expanded = false },
                )
            }
            androidx.compose.material3.HorizontalDivider()
            DropdownMenuItem(text = { Text(if (ascending) "Orden descendente" else "Orden ascendente") }, onClick = { onAscending(!ascending); expanded = false })
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun ArtistDetailActionModals(
    uiState: ArtistDetailUiState,
    playlists: List<com.beatlyd.data.local.entity.PlaylistEntity>,
    photoOptions: List<com.beatlyd.data.metadata.ArtistPhotoOption>,
    photoSearchRunning: Boolean,
    actionsOpen: Boolean,
    onDismissActions: () -> Unit,
    isPinned: Boolean,
    onTogglePinned: (Long) -> Unit,
    addTagOpen: Boolean,
    onDismissAddTag: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onEnqueue: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onPickPhoto: (com.beatlyd.data.local.entity.ArtistEntity) -> Unit,
    onSearchPhotos: (String) -> Unit,
    onSelectPhoto: (com.beatlyd.data.metadata.ArtistPhotoOption) -> Unit,
    onChangeSongSort: (ArtistSongSortMode, Boolean) -> Unit,
    onChangeAlbumSort: (ArtistAlbumSortMode, Boolean) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
) {
    val artist = uiState.artist ?: return
    var chooseCoverOpen by remember { mutableStateOf(false) }
    var photoResultsOpen by remember { mutableStateOf(false) }
    var playlistPickerOpen by remember { mutableStateOf(false) }
    var songSortOpen by remember { mutableStateOf(false) }
    var albumSortOpen by remember { mutableStateOf(false) }
    var tagDraft by remember { mutableStateOf("") }

    if (actionsOpen) ModalBottomSheet(onDismissRequest = onDismissActions) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(uiState.artistName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            ArtistModalAction(Icons.Outlined.PushPin, if (isPinned) "Quitar de Fijadas" else "Fijar en Inicio") { onDismissActions(); onTogglePinned(artist.id) }
            ArtistModalAction(Icons.Outlined.Shuffle, "Aleatorio") { onDismissActions(); onShufflePlay() }
            ArtistModalAction(Icons.Outlined.PlayCircleOutline, "Reproducir a continuación") { onDismissActions(); onPlayNext() }
            ArtistModalAction(Icons.AutoMirrored.Outlined.QueueMusic, "Agregar a la cola") { onDismissActions(); onEnqueue() }
            ArtistModalAction(Icons.AutoMirrored.Outlined.PlaylistAdd, "Agregar a lista de reproducción") { onDismissActions(); playlistPickerOpen = true }
            ArtistModalAction(Icons.Outlined.ImageSearch, "Elegir portada") { onDismissActions(); chooseCoverOpen = true }
            ArtistModalAction(Icons.AutoMirrored.Outlined.Sort, "Ordenar canciones") { onDismissActions(); songSortOpen = true }
            ArtistModalAction(Icons.Outlined.Album, "Ordenar álbumes") { onDismissActions(); albumSortOpen = true }
        }
    }
    if (chooseCoverOpen) AlertDialog(
        onDismissRequest = { chooseCoverOpen = false },
        title = { Text("Elegir portada de ${uiState.artistName}") },
        text = { Text("Selecciona una imagen de tu galería o busca en Deezer y TheAudioDB.") },
        confirmButton = { TextButton(onClick = { chooseCoverOpen = false; onPickPhoto(artist) }) { Text("Galería") } },
        dismissButton = { TextButton(onClick = { chooseCoverOpen = false; onSearchPhotos(uiState.artistName); photoResultsOpen = true }) { Text("Buscar en línea") } },
    )
    if (photoResultsOpen) AlertDialog(
        onDismissRequest = { photoResultsOpen = false },
        title = { Text("Elegir portada") },
        text = {
            when {
                photoSearchRunning -> Column(Modifier.fillMaxWidth().height(110.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { FilledTonalButton(onClick = {}, enabled = false, shape = RoundedCornerShape(18.dp)) { BeatlydLoadingIndicator(Modifier.size(18.dp)); Spacer(Modifier.width(10.dp)); Text("Buscando fotos en línea…") } }
                photoOptions.isEmpty() -> Text("No se encontraron fotos para este nombre.")
                else -> Column(Modifier.heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    photoOptions.forEach { option ->
                        TextButton(onClick = { onSelectPhoto(option); photoResultsOpen = false }) {
                            SongArtwork(null, option.imageUrl, Modifier.size(46.dp).clip(CircleShape))
                            Column(Modifier.padding(start = 10.dp), horizontalAlignment = Alignment.Start) {
                                Text(option.artistName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${option.source} · seleccionar foto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { photoResultsOpen = false }) { Text("Cerrar") } },
    )
    if (playlistPickerOpen) AlertDialog(
        onDismissRequest = { playlistPickerOpen = false }, title = { Text("Agregar a lista") },
        text = { Column(Modifier.heightIn(max = 340.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) { playlists.forEach { playlist -> TextButton(onClick = { onAddToPlaylist(playlist.id); playlistPickerOpen = false }) { Icon(Icons.AutoMirrored.Outlined.QueueMusic, null); Text("  ${playlist.name}") } }; if (playlists.isEmpty()) Text("Crea una lista desde el apartado Listas.") } },
        confirmButton = { TextButton(onClick = { playlistPickerOpen = false }) { Text("Cerrar") } },
    )
    if (songSortOpen) ModalBottomSheet(onDismissRequest = { songSortOpen = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CANCIONES", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
            Text("Ordenar por", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true, false).forEach { asc ->
                    FilterChip(selected = uiState.songSortAscending == asc, onClick = { onChangeSongSort(uiState.songSortMode, asc) }, label = { Text(if (asc) "Ascendente" else "Descendente") })
                }
            }
            ArtistSongSortMode.entries.forEach { mode ->
                Surface(onClick = { onChangeSongSort(mode, uiState.songSortAscending); songSortOpen = false },
                    shape = RoundedCornerShape(14.dp), color = if (uiState.songSortMode == mode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(mode.label, Modifier.fillMaxWidth().padding(15.dp), fontWeight = if (uiState.songSortMode == mode) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
    if (albumSortOpen) ModalBottomSheet(onDismissRequest = { albumSortOpen = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        var ascending by remember { mutableStateOf(uiState.albumSortAscending) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ÁLBUMES", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
            Text("Ordenar por", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true, false).forEach { asc ->
                    FilterChip(selected = ascending == asc, onClick = { ascending = asc }, label = { Text(if (asc) "Ascendente" else "Descendente") })
                }
            }
            ArtistAlbumSortMode.entries.forEach { mode ->
                Surface(onClick = { onChangeAlbumSort(mode, ascending); albumSortOpen = false },
                    shape = RoundedCornerShape(14.dp), color = if (uiState.albumSortMode == mode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(mode.label, Modifier.fillMaxWidth().padding(15.dp), fontWeight = if (uiState.albumSortMode == mode) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
    if (addTagOpen) AlertDialog(
        onDismissRequest = onDismissAddTag, title = { Text("Añadir etiqueta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (uiState.tags.isNotEmpty()) {
                    Text("Etiquetas actuales · toca × para quitar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        uiState.tags.forEach { tag ->
                            androidx.compose.material3.AssistChip(
                                onClick = { onRemoveTag(tag) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                label = { Text(tag, style = MaterialTheme.typography.titleSmall) },
                                trailingIcon = { Icon(Icons.Outlined.Cancel, contentDescription = "Quitar $tag", modifier = Modifier.size(20.dp)) },
                            )
                        }
                    }
                }
                TextField(tagDraft, { tagDraft = it }, label = { Text("Nueva etiqueta") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onAddTag(tagDraft); tagDraft = ""; onDismissAddTag() }, enabled = tagDraft.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismissAddTag) { Text("Cancelar") } },
    )
}

@Composable
private fun ArtistModalAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PlayerAction(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun DrawerAction(
    icon: ImageVector,
    label: String,
    count: Int? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val foreground = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (LocalDrawerIcons.current) Icon(icon, contentDescription = null, tint = foreground)
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = foreground)
        if (count != null) Text(formatCount(count), style = MaterialTheme.typography.labelMedium, color = foreground.copy(alpha = .72f))
    }
}

@Composable
private fun GenresScreen(viewModel: LibraryViewModel, onPlay: (List<Song>, Song) -> Unit, onMore: (Song) -> Unit, initialGenre: String? = null) {
    val context = LocalContext.current
    var genres by remember { mutableStateOf(emptyList<GenreSummary>()) }
    var selectedGenre by remember { mutableStateOf<GenreSummary?>(null) }
    var genreSongs by remember { mutableStateOf(emptyList<Song>()) }
    var loadingGenres by remember { mutableStateOf(true) }
    var loadingSongs by remember { mutableStateOf(false) }
    val genrePreferences = remember { context.getSharedPreferences("beatlyd_layout", android.content.Context.MODE_PRIVATE) }
    val genreListState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = genrePreferences.getInt("genres_list_scroll", 0), initialFirstVisibleItemScrollOffset = genrePreferences.getInt("genres_list_offset", 0))
    LaunchedEffect(genreListState.firstVisibleItemIndex) { genrePreferences.edit().putInt("genres_list_scroll", genreListState.firstVisibleItemIndex).apply() }
    DisposableEffect(genreListState) { onDispose { genrePreferences.edit().putInt("genres_list_scroll", genreListState.firstVisibleItemIndex).putInt("genres_list_offset", genreListState.firstVisibleItemScrollOffset).apply() } }
    val genreScope = rememberCoroutineScope()
    var genreSort by rememberSaveable { mutableStateOf(genrePreferences.getInt("genres_sort", 0)) }
    var genreAscending by rememberSaveable { mutableStateOf(genrePreferences.getBoolean("genres_ascending", true)) }
    var genreGrid by rememberSaveable { mutableStateOf(genrePreferences.getBoolean("genres_grid", false)) }
    val genreGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val alphabeticalGenres = remember(genres, genreSort, genreAscending) {
        val sorted = if (genreSort == 1) genres.sortedBy { it.songCount } else genres.sortedBy { it.genreDisplay.lowercase(Locale.ROOT) }
        if (genreAscending) sorted else sorted.asReversed()
    }
    LaunchedEffect(viewModel) {
        loadingGenres = true
        viewModel.loadGenres {
            genres = it
            loadingGenres = false
            initialGenre?.let { requested -> selectedGenre = it.firstOrNull { genre -> genre.genreDisplay.equals(requested, ignoreCase = true) } }
        }
    }
    LaunchedEffect(selectedGenre?.genreDisplay) {
        val genre = selectedGenre ?: return@LaunchedEffect
        loadingSongs = true
        genreSongs = emptyList()
        viewModel.playSongsForGenre(genre.genreDisplay) { genreSongs = it; loadingSongs = false }
    }
    Column(Modifier.fillMaxSize()) {
        val currentGenre = selectedGenre
        if (currentGenre == null) {
            val playRelease = LocalReleasePlayback.current
            val onShuffleGenres: () -> Unit = { genres.randomOrNull()?.let { genre -> viewModel.playSongsForGenre(genre.genreDisplay) { playRelease(it.shuffled()) } } }
            val onGenreSort: (Int) -> Unit = { genreSort = it; genrePreferences.edit().putInt("genres_sort", it).apply() }
            val onGenreAscending: (Boolean) -> Unit = { genreAscending = it; genrePreferences.edit().putBoolean("genres_ascending", it).apply() }
            val onGenreGrid: () -> Unit = { genreGrid = !genreGrid; genrePreferences.edit().putBoolean("genres_grid", genreGrid).apply() }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (genreGrid) {
                    LazyVerticalGrid(state = genreGridState, columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "genre-browse-controls") {
                            BrowseControls(genreSort, genreAscending, listOf("Nombre", "Número de canciones"), "GÉNEROS", onGenreSort, onGenreAscending, onShuffleGenres, genreGrid, onGenreGrid)
                        }
                        when {
                            loadingGenres -> item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() } }
                            genres.isEmpty() -> item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) { Text("No hay géneros en la biblioteca", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                            else -> gridItems(alphabeticalGenres, key = { it.genreDisplay }) { genre ->
                                Surface(onClick = { selectedGenre = genre }, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Column(Modifier.fillMaxWidth().height(120.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                        Icon(Icons.Outlined.Equalizer, null)
                                        Text(genre.genreDisplay, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${genre.songCount} canciones", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(state = genreListState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "genre-browse-controls") {
                            BrowseControls(genreSort, genreAscending, listOf("Nombre", "Número de canciones"), "GÉNEROS", onGenreSort, onGenreAscending, onShuffleGenres, genreGrid, onGenreGrid)
                        }
                        when {
                            loadingGenres -> item { Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() } }
                            genres.isEmpty() -> item { Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) { Text("No hay géneros en la biblioteca", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                            else -> items(alphabeticalGenres, key = { "genre-${it.genreDisplay}" }) { genre -> GenreBrowseCard(genre, viewModel, onClick = { selectedGenre = genre }) }
                        }
                    }
                    if (genreSort == 0 && genreAscending && alphabeticalGenres.isNotEmpty()) {
                        val visibleGenreIndex = (genreListState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                        val current = alphabeticalGenres.getOrNull(visibleGenreIndex)?.genreDisplay?.firstOrNull()?.uppercaseChar()?.let { if (it in 'A'..'Z') it else '#' }
                        AlphabetIndexRail(genreListState.isScrollInProgress, { letter ->
                            genreScope.launch {
                                val target = if (letter == '#') alphabeticalGenres.indexOfFirst { it.genreDisplay.firstOrNull()?.isLetterOrDigit() != true }.coerceAtLeast(0) else alphabeticalGenres.indexOfFirst { it.genreDisplay.firstOrNull()?.uppercaseChar()?.let { ch -> ch >= letter } == true }.coerceAtLeast(0)
                                genreListState.scrollToItem(target + 1)
                            }
                        }, Modifier.align(Alignment.CenterEnd), current)
                    }
                }
            }
        } else {
            BrowseHeader(currentGenre.genreDisplay, "${currentGenre.songCount} pistas", onBack = { selectedGenre = null; genreSongs = emptyList() })
            if (loadingSongs && genreSongs.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator() }
            else if (genreSongs.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("No se encontraron canciones para este género", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilledTonalButton(onClick = { genreSongs.firstOrNull()?.let { onPlay(genreSongs, it) } }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null)
                        Text("  Reproducir género")
                    }
                }
                items(genreSongs, key = { "genre-song-${it.id}" }) { song -> SongRow(song, onClick = { onPlay(genreSongs, song) }, onMore = { onMore(song) }) }
            }
        }
    }
}

@Composable
private fun GenreBrowseCard(genre: GenreSummary, viewModel: LibraryViewModel, onClick: () -> Unit) {
    var artworkSongs by remember(genre.genreDisplay) { mutableStateOf(emptyList<Song>()) }
    var artworkColor by remember(genre.genreDisplay) { mutableStateOf<Color?>(null) }
    val paletteCallback: (Color) -> Unit = remember(genre.genreDisplay) { { artworkColor = it } }
    LaunchedEffect(genre.genreDisplay) { viewModel.loadGenreArtwork(genre.genreDisplay) { artworkSongs = it } }
    val base = artworkColor ?: MaterialTheme.colorScheme.secondaryContainer
    val ink = if (base.luminance() > .55f) Color(0xFF18171B) else Color.White
    Card(
        Modifier.fillMaxWidth().height(146.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = base),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(base, base.copy(alpha = .82f), base.copy(alpha = .55f)))))
            Column(Modifier.align(Alignment.CenterStart).padding(start = 18.dp, end = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(genre.genreDisplay, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${genre.songCount} ${if (genre.songCount == 1) "canción" else "canciones"}", style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .76f))
                Text("Explorar género", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .84f))
            }
            if (artworkSongs.isNotEmpty()) {
                val covers = artworkSongs.take(3)
                covers.forEachIndexed { index, song ->
                    SongArtwork(
                        song.contentUri,
                        song.artworkUri,
                        Modifier.align(Alignment.BottomEnd)
                            .padding(end = (12 + index * 42).dp, bottom = 12.dp)
                            .size(82.dp)
                            .graphicsLayer { rotationZ = (10 - index * 10).toFloat(); shadowElevation = 8.dp.toPx() }
                            .clip(RoundedCornerShape(11.dp)),
                        onPalette = if (index == 0) paletteCallback else null,
                    )
                }
            } else {
                Icon(Icons.Outlined.Equalizer, null, tint = ink.copy(alpha = .16f), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 10.dp).size(76.dp))
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun PlaylistsScreen(viewModel: LibraryViewModel, onCreate: () -> Unit, onImport: () -> Unit, onOpenFavorites: () -> Unit, onOpenHistory: () -> Unit, onPickArtwork: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit, onDeletePlaylist: (Long) -> Unit, onOpenPlaylist: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit) {
    val context = LocalContext.current
    val rawPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    
    val playlistPreferences = remember { context.getSharedPreferences("beatlyd_layout", android.content.Context.MODE_PRIVATE) }
    val playlistListState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = playlistPreferences.getInt("playlists_list_scroll", 0), initialFirstVisibleItemScrollOffset = playlistPreferences.getInt("playlists_list_offset", 0))
    val playlistGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = playlistPreferences.getInt("playlists_grid_scroll", 0), initialFirstVisibleItemScrollOffset = playlistPreferences.getInt("playlists_grid_offset", 0))
    LaunchedEffect(playlistListState.firstVisibleItemIndex) { playlistPreferences.edit().putInt("playlists_list_scroll", playlistListState.firstVisibleItemIndex).apply() }
    DisposableEffect(playlistListState) { onDispose { playlistPreferences.edit().putInt("playlists_list_scroll", playlistListState.firstVisibleItemIndex).putInt("playlists_list_offset", playlistListState.firstVisibleItemScrollOffset).apply() } }
    LaunchedEffect(playlistGridState.firstVisibleItemIndex) { playlistPreferences.edit().putInt("playlists_grid_scroll", playlistGridState.firstVisibleItemIndex).apply() }
    DisposableEffect(playlistGridState) { onDispose { playlistPreferences.edit().putInt("playlists_grid_scroll", playlistGridState.firstVisibleItemIndex).putInt("playlists_grid_offset", playlistGridState.firstVisibleItemScrollOffset).apply() } }
    val playlistScope = rememberCoroutineScope()
    var grid by rememberSaveable { mutableStateOf(playlistPreferences.getBoolean("playlists_grid", true)) }
    var ascending by rememberSaveable { mutableStateOf(playlistPreferences.getBoolean("playlists_ascending", true)) }
    val playlists = remember(rawPlaylists, ascending) {
        rawPlaylists.sortedBy { it.name.lowercase(Locale.ROOT) }.let { if (ascending) it else it.asReversed() }
    }
    var deleteCandidate by remember { mutableStateOf<com.beatlyd.data.local.entity.PlaylistEntity?>(null) }
    var addOptions by remember { mutableStateOf(false) }
    val playRelease = LocalReleasePlayback.current
    val header: @Composable () -> Unit = {
        Column {
            BrowseControls(0, ascending, listOf("Nombre"), "LISTAS",
                onSort = {}, onAscending = { ascending = it; playlistPreferences.edit().putBoolean("playlists_ascending", it).apply() },
                onShuffle = { playlists.randomOrNull()?.let { playlist -> viewModel.playSongsForPlaylist(playlist.id) { playRelease(it.shuffled()) } } },
                grid = grid, onGrid = { grid = !grid; playlistPreferences.edit().putBoolean("playlists_grid", grid).apply() })
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlaylistShortcut("Me gusta", Icons.Outlined.FavoriteBorder, MaterialTheme.colorScheme.tertiaryContainer, onOpenFavorites, Modifier.weight(1f))
                PlaylistShortcut("Historial", Icons.Outlined.History, MaterialTheme.colorScheme.secondaryContainer, onOpenHistory, Modifier.weight(1f))
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (grid) {
            LazyVerticalGrid(state = playlistGridState, columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { header() }
                if (playlists.isEmpty()) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    EmptyCollection("Aún no tienes listas", "Crea una lista para agrupar tus canciones.", Icons.Outlined.QueueMusic, onCreate)
                }
                gridItems(playlists, key = { it.id }) { playlist -> PlaylistCardItem(playlist, viewModel, onPickArtwork, { deleteCandidate = it }, onOpenPlaylist, grid = true) }
            }
        } else LazyColumn(state = playlistListState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { header() }
            if (playlists.isEmpty()) item { EmptyCollection("Aún no tienes listas", "Crea una lista para agrupar tus canciones.", Icons.Outlined.QueueMusic, onCreate) }
            items(playlists, key = { it.id }) { playlist -> PlaylistCardItem(playlist, viewModel, onPickArtwork, { deleteCandidate = it }, onOpenPlaylist, grid = false) }
        }
        if (playlists.isNotEmpty()) {
            val visibleIndex = ((if (grid) playlistGridState.firstVisibleItemIndex else playlistListState.firstVisibleItemIndex) - 1).coerceAtLeast(0)
            val current = playlists.getOrNull(visibleIndex)?.name?.firstOrNull()?.toAlphabetIndexLetter()
            AlphabetIndexRail(if (grid) playlistGridState.isScrollInProgress else playlistListState.isScrollInProgress, { letter ->
                playlistScope.launch {
                    val target = playlists.indexOfFirst { it.name.firstOrNull()?.toAlphabetIndexLetter() == letter }.coerceAtLeast(0)
                    if (grid) playlistGridState.scrollToItem(target + 1) else playlistListState.scrollToItem(target + 1)
                }
            }, Modifier.align(Alignment.CenterEnd), current)
        }
        FloatingActionButton(onClick = { addOptions = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).size(68.dp),
            shape = RoundedCornerShape(22.dp)) { Icon(Icons.Outlined.Add, "Añadir lista", Modifier.size(30.dp)) }
    }
    if (addOptions) ModalBottomSheet(onDismissRequest = { addOptions = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Listas de reproducción", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            ArtistModalAction(Icons.Outlined.Add, "Crear lista") { addOptions = false; onCreate() }
            ArtistModalAction(Icons.Outlined.FileOpen, "Importar M3U o CSV") { addOptions = false; onImport() }
        }
    }
    deleteCandidate?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            icon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Eliminar playlist") },
            text = { Text("Se eliminará “${playlist.name}” y su lista de canciones guardada. Los archivos de música no se borrarán.") },
            confirmButton = { TextButton(onClick = { onDeletePlaylist(playlist.id); deleteCandidate = null }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun PlaylistCardItem(
    playlist: com.beatlyd.data.local.entity.PlaylistEntity,
    viewModel: LibraryViewModel,
    onPickArtwork: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit,
    onDelete: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit,
    onOpenPlaylist: (com.beatlyd.data.local.entity.PlaylistEntity) -> Unit,
    grid: Boolean,
) {
    var preview by remember(playlist.id) { mutableStateOf<List<Song>>(emptyList()) }
    var songCount by remember(playlist.id) { mutableIntStateOf(0) }
    var menuOpen by remember(playlist.id) { mutableStateOf(false) }
    val pinnedPlaylistIds by viewModel.pinnedPlaylistIds.collectAsStateWithLifecycle()
    val isPinned = playlist.id in pinnedPlaylistIds
    LaunchedEffect(playlist.id) { viewModel.loadPlaylistPreview(playlist.id) { songs, count -> preview = songs; songCount = count } }
    Card(Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist) }, shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(if (grid) 10.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(if (grid) 1f else 2.8f).clip(RoundedCornerShape(19.dp))) {
                if (!playlist.artworkUri.isNullOrBlank()) SongArtwork(null, playlist.artworkUri, Modifier.fillMaxSize())
                else PlaylistArtworkCollage(preview.mapNotNull { it.artworkUri ?: it.albumId?.let(::albumArtworkUri) }.distinct(), Modifier.fillMaxSize())
                Box(Modifier.align(Alignment.BottomStart).padding(10.dp).size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = .84f)).clickable { onOpenPlaylist(playlist) }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PlayArrow, "Abrir lista", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(36.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = .84f), CircleShape)) { Icon(Icons.Outlined.MoreVert, "Opciones de ${playlist.name}") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Cambiar portada") }, leadingIcon = { Icon(Icons.Outlined.ImageSearch, null) }, onClick = { menuOpen = false; onPickArtwork(playlist) })
                    DropdownMenuItem(text = { Text(if (isPinned) "Quitar de Fijadas" else "Fijar en Inicio") }, leadingIcon = { Icon(Icons.Outlined.PushPin, null) }, onClick = { menuOpen = false; viewModel.setPlaylistPinned(playlist.id, !isPinned) })
                    DropdownMenuItem(text = { Text("Eliminar playlist", color = MaterialTheme.colorScheme.error) }, leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) }, onClick = { menuOpen = false; onDelete(playlist) })
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$songCount canciones", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlaylistShortcut(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.clickable(onClick = onClick), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = color)) {
        Row(Modifier.fillMaxWidth().height(96.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, modifier = Modifier.size(27.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlaylistDetailScreen(
    playlist: com.beatlyd.data.local.entity.PlaylistEntity,
    songs: List<Song>,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onMoreSong: (Song) -> Unit,
    onRemove: (Song) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver a listas") }
                Text(playlist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onExport, enabled = songs.isNotEmpty()) { Icon(Icons.Outlined.Download, contentDescription = "Exportar lista M3U") }
            }
        }
        item {
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        if (!playlist.artworkUri.isNullOrBlank()) SongArtwork(null, playlist.artworkUri, Modifier.fillMaxSize())
                        else if (songs.isNotEmpty()) {
                            Column(Modifier.fillMaxSize()) {
                                Row(Modifier.weight(1f)) { songs.take(2).forEach { SongArtwork(it.contentUri, it.artworkUri, Modifier.weight(1f).fillMaxHeight()) } }
                                if (songs.size > 2) Row(Modifier.weight(1f)) { songs.drop(2).take(2).forEach { SongArtwork(it.contentUri, it.artworkUri, Modifier.weight(1f).fillMaxHeight()) } }
                            }
                        } else Icon(Icons.Outlined.QueueMusic, null, modifier = Modifier.align(Alignment.Center).size(58.dp), tint = MaterialTheme.colorScheme.primary)
                        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = .4f)))))
                        Text(playlist.name, Modifier.align(Alignment.BottomStart).padding(18.dp), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${songs.size} canciones  ·  ${songs.sumOf { it.durationMs }.toPlaylistDuration()}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onPlayAll, modifier = Modifier.weight(1f), enabled = songs.isNotEmpty(), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Outlined.PlayArrow, null); Text("  Reproducir todo") }
                        FilledTonalButton(onClick = onShuffle, enabled = songs.isNotEmpty(), shape = CircleShape, contentPadding = PaddingValues(16.dp)) { Icon(Icons.Outlined.Shuffle, "Aleatorio") }
                    }
                }
            }
        }
        if (songs.isNotEmpty()) item { Text("Canciones", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (songs.isEmpty()) item { Text("Añade canciones desde el menú de tres puntos de cada pista.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(songs, key = { "playlist-song-${playlist.id}-${it.id}" }) { song ->
            SongRow(song, onClick = { onPlaySong(song) }, onMore = { onMoreSong(song) }, compact = true)
        }
    }
}

private fun Long.toPlaylistDuration(): String {
    val seconds = (this / 1000L).coerceAtLeast(0)
    return if (seconds >= 3600) "${seconds / 3600}:${((seconds % 3600) / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}" else "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun FavoritesScreen(viewModel: LibraryViewModel, onPlay: (Song) -> Unit, onMore: (Song) -> Unit) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        BrowseHeader("Favoritos", "Tus canciones guardadas")
        if (favorites.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Aún no tienes favoritos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Guarda canciones desde su menú de opciones.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(favorites, key = { "favorite-${it.id}" }) { song -> SongRow(song, onClick = { onPlay(song) }, onMore = { onMore(song) }, onToggleFavorite = { viewModel.toggleFavorite(song.id) }) }
        }
    }
}

@Composable
private fun BrowseHeader(title: String, subtitle: String, onBack: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
private fun StatisticsScreen(viewModel: LibraryViewModel, onPlaySongId: (Long) -> Unit) {
    var selectedStatsTab by rememberSaveable { mutableStateOf(0) }
    val insights by viewModel.listeningInsights.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val genreRanks by viewModel.topListeningGenres.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf("Semana") }
    val range = remember(period) { statisticsRange(period) }
    val current by viewModel.observeWrapped(range.first, range.second).collectAsStateWithLifecycle(initialValue = com.beatlyd.data.local.relation.WrappedSnapshot())
    val previous by viewModel.observeWrapped(range.third, range.fourth).collectAsStateWithLifecycle(initialValue = com.beatlyd.data.local.relation.WrappedSnapshot())
    val sessionStats by viewModel.observeListeningSessionStats(range.first, range.second).collectAsStateWithLifecycle(initialValue = com.beatlyd.data.local.relation.ListeningSessionStats())
    val heatmap by viewModel.observeListeningHeatmap(range.first, range.second).collectAsStateWithLifecycle(initialValue = emptyList())
    val periodLabel = when (period) {
        "Semana" -> "Esta semana"
        "Mes" -> "Este mes"
        else -> "Todo el tiempo"
    }
    val changePercent = if (period != "Todo" && previous.totals.listenedMillis > 0L) {
        (((current.totals.listenedMillis - previous.totals.listenedMillis).toDouble() / previous.totals.listenedMillis) * 100.0).roundToInt()
    } else null
    val comparisonLabel = when (period) { "Semana" -> "semana pasada"; "Mes" -> "mes pasado"; else -> "desde el inicio" }
    val heatValues = remember(heatmap) { List(42) { index -> heatmap.firstOrNull { it.dayIndex * 6 + it.timeSlot == index }?.listenedMillis ?: 0L } }
    val heatMax = heatValues.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column(Modifier.fillMaxSize()) {
        androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            listOf("Estadísticas", "Wrapped anual").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedStatsTab == index,
                    onClick = { selectedStatsTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                ) { Text(label) }
            }
        }
        if (selectedStatsTab == 1) {
            ArtistWrappedScreen(viewModel, onBack = { selectedStatsTab = 0 }, onPlaySongId = onPlaySongId)
        } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Estadísticas de escucha", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                androidx.compose.animation.AnimatedContent(targetState = Triple(periodLabel, current.totals.uniqueSongs, current.totals.uniqueArtists), label = "statisticsHeaderSummary") { summary ->
                    Text("${summary.first} · ${summary.second} Tracks · ${summary.third} artistas · ${current.totals.uniqueAlbums} álbumes", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatisticsPeriodSelector(period, onSelect = { period = it })
            }
        }
        item { ListeningHeroCard(current.totals.listenedMillis, changePercent, comparisonLabel, periodLabel) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ListeningStreakCard(insights.streakDays, Modifier.weight(1f))
                ListeningTopArtistCard(current.artists.firstOrNull(), Modifier.weight(1f))
            }
        }
        item { ListeningSessionsCard(sessionStats) }
        item { ListeningHeatmapCard(heatValues, heatMax, periodLabel) }
        item {
            StatisticsSectionTitle("Canciones más escuchadas", "Reproducciones en $periodLabel")
            Spacer(Modifier.height(7.dp))
            if (current.songs.isEmpty()) EmptyStatsMessage("Aún no hay reproducciones en este periodo.")
            else current.songs.take(5).forEachIndexed { index, track ->
                ListeningTrackRow(index + 1, track.title, track.artistDisplay, track.contentUri, track.artworkUri, track.plays, onClick = { onPlaySongId(track.songId) })
                if (index < minOf(current.songs.size, 5) - 1) Spacer(Modifier.height(7.dp))
            }
        }
        item {
            StatisticsSectionTitle("Artistas más escuchados", "Tiempo de escucha y reproducciones")
            Spacer(Modifier.height(7.dp))
            if (current.artists.isEmpty()) EmptyStatsMessage("Aún no hay artistas escuchados en este periodo.")
            else current.artists.take(5).forEachIndexed { index, artist ->
                ListeningArtistRow(index + 1, artist.label, artist.artworkUri, artist.listenedMillis, artist.plays)
                if (index < minOf(current.artists.size, 5) - 1) Spacer(Modifier.height(7.dp))
            }
        }
        item {
            StatisticsSectionTitle("Álbumes más escuchados", "Tus discos favoritos de $periodLabel")
            Spacer(Modifier.height(8.dp))
            if (current.albums.isEmpty()) EmptyStatsMessage("Todavía no hay álbumes para mostrar.")
            else current.albums.take(6).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { album ->
                        val albumSongId = current.songs.firstOrNull { it.albumId == album.albumId }?.songId
                        ListeningAlbumTile(album.label, album.artistDisplay, album.artworkUri, album.plays, Modifier.weight(1f), onPlay = { albumSongId?.let(onPlaySongId) })
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        item {
            StatisticsSectionTitle("Géneros", "Estilos que más escuchaste en este periodo")
            Spacer(Modifier.height(7.dp))
            if (current.genres.isEmpty() && genreRanks.isEmpty()) EmptyStatsMessage("Los géneros aparecerán cuando existan reproducciones.")
            else LazyRow(contentPadding = PaddingValues(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val values = current.genres.ifEmpty { genreRanks.map { com.beatlyd.data.local.relation.WrappedGenreRank(it.label, it.plays) } }
                itemsIndexed(values, key = { _, genre -> "stats-genre-${genre.label}" }) { index, genre ->
                    val accents = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                    ListeningGenreRing(genre.label, genre.plays, values.maxOfOrNull { it.plays } ?: 1L, accents[index % accents.size])
                }
            }
        }
        item {
            StatisticsSectionTitle("Escuchadas recientemente", "Historial local")
            Spacer(Modifier.height(7.dp))
            if (recent.isEmpty()) EmptyStatsMessage("Tus canciones aparecerán aquí después de escucharlas.")
            else recent.take(8).forEachIndexed { index, song ->
                ListeningTrackRow(index + 1, song.title, song.artistDisplay, song.contentUri, song.artworkUri, song.playCount, onClick = { onPlaySongId(song.id) })
                if (index < minOf(recent.size, 8) - 1) Spacer(Modifier.height(7.dp))
            }
        }
    }
        }
    }
}

private fun statisticsRange(period: String): Quadruple<Long, Long, Long, Long> {
    val now = System.currentTimeMillis()
    if (period == "Semana") {
        val calendar = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
        val dayOffset = (calendar.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
        calendar.add(java.util.Calendar.DAY_OF_YEAR, -dayOffset)
        val start = calendar.timeInMillis
        calendar.add(java.util.Calendar.DAY_OF_YEAR, 7)
        val end = minOf(calendar.timeInMillis, now + 1)
        return Quadruple(start, end, start - 7L * 86_400_000L, start)
    }
    if (period == "Mes") {
        val calendar = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
        val start = calendar.timeInMillis
        calendar.add(java.util.Calendar.MONTH, 1)
        val end = minOf(calendar.timeInMillis, now + 1)
        calendar.add(java.util.Calendar.MONTH, -2)
        return Quadruple(start, end, calendar.timeInMillis, start)
    }
    return Quadruple(0L, now + 1, 0L, 0L)
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun StatisticsPeriodSelector(selected: String, onSelect: (String) -> Unit) {
    androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf("Semana", "Mes", "Todo").forEachIndexed { index, value ->
            SegmentedButton(selected == value, onClick = { onSelect(value) }, shape = SegmentedButtonDefaults.itemShape(index, 3)) {
                androidx.compose.animation.AnimatedContent(value, label = "statisticsTabLabel") { Text(it) }
            }
        }
    }
}

@Composable
private fun ListeningHeroCard(listenedMillis: Long, changePercent: Int?, comparisonLabel: String, periodLabel: String) {
    val targetMinutes = (listenedMillis.coerceAtLeast(0L) / 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toFloat()
    val counter = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(targetMinutes) { counter.animateTo(targetMinutes, animationSpec = tween(900, easing = FastOutSlowInEasing)) }
    val timeText = formatListeningTime(counter.value.roundToLong() * 60_000L)
    val valueStyle = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.ExtraBold)
    Card(shape = RoundedCornerShape(30.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer))).padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ESCUCHA TOTAL · ${periodLabel.uppercase(Locale.getDefault())}", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.6.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .82f))
            androidx.compose.animation.AnimatedContent(targetState = timeText, label = "listeningTotalCounter") { value -> Text(value, style = valueStyle, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${counter.value.roundToLong()} min escuchados", style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .86f))
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface.copy(alpha = .78f)) {
                    Text(
                        text = changePercent?.let { "${if (it >= 0) "↑" else "↓"} ${kotlin.math.abs(it)}% vs. $comparisonLabel" } ?: if (periodLabel == "Todo el tiempo") "Desde el inicio" else "Nuevo periodo",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningStreakCard(days: Int, modifier: Modifier = Modifier) {
    Card(modifier.height(154.dp), shape = RoundedCornerShape(25.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Outlined.WbSunny, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(25.dp))
            Column {
                Text("${days} días", style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.ExtraBold)
                Text("DÍAS SEGUIDOS", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ListeningTopArtistCard(artist: com.beatlyd.data.local.relation.WrappedArtistRank?, modifier: Modifier = Modifier) {
    Card(modifier.height(154.dp), shape = RoundedCornerShape(25.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            SongArtwork(null, artist?.artworkUri, Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)), placeholderIcon = Icons.Outlined.PersonOutline)
            Column {
                Text("ARTISTA PRINCIPAL", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = .75f))
                Text(artist?.label ?: "Sin datos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${artist?.plays ?: 0} reproducciones", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = .82f))
            }
        }
    }
}

@Composable
private fun ListeningSessionsCard(stats: com.beatlyd.data.local.relation.ListeningSessionStats) {
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Sesiones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ListeningSessionMetric(stats.total.toString(), "total", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(42.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)))
                ListeningSessionMetric(formatListeningTime(stats.averageMillis), "duración media", Modifier.weight(1.15f))
                Box(Modifier.width(1.dp).height(42.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)))
                ListeningSessionMetric(formatListeningTime(stats.longestMillis), "más larga", Modifier.weight(1.15f))
            }
        }
    }
}

@Composable
private fun ListeningSessionMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ListeningHeatmapCard(values: List<Long>, maximum: Long, periodLabel: String) {
    val days = listOf("L", "M", "X", "J", "V", "S", "D")
    val hours = listOf("00", "04", "08", "12", "16", "20")
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Cuándo escuchas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(periodLabel.uppercase(Locale.getDefault()), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(22.dp))
                hours.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            days.forEachIndexed { dayIndex, day ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(day, Modifier.width(18.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    hours.indices.forEach { slot ->
                        val index = dayIndex * 6 + slot
                        val fraction = (values.getOrElse(index) { 0L }.toFloat() / maximum.toFloat()).coerceIn(0f, 1f)
                        val animatedFraction by animateFloatAsState(fraction, animationSpec = tween(520, delayMillis = index * 7), label = "heatCell-$index")
                        val color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.primary, animatedFraction)
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(7.dp)).background(color))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                Text("Menos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(7.dp))
                listOf(.12f, .35f, .62f, .9f).forEach { fraction ->
                    Box(Modifier.padding(horizontal = 2.dp).size(11.dp).clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.primary, fraction)))
                }
                Spacer(Modifier.width(7.dp))
                Text("Más", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatisticsSectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyStatsMessage(text: String) {
    Text(text, Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ListeningTrackRow(rank: Int, title: String, artist: String, contentUri: String?, artworkUri: String?, plays: Long, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(rank.toString(), Modifier.width(20.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            SongArtwork(contentUri, artworkUri, Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(plays.toString(), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ListeningArtistRow(rank: Int, name: String, artwork: String?, listenedMillis: Long, plays: Long) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(rank.toString(), Modifier.width(20.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            SongArtwork(null, artwork, Modifier.size(52.dp).clip(CircleShape), placeholderIcon = Icons.Outlined.PersonOutline)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatListeningTime(listenedMillis)} · $plays reproducciones", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ListeningAlbumTile(title: String, artist: String, artwork: String?, plays: Long, modifier: Modifier = Modifier, onPlay: () -> Unit) {
    val relief = LocalContext.current.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE)
        .getBoolean("song_card_relief", true)
    Card(modifier, shape = RoundedCornerShape(if (relief) 22.dp else 14.dp),
        colors = CardDefaults.cardColors(containerColor = if (relief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (relief) 2.dp else 0.dp)) {
        Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))) {
                SongArtwork(null, artwork, Modifier.fillMaxSize(), thumbnailPx = 320, placeholderIcon = Icons.Outlined.Album)
                IconButton(onClick = onPlay, modifier = Modifier.align(Alignment.BottomStart).padding(7.dp).size(40.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = .9f), RoundedCornerShape(12.dp))) { Icon(Icons.Outlined.PlayArrow, "Reproducir $title", tint = MaterialTheme.colorScheme.primary) }
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$artist · $plays reproducciones", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ListeningGenreRing(label: String, plays: Long, maximum: Long, accent: Color = MaterialTheme.colorScheme.primary) {
    val target = (plays.toFloat() / maximum.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val progress by animateFloatAsState(target, animationSpec = tween(700, easing = FastOutSlowInEasing), label = "genreRing-$label")
    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringAccent = accent
    Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                drawArc(ringTrack, 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawArc(ringAccent, -90f, 360f * progress, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            Text(plays.toString(), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
        }
        Text(label, Modifier.fillMaxWidth().height(40.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Preview(name = "Estadísticas · Material You oscuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListeningStatisticsComponentsPreview() {
    MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme(primary = Color(0xFFA9C7FF), primaryContainer = Color(0xFF29466F), secondaryContainer = Color(0xFF343B4B))) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ListeningHeroCard(41_640_000L, 18, "mes pasado", "Este mes")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ListeningStreakCard(12, Modifier.weight(1f))
                ListeningTopArtistCard(com.beatlyd.data.local.relation.WrappedArtistRank(1, "Enjambre", null, 37, 7_200_000L), Modifier.weight(1f))
            }
            ListeningSessionsCard(com.beatlyd.data.local.relation.ListeningSessionStats(42, 1_200_000L, 4_500_000L))
            ListeningHeatmapCard(List(42) { (it * 730_000L) % 3_800_000L }, 3_800_000L, "Este mes")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ListeningGenreRing("Pop alternativo", 43, 43)
                ListeningGenreRing("Latino", 18, 43)
                ListeningGenreRing("Indie", 11, 43)
            }
        }
    }
}

@Composable
private fun RankRow(rank: com.beatlyd.data.local.relation.ListeningRank, icon: ImageVector, artworkUri: String? = rank.artworkUri) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (artworkUri != null) SongArtwork(null, artworkUri, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
        else Icon(icon, null, modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(10.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(rank.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(formatCount(rank.plays.toInt()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * Selector de estilo del nuevo reproductor modular (9 estilos PlayerThemeStyle).
 * Muestra tarjetas de vista previa con colores representativos de cada estilo
 * y persiste la selección en SharedPreferences "beatlyd_player_style".
 * El estado `playerStyle` en LibraryScreen se actualiza automáticamente vía
 * el callback [onSelect].
 */
@Composable
private fun PlayerStylePicker(
    selected: PlayerThemeStyle,
    playback: PlaybackUiState,
    onSelect: (PlayerThemeStyle) -> Unit,
) {
    // Colores representativos y forma para cada estilo
    val primaryScheme = MaterialTheme.colorScheme.primary
    val primaryContainerScheme = MaterialTheme.colorScheme.primaryContainer
    val surfaceContainerScheme = MaterialTheme.colorScheme.surfaceContainerHigh
    val stylePreviewData = remember(primaryScheme, primaryContainerScheme, surfaceContainerScheme) {
        mapOf(
            PlayerThemeStyle.APPLE_IMMERSIVE to (listOf(Color(0xFF101116), Color(0xFF1E1A28), Color(0xFF2C2644)) to RoundedCornerShape(18.dp)),
            PlayerThemeStyle.AURORA_GLOW to (listOf(Color(0xFF160B2E), Color(0xFF1A0C4A), Color(0xFF6257E8)) to RoundedCornerShape(18.dp)),
            PlayerThemeStyle.WARM_WAVY to (listOf(Color(0xFF26211B), Color(0xFF3A2E22), Color(0xFF56402E)) to RoundedCornerShape(18.dp)),
            PlayerThemeStyle.MATERIAL_YOU to (listOf(primaryContainerScheme, primaryScheme.copy(alpha = 0.65f), surfaceContainerScheme) to RoundedCornerShape(28.dp)),
            PlayerThemeStyle.SPOTIFY_CANVAS to (listOf(surfaceContainerScheme, primaryScheme.copy(alpha = 0.55f), Color(0xFF121216)) to RoundedCornerShape(18.dp)),
            PlayerThemeStyle.VINYL_TURNTABLE to (listOf(Color(0xFF0D0A07), Color(0xFF1A1208), Color(0xFF8B6914)) to RoundedCornerShape(18.dp)),
            PlayerThemeStyle.GLASSMORPHISM_FROST to (listOf(Color(0xFF2A1A4A), Color(0xFF4A2060), Color(0xFF8B30C0)) to RoundedCornerShape(28.dp)),
            PlayerThemeStyle.MINIMAL_ZEN to (listOf(Color(0xFFF8F4F0), Color(0xFFEEE8E0), Color(0xFFD0C8BC)) to RoundedCornerShape(8.dp)),
            PlayerThemeStyle.RETRO_CASSETTE_HUD to (listOf(Color(0xFF000000), Color(0xFF0D1A0D), Color(0xFF4AFF91)) to RoundedCornerShape(4.dp)),
            PlayerThemeStyle.YTM to (listOf(Color(0xFF180E12), Color(0xFF3E222A), Color(0xFF9F5548)) to RoundedCornerShape(32.dp)),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Estilo del reproductor",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Elige la apariencia de la pantalla de reproducción",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            contentPadding = PaddingValues(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(PlayerThemeStyle.entries.toList(), key = { it.tag }) { style ->
                val (colors, shape) = stylePreviewData[style]
                    ?: (listOf(Color(0xFF101116), Color(0xFF1E1A28)) to RoundedCornerShape(18.dp))
                val isSelected = selected == style
                Column(
                    Modifier
                        .width(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(22.dp),
                        )
                        .clickable { onSelect(style) }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Mini preview card
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(shape)
                            .background(Brush.verticalGradient(colors)),
                    ) {
                        // Carátula difuminada como fondo en los estilos que la usan
                        if (style in listOf(
                                PlayerThemeStyle.WARM_WAVY,
                                PlayerThemeStyle.GLASSMORPHISM_FROST,
                                PlayerThemeStyle.SPOTIFY_CANVAS,
                            )
                        ) {
                            SongArtwork(
                                playback.sourceUri,
                                playback.artworkUri,
                                Modifier
                                    .fillMaxSize()
                                    .blur(14.dp)
                                    .alpha(0.35f),
                                thumbnailPx = 128,
                                blurredBackground = true,
                            )
                        }
                        // Carátula central representativa
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val artShape = when (style) {
                                PlayerThemeStyle.VINYL_TURNTABLE -> CircleShape
                                PlayerThemeStyle.MINIMAL_ZEN -> RoundedCornerShape(4.dp)
                                PlayerThemeStyle.RETRO_CASSETTE_HUD -> RoundedCornerShape(2.dp)
                                else -> RoundedCornerShape(10.dp)
                            }
                            SongArtwork(
                                playback.sourceUri,
                                playback.artworkUri,
                                Modifier
                                    .size(72.dp)
                                    .clip(artShape),
                                thumbnailPx = 160,
                            )
                        }
                        // Controles simulados en la barra inferior
                        Row(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("‹", color = Color.White, fontSize = 16.sp)
                            val playBg = when (style) {
                                PlayerThemeStyle.MATERIAL_YOU -> Color.White.copy(0.84f)
                                PlayerThemeStyle.RETRO_CASSETTE_HUD -> Color(0xFF4AFF91).copy(0.22f)
                                PlayerThemeStyle.MINIMAL_ZEN -> MaterialTheme.colorScheme.primary.copy(0.80f)
                                else -> Color.White.copy(0.20f)
                            }
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(if (style == PlayerThemeStyle.RETRO_CASSETTE_HUD) RoundedCornerShape(3.dp) else CircleShape)
                                    .background(playBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (playback.isPlaying) "⏸" else "▶",
                                    color = when (style) {
                                        PlayerThemeStyle.MATERIAL_YOU -> Color(0xFF15232D)
                                        PlayerThemeStyle.RETRO_CASSETTE_HUD -> Color(0xFF4AFF91)
                                        else -> Color.White
                                    },
                                    fontSize = 9.sp,
                                )
                            }
                            Text("›", color = Color.White, fontSize = 16.sp)
                        }
                        // Tick de selección
                        if (isSelected) {
                            Surface(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircleOutline,
                                    contentDescription = "Seleccionado",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(14.dp),
                                )
                            }
                        }
                    }
                    Text(
                        style.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerThemePreviews(
    playback: PlaybackUiState,
    selected: PlayerTheme,
    onSelect: (PlayerTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Estilo del reproductor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Vista previa con la pista actual", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(contentPadding = PaddingValues(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(PlayerTheme.entries.filter(PlayerTheme::selectable), key = { it.name }) { theme ->
                val colors = when (theme) {
                    PlayerTheme.CLASSIC, PlayerTheme.AMOLED -> listOf(Color.Black, Color(0xFF08090B))
                    PlayerTheme.COLOR_BLOCK -> listOf(Color(0xFF9A3D36), Color(0xFF5E2532))
                    PlayerTheme.EDITORIAL_BLUR -> listOf(Color(0xFF324C62), Color(0xFF151B24))
                    PlayerTheme.GLOW -> listOf(Color(0xFF34274E), Color(0xFF111116))
                    PlayerTheme.MATERIAL_YOU -> listOf(Color(0xFFD9E8F2), Color(0xFF344B5C))
                    PlayerTheme.FULL_CARD -> listOf(Color(0xFF26232A), Color(0xFF111114))
                    PlayerTheme.GRADIENT_FADE -> listOf(Color(0xFF8A3450), Color(0xFF111116))
                    PlayerTheme.FLUID_MESH -> listOf(Color(0xFF204E70), Color(0xFF6B326B), Color(0xFFC36A59))
                    PlayerTheme.SPOTIFY -> listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surface)
                    PlayerTheme.FULL_BLEED_GLASS -> listOf(Color(0xFF314858), Color(0xFF141820))
                }
                val shape = when (theme) {
                    PlayerTheme.COLOR_BLOCK, PlayerTheme.SPOTIFY -> RoundedCornerShape(13.dp)
                    PlayerTheme.MATERIAL_YOU -> RoundedCornerShape(32.dp)
                    PlayerTheme.FULL_CARD -> RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                    else -> RoundedCornerShape(20.dp)
                }
                Column(
                    Modifier.width(226.dp).clip(RoundedCornerShape(22.dp))
                        .border(if (selected == theme) 2.dp else 1.dp, if (selected == theme) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        .clickable { onSelect(theme) }.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(188.dp).clip(shape).background(Brush.verticalGradient(colors))) {
                        if (theme == PlayerTheme.EDITORIAL_BLUR || theme == PlayerTheme.FULL_CARD || theme == PlayerTheme.GRADIENT_FADE || theme == PlayerTheme.SPOTIFY || theme == PlayerTheme.FLUID_MESH) {
                            SongArtwork(playback.sourceUri, playback.artworkUri, Modifier.fillMaxSize().blur(if (theme == PlayerTheme.EDITORIAL_BLUR || theme == PlayerTheme.FLUID_MESH) 16.dp else 22.dp).alpha(.4f), blurredBackground = true)
                        }
                        if (theme == PlayerTheme.FULL_CARD) {
                            SongArtwork(playback.sourceUri, playback.artworkUri, Modifier.fillMaxWidth().fillMaxHeight(.57f))
                            Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.52f), shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp), color = Color(0xFF171719).copy(alpha = .96f)) { }
                        }
                        if (theme == PlayerTheme.GLOW) Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFDA8CF5).copy(alpha = .55f), Color.Transparent))))
                        if (theme == PlayerTheme.GRADIENT_FADE) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .2f), Color.Black.copy(alpha = .88f)))))
                        if (theme == PlayerTheme.FLUID_MESH) Box(Modifier.fillMaxSize().background(Brush.sweepGradient(colors)))
                        val artSize = when (theme) {
                            PlayerTheme.CLASSIC, PlayerTheme.AMOLED -> 76.dp
                            PlayerTheme.COLOR_BLOCK -> 96.dp
                            PlayerTheme.FULL_CARD -> 82.dp
                            PlayerTheme.MATERIAL_YOU -> 110.dp
                            else -> 100.dp
                        }
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            SongArtwork(playback.sourceUri, playback.artworkUri, Modifier.size(artSize).clip(shape))
                        }
                        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("‹", color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Box(Modifier.size(if (theme == PlayerTheme.MATERIAL_YOU) 34.dp else 29.dp).clip(shape).background(if (theme == PlayerTheme.MATERIAL_YOU) Color.White.copy(.84f) else Color.White.copy(.2f)), contentAlignment = Alignment.Center) {
                                Text(if (playback.isPlaying) "Ⅱ" else "▶", color = if (theme == PlayerTheme.MATERIAL_YOU) Color(0xFF15232D) else Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("›", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        }
                        if (selected == theme) Surface(Modifier.align(Alignment.TopEnd).padding(8.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                            Icon(Icons.Outlined.CheckCircleOutline, contentDescription = "Seleccionado", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(5.dp).size(15.dp))
                        }
                    }
                    Text(theme.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${playback.title} · ${playback.artist}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    viewModel: LibraryViewModel,
    playbackViewModel: PlaybackViewModel,
    settings: com.beatlyd.playback.PlayerSettings,
    language: String,
    onLanguageChange: (String) -> Unit,
    songCardRelief: Boolean,
    onSongCardReliefChange: (Boolean) -> Unit,
    onMiniSkipChange: (Boolean) -> Unit,
    onBackButtonChange: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onScan: () -> Unit,
    onAddFolder: () -> Unit,
    onExcludeFolder: () -> Unit,
) {
    val rules by viewModel.folderRules.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BrowseHeader("Ajustes", "Reproducción y carpetas de música") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Idioma", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = language == "es", onClick = { onLanguageChange("es") }, label = { Text("Español") })
                    FilterChip(selected = language == "en", onClick = { onLanguageChange("en") }, label = { Text("English") })
                    FilterChip(selected = language == "fr", onClick = { onLanguageChange("fr") }, label = { Text("Français") })
                }
            }
        }
        item {
            SettingToggle("Relieve en canciones", "Activa o suaviza el fondo elevado de cada pista", songCardRelief, onSongCardReliefChange)
        }
        item { SectionHeading("Controles flotantes", "Personaliza botones de navegación del reproductor") }
        item { SettingToggle("Anterior y siguiente en el mini reproductor", "Muestra controles para cambiar de pista", settings.miniPlayerSkipButtons, onMiniSkipChange) }
        item { SettingToggle("Botón volver en el reproductor", "Muestra el control para regresar a la biblioteca", settings.playerBackButton, onBackButtonChange) }
        item { SectionHeading("Apariencia del reproductor", "El estilo seleccionado se conserva") }
        item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlayerTheme.entries.filter(PlayerTheme::selectable), key = { it.name }) { theme ->
                    FilterChip(
                        selected = settings.theme == theme,
                        onClick = { playbackViewModel.setPlayerTheme(theme) },
                        label = { Text(theme.title) },
                    )
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tamaño de carátula · ${settings.coverSizePercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Slider(value = settings.coverSizePercent.toFloat(), onValueChange = { playbackViewModel.setCoverSizePercent(it.toInt()) }, valueRange = 62f..100f, steps = 18)
            }
        }
        item {
            SettingToggle(
                "Activar o desactivar Canvas de Spotify",
                "Muestra videos en bucle de Spotify Canvas en el fondo del reproductor cuando están disponibles",
                settings.spotifyCanvasEnabled,
                playbackViewModel::setSpotifyCanvasEnabled,
            )
        }
        item {
            SettingToggle(
                "Carátulas animadas",
                "Muestra carátulas animadas de Apple Music en los estilos Apple Music y Editorial (requiere Wi-Fi). El modo rendimiento las desactiva.",
                settings.showVideoArtwork,
                playbackViewModel::setShowVideoArtwork,
            )
        }
        item {
            SettingToggle("Reproducción gapless", "Reproduce pistas consecutivas sin pausa añadida", settings.gaplessPlayback, playbackViewModel::setGaplessPlayback)
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Crossfade · ${settings.crossfadeSeconds} s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Duración del solapamiento entre pistas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = settings.crossfadeSeconds.toFloat(), onValueChange = { playbackViewModel.setCrossfadeSeconds(it.toInt()) }, valueRange = 0f..12f, steps = 11)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Fundido de entrada y salida · ${settings.fadeInOutSeconds} s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Suaviza el inicio de cada pista y reduce el volumen antes de terminar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = settings.fadeInOutSeconds.toFloat(), onValueChange = { playbackViewModel.setFadeInOutSeconds(it.toInt()) }, valueRange = 0f..10f, steps = 9)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ReplayGain", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Lee las etiquetas de la pista y protege el pico de audio al aplicar ganancia", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReplayGainMode.entries, key = { it.name }) { mode ->
                        FilterChip(selected = settings.replayGain == mode, onClick = { playbackViewModel.setReplayGain(mode) }, label = { Text(mode.title) })
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Temporizador de sueño", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Detiene la reproducción al terminar. Agita el teléfono para añadir 10 minutos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        FilterChip(selected = false, onClick = { onStartSleepTimer(minutes) }, label = { Text("${minutes} min") })
                    }
                }
                OutlinedButton(onClick = onCancelSleepTimer, modifier = Modifier.fillMaxWidth()) { Text("Cancelar temporizador") }
            }
        }
        item { SectionHeading("Carpetas incluidas y excluidas", "Elige rutas desde el explorador seguro de Android") }
        item {
            Text("Android no permite listar carpetas privadas de otras apps. Puedes recorrer las ubicaciones visibles del teléfono, añadir raíces de música y excluir subcarpetas concretas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onAddFolder, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.FolderOpen, null); Text("  Incluir ruta") }
                OutlinedButton(onClick = onExcludeFolder, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.Cancel, null); Text("  Excluir ruta") }
            }
        }
        if (rules.isEmpty()) item { Text("Sin reglas adicionales. MediaStore seguirá mostrando la música que Android ya tiene indexada.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(rules, key = { "${it.excluded}-${it.pathKey}" }) { rule ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (rule.excluded) Icons.Outlined.Cancel else Icons.Outlined.FolderOpen, contentDescription = null, tint = if (rule.excluded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(rule.displayPath, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (rule.excluded) "Ruta excluida" else "Ruta incluida", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.removeFolder(rule) }) { Icon(Icons.Outlined.Cancel, contentDescription = "Quitar ruta") }
                }
            }
        }
        item { Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Sync, null); Text("  Analizar rutas seleccionadas") } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun SettingsHub(
    viewModel: LibraryViewModel,
    playbackViewModel: PlaybackViewModel,
    playback: PlaybackUiState,
    settings: com.beatlyd.playback.PlayerSettings,
    language: String,
    monthlyPlaylistEnabled: Boolean,
    onMonthlyPlaylistEnabledChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    songCardRelief: Boolean,
    onSongCardReliefChange: (Boolean) -> Unit,
    onMiniSkipChange: (Boolean) -> Unit,
    onBackButtonChange: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onScan: () -> Unit,
    onAddFolder: () -> Unit,
    onExcludeFolder: () -> Unit,
    onHomeCustomizationChanged: () -> Unit,
    requestedPage: String?,
    onRequestedPageConsumed: () -> Unit,
    onPageChanged: (String?) -> Unit,
    onBackFromAbout: () -> Unit,
    playerStyle: PlayerThemeStyle,
    onPlayerStyleChange: (PlayerThemeStyle) -> Unit,
) {
    val context = LocalContext.current
    val themeStore = LocalBeatlydThemeStore.current
    val themeSettings by themeStore.settings.collectAsStateWithLifecycle()
    val preferences = remember { context.getSharedPreferences("beatlyd_library", android.content.Context.MODE_PRIVATE) }
    val homePreferences = remember { context.getSharedPreferences("beatlyd_home", android.content.Context.MODE_PRIVATE) }
    var homeSectionSizes by remember { mutableStateOf(mapOf("albums" to homePreferences.getFloat("scale_albums", 1f), "songs" to homePreferences.getFloat("scale_songs", 1f), "playlists" to homePreferences.getFloat("scale_playlists", 1f), "artists" to homePreferences.getFloat("scale_artists", 1f), "genres" to homePreferences.getFloat("scale_genres", 1f))) }
    var showHomePhoto by remember { mutableStateOf(homePreferences.getBoolean("show_profile_photo", true)) }
    var showHomeGreeting by remember { mutableStateOf(homePreferences.getBoolean("show_greeting", true)) }
    var showHomeName by remember { mutableStateOf(homePreferences.getBoolean("show_profile_name", true)) }
    var showHomeCustomizeButton by remember { mutableStateOf(homePreferences.getBoolean("show_customize_button", true)) }
    val rules by viewModel.folderRules.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val blacklisted by viewModel.blacklisted.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    // Render a drawer request on the first frame; waiting for the effect below briefly
    // displayed the settings root before switching to About.
    val visibleSettingsPage = requestedPage ?: page
    var searchTargetIndex by rememberSaveable { mutableIntStateOf(-1) }
    val settingsScrollPrefs = remember { context.getSharedPreferences("beatlyd_settings_scroll", android.content.Context.MODE_PRIVATE) }
    val rootSettingsListState = androidx.compose.foundation.lazy.rememberLazyListState(
        settingsScrollPrefs.getInt("root_index", 0), settingsScrollPrefs.getInt("root_offset", 0),
    )
    val detailSettingsStates = remember {
        mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>()
    }
    val detailSettingsListState = visibleSettingsPage?.let { key ->
        detailSettingsStates.getOrPut(key) {
            androidx.compose.foundation.lazy.LazyListState(
                settingsScrollPrefs.getInt("${key}_index", 0), settingsScrollPrefs.getInt("${key}_offset", 0),
            )
        }
    }
    LaunchedEffect(rootSettingsListState) {
        androidx.compose.runtime.snapshotFlow { rootSettingsListState.firstVisibleItemIndex to rootSettingsListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> settingsScrollPrefs.edit().putInt("root_index", index).putInt("root_offset", offset).apply() }
    }
    LaunchedEffect(visibleSettingsPage, detailSettingsListState) {
        val state = detailSettingsListState ?: return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> settingsScrollPrefs.edit().putInt("${visibleSettingsPage}_index", index).putInt("${visibleSettingsPage}_offset", offset).apply() }
    }
    LaunchedEffect(visibleSettingsPage, searchTargetIndex) {
        val state = detailSettingsListState ?: return@LaunchedEffect
        if (searchTargetIndex >= 0) {
            state.scrollToItem(searchTargetIndex)
            searchTargetIndex = -1
        }
    }
    LaunchedEffect(requestedPage) {
        requestedPage?.let { page = it; onRequestedPageConsumed() }
    }
    LaunchedEffect(page) { onPageChanged(page) }
    BackHandler(enabled = visibleSettingsPage != null) {
        if (visibleSettingsPage == "Acerca de") { page = null; onBackFromAbout() } else page = null
    }
    var query by rememberSaveable { mutableStateOf("") }
    var aboutSupportAction by rememberSaveable { mutableStateOf<String?>(null) }
    var homeScale by remember { mutableFloatStateOf(context.getSharedPreferences("beatlyd_home", android.content.Context.MODE_PRIVATE).getFloat("scale", 1f).coerceIn(.82f, 1.18f)) }
    var multipleArtists by remember { mutableStateOf(preferences.getBoolean("multiple_artists", true)) }
    var multipleGenres by remember { mutableStateOf(preferences.getBoolean("multiple_genres", true)) }
    var firstArtistOnly by remember { mutableStateOf(preferences.getBoolean("first_artist_only", false)) }
    var durationFilter by remember { mutableStateOf(preferences.getBoolean("duration_filter", false)) }
    var artistSeparators by remember { mutableStateOf((preferences.getStringSet("artist_separators", DefaultArtistSeparators) ?: DefaultArtistSeparators).joinToString(" | ")) }
    var genreSeparators by remember { mutableStateOf((preferences.getStringSet("genre_separators", DefaultGenreSeparators) ?: DefaultGenreSeparators).joinToString(" | ")) }
    var separatorDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var separatorDraft by rememberSaveable { mutableStateOf("") }
    var navigationSheetOpen by rememberSaveable { mutableStateOf(false) }
    if (navigationSheetOpen) NavigationCustomizationSheet { navigationSheetOpen = false }
    val categoryRows = listOf(
        "ASPECTO" to listOf("Temas y colores" to "Tema, contraste y relieve de tarjetas", "En reproducción" to "Controles y tamaño de carátula", "Personalización" to "Presentación de la pantalla principal"),
        "BIBLIOTECA" to listOf("Biblioteca" to "Artistas, géneros, filtros y carpetas", "Listas de reproducción" to "Tus listas guardadas", "Imágenes" to "Carátulas y actualización de metadatos"),
        "REPRODUCCIÓN" to listOf("Reproducción" to "Canvas de Spotify, fundidos, ReplayGain y temporizador"),
        "APLICACIÓN" to listOf("Idioma" to "Idioma de la interfaz", "Copia de seguridad y restauración" to "Respaldo local de la biblioteca", "Acerca de" to "Versión, licencias y créditos"),
    )
    val settingTargets = listOf(
        Triple("Modo de rendimiento", "Reduce efectos visuales", "Temas y colores") to 1,
        Triple("Desenfoque de letras", "Activa o desactiva el blur", "Temas y colores") to 2,
        Triple("Canvas de Spotify", "Videos en el fondo del reproductor", "En reproducción") to 1,
        Triple("Carátulas animadas", "Movimiento de carátulas", "En reproducción") to 2,
        Triple("Mostrar datos de la canción", "Formato y calidad de audio", "En reproducción") to 3,
        Triple("Controles de volumen", "Deslizador de volumen", "En reproducción") to 8,
        Triple("Varios artistas", "Separadores de nombres de artistas", "Biblioteca") to 2,
        Triple("Separadores de artistas", "Símbolos para dividir artistas", "Biblioteca") to 3,
        Triple("Varios géneros", "Separadores de géneros musicales", "Biblioteca") to 6,
        Triple("Relieve de tarjetas", "Bordes y elevación de tarjetas", "Temas y colores") to 8,
        Triple("Copia automática", "Frecuencia y carpeta de respaldo", "Copia de seguridad y restauración") to 1,
        Triple("Buscar carátulas", "Fuentes de imágenes y metadatos", "Imágenes") to 0,
    )
    if (visibleSettingsPage == null) {
        LazyColumn(state = rootSettingsListState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Configuración", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    TextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Outlined.ManageSearch, null) }, placeholder = { Text("Buscar un ajuste") }, shape = RoundedCornerShape(20.dp))
                }
            }
            val normalizedQuery = java.text.Normalizer.normalize(query.trim(), java.text.Normalizer.Form.NFD)
                .replace("\\p{M}+".toRegex(), "").lowercase(Locale.ROOT)
            val matchingTargets = if (normalizedQuery.isBlank()) emptyList() else settingTargets.filter { (entry, _) ->
                val searchable = java.text.Normalizer.normalize("${entry.first} ${entry.second}", java.text.Normalizer.Form.NFD)
                    .replace("\\p{M}+".toRegex(), "").lowercase(Locale.ROOT)
                normalizedQuery in searchable
            }
            if (matchingTargets.isNotEmpty()) {
                item { Text("AJUSTES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.3.sp) }
                items(matchingTargets) { (entry, index) ->
                    SettingsDestinationCard(entry.first, entry.second) {
                        page = entry.third
                        searchTargetIndex = index
                    }
                }
            }
            categoryRows.forEach { (category, rows) ->
                val visible = rows.filter { query.isBlank() || it.first.contains(query, true) || it.second.contains(query, true) }
                if (visible.isNotEmpty()) {
                    item { Text(category, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.3.sp, modifier = Modifier.padding(top = 8.dp)) }
                    items(visible) { (title, description) ->
                        SettingsDestinationCard(title, description) { page = title }
                    }
                }
            }
        }
        return
    }
    LazyColumn(state = detailSettingsListState ?: androidx.compose.foundation.lazy.LazyListState(), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (visibleSettingsPage == "Acerca de") { page = null; onBackFromAbout() } else page = null }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (visibleSettingsPage == "Acerca de") "Volver a la pantalla anterior" else "Volver a configuración") }
                Column {
                    Text(visibleSettingsPage!!, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Ajustes del dispositivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        when (visibleSettingsPage) {
            "Temas y colores" -> {
                item { SettingToggle("Modo de rendimiento", "Reduce efectos y actualizaciones visuales para ahorrar recursos", settings.performanceMode, playbackViewModel::setPerformanceMode) }
                item { SettingToggle("Desenfoque de letras", "Difumina las líneas inactivas cuando el dispositivo lo permite", settings.lyricsBlur, playbackViewModel::setLyricsBlur) }
                item { SettingToggle("Recorrido por párrafo", "Resalta cada párrafo completo en vez de recorrer sus letras", settings.lyricsParagraphMode, playbackViewModel::setLyricsParagraphMode) }
                item { SectionHeading("ASPECTO", "Personaliza las tarjetas de la biblioteca") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tema de la aplicación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppThemeMode.entries.forEach { mode -> FilterChip(themeSettings.mode == mode, { themeStore.setMode(mode) }, label = { Text(mode.label) }) }
                        }
                    }
                }
                item { SettingToggle("Colores de Material You", "Usa los colores del sistema en Android 12 o posterior", themeSettings.useSystemColors, themeStore::setUseSystemColors) }
                item { SettingToggle("Colores extra oscuros", "Fondo negro profundo en el tema oscuro", themeSettings.extraDark, themeStore::setExtraDark) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Paleta de colores", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                            items(AppPalette.entries, key = { it.name }) { palette ->
                                val selected = themeSettings.palette == palette && !themeSettings.useSystemColors
                                val color = if (palette == AppPalette.CUSTOM) themeSettings.customSeed else palette.seed
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Surface(
                                        onClick = { themeStore.setPalette(palette) },
                                        modifier = Modifier.size(46.dp),
                                        shape = CircleShape,
                                        color = color,
                                        border = androidx.compose.foundation.BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (selected) Icon(Icons.Outlined.Check, "Seleccionada", tint = Color.White)
                                        }
                                    }
                                    Text(palette.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (themeSettings.palette == AppPalette.CUSTOM) {
                            Text("Color personalizado", style = MaterialTheme.typography.titleSmall)
                            val color = themeSettings.customSeed
                            Box(Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(12.dp)).background(color))
                            listOf("Rojo" to color.red, "Verde" to color.green, "Azul" to color.blue).forEachIndexed { index, (label, value) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium)
                                    Slider(value = value, onValueChange = { next ->
                                        val current = themeSettings.customSeed
                                        themeStore.setCustomSeed(Color(
                                            red = if (index == 0) next else current.red,
                                            green = if (index == 1) next else current.green,
                                            blue = if (index == 2) next else current.blue,
                                        ))
                                    }, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                item { SettingToggle("Relieve de tarjetas", "Carátulas y filas de canciones, álbumes y artistas", songCardRelief, onSongCardReliefChange) }
                item {
                    PlayerStylePicker(
                        selected = playerStyle,
                        playback = playback,
                        onSelect = onPlayerStyleChange,
                    )
                }
            }
            "En reproducción" -> {
                item {
                    PlayerStylePicker(
                        selected = playerStyle,
                        playback = playback,
                        onSelect = onPlayerStyleChange,
                    )
                }
                item {
                    SettingToggle(
                        "Activar o desactivar Canvas de Spotify",
                        "Muestra videos en bucle de Spotify Canvas en el fondo del reproductor",
                        settings.spotifyCanvasEnabled,
                        playbackViewModel::setSpotifyCanvasEnabled,
                    )
                }
                item {
                    SettingToggle(
                        "Carátulas animadas",
                        "Muestra carátulas animadas de Apple Music en Apple Music y Editorial (requiere Wi-Fi); el modo rendimiento las desactiva",
                        settings.showVideoArtwork,
                        playbackViewModel::setShowVideoArtwork,
                    )
                }
                item {
                    SettingToggle(
                        "Mostrar datos de la canción",
                        "Muestra formato, frecuencia y tasa de bits en el reproductor",
                        settings.showSongData,
                        playbackViewModel::setShowSongData,
                    )
                }
                item { SettingToggle("Anterior y siguiente", "Controles en el mini reproductor", settings.miniPlayerSkipButtons, onMiniSkipChange) }
                item { SettingToggle("Botón para volver", "Muestra el control de regreso", settings.playerBackButton, onBackButtonChange) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tamaño de carátula · ${settings.coverSizePercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Pequeña" to 68, "Normal" to 85, "Grande" to 100).forEach { (label, pct) ->
                                FilterChip(
                                    selected = kotlin.math.abs(settings.coverSizePercent - pct) <= 6,
                                    onClick = { playbackViewModel.setCoverSizePercent(pct) },
                                    label = { Text(label) },
                                )
                            }
                        }
                        Slider(settings.coverSizePercent.toFloat(), { playbackViewModel.setCoverSizePercent(it.toInt()) }, valueRange = 62f..100f, steps = 18)
                    }
                }
                item { SettingToggle("Control de volumen", "Muestra el deslizador de volumen en el reproductor", settings.showVolumeSlider, playbackViewModel::setShowVolumeSlider) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Alineación de letras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LEFT" to "Izquierda", "CENTER" to "Centro", "RIGHT" to "Derecha").forEach { (value, label) ->
                                FilterChip(settings.lyricsAlignment == value, { playbackViewModel.setLyricsAlignment(value) }, label = { Text(label) })
                            }
                        }
                    }
                }
            }
            "Idioma" -> {
                item { SectionHeading("IDIOMA DE LA INTERFAZ", "El cambio se aplica inmediatamente") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("es" to "Español", "en" to "English", "fr" to "Français").forEach { (code, label) ->
                            SettingToggle(label, when (code) { "es" -> "Interfaz en español"; "en" -> "Interface in English"; else -> "Interface en français" }, language == code) { onLanguageChange(code) }
                        }
                    }
                }
            }
            "Personalización" -> {
                item { SettingsDestinationCard("Barra de pestañas y reproductor", "Orden, visibilidad y presentación flotante") { navigationSheetOpen = true } }
                item {
                    SectionHeading("INICIO", "Personaliza elementos y tamaños")
                }
                item {
                    Text("Tamaño de Inicio · ${(homeScale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Slider(value = homeScale, onValueChange = { value ->
                        homeScale = value
                        context.getSharedPreferences("beatlyd_home", android.content.Context.MODE_PRIVATE).edit().putFloat("scale", value).apply()
                    }, valueRange = .70f..1.35f)
                }
                item { SectionHeading("PANTALLA PRINCIPAL", "Elementos del encabezado de Inicio") }
                item { SettingToggle("Foto de perfil", "Mostrar u ocultar la foto en Inicio", showHomePhoto) { enabled -> showHomePhoto = enabled; homePreferences.edit().putBoolean("show_profile_photo", enabled).apply(); onHomeCustomizationChanged() } }
                item { SettingToggle("Saludo", "Mostrar u ocultar el saludo personalizado", showHomeGreeting) { enabled -> showHomeGreeting = enabled; homePreferences.edit().putBoolean("show_greeting", enabled).apply(); onHomeCustomizationChanged() } }
                item { SettingToggle("Nombre", "Mostrar u ocultar tu nombre en Inicio", showHomeName) { enabled -> showHomeName = enabled; homePreferences.edit().putBoolean("show_profile_name", enabled).apply(); onHomeCustomizationChanged() } }
                item { SettingToggle("Botón de personalización", "Mostrar u ocultar el acceso para ordenar y elegir apartados de Inicio", showHomeCustomizeButton) { enabled -> showHomeCustomizeButton = enabled; homePreferences.edit().putBoolean("show_customize_button", enabled).apply(); onHomeCustomizationChanged() } }
                item { SectionHeading("TAMAÑO POR APARTADO", "Ajusta la escala de cada pantalla") }
                listOf("albums" to "Álbumes", "songs" to "Canciones", "playlists" to "Listas", "artists" to "Artistas", "genres" to "Géneros").forEach { (key, label) ->
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val scale = homeSectionSizes[key] ?: 1f
                            Text("$label · ${(scale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Slider(value = scale, onValueChange = { value ->
                                homeSectionSizes = homeSectionSizes + (key to value)
                                homePreferences.edit().putFloat("scale_$key", value).apply()
                                onHomeCustomizationChanged()
                            }, valueRange = .70f..1.35f)
                        }
                    }
                }
                item { Text("También puedes activar, ocultar y ordenar todos los apartados desde el botón de personalización de Inicio.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            "Biblioteca" -> {
                item { SectionHeading("VARIOS ARTISTAS", "Créditos compartidos") }
                item { SettingToggle("Soporte para varios artistas", "Separa los créditos de una canción", multipleArtists) { enabled ->
                    multipleArtists = enabled; preferences.edit().putBoolean("multiple_artists", enabled).apply()
                    com.beatlyd.data.local.ArtistCreditParser.configure(enabled, preferences.getStringSet("artist_separators", DefaultArtistSeparators) ?: DefaultArtistSeparators)
                } }
                item { SeparatorSettingsCard("Separadores de artistas", artistSeparators.ifBlank { "/" }, "Lila Downs / Natalia Lafourcade") { separatorDraft = artistSeparators; separatorDialog = "artist" } }
                item { SettingToggle("Ir siempre al primer artista", "Abre el primer crédito al tocar un artista", firstArtistOnly) { enabled -> firstArtistOnly = enabled; preferences.edit().putBoolean("first_artist_only", enabled).apply() } }
                item { SectionHeading("VARIOS GÉNEROS", "Etiquetas compartidas") }
                item { SettingToggle("Soporte para varios géneros", "Conserva más de un género en cada canción", multipleGenres) { enabled ->
                    multipleGenres = enabled
                    preferences.edit().putBoolean("multiple_genres", enabled).apply()
                    com.beatlyd.data.local.GenreCreditParser.configure(enabled, preferences.getStringSet("genre_separators", DefaultGenreSeparators) ?: DefaultGenreSeparators)
                } }
                item { SeparatorSettingsCard("Separadores de géneros", genreSeparators.ifBlank { "/" }, "Pop / Folk") { separatorDraft = genreSeparators; separatorDialog = "genre" } }
                item { SectionHeading("FILTRAR", "Oculta elementos de la biblioteca") }
                item { SettingsDestinationCard("Lista negra", "Canciones excluidas de la biblioteca") { page = "Lista negra" } }
                item { SettingToggle("Filtrar canciones por duración", "Estado: ${if (durationFilter) "activado" else "off"}", durationFilter) { enabled -> durationFilter = enabled; preferences.edit().putBoolean("duration_filter", enabled).apply() } }
                item { SectionHeading("CARPETAS", "Rutas de música") }
                item { Text("${rules.count { !it.excluded }} incluidas · ${rules.count { it.excluded }} excluidas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilledTonalButton(onClick = onAddFolder, modifier = Modifier.weight(1f)) { Text("Incluir ruta") }; OutlinedButton(onClick = onExcludeFolder, modifier = Modifier.weight(1f)) { Text("Excluir ruta") } } }
                items(rules, key = { "setting-${it.excluded}-${it.pathKey}" }) { rule -> Text("${if (rule.excluded) "−" else "+"} ${rule.displayPath}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                item { Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Analizar rutas") } }
            }
            "Listas de reproducción" -> {
                item { SectionHeading("TUS LISTAS", "Guardadas en este dispositivo") }
                item { Text("${playlists.size} listas disponibles", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(playlists, key = { "setting-playlist-${it.id}" }) { Text(it.name, style = MaterialTheme.typography.titleMedium) }
            }
            "Imágenes" -> {
                item { com.beatlyd.presentation.library.ImageSettings() }
            }
            "Audio", "Reproducción" -> {
                item { SectionHeading("REPRODUCCIÓN", "Visuales y datos técnicos") }
                item { SystemPlaybackSettings() }
                item { RawPcmSettings() }
                item { CastReceiverSettings() }
                item {
                    SettingToggle(
                        "Crear playlist de cada mes",
                        "Al iniciar un mes nuevo, guarda una lista con las canciones que escuchaste el mes anterior.",
                        monthlyPlaylistEnabled,
                        onMonthlyPlaylistEnabledChange,
                    )
                }
                item {
                    SettingToggle(
                        "Activar o desactivar Canvas de Spotify",
                        "Reproduce videos Canvas en bucle en el fondo de Now Playing cuando están disponibles. Si está desactivado no consulta ni muestra Canvas.",
                        settings.spotifyCanvasEnabled,
                        playbackViewModel::setSpotifyCanvasEnabled,
                    )
                }
                item {
                    SettingToggle(
                        "Carátulas animadas",
                        "Activa o desactiva las carátulas animadas en Apple Music y Editorial (requiere Wi-Fi)",
                        settings.showVideoArtwork,
                        playbackViewModel::setShowVideoArtwork,
                    )
                }
                item {
                    SettingToggle(
                        "Mostrar datos de la canción",
                        "Muestra formato, frecuencia y tasa de bits en el reproductor; desactívalo para ocultarlos en todas las vistas",
                        settings.showSongData,
                        playbackViewModel::setShowSongData,
                    )
                }
                if (settings.spotifyCanvasEnabled) {
                    item {
                        var spDcDraft by remember(settings.spotifySpDcCookie) { mutableStateOf(settings.spotifySpDcCookie) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Cookie sp_dc o token de Spotify",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Spotify no publica Canvas en su Web API. Pega el valor sp_dc de una sesión iniciada en Spotify para autorizar la consulta de los videos Canvas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = spDcDraft,
                                    onValueChange = { spDcDraft = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    placeholder = { Text("Pega sp_dc o Bearer token") },
                                    shape = RoundedCornerShape(14.dp),
                                )
                                FilledTonalButton(onClick = { playbackViewModel.setSpotifySpDcCookie(spDcDraft) }) {
                                    Text("Guardar")
                                }
                            }
                        }
                    }
                }
                item { SectionHeading("AUDIO", "Fundidos y ReplayGain") }
                item { SettingToggle("Reproducción gapless", "Sin pausa añadida entre pistas", settings.gaplessPlayback, playbackViewModel::setGaplessPlayback) }
                item { Column { Text("Crossfade · ${settings.crossfadeSeconds} s"); Slider(settings.crossfadeSeconds.toFloat(), { playbackViewModel.setCrossfadeSeconds(it.toInt()) }, valueRange = 0f..12f, steps = 11) } }
                item { Column { Text("Fundido · ${settings.fadeInOutSeconds} s"); Slider(settings.fadeInOutSeconds.toFloat(), { playbackViewModel.setFadeInOutSeconds(it.toInt()) }, valueRange = 0f..10f, steps = 9) } }
                item { Column { Text("ReplayGain"); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(ReplayGainMode.entries, key = { it.name }) { mode -> FilterChip(settings.replayGain == mode, { playbackViewModel.setReplayGain(mode) }, label = { Text(mode.title) }) } } } }
                item { SectionHeading("TEMPORIZADOR", "Programa el fin de la reproducción") }
                item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf(15, 30, 45, 60)) { min -> FilterChip(false, { onStartSleepTimer(min) }, label = { Text("$min min") }) } } }
                item { OutlinedButton(onClick = onCancelSleepTimer) { Text("Cancelar temporizador") } }
            }
            "Copia de seguridad y restauración" -> {
                item { SectionHeading("RESPALDO LOCAL", "Tus archivos de audio no se copian") }
                item { com.beatlyd.backup.BackupSettings() }
            }
            "Acerca de" -> {
                item {
                    val version = com.beatlyd.BuildConfig.VERSION_NAME
                    val channel = when { version.contains("alpha", true) -> "Alpha"; version.contains("beta", true) -> "Beta"; version.contains("rc", true) -> "Release Candidate"; else -> "Release" }
                    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(androidx.compose.ui.res.painterResource(com.beatlyd.R.drawable.ic_launcher), "Logo de Beatlyd", Modifier.size(74.dp).clip(RoundedCornerShape(22.dp)))
                            Text("Beatlyd", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            SuggestionChip(onClick = { aboutSupportAction = "Historial de cambios" }, label = { Text("$version · $channel · ${com.beatlyd.BuildConfig.BUILD_TYPE}") }, icon = { Icon(Icons.Outlined.AutoAwesome, null) })
                            Text("Tu música, siempre contigo", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Kotlin · Jetpack Compose · Material 3 · Media3 · Room · Coil", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
                item { SectionHeading("DESARROLLADOR", "Creado con música por Julio Trini17") }
                item {
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GithubDeveloperAvatar()
                            Text("Julio Trini17", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Desarrollador de Beatlyd", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:trinidadgarciajuliocesar@gmail.com"))) } }) {
                                Icon(Icons.Outlined.Email, null); Text("  trinidadgarciajuliocesar@gmail.com")
                            }
                            OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/+e3jeCyZm11dlMGVh"))) } }) {
                                Icon(Icons.Outlined.Send, null); Text("  Comunidad · Unirse")
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilledTonalButton(modifier = Modifier.weight(1f), onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JulioTrini17"))) } }) {
                                    Icon(Icons.Outlined.Code, null, Modifier.size(18.dp)); Text("  GitHub")
                                }
                                OutlinedButton(modifier = Modifier.weight(1f), onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/julio_trini17/"))) } }) {
                                    Icon(Icons.Outlined.CameraAlt, null, Modifier.size(18.dp)); Text("  Instagram")
                                }
                            }
                        }
                    }
                }
                item { SectionHeading("SOPORTE Y TRANSPARENCIA", "Ayuda y comentarios") }
                item {
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            SettingsDestinationCard("Historial de cambios", "Versiones y novedades de Beatlyd") { aboutSupportAction = "Historial de cambios" }
                            SettingsDestinationCard("Regalar un café", "Apoya el desarrollo en Ko-fi") { aboutSupportAction = "Regalar un café" }
                            SettingsDestinationCard("Comunidad", "Telegram · Unirse") { aboutSupportAction = "Comunidad" }
                            SettingsDestinationCard("Enviar comentarios", "Ayuda a mejorar Beatlyd") { aboutSupportAction = "Enviar comentarios" }
                            SettingsDestinationCard("Licencias de código abierto", "Librerías y créditos") { aboutSupportAction = "Licencias" }
                        }
                    }
                }
                item { Text("Gracias por escuchar con Beatlyd.", Modifier.fillMaxWidth().padding(vertical = 12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
            }
            "Lista negra" -> {
                item { SectionHeading("LISTA NEGRA", "Canciones ocultas") }
                if (blacklisted.isEmpty()) item { Text("No hay canciones en la lista negra.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(blacklisted, key = { "blacklisted-${it.id}" }) { song ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        SongArtwork(song.contentUri, song.artworkUri, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artistDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { viewModel.setSongBlacklisted(song.id, false) }) { Icon(Icons.Outlined.LibraryAddCheck, contentDescription = "Restaurar canción") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
    if (separatorDialog != null) {
        val type = separatorDialog!!
        val presets = if (type == "artist") listOf(";", "/", "&", ",", "feat", "ft", "vs", "x", "and", "with", "y", "con") else listOf(";", "/", "&", ",", "+")
        var adding by remember { mutableStateOf(false) }
        var custom by remember { mutableStateOf("") }
        val selectedSymbols = separatorDraft.split('|').map(String::trim).filter(String::isNotEmpty)
        fun toggleSymbol(symbol: String) {
            val updated = selectedSymbols.toMutableList()
            if (updated.any { it.equals(symbol, true) }) updated.removeAll { it.equals(symbol, true) } else updated.add(symbol)
            separatorDraft = updated.joinToString(" | ")
        }
        ModalBottomSheet(onDismissRequest = { separatorDialog = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (type == "artist") "ARTISTAS" else "GÉNEROS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("¿Dónde dividimos?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                val example = if (type == "artist") "Elvis Costello & The Attractions, Francisca Valenzuela, Luis Humberto Navejas" else "Latino, Ranchero, Balada"
                val pattern = selectedSymbols.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
                val parts = if (pattern.isEmpty()) listOf(example) else example.split(Regex(pattern, RegexOption.IGNORE_CASE)).map(String::trim).filter(String::isNotEmpty)
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("VISTA PREVIA · " + parts.size, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(parts) { part -> SuggestionChip(onClick = {}, label = { Text(part) }) }
                        }
                    }
                }
                Text("SÍMBOLOS", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((selectedSymbols.filter { it.length == 1 } + presets.filter { it.length == 1 }).distinct()) { symbol ->
                        FilterChip(selected = selectedSymbols.any { it.equals(symbol, true) }, onClick = { toggleSymbol(symbol) }, label = { Text(symbol) })
                    }
                    item { androidx.compose.material3.AssistChip(onClick = { custom = ""; adding = true }, label = { Text("+") }) }
                }
                if (type == "artist") {
                    Text("PALABRAS", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((selectedSymbols.filter { it.length > 1 } + presets.filter { it.length > 1 }).distinct()) { word ->
                            FilterChip(selected = selectedSymbols.any { it.equals(word, true) }, onClick = { toggleSymbol(word) }, label = { Text(word) })
                        }
                        item { androidx.compose.material3.AssistChip(onClick = { custom = ""; adding = true }, label = { Text("+") }) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { separatorDialog = null }) { Text("Cancelar") }
                    TextButton(onClick = {
                val values = separatorDraft.split('|').map(String::trim).filter(String::isNotEmpty).toSet()
                if (type == "artist") {
                    artistSeparators = values.joinToString(" | "); preferences.edit().putStringSet("artist_separators", values).apply()
                    com.beatlyd.data.local.ArtistCreditParser.configure(multipleArtists, values)
                } else { genreSeparators = values.joinToString(" | "); preferences.edit().putStringSet("genre_separators", values).apply() }
                if (type == "genre") com.beatlyd.data.local.GenreCreditParser.configure(multipleGenres, values)
                separatorDialog = null
                    }) { Text("Guardar") }
                }
            }
        }
        if (adding) AlertDialog(onDismissRequest = { adding = false }, title = { Text("Añadir separador") },
            text = { TextField(custom, { custom = it.take(20) }, singleLine = true, label = { Text("Símbolo o palabra") }) },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancelar") } },
            confirmButton = { TextButton(enabled = custom.isNotBlank() && '|' !in custom, onClick = {
                val value = custom.trim()
                if (selectedSymbols.none { it.equals(value, true) }) toggleSymbol(value)
                adding = false
            }) { Text("Añadir") } })
    }
    if (aboutSupportAction != null) {
        val action = aboutSupportAction!!
        val currentVersion = com.beatlyd.BuildConfig.VERSION_NAME
        ModalBottomSheet(onDismissRequest = { aboutSupportAction = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(action, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                when (action) {
                    "Historial de cambios" -> {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("$currentVersion · Versión estable · Primer lanzamiento público", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Mejoras de rendimiento y estabilidad del reproductor y las letras, actualización de metadatos y carátulas, acciones completas para álbumes, estadísticas de escucha corregidas y aviso de actualizaciones con instalación guiada.", color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.9 · Navigation and lyrics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Added customizable navigation and floating player options. Improved artist sorting, playlist scrolling, favorite feedback and lyric alignment. Playback now loads long queues in batches.", color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.8 · Cast and playback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Added a custom Cast device sheet, improved artwork delivery and stabilized playback transitions. Expanded audio decoder preference and MIME handling.")
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.7 · Widget refinements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Added transparent and artwork-based widget styles, fixed editor text and removed the time option.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.6 · Widget layouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Added ten widget layouts with Material You themes and dedicated previews.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.4 · Library and metadata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Added TheAudioDB and Cover Art Archive searches, file-based tag editing, global artist sorting, lyric excerpt cards and video export. Fixed playlist artwork and landscape navigation.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.2 · Player styles and Wrapped", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Added editorial styles, artwork-based colors, custom palettes and annual listening stories.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.1-beta.1 · Home customization and section sizes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Redesigned listening statistics and shared transitions. Added French and adaptive launcher icons.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("1.0.0 · Initial release", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Initial Beatlyd release.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    "Regalar un café" -> {
                        Text("Gracias por apoyar el desarrollo de Beatlyd en Ko-fi.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ko-fi.com/juliotrinidad17"))) } }) {
                            Icon(Icons.Outlined.CardGiftcard, null); Text("  Regalar un café")
                        }
                    }
                    "Comunidad" -> {
                        Text("Únete a la comunidad de Beatlyd en Telegram.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/+e3jeCyZm11dlMGVh"))) } }) {
                            Icon(Icons.Outlined.Send, null); Text("  Telegram · Unirse")
                        }
                    }
                    "Enviar comentarios" -> {
                        Text("El formulario integrado está en desarrollo. Por ahora puedes compartir un reporte o sugerencia desde GitHub.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JulioTrini17/Beatlyd/issues/new"))) } }) { Icon(Icons.Outlined.OpenInNew, null); Text("  Abrir GitHub") }
                    }
                    "Licencias" -> {
                        Text("Beatlyd reúne proyectos de código abierto. Las licencias y avisos completos estarán disponibles en el repositorio.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Kotlin · Jetpack Compose · Material 3 · AndroidX Media3 · Room · Coil · Accompanist · FFmpeg", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JulioTrini17"))) } }) { Icon(Icons.Outlined.Code, null); Text("  Ver repositorio") }
                    }
                }
                TextButton(onClick = { aboutSupportAction = null }, modifier = Modifier.align(Alignment.End)) { Text("Cerrar") }
            }
        }
    }
}

@Composable
private fun SeparatorSettingsCard(title: String, value: String, preview: String, onAdd: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("$value  ·  $preview", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Text("  Agregar")
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun NavigationCustomizationSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("beatlyd_navigation", android.content.Context.MODE_PRIVATE) }
    var tabs by remember { mutableStateOf(navigationTabs(prefs.getString("tabs", null))) }
    var floatingTabs by remember { mutableStateOf(prefs.getBoolean("floating_tabs", false)) }
    var floatingPlayer by remember { mutableStateOf(prefs.getBoolean("floating_player", false)) }
    var drawerIcons by remember { mutableStateOf(prefs.getBoolean("drawer_icons", true)) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Barra de pestañas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Elige hasta seis pestañas y usa las flechas para ordenarlas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("EN TU BARRA · ${tabs.size}/6", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            tabs.forEachIndexed { index, destination ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(destination.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Text(destination.label, Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { tabs = tabs.toMutableList().apply { val item = removeAt(index); add(index - 1, item) } }, enabled = index > 1) {
                            Icon(Icons.Outlined.KeyboardArrowUp, "Subir")
                        }
                        IconButton(onClick = { tabs = tabs.toMutableList().apply { val item = removeAt(index); add(index + 1, item) } }, enabled = index > 0 && index < tabs.lastIndex) {
                            Icon(Icons.Outlined.KeyboardArrowDown, "Bajar")
                        }
                        TextButton(onClick = { tabs = tabs.filterNot { it == destination } }, enabled = index != 0 && tabs.size > 2) { Text("−") }
                    }
                }
            }
            Text("DISPONIBLES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Destination.entries.filter { it != Destination.SETTINGS && it !in tabs }.forEach { destination ->
                OutlinedButton(onClick = { tabs = tabs + destination }, enabled = tabs.size < 6) {
                    Icon(Icons.Outlined.Add, null); Text("  ${destination.label}")
                }
            }
            androidx.compose.material3.HorizontalDivider()
            SettingToggle("Barra flotante", "Separar la navegación de los bordes", floatingTabs) { floatingTabs = it }
            SettingToggle("Minirreproductor flotante", "Separar el reproductor de los bordes", floatingPlayer) { floatingPlayer = it }
            SettingToggle("Iconos del menú", "Mostrar iconos en el menú lateral", drawerIcons) { drawerIcons = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(onClick = {
                    prefs.edit().putString("tabs", tabs.joinToString(",") { it.name })
                        .putBoolean("floating_tabs", floatingTabs).putBoolean("floating_player", floatingPlayer)
                        .putBoolean("drawer_icons", drawerIcons).apply()
                    onDismiss()
                }, modifier = Modifier.weight(1f)) { Text("Guardar") }
            }
        }
    }
}

@Composable
private fun SettingsDestinationCard(title: String, description: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun GithubDeveloperAvatar() {
    val context = LocalContext.current
    val avatarFile = remember { java.io.File(context.filesDir, "github_avatar_juliotrini17.img") }
    var cachedImage by remember { mutableStateOf(avatarFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath) }
    LaunchedEffect(Unit) {
        val path = withContext(kotlinx.coroutines.Dispatchers.IO) {
            val manager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val hasWifi = manager?.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            if (hasWifi && (!avatarFile.exists() || System.currentTimeMillis() - avatarFile.lastModified() > 12 * 60 * 60 * 1_000L)) {
                runCatching {
                    val connection = java.net.URL("https://github.com/JulioTrini17.png?size=256").openConnection() as java.net.HttpURLConnection
                    connection.connectTimeout = 6_000
                    connection.readTimeout = 8_000
                    connection.instanceFollowRedirects = true
                    try {
                        connection.connect()
                        if (connection.responseCode in 200..299) {
                            val temp = java.io.File(context.cacheDir, "github_avatar_juliotrini17.tmp")
                            connection.inputStream.use { input -> temp.outputStream().use { output ->
                                val buffer = ByteArray(8_192)
                                var total = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    require(total <= 4L * 1024L * 1024L) { "GitHub avatar response too large" }
                                    output.write(buffer, 0, count)
                                }
                            } }
                            if (temp.length() > 0L) {
                                avatarFile.delete()
                                if (!temp.renameTo(avatarFile)) temp.copyTo(avatarFile, overwrite = true)
                                temp.delete()
                            }
                        }
                    } finally { connection.disconnect() }
                }
            }
            avatarFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath
        }
        if (path != null) cachedImage = path
    }
    Box(Modifier.size(76.dp).clip(CircleShape).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer))), contentAlignment = Alignment.Center) {
        Text("JT", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        cachedImage?.let { path ->
            val file = java.io.File(path)
            AsyncImage(
                model = ImageRequest.Builder(context).data(file)
                    .diskCacheKey("beatlyd-github-avatar-${file.lastModified()}")
                    .memoryCacheKey("beatlyd-github-avatar-${file.lastModified()}")
                    .diskCachePolicy(CachePolicy.ENABLED).memoryCachePolicy(CachePolicy.ENABLED).crossfade(true).build(),
                contentDescription = "Foto de GitHub de Julio Trini17",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun AlbumActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun SettingToggle(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SongRow(song: Song, onClick: () -> Unit, onMore: () -> Unit = {}, onToggleFavorite: (() -> Unit)? = null, onRemoveFromPlaylist: (() -> Unit)? = null, onSwipeRight: (() -> Unit)? = null, cardRelief: Boolean? = null, showArtwork: Boolean = true, leadingIndex: Int? = null, compact: Boolean = false) {
    val context = LocalContext.current
    val defaultRelief = remember(context) { context.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true) }
    val relief = cardRelief ?: defaultRelief
    val swipeModifier = if (onSwipeRight == null) Modifier else Modifier.pointerInput(song.id, onSwipeRight) {
        var dragDistance = 0f
        detectHorizontalDragGestures(
            onDragEnd = { if (dragDistance > 64.dp.toPx()) onSwipeRight() },
            onDragCancel = { dragDistance = 0f },
            onHorizontalDrag = { change, amount -> dragDistance += amount; change.consume() },
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth().then(swipeModifier).clip(RoundedCornerShape(if (relief) 20.dp else 12.dp)).motionClick(onClick),
        shape = RoundedCornerShape(if (compact) 15.dp else if (relief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(containerColor = if (compact) MaterialTheme.colorScheme.background else if (relief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (relief && !compact) 2.dp else 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = if (compact) 12.dp else 13.dp, vertical = if (compact) 9.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 15.dp else 13.dp),
        ) {
            if (showArtwork) SongArtwork(song.contentUri, song.artworkUri, Modifier.size(if (compact) 48.dp else 50.dp).clip(RoundedCornerShape(if (compact) 13.dp else 15.dp)), thumbnailPx = if (compact) 144 else 160)
            if (leadingIndex != null) Text(leadingIndex.toString(), Modifier.width(28.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Column(Modifier.weight(1f)) {
                Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(song.title) ?: song.title, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleMedium, fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (compact) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(song.artistDisplay) ?: "Artista desconocido", Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDuration(song.durationMs), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(song.artistDisplay) ?: "Artista desconocido", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!compact) Text(formatDuration(song.durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onToggleFavorite == null) AnimatedVisibility(visible = song.isFavorite, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                Icon(Icons.Filled.Favorite, contentDescription = "Favorita", tint = MaterialTheme.colorScheme.primary)
            }
            if (onToggleFavorite != null) IconButton(onClick = onToggleFavorite) { Icon(if (song.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = if (song.isFavorite) "Quitar de favoritos" else "Añadir a favoritos", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = onMore) { Icon(Icons.Outlined.MoreVert, contentDescription = "Más opciones de ${song.title}") }
        }
    }
}

@Composable
private fun SimpleBrowseCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit = {}, artworkUri: String? = null, audioUri: String? = null, circularArtwork: Boolean = false) {
    val cardRelief = LocalContext.current.getSharedPreferences("beatlyd_user", android.content.Context.MODE_PRIVATE).getBoolean("song_card_relief", true)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (artworkUri != null || audioUri != null) {
                SongArtwork(audioUri = audioUri, albumArtworkUri = artworkUri, modifier = Modifier.size(52.dp).clip(if (circularArtwork) CircleShape else RoundedCornerShape(16.dp)), thumbnailPx = 220, placeholderIcon = if (circularArtwork) Icons.Outlined.PersonOutline else Icons.Outlined.MusicNote)
            } else {
                Box(Modifier.size(52.dp).clip(if (circularArtwork) CircleShape else RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(title) ?: title, style = if (circularArtwork) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(com.beatlyd.data.local.MetadataTextNormalizer.clean(subtitle) ?: subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LoadingFooter() {
    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { BeatlydLoadingIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun AlertDialog(
    onDismissRequest: () -> Unit,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = Color.Black.copy(alpha = .46f),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * .84f)
                .padding(horizontal = 22.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            icon?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() } }
            title?.invoke()
            text?.invoke()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}

private fun Char.toAlphabetIndexLetter(): Char = when (uppercaseChar()) {
    'Á', 'À', 'Ä', 'Â', 'Ã' -> 'A'
    'É', 'È', 'Ë', 'Ê' -> 'E'
    'Í', 'Ì', 'Ï', 'Î' -> 'I'
    'Ó', 'Ò', 'Ö', 'Ô' -> 'O'
    'Ú', 'Ù', 'Ü', 'Û' -> 'U'
    'Ñ' -> 'N'
    in 'A'..'Z' -> uppercaseChar()
    else -> '#'
}

@Composable
private fun AlphabetIndexRail(scrolling: Boolean, onSelectLetter: (Char) -> Unit, modifier: Modifier = Modifier, currentLetter: Char? = null) {
    var visible by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var lastDispatchedIndex by remember { mutableIntStateOf(-1) }
    val indexScope = rememberCoroutineScope()
    var indexSelectionJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val latestOnSelect by rememberUpdatedState(onSelectLetter)
    DisposableEffect(Unit) { onDispose { indexSelectionJob?.cancel() } }
    LaunchedEffect(currentLetter, dragging) {
        if (!dragging && currentLetter != null) selectedIndex = if (currentLetter == '#') 0 else (currentLetter - 'A' + 1).coerceIn(1, 26)
    }
    LaunchedEffect(scrolling) {
        if (scrolling || dragging) visible = true else if (visible) {
            delay(1600L)
            if (!dragging) visible = false
        }
    }
    AnimatedVisibility(
        visible = visible || dragging,
        enter = fadeIn(tween(100)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxHeight(.88f).width(78.dp).padding(vertical = 6.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp)
                .pointerInput(Unit) {
                    fun selectAt(y: Float) {
                        val index = ((y / size.height.coerceAtLeast(1)).coerceIn(0f, .999f) * 27).toInt()
                        if (index == lastDispatchedIndex) return
                        selectedIndex = index
                        lastDispatchedIndex = index
                        val letter = if (index == 0) '#' else ('A'.code + index - 1).toChar()
                        indexSelectionJob?.cancel()
                        indexSelectionJob = indexScope.launch {
                            delay(68L)
                            latestOnSelect(letter)
                        }
                    }
                    detectDragGestures(
                        onDragStart = { dragging = true; selectAt(it.y) },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onDrag = { change, _ -> selectAt(change.position.y); change.consume() },
                    )
                },
        ) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).fillMaxHeight().width(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f)))
            val trackHeight = (maxHeight - 24.dp).coerceAtLeast(1.dp)
            val thumbOffset = trackHeight * (selectedIndex / 26f)
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 5.dp).offset(y = thumbOffset),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = if (dragging) 4.dp else 1.dp,
            ) {
                Box(Modifier.width(if (dragging) 17.dp else 11.dp).height(if (dragging) 40.dp else 30.dp))
            }
            if (visible || dragging) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).offset(y = (thumbOffset - 18.dp).coerceAtLeast(0.dp)).size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (selectedIndex == 0) "#" else ('A'.code + selectedIndex - 1).toChar().toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
}
}

@Composable
private fun EmptyCollection(title: String, message: String, icon: ImageVector, onAction: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(46.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onAction) { Text("Crear lista") }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun MiniPlayer(state: PlaybackUiState, playbackViewModel: PlaybackViewModel, showSkip: Boolean, floating: Boolean = false, onOpen: () -> Unit, onToggle: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit) {
    val openThreshold = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    Surface(
        modifier = (if (floating) Modifier.padding(horizontal = 12.dp, vertical = 6.dp) else Modifier).beatlydSharedElement("player-container"),
        shape = if (floating) RoundedCornerShape(24.dp) else RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.fillMaxWidth().pointerInput(openThreshold, onOpen) {
            var verticalDrag = 0f
            detectVerticalDragGestures(
                onDragEnd = { if (verticalDrag < -openThreshold) onOpen() },
                onDragCancel = { verticalDrag = 0f },
            ) { change, amount ->
                verticalDrag += amount
                change.consume()
            }
        }) {
            Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(state.sourceUri, state.artworkUri, Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)), thumbnailPx = 192)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                Text(state.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            }
            }
            if (showSkip) SkipGestureButton(enabled = true, onClick = onPrevious, onLongClick = { playbackViewModel.seekTo((state.positionMs - 8_000L).coerceAtLeast(0L)) }) { Icon(Icons.Outlined.SkipPrevious, contentDescription = "Pista anterior") }
            IconButton(onClick = onToggle) {
                Icon(if (state.isPlaying) Icons.Outlined.PauseCircleOutline else Icons.Outlined.PlayCircleOutline, contentDescription = if (state.isPlaying) "Pausar" else "Reproducir", tint = MaterialTheme.colorScheme.primary)
            }
            if (showSkip) SkipGestureButton(enabled = true, onClick = onNext, onLongClick = { playbackViewModel.seekTo((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }) { Icon(Icons.Outlined.SkipNext, contentDescription = "Pista siguiente") }
            }
            MiniPlayerProgress(playbackViewModel)
        }
    }
}

@Composable
private fun MiniPlayerProgress(viewModel: PlaybackViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val target = (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val progress by animateFloatAsState(target, animationSpec = tween(230), label = "miniPlayerProgress")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp),
        color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingScreen(
    state: PlaybackUiState,
    artworkUri: String?,
    theme: PlayerTheme,
    showBackButton: Boolean,
    lyricsText: String?,
    lyricsLookupRunning: Boolean,
    isFavorite: Boolean,
    coverSizePercent: Int,
    showVolumeSlider: Boolean,
    showVideo: Boolean,
    onToggleFavorite: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    moreMenuOpen: Boolean,
    onMoreMenuChange: (Boolean) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCastControl: () -> Unit,
    onFindLyrics: () -> Unit,
    onSaveLyrics: (String) -> Unit,
    onEditCurrentSong: () -> Unit,
    onAddCurrentToPlaylist: () -> Unit,
    onPlayNextCurrent: () -> Unit,
    onEnqueueCurrent: () -> Unit,
    onPinCurrent: () -> Unit,
    currentIsPinned: Boolean,
    onBlacklistCurrent: () -> Unit,
    currentIsBlacklisted: Boolean,
    onShareCurrent: () -> Unit,
    onDeleteCurrent: () -> Unit,
    onGoAlbum: () -> Unit,
    onGoArtist: () -> Unit,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val context = LocalContext.current
    var showTotalDuration by remember(state.songId) { mutableStateOf(false) }
    val audioManager = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxMusicVolume = remember { audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var musicVolume by remember { mutableFloatStateOf(audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()) }
    DisposableEffect(context, audioManager) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                musicVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()
            }
        }
        context.contentResolver.registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    LaunchedEffect(audioManager) {
        while (true) {
            val systemVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()
            if (musicVolume != systemVolume) musicVolume = systemVolume
            delay(100)
        }
    }
    var sliderValue by remember(state.positionMs) { mutableFloatStateOf(state.positionMs.toFloat()) }
    var showLyrics by remember(state.songId) { mutableStateOf(false) }
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var artworkPalette by remember(artworkUri) { mutableStateOf<Color?>(null) }
    var appleMotionAvailable by remember(state.songId) { mutableStateOf(false) }
    var artworkExpansion by remember(state.songId) { mutableFloatStateOf(.82f) }
    val artworkScale by animateFloatAsState(if (theme == PlayerTheme.FLUID_MESH) 1f else artworkExpansion, animationSpec = tween(360, easing = FastOutSlowInEasing), label = "playerArtworkExpand")
    // Apple Music: cover scales down slightly when paused, back to full when playing
    val artworkPlayingScale by animateFloatAsState(if (state.isPlaying) 1.0f else 0.92f, animationSpec = tween(380, easing = FastOutSlowInEasing), label = "playerArtworkPlayingScale")
    val coverShadowDp by animateFloatAsState(if (state.isPlaying) 28f else 10f, animationSpec = tween(380), label = "coverShadow")
    LaunchedEffect(state.songId) { artworkExpansion = 1f }
    val isLandscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val accent = artworkPalette ?: MaterialTheme.colorScheme.primary
    val playerInk = when (theme) {
        PlayerTheme.COLOR_BLOCK -> if (accent.luminance() > .52f) Color(0xFF17151A) else Color(0xFFFFF8F0)
        PlayerTheme.MATERIAL_YOU -> MaterialTheme.colorScheme.onSurface
        PlayerTheme.SPOTIFY, PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FLUID_MESH, PlayerTheme.FULL_BLEED_GLASS -> Color.White
        else -> Color.White
    }
    val mainPlayShape = when (theme) {
        PlayerTheme.COLOR_BLOCK -> RoundedCornerShape(26.dp)
        PlayerTheme.MATERIAL_YOU -> RoundedCornerShape(24.dp)
        PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FULL_BLEED_GLASS, PlayerTheme.FLUID_MESH -> RoundedCornerShape(22.dp)
        else -> CircleShape
    }
    val mainPlayColor = when (theme) {
        PlayerTheme.CLASSIC, PlayerTheme.AMOLED -> Color.White
        PlayerTheme.SPOTIFY -> Color.White
        PlayerTheme.COLOR_BLOCK -> playerInk
        PlayerTheme.FULL_BLEED_GLASS, PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FLUID_MESH -> Color.White.copy(alpha = .22f)
        else -> accent
    }
    val mainPlayInk = when (theme) {
        PlayerTheme.CLASSIC, PlayerTheme.AMOLED, PlayerTheme.SPOTIFY -> Color(0xFF101114)
        PlayerTheme.COLOR_BLOCK -> if (accent.luminance() > .52f) Color.White else Color(0xFF17151A)
        PlayerTheme.FULL_BLEED_GLASS, PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FLUID_MESH -> Color.White
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val transportContainer = when (theme) {
        PlayerTheme.MATERIAL_YOU -> Modifier.clip(RoundedCornerShape(28.dp)).background(accent.copy(alpha = .13f))
        PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FULL_BLEED_GLASS, PlayerTheme.FLUID_MESH -> Modifier.clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = .10f)).border(1.dp, Color.White.copy(alpha = .13f), RoundedCornerShape(28.dp))
        PlayerTheme.SPOTIFY -> Modifier.clip(RoundedCornerShape(28.dp)).background(Color.Black.copy(alpha = .16f))
        else -> Modifier
    }
    val rotation = 0f
    val spotifyLyrics by androidx.compose.runtime.produceState(
        initialValue = emptyList<com.beatlyd.playback.LyricLine>(),
        lyricsText,
        state.durationMs,
    ) {
        value = withContext(kotlinx.coroutines.Dispatchers.Default) {
            com.beatlyd.playback.SynchronizedLyrics.parse(lyricsText, state.durationMs)
        }
    }
    val activeSpotifyLyric = spotifyLyrics.getOrNull(
        com.beatlyd.playback.SynchronizedLyrics.activeLineIndex(spotifyLyrics, state.positionMs),
    )?.text.orEmpty()
    val background = when (theme) {
        PlayerTheme.CLASSIC, PlayerTheme.AMOLED -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
        PlayerTheme.COLOR_BLOCK -> Brush.verticalGradient(listOf(accent, accent))
        PlayerTheme.MATERIAL_YOU -> Brush.verticalGradient(listOf(accent.copy(alpha = .36f), MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))
        PlayerTheme.EDITORIAL_BLUR -> Brush.linearGradient(listOf(accent.copy(alpha = 0.48f), MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))
        PlayerTheme.GLOW -> Brush.radialGradient(listOf(accent.copy(alpha = .48f), Color(0xFF242326), Color(0xFF121214)), radius = 1_100f)
        PlayerTheme.FULL_CARD -> Brush.verticalGradient(listOf(Color.Black, Color(0xFF101012)))
        PlayerTheme.GRADIENT_FADE -> Brush.verticalGradient(listOf(accent.copy(alpha = .78f), Color(0xFF19191C), Color(0xFF101012)))
        PlayerTheme.FLUID_MESH -> Brush.sweepGradient(listOf(accent, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary, accent))
        PlayerTheme.FULL_BLEED_GLASS -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))
        PlayerTheme.SPOTIFY -> Brush.verticalGradient(listOf(accent.copy(alpha = .75f), Color(0xFF242326), Color(0xFF111113)))
        else -> Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))
    }
    // Keep artwork and color on a full-bleed layer. Only the controls receive safe insets.
    Box(Modifier.fillMaxSize().background(background)) {
        if (showVideo && theme != PlayerTheme.FLUID_MESH) {
            AppleMotionArtwork(
                artist = state.artist,
                album = state.album,
                fallbackSourceUri = state.sourceUri,
                fallbackArtworkUri = artworkUri,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.42f),
                onMotionAvailability = { appleMotionAvailable = it },
            )
            // Gradient at the bottom of the video band blends the motion artwork into the player background.
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.42f).background(
                    Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background)),
                ),
            )
        }
        if (showVideo && theme == PlayerTheme.FLUID_MESH) {
            AppleMotionArtwork(
                artist = state.artist,
                album = state.album,
                fallbackSourceUri = state.sourceUri,
                fallbackArtworkUri = artworkUri,
                modifier = Modifier.fillMaxSize().alpha(.76f),
                onMotionAvailability = { appleMotionAvailable = it },
            )
            Box(Modifier.fillMaxSize().background(Brush.sweepGradient(listOf(accent.copy(alpha = .24f), MaterialTheme.colorScheme.tertiary.copy(alpha = .11f), MaterialTheme.colorScheme.secondary.copy(alpha = .22f), accent.copy(alpha = .24f)))))
        }
        if (theme in setOf(PlayerTheme.EDITORIAL_BLUR, PlayerTheme.FULL_CARD, PlayerTheme.GRADIENT_FADE, PlayerTheme.FULL_BLEED_GLASS, PlayerTheme.SPOTIFY)) {
            SongArtwork(
                state.sourceUri,
                artworkUri,
                Modifier.fillMaxSize().blur(if (theme == PlayerTheme.EDITORIAL_BLUR) 28.dp else 22.dp).alpha(if (theme == PlayerTheme.GRADIENT_FADE) .24f else .30f),
                onPalette = { artworkPalette = it },
                blurredBackground = true,
            )
        }
        if (theme == PlayerTheme.GRADIENT_FADE) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF111113).copy(alpha = .78f), Color(0xFF111113)))))
        if (theme == PlayerTheme.FULL_CARD) Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.57f), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), color = Color(0xFF171719).copy(alpha = .96f)) { }
        CompositionLocalProvider(LocalContentColor provides playerInk) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 18.dp, vertical = 10.dp)) {
        if (isLandscape) {
            Row(Modifier.fillMaxSize().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(0.9f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (showBackButton) IconButton(onClick = onBack) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Desplegar reproductor") }
                        Text(theme.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(6.dp), contentAlignment = Alignment.Center) {
                        val styleScale = if (theme == PlayerTheme.CLASSIC) .72f else coverSizePercent / 100f
                        val coverSide = minOf(maxWidth * styleScale, maxHeight * .88f, 440.dp)
                        if (theme == PlayerTheme.GLOW) Box(Modifier.size(coverSide * 1.16f).background(Brush.radialGradient(listOf(accent.copy(alpha = .48f), accent.copy(alpha = .16f), Color.Transparent)), CircleShape).blur(24.dp))
                        if (theme != PlayerTheme.FLUID_MESH || !appleMotionAvailable) {
                            val swipe = if (theme == PlayerTheme.FLUID_MESH) Modifier else Modifier.playerArtworkSwipe(state.songId, onPrevious, onNext)
                            SongArtwork(state.sourceUri, artworkUri, Modifier.size(coverSide).scale(artworkScale * artworkPlayingScale).shadow(coverShadowDp.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).then(swipe), onPalette = { artworkPalette = it })
                        }
                    }
                }
                Column(Modifier.weight(1.1f).fillMaxHeight().padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("REPRODUCIENDO", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(state.title, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoAlbum), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip)
                    Text(state.artist, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoArtist), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip)
                    if (showLyrics) LyricsPanel(lyricsText, state.positionMs, state.durationMs, state.isPlaying, onSeek, lyricsLookupRunning, onFindLyrics, onSaveLyrics, Modifier.fillMaxWidth().weight(1f))
                    else Spacer(Modifier.weight(1f))
                    if (showVolumeSlider) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.VolumeDown, contentDescription = "Bajar volumen", tint = accent, modifier = Modifier.clickable { musicVolume = (musicVolume - 1f).coerceAtLeast(0f); audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, musicVolume.toInt(), 0) }.padding(5.dp))
                        ThinVolumeSlider(musicVolume, maxMusicVolume.toFloat(), accent, Modifier.weight(1f)) { value -> musicVolume = value; audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, value.toInt(), 0) }
                        Icon(Icons.Outlined.VolumeUp, contentDescription = "Subir volumen", tint = accent, modifier = Modifier.clickable { musicVolume = (musicVolume + 1f).coerceAtMost(maxMusicVolume.toFloat()); audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, musicVolume.toInt(), 0) }.padding(5.dp))
                    }
                    PlayerProgressBar(state.positionMs, state.durationMs, state.isPlaying, onSeek, accent, theme)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(sliderValue.toLong()), style = MaterialTheme.typography.labelSmall)
                        Text(if (showTotalDuration) formatDuration(state.durationMs) else "-${formatDuration((state.durationMs - sliderValue.toLong()).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.clickable { showTotalDuration = !showTotalDuration })
                    }
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                        Box(Modifier.size(48.dp).combinedClickable(onClick = onPrevious, onLongClick = { onSeek((state.positionMs - 8_000L).coerceAtLeast(0L)) }), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.SkipPrevious, contentDescription = "Anterior", tint = accent, modifier = Modifier.size(30.dp)) }
                        Surface(shape = mainPlayShape, color = mainPlayColor, modifier = Modifier.size(if (theme == PlayerTheme.MATERIAL_YOU) 68.dp else if (theme == PlayerTheme.COLOR_BLOCK) 76.dp else 60.dp).clickable(onClick = onToggle)) {
                            Box(contentAlignment = Alignment.Center) { AnimatedContent(targetState = state.isPlaying, label = "playPauseMorphLandscape") { playing -> Icon(if (playing) Icons.Outlined.PauseCircleOutline else Icons.Outlined.PlayCircleOutline, contentDescription = if (playing) "Pausar" else "Reproducir", tint = mainPlayInk, modifier = Modifier.size(34.dp)) } }
                        }
                        Box(Modifier.size(48.dp).combinedClickable(onClick = onNext, onLongClick = { onSeek((state.positionMs + 8_000L).coerceAtMost(state.durationMs)) }), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.SkipNext, contentDescription = "Siguiente", tint = accent, modifier = Modifier.size(30.dp)) }
                    }
                    Row(Modifier.fillMaxWidth().then(transportContainer).padding(horizontal = 6.dp, vertical = 4.dp).padding(bottom = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCycleRepeat) { Icon(if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, contentDescription = "Cambiar modo de repetición", tint = if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.onSurfaceVariant else accent) }
                        IconButton(onClick = onToggleFavorite) { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = if (isFavorite) "Quitar de me gusta" else "Me gusta", tint = if (isFavorite) MaterialTheme.colorScheme.error else accent) }
                        IconButton(onClick = onOpenSleepTimer) { Icon(Icons.Outlined.Bedtime, contentDescription = "Temporizador para dormir", tint = accent) }
                        IconButton(onClick = { showLyrics = !showLyrics }) { Icon(Icons.Outlined.MusicNote, contentDescription = if (showLyrics) "Ocultar letras" else "Mostrar letras", tint = if (showLyrics) accent else MaterialTheme.colorScheme.onSurfaceVariant) }
                        Box {
                            IconButton(onClick = { onMoreMenuChange(true) }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Más opciones", tint = accent) }
                        }
                    }
                }
            }
        } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showBackButton) IconButton(onClick = onBack) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Desplegar reproductor") }
                Text("REPRODUCIENDO", modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(48.dp))
            }
            if (showLyrics) {
                Spacer(Modifier.weight(0.25f))
                LyricsPanel(lyricsText, state.positionMs, state.durationMs, state.isPlaying, onSeek, lyricsLookupRunning, onFindLyrics, onSaveLyrics, Modifier.fillMaxWidth().weight(1.5f))
                Spacer(Modifier.height(12.dp))
            } else {
                Spacer(Modifier.weight(.2f))
                BoxWithConstraints(Modifier.weight(1.48f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val styleScale = if (theme == PlayerTheme.CLASSIC) .72f else coverSizePercent / 100f
                    val coverSide = minOf(maxWidth * styleScale, maxHeight * .94f, 520.dp)
                    val coverRadius = when (theme) { PlayerTheme.COLOR_BLOCK, PlayerTheme.SPOTIFY, PlayerTheme.FULL_BLEED_GLASS -> 18.dp; PlayerTheme.MATERIAL_YOU -> 38.dp; else -> 30.dp }
                    if (theme != PlayerTheme.FLUID_MESH || !appleMotionAvailable) {
                        val staticFluidArtwork = theme == PlayerTheme.FLUID_MESH
                        val motion = if (staticFluidArtwork) Modifier else Modifier.rotate(rotation / 30f).playerArtworkSwipe(state.songId, onPrevious, onNext)
                        Box(Modifier.offset(y = (-10).dp).size(coverSide).scale(artworkScale * artworkPlayingScale).shadow(coverShadowDp.dp, RoundedCornerShape(coverRadius)).clip(RoundedCornerShape(coverRadius)).then(motion)) {
                            SongArtwork(state.sourceUri, artworkUri, Modifier.fillMaxSize().clip(RoundedCornerShape(coverRadius)), onPalette = { artworkPalette = it })
                        }
                    }
                    if (theme == PlayerTheme.GLOW) Box(Modifier.size(coverSide * .92f).background(Brush.radialGradient(listOf(accent.copy(alpha = .35f), accent.copy(alpha = .10f), Color.Transparent)), CircleShape).blur(22.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(state.title, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoAlbum), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip)
                    Text(state.artist, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoArtist), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip)
                }
            }
            Spacer(Modifier.height(6.dp))
            if (theme == PlayerTheme.SPOTIFY && activeSpotifyLyric.isNotBlank()) {
                androidx.compose.animation.AnimatedContent(
                    targetState = activeSpotifyLyric,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 5.dp).heightIn(min = 35.dp, max = 54.dp),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "spotifyCurrentLyric",
                ) { line ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(3.dp).height(25.dp).clip(CircleShape).background(accent))
                        Text(line, Modifier.padding(start = 9.dp), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .94f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            PlayerProgressBar(state.positionMs, state.durationMs, state.isPlaying, onSeek, accent, theme)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(sliderValue.toLong()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (showTotalDuration) formatDuration(state.durationMs) else "-${formatDuration((state.durationMs - sliderValue.toLong()).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { showTotalDuration = !showTotalDuration })
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().then(transportContainer).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) { Icon(Icons.Outlined.SkipPrevious, contentDescription = "Anterior", tint = accent, modifier = Modifier.size(32.dp)) }
                Surface(shape = mainPlayShape, color = mainPlayColor, modifier = Modifier.size(if (theme == PlayerTheme.MATERIAL_YOU) 84.dp else if (theme == PlayerTheme.COLOR_BLOCK) 92.dp else 72.dp).clickable(onClick = onToggle)) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(targetState = state.isPlaying, label = "playPauseMorph") { playing ->
                            Icon(if (playing) Icons.Outlined.PauseCircleOutline else Icons.Outlined.PlayCircleOutline, contentDescription = if (playing) "Pausar" else "Reproducir", tint = mainPlayInk, modifier = Modifier.size(38.dp))
                        }
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) { Icon(Icons.Outlined.SkipNext, contentDescription = "Siguiente", tint = accent, modifier = Modifier.size(32.dp)) }
            }
            if (showVolumeSlider) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.VolumeDown, contentDescription = "Bajar volumen", tint = accent, modifier = Modifier.clickable { musicVolume = (musicVolume - 1f).coerceAtLeast(0f); audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, musicVolume.toInt(), 0) }.padding(5.dp))
                ThinVolumeSlider(musicVolume, maxMusicVolume.toFloat(), accent, Modifier.weight(1f)) { value -> musicVolume = value; audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, value.toInt(), 0) }
                Icon(Icons.Outlined.VolumeUp, contentDescription = "Subir volumen", tint = accent, modifier = Modifier.clickable { musicVolume = (musicVolume + 1f).coerceAtMost(maxMusicVolume.toFloat()); audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, musicVolume.toInt(), 0) }.padding(5.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCycleRepeat) { Icon(if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, contentDescription = "Cambiar modo de repetición", tint = if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.onSurfaceVariant else accent) }
                IconButton(onClick = onToggleFavorite) { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = if (isFavorite) "Quitar de me gusta" else "Me gusta", tint = if (isFavorite) MaterialTheme.colorScheme.error else accent) }
                IconButton(onClick = onOpenSleepTimer) { Icon(Icons.Outlined.Bedtime, contentDescription = "Temporizador para dormir", tint = accent) }
                        IconButton(onClick = { showLyrics = !showLyrics }) { Icon(Icons.Outlined.MusicNote, contentDescription = if (showLyrics) "Ocultar letras" else "Mostrar letras", tint = if (showLyrics) accent else MaterialTheme.colorScheme.onSurfaceVariant) }
                Box {
                    IconButton(onClick = { onMoreMenuChange(true) }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Más opciones", tint = accent) }
                }
            }
            Spacer(Modifier.weight(0.18f))
        }
        }
        }
    }
    if (moreMenuOpen) ModalBottomSheet(
        onDismissRequest = { onMoreMenuChange(false) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .96f),
        scrimColor = Color.Black.copy(alpha = .48f),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * .78f).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SongArtwork(state.sourceUri, artworkUri, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(state.title, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoAlbum), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Clip)
                    Text(state.artist, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE).clickable(onClick = onGoArtist), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip)
                }
                IconButton(onClick = onToggleFavorite) { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = if (isFavorite) "Quitar de me gusta" else "Me gusta", tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.PlayCircleOutline, "Reproducir a continuación", { onPlayNextCurrent(); onMoreMenuChange(false) })
            PlayerAction(Icons.Outlined.QueueMusic, "Agregar a la cola", { onEnqueueCurrent(); onMoreMenuChange(false) })
            PlayerAction(Icons.Outlined.QueueMusic, "Ver cola de reproducción", { onOpenQueue() })
            PlayerAction(Icons.Outlined.Cast, "Control de Chromecast", { onMoreMenuChange(false); onOpenCastControl() })
            PlayerAction(Icons.Outlined.Bedtime, "Temporizador de reposo", { onMoreMenuChange(false); onOpenSleepTimer() })
            PlayerAction(Icons.Outlined.PlaylistAdd, "Agregar a lista de reproducción", { onMoreMenuChange(false); onAddCurrentToPlaylist() })
            PlayerAction(if (currentIsPinned) Icons.Filled.Favorite else Icons.Outlined.PushPin, if (currentIsPinned) "Quitar fijado al inicio" else "Fijar al inicio", { onPinCurrent(); onMoreMenuChange(false) })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.Album, "Ir al álbum", onClick = { onMoreMenuChange(false); onGoAlbum() })
            PlayerAction(Icons.Outlined.PersonOutline, "Ir al artista", onClick = { onMoreMenuChange(false); onGoArtist() })
            PlayerAction(Icons.Outlined.PeopleOutline, "Ver artista del álbum", onClick = { onMoreMenuChange(false); onGoArtist() })
            PlayerAction(Icons.Outlined.FolderOpen, "Ir a la carpeta", onClick = { onMoreMenuChange(false); detailsDialogOpen = true })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(Icons.Outlined.Edit, "Editar información", { onMoreMenuChange(false); onEditCurrentSong() })
            PlayerAction(Icons.Outlined.MusicNote, "Editar letras", { onMoreMenuChange(false); showLyrics = true })
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 7.dp))
            PlayerAction(if (currentIsBlacklisted) Icons.Outlined.LibraryAddCheck else Icons.Outlined.Block, if (currentIsBlacklisted) "Quitar de lista negra" else "Lista negra", { onBlacklistCurrent(); onMoreMenuChange(false) })
            PlayerAction(Icons.Outlined.Info, "Detalles", onClick = { onMoreMenuChange(false); detailsDialogOpen = true })
            PlayerAction(Icons.Outlined.Share, "Compartir", { onMoreMenuChange(false); onShareCurrent() })
            PlayerAction(Icons.Outlined.DeleteOutline, "Eliminar del dispositivo", { onMoreMenuChange(false); onDeleteCurrent() }, tint = MaterialTheme.colorScheme.error)
        }
    }
    if (detailsDialogOpen) AlertDialog(
        onDismissRequest = { detailsDialogOpen = false },
        title = { Text("Detalles de la canción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Título: ${state.title}")
                Text("Artista: ${state.artist}")
                Text("Álbum: ${state.album.ifBlank { "Sin álbum" }}")
                Text("Duración: ${formatDuration(state.durationMs)}")
                Text("Archivo: ${state.sourceUri?.let { Uri.parse(it).lastPathSegment } ?: "No disponible"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { detailsDialogOpen = false }) { Text("Cerrar") } },
    )
}

private fun Modifier.playerArtworkSwipe(songId: Long?, onPrevious: () -> Unit, onNext: () -> Unit): Modifier = pointerInput(songId) {
    var horizontalDistance = 0f
    val threshold = 72.dp.toPx()
    detectHorizontalDragGestures(
        onHorizontalDrag = { change, dragAmount ->
            horizontalDistance += dragAmount
            if (horizontalDistance <= -threshold) {
                onNext()
                horizontalDistance = 0f
            } else if (horizontalDistance >= threshold) {
                onPrevious()
                horizontalDistance = 0f
            }
            change.consume()
        },
        onDragEnd = { horizontalDistance = 0f },
        onDragCancel = { horizontalDistance = 0f },
    )
}

@Composable
private fun ThinVolumeSlider(value: Float, maxValue: Float, tint: Color, modifier: Modifier = Modifier, onValueChange: (Float) -> Unit) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = .24f)
    Canvas(
        modifier = modifier.height(24.dp).pointerInput(maxValue) {
            detectTapGestures { onValueChange((it.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * maxValue) }
        }.pointerInput(maxValue) {
            detectDragGestures(
                onDragStart = { onValueChange((it.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * maxValue) },
            ) { change, _ ->
                onValueChange((change.position.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * maxValue)
                change.consume()
            }
        },
    ) {
        val cy = size.height / 2f
        val fraction = (value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val x = size.width * fraction
        drawLine(track, Offset(4.dp.toPx(), cy), Offset(size.width - 4.dp.toPx(), cy), 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(tint, Offset(4.dp.toPx(), cy), Offset(x.coerceAtLeast(4.dp.toPx()), cy), 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(tint, 4.dp.toPx(), Offset(x.coerceIn(4.dp.toPx(), (size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx())), cy))
    }
}

@Composable
private fun PlayerProgressBar(positionMs: Long, durationMs: Long, isPlaying: Boolean, onSeek: (Long) -> Unit, themeAccent: Color? = null, style: PlayerTheme? = null) {
    val duration = durationMs.coerceAtLeast(1L)
    var renderedPositionMs by remember(durationMs) { mutableLongStateOf(positionMs) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableLongStateOf(positionMs) }
    LaunchedEffect(positionMs, isPlaying, duration) {
        if (!isPlaying || isDragging) {
            renderedPositionMs = positionMs.coerceIn(0L, duration)
            return@LaunchedEffect
        }
        val anchorNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            renderedPositionMs = (positionMs + (frameNanos - anchorNanos) / 1_000_000L).coerceIn(0L, duration)
        }
    }
    val displayMs = if (isDragging) dragPositionMs else renderedPositionMs
    val progress = (displayMs.toFloat() / duration).coerceIn(0f, 1f)
    val accent = themeAccent ?: MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurface.copy(alpha = .18f)
    // Bar thickens when the user is dragging (Apple Music interaction pattern)
    val barThickness by animateFloatAsState(
        targetValue = if (isDragging) (if (style == PlayerTheme.MATERIAL_YOU) 9f else 7f) else (if (style == PlayerTheme.MATERIAL_YOU) 5f else 3f),
        animationSpec = tween(160),
        label = "progressBarThickness",
    )
    val thumbRadius by animateFloatAsState(
        targetValue = if (isDragging) 8f else 5f,
        animationSpec = tween(160),
        label = "progressThumbRadius",
    )
    val phase = (renderedPositionMs.toFloat() / 2_000f) * (Math.PI * 2f).toFloat()
    Canvas(
        Modifier.fillMaxWidth().height(if (style == PlayerTheme.MATERIAL_YOU) 46.dp else 34.dp).clipToBounds()
            .pointerInput(duration) {
                // Tap seeks instantly
                detectTapGestures { tap ->
                    val seekMs = (duration * (tap.x / size.width).coerceIn(0f, 1f)).toLong()
                    dragPositionMs = seekMs
                    onSeek(seekMs)
                }
            }
            .pointerInput(duration) {
                // Drag: thickens bar and seeks on release
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false; onSeek(dragPositionMs) },
                    onDragCancel = { isDragging = false },
                ) { change, _ ->
                    dragPositionMs = (duration * (change.position.x / size.width).coerceIn(0f, 1f)).toLong()
                    change.consume()
                }
            },
    ) {
        if (!isPlaying || isDragging) {
            val y = size.height / 2f
            drawLine(inactive, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = barThickness.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(accent, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width * progress, y), strokeWidth = barThickness.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(accent, radius = thumbRadius.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * progress, y))
        } else {
            val centerY = size.height / 2f
            val guidePaint = inactive.copy(alpha = .22f)
            val guideY = centerY + 11.dp.toPx()
            drawLine(guidePaint, androidx.compose.ui.geometry.Offset(0f, guideY), androidx.compose.ui.geometry.Offset(size.width, guideY), strokeWidth = 1.dp.toPx())
            for (mark in 1..3) {
                val x = size.width * mark / 4f
                drawLine(guidePaint, androidx.compose.ui.geometry.Offset(x, guideY - 2.dp.toPx()), androidx.compose.ui.geometry.Offset(x, guideY + 2.dp.toPx()), strokeWidth = 1.dp.toPx())
            }
            val wavePath = Path().apply {
                val samples = (size.width / 2.dp.toPx()).toInt().coerceIn(128, 360)
                for (index in 0..samples) {
                    val x = size.width * index / samples
                    val envelope = .54f + .46f * kotlin.math.abs(kotlin.math.sin(index * .038f))
                    val y = centerY + kotlin.math.sin(index * .12f + phase) * (4.dp.toPx() * envelope)
                    if (index == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            val waveStroke = Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawPath(wavePath, inactive, style = waveStroke)
            drawContext.canvas.save()
            drawContext.canvas.clipRect(0f, 0f, size.width * progress, size.height)
            drawPath(wavePath, accent, style = waveStroke)
            drawContext.canvas.restore()
        }
    }
}

@Composable
private fun LyricsPanel(
    lyricsText: String?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    lookupRunning: Boolean,
    onFindLyrics: () -> Unit,
    onSaveLyrics: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorOpen by remember { mutableStateOf(false) }
    var editedLyrics by remember(lyricsText) { mutableStateOf(lyricsText.orEmpty()) }
    if (editorOpen) {
        AlertDialog(
            onDismissRequest = { editorOpen = false },
            title = { Text("Editar letras") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editedLyrics = shiftLyricsOffset(editedLyrics, -500L) }) { Text("-0.5s") }
                        OutlinedButton(onClick = { editedLyrics = shiftLyricsOffset(editedLyrics, 500L) }) { Text("+0.5s") }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(onClick = { onFindLyrics(); }, enabled = !lookupRunning) {
                            if (lookupRunning) BeatlydLoadingIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Outlined.ManageSearch, contentDescription = null)
                            Text("  Buscar")
                        }
                    }
                    TextField(
                        value = editedLyrics,
                        onValueChange = { editedLyrics = it },
                        modifier = Modifier.fillMaxWidth().height(280.dp),
                        placeholder = { Text("Pega texto o líneas LRC con marcas de tiempo [mm:ss.xx]") },
                        minLines = 8,
                        maxLines = 16,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { onSaveLyrics(editedLyrics); editorOpen = false }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { editorOpen = false }) { Text("Cancelar") } },
        )
    }
    val parsedLyrics = remember(lyricsText, durationMs) { AccompanistLyricsParser.parse(lyricsText, durationMs) }
    val smoothPosState = rememberSmoothPlaybackPositionMs(positionMs, durationMs, isPlaying)
    val listState = remember(parsedLyrics) { androidx.compose.foundation.lazy.LazyListState() }
    if (parsedLyrics.lines.isEmpty()) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text("No hay letras locales para esta pista", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Busca letras en LRCLIB o edítalas en formato LRC", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                FilledTonalButton(onClick = onFindLyrics, enabled = !lookupRunning) {
                    if (lookupRunning) BeatlydLoadingIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Outlined.ManageSearch, contentDescription = null)
                    Text("  Buscar en línea")
                }
                OutlinedButton(onClick = { editorOpen = true }) { Text("Editar") }
            }
        }
        return
    }
    Column(modifier, horizontalAlignment = Alignment.Start) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onFindLyrics, enabled = !lookupRunning) { Text(if (lookupRunning) "Buscando…" else "Buscar otra letra") }
            TextButton(onClick = { editedLyrics = lyricsText.orEmpty(); editorOpen = true }) { Text("Editar") }
        }
        AccompanistKaraokeLyricsView(
            lyrics = parsedLyrics,
            currentPositionMs = { smoothPosState.value },
            onSeekMs = onSeek,
            listState = listState,
            textColor = MaterialTheme.colorScheme.onSurface,
            blendMode = androidx.compose.ui.graphics.BlendMode.SrcOver,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun ScanProgressDialog(scanState: LibraryScanState, onCancel: () -> Unit) {
    val total = scanState.progress.total
    val processed = scanState.progress.processed
    val progress = if (total > 0) (processed.toFloat() / total).coerceIn(0f, 1f) else 0f
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Analizando tu música", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("Beatlyd está recorriendo las carpetas de audio del dispositivo.", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(scanState.progress.currentFolder, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (total > 0) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("${formatCount(processed)} de ${formatCount(total)} pistas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    BeatlydLoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(34.dp))
                    Text("${formatCount(processed)} pistas · total por determinar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {},
        dismissButton = { OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(14.dp)) { Text("Cancelar") } },
    )
}

private fun formatCount(value: Int): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

/** Shifts all LRC timestamps in [text] by [deltaMs] milliseconds, clamped to a minimum of 0. */
private fun shiftLyricsOffset(text: String, deltaMs: Long): String {
    val timeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    return timeRegex.replace(text) { match ->
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        val fraction = match.groupValues[3]
        val millis = when (fraction.length) {
            1 -> fraction.toLongOrNull()?.times(100L) ?: 0L
            2 -> fraction.toLongOrNull()?.times(10L) ?: 0L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        val newMs = (minutes * 60_000L + seconds * 1_000L + millis + deltaMs).coerceAtLeast(0L)
        val newMinutes = newMs / 60_000L
        val newSeconds = (newMs % 60_000L) / 1_000L
        val newMillis = newMs % 1_000L
        "[%02d:%02d.%03d]".format(newMinutes, newSeconds, newMillis)
    }
}

private fun primaryStorageInitialUri(): Uri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3A")

private fun albumArtworkUri(albumId: Long): String = "content://media/external/audio/albumart/$albumId"

private suspend fun copySongToRingtones(context: android.content.Context, song: Song): Uri? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
    val source = Uri.parse(song.contentUri)
    val extension = when (song.mimeType?.lowercase()) {
        "audio/mpeg" -> "mp3"
        "audio/mp4", "audio/aac" -> "m4a"
        "audio/flac" -> "flac"
        "audio/ogg", "audio/opus" -> "ogg"
        "audio/wav", "audio/x-wav" -> "wav"
        else -> "audio"
    }
    val safeTitle = song.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80).ifBlank { "Beatlyd ringtone" }
    val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Audio.Media.DISPLAY_NAME, "$safeTitle.$extension")
        put(android.provider.MediaStore.Audio.Media.MIME_TYPE, song.mimeType ?: "audio/*")
        put(android.provider.MediaStore.Audio.Media.IS_RINGTONE, 1)
        put(android.provider.MediaStore.Audio.Media.IS_MUSIC, 0)
        put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_RINGTONES)
    }
    val target = runCatching { context.contentResolver.insert(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull() ?: return@withContext null
    val copied = runCatching {
        val input = context.contentResolver.openInputStream(source) ?: error("No se pudo leer la canción")
        val output = context.contentResolver.openOutputStream(target, "w") ?: error("No se pudo guardar el tono")
        input.use { stream -> output.use { sink -> stream.copyTo(sink) } }
        true
    }.getOrDefault(false)
    if (copied) target else {
        runCatching { context.contentResolver.delete(target, null, null) }
        null
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0) / 1_000
    return "%d:%02d".format(Locale.getDefault(), totalSeconds / 60, totalSeconds % 60)
}

private fun shareAudioFile(context: android.content.Context, song: Song) {
    val uri = Uri.parse(song.contentUri)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = song.mimeType ?: "audio/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artistDisplay} · Beatlyd")
        clipData = android.content.ClipData.newUri(context.contentResolver, song.title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Compartir ${song.title}")) }
}

private fun formatAlbumDuration(durationMs: Long): String {
    val totalMinutes = durationMs.coerceAtLeast(0L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours ${if (hours == 1L) "hora" else "horas"} $minutes min"
        hours > 0L -> "$hours ${if (hours == 1L) "hora" else "horas"}"
        else -> "$minutes min"
    }
}

private fun formatFileSize(bytes: Long): String {
    val units = listOf("B", "KB", "MB", "GB")
    var amount = bytes.toDouble()
    var index = 0
    while (amount >= 1024.0 && index < units.lastIndex) { amount /= 1024.0; index++ }
    return "%.1f %s".format(Locale.getDefault(), amount, units[index])
}

private fun formatTimestamp(epochMs: Long): String = if (epochMs <= 0L) "No disponible" else
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, Locale.getDefault()).format(java.util.Date(epochMs))

private fun qualityLabel(info: TrackTechnicalInfo): String {
    val lossless = info.mimeType.orEmpty().lowercase(Locale.ROOT).let { mime ->
        mime.contains("flac") || mime.contains("alac") || mime.contains("wav") || mime.contains("aiff") || mime.contains("ape") || mime.contains("pcm")
    }
    return when {
        info.sampleRateHz != null && info.sampleRateHz >= 88_200 -> "Alta frecuencia · ${info.sampleRateHz / 1_000.0} kHz${if (lossless) " · sin pérdida" else ""}"
        lossless -> "Sin pérdida"
        info.bitrateKbps != null -> "Con pérdida · ${info.bitrateKbps} kbps"
        else -> "No identificada"
    }
}

private fun formatListeningTime(durationMs: Long): String {
    val totalMinutes = durationMs.coerceAtLeast(0L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0) "${hours} h ${minutes} min" else "$minutes min"
}



@Composable
private fun DetailSection(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(6.dp)) { content() }
    }
}

@Composable
private fun DetailField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RawPcmSettings() {
    val context = LocalContext.current
    var format by remember { mutableStateOf(com.beatlyd.playback.RawPcmFormat.read(context)) }
    fun save(value: com.beatlyd.playback.RawPcmFormat) {
        format = value
        com.beatlyd.playback.RawPcmFormat.save(context, value)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Audio PCM RAW", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Define cómo interpretar archivos RAW sin cabecera. Se asume PCM entero de orden little-endian. Los cambios se aplican al volver a abrir la pista.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Frecuencia de muestreo", style = MaterialTheme.typography.labelLarge)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(22050, 44100, 48000, 96000, 192000).forEach { rate ->
                androidx.compose.material3.FilterChip(selected = format.rate == rate,
                    onClick = { save(format.copy(rate = rate)) }, label = { Text("${rate / 1000.0} kHz") })
            }
        }
        Text("Canales", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "Mono", 2 to "Estéreo").forEach { (channels, label) ->
                androidx.compose.material3.FilterChip(selected = format.channels == channels,
                    onClick = { save(format.copy(channels = channels)) }, label = { Text(label) })
            }
        }
        Text("Profundidad", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(16, 24, 32).forEach { bits ->
                androidx.compose.material3.FilterChip(selected = format.bits == bits,
                    onClick = { save(format.copy(bits = bits)) }, label = { Text("$bits bit") })
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun CastReceiverSettings() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val provider = com.beatlyd.playback.BeatlydCastOptionsProvider
    var id by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(provider.receiverApplicationId(context))
    }
    var saved by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        Text("Receptor de Cast", style = MaterialTheme.typography.titleMedium)
        Text("Para mostrar Beatlyd en el televisor se necesita el ID de un receptor registrado con ese nombre. Reinicia la app después de cambiarlo.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.OutlinedTextField(
            value = id, onValueChange = { id = it.uppercase(java.util.Locale.ROOT).take(8); saved = false },
            label = { Text("ID del receptor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Button(
                onClick = { provider.saveReceiverApplicationId(context, id); saved = true },
                enabled = id.matches(Regex("[0-9A-F]{8}"))) { Text("Guardar") }
            androidx.compose.material3.TextButton(onClick = {
                id = com.beatlyd.playback.BeatlydCastOptionsProvider.RECEIVER_APPLICATION_ID
                provider.saveReceiverApplicationId(context, id)
                saved = true
            }) { Text("Restablecer") }
        }
        if (saved) Text("Guardado. Cierra y vuelve a abrir Beatlyd.")
    }
}
