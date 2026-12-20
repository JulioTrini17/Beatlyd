package com.beatlyd.playback

import android.app.Application
import android.content.Context
import android.content.ComponentName
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Metadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.beatlyd.domain.model.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackUiState(
    val songId: Long? = null,
    val transitionSequence: Long = 0,
    val title: String = "Nada se está reproduciendo",
    val artist: String = "Elige una canción de tu biblioteca",
    val album: String = "",
    val artworkUri: String? = null,
    val sourceUri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val hasQueue: Boolean = false,
    val queueItemCount: Int = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val sourceLabel: String = "",
    val sourceName: String = "",
)

@UnstableApi
class PlaybackViewModel(application: Application) : AndroidViewModel(application) {
    private val beatlydNotificationArtwork: ByteArray by lazy {
        val drawable = androidx.core.content.ContextCompat.getDrawable(application, com.beatlyd.R.drawable.ic_launcher)
        val bitmap = android.graphics.Bitmap.createBitmap(384, 384, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        drawable?.setBounds(0, 0, canvas.width, canvas.height)
        drawable?.draw(canvas)
        java.io.ByteArrayOutputStream().use { output ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
            bitmap.recycle()
            output.toByteArray()
        }
    }
    val audioSessionId: Int get() = controller?.audioSessionId ?: 0
    private val settingsStore = PlayerSettingsStore(application)
    val settings = settingsStore.settings
    private val mutableState = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = mutableState.asStateFlow()
    // Library screens only need track and control changes. Playback progress is
    // observed separately by the player and its progress indicator.
    val summaryState = state.map { it.copy(positionMs = 0L) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlaybackUiState())
    private val mutableEmbeddedLyrics = MutableStateFlow<Pair<Long, String>?>(null)
    val embeddedLyrics: StateFlow<Pair<Long, String>?> = mutableEmbeddedLyrics.asStateFlow()
    private var controller: MediaController? = null
    private var connection: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    private var pendingQueue: Pair<List<Song>, Long>? = null
    private var pendingExternalUri: Uri? = null
    private var queuedSongs: List<Song> = emptyList()
    private var currentSourceLabel: String = ""
    private var currentSourceName: String = ""
    private var queueBuildJob: Job? = null
    private var ticker: Job? = null
    private var transitionSequence = 0L

    private var syltJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mutableEmbeddedLyrics.value = null
            syltJob?.cancel()
            val songId = mediaItem?.mediaId?.substringBefore('#')?.toLongOrNull() ?: return
            transitionSequence++
            val sourceUri = mediaItem.localConfiguration?.uri ?: return
            syltJob = viewModelScope.launch {
                val sylt = withContext(Dispatchers.IO) {
                    com.beatlyd.data.local.EmbeddedAudioTagReader.readSynchronizedLyrics(getApplication(), sourceUri)
                }
                if (!sylt.isNullOrBlank() && controller?.currentMediaItem?.mediaId?.substringBefore('#')?.toLongOrNull() == songId) {
                    mutableEmbeddedLyrics.value = songId to sylt
                }
            }
        }
        override fun onMetadata(metadata: Metadata) {
            val songId = controller?.currentMediaItem?.mediaId?.substringBefore('#')?.toLongOrNull() ?: return
            extractLyrics(metadata)?.let { lyrics ->
                if (mutableEmbeddedLyrics.value?.first != songId) {
                    mutableEmbeddedLyrics.value = songId to lyrics
                }
            }
        }
    }

    private fun extractLyrics(metadata: Metadata): String? {
        val found = (0 until metadata.length()).mapNotNull { index ->
            val entry = metadata[index]
            fun value(name: String): Any? = runCatching { entry.javaClass.getField(name).get(entry) }.getOrNull()
                ?: runCatching { entry.javaClass.getMethod("get${name.replaceFirstChar(Char::uppercase)}").invoke(entry) }.getOrNull()
            fun property(vararg names: String): String? = names.firstNotNullOfOrNull { name ->
                value(name)?.toString()?.takeIf(String::isNotBlank)
            }
            val id = property("id", "key").orEmpty()
            val description = property("description").orEmpty()
            val text = property("text", "value", "lyrics", "lyricText")?.trim().orEmpty()
            val synchronizedLines = (value("synchronizedLyrics") as? Iterable<*>)?.mapNotNull { line ->
                if (line == null) return@mapNotNull null
                val time = runCatching { line.javaClass.getField("timestampMs").get(line) as Number }.getOrNull()?.toLong()
                    ?: runCatching { line.javaClass.getMethod("getTimestampMs").invoke(line) as Number }.getOrNull()?.toLong()
                    ?: return@mapNotNull null
                val lineText = runCatching { line.javaClass.getField("text").get(line)?.toString() }.getOrNull()
                    ?: runCatching { line.javaClass.getMethod("getText").invoke(line)?.toString() }.getOrNull()
                    ?: return@mapNotNull null
                "[${time / 60_000}:${((time % 60_000) / 1_000).toString().padStart(2, '0')}.${((time % 1_000) / 10).toString().padStart(2, '0')}]$lineText"
            }?.joinToString("\n").orEmpty()
            val isVorbis = entry.javaClass.simpleName.contains("VorbisComment", ignoreCase = true)
            val lyricFrame = id.contains("LYRIC", ignoreCase = true) || description.contains("lyric", ignoreCase = true) || entry.javaClass.simpleName.contains("lyric", ignoreCase = true)
            val likelyUnsyncedLyrics = id.equals("COMM", true) && text.length > 120 && ('\n' in text || '\r' in text)
            val content = synchronizedLines.takeIf { it.isNotBlank() } ?: text
            content.takeIf { it.isNotBlank() && (isVorbis && id.contains("LYRIC", true) || lyricFrame || likelyUnsyncedLyrics) }
        }
        return found.firstOrNull()
    }

    init {
        val token = SessionToken(application, ComponentName(application, BeatlydPlaybackService::class.java))
        val future = MediaController.Builder(application, token).buildAsync()
        connection = future
        future.addListener({
            runCatching { future.get() }.onSuccess { mediaController ->
                controller = mediaController
                mediaController.addListener(playerListener)
                publish(mediaController)
                pendingQueue?.let { (songs, selectedId) -> playQueue(songs, selectedId) }
                pendingQueue = null
                pendingExternalUri?.let(::playExternalAudio)
                pendingExternalUri = null
                ticker = viewModelScope.launch {
                    while (isActive) {
                        controller?.let(::publish)
                        delay(if (controller?.isPlaying == true) 250L else 1000L)
                    }
                }
            }
        }, application.mainExecutor)
    }

    fun play(song: Song) = playQueue(listOf(song), song.id)

    fun playQueue(
        songs: List<Song>,
        selectedSongId: Long,
        sourceLabel: String = "",
        sourceName: String = "",
    ) {
        if (songs.isEmpty()) return
        currentSourceLabel = sourceLabel
        currentSourceName = sourceName
        val player = controller
        if (player == null) {
            queuedSongs = songs
            pendingQueue = songs to selectedSongId
            return
        }
        queueBuildJob?.cancel()
        // Expose the full queue immediately; the player still fills its Media3 timeline in batches.
        queuedSongs = songs
        queueBuildJob = viewModelScope.launch {
            // Start with a small window around the selected track. Large playlists can exceed
            // controller transaction limits and delay the first audible sample.
            val selectedIndex = withContext(Dispatchers.Default) {
                songs.indexOfFirst { it.id == selectedSongId }.coerceAtLeast(0)
            }
            val remote = player.deviceInfo.playbackType == androidx.media3.common.DeviceInfo.PLAYBACK_TYPE_REMOTE
            val start = (selectedIndex - if (remote) 2 else 20).coerceAtLeast(0)
            val end = (start + if (remote) 8 else 50).coerceAtMost(songs.size)
            val first = songs.subList(start, end)
            val firstItems = withContext(Dispatchers.Default) { first.map(::toMediaItem) }
            if (controller !== player) return@launch
            player.setMediaItems(firstItems, selectedIndex - start, 0L)
            player.prepare()
            player.play()

            var before = start
            while (before > 0) {
                val from = (before - if (remote) 5 else 250).coerceAtLeast(0)
                val batch = songs.subList(from, before)
                val items = withContext(Dispatchers.Default) { batch.map(::toMediaItem) }
                if (controller !== player) return@launch
                player.addMediaItems(0, items)
                before = from
                delay(if (remote) 400L else 16L)
            }
            var after = end
            while (after < songs.size) {
                val to = (after + if (remote) 5 else 250).coerceAtMost(songs.size)
                val batch = songs.subList(after, to)
                val items = withContext(Dispatchers.Default) { batch.map(::toMediaItem) }
                if (controller !== player) return@launch
                player.addMediaItems(items)
                after = to
                delay(if (remote) 400L else 16L)
            }
        }
    }

    fun playExternalAudio(uri: Uri) {
        val player = controller
        if (player == null) {
            pendingQueue = null
            pendingExternalUri = uri
            return
        }
        queueBuildJob?.cancel()
        pendingQueue = null
        pendingExternalUri = null
        queuedSongs = emptyList()
        currentSourceLabel = "REPRODUCIENDO DESDE ARCHIVOS"
        currentSourceName = ""
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val fileName = runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            }.getOrNull()?.substringBeforeLast('.', missingDelimiterValue = "")?.ifBlank { null }
                ?: uri.lastPathSegment?.substringBeforeLast('.')?.takeIf(String::isNotBlank)
                ?: "Audio externo"
            val mime = context.contentResolver.getType(uri)
            val item = MediaItem.Builder()
                .setUri(uri)
                .setMediaId("external:${uri}")
                .setMediaMetadata(MediaMetadata.Builder().setTitle(fileName).setArtist("Archivo externo").build())
                .apply { mime?.let { setMimeType(it) } }
                .build()
            withContext(Dispatchers.Main) {
                if (controller === player) {
                    player.setMediaItem(item)
                    player.prepare()
                    player.play()
                }
            }
        }
    }

    fun addToQueue(songs: List<Song>, playNext: Boolean) {
        val player = controller ?: return
        if (songs.isEmpty()) return
        val items = songs.map(::toMediaItem)
        val insertAt = if (playNext) (player.currentMediaItemIndex + 1).coerceIn(0, player.mediaItemCount) else player.mediaItemCount
        player.addMediaItems(insertAt, items)
        queuedSongs = queuedSongs.toMutableList().apply { addAll(insertAt.coerceAtMost(size), songs) }
    }

    /** Adds a unique queue entry and returns its media id so the UI can offer a precise undo. */
    fun enqueueSongForUndo(song: Song): String? {
        val player = controller ?: return null
        val queueMediaId = "${song.id}#undo-${java.util.UUID.randomUUID()}"
        val insertAt = player.mediaItemCount
        player.addMediaItem(insertAt, toMediaItem(song, queueMediaId))
        queuedSongs = queuedSongs.toMutableList().apply { add(insertAt.coerceAtMost(size), song) }
        return queueMediaId
    }

    fun undoEnqueue(queueMediaId: String): Boolean {
        val player = controller ?: return false
        val index = (0 until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == queueMediaId } ?: return false
        if (index <= player.currentMediaItemIndex) return false
        player.removeMediaItem(index)
        if (index in queuedSongs.indices) queuedSongs = queuedSongs.toMutableList().apply { removeAt(index) }
        return true
    }

    fun currentQueue(): List<Song> = queuedSongs

    fun clearQueue() {
        val player = controller ?: return
        queueBuildJob?.cancel()
        val current = player.currentMediaItem ?: return
        val position = player.currentPosition.coerceAtLeast(0L)
        val currentId = player.currentMediaItem?.mediaId?.substringBefore('#')?.toLongOrNull()
        val currentSong = currentId?.let { id -> queuedSongs.firstOrNull { it.id == id } }
        player.setMediaItem(current, position)
        player.prepare()
        if (player.isPlaying) player.play()
        queuedSongs = listOfNotNull(currentSong)
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val safeSpeed = speed.coerceIn(.5f, 2f)
        val safePitch = pitch.coerceIn(.5f, 2f)
        controller?.setPlaybackParameters(androidx.media3.common.PlaybackParameters(safeSpeed, safePitch))
        mutableState.value = mutableState.value.copy(speed = safeSpeed, pitch = safePitch)
    }

    fun togglePlayPause() {
        controller?.let { player -> if (player.isPlaying) player.pause() else player.play() }
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        controller?.let { player ->
            player.seekTo(target)
            publish(player)
        }
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        controller?.seekToPreviousMediaItem()
    }

    fun setShuffle(enabled: Boolean) {
        controller?.let { player ->
            player.shuffleModeEnabled = enabled
            publish(player)
        }
    }

    fun toggleShuffle() {
        controller?.let { player ->
            player.shuffleModeEnabled = !player.shuffleModeEnabled
            publish(player)
        }
    }

    fun cycleRepeatMode() {
        controller?.let { player ->
            player.repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            publish(player)
        }
    }

    fun setPlayerTheme(theme: PlayerTheme) = settingsStore.setTheme(theme)
    fun setGaplessPlayback(enabled: Boolean) = settingsStore.setGapless(enabled)
    fun setCrossfadeSeconds(seconds: Int) = settingsStore.setCrossfade(seconds)
    fun setFadeInOutSeconds(seconds: Int) = settingsStore.setFade(seconds)
    fun setReplayGain(mode: ReplayGainMode) = settingsStore.setReplayGain(mode)
    fun setMiniPlayerSkipButtons(enabled: Boolean) = settingsStore.setMiniPlayerSkipButtons(enabled)
    fun setPlayerBackButton(enabled: Boolean) = settingsStore.setPlayerBackButton(enabled)
    fun setCoverSizePercent(percent: Int) = settingsStore.setCoverSizePercent(percent)
    fun setShowVolumeSlider(enabled: Boolean) = settingsStore.setShowVolumeSlider(enabled)
    fun setShowVideoArtwork(enabled: Boolean) = settingsStore.setShowVideoArtwork(enabled)
    fun setSpotifyCanvasEnabled(enabled: Boolean) = settingsStore.setSpotifyCanvasEnabled(enabled)
    fun setSpotifySpDcCookie(cookie: String) = settingsStore.setSpotifySpDcCookie(cookie)
    fun setShowSongData(enabled: Boolean) = settingsStore.setShowSongData(enabled)
    fun setLyricsBlur(enabled: Boolean) = settingsStore.setLyricsBlur(enabled)
    fun setLyricsParagraphMode(enabled: Boolean) = settingsStore.setLyricsParagraphMode(enabled)
    fun setPerformanceMode(enabled: Boolean) = settingsStore.setPerformanceMode(enabled)
    fun setLyricsAlignment(alignment: String) = settingsStore.setLyricsAlignment(alignment)

    fun startSleepTimer(minutes: Int, finishCurrentSong: Boolean = true, fadeOut: Boolean = false) {
        getApplication<Application>().getSharedPreferences("beatlyd_sleep_timer", Context.MODE_PRIVATE)
            .edit().putLong("deadline_epoch_ms", System.currentTimeMillis() + minutes.coerceIn(1, 240) * 60_000L).apply()
        val intent = android.content.Intent(getApplication(), BeatlydPlaybackService::class.java)
            .setAction(BeatlydPlaybackService.ACTION_SLEEP_TIMER_START)
            .putExtra(BeatlydPlaybackService.EXTRA_SLEEP_TIMER_MINUTES, minutes.coerceIn(1, 240))
            .putExtra(BeatlydPlaybackService.EXTRA_SLEEP_FINISH_CURRENT, finishCurrentSong)
            .putExtra(BeatlydPlaybackService.EXTRA_SLEEP_FADE_OUT, fadeOut)
        androidx.core.content.ContextCompat.startForegroundService(getApplication(), intent)
    }

    fun cancelSleepTimer() {
        getApplication<Application>().getSharedPreferences("beatlyd_sleep_timer", Context.MODE_PRIVATE).edit().remove("deadline_epoch_ms").apply()
        val intent = android.content.Intent(getApplication(), BeatlydPlaybackService::class.java)
            .setAction(BeatlydPlaybackService.ACTION_SLEEP_TIMER_CANCEL)
        androidx.core.content.ContextCompat.startForegroundService(getApplication(), intent)
    }

    private var lastMediaPresentAt = 0L
    private fun publish(player: Player) {
        val mediaItem = player.currentMediaItem
        val metadata = mediaItem?.mediaMetadata
        val mediaId = mediaItem?.mediaId?.substringBefore('#')?.toLongOrNull()
        val now = android.os.SystemClock.elapsedRealtime()
        if (mediaId != null) lastMediaPresentAt = now
        // A Cast handover may briefly expose an empty timeline.
        if (mediaId == null && mutableState.value.songId != null) {
            if (now - lastMediaPresentAt < 3000) return
            if (player.playWhenReady || player.mediaItemCount > 0) {
                mutableState.value = mutableState.value.copy(isPlaying = false)
                return
            }
        }
        mutableState.value = PlaybackUiState(
            songId = mediaId,
            transitionSequence = transitionSequence,
            title = metadata?.title?.toString()?.takeIf(String::isNotBlank) ?: "Pista local",
            artist = metadata?.artist?.toString()?.takeIf(String::isNotBlank) ?: "Artista desconocido",
            album = metadata?.albumTitle?.toString().orEmpty(),
            artworkUri = metadata?.artworkUri?.toString(),
            sourceUri = mediaItem?.localConfiguration?.uri?.toString(),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0L } ?: 0L,
            isPlaying = player.isPlaying,
            hasQueue = player.mediaItemCount > 1,
            queueItemCount = player.mediaItemCount,
            repeatMode = player.repeatMode,
            shuffleEnabled = player.shuffleModeEnabled,
            speed = player.playbackParameters.speed,
            pitch = player.playbackParameters.pitch,
            sourceLabel = currentSourceLabel,
            sourceName = currentSourceName,
        )
    }

    private fun toMediaItem(song: Song, mediaId: String = song.id.toString()): MediaItem = MediaItem.Builder()
        .setMediaId(mediaId)
        .setUri(song.contentUri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(song.contentUri)).build())
        .setMimeType(beatlydAudioMime(song.mimeType, song.contentUri))
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(song.title).setArtist(song.artistDisplay).setAlbumTitle(song.albumTitle)
                .setAlbumArtist(song.albumArtistDisplay ?: song.artistDisplay)
                .setReleaseYear(song.year)
                .setDurationMs(song.durationMs)
                .setArtworkUri(song.artworkUri?.let(Uri::parse))
                .apply { if (song.artworkUri.isNullOrBlank()) setArtworkData(beatlydNotificationArtwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                .build(),
        ).build()

    override fun onCleared() {
        ticker?.cancel()
        syltJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        connection?.cancel(false)
        controller = null
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PlaybackViewModel::class.java))
            return PlaybackViewModel(application) as T
        }
    }

}
