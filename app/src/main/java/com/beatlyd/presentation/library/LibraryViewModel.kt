package com.beatlyd.presentation.library

import kotlinx.coroutines.isActive
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.beatlyd.data.local.FolderAccessStore
import com.beatlyd.data.local.MusicFolderRule
import com.beatlyd.data.local.FolderTreeScanner
import com.beatlyd.data.local.MediaStoreLibraryScanner
import com.beatlyd.data.local.ScanProgress
import com.beatlyd.data.repository.RoomLibraryRepository
import com.beatlyd.data.metadata.OnlineMetadataClient
import com.beatlyd.data.metadata.SongMetadataSuggestion
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.relation.AlbumSummary
import com.beatlyd.data.local.relation.GenreSummary
import com.beatlyd.domain.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.Calendar

data class LibraryScanState(
    val isRunning: Boolean = false,
    val showProgress: Boolean = false,
    val incremental: Boolean = false,
    val progress: ScanProgress = ScanProgress(),
    val scannedTracks: Int = 0,
    val removedTracks: Int = 0,
    val completed: Boolean = false,
    val cancelled: Boolean = false,
    val errorMessage: String? = null,
)

data class LibrarySearchResults(
    val songs: List<Song> = emptyList(),
    val albums: List<com.beatlyd.data.local.relation.AlbumSummary> = emptyList(),
    val artists: List<ArtistEntity> = emptyList(),
    val playlists: List<com.beatlyd.data.local.entity.PlaylistEntity> = emptyList(),
    val genres: List<GenreSummary> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val repository: RoomLibraryRepository,
    private val mediaStoreScanner: MediaStoreLibraryScanner,
    private val folderScanner: FolderTreeScanner,
    private val folderAccessStore: FolderAccessStore,
    private val metadataClient: OnlineMetadataClient,
    private val applicationContext: Context,
) : ViewModel() {
    init {
        viewModelScope.launch {
            val libraryPrefs = applicationContext.getSharedPreferences("beatlyd_library", Context.MODE_PRIVATE)
            val defaultSeparators = setOf(";", "/", "&", ",", "feat", "ft", "vs", "x", "and", "with", "y", "e", "con")
            val storedSeparators = libraryPrefs.getStringSet("artist_separators", defaultSeparators) ?: defaultSeparators
            com.beatlyd.data.local.ArtistCreditParser.configure(
                libraryPrefs.getBoolean("multiple_artists", true),
                storedSeparators,
            )
            val defaultGenres = setOf(";", "/", "&", ",", "+")
            com.beatlyd.data.local.GenreCreditParser.configure(
                libraryPrefs.getBoolean("multiple_genres", true),
                libraryPrefs.getStringSet("genre_separators", defaultGenres) ?: defaultGenres,
            )
            // Defer heavy DB maintenance until after the first frame renders so the app
            // opens instantly; the repair/consolidation runs in the background on I/O.
            kotlinx.coroutines.delay(800L)
            val repairs = applicationContext.getSharedPreferences("beatlyd_data_repairs", Context.MODE_PRIVATE)
            if (!repairs.getBoolean("disc_and_text_repair_v5", false)) {
                repository.refreshStoredEmbeddedMetadataAndArtists(applicationContext)
                repository.repairStoredMetadataText()
                repository.consolidateArtists()
                repairs.edit().putBoolean("disc_and_text_repair_v5", true).apply()
            }
            repository.rebuildMissingSearchIndex()
            startAutomaticTagCompletion()
        }
    }
    private val mutableSearchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = mutableSearchQuery.asStateFlow()
    private val mutableSongSort = MutableStateFlow(0)
    private val mutableSongAscending = MutableStateFlow(true)
    private val mutableAlbumSort = MutableStateFlow(2)
    private val mutableAlbumAscending = MutableStateFlow(false)
    private val mutableArtistSort = MutableStateFlow(1)
    private val mutableArtistAscending = MutableStateFlow(false)
    val songSort = mutableSongSort.asStateFlow()
    val songAscending = mutableSongAscending.asStateFlow()
    val albumSort = mutableAlbumSort.asStateFlow()
    val albumAscending = mutableAlbumAscending.asStateFlow()
    val artistSort = mutableArtistSort.asStateFlow()
    val artistAscending = mutableArtistAscending.asStateFlow()
    val songs = combine(mutableSearchQuery.debounce(250), mutableSongSort, mutableSongAscending) { query, sort, ascending -> Triple(query, sort, ascending) }
        .flatMapLatest { (query, sort, ascending) -> repository.pagedSongs(query, sort, ascending) }.cachedIn(viewModelScope)
    val albums = combine(mutableAlbumSort, mutableAlbumAscending) { sort, ascending -> sort to ascending }
        .flatMapLatest { (sort, ascending) -> repository.pagedAlbums(sort, ascending) }.cachedIn(viewModelScope)
    val artists = combine(mutableArtistSort, mutableArtistAscending) { sort, ascending -> sort to ascending }
        .flatMapLatest { (sort, ascending) -> repository.pagedArtists(sort, ascending) }.cachedIn(viewModelScope)
    val recentlyPlayedArtists = repository.observeRecentlyPlayedArtists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val genres = repository.pagedGenres().cachedIn(viewModelScope)
    val playlists = repository.observePlaylists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val songCount = repository.observeCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val listeningStats = repository.observeListeningStats().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), com.beatlyd.data.local.relation.ListeningStats(0, 0, 0),
    )
    fun observeWrappedTime(start: Long, end: Long) = repository.observeWrappedTime(start, end)
    fun observeWrapped(startEpochMs: Long, endEpochMs: Long) = repository.observeWrapped(startEpochMs, endEpochMs)
    fun observeListeningSessionStats(startEpochMs: Long, endEpochMs: Long) = repository.observeListeningSessionStats(startEpochMs, endEpochMs)
    fun observeListeningHeatmap(startEpochMs: Long, endEpochMs: Long) = repository.observeListeningHeatmap(startEpochMs, endEpochMs)
    fun observeSong(id: Long) = repository.observeSong(id)
    val homeAlbums = repository.observeHomeAlbums().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val homeArtists = repository.observeHomeArtists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val topListeningArtists = repository.observeTopListeningArtists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val topListeningAlbums = repository.observeTopListeningAlbums().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val topListeningGenres = repository.observeTopListeningGenres().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val listeningInsights = repository.observeListeningSessionsSince(System.currentTimeMillis() - 400L * 24L * 60L * 60L * 1_000L)
        .map { sessions ->
            val calendar = Calendar.getInstance()
            fun dayStart(time: Long): Long = (calendar.clone() as Calendar).apply { timeInMillis = time; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
            val daily = sessions.groupBy { dayStart(it.startedAtEpochMs) }.mapValues { (_, rows) -> rows.sumOf { it.listenedMillis } }
            val today = dayStart(System.currentTimeMillis())
            fun dayOffset(day: Long, offset: Int): Long = (calendar.clone() as Calendar).apply {
                timeInMillis = day
                add(Calendar.DAY_OF_YEAR, offset)
            }.timeInMillis
            val history = (364 downTo 0).map { delta ->
                val day = dayOffset(today, -delta)
                com.beatlyd.data.local.relation.DailyListeningPoint(day, daily[day] ?: 0L)
            }
            val daySet = daily.filterValues { it > 0L }.keys
            var streak = 0
            var cursor = if (today in daySet) today else dayOffset(today, -1)
            while (cursor in daySet) { streak++; cursor = dayOffset(cursor, -1) }
            var morning = 0L; var afternoon = 0L; var night = 0L
            val heatmap = LongArray(7 * 6)
            sessions.forEach { session ->
                calendar.timeInMillis = session.startedAtEpochMs
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val dayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
                heatmap[dayIndex * 6 + (hour / 4).coerceIn(0, 5)] += session.listenedMillis
                when (hour) {
                    in 5..11 -> morning += session.listenedMillis
                    in 12..17 -> afternoon += session.listenedMillis
                    else -> night += session.listenedMillis
                }
            }
            com.beatlyd.data.local.relation.ListeningInsights(
                lastSevenDays = history.takeLast(7), morningMillis = morning, afternoonMillis = afternoon,
                nightMillis = night, streakDays = streak, sessions = sessions.size, dailyHistory = history,
                hourlyHeatmap = heatmap.toList(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.beatlyd.data.local.relation.ListeningInsights())
    val recentlyPlayed = repository.observeRecentlyPlayed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentlyAdded = repository.observeRecentlyAdded().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mostPlayed = repository.observeMostPlayed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mostRepeated = repository.observeRepeatedSongs(System.currentTimeMillis() - 60L * 24 * 60 * 60 * 1000).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val favorites = repository.observeFavorites().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val pinnedSongs = repository.observePinned().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val homePinsPreferences = applicationContext.getSharedPreferences("beatlyd_home_pins", Context.MODE_PRIVATE)
    private val mutablePinnedArtistIds = MutableStateFlow(homePinsPreferences.getStringSet("artists", emptySet<String>()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet())
    val pinnedArtistIds: StateFlow<Set<Long>> = mutablePinnedArtistIds.asStateFlow()
    private val mutablePinnedPlaylistIds = MutableStateFlow(homePinsPreferences.getStringSet("playlists", emptySet<String>()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet())
    val pinnedPlaylistIds: StateFlow<Set<Long>> = mutablePinnedPlaylistIds.asStateFlow()
    private fun readPinnedAlbums(): List<com.beatlyd.data.local.relation.AlbumSummary> = runCatching {
        val values = org.json.JSONArray(homePinsPreferences.getString("albums", "[]"))
        (0 until values.length()).mapNotNull { index -> values.optJSONObject(index)?.let { row ->
            com.beatlyd.data.local.relation.AlbumSummary(
                albumTitle = row.optString("title"), artistDisplay = row.optString("artist"),
                trackCount = row.optInt("tracks"), albumId = row.optLong("id").takeIf { it > 0L },
                artworkUri = row.optString("artwork").takeIf(String::isNotBlank),
                contentUri = row.optString("content").takeIf(String::isNotBlank),
                albumArtistDisplay = row.optString("albumArtist").takeIf(String::isNotBlank),
            )
        } }
    }.getOrDefault(emptyList())
    private val mutablePinnedAlbums = MutableStateFlow(readPinnedAlbums())
    val pinnedAlbums: StateFlow<List<com.beatlyd.data.local.relation.AlbumSummary>> = mutablePinnedAlbums.asStateFlow()
    val blacklisted = repository.observeBlacklisted().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val rediscover = repository.observeRediscover(System.currentTimeMillis() - REDISCOVER_AGE_MS).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    fun setArtistPinned(id: Long, pinned: Boolean) {
        val updated = mutablePinnedArtistIds.value.toMutableSet().apply { if (pinned) add(id) else remove(id) }.toSet()
        mutablePinnedArtistIds.value = updated
        homePinsPreferences.edit().putStringSet("artists", updated.map { it.toString() }.toSet()).apply()
    }
    fun setPlaylistPinned(id: Long, pinned: Boolean) {
        val updated = mutablePinnedPlaylistIds.value.toMutableSet().apply { if (pinned) add(id) else remove(id) }.toSet()
        mutablePinnedPlaylistIds.value = updated
        homePinsPreferences.edit().putStringSet("playlists", updated.map { it.toString() }.toSet()).apply()
    }
    fun setAlbumPinned(album: com.beatlyd.data.local.relation.AlbumSummary, pinned: Boolean) {
        val key: (com.beatlyd.data.local.relation.AlbumSummary) -> String = { it.albumId?.toString() ?: "${it.albumTitle}\u001f${it.artistDisplay}" }
        val updated = (mutablePinnedAlbums.value.filterNot { key(it) == key(album) } + if (pinned) listOf(album) else emptyList())
        mutablePinnedAlbums.value = updated
        val json = org.json.JSONArray().apply { updated.forEach { item ->
            put(org.json.JSONObject().put("id", item.albumId ?: 0L).put("title", item.albumTitle).put("artist", item.artistDisplay)
                .put("tracks", item.trackCount).put("artwork", item.artworkUri).put("content", item.contentUri).put("albumArtist", item.albumArtistDisplay))
        } }
        homePinsPreferences.edit().putString("albums", json.toString()).apply()
    }
    fun observeArtistsByIds(ids: List<Long>) = repository.observeArtistsByIds(ids)
    private val mutableFolderRules = MutableStateFlow(folderAccessStore.rules())
    val folderRules: StateFlow<List<MusicFolderRule>> = mutableFolderRules.asStateFlow()

    private val mutableScanState = MutableStateFlow(LibraryScanState())
    val scanState: StateFlow<LibraryScanState> = mutableScanState.asStateFlow()
    private var scanJob: Job? = null
    private var scanCheckJob: Job? = null
    private val mutableLyricsText = MutableStateFlow<String?>(null)
    val lyricsText: StateFlow<String?> = mutableLyricsText.asStateFlow()
    private var lyricsJob: Job? = null
    private var artistLookupJob: Job? = null
    private val artistMetadataJobs = mutableMapOf<Long, Job>()
    private val artistMetadataSemaphore = Semaphore(permits = 3)
    private val lyricsLookupAttempts = mutableSetOf<Long>()
    private var albumLookupJob: Job? = null
    private var activeListeningSessionId: Long? = null
    private var lastListeningTransition: Long? = null
    private var listeningStartJob: kotlinx.coroutines.Job? = null
    private val mutableLyricsLookupRunning = MutableStateFlow(false)
    private val mutableMetadataSuggestion = MutableStateFlow<Pair<Long, List<SongMetadataSuggestion>>?>(null)
    private val mutableMetadataLookupRunning = MutableStateFlow(false)
    val lyricsLookupRunning: StateFlow<Boolean> = mutableLyricsLookupRunning.asStateFlow()
    val metadataSuggestion: StateFlow<Pair<Long, List<SongMetadataSuggestion>>?> = mutableMetadataSuggestion.asStateFlow()
    val metadataLookupRunning: StateFlow<Boolean> = mutableMetadataLookupRunning.asStateFlow()
    private val mutableArtworkLookupRunning = MutableStateFlow(false)
    val artworkLookupRunning: StateFlow<Boolean> = mutableArtworkLookupRunning.asStateFlow()
    private val mutableDownloadedArtwork = MutableStateFlow<Pair<Long, String>?>(null)
    val downloadedArtwork: StateFlow<Pair<Long, String>?> = mutableDownloadedArtwork.asStateFlow()
    private val mutableArtistDetail = MutableStateFlow<ArtistEntity?>(null)
    val artistDetail: StateFlow<ArtistEntity?> = mutableArtistDetail.asStateFlow()
    private val mutableArtistPhotoOptions = MutableStateFlow<List<com.beatlyd.data.metadata.ArtistPhotoOption>>(emptyList())
    val artistPhotoOptions: StateFlow<List<com.beatlyd.data.metadata.ArtistPhotoOption>> = mutableArtistPhotoOptions.asStateFlow()
    private val mutableArtistPhotoSearchRunning = MutableStateFlow(false)
    val artistPhotoSearchRunning: StateFlow<Boolean> = mutableArtistPhotoSearchRunning.asStateFlow()
    private val mutableArtistSongs = MutableStateFlow<List<Song>>(emptyList())
    val artistSongs: StateFlow<List<Song>> = mutableArtistSongs.asStateFlow()
    private val mutableArtistControls = MutableStateFlow(ArtistScreenControls())
    private val mutableArtistBioExtras = MutableStateFlow<Map<Long, ArtistBioExtra>>(emptyMap())
    private val mutableArtistReleaseTypes = MutableStateFlow<Map<Long, String>>(emptyMap())
    private var artistBioRetryJob: Job? = null

    val artistDetailUiState: StateFlow<ArtistDetailUiState> = combine(
        mutableArtistDetail,
        mutableArtistSongs,
        mutableArtistControls,
        mutableArtistBioExtras,
        mutableArtistReleaseTypes,
    ) { artist, songs, controls, bioExtras, releaseTypes ->
        buildArtistDetailUiState(artist, songs, controls, bioExtras, releaseTypes)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistDetailUiState(isLoading = true))
    private val mutablePlaylistSongs = MutableStateFlow<List<Song>>(emptyList())
    val playlistSongs: StateFlow<List<Song>> = mutablePlaylistSongs.asStateFlow()
    private val mutableAlbumDescription = MutableStateFlow<String?>(null)
    val albumDescription: StateFlow<String?> = mutableAlbumDescription.asStateFlow()
    private val mutableAlbumSongs = MutableStateFlow<List<Song>>(emptyList())
    val albumSongs: StateFlow<List<Song>> = mutableAlbumSongs.asStateFlow()

    fun updateSearchQuery(value: String) {
        mutableSearchQuery.value = value
    }

    suspend fun searchLibrary(value: String): LibrarySearchResults {
        val term = value.trim()
        if (term.isBlank()) return LibrarySearchResults()
        return try {
            LibrarySearchResults(
                songs = repository.searchSongsNow(term, 40),
                albums = repository.searchAlbumsNow(term, 30),
                artists = repository.searchArtistsNow(term, 30).map { it.artist },
                playlists = repository.searchPlaylistsNow(term, 30),
                genres = repository.allGenres().filter { com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.genreDisplay).contains(com.beatlyd.data.local.MetadataTextNormalizer.searchKey(term)) }.take(30),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            LibrarySearchResults()
        }
    }

    suspend fun indexForSongs(letter: Char): Int = repository.songIndexForLetter(letter, mutableSearchQuery.value)
    suspend fun indexForAlbums(letter: Char): Int = repository.albumIndexForLetter(letter)
    suspend fun indexForArtists(letter: Char): Int = repository.artistIndexForLetter(letter)
    suspend fun indexForPlaylists(letter: Char): Int = repository.playlistIndexForLetter(letter)

    fun setSongSort(mode: Int) { mutableSongSort.value = mode }
    fun setSongAscending(value: Boolean) { mutableSongAscending.value = value }
    fun setAlbumSort(mode: Int) { mutableAlbumSort.value = mode }
    fun setAlbumAscending(value: Boolean) { mutableAlbumAscending.value = value }
    fun setArtistSort(mode: Int) { mutableArtistSort.value = mode }
    fun setArtistAscending(value: Boolean) { mutableArtistAscending.value = value }

    fun checkForNewSongs(showProgressImmediately: Boolean = false) {
        if (scanJob?.isActive == true || scanCheckJob?.isActive == true) return
        scanCheckJob = viewModelScope.launch {
            val hasLibrary = repository.songCountNow() > 0
            startScan(includeMediaStore = true, incremental = hasLibrary, showProgressImmediately = showProgressImmediately)
        }
    }

    /** User-requested library refresh rereads embedded tags; automatic checks remain incremental. */
    fun scanLibrary() = startScan(includeMediaStore = true, incremental = false, showProgressImmediately = true)

    fun scanSelectedFolder(uri: Uri) {
        folderAccessStore.add(uri)
        refreshFolderRules()
        startScan(includeMediaStore = false, showProgressImmediately = true)
    }

    fun checkChangedFolder(uri: Uri) {
        startScan(includeMediaStore = false, incremental = true, changedFolder = uri)
    }

    fun excludeFolder(uri: Uri) {
        folderAccessStore.addExcluded(uri)
        refreshFolderRules()
        val prefix = folderAccessStore.pathKey(uri)
        viewModelScope.launch {
            if (prefix != null) repository.excludePath(prefix)
            startScan(includeMediaStore = true, incremental = repository.songCountNow() > 0)
        }
    }

    fun removeFolder(rule: MusicFolderRule) {
        folderAccessStore.remove(rule.uri, rule.excluded)
        mutableFolderRules.value = folderAccessStore.rules()
        viewModelScope.launch {
            startScan(includeMediaStore = true, incremental = repository.songCountNow() > 0)
        }
    }

    private fun refreshFolderRules() {
        mutableFolderRules.value = folderAccessStore.rules()
    }

    fun recordPlayback(songId: Long) {
        viewModelScope.launch { repository.recordPlay(songId, System.currentTimeMillis()) }
    }

    fun startListeningSession(songId: Long, transition: Long) {
        if (lastListeningTransition == transition) return
        lastListeningTransition = transition
        activeListeningSessionId = null
        listeningStartJob?.cancel()
        listeningStartJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.recordPlay(songId, now)
            activeListeningSessionId = repository.startListeningSession(songId, now)
        }
    }

    fun addListenedTime(deltaMillis: Long) {
        activeListeningSessionId?.let { id -> viewModelScope.launch { repository.addListenedTime(id, deltaMillis) } }
    }

    fun loadLyrics(songId: Long?) {
        lyricsJob?.cancel()
        mutableLyricsText.value = null
        if (songId == null) return
        lyricsJob = viewModelScope.launch {
            val local = repository.lyricsForSong(songId)
            mutableLyricsText.value = local
            if (local.isNullOrBlank() && lyricsLookupAttempts.add(songId)) {
                // Let Media3 deliver embedded ID3/Vorbis lyrics first; use the network only
                // if the current file does not contain them.
                delay(700L)
                val embedded = repository.lyricsForSong(songId)
                if (!embedded.isNullOrBlank()) {
                    mutableLyricsText.value = embedded
                    return@launch
                }
                lookupLyrics(songId, mutablePlaybackTitle.value, mutablePlaybackArtist.value, mutablePlaybackAlbum.value, mutablePlaybackDuration.value)
            }
        }
    }

    private var mutablePlaybackTitle = MutableStateFlow("")
    private var mutablePlaybackArtist = MutableStateFlow("")
    private var mutablePlaybackAlbum = MutableStateFlow("")
    private var mutablePlaybackDuration = MutableStateFlow(0L)
    fun setCurrentLyricsTrack(title: String, artist: String, album: String, durationMs: Long) {
        mutablePlaybackTitle.value = title
        mutablePlaybackArtist.value = artist
        mutablePlaybackAlbum.value = album
        mutablePlaybackDuration.value = durationMs
    }

    suspend fun lyricsForDraft(songId: Long): String = repository.lyricsForSong(songId).orEmpty()
    suspend fun searchLyricsForDraft(song: Song): String? {
        mutableLyricsLookupRunning.value = true
        return try { metadataClient.findLyrics(song.title, song.artistDisplay, song.albumTitle.orEmpty(), song.durationMs) }
        finally { mutableLyricsLookupRunning.value = false }
    }
    fun findLyrics(songId: Long, title: String, artist: String, album: String, durationMs: Long) {
        if (mutableLyricsLookupRunning.value) return
        lyricsLookupAttempts.remove(songId)
        viewModelScope.launch { lookupLyrics(songId, title, artist, album, durationMs) }
    }

    fun findAlbumMetadata(songId: Long, album: String, artist: String) {
        viewModelScope.launch {
            mutableMetadataLookupRunning.value = true
            mutableMetadataSuggestion.value = null
            try { mutableMetadataSuggestion.value = songId to metadataClient.findAlbumMetadataOptions(album, artist) }
            finally { mutableMetadataLookupRunning.value = false }
        }
    }

    private var tagCompletionJob: kotlinx.coroutines.Job? = null
    fun startAutomaticTagCompletion() {
        if (tagCompletionJob?.isActive == true) return
        val prefs = applicationContext.getSharedPreferences("beatlyd_images", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_complete_tags", true)) return
        tagCompletionJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            kotlinx.coroutines.delay(30_000L)
            val attempts = applicationContext.getSharedPreferences("tag_completion", Context.MODE_PRIVATE)
            val songs = repository.allSongsForQueue()
            for (song in songs) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) break
                val connectivity = applicationContext.getSystemService(android.net.ConnectivityManager::class.java)
                val network = connectivity?.activeNetwork ?: break
                if (connectivity.getNetworkCapabilities(network)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) != true) break
                val attemptKey = "song_" + song.id
                if (System.currentTimeMillis() - attempts.getLong(attemptKey, 0) < 30L * 86_400_000L) continue
                val uri = android.net.Uri.parse(song.contentUri)
                val name = runCatching {
                    applicationContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                }.getOrNull() ?: continue
                val local = com.beatlyd.data.metadata.AudioTagReader.read(applicationContext, song.contentUri, name, includeArtwork = false).tags
                if (local.year != null) repository.fillYear(song.id, local.year)
                if (local.year != null && !local.isrc.isNullOrBlank() && !local.label.isNullOrBlank() && !local.upc.isNullOrBlank() && !local.copyright.isNullOrBlank()) {
                    attempts.edit().putLong(attemptKey, System.currentTimeMillis()).apply()
                    continue
                }
                val found = runCatching { metadataClient.verifiedExtendedTags(song) }.getOrNull()
                if (found != null) {
                    val json = org.json.JSONObject().put("year", found.year).put("isrc", found.isrc)
                        .put("label", found.label).put("upc", found.upc).put("copyright", found.copyright)
                    attempts.edit().putString("details_" + song.id, json.toString()).apply()
                    val missing = com.beatlyd.data.metadata.ExtendedTags(
                        copyright = found.copyright.takeIf { local.copyright.isNullOrBlank() },
                        isrc = found.isrc.takeIf { local.isrc.isNullOrBlank() },
                        label = found.label.takeIf { local.label.isNullOrBlank() },
                        upc = found.upc.takeIf { local.upc.isNullOrBlank() },
                        year = found.year.takeIf { local.year == null },
                    )
                    val written = missing != com.beatlyd.data.metadata.ExtendedTags() &&
                        com.beatlyd.data.metadata.AudioTagWriter(applicationContext).write(song, null, missing, fillMissing = true).isSuccess
                    if (written && found.year != null) repository.fillYear(song.id, found.year)
                }
                attempts.edit().putLong(attemptKey, System.currentTimeMillis()).apply()
                kotlinx.coroutines.delay(2500)
            }
        }
    }

    fun cachedExtendedTags(id: Long): com.beatlyd.data.metadata.ExtendedTags {
        val raw = applicationContext.getSharedPreferences("tag_completion", Context.MODE_PRIVATE).getString("details_" + id, null)
            ?: return com.beatlyd.data.metadata.ExtendedTags()
        return runCatching {
            val json = org.json.JSONObject(raw)
            com.beatlyd.data.metadata.ExtendedTags(copyright = json.optString("copyright").takeIf(String::isNotBlank), isrc = json.optString("isrc").takeIf(String::isNotBlank),
                label = json.optString("label").takeIf(String::isNotBlank), upc = json.optString("upc").takeIf(String::isNotBlank),
                year = json.optInt("year").takeIf { it > 0 })
        }.getOrDefault(com.beatlyd.data.metadata.ExtendedTags())
    }

    private val automaticSuggestions = mutableMapOf<Long, List<com.beatlyd.data.metadata.SongMetadataSuggestion>>()
    private val automaticAttempts = mutableSetOf<Long>()
    fun loadAutomaticImages(song: Song) {
        val prefs = applicationContext.getSharedPreferences("beatlyd_images", Context.MODE_PRIVATE)
        val policy = prefs.getString("metadata_policy", "Nunca") ?: "Nunca"
        val autoCover = prefs.getBoolean("auto_cover", false)
        if (policy == "Nunca" && !autoCover) return
        val connectivity = applicationContext.getSystemService(android.net.ConnectivityManager::class.java)
        val network = connectivity?.activeNetwork ?: return
        val wifi = connectivity.getNetworkCapabilities(network)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
        if (policy == "Wi-Fi" && !wifi || !automaticAttempts.add(song.id)) return
        viewModelScope.launch {
            if (policy != "Nunca" && song.year == null) {
                val options = runCatching { metadataClient.findSongMetadataOptions(song.title, song.artistDisplay, song.durationMs) }.getOrDefault(emptyList())
                automaticSuggestions[song.id] = options
            }
            if (autoCover && song.artworkUri.isNullOrBlank() && !song.albumTitle.isNullOrBlank()) {
                val hasEmbedded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(applicationContext, android.net.Uri.parse(song.contentUri))
                        retriever.embeddedPicture != null
                    } catch (_: Exception) { false } finally { runCatching { retriever.release() } }
                }
                if (!hasEmbedded) findAlbumArtwork(song.id, song.albumTitle, song.artistDisplay)
            }
        }
    }

    fun findSongMetadata(songId: Long, title: String, artist: String, durationMs: Long) {
        viewModelScope.launch {
            automaticSuggestions.remove(songId)?.let { cached ->
                mutableMetadataSuggestion.value = songId to cached
                return@launch
            }
            mutableMetadataLookupRunning.value = true
            mutableMetadataSuggestion.value = null
            try {
                mutableMetadataSuggestion.value = songId to metadataClient.findSongMetadataOptions(title, artist, durationMs)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableMetadataSuggestion.value = null
            } finally {
                mutableMetadataLookupRunning.value = false
            }
        }
    }

    private suspend fun lookupLyrics(songId: Long, title: String, artist: String, album: String, durationMs: Long) {
        if (mutableLyricsLookupRunning.value) return
        mutableLyricsLookupRunning.value = true
        try {
            val lyrics = metadataClient.findLyrics(title, artist, album, durationMs)
            if (!lyrics.isNullOrBlank()) {
                repository.saveLyrics(songId, lyrics)
                mutableLyricsText.value = lyrics
            }
        } finally {
            mutableLyricsLookupRunning.value = false
        }
    }

    fun saveLyrics(songId: Long, lyrics: String) {
        viewModelScope.launch {
            repository.saveLyrics(songId, lyrics)
            mutableLyricsText.value = lyrics
        }
    }

    fun updateSongMetadata(songId: Long, title: String, artist: String, album: String, albumArtist: String, composer: String, genre: String, year: Int?, track: Int?, disc: Int?, onSaved: (Boolean) -> Unit = {}) {
        saveAudioTags(songId, com.beatlyd.data.metadata.AudioTagEdit(title, artist, album, albumArtist, composer, genre, year, track, disc), onSaved)
    }

    fun saveAudioTags(songId: Long, edit: com.beatlyd.data.metadata.AudioTagEdit, onSaved: (Boolean) -> Unit = {}) {
        saveAudioTagsBatch(listOf(songId to edit)) { onSaved(it.metadataSaved == 1) }
    }

    data class AudioTagBatchSaveResult(
        val metadataSaved: Int,
        val fileTagsWritten: Int?,
        val fileTagFailures: List<String>,
    )

    fun saveAudioTagsBatch(
        edits: List<Pair<Long, com.beatlyd.data.metadata.AudioTagEdit>>,
        writeFileTags: Boolean = true,
        onFinished: (AudioTagBatchSaveResult) -> Unit,
    ) {
        viewModelScope.launch {
            var metadataSaved = 0
            var fileTagsWritten = 0
            val fileTagFailures = mutableListOf<String>()
            val writer = com.beatlyd.data.metadata.AudioTagWriter(applicationContext)
            for ((id, edit) in edits) {
                val song = repository.songById(id)
                if (song == null) {
                    fileTagFailures += "No se encontró una pista de la biblioteca."
                    continue
                }
                val savedToLibrary = runCatching {
                    repository.updateSongMetadata(id, edit.title, edit.artist, edit.album, edit.albumArtist, edit.composer, edit.genre, edit.year, edit.track, edit.disc)
                }.isSuccess
                if (!savedToLibrary) {
                    fileTagFailures += "No se pudieron actualizar los datos de la biblioteca."
                    continue
                }
                metadataSaved++
                if (edit.changeArtwork) {
                    runCatching { repository.updateSongArtwork(id, edit.artworkUri) }
                        .onFailure { fileTagFailures += "Los metadatos se guardaron, pero no se pudo actualizar la portada local." }
                }
                if (writeFileTags) {
                    val tagResult = withContext(Dispatchers.IO) { writer.write(song, edit) }
                    if (tagResult.isSuccess) fileTagsWritten++
                    else fileTagFailures += tagResult.exceptionOrNull()?.message ?: "El formato o el proveedor no permite escribir tags."
                }
            }
            if (edits.any { it.second.changeArtwork }) {
                applicationContext.getSharedPreferences("beatlyd_images", Context.MODE_PRIVATE)
                    .edit().putLong("artwork_revision", System.currentTimeMillis()).apply()
            }
            // Detail screens keep an in-memory snapshot of their track rows. Refresh those rows
            // immediately after Room has committed so the user sees edited values without
            // leaving and reopening the page.
            val refreshed = edits.mapNotNull { (id, _) -> repository.songById(id) }.associateBy { it.id }
            if (refreshed.isNotEmpty()) {
                fun refreshRows(rows: List<Song>) = rows.map { refreshed[it.id] ?: it }
                mutableAlbumSongs.value = refreshRows(mutableAlbumSongs.value)
                mutableArtistSongs.value = refreshRows(mutableArtistSongs.value)
                mutablePlaylistSongs.value = refreshRows(mutablePlaylistSongs.value)
            }
            onFinished(AudioTagBatchSaveResult(metadataSaved, fileTagsWritten.takeIf { writeFileTags }, fileTagFailures))
        }
    }

    fun toggleFavorite(songId: Long) {
        mutablePlaylistSongs.value = mutablePlaylistSongs.value.map { song ->
            if (song.id == songId) song.copy(isFavorite = !song.isFavorite) else song
        }
        viewModelScope.launch { repository.toggleFavorite(songId) }
    }
    fun setSongPinned(songId: Long, pinned: Boolean) { viewModelScope.launch { repository.setSongPinned(songId, pinned) } }
    fun setSongBlacklisted(songId: Long, blacklisted: Boolean) { viewModelScope.launch { repository.setSongBlacklisted(songId, blacklisted) } }
    private fun artistPhotoPreferences() = applicationContext.getSharedPreferences("artist_photo_sources", Context.MODE_PRIVATE)

    private fun migrateLegacyArtistPhoto(artist: ArtistEntity) {
        val uri = artist.imageUri ?: return
        if (!uri.contains("/artist-artwork/") || artistPhotoPreferences().contains(artist.id.toString())) return
        viewModelScope.launch {
            val photo = metadataClient.downloadPrimaryArtistPhoto(artist.name, artist.id) ?: return@launch
            val latest = repository.artistById(artist.id)
            if (latest?.imageUri == uri && !artistPhotoPreferences().contains(artist.id.toString())) {
                repository.chooseArtistImage(artist.id, photo)
                artistPhotoPreferences().edit().putString(artist.id.toString(), "Deezer").apply()
                if (mutableArtistDetail.value?.id == artist.id) mutableArtistDetail.value = repository.artistById(artist.id)
            }
        }
    }

    fun chooseArtistImage(artistId: Long, uri: Uri) {
        viewModelScope.launch {
            artistPhotoPreferences().edit().putString(artistId.toString(), "manual").apply()
            repository.chooseArtistImage(artistId, uri.toString())
            mutableArtistDetail.value = repository.artistById(artistId)
        }
    }
    fun searchArtistPhotos(name: String) {
        if (mutableArtistPhotoSearchRunning.value) return
        viewModelScope.launch {
            mutableArtistPhotoSearchRunning.value = true
            mutableArtistPhotoOptions.value = emptyList()
            try {
                mutableArtistPhotoOptions.value = metadataClient.searchArtistPhotos(name)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableArtistPhotoOptions.value = emptyList()
            }
            finally { mutableArtistPhotoSearchRunning.value = false }
        }
    }
    fun chooseOnlineArtistPhoto(artistId: Long, option: com.beatlyd.data.metadata.ArtistPhotoOption) {
        viewModelScope.launch {
            try {
                val localUri = metadataClient.downloadArtistPhoto(option.imageUrl, artistId) ?: return@launch
                artistPhotoPreferences().edit().putString(artistId.toString(), "manual").apply()
                repository.chooseArtistImage(artistId, localUri)
                mutableArtistDetail.value = repository.artistById(artistId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Unit
            }
        }
    }
    fun addArtistTag(artistId: Long, tag: String) {
        if (tag.isBlank()) return
        viewModelScope.launch { repository.addArtistTag(artistId, tag); mutableArtistDetail.value = repository.artistById(artistId) }
    }
    fun removeArtistTag(artistId: Long, tag: String) {
        viewModelScope.launch { repository.removeArtistTag(artistId, tag); mutableArtistDetail.value = repository.artistById(artistId) }
    }
    fun setPlaylistArtwork(playlistId: Long, uri: Uri) {
        viewModelScope.launch { repository.setPlaylistArtwork(playlistId, uri.toString()) }
    }
    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch { repository.addToPlaylist(playlistId, listOf(song)) }
    }
    fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch { repository.addSongsToPlaylist(playlistId, songs) }
    }
    fun importPlaylist(name: String, contents: String, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val librarySongs = repository.allSongsForQueue()
            val normalizedSongs = librarySongs.associateBy { com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.title) }
            val rows = contents.removePrefix("\uFEFF").lineSequence().map(String::trim).filter(String::isNotBlank)
            val imported = linkedSetOf<Long>()
            if (rows.any { it.startsWith("#EXTM3U", ignoreCase = true) }) {
                var extendedTitle: String? = null
                rows.forEach { entry ->
                    if (entry.startsWith("#EXTINF:", ignoreCase = true)) {
                        extendedTitle = entry.substringAfter(',', "").trim().takeIf(String::isNotBlank)
                        return@forEach
                    }
                    if (entry.startsWith('#')) return@forEach
                    val nameKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(entry.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.'))
                    val extInfo = extendedTitle
                    val titleFromInfo = extInfo?.substringAfterLast(" - ", extInfo)?.trim().orEmpty()
                    val titleKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(titleFromInfo)
                    val match = normalizedSongs[titleKey]?.takeIf { titleKey.isNotBlank() }
                        ?: normalizedSongs[nameKey]
                        ?: librarySongs.firstOrNull { com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.title) == titleKey && titleKey.isNotBlank() }
                    match?.let { imported += it.id }
                    extendedTitle = null
                }
            } else {
                val csvRows = rows.map { line -> parseCsvLine(line) }
                val header = csvRows.firstOrNull().orEmpty().map { it.lowercase() }
                val hasHeader = header.any { it in setOf("title", "track", "song", "canción", "cancion") }
                val titleColumn = if (hasHeader) header.indexOfFirst { it in setOf("title", "track", "song", "canción", "cancion") }.coerceAtLeast(0) else 0
                val artistColumn = if (hasHeader) header.indexOfFirst { it in setOf("artist", "artista") } else 1
                csvRows.drop(if (hasHeader) 1 else 0).forEach { row ->
                    val titleKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(row.getOrNull(titleColumn))
                    val artistKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(row.getOrNull(artistColumn))
                    val match = normalizedSongs[titleKey]?.takeIf { artistKey.isBlank() || com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.artistDisplay).contains(artistKey) }
                        ?: librarySongs.firstOrNull { com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.title) == titleKey && (artistKey.isBlank() || com.beatlyd.data.local.MetadataTextNormalizer.searchKey(it.artistDisplay).contains(artistKey)) }
                    match?.let { imported += it.id }
                }
            }
            val matchedSongs = imported.mapNotNull { id -> librarySongs.firstOrNull { it.id == id } }
            val playlistId = repository.createPlaylist(name.ifBlank { "Lista importada" })
            repository.addSongsToPlaylist(playlistId, matchedSongs)
            onComplete(matchedSongs.size)
        }
    }
    fun openPlaylist(playlistId: Long) { viewModelScope.launch { mutablePlaylistSongs.value = repository.songsForPlaylist(playlistId) } }

    private fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            when (val char = line[index]) {
                '"' -> if (quoted && line.getOrNull(index + 1) == '"') { field.append('"'); index++ } else quoted = !quoted
                ',' -> if (quoted) field.append(char) else { fields += field.toString().trim(); field.clear() }
                else -> field.append(char)
            }
            index++
        }
        fields += field.toString().trim()
        return fields
    }

    fun saveAlbumReleaseType(albumId: Long?, releaseType: String) {
        if (albumId == null || albumId <= 0L) return
        val persisted = releaseType.takeUnless { it == "None" }
        mutableArtistReleaseTypes.update { current -> if (persisted == null) current - albumId else current + (albumId to persisted) }
        viewModelScope.launch { repository.saveAlbumReleaseType(albumId, persisted) }
    }
    fun loadAlbumReleaseType(albumId: Long?, onLoaded: (String) -> Unit) {
        if (albumId == null || albumId <= 0L) { onLoaded("None"); return }
        viewModelScope.launch { onLoaded(repository.albumById(albumId)?.releaseType ?: "None") }
    }

    fun openAlbum(album: com.beatlyd.data.local.relation.AlbumSummary) {
        albumLookupJob?.cancel()
        mutableAlbumSongs.value = emptyList()
        mutableAlbumDescription.value = null
        albumLookupJob = viewModelScope.launch {
            mutableAlbumSongs.value = repository.songsForAlbum(album)
            val localDescription = album.albumId?.let { repository.albumById(it)?.description }
            mutableAlbumDescription.value = localDescription
            if (!localDescription.isNullOrBlank()) return@launch
            val description = metadataClient.findAlbumDescription(album.albumTitle, album.artistDisplay)
            if (!description.isNullOrBlank()) {
                album.albumId?.let { repository.saveAlbumDescription(it, description) }
                mutableAlbumDescription.value = description
            }
        }
    }

    /** Opens an album from an already-resolved track list (e.g. the artist's album carousel) so the
     *  detail view never depends on a fragile title/artist text match that can split collaborations. */
    fun openAlbumFromTracks(album: com.beatlyd.data.local.relation.AlbumSummary, tracks: List<Song>) {
        albumLookupJob?.cancel()
        val ordered = tracks.sortedWith(compareBy({ it.discNumber ?: Int.MAX_VALUE }, { it.trackNumber ?: Int.MAX_VALUE }, { it.title.lowercase() }))
        mutableAlbumSongs.value = ordered
        mutableAlbumDescription.value = null
        albumLookupJob = viewModelScope.launch {
            val localDescription = album.albumId?.let { repository.albumById(it)?.description }
            mutableAlbumDescription.value = localDescription
            if (!localDescription.isNullOrBlank()) return@launch
            val description = metadataClient.findAlbumDescription(album.albumTitle, album.artistDisplay)
            if (!description.isNullOrBlank()) {
                album.albumId?.let { repository.saveAlbumDescription(it, description) }
                mutableAlbumDescription.value = description
            }
        }
    }
    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.removeFromPlaylist(playlistId, songId); openPlaylist(playlistId) }
    }

    private val mutableCoverOptions = MutableStateFlow<Pair<Long, List<com.beatlyd.data.metadata.ArtistPhotoOption>>?>(null)
    val coverOptions = mutableCoverOptions.asStateFlow()

    fun searchSongCovers(songId: Long, album: String, artist: String) {
        viewModelScope.launch {
            mutableArtworkLookupRunning.value = true
            mutableCoverOptions.value = null
            try {
                mutableCoverOptions.value = songId to metadataClient.searchAlbumCovers(album, artist)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutableCoverOptions.value = songId to emptyList() }
            finally { mutableArtworkLookupRunning.value = false }
        }
    }

    fun stageSongCover(songId: Long, url: String, onReady: (String?) -> Unit) {
        viewModelScope.launch {
            val uri = runCatching { metadataClient.downloadAlbumPhoto(url, songId) }.getOrNull()
            onReady(uri)
        }
    }

    fun findAlbumArtwork(songId: Long, album: String, artist: String) {
        if (album.isBlank() || mutableArtworkLookupRunning.value) return
        viewModelScope.launch {
            mutableArtworkLookupRunning.value = true
            try {
                val artworkUri = metadataClient.findAlbumArtwork(album, artist, songId)
                if (artworkUri != null) {
                    repository.saveAlbumArtwork(album, artist, artworkUri)
                    mutableDownloadedArtwork.value = songId to artworkUri
                }
            } finally {
                mutableArtworkLookupRunning.value = false
            }
        }
    }

    fun openArtist(id: Long) {
        artistLookupJob?.cancel()
        artistBioRetryJob?.cancel()
        val isSwitchingArtist = mutableArtistControls.value.artistId != id
        if (isSwitchingArtist) {
            mutableArtistDetail.value = null
            mutableArtistSongs.value = emptyList()
        }
        mutableArtistControls.update { current ->
            if (isSwitchingArtist) {
                artistControlsFromPreferences(id)
            } else {
                current.copy(artistId = id, isLoadingArtist = mutableArtistDetail.value == null, bioError = null)
            }
        }
        artistLookupJob = viewModelScope.launch {
            val (songs, localArtist) = coroutineScope {
                val songsDeferred = async { repository.songsForArtist(id) }
                val artistDeferred = async { repository.artistById(id) }
                songsDeferred.await() to artistDeferred.await()
            }
            mutableArtistSongs.value = songs
            mutableArtistReleaseTypes.value = repository.albumReleaseTypes(songs.mapNotNull(Song::albumId).distinct())
            mutableArtistDetail.value = localArtist
            mutableArtistControls.update { it.copy(isLoadingArtist = false) }
            if (localArtist == null) return@launch
            migrateLegacyArtistPhoto(localArtist)
            val language = applicationContext.getSharedPreferences("beatlyd_user", Context.MODE_PRIVATE).getString("language", "es") ?: "es"
            val bioLanguage = applicationContext.getSharedPreferences("beatlyd_bio_languages", Context.MODE_PRIVATE).getString(id.toString(), null)
            if (localArtist.biography.isNullOrBlank() || bioLanguage != language) {
                loadArtistBio(id, localArtist.name)
            } else if (localArtist.imageUri.isNullOrBlank()) {
                prefetchArtistMetadata(id, localArtist.name)
            }
        }
    }

    fun retryArtistBio() {
        val artist = mutableArtistDetail.value ?: return
        loadArtistBio(artist.id, artist.name)
    }

    fun toggleArtistBioExpanded() {
        mutableArtistControls.update { it.copy(bioExpanded = !it.bioExpanded) }
    }

    fun selectArtistSection(section: ArtistDetailSection) {
        mutableArtistControls.update { it.copy(selectedSection = section) }
    }

    fun selectArtistGenreFilter(genre: String?) {
        mutableArtistControls.update { current ->
            val next = if (current.selectedGenreFilter == genre) null else genre
            current.copy(selectedGenreFilter = next)
        }
    }

    private fun artistSortPreferences() = applicationContext.getSharedPreferences("artist_detail_sort", Context.MODE_PRIVATE)

    private fun artistControlsFromPreferences(id: Long): ArtistScreenControls {
        val prefs = artistSortPreferences()
        val songMode = ArtistSongSortMode.entries.firstOrNull { it.name == prefs.getString("song_mode", null) } ?: ArtistSongSortMode.TITLE
        val albumMode = ArtistAlbumSortMode.entries.firstOrNull { it.name == prefs.getString("album_mode", null) } ?: ArtistAlbumSortMode.TRACKS
        return ArtistScreenControls(artistId = id, isLoadingArtist = true, songSortMode = songMode,
            songSortAscending = prefs.getBoolean("song_ascending", true), albumSortMode = albumMode,
            albumSortAscending = prefs.getBoolean("album_ascending", false), sortAlbumsByCount = albumMode == ArtistAlbumSortMode.TRACKS)
    }

    fun setArtistSongSort(mode: ArtistSongSortMode, ascending: Boolean) {
        artistSortPreferences().edit().putString("song_mode", mode.name).putBoolean("song_ascending", ascending).apply()
        mutableArtistControls.update { it.copy(songSortMode = mode, songSortAscending = ascending) }
    }

    fun setArtistAlbumSort(mode: ArtistAlbumSortMode, ascending: Boolean) {
        artistSortPreferences().edit().putString("album_mode", mode.name).putBoolean("album_ascending", ascending).apply()
        mutableArtistControls.update { it.copy(albumSortMode = mode, albumSortAscending = ascending, sortAlbumsByCount = mode == ArtistAlbumSortMode.TRACKS) }
    }
    private fun loadArtistBio(id: Long, name: String) {
        artistBioRetryJob?.cancel()
        mutableArtistControls.update { it.copy(bioLoading = true, bioError = null) }
        artistBioRetryJob = viewModelScope.launch {
            try {
                val metadata = metadataClient.findArtist(name, id) { partial ->
                    saveArtistMetadata(id, partial)
                }
                if (metadata != null) {
                    saveArtistMetadata(id, metadata)
                    if (metadata.biography.isNotBlank()) {
                        val language = applicationContext.getSharedPreferences("beatlyd_user", Context.MODE_PRIVATE).getString("language", "es") ?: "es"
                        applicationContext.getSharedPreferences("beatlyd_bio_languages", Context.MODE_PRIVATE).edit().putString(id.toString(), language).apply()
                    }
                }
                val refreshed = repository.artistById(id)
                if (mutableArtistDetail.value?.id == id) {
                    mutableArtistDetail.value = refreshed
                }
                mutableArtistControls.update { it.copy(bioLoading = false, bioError = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableArtistControls.update {
                    it.copy(
                        bioLoading = false,
                        bioError = "No se pudo conectar para obtener la biografía.",
                    )
                }
            }
        }
    }

    private val mutableMultiArtistPickerIds = MutableStateFlow<List<Long>>(emptyList())
    val multiArtistPickerArtists: StateFlow<List<ArtistEntity>> = mutableMultiArtistPickerIds
        .flatMapLatest { ids -> repository.observeArtistsByIds(ids) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val mutableNowPlayingSongId = MutableStateFlow<Long?>(null)
    val nowPlayingArtists: StateFlow<List<ArtistInfo>> = mutableNowPlayingSongId
        .flatMapLatest { songId ->
            if (songId == null) flowOf(emptyList())
            else flow {
                val song = repository.songById(songId)
                if (song == null) {
                    emit(emptyList())
                    return@flow
                }
                val resolved = repository.resolveArtistsForSong(song)
                resolved.forEach { artist ->
                    if (artist.imageUri.isNullOrBlank()) {
                        prefetchArtistMetadata(artist.id, artist.name)
                    }
                }
                emitAll(
                    repository.observeArtistsByIds(resolved.map(ArtistEntity::id)).map { artists ->
                        artists.map { artist ->
                            ArtistInfo(
                                id = artist.id,
                                name = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.name) ?: artist.name,
                                imageUri = artist.imageUri ?: artist.suggestedImageUri,
                            )
                        }
                    },
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setNowPlayingSongId(songId: Long?) {
        if (mutableNowPlayingSongId.value != songId) {
            mutableNowPlayingSongId.value = songId
        }
    }

    fun openArtistPickerIds(ids: List<Long>, onReady: () -> Unit) {
        val distinctIds = ids.distinct()
        if (distinctIds.isEmpty()) return
        mutableMultiArtistPickerIds.value = distinctIds
        viewModelScope.launch {
            val loaded = distinctIds.mapNotNull { repository.artistById(it) }
            loaded.forEach { artist ->
                if (artist.imageUri.isNullOrBlank()) {
                    prefetchArtistMetadata(artist.id, artist.name)
                }
            }
        }
        onReady()
    }

    fun resolveSongArtistsForNavigation(
        song: Song,
        firstOnly: Boolean,
        onSingle: (ArtistEntity) -> Unit,
        onMultiple: () -> Unit,
    ) {
        viewModelScope.launch {
            val resolved = repository.resolveArtistsForSong(song)
            if (resolved.isEmpty()) return@launch
            if (resolved.size > 1 && !firstOnly) {
                mutableMultiArtistPickerIds.value = resolved.map(ArtistEntity::id)
                resolved.forEach { artist ->
                    if (artist.imageUri.isNullOrBlank()) {
                        prefetchArtistMetadata(artist.id, artist.name)
                    }
                }
                onMultiple()
            } else {
                onSingle(resolved.first())
            }
        }
    }

    fun loadArtists(ids: List<Long>, onReady: (List<ArtistEntity>) -> Unit) {
        viewModelScope.launch { onReady(ids.distinct().mapNotNull { repository.artistById(it) }) }
    }

    fun prefetchArtistMetadata(id: Long, name: String) {
        if (artistMetadataJobs[id]?.isActive == true) return
        val job = viewModelScope.launch {
            artistMetadataSemaphore.withPermit {
                try {
                    metadataClient.findArtist(name, id) { partial -> saveArtistMetadata(id, partial) }
                        ?.let { metadata -> saveArtistMetadata(id, metadata) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Keep the locally cached artist visible; network metadata can be retried on the next browse.
                }
            }
        }
        artistMetadataJobs[id] = job
        job.invokeOnCompletion { if (artistMetadataJobs[id] === job) artistMetadataJobs.remove(id) }
    }

    private suspend fun saveArtistMetadata(id: Long, metadata: com.beatlyd.data.metadata.ArtistMetadata) {
        if (!metadata.origin.isNullOrBlank() || !metadata.genre.isNullOrBlank() || !metadata.activeYears.isNullOrBlank()) {
            mutableArtistBioExtras.update { existing ->
                val prev = existing[id]
                existing + (id to ArtistBioExtra(
                    origin = metadata.origin ?: prev?.origin,
                    genre = metadata.genre ?: prev?.genre,
                    activeYears = metadata.activeYears ?: prev?.activeYears,
                ))
            }
        }
        repository.saveArtistMetadata(
            id,
            if (repository.artistById(id)?.imageUri.isNullOrBlank()) metadata.imageFileUri else null,
            metadata.biography.takeIf(String::isNotBlank),
            metadata.sourceUrl,
            metadata.tags.joinToString(" · ").takeIf(String::isNotBlank),
            metadata.similarArtists.joinToString("; ").takeIf(String::isNotBlank),
        )
        if (mutableArtistDetail.value?.id == id) mutableArtistDetail.value = repository.artistById(id)
    }

    private fun startScan(
        includeMediaStore: Boolean,
        incremental: Boolean = false,
        showProgressImmediately: Boolean = false,
        changedFolder: Uri? = null,
    ) {
        if (scanJob?.isActive == true) return
        val scanStartedAt = System.currentTimeMillis()
        mutableScanState.value = LibraryScanState(isRunning = true, showProgress = showProgressImmediately, incremental = incremental)
        scanJob = viewModelScope.launch {
            var imported = 0
            var removed = 0
            try {
                if (includeMediaStore) {
                    val knownMediaPaths = if (incremental) repository.allSourcePathKeys() else emptySet()
                    val mediaStoreCount = mediaStoreScanner.scan(
                        scanStartedAtEpochMs = scanStartedAt,
                        incrementalSinceEpochMs = if (incremental) repository.newestSongAddedAt() else null,
                        excludedPathKeys = folderAccessStore.excludedPathKeys(),
                        knownSourcePathKeys = knownMediaPaths,
                        // Automatic scans stay inline in the search bar. Only explicit user scans open the modal.
                        onProgress = { progress -> mutableScanState.update { it.copy(progress = progress) } },
                        onBatch = { batch -> repository.importSongs(batch, scanStartedAt) },
                    )
                    imported += mediaStoreCount
                    if (!incremental) removed = repository.finishScan(scanStartedAt)
                }

                val foldersToInspect = changedFolder?.let(::listOf) ?: folderAccessStore.all()
                for (folderUri in foldersToInspect) {
                    val folderModifiedAt = folderScanner.rootLastModified(folderUri)
                    val previousFolderModifiedAt = folderAccessStore.lastScannedFolderModified(folderUri)
                    if (incremental && changedFolder == null && (folderModifiedAt <= 0L || folderModifiedAt == previousFolderModifiedAt)) continue
                    val alreadyImported = imported
                    val folderPathPrefix = folderAccessStore.pathKey(folderUri)
                    val folderCount = folderScanner.scan(
                        treeUri = folderUri,
                        scanStartedAtEpochMs = scanStartedAt,
                        excludedPathKeys = folderAccessStore.excludedPathKeys(),
                        knownSourcePathKeys = if (incremental) repository.sourcePathKeysBelow(folderPathPrefix) else emptySet(),
                        onProgress = { progress ->
                            mutableScanState.update { it.copy(progress = progress.copy(processed = alreadyImported + progress.processed)) }
                        },
                        onBatch = { batch -> repository.importSongs(batch, scanStartedAt) },
                    )
                    imported += folderCount
                    folderAccessStore.saveFolderModified(folderUri, folderModifiedAt)
                }

                val finalProgress = mutableScanState.value.progress.copy(
                    processed = imported,
                    currentFolder = "Escaneo terminado",
                )
                mutableScanState.value = LibraryScanState(
                    progress = finalProgress,
                    scannedTracks = imported,
                    removedTracks = removed,
                    completed = true,
                    incremental = incremental,
                    showProgress = showProgressImmediately,
                )
                startAutomaticTagCompletion()
            } catch (cancelled: CancellationException) {
                mutableScanState.value = LibraryScanState(cancelled = true, incremental = incremental)
                throw cancelled
            } catch (failure: Exception) {
                mutableScanState.value = LibraryScanState(
                    errorMessage = failure.localizedMessage ?: "No se pudo analizar la música del dispositivo.",
                    incremental = incremental,
                    showProgress = showProgressImmediately,
                )
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        mutableScanState.value = LibraryScanState(cancelled = true)
    }

    fun dismissScanMessage() {
        mutableScanState.value = LibraryScanState()
    }

    fun createPlaylist(name: String, addSong: Song? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (addSong != null) repository.addToPlaylist(id, listOf(addSong))
        }
    }

    fun createPlaylist(name: String, songs: List<Song>) {
        if (name.isBlank() || songs.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            repository.addSongsToPlaylist(id, songs)
        }
    }

    fun createMonthlyListeningPlaylist(name: String, startEpochMs: Long, endEpochMs: Long, onFinished: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val songs = repository.songsListenedBetween(startEpochMs, endEpochMs)
            if (songs.isEmpty()) { onFinished(false); return@launch }
            val id = repository.createPlaylist(name)
            repository.addSongsToPlaylist(id, songs)
            onFinished(true)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun loadSong(songId: Long, onLoaded: (Song?) -> Unit) {
        viewModelScope.launch { onLoaded(repository.songById(songId)) }
    }

    fun loadAlbumSummary(title: String, artist: String = "", onLoaded: (AlbumSummary?) -> Unit) {
        viewModelScope.launch { onLoaded(repository.albumSummaryByTitle(title, artist)) }
    }

    fun loadArtistsByDisplay(value: String, onLoaded: (List<ArtistEntity>) -> Unit) {
        viewModelScope.launch { onLoaded(repository.artistsByDisplay(value)) }
    }

    fun loadArtistWithMetadata(value: String, onLoaded: (ArtistEntity?) -> Unit) {
        viewModelScope.launch {
            val artist = repository.artistsByDisplay(value).firstOrNull()
            if (artist == null) {
                onLoaded(null)
                return@launch
            }
            if (artist.imageUri.isNullOrBlank()) {
                prefetchArtistMetadata(artist.id, artist.name)
                artistMetadataJobs[artist.id]?.join()
            }
            onLoaded(repository.artistById(artist.id) ?: artist)
        }
    }

    fun updateSongArtwork(songId: Long, uri: Uri?) {
        viewModelScope.launch { repository.updateSongArtwork(songId, uri?.toString()) }
    }

    fun forgetSong(songId: Long) { viewModelScope.launch { repository.forgetSong(songId) } }

    fun playAllSongs(onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.allSongsForQueue()) }
    }

    fun playSongsForAlbum(album: String, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.songsForAlbum(album)) }
    }

    fun playSongsForAlbum(album: AlbumSummary, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.songsForAlbum(album)) }
    }

    fun playSongsForArtist(artistId: Long, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.songsForArtist(artistId)) }
    }

    fun playSongsForGenre(genre: String, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.songsForGenre(genre)) }
    }

    fun loadGenres(onReady: (List<GenreSummary>) -> Unit) {
        viewModelScope.launch { onReady(repository.allGenres()) }
    }

    fun loadGenreArtwork(genre: String, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.genreArtworkSongs(genre)) }
    }

    fun playSongsForPlaylist(playlistId: Long, onReady: (List<Song>) -> Unit) {
        viewModelScope.launch { onReady(repository.songsForPlaylist(playlistId)) }
    }

    fun loadPlaylistPreview(playlistId: Long, onReady: (List<Song>, Int) -> Unit) {
        viewModelScope.launch {
            val (preview, count) = repository.playlistPreview(playlistId)
            onReady(preview, count)
        }
    }

    class Factory(
        private val repository: RoomLibraryRepository,
        private val mediaStoreScanner: MediaStoreLibraryScanner,
        private val folderScanner: FolderTreeScanner,
        private val folderAccessStore: FolderAccessStore,
        private val metadataClient: OnlineMetadataClient,
        private val applicationContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(LibraryViewModel::class.java))
            return LibraryViewModel(repository, mediaStoreScanner, folderScanner, folderAccessStore, metadataClient, applicationContext) as T
        }
    }

    private data class ArtistBioExtra(
        val origin: String? = null,
        val genre: String? = null,
        val activeYears: String? = null,
    )

    private data class ArtistScreenControls(
        val artistId: Long? = null,
        val isLoadingArtist: Boolean = false,
        val selectedSection: ArtistDetailSection = ArtistDetailSection.OVERVIEW,
        val bioExpanded: Boolean = false,
        val bioLoading: Boolean = false,
        val bioError: String? = null,
        val selectedGenreFilter: String? = null,
        val songSortMode: ArtistSongSortMode = ArtistSongSortMode.TITLE,
        val songSortAscending: Boolean = true,
        val sortAlbumsByCount: Boolean = true,
        val albumSortMode: ArtistAlbumSortMode = ArtistAlbumSortMode.TRACKS,
        val albumSortAscending: Boolean = false,
    )

    private fun sortName(value: String): String = com.beatlyd.data.local.MetadataTextNormalizer
        .removeDiacriticsPreservingEnye(value).lowercase(Locale.ROOT)
        .replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()

    private fun buildArtistDetailUiState(
        artist: ArtistEntity?,
        songs: List<Song>,
        controls: ArtistScreenControls,
        bioExtras: Map<Long, ArtistBioExtra>,
        releaseTypes: Map<Long, String>,
    ): ArtistDetailUiState {
        if (artist == null) {
            return ArtistDetailUiState(
                artistId = controls.artistId,
                isLoading = controls.isLoadingArtist,
                selectedSection = controls.selectedSection,
            )
        }
        val normalizedArtistName = com.beatlyd.data.local.ArtistCreditParser.normalize(artist.name)
        val sortedSongs = when (controls.songSortMode) {
            ArtistSongSortMode.ALBUM -> songs.sortedBy { sortName(it.albumTitle.orEmpty()) }
            ArtistSongSortMode.DURATION -> songs.sortedBy { it.durationMs }
            ArtistSongSortMode.YEAR -> songs.sortedBy { it.year ?: 0 }
            ArtistSongSortMode.PLAY_COUNT -> songs.sortedBy { it.playCount }
            ArtistSongSortMode.TITLE -> songs.sortedBy { sortName(it.title) }
        }.let { if (controls.songSortAscending) it else it.asReversed() }

        val artistGenres = songs.asSequence()
            .flatMap { com.beatlyd.data.local.GenreCreditParser.parse(it.genreDisplay).asSequence() }
            .distinctBy(com.beatlyd.data.local.MetadataTextNormalizer::searchKey)
            .sortedBy { it.lowercase(Locale.ROOT) }
            .toList()

        val filteredSongs = controls.selectedGenreFilter?.let { genre ->
            sortedSongs.filter { com.beatlyd.data.local.GenreCreditParser.contains(it.genreDisplay, genre) }
        } ?: sortedSongs

        val songItems = filteredSongs.map { song ->
            val cleanTitle = com.beatlyd.data.local.MetadataTextNormalizer.clean(song.title) ?: song.title
            val cleanAlbum = com.beatlyd.data.local.MetadataTextNormalizer.clean(song.albumTitle) ?: "Sin álbum"
            val cleanArtist = com.beatlyd.data.local.MetadataTextNormalizer.clean(song.artistDisplay) ?: artist.name
            val totalSeconds = song.durationMs.coerceAtLeast(0L) / 1_000L
            ArtistSongItem(
                song = song,
                title = cleanTitle,
                albumTitle = cleanAlbum,
                artistDisplay = cleanArtist,
                durationMs = song.durationMs,
                durationFormatted = "%d:%02d".format(Locale.getDefault(), totalSeconds / 60L, totalSeconds % 60L),
                artworkUri = song.artworkUri,
                contentUri = song.contentUri,
                isFavorite = song.isFavorite,
                year = song.year,
                playCount = song.playCount,
            )
        }

        // Partition albums strictly into own albums vs external appearances ("Aparece en").
        val groupedByAlbum = songs
            .filter { !it.albumTitle.isNullOrBlank() }
            .groupBy { song ->
                val titleKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(song.albumTitle)
                val albumArtist = song.albumArtistDisplay?.takeIf(String::isNotBlank)
                    ?: com.beatlyd.data.local.ArtistCreditParser.parse(song.artistDisplay).firstOrNull()
                    ?: song.artistDisplay
                val artistKey = com.beatlyd.data.local.MetadataTextNormalizer.searchKey(albumArtist)
                "$titleKey|$artistKey"
            }

        val ownAlbums = mutableListOf<ArtistAlbumItem>()
        val appearsInAlbums = mutableListOf<AppearsInAlbumItem>()

        for ((groupKey, rawTracks) in groupedByAlbum) {
            val orderedTracks = rawTracks.sortedWith(
                compareBy<Song>({ it.discNumber ?: Int.MAX_VALUE }, { it.trackNumber ?: Int.MAX_VALUE }, { it.title.lowercase(Locale.ROOT) }),
            )
            val first = orderedTracks.first()
            val cleanAlbumTitle = com.beatlyd.data.local.MetadataTextNormalizer.clean(first.albumTitle) ?: first.albumTitle.orEmpty()
            val explicitAlbumArtist = orderedTracks.firstNotNullOfOrNull {
                it.albumArtistDisplay?.trim()?.takeIf(String::isNotBlank)
            }
            val isVarious = explicitAlbumArtist != null && (
                explicitAlbumArtist.equals("Various Artists", ignoreCase = true) ||
                    explicitAlbumArtist.equals("Varios artistas", ignoreCase = true) ||
                    explicitAlbumArtist.equals("VA", ignoreCase = true)
                )
            val isOwnAlbum = if (explicitAlbumArtist != null) {
                !isVarious && com.beatlyd.data.local.ArtistCreditParser.parse(explicitAlbumArtist)
                    .any { com.beatlyd.data.local.ArtistCreditParser.normalize(it) == normalizedArtistName }
            } else {
                orderedTracks.any { track ->
                    com.beatlyd.data.local.ArtistCreditParser.parse(track.artistDisplay)
                        .firstOrNull()
                        ?.let { com.beatlyd.data.local.ArtistCreditParser.normalize(it) == normalizedArtistName } == true
                }
            }
            val artworkSong = orderedTracks.firstOrNull { !it.artworkUri.isNullOrBlank() } ?: first
            val resolvedArtworkUri = artworkSong.artworkUri
                ?: first.albumId?.takeIf { it > 0L }?.let { "content://media/external/audio/albumart/$it" }
            val albumYear = orderedTracks.mapNotNull(Song::year).maxOrNull()

            if (isOwnAlbum) {
                val ownerDisplay = com.beatlyd.data.local.MetadataTextNormalizer.clean(explicitAlbumArtist ?: artist.name) ?: artist.name
                ownAlbums += ArtistAlbumItem(
                    key = "own-$groupKey",
                    albumId = first.albumId,
                    title = cleanAlbumTitle,
                    artistDisplay = ownerDisplay,
                    year = albumYear,
                    trackCount = orderedTracks.size,
                    totalDurationMs = orderedTracks.sumOf(Song::durationMs),
                    artworkUri = resolvedArtworkUri,
                    contentUri = artworkSong.contentUri,
                    tracks = orderedTracks,
                    releaseType = first.albumId?.let(releaseTypes::get),
                )
            } else {
                val primaryArtistRaw = explicitAlbumArtist
                    ?: com.beatlyd.data.local.ArtistCreditParser.parse(first.artistDisplay).firstOrNull()
                    ?: first.artistDisplay
                val primaryArtistClean = com.beatlyd.data.local.MetadataTextNormalizer.clean(primaryArtistRaw) ?: "Artista desconocido"
                appearsInAlbums += AppearsInAlbumItem(
                    key = "appears-$groupKey",
                    albumId = first.albumId,
                    albumTitle = cleanAlbumTitle,
                    primaryArtist = primaryArtistClean,
                    year = albumYear,
                    artistTrackCount = orderedTracks.size,
                    artworkUri = resolvedArtworkUri,
                    contentUri = artworkSong.contentUri,
                    tracks = orderedTracks,
                )
            }
        }

        val ownAlbumsOnly = ownAlbums.filter { it.trackCount > 1 }
        val ownSinglesOnly = ownAlbums.filter { it.trackCount == 1 }

        val sortedOwnAlbums = when (controls.albumSortMode) {
            ArtistAlbumSortMode.NAME -> ownAlbumsOnly.sortedBy { sortName(it.title) }
            ArtistAlbumSortMode.TRACKS -> ownAlbumsOnly.sortedBy { it.trackCount }
            ArtistAlbumSortMode.YEAR -> ownAlbumsOnly.sortedBy { it.year ?: 0 }
            ArtistAlbumSortMode.DURATION -> ownAlbumsOnly.sortedBy { it.totalDurationMs }
        }.let { if (controls.albumSortAscending) it else it.asReversed() }
        val sortedOwnSingles = when (controls.albumSortMode) {
            ArtistAlbumSortMode.NAME -> ownSinglesOnly.sortedBy { sortName(it.title) }
            ArtistAlbumSortMode.TRACKS -> ownSinglesOnly.sortedBy { it.trackCount }
            ArtistAlbumSortMode.YEAR -> ownSinglesOnly.sortedBy { it.year ?: 0 }
            ArtistAlbumSortMode.DURATION -> ownSinglesOnly.sortedBy { it.totalDurationMs }
        }.let { if (controls.albumSortAscending) it else it.asReversed() }
        val sortedAppearsIn = when (controls.albumSortMode) {
            ArtistAlbumSortMode.NAME -> appearsInAlbums.sortedBy { sortName(it.albumTitle) }
            ArtistAlbumSortMode.TRACKS -> appearsInAlbums.sortedBy { it.artistTrackCount }
            ArtistAlbumSortMode.YEAR -> appearsInAlbums.sortedBy { it.year ?: 0 }
            ArtistAlbumSortMode.DURATION -> appearsInAlbums.sortedBy { it.tracks.sumOf(Song::durationMs) }
        }.let { if (controls.albumSortAscending) it else it.asReversed() }

        val representativeSong = (sortedOwnAlbums.firstOrNull() ?: sortedOwnSingles.firstOrNull())?.let { album ->
            Song(
                id = 0L, title = "", albumId = album.albumId, artistIds = emptyList(), durationMs = 0L,
                trackNumber = null, discNumber = null, year = null, mimeType = null, bitrate = null,
                sampleRate = null, channels = null, contentUri = album.contentUri.orEmpty(),
                dateAddedEpochMs = 0L, dateModifiedEpochMs = 0L, artworkUri = album.artworkUri,
            )
        } ?: songs.firstOrNull { !it.artworkUri.isNullOrBlank() } ?: songs.firstOrNull()

        val tags = artist.tagsDisplay.orEmpty()
            .split(" · ")
            .mapNotNull(com.beatlyd.data.local.MetadataTextNormalizer::clean)
            .filter(String::isNotBlank)
        val similarArtists = artist.similarArtistsDisplay.orEmpty()
            .split("; ")
            .mapNotNull(com.beatlyd.data.local.MetadataTextNormalizer::clean)
            .filter(String::isNotBlank)

        val bioText = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.biography)?.takeIf(String::isNotBlank)
        val extra = bioExtras[artist.id]
        val genreSummary = extra?.genre ?: tags.firstOrNull() ?: artistGenres.take(2).joinToString(" · ").takeIf(String::isNotBlank)
        val bioState: ArtistBioUiState = when {
            bioText != null -> {
                val summary = createBioExcerpt(bioText)
                ArtistBioUiState.Content(
                    summary = summary,
                    fullBiography = bioText,
                    origin = extra?.origin,
                    genre = genreSummary,
                    activeYears = extra?.activeYears,
                    tags = tags,
                    sourceUrl = artist.wikipediaUrl,
                    isExpanded = controls.bioExpanded,
                )
            }
            controls.bioLoading -> ArtistBioUiState.Loading
            controls.bioError != null -> ArtistBioUiState.Error(controls.bioError)
            else -> ArtistBioUiState.Empty
        }

        return ArtistDetailUiState(
            artistId = artist.id,
            artist = artist,
            artistName = com.beatlyd.data.local.MetadataTextNormalizer.clean(artist.name) ?: artist.name,
            artistImageUri = artist.imageUri,
            representativeArtworkUri = representativeSong?.artworkUri,
            representativeContentUri = representativeSong?.contentUri,
            isLoading = controls.isLoadingArtist,
            albumCount = sortedOwnAlbums.size,
            singleCount = sortedOwnSingles.size,
            songCount = songs.size,
            appearsInCount = sortedAppearsIn.size,
            totalDurationMs = songs.sumOf(Song::durationMs),
            selectedSection = controls.selectedSection,
            bioState = bioState,
            albums = sortedOwnAlbums,
            singles = sortedOwnSingles,
            songs = songItems,
            appearsInAlbums = sortedAppearsIn,
            genres = artistGenres,
            selectedGenreFilter = controls.selectedGenreFilter,
            songSortMode = controls.songSortMode,
            songSortAscending = controls.songSortAscending,
            sortAlbumsByCount = controls.sortAlbumsByCount,
            albumSortMode = controls.albumSortMode,
            albumSortAscending = controls.albumSortAscending,
            tags = tags,
            similarArtists = similarArtists,
        )
    }

    private fun createBioExcerpt(fullText: String, maxChars: Int = 190): String {
        val compact = fullText.replace(Regex("\\s+"), " ").trim()
        if (compact.length <= maxChars) return compact
        val slice = compact.substring(0, maxChars)
        val sentenceEnd = maxOf(slice.lastIndexOf(". "), slice.lastIndexOf("! "), slice.lastIndexOf("? "))
        if (sentenceEnd >= 80) return slice.substring(0, sentenceEnd + 1)
        val wordEnd = slice.lastIndexOf(' ')
        return (if (wordEnd >= 60) slice.substring(0, wordEnd) else slice).trimEnd('.', ',', ';', ' ') + "…"
    }

    private companion object {
        const val REDISCOVER_AGE_MS = 90L * 24L * 60L * 60L * 1_000L
    }
}
