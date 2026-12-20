package com.beatlyd.playback

import androidx.room.withTransaction
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.cast.CastPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.ControllerInfo
import androidx.media3.session.MediaSession.ConnectionResult.AcceptedResultBuilder
import android.os.Bundle
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.beatlyd.BeatlydApp
import com.beatlyd.data.local.entity.SongEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.content.Context
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.beatlyd.widgets.BeatlydWidget

@UnstableApi
class BeatlydPlaybackService : MediaSessionService() {
    private lateinit var activePlayer: ExoPlayer
    private lateinit var standbyPlayer: ExoPlayer
    private val equalizer by lazy { PlaybackEqualizer(this) }
    private var castPlayer: CastPlayer? = null
    private var castConverter: BeatlydCastMediaItemConverter? = null
    private var castLoadGeneration = 0L
    private var castPreparationJob: Job? = null
    private var preparingCastId: String? = null
    private var castPrefetchJob: Job? = null
    private var castLocalPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val systemArtworkLoader by lazy { SystemArtworkLoader(this) }
    private val playerPreferences by lazy { getSharedPreferences(PREFERENCES, MODE_PRIVATE) }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val database by lazy { (application as BeatlydApp).database }
    private val favoriteCommand = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
    private val repeatCommand = SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY)
    private val replayGainByPlayer = mutableMapOf<ExoPlayer, ReplayGainValues>()
    private val replayGainProcessorByPlayer = mutableMapOf<ExoPlayer, ReplayGainAudioProcessor>()
    private val volumeEnvelope = mutableMapOf<ExoPlayer, Float>()
    private var playbackSequence: List<androidx.media3.common.MediaItem> = emptyList()
    private var sequenceIndexByMediaId: Map<String, Int> = emptyMap()
    private var sequenceRepeats = false
    private var internalQueueMutation = false
    private var activeQueueChunked = false
    private var tickerJob: Job? = null
    private var transitionJob: Job? = null
    private var introFadeJob: Job? = null
    private var crossfadeRunning = false
    private var lastWidgetUpdateAt = 0L
    private sealed interface ListenEvent {
        data class Start(val songId: Long, val time: Long) : ListenEvent
        data class Time(val millis: Long) : ListenEvent
    }
    private val listenEvents = kotlinx.coroutines.channels.Channel<ListenEvent>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val listenScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackedSong: Long? = null
    private var listenAnchor: Long? = null

    private fun updateListening(player: Player, transition: Boolean = false) {
        val id = player.currentMediaItem?.mediaId?.substringBefore('#')?.toLongOrNull()
        val now = android.os.SystemClock.elapsedRealtime()
        if (transition || id != trackedSong || !player.isPlaying) flushListening(now)
        if (transition || id != trackedSong) trackedSong = null
        if (player.isPlaying && id != null) {
            if (trackedSong == null) {
                trackedSong = id
                listenEvents.trySend(ListenEvent.Start(id, System.currentTimeMillis()))
            }
            if (listenAnchor == null) listenAnchor = now
        }
    }

    private fun flushListening(now: Long = android.os.SystemClock.elapsedRealtime()) {
        listenAnchor?.let { start ->
            if (now > start) listenEvents.trySend(ListenEvent.Time(now - start))
        }
        listenAnchor = null
    }

    private var sleepTimerJob: Job? = null
    private var sleepDeadlineMs = 0L
    private var lastShakeAtMs = 0L
    private var currentTrackIsFavorite = false
    private val mediaSessionCallback = object : MediaSession.Callback {
        override fun onConnectAsync(session: MediaSession, controller: ControllerInfo): ListenableFuture<ConnectionResult> {
            val available = ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(favoriteCommand)
                .add(repeatCommand)
                .build()
            return Futures.immediateFuture(
                AcceptedResultBuilder(session, controller)
                    .setAvailableSessionCommands(available)
                    .build(),
            )
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: ControllerInfo,
            mediaItems: List<androidx.media3.common.MediaItem>,
        ): ListenableFuture<List<androidx.media3.common.MediaItem>> {
            if (mediaItems.all { it.localConfiguration != null }) return Futures.immediateFuture(mediaItems)
            val result = com.google.common.util.concurrent.SettableFuture.create<List<androidx.media3.common.MediaItem>>()
            serviceScope.launch(Dispatchers.IO) {
                runCatching {
                    mediaItems.map { item ->
                        if (item.localConfiguration != null) item else {
                            val uri = item.requestMetadata.mediaUri ?: item.mediaId.substringBefore('#').toLongOrNull()
                                ?.let { database.songDao().getById(it)?.contentUri }?.let(android.net.Uri::parse)
                            if (uri == null) item else item.buildUpon().setUri(uri).build()
                        }
                    }
                }.onSuccess { result.set(it) }.onFailure { result.setException(it) }
            }
            return result
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: ControllerInfo,
            mediaItems: List<androidx.media3.common.MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val resolved = onAddMediaItems(mediaSession, controller, mediaItems)
            val result = com.google.common.util.concurrent.SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                try {
                    val items = kotlinx.coroutines.withContext(Dispatchers.IO) { resolved.get() }
                    val item = items.getOrNull(startIndex.coerceAtLeast(0))
                    result.set(MediaSession.MediaItemsWithStartPosition(items, startIndex, startPositionMs))
                    if (item != null && controller.packageName == packageName) {
                        delay(150)
                        val player = mediaSession.player
                        if (player.currentMediaItem?.mediaId == item.mediaId &&
                            player.deviceInfo.playbackType == androidx.media3.common.DeviceInfo.PLAYBACK_TYPE_REMOTE) {
                            prepareCastSelection(item)
                        } else scheduleCastLoadCheck(item, startPositionMs.coerceAtLeast(0L), requirePlaying = false)
                    }
                } catch (error: Exception) {
                    result.setException(error)
                }
            }
            return result
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_TOGGLE_FAVORITE -> {
                    val id = session.player.currentMediaItem?.mediaId?.toLongOrNull()
                    if (id != null) serviceScope.launch {
                        runCatching { kotlinx.coroutines.withContext(Dispatchers.IO) { database.songDao().toggleFavorite(id) } }
                        refreshMediaButtonPreferences(id)
                    }
                }
                ACTION_CYCLE_REPEAT -> {
                    val player = mediaSession?.player ?: activePlayer
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    refreshMediaButtonPreferences()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }
    private val sensorManager by lazy { getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager }
    private val shakeListener = object : android.hardware.SensorEventListener {
        override fun onSensorChanged(event: android.hardware.SensorEvent) {
            val magnitude = kotlin.math.sqrt(event.values.take(3).sumOf { it.toDouble() * it.toDouble() }).toFloat()
            val now = android.os.SystemClock.elapsedRealtime()
            if (sleepDeadlineMs > now && magnitude >= SHAKE_THRESHOLD && now - lastShakeAtMs >= SHAKE_COOLDOWN_MS) {
                sleepDeadlineMs += SHAKE_EXTENSION_MS
                lastShakeAtMs = now
            }
        }
        override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
    }

    private val settingsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
        when (key) {
            KEY_GAPLESS -> setGapless(!preferences.getBoolean(KEY_GAPLESS, true))
            KEY_REPLAY_GAIN -> applyActiveReplayGain()
            "system_favorite", "system_repeat" -> refreshMediaButtonPreferences()
        }
    }

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            androidx.media3.session.DefaultMediaNotificationProvider(this).apply {
                setSmallIcon(com.beatlyd.R.drawable.ic_launcher_monochrome)
            },
        )
        playerPreferences.registerOnSharedPreferenceChangeListener(settingsListener)
        audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val activeDeck = createPlayer(audioAttributes, handlesAudioFocus = true)
        val standbyDeck = createPlayer(audioAttributes, handlesAudioFocus = false)
        activePlayer = activeDeck.first
        standbyPlayer = standbyDeck.first
        replayGainProcessorByPlayer[activePlayer] = activeDeck.second
        replayGainProcessorByPlayer[standbyPlayer] = standbyDeck.second
        attachListeners(activePlayer)
        attachListeners(standbyPlayer)
        castLocalPlayer = activePlayer
        castPlayer = runCatching {
            val converter = BeatlydCastMediaItemConverter(this)
            castConverter = converter
            val remotePlayer = androidx.media3.cast.RemoteCastPlayer.Builder(this)
                .setMediaItemConverter(converter)
                .build()
            CastPlayer.Builder(this)
                .setLocalPlayer(activePlayer)
                .setRemotePlayer(remotePlayer)
                .setTransferCallback { source, target ->
                    val handoverItem = source.currentMediaItem
                    val handoverPosition = source.currentPosition.coerceAtLeast(0L)
                    val handoverPlaying = source.playWhenReady
                    if (target !is androidx.media3.cast.RemoteCastPlayer || source.mediaItemCount <= 8) {
                        CastPlayer.TransferCallback.DEFAULT.transferState(source, target)
                    } else {
                        val items = (0 until source.mediaItemCount).map(source::getMediaItemAt)
                        val index = source.currentMediaItemIndex.coerceIn(0, items.lastIndex)
                        val start = (index - 2).coerceAtLeast(0)
                        val end = (start + 8).coerceAtMost(items.size)
                        val playing = source.playWhenReady
                        val position = source.currentPosition.coerceAtLeast(0L)
                        val repeat = source.repeatMode
                        val shuffle = source.shuffleModeEnabled
                        runCatching {
                            target.playWhenReady = playing
                            target.setMediaItems(items.subList(start, end), index - start, position)
                            target.repeatMode = repeat
                            target.shuffleModeEnabled = shuffle
                            target.prepare()
                        }.onSuccess {
                            // Keep the initial Cast load small. Restore the rest in batches.
                            serviceScope.launch {
                                var left = start
                                var right = end
                                while (left > 0 || right < items.size) {
                                    delay(1200L)
                                    if (!target.isCastSessionAvailable || target.mediaItemCount == 0) break
                                    val currentId = target.currentMediaItem?.mediaId
                                    if (currentId != null && items.none { it.mediaId == currentId }) break
                                    val added = runCatching {
                                        if (left > 0) {
                                            val from = (left - 5).coerceAtLeast(0)
                                            target.addMediaItems(0, items.subList(from, left))
                                            left = from
                                        } else {
                                            val until = (right + 5).coerceAtMost(items.size)
                                            target.addMediaItems(items.subList(right, until))
                                            right = until
                                        }
                                    }.isSuccess
                                    if (!added) break
                                }
                            }
                        }
                    }
                    if (target is androidx.media3.cast.RemoteCastPlayer && handoverItem != null && handoverPlaying) {
                        serviceScope.launch {
                            delay(250)
                            if (mediaSession?.player?.currentMediaItem?.mediaId == handoverItem.mediaId)
                                prepareCastSelection(handoverItem)
                        }
                    }
                }
                .build()
        }.getOrNull()
        val sessionPlayer = castPlayer ?: activePlayer
        listenScope.launch {
            var sessionId: Long? = null
            for (event in listenEvents) {
                runCatching {
                    when (event) {
                        is ListenEvent.Start -> {
                            sessionId = null
                            database.withTransaction {
                                database.songDao().recordPlay(event.songId, event.time)
                                sessionId = database.listeningSessionDao().insert(
                                    com.beatlyd.data.local.entity.ListeningSessionEntity(songId = event.songId, startedAtEpochMs = event.time))
                            }
                        }
                        is ListenEvent.Time -> sessionId?.let { database.listeningSessionDao().addListenedTime(it, event.millis) }
                    }
                }
            }
            listenScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
        sessionPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                updateListening(sessionPlayer, transition = true)
                if (mediaItem != null && sessionPlayer.deviceInfo.playbackType == androidx.media3.common.DeviceInfo.PLAYBACK_TYPE_REMOTE) {
                    prepareCastSelection(mediaItem)
                } else clearCastPreparation()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateListening(sessionPlayer)
                if (isPlaying) CastPlaybackFeedback.loading.value = false
            }
            override fun onEvents(player: Player, events: Player.Events) {
                CastAudioPreparation.currentItem = player.currentMediaItem
                publishWidgetState(force = true)
                player.currentMediaItem?.mediaId?.toLongOrNull()?.let(::refreshMediaButtonPreferences)
            }
        })
        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setId("Beatlyd")
            .setBitmapLoader(systemArtworkLoader)
            .setCallback(mediaSessionCallback)
            .setMediaButtonPreferences(mediaButtonPreferences(isFavorite = false, repeatMode = Player.REPEAT_MODE_OFF))
            .build()
        tickerJob = serviceScope.launch {
            while (isActive) {
                if (transitionJob?.isActive != true) {
                    extendActiveQueueWhenNeeded()
                    evaluateTransitions()
                }
                if (listenAnchor?.let { android.os.SystemClock.elapsedRealtime() - it >= 5_000 } == true) {
                    flushListening()
                    if (sessionPlayer.isPlaying && trackedSong != null) listenAnchor = android.os.SystemClock.elapsedRealtime()
                }
                equalizer.update(setOf(activePlayer.audioSessionId, standbyPlayer.audioSessionId))
                publishWidgetState()
                delay(TICK_MS)
            }
        }
    }

    private fun clearCastPreparation() {
        castPreparationJob?.cancel()
        castPrefetchJob?.cancel()
        preparingCastId = null
        CastPlaybackFeedback.preparing.value = null
        CastPlaybackFeedback.loading.value = false
    }

    private fun prepareCastSelection(item: androidx.media3.common.MediaItem) {
        if (preparingCastId == item.mediaId && castPreparationJob?.isActive == true) return
        clearCastPreparation()
        val player = mediaSession?.player ?: return
        val source = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri
        val needsCopy = source != null && CastAudioPreparation.needsConversion(item) &&
            CastAudioPreparation.cached(applicationContext, source) == null
        if (!needsCopy) {
            scheduleCastLoadCheck(item, player.currentPosition.coerceAtLeast(0L), false)
            prefetchNextCastItem(player)
            return
        }
        preparingCastId = item.mediaId
        CastPlaybackFeedback.message.value = null
        CastPlaybackFeedback.preparing.value = item.mediaId
        castPreparationJob = serviceScope.launch {
            try {
                val ready = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    CastAudioPreparation.prepare(applicationContext, item)
                }
                if (player.currentMediaItem?.mediaId != item.mediaId) return@launch
                if (!ready) {
                    CastPlaybackFeedback.message.value = "No se pudo preparar este formato para Cast."
                    return@launch
                }
                val converted = source != null && CastAudioPreparation.cached(applicationContext, source) != null
                scheduleCastLoadCheck(item, player.currentPosition.coerceAtLeast(0L), false, force = converted)
                prefetchNextCastItem(player)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CastPlaybackFeedback.message.value = "No se pudo preparar este formato para Cast."
            } finally {
                if (preparingCastId == item.mediaId) {
                    preparingCastId = null
                    CastPlaybackFeedback.preparing.value = null
                }
            }
        }
    }

    private fun prefetchNextCastItem(player: Player) {
        val next = runCatching {
            val index = player.nextMediaItemIndex
            if (index != C.INDEX_UNSET) player.getMediaItemAt(index) else null
        }.getOrNull() ?: return
        if (!CastAudioPreparation.needsConversion(next)) return
        val source = next.localConfiguration?.uri ?: next.requestMetadata.mediaUri ?: return
        if (CastAudioPreparation.cached(applicationContext, source) != null) return
        castPrefetchJob = serviceScope.launch(Dispatchers.IO) {
            delay(500L)
            runCatching { CastAudioPreparation.prepare(applicationContext, next) }
        }
    }

    private fun scheduleCastLoadCheck(
        item: androidx.media3.common.MediaItem,
        position: Long,
        requirePlaying: Boolean,
        force: Boolean = false,
    ) {
        val generation = ++castLoadGeneration
        CastPlaybackFeedback.message.value = null
        serviceScope.launch {
            if (!force) delay(1000L)
            if (generation != castLoadGeneration) return@launch
            val player = mediaSession?.player ?: return@launch
            if (force && player.currentMediaItem?.mediaId != item.mediaId) return@launch
            if (player.deviceInfo.playbackType != androidx.media3.common.DeviceInfo.PLAYBACK_TYPE_REMOTE) return@launch
            if (requirePlaying && !player.playWhenReady) return@launch
            val client = runCatching {
                com.google.android.gms.cast.framework.CastContext.getSharedInstance()
                    ?.sessionManager?.currentCastSession?.remoteMediaClient
            }.getOrNull() ?: return@launch
            val converter = castConverter ?: return@launch
            var stage = "preparar la canción"
            try {
                val info = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val source = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri
                        ?: item.mediaId.substringBefore('#').toLongOrNull()
                            ?.let { database.songDao().getById(it)?.contentUri }
                            ?.let(android.net.Uri::parse)
                        ?: error("La canción no tiene una ubicación de audio disponible")
                    val playable = if (item.localConfiguration?.uri == null)
                        item.buildUpon().setUri(source).build() else item
                    val media = converter.toMediaQueueItem(playable).media
                        ?: error("No se pudo crear la información del audio")
                    val scheme = android.net.Uri.parse(media.contentId).scheme
                    check(scheme != "content" && scheme != "file") {
                        "El audio local no está disponible para el televisor"
                    }
                    media
                }
                stage = "solicitar la reproducción"
                val status = client.mediaStatus
                val sameMedia = client.mediaInfo?.contentId == info.contentId
                if (!force && sameMedia && status != null &&
                    status.playerState != com.google.android.gms.cast.MediaStatus.PLAYER_STATE_IDLE) return@launch
                val request = com.google.android.gms.cast.MediaLoadRequestData.Builder()
                    .setMediaInfo(info).setAutoplay(player.playWhenReady || !force)
                    .setCurrentTime(if (force) player.currentPosition.coerceAtLeast(0L) else position).build()
                CastPlaybackFeedback.loading.value = true
                client.load(request).setResultCallback { response ->
                    if (generation != castLoadGeneration) return@setResultCallback
                    CastPlaybackFeedback.message.value = if (response.status.isSuccess) null
                    else "El televisor rechazó la carga de audio (código ${response.status.statusCode})."
                    if (!response.status.isSuccess) CastPlaybackFeedback.loading.value = false
                }
                serviceScope.launch {
                    delay(12000L)
                    if (generation != castLoadGeneration) return@launch
                    val current = client.mediaStatus?.playerState
                    CastPlaybackFeedback.loading.value = false
                    if (current == com.google.android.gms.cast.MediaStatus.PLAYER_STATE_IDLE ||
                        current == com.google.android.gms.cast.MediaStatus.PLAYER_STATE_BUFFERING ||
                        current == com.google.android.gms.cast.MediaStatus.PLAYER_STATE_LOADING || current == null) {
                        CastPlaybackFeedback.message.value = "El televisor no inició la reproducción. Prueba otra canción o vuelve a conectar Cast."
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val detail = error.message?.take(120)?.replace(Regex("(content|file|https?)://\\S+"), "[ubicación]")
                CastPlaybackFeedback.message.value = "Error al $stage (${error.javaClass.simpleName})" +
                    (detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
            }
        }
    }

    override fun onStartCommand(intent: android.content.Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SLEEP_TIMER_START -> {
                startSleepTimer(intent.getIntExtra(EXTRA_SLEEP_TIMER_MINUTES, 30), intent.getBooleanExtra(EXTRA_SLEEP_FINISH_CURRENT, true), intent.getBooleanExtra(EXTRA_SLEEP_FADE_OUT, false))
                return START_STICKY
            }
            ACTION_SLEEP_TIMER_CANCEL -> {
                cancelSleepTimer()
                return START_STICKY
            }
            ACTION_WIDGET_SHUFFLE -> {
                val player = mediaSession?.player ?: activePlayer
                player.shuffleModeEnabled = !player.shuffleModeEnabled
                publishWidgetState(force = true)
                return START_STICKY
            }
            ACTION_WIDGET_REPEAT -> {
                val player = mediaSession?.player ?: activePlayer
                player.repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                publishWidgetState(force = true)
                return START_STICKY
            }
            ACTION_WIDGET_FAVORITE -> {
                val id = (mediaSession?.player ?: activePlayer).currentMediaItem?.mediaId?.toLongOrNull()
                if (id != null) serviceScope.launch {
                    runCatching { kotlinx.coroutines.withContext(Dispatchers.IO) { database.songDao().toggleFavorite(id) } }
                    refreshMediaButtonPreferences(id)
                }
                return START_STICKY
            }
            ACTION_WIDGET_TOGGLE -> if (::activePlayer.isInitialized) {
                val player = mediaSession?.player ?: activePlayer
                if (player.isPlaying) player.pause() else player.play()
                publishWidgetState(force = true)
                return START_STICKY
            }
            ACTION_WIDGET_NEXT -> if (::activePlayer.isInitialized) {
                (mediaSession?.player ?: activePlayer).seekToNextMediaItem()
                publishWidgetState(force = true)
                return START_STICKY
            }
            ACTION_WIDGET_PREVIOUS -> if (::activePlayer.isInitialized) {
                (mediaSession?.player ?: activePlayer).seekToPreviousMediaItem()
                publishWidgetState(force = true)
                return START_STICKY
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun startSleepTimer(minutes: Int, finishCurrentSong: Boolean, fadeOut: Boolean) {
        sleepTimerJob?.cancel()
        sleepDeadlineMs = android.os.SystemClock.elapsedRealtime() + minutes.coerceIn(1, 240) * 60_000L
        getSharedPreferences("beatlyd_sleep_timer", MODE_PRIVATE).edit()
            .putLong("deadline_epoch_ms", System.currentTimeMillis() + minutes.coerceIn(1, 240) * 60_000L).apply()
        lastShakeAtMs = 0L
        val accelerometer = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null) sensorManager.registerListener(shakeListener, accelerometer, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
        sleepTimerJob = serviceScope.launch {
            while (isActive && android.os.SystemClock.elapsedRealtime() < sleepDeadlineMs) delay(1_000L)
            if (!isActive || !::activePlayer.isInitialized) return@launch
            sensorManager.unregisterListener(shakeListener)
            val playerToStop = activePlayer
            if (finishCurrentSong && playerToStop.isPlaying) {
                val startingIndex = playerToStop.currentMediaItemIndex
                val waitUntil = android.os.SystemClock.elapsedRealtime() + 15 * 60_000L
                while (isActive && playerToStop === activePlayer && playerToStop.isPlaying && playerToStop.currentMediaItemIndex == startingIndex && playerToStop.playbackState != Player.STATE_ENDED && android.os.SystemClock.elapsedRealtime() < waitUntil) delay(250L)
            }
            if (!isActive || playerToStop !== activePlayer) return@launch
            if (!fadeOut) {
                playerToStop.pause()
                sleepDeadlineMs = 0L
                getSharedPreferences("beatlyd_sleep_timer", MODE_PRIVATE).edit().remove("deadline_epoch_ms").apply()
                return@launch
            }
            val startVolume = (volumeEnvelope[playerToStop] ?: 1f).coerceIn(0f, 1f)
            val startedAt = android.os.SystemClock.elapsedRealtime()
            while (isActive && playerToStop === activePlayer) {
                val progress = ((android.os.SystemClock.elapsedRealtime() - startedAt).toFloat() / SLEEP_END_FADE_MS).coerceIn(0f, 1f)
                volumeEnvelope[playerToStop] = startVolume * (1f - progress)
                updateVolume(playerToStop)
                if (progress >= 1f) break
                delay(50L)
            }
            if (playerToStop === activePlayer) {
                playerToStop.pause()
                volumeEnvelope[playerToStop] = 1f
                updateVolume(playerToStop)
            }
            sleepDeadlineMs = 0L
            getSharedPreferences("beatlyd_sleep_timer", MODE_PRIVATE).edit().remove("deadline_epoch_ms").apply()
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepDeadlineMs = 0L
        getSharedPreferences("beatlyd_sleep_timer", MODE_PRIVATE).edit().remove("deadline_epoch_ms").apply()
        sensorManager.unregisterListener(shakeListener)
        if (::activePlayer.isInitialized) {
            volumeEnvelope[activePlayer] = 1f
            updateVolume(activePlayer)
        }
    }

    private fun publishWidgetState(force: Boolean = false) {
        if (!::activePlayer.isInitialized) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && now - lastWidgetUpdateAt < WIDGET_UPDATE_INTERVAL_MS) return
        lastWidgetUpdateAt = now
        val player = mediaSession?.player ?: activePlayer
        val metadata = player.mediaMetadata
        val title = metadata.title?.toString().orEmpty()
        val artist = metadata.artist?.toString() ?: metadata.albumArtist?.toString().orEmpty()
        val playing = player.isPlaying
        val shuffle = player.shuffleModeEnabled
        val repeat = player.repeatMode
        val artwork = metadata.artworkUri?.toString()
        serviceScope.launch {
            runCatching {
                BeatlydWidget.publish(
                    this@BeatlydPlaybackService,
                    title,
                    artist,
                    playing,
                    artwork,
                    currentTrackIsFavorite,
                    shuffle,
                    repeat,
                )
            }
        }
    }

    private fun createPlayer(attributes: AudioAttributes, handlesAudioFocus: Boolean): Pair<ExoPlayer, ReplayGainAudioProcessor> {
        val processor = ReplayGainAudioProcessor()
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(processor))
                .build()
        }
        renderersFactory.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        renderersFactory.setEnableDecoderFallback(true)
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(BeatlydMediaSourceFactory(this))
            .setAudioAttributes(attributes, handlesAudioFocus)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setPauseAtEndOfMediaItems(!playerPreferences.getBoolean(KEY_GAPLESS, true))
            .build()
        return player to processor
    }

    private fun attachListeners(player: ExoPlayer) {
        player.addListener(object : Player.Listener {
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                if (player === activePlayer && !internalQueueMutation && !crossfadeRunning) capturePlaybackSequence(player)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                if (player === activePlayer && !internalQueueMutation && !crossfadeRunning) capturePlaybackSequence(player)
                if (player === activePlayer) publishWidgetState(force = true)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                if (player === activePlayer && !internalQueueMutation && !crossfadeRunning) capturePlaybackSequence(player)
                if (player === activePlayer) publishWidgetState(force = true)
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                replayGainByPlayer[player] = ReplayGainValues()
                if (player === activePlayer && !crossfadeRunning) {
                    if (playerPreferences.getInt(KEY_FADE_SECONDS, 0) > 0) startIntroFade(player)
                    else volumeEnvelope[player] = 1f
                }
                updateVolume(player)
                if (player === activePlayer) {
                    publishWidgetState(force = true)
                    mediaItem?.mediaId?.toLongOrNull()?.let(::refreshMediaButtonPreferences)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (player === activePlayer) publishWidgetState(force = true)
            }

            override fun onMetadata(metadata: Metadata) {
                val oldGain = replayGainByPlayer[player] ?: ReplayGainValues()
                val newGain = ReplayGainMetadata.parse(metadata)
                replayGainByPlayer[player] = ReplayGainValues(
                    trackDb = newGain.trackDb ?: oldGain.trackDb,
                    albumDb = newGain.albumDb ?: oldGain.albumDb,
                    trackPeak = newGain.trackPeak ?: oldGain.trackPeak,
                    albumPeak = newGain.albumPeak ?: oldGain.albumPeak,
                )
                applyReplayGainToProcessor(player)
                if (!(crossfadeRunning && player === standbyPlayer)) updateVolume(player)
            }
        })
    }

    private fun refreshMediaButtonPreferences(songId: Long? = (mediaSession?.player ?: activePlayer).currentMediaItem?.mediaId?.toLongOrNull()) {
        if (songId == null || !::activePlayer.isInitialized) return
        serviceScope.launch {
            val favorite = runCatching { kotlinx.coroutines.withContext(Dispatchers.IO) { database.songDao().getById(songId)?.isFavorite == true } }.getOrDefault(false)
            val player = mediaSession?.player ?: activePlayer
            if (songId != player.currentMediaItem?.mediaId?.toLongOrNull()) return@launch
            currentTrackIsFavorite = favorite
            publishWidgetState(force = true)
            mediaSession?.setMediaButtonPreferences(mediaButtonPreferences(favorite, player.repeatMode))
        }
    }

    private fun mediaButtonPreferences(isFavorite: Boolean, repeatMode: Int): List<CommandButton> = buildList {
        if (playerPreferences.getBoolean("system_favorite", true)) add(
        CommandButton.Builder(if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setDisplayName(if (isFavorite) "Quitar de Me gusta" else "Me gusta")
            .setSessionCommand(favoriteCommand)
            .build())
        if (playerPreferences.getBoolean("system_repeat", true)) add(CommandButton.Builder(
            when (repeatMode) {
                Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
                Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
                else -> CommandButton.ICON_REPEAT_OFF
            },
        )
            .setDisplayName(when (repeatMode) { Player.REPEAT_MODE_ALL -> "Repetir todo"; Player.REPEAT_MODE_ONE -> "Repetir pista"; else -> "Repetir" })
            .setSessionCommand(repeatCommand)
            .build())
    }

    private fun setGapless(pauseAtItemEnd: Boolean) {
        if (!::activePlayer.isInitialized) return
        activePlayer.pauseAtEndOfMediaItems = pauseAtItemEnd
        standbyPlayer.pauseAtEndOfMediaItems = pauseAtItemEnd
    }

    private fun applyActiveReplayGain() {
        if (::activePlayer.isInitialized) updateVolume(activePlayer)
        if (::standbyPlayer.isInitialized) {
            applyReplayGainToProcessor(standbyPlayer)
            if (!crossfadeRunning) updateVolume(standbyPlayer)
        }
    }

    private fun updateVolume(player: ExoPlayer, transitionMultiplier: Float? = null) {
        applyReplayGainToProcessor(player)
        val envelope = transitionMultiplier ?: volumeEnvelope[player] ?: 1f
        player.volume = envelope.coerceIn(0f, 1f)
    }

    private fun applyReplayGainToProcessor(player: ExoPlayer) {
        val mode = ReplayGainMode.entries.firstOrNull {
            it.name == playerPreferences.getString(KEY_REPLAY_GAIN, ReplayGainMode.OFF.name)
        } ?: ReplayGainMode.OFF
        replayGainProcessorByPlayer[player]?.gain = replayGainByPlayer[player]?.gain(mode) ?: 1f
    }

    private fun startIntroFade(player: ExoPlayer) {
        introFadeJob?.cancel()
        sleepTimerJob?.cancel()
        sensorManager.unregisterListener(shakeListener)
        introFadeJob = serviceScope.launch {
            val duration = playerPreferences.getInt(KEY_FADE_SECONDS, 0) * 1_000L
            if (duration <= 0L || player !== activePlayer) return@launch
            val startedAt = android.os.SystemClock.elapsedRealtime()
            volumeEnvelope[player] = 0f
            updateVolume(player)
            while (isActive && player === activePlayer && player.isPlaying) {
                val progress = ((android.os.SystemClock.elapsedRealtime() - startedAt).toFloat() / duration).coerceIn(0f, 1f)
                volumeEnvelope[player] = progress
                updateVolume(player)
                if (progress >= 1f) break
                delay(FADE_TICK_MS)
            }
            if (player === activePlayer && player.isPlaying) {
                volumeEnvelope[player] = 1f
                updateVolume(player)
            }
        }
    }

    private fun evaluateTransitions() {
        if (!::activePlayer.isInitialized || !activePlayer.isPlaying || crossfadeRunning) return
        if (playbackSequence.isEmpty()) capturePlaybackSequence(activePlayer)
        val duration = activePlayer.duration
        val position = activePlayer.currentPosition
        if (duration <= 0L) return

        val crossfadeMs = playerPreferences.getInt(KEY_CROSSFADE_SECONDS, 0).coerceIn(0, 12) * 1_000L
        if (crossfadeMs > 0L && activePlayer.repeatMode != Player.REPEAT_MODE_ONE && playbackSequence.size > 1) {
            val currentSequenceIndex = activePlayer.currentMediaItem?.mediaId?.let(sequenceIndexByMediaId::get)
            val nextSequenceIndex = currentSequenceIndex?.let { current ->
                if (current + 1 < playbackSequence.size) current + 1 else if (sequenceRepeats) 0 else null
            }
            val remaining = duration - position
            if (nextSequenceIndex != null && remaining <= crossfadeMs) {
                startCrossfade(activePlayer, nextSequenceIndex, min(crossfadeMs, remaining.coerceAtLeast(0L)))
                return
            }
        }

        val fadeMs = playerPreferences.getInt(KEY_FADE_SECONDS, 0).coerceIn(0, 10) * 1_000L
        if (crossfadeMs == 0L && fadeMs > 0L && activePlayer.nextMediaItemIndex != C.INDEX_UNSET) {
            val remaining = duration - position
            if (remaining in 1L..fadeMs) {
                val multiplier = (remaining.toFloat() / fadeMs).coerceIn(0f, 1f)
                volumeEnvelope[activePlayer] = min(volumeEnvelope[activePlayer] ?: 1f, multiplier)
                updateVolume(activePlayer)
            }
        }
    }

    private fun startCrossfade(oldPlayer: ExoPlayer, targetSequenceIndex: Int, requestedDurationMs: Long) {
        if (transitionJob?.isActive == true || requestedDurationMs <= 0L) return
        transitionJob = serviceScope.launch {
            crossfadeRunning = true
            introFadeJob?.cancel()
            val expectedCurrentId = oldPlayer.currentMediaItem?.mediaId
            try {
                val queuedItems = sequenceWindow(targetSequenceIndex, QUEUE_CHUNK_SIZE)
                if (queuedItems.isEmpty()) return@launch
                standbyPlayer.stop()
                standbyPlayer.clearMediaItems()
                standbyPlayer.repeatMode = Player.REPEAT_MODE_OFF
                standbyPlayer.shuffleModeEnabled = false
                standbyPlayer.setMediaItems(queuedItems, 0, 0L)
                standbyPlayer.volume = 0f
                standbyPlayer.prepare()

                val ready = withTimeoutOrNull(READY_TIMEOUT_MS) {
                    while (standbyPlayer.playbackState != Player.STATE_READY && standbyPlayer.playbackState != Player.STATE_ENDED) {
                        if (standbyPlayer.playerError != null) return@withTimeoutOrNull false
                        delay(READY_POLL_MS)
                    }
                    standbyPlayer.playbackState == Player.STATE_READY
                } ?: false
                if (!ready || !oldPlayer.isPlaying || oldPlayer.currentMediaItem?.mediaId != expectedCurrentId) return@launch

                val nextDuration = standbyPlayer.duration.takeIf { it > 0L } ?: requestedDurationMs
                val currentRemaining = (oldPlayer.duration - oldPlayer.currentPosition).coerceAtLeast(0L)
                val currentHalfDuration = (oldPlayer.duration / 2L).takeIf { it > 0L } ?: currentRemaining
                val durationMs = min(requestedDurationMs, min(currentHalfDuration, min(nextDuration / 2L, currentRemaining)))
                if (durationMs < MIN_CROSSFADE_MS) return@launch
                val oldEnvelope = volumeEnvelope[oldPlayer] ?: 1f
                val newEnvelope = 1f
                val startTime = android.os.SystemClock.elapsedRealtime()
                standbyPlayer.play()
                while (isActive) {
                    if (!oldPlayer.isPlaying || oldPlayer.currentMediaItem?.mediaId != expectedCurrentId) return@launch
                    val progress = ((android.os.SystemClock.elapsedRealtime() - startTime).toFloat() / durationMs).coerceIn(0f, 1f)
                    oldPlayer.volume = (oldEnvelope * cos(progress * Math.PI.toFloat() / 2f)).coerceIn(0f, 1f)
                    standbyPlayer.volume = (newEnvelope * sin(progress * Math.PI.toFloat() / 2f)).coerceIn(0f, 1f)
                    if (progress >= 1f) break
                    delay(FADE_TICK_MS)
                }

                if (!isActive || standbyPlayer.playbackState == Player.STATE_IDLE) return@launch
                // Keep the CastPlayer's local delegate stable across transitions.
                val nextPosition = standbyPlayer.currentPosition.coerceAtLeast(0L)
                oldPlayer.setMediaItems(queuedItems, 0, nextPosition)
                oldPlayer.prepare()
                oldPlayer.play()
                activeQueueChunked = true
                volumeEnvelope[oldPlayer] = 1f
                oldPlayer.volume = 1f
                standbyPlayer.pause()
                standbyPlayer.volume = 1f
                standbyPlayer.clearMediaItems()
            } catch (_: CancellationException) {
                throw CancellationException()
            } catch (_: Exception) {
                standbyPlayer.pause()
                standbyPlayer.volume = 1f
                standbyPlayer.clearMediaItems()
            } finally {
                crossfadeRunning = false
                if (activePlayer === oldPlayer) {
                    standbyPlayer.pause()
                    standbyPlayer.volume = 1f
                    standbyPlayer.clearMediaItems()
                    volumeEnvelope[oldPlayer] = 1f
                    updateVolume(oldPlayer)
                }
            }
        }
    }

    private fun capturePlaybackSequence(player: ExoPlayer) {
        if (player.mediaItemCount == 0 || player.currentMediaItemIndex == C.INDEX_UNSET) {
            playbackSequence = emptyList()
            sequenceIndexByMediaId = emptyMap()
            return
        }
        val timeline = player.currentTimeline
        val visited = HashSet<Int>(player.mediaItemCount)
        val sequence = ArrayList<androidx.media3.common.MediaItem>(player.mediaItemCount)
        var index = player.currentMediaItemIndex
        sequenceRepeats = player.repeatMode == Player.REPEAT_MODE_ALL
        while (index in 0 until player.mediaItemCount && visited.add(index)) {
            sequence += player.getMediaItemAt(index)
            index = timeline.getNextWindowIndex(index, player.repeatMode, player.shuffleModeEnabled)
        }
        playbackSequence = sequence
        sequenceIndexByMediaId = sequence.mapIndexedNotNull { position, item ->
            item.mediaId.takeIf(String::isNotBlank)?.let { it to position }
        }.toMap()
        activeQueueChunked = false
    }

    private fun sequenceWindow(startIndex: Int, count: Int): List<androidx.media3.common.MediaItem> {
        if (playbackSequence.isEmpty()) return emptyList()
        val result = ArrayList<androidx.media3.common.MediaItem>(count)
        var index = startIndex
        while (result.size < count) {
            if (index >= playbackSequence.size) {
                if (!sequenceRepeats) break
                index = 0
            }
            result += playbackSequence[index]
            index++
        }
        return result
    }

    private fun extendActiveQueueWhenNeeded() {
        if (!::activePlayer.isInitialized || playbackSequence.isEmpty() || !activeQueueChunked) return
        val itemsUntilEnd = activePlayer.mediaItemCount - activePlayer.currentMediaItemIndex
        if (itemsUntilEnd > QUEUE_REFILL_THRESHOLD) return
        val sequenceCursor = activePlayer.currentMediaItem?.mediaId?.let(sequenceIndexByMediaId::get) ?: return
        val appendIndex = sequenceCursor + itemsUntilEnd
        if (appendIndex >= playbackSequence.size && !sequenceRepeats) return
        val nextIndex = if (sequenceRepeats) appendIndex % playbackSequence.size else appendIndex
        val items = sequenceWindow(nextIndex, QUEUE_CHUNK_SIZE)
        if (items.isEmpty()) return
        internalQueueMutation = true
        try {
            activePlayer.addMediaItems(items)
        } finally {
            internalQueueMutation = false
        }
    }

    private lateinit var audioAttributes: AudioAttributes

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        CastAudioPreparation.currentItem = null
        flushListening()
        listenEvents.close()
        equalizer.release()
        clearCastPreparation()
        playerPreferences.unregisterOnSharedPreferenceChangeListener(settingsListener)
        tickerJob?.cancel()
        transitionJob?.cancel()
        introFadeJob?.cancel()
        mediaSession?.release()
        systemArtworkLoader.close()
        castPlayer?.release()
        val castLocal = castLocalPlayer
        if (::activePlayer.isInitialized && activePlayer !== castLocal) activePlayer.release()
        if (::standbyPlayer.isInitialized && standbyPlayer !== castLocal) standbyPlayer.release()
        castPlayer = null
        castLocalPlayer = null
        serviceScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_TOGGLE_FAVORITE = "com.beatlyd.action.TOGGLE_FAVORITE"
        private const val ACTION_CYCLE_REPEAT = "com.beatlyd.action.CYCLE_REPEAT"
        const val ACTION_SLEEP_TIMER_START = "com.beatlyd.action.SLEEP_TIMER_START"
        const val ACTION_SLEEP_TIMER_CANCEL = "com.beatlyd.action.SLEEP_TIMER_CANCEL"
        const val EXTRA_SLEEP_TIMER_MINUTES = "sleep_timer_minutes"
        const val EXTRA_SLEEP_FINISH_CURRENT = "sleep_finish_current"
        const val EXTRA_SLEEP_FADE_OUT = "sleep_fade_out"
        private const val SHAKE_THRESHOLD = 25f
        private const val SHAKE_COOLDOWN_MS = 3_000L
        private const val SHAKE_EXTENSION_MS = 10 * 60_000L
        private const val SLEEP_END_FADE_MS = 10_000L
        const val ACTION_WIDGET_SHUFFLE = "com.beatlyd.action.WIDGET_SHUFFLE"
        const val ACTION_WIDGET_REPEAT = "com.beatlyd.action.WIDGET_REPEAT"
        const val ACTION_WIDGET_FAVORITE = "com.beatlyd.action.WIDGET_FAVORITE"
        const val ACTION_WIDGET_TOGGLE = "com.beatlyd.action.WIDGET_TOGGLE"
        const val ACTION_WIDGET_NEXT = "com.beatlyd.action.WIDGET_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.beatlyd.action.WIDGET_PREVIOUS"
        const val WIDGET_UPDATE_INTERVAL_MS = 30_000L
        const val PREFERENCES = "player_settings"
        const val KEY_GAPLESS = "gapless"
        const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
        const val KEY_FADE_SECONDS = "fade_seconds"
        const val KEY_REPLAY_GAIN = "replay_gain"
        const val TICK_MS = 200L
        const val FADE_TICK_MS = 25L
        const val READY_POLL_MS = 20L
        const val READY_TIMEOUT_MS = 8_000L
        const val QUEUE_CHUNK_SIZE = 128
        const val QUEUE_REFILL_THRESHOLD = 48
        const val MIN_CROSSFADE_MS = 150L
    }
}
