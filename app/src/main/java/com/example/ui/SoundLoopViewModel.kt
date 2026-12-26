package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.extension.ExtensionRedeemResult
import com.example.data.extension.SoundLoopExtension
import com.example.data.extension.SoundLoopExtensionManager
import com.example.data.model.AppAccentColor
import com.example.data.model.ArtworkCornerStyle
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.AudioQuality
import com.example.data.model.CoverArtwork
import com.example.data.model.CrossfadeCurve
import com.example.data.model.EqualizerPreset
import com.example.data.model.LimiterPreset
import com.example.data.model.LiveWallpaperTheme
import com.example.data.model.LyricLine
import com.example.data.model.LyricsFontScale
import com.example.data.model.LyricsTextAlignment
import com.example.data.model.MiniPlayerProgressStyle
import com.example.data.model.PlaybackProgressState
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.Playlist
import com.example.data.model.ProMatrixSetting
import com.example.data.model.ProSettings2000Catalog
import com.example.data.model.SingerProfile
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.SoundProfile
import com.example.data.model.Track
import com.example.data.model.VisualizerPattern
import com.example.data.model.buildAllSingerProfiles
import com.example.data.model.isRestrictedFromHomeText
import com.example.data.model.isRestrictedFromHomeTrack
import com.example.data.preferences.SoundLoopPreferencesRepository
import com.example.data.remote.LiveRadioStation
import com.example.data.repository.MusicRepository
import androidx.media3.exoplayer.ExoPlayer
import com.example.player.AudioEffectsController
import com.example.player.AudioOutputDeviceState
import com.example.player.PlayerPlaybackState
import com.example.player.SoundLoopPlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class PomodoroState(
    val remainingSec: Long? = null,
    val totalSec: Long = 0L,
    val modeLabel: String = "",
    val isRunning: Boolean = false
)

data class SoundLoopUiState(
    val allTracks: List<Track> = emptyList(),
    val visibleTracks: List<Track> = emptyList(),
    val favoriteTracks: List<Track> = emptyList(),
    val offlineTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val singerProfiles: List<SingerProfile> = emptyList(),
    val cachedRemoteCount: Int = 0,
    val offlineStorageBytes: Long = 0L,
    val globalChartTracks: List<Track> = emptyList(),
    val platformTrending: com.example.data.model.PlatformTrendingBundle = com.example.data.model.PlatformTrendingBundle(),
    val isLoadingPlatformTrending: Boolean = false,
    val radioStations: List<LiveRadioStation> = emptyList(),
    val selectedRadioTag: String = "bollywood",
    val isLoadingRadio: Boolean = false,
    val isLoadingCharts: Boolean = false,
    val isFetchingLyrics: Boolean = false,
    val downloadProgress: Map<String, Float> = emptyMap(),
    val playback: PlayerPlaybackState = PlayerPlaybackState(),
    val preferences: SoundLoopPreferences = SoundLoopPreferences(),
    val selectedGenre: String = "All",
    val searchQuery: String = "",
    val onlineSearchResults: List<Track> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val isLoadingMoreCatalog: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val catalogPage: Int = 1,
    val isReady: Boolean = false,
    val isAutoSyncingHindi: Boolean = false,
    val autoSyncHindiAddedCount: Int = 0,
    val selectedSingerName: String? = null,
    val singerLiveTracks: List<Track> = emptyList(),
    val isLoadingSingerSongs: Boolean = false,
    val installedExtensions: List<SoundLoopExtension> = emptyList(),
    val lastRedeemResult: ExtensionRedeemResult? = null,
    val pomodoro: PomodoroState = PomodoroState(),
    val isImportingSpotifyPlaylist: Boolean = false,
    val loadingSpotifyPlaylistId: String? = null
)

class SoundLoopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val prefsRepository = SoundLoopPreferencesRepository(application)
    private val playerController = SoundLoopPlayerController(application, repository)

    private val selectedGenreFlow = MutableStateFlow("All")
    private val searchQueryFlow = MutableStateFlow("")
    private val onlineResultsFlow = MutableStateFlow<List<Track>>(emptyList())
    private val isSearchingOnlineFlow = MutableStateFlow(false)
    private val globalChartsFlow = MutableStateFlow<List<Track>>(emptyList())
    private val platformTrendingFlow = MutableStateFlow(com.example.data.model.PlatformTrendingBundle())
    private val isLoadingPlatformTrendingFlow = MutableStateFlow(false)
    private val radioStationsFlow = MutableStateFlow<List<LiveRadioStation>>(emptyList())
    private val selectedRadioTagFlow = MutableStateFlow("bollywood")
    private val isLoadingRadioFlow = MutableStateFlow(false)
    private val isLoadingChartsFlow = MutableStateFlow(false)
    private val isFetchingLyricsFlow = MutableStateFlow(false)
    private val isReadyFlow = MutableStateFlow(false)
    private val isLoadingMoreCatalogFlow = MutableStateFlow(false)
    private val isLoadingMoreSearchFlow = MutableStateFlow(false)
    private val catalogPageFlow = MutableStateFlow(1)
    private val genrePageMap = mutableMapOf<String, Int>()
    private val languagePageMap = mutableMapOf<String, Int>()
    private var currentSearchPage = 1
    private var megaBatchPage = 1
    private var hindiBatchPage = 1
    private val isAutoSyncingHindiFlow = MutableStateFlow(false)
    private val autoSyncHindiAddedFlow = MutableStateFlow(0)
    private val selectedSingerNameFlow = MutableStateFlow<String?>(null)
    private val singerLiveTracksFlow = MutableStateFlow<List<Track>>(emptyList())
    private val isLoadingSingerSongsFlow = MutableStateFlow(false)
    private var singerCurrentPage = 1
    private val lastRedeemResultFlow = MutableStateFlow<ExtensionRedeemResult?>(null)
    private val pomodoroFlow = MutableStateFlow(PomodoroState())
    private val isImportingSpotifyPlaylistFlow = MutableStateFlow(false)
    private val loadingSpotifyPlaylistIdFlow = MutableStateFlow<String?>(null)

    private val searchMemoryCache = ConcurrentHashMap<String, List<Track>>()
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var hindiAutoSyncJob: Job? = null
    private var singerFetchJob: Job? = null
    private var lyricsFetchJob: Job? = null
    private var pomodoroJob: Job? = null
    private var lastFetchedLyricsTrackId: String? = null
    private var lastSessionSavedAtMs: Long = 0L
    private var hasRestoredLastSession: Boolean = false

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val playbackProgress: StateFlow<PlaybackProgressState> = playerController.progressState
    val exoPlayerFlow: StateFlow<ExoPlayer?> = playerController.exoPlayerFlow
    val audioOutputState: StateFlow<AudioOutputDeviceState> = playerController.audioOutputState
    private val nextSongRotator = com.example.player.NextSongRotator()

    private val singerProfilesFlow = repository.allTracks
        .map { tracks -> buildAllSingerProfiles(tracks) }
        .flowOn(Dispatchers.Default)

    private val libraryFlow = combine(
        repository.allTracks,
        repository.favoriteTracks,
        repository.offlineTracks,
        repository.recentTracks,
        repository.playlists
    ) { all, favs, offline, recent, playlists ->
        LibraryBundle(all, favs, offline, recent, playlists)
    }

    private val searchBundleFlow = combine(
        searchQueryFlow,
        onlineResultsFlow,
        isSearchingOnlineFlow,
        isLoadingMoreSearchFlow
    ) { query, online, searching, loadingMoreSearch ->
        SearchBundle(query, online, searching, loadingMoreSearch)
    }

    private val radioBundleFlow = combine(
        radioStationsFlow,
        selectedRadioTagFlow,
        isLoadingRadioFlow
    ) { stations, tag, loading ->
        RadioBundle(stations, tag, loading)
    }

    private val liveDiscoveryFlow = combine(
        globalChartsFlow,
        isLoadingChartsFlow,
        isFetchingLyricsFlow,
        isLoadingMoreCatalogFlow,
        catalogPageFlow
    ) { charts, loadingCharts, fetchingLyrics, loadingMoreCatalog, page ->
        LiveDiscoveryBundle(charts, loadingCharts, fetchingLyrics, loadingMoreCatalog, page)
    }

    private val metaFlow = combine(
        prefsRepository.preferencesFlow,
        selectedGenreFlow,
        searchBundleFlow
    ) { prefs, genre, search ->
        MetaBundle(prefs, genre, search)
    }

    private val singerBundleFlow = combine(
        selectedSingerNameFlow,
        singerLiveTracksFlow,
        isLoadingSingerSongsFlow
    ) { name, tracks, loading ->
        SingerBundle(name, tracks, loading)
    }

    private val statusBundleFlow = combine(
        liveDiscoveryFlow,
        radioBundleFlow,
        isReadyFlow,
        lastRedeemResultFlow,
        combine(
            isAutoSyncingHindiFlow,
            autoSyncHindiAddedFlow,
            singerBundleFlow,
            platformTrendingFlow,
            isLoadingPlatformTrendingFlow
        ) { syncing, added, singer, trending, loadingTrending ->
            ExtraStatusBundle(syncing, added, singer, trending, loadingTrending)
        }
    ) { discovery, radio, ready, redeemResult, extra ->
        StatusBundle(
            discovery = discovery,
            radio = radio,
            isReady = ready,
            lastRedeemResult = redeemResult,
            isAutoSyncingHindi = extra.isAutoSyncingHindi,
            autoSyncHindiAddedCount = extra.autoSyncHindiAddedCount,
            singer = extra.singer,
            platformTrending = extra.platformTrending,
            isLoadingPlatformTrending = extra.isLoadingPlatformTrending
        )
    }

    private val catalogStateFlow = combine(
        libraryFlow,
        singerProfilesFlow,
        metaFlow,
        statusBundleFlow
    ) { lib, singers, meta, status ->
        val discovery = status.discovery
        val radio = status.radio
        val rawBaseTracks = (if (meta.prefs.offlineMode) lib.offline else lib.all)
            .filter { !isRestrictedFromHomeTrack(it) }
        val baseTracks = if (meta.genre == "All") {
            com.example.player.TasteFeedMatcher.personalizeByTaste(
                tracks = rawBaseTracks,
                recentTracks = lib.recent,
                favoriteTracks = lib.favs
            )
        } else {
            rawBaseTracks
        }
        val visible = baseTracks.filter { track ->
            when (meta.genre) {
                "All" -> true
                "South Hits" -> track.genre in setOf("South Hits", "Tamil", "Telugu", "Malayalam", "Kannada")
                else -> track.genre.equals(meta.genre, ignoreCase = true)
            }
        }
        val needsPersistedMap = meta.search.onlineResults.isNotEmpty() ||
            discovery.charts.isNotEmpty() ||
            status.singer.tracks.isNotEmpty()
        val persistedMap = if (needsPersistedMap) lib.all.associateBy { it.id } else emptyMap()
        val mergedOnline = if (meta.search.onlineResults.isEmpty()) emptyList() else {
            meta.search.onlineResults.map { onlineTrack ->
                persistedMap[onlineTrack.id] ?: onlineTrack
            }
        }
        val mergedCharts = if (discovery.charts.isEmpty()) emptyList() else {
            discovery.charts
                .map { chartTrack -> persistedMap[chartTrack.id] ?: chartTrack }
                .filter { !isRestrictedFromHomeTrack(it) }
        }
        val mergedSingerTracks = if (status.singer.tracks.isEmpty()) emptyList() else {
            status.singer.tracks.map { singerTrack ->
                persistedMap[singerTrack.id] ?: singerTrack
            }
        }
        val cleanHomePlaylists = lib.playlists
            .filter { it.id != "pl_bhojpuri" && !isRestrictedFromHomeText(it.name) }
            .map { pl -> pl.copy(tracks = pl.tracks.filter { !isRestrictedFromHomeTrack(it) }) }
        val cleanHomeSingers = singers.filter { singer ->
            !singer.category.equals("Bhojpuri", ignoreCase = true) &&
                !singer.category.equals("Devotional", ignoreCase = true) &&
                !isRestrictedFromHomeText(singer.name)
        }
        val cachedRemoteCount = lib.all.count { !it.isDownloaded && !it.isFavorite && !it.isLocalImport }
        val offlineBytes = lib.offline.sumOf { it.downloadSizeBytes }

        val extensions = SoundLoopExtensionManager.resolveInstalledExtensions(
            meta.prefs.installedExtensionCodes,
            meta.prefs.enabledExtensionCodes,
            meta.prefs.customApiUrl
        )

        SoundLoopUiState(
            allTracks = baseTracks,
            visibleTracks = visible,
            favoriteTracks = lib.favs,
            offlineTracks = lib.offline,
            recentTracks = lib.recent.filter { !isRestrictedFromHomeTrack(it) },
            playlists = cleanHomePlaylists,
            singerProfiles = cleanHomeSingers,
            cachedRemoteCount = cachedRemoteCount,
            offlineStorageBytes = offlineBytes,
            globalChartTracks = mergedCharts,
            platformTrending = status.platformTrending,
            isLoadingPlatformTrending = status.isLoadingPlatformTrending,
            radioStations = radio.stations,
            selectedRadioTag = radio.selectedTag,
            isLoadingRadio = radio.isLoading,
            isLoadingCharts = discovery.isLoadingCharts,
            isFetchingLyrics = discovery.isFetchingLyrics,
            preferences = meta.prefs,
            selectedGenre = meta.genre,
            searchQuery = meta.search.query,
            onlineSearchResults = mergedOnline,
            isSearchingOnline = meta.search.isSearching,
            isLoadingMoreCatalog = discovery.isLoadingMoreCatalog,
            isLoadingMoreSearch = meta.search.isLoadingMoreSearch,
            catalogPage = discovery.catalogPage,
            isReady = status.isReady,
            isAutoSyncingHindi = status.isAutoSyncingHindi,
            autoSyncHindiAddedCount = status.autoSyncHindiAddedCount,
            selectedSingerName = status.singer.name,
            singerLiveTracks = mergedSingerTracks,
            isLoadingSingerSongs = status.singer.isLoading,
            installedExtensions = extensions,
            lastRedeemResult = status.lastRedeemResult
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val uiState: StateFlow<SoundLoopUiState> = combine(
        catalogStateFlow,
        playerController.state,
        repository.downloadProgress,
        pomodoroFlow,
        combine(
            isImportingSpotifyPlaylistFlow,
            loadingSpotifyPlaylistIdFlow
        ) { importing, loadingSpId -> importing to loadingSpId }
    ) { catalog, playback, progress, pomodoro, spotifyStatus ->
        catalog.copy(
            playback = playback,
            downloadProgress = progress,
            pomodoro = pomodoro,
            isImportingSpotifyPlaylist = spotifyStatus.first,
            loadingSpotifyPlaylistId = spotifyStatus.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SoundLoopUiState()
    )

    init {
        playerController.onPlaybackErrorMessage = { msg -> emitMessage(msg) }
        playerController.onSaveSessionPosition = { trackId, posMs ->
            val now = System.currentTimeMillis()
            if (uiState.value.preferences.autoResumeLastTrack && now - lastSessionSavedAtMs >= 4500L) {
                lastSessionSavedAtMs = now
                viewModelScope.launch {
                    prefsRepository.saveLastPlayedSession(trackId, posMs)
                }
            }
        }
        playerController.onRequestRelatedAutoQueue = { finishedTrack ->
            val pool = (uiState.value.visibleTracks + uiState.value.allTracks + uiState.value.globalChartTracks).distinctBy { it.id }
            val freshRelated = buildSameTypeQueue(finishedTrack, pool)
            val varied = nextSongRotator.buildVariedQueue(finishedTrack, freshRelated, maxSize = 26)
                .filter { it.id != finishedTrack.id }
                .take(25)
            if (varied.isNotEmpty()) {
                nextSongRotator.recordQueueTransitions(varied)
                playerController.playTrack(varied.first(), varied)
                true
            } else {
                false
            }
        }
        playerController.connect()
        viewModelScope.launch {
            prefsRepository.ensurePureOriginalAudioOnce()
            repository.ensureLocalBaseReady()
            isReadyFlow.value = true
            launch {
                val prefs = prefsRepository.preferencesFlow.first()
                if (!prefs.offlineMode) {
                    com.example.data.remote.WorldVideosApi.warmDefaultFeedInBackground()
                }
            }

            // Restore last played song & position (paused) once catalog loads
            launch {
                val initialTracks = repository.allTracks.first { it.isNotEmpty() }
                if (!hasRestoredLastSession) {
                    hasRestoredLastSession = true
                    val prefs = prefsRepository.preferencesFlow.first()
                    if (prefs.autoResumeLastTrack &&
                        prefs.lastPlayedTrackId.isNotBlank() &&
                        playerController.state.value.currentTrack == null
                    ) {
                        val lastTrack = initialTracks.firstOrNull { it.id == prefs.lastPlayedTrackId }
                        if (lastTrack != null) {
                            playerController.restoreLastSessionPaused(lastTrack, initialTracks, prefs.lastPlayedPositionMs)
                        }
                    }
                }
            }

            // Run online starter sync, charts, and radio asynchronously so cold app launch never blocks
            launch {
                isLoadingChartsFlow.value = true
                repository.syncStarterCatalogIfNeeded()
                refreshGlobalCharts()
                refreshPlatformTrending()
            }
            launch {
                refreshRadioStations(selectedRadioTagFlow.value)
            }
        }
        viewModelScope.launch {
            var lastSpeed: Float? = null
            var lastPitch: Float? = null
            prefsRepository.preferencesFlow.collect { prefs ->
                playerController.setOfflineMode(prefs.offlineMode)
                playerController.applySmoothnessConfig(
                    smoothnessMode = prefs.smoothnessMode,
                    softFade = prefs.softFadeEnabled,
                    skipSilence = prefs.skipSilenceEnabled,
                    masterTrim = prefs.masterOutputTrim,
                    crossfadeSec = prefs.crossfadeSeconds,
                    quality = prefs.audioQuality,
                    playPauseFadeMs = prefs.playPauseFadeMs,
                    crossfadeCurve = prefs.crossfadeCurve,
                    preservePitch = prefs.preservePitchEnabled,
                    fadeOutOnSleep = prefs.fadeOutOnSleepEnabled,
                    gaplessPlayback = prefs.gaplessPlaybackEnabled,
                    pauseOnHeadsetUnplug = prefs.pauseOnHeadsetUnplug,
                    pauseOnAudioFocusLoss = prefs.pauseOnAudioFocusLoss,
                    channelBalance = prefs.channelBalance,
                    monoDownmix = prefs.monoDownmixEnabled,
                    spatial8dEnabled = prefs.spatial8dEnabled,
                    neuralHarmonicEnhancer = prefs.neuralHarmonicEnhancer,
                    solfeggio432Hz = prefs.solfeggio432Hz,
                    replayThresholdSec = prefs.replayThresholdSeconds,
                    autoPlayRelated = prefs.autoPlayRelatedEnabled,
                    outputPrecision = prefs.outputPrecision,
                    preferUsbDac = prefs.preferUsbDac,
                    inAppVolumeControl = prefs.inAppVolumeControl,
                    inAppVolume = prefs.inAppVolume
                )
                if (lastSpeed != prefs.playbackSpeed || lastPitch != prefs.pitchSemitones) {
                    lastSpeed = prefs.playbackSpeed
                    lastPitch = prefs.pitchSemitones
                    playerController.setPlaybackSpeedAndPitch(prefs.playbackSpeed, prefs.pitchSemitones)
                }
            }
        }
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                AudioEffectsController.updateSettings(
                    enabled = prefs.equalizerEnabled,
                    bandsDb = prefs.eqBandLevelsDb,
                    bassStrength = prefs.bassBoostStrength,
                    virtualizerStrength = prefs.virtualizerStrength,
                    reverbPreset = prefs.reverbPreset,
                    hiResClarity = prefs.hiResClarityEnabled,
                    volumeLeveling = prefs.volumeLevelingEnabled,
                    preampGainMb = prefs.preampGainMb,
                    limiterPreset = prefs.limiterPreset
                )
            }
        }
        viewModelScope.launch {
            combine(
                prefsRepository.preferencesFlow.map { it.autoCacheLimitTracks }.distinctUntilChanged(),
                repository.allTracks.map { it.size }.distinctUntilChanged()
            ) { limit, _ -> limit }.collect { limit ->
                if (limit > 0) {
                    repository.enforceCacheLimit(limit)
                }
            }
        }
        viewModelScope.launch {
            repository.allTracks.collect { tracks ->
                playerController.syncTrackMetadata(tracks)
            }
        }
        // Auto-fetch live lyrics only when currentTrack ID changes (not on every playback tick)
        viewModelScope.launch {
            combine(
                playerController.state.map { it.currentTrack }.distinctUntilChanged { a, b ->
                    a?.id == b?.id && a?.lyrics?.size == b?.lyrics?.size
                },
                prefsRepository.preferencesFlow.map {
                    Triple(it.offlineMode, it.autoFetchLyricsEnabled, it.songVideoModeAllowed)
                }.distinctUntilChanged()
            ) { track, (offline, autoFetch, songVideoAllowed) ->
                Pair(track, Triple(offline, autoFetch, songVideoAllowed))
            }.collect { (track, flags) ->
                val (offline, autoFetch, songVideoAllowed) = flags
                val activeTrack = track ?: return@collect
                if (activeTrack.id != lastFetchedLyricsTrackId && !offline && autoFetch) {
                    lastFetchedLyricsTrackId = activeTrack.id
                    if (activeTrack.lyrics.size <= 3) {
                        autoFetchLyrics(activeTrack)
                    }
                }
                if (songVideoAllowed && !offline) {
                    com.example.data.remote.WorldVideosApi.prewarmVideoForTrack(activeTrack)
                }
            }
        }
    }

    override fun onCleared() {
        hindiAutoSyncJob?.cancel()
        singerFetchJob?.cancel()
        pomodoroJob?.cancel()
        playerController.disconnect()
        super.onCleared()
    }

    fun selectGenre(genre: String) {
        selectedGenreFlow.value = genre
        catalogPageFlow.value = genrePageMap[genre] ?: 1
        val mappedRadioTag = when (genre) {
            "Punjabi" -> "punjabi"
            "South Hits" -> "tamil"
            "Lo-Fi" -> "lofi"
            "Global Pop" -> "pop"
            "Bollywood", "Romantic", "90s Retro", "Party & EDM", "Acoustic" -> "bollywood"
            else -> null
        }
        if (mappedRadioTag != null && mappedRadioTag != selectedRadioTagFlow.value) {
            loadRadioByTag(mappedRadioTag)
        }
        if (genre != "All" && !uiState.value.preferences.offlineMode) {
            val existingCount = uiState.value.allTracks.count {
                it.genre.equals(genre, ignoreCase = true)
            }
            if (existingCount < 16) {
                viewModelScope.launch {
                    isLoadingChartsFlow.value = true
                    try {
                        repository.loadVocalCatalogForGenre(genre, page = 1)
                    } finally {
                        isLoadingChartsFlow.value = false
                    }
                }
            }
        }
    }

    fun loadMoreSongsForCurrentGenre() {
        val genre = selectedGenreFlow.value
        if (uiState.value.preferences.offlineMode || isLoadingMoreCatalogFlow.value) return
        val nextPage = (genrePageMap[genre] ?: 1) + 1
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            isLoadingMoreCatalogFlow.value = true
            try {
                val fetchedCount = repository.loadVocalCatalogForGenre(genre, page = nextPage)
                genrePageMap[genre] = nextPage
                catalogPageFlow.value = nextPage
                if (fetchedCount > 0) {
                    emitMessage("Loaded +$fetchedCount more $genre HD songs (Page $nextPage)")
                }
            } finally {
                isLoadingMoreCatalogFlow.value = false
            }
        }
    }

    fun loadMegaSongsBatch() {
        if (uiState.value.preferences.offlineMode) {
            emitMessage("Offline Mode is ON — turn off Offline Mode to sync cloud songs")
            return
        }
        if (isLoadingMoreCatalogFlow.value) return
        val nextPage = megaBatchPage
        megaBatchPage += 1
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            isLoadingMoreCatalogFlow.value = true
            try {
                val count = runCatching { repository.loadMegaBatchCatalog(page = nextPage) }.getOrDefault(0)
                if (count > 0) {
                    emitMessage("Synced +$count real India & Worldwide HD songs (Batch $nextPage)")
                }
            } finally {
                isLoadingMoreCatalogFlow.value = false
            }
        }
    }

    fun loadHindiMegaBatch() {
        if (uiState.value.preferences.offlineMode) {
            emitMessage("Offline Mode is ON — turn off Offline Mode to sync Hindi HD songs")
            return
        }
        if (isLoadingMoreCatalogFlow.value) return
        val nextBatch = hindiBatchPage
        hindiBatchPage += 1
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            isLoadingMoreCatalogFlow.value = true
            try {
                val addedCount = repository.loadHindiMegaBatch(batchIndex = nextBatch)
                if (addedCount > 0) {
                    emitMessage("Added +$addedCount real Hindi HD full-length songs (Batch $nextBatch)")
                } else {
                    emitMessage("All songs in Hindi Batch $nextBatch already in Vault — try Auto-Sync")
                }
            } finally {
                isLoadingMoreCatalogFlow.value = false
            }
        }
    }

    fun toggleHindiAutoSync() {
        if (isAutoSyncingHindiFlow.value) {
            hindiAutoSyncJob?.cancel()
            hindiAutoSyncJob = null
            isAutoSyncingHindiFlow.value = false
            emitMessage("Paused Hindi HD Auto-Sync (${autoSyncHindiAddedFlow.value} added)")
            return
        }
        if (uiState.value.preferences.offlineMode) {
            emitMessage("Offline Mode is ON — turn off Offline Mode for Auto-Sync Hindi HD")
            return
        }
        autoSyncHindiAddedFlow.value = 0
        isAutoSyncingHindiFlow.value = true
        emitMessage("Syncing Hindi songs...")
        hindiAutoSyncJob = viewModelScope.launch {
            var emptyStreak = 0
            try {
                while (isAutoSyncingHindiFlow.value && !uiState.value.preferences.offlineMode) {
                    val batch = hindiBatchPage
                    hindiBatchPage += 1
                    val added = repository.loadHindiMegaBatch(batchIndex = batch)
                    if (added > 0) {
                        emptyStreak = 0
                        autoSyncHindiAddedFlow.value += added
                    } else {
                        emptyStreak += 1
                        if (emptyStreak >= 3) {
                            emitMessage("Hindi Auto-Sync finished (${autoSyncHindiAddedFlow.value} real Hindi songs added)")
                            break
                        }
                    }
                    delay(650L)
                }
            } finally {
                isAutoSyncingHindiFlow.value = false
            }
        }
    }

    fun loadMoreSongsForLanguage(language: String) {
        if (uiState.value.preferences.offlineMode) {
            emitMessage("Offline Mode is ON — turn off Offline Mode to sync $language songs")
            return
        }
        if (isLoadingMoreCatalogFlow.value) return
        if (language == "All") {
            loadMegaSongsBatch()
            return
        }
        if (language == "Hindi") {
            loadHindiMegaBatch()
            return
        }
        val nextPage = (languagePageMap[language] ?: 0) + 1
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            isLoadingMoreCatalogFlow.value = true
            try {
                val count = repository.loadCatalogForLanguage(language, page = nextPage)
                languagePageMap[language] = nextPage
                if (count > 0) {
                    emitMessage("Added +$count $language HD songs")
                } else {
                    emitMessage("No new $language songs returned on page $nextPage")
                }
            } finally {
                isLoadingMoreCatalogFlow.value = false
            }
        }
    }

    fun openSingerSongs(singerName: String) {
        val clean = singerName.trim()
        if (clean.isBlank()) return
        selectedSingerNameFlow.value = clean
        singerLiveTracksFlow.value = emptyList()
        singerCurrentPage = 1
        singerFetchJob?.cancel()

        if (uiState.value.preferences.offlineMode) {
            isLoadingSingerSongsFlow.value = false
            return
        }

        singerFetchJob = viewModelScope.launch {
            isLoadingSingerSongsFlow.value = true
            try {
                val prefs = uiState.value.preferences
                val customUrl = prefs.customApiUrl.takeIf { it.isNotBlank() }
                val fetched = repository.fetchSongsForSinger(
                    singerName = clean,
                    page = 1,
                    customApiUrl = customUrl,
                    enabledApiProviders = prefs.enabledApiProviders
                )
                singerLiveTracksFlow.value = fetched
            } finally {
                isLoadingSingerSongsFlow.value = false
            }
        }
    }

    fun loadMoreSingerSongs() {
        val singer = selectedSingerNameFlow.value ?: return
        if (uiState.value.preferences.offlineMode || isLoadingSingerSongsFlow.value) return
        val nextPage = singerCurrentPage + 1
        singerFetchJob?.cancel()
        singerFetchJob = viewModelScope.launch {
            isLoadingSingerSongsFlow.value = true
            try {
                val prefs = uiState.value.preferences
                val customUrl = prefs.customApiUrl.takeIf { it.isNotBlank() }
                val fetched = repository.fetchSongsForSinger(
                    singerName = singer,
                    page = nextPage,
                    customApiUrl = customUrl,
                    enabledApiProviders = prefs.enabledApiProviders
                )
                singerCurrentPage = nextPage
                val existingIds = singerLiveTracksFlow.value.map { it.id }.toSet()
                val newlyAdded = fetched.filter { it.id !in existingIds }
                singerLiveTracksFlow.value = (singerLiveTracksFlow.value + fetched).distinctBy { it.id }
                if (newlyAdded.isNotEmpty()) {
                    emitMessage("Loaded +${newlyAdded.size} more songs by $singer")
                }
            } finally {
                isLoadingSingerSongsFlow.value = false
            }
        }
    }

    fun closeSingerSongs() {
        singerFetchJob?.cancel()
        selectedSingerNameFlow.value = null
        isLoadingSingerSongsFlow.value = false
    }

    fun refreshSelectedGenre() {
        val genre = selectedGenreFlow.value
        if (uiState.value.preferences.offlineMode) return
        viewModelScope.launch {
            isLoadingChartsFlow.value = true
            try {
                val nextPage = (genrePageMap[genre] ?: 1) + 1
                repository.loadVocalCatalogForGenre(genre, page = nextPage)
                genrePageMap[genre] = nextPage
                catalogPageFlow.value = nextPage
                emitMessage(if (genre == "All") "Synced fresh world & India hits" else "Loaded more $genre hits")
            } finally {
                isLoadingChartsFlow.value = false
            }
        }
    }

    fun retryLoadVocalCatalog() {
        viewModelScope.launch {
            isLoadingChartsFlow.value = true
            try {
                repository.ensureSeeded()
                refreshGlobalCharts()
                refreshRadioStations(selectedRadioTagFlow.value)
            } finally {
                isLoadingChartsFlow.value = false
            }
        }
    }

    fun refreshGlobalCharts() {
        if (uiState.value.preferences.offlineMode) return
        viewModelScope.launch {
            isLoadingChartsFlow.value = true
            try {
                val res = repository.fetchGlobalCharts()
                if (res.isSuccess) {
                    globalChartsFlow.value = res.getOrDefault(emptyList())
                }
            } finally {
                isLoadingChartsFlow.value = false
            }
        }
        refreshPlatformTrending()
    }

    fun refreshPlatformTrending() {
        if (uiState.value.preferences.offlineMode) return
        viewModelScope.launch {
            isLoadingPlatformTrendingFlow.value = true
            try {
                val bundle = repository.fetchPlatformTrendingBundle()
                if (bundle.hasAny) {
                    platformTrendingFlow.value = bundle
                }
            } finally {
                isLoadingPlatformTrendingFlow.value = false
            }
        }
    }

    fun syncLinkedTasteToHome(queries: List<String>) {
        if (uiState.value.preferences.offlineMode) return
        val cleanQueries = queries.map { it.trim() }.filter { it.length >= 2 }.distinct().take(3)
        viewModelScope.launch {
            isLoadingChartsFlow.value = true
            try {
                val providers = uiState.value.preferences.enabledApiProviders
                val syncedTracks = mutableListOf<Track>()
                cleanQueries.forEach { query ->
                    val tracks = repository.searchOnlineMusic(
                        query = query,
                        page = 1,
                        enabledApiProviders = providers
                    ).getOrDefault(emptyList()).take(6)
                    tracks.forEach { track ->
                        repository.ensureTrackPersisted(track)
                        syncedTracks.add(track)
                    }
                }
                if (syncedTracks.isNotEmpty()) {
                    globalChartsFlow.value = (syncedTracks + globalChartsFlow.value)
                        .distinctBy { "${it.title.lowercase()}_${it.artist.lowercase()}" }
                        .take(30)
                }
                refreshPlatformTrending()
            } finally {
                isLoadingChartsFlow.value = false
            }
        }
    }

    fun pauseForLiveTv() {
        playerController.pauseForExternalMedia()
    }

    fun loadRadioByTag(tag: String) {
        selectedRadioTagFlow.value = tag
        refreshRadioStations(tag)
    }

    private fun refreshRadioStations(tag: String) {
        if (uiState.value.preferences.offlineMode) return
        viewModelScope.launch {
            isLoadingRadioFlow.value = true
            try {
                val stations = repository.fetchLiveRadioStations(tag)
                radioStationsFlow.value = stations
            } finally {
                isLoadingRadioFlow.value = false
            }
        }
    }

    fun playRadioStation(station: LiveRadioStation) {
        val radioTrack = Track(
            id = "radio_${station.id}",
            title = station.name,
            artist = "Live FM • ${station.country}",
            album = station.tags.ifBlank { "24x7 Global Live Radio" },
            genre = "Live Radio",
            durationMs = 3_600_000L,
            streamUrl = station.streamUrl,
            artworkUrl = station.artworkUrl,
            coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
            accentColorHex = 0xFF2EE5FF,
            qualityLabel = if (station.bitrate > 0) "${station.bitrate}kbps LIVE" else "LIVE STREAM"
        )
        playTrack(radioTrack, listOf(radioTrack))
    }

    private fun autoFetchLyrics(track: Track) {
        lyricsFetchJob?.cancel()
        lyricsFetchJob = viewModelScope.launch {
            isFetchingLyricsFlow.value = true
            try {
                val fetched = repository.fetchAndCacheLyrics(track)
                if (fetched.isNotEmpty()) {
                    playerController.updateCurrentTrackLyrics(track.id, fetched)
                }
            } finally {
                isFetchingLyricsFlow.value = false
            }
        }
    }

    fun refreshLyricsForCurrentTrack() {
        val track = uiState.value.playback.currentTrack ?: return
        if (uiState.value.preferences.offlineMode) {
            emitMessage("Offline Mode is ON — live lyrics fetch requires internet")
            return
        }
        lyricsFetchJob?.cancel()
        lyricsFetchJob = viewModelScope.launch {
            isFetchingLyricsFlow.value = true
            val fetched = try {
                repository.fetchAndCacheLyrics(track)
            } finally {
                isFetchingLyricsFlow.value = false
            }
            if (fetched.isNotEmpty()) {
                playerController.updateCurrentTrackLyrics(track.id, fetched)
                emitMessage("Synced ${fetched.size} live lyric lines for \"${track.title}\"")
            } else {
                emitMessage("No live lyrics found on LRCLIB/Lyrics.ovh for \"${track.title}\"")
            }
        }
    }

    fun updateSearchQuery(query: String) {
        if (searchQueryFlow.value == query) return
        searchQueryFlow.value = query
        searchJob?.cancel()
        currentSearchPage = 1
        val normalized = query.trim().lowercase()
        if (normalized.length < 2 || uiState.value.preferences.offlineMode) {
            onlineResultsFlow.value = emptyList()
            isSearchingOnlineFlow.value = false
            isLoadingMoreSearchFlow.value = false
            return
        }

        // 1. Instant exact memory cache hit (0ms!)
        searchMemoryCache[normalized]?.let { cached ->
            if (cached.isNotEmpty()) {
                onlineResultsFlow.value = cached
                isSearchingOnlineFlow.value = false
                return
            }
        }

        // 2. Instant prefix preview from cached searches while live APIs fetch fresh hits
        if (normalized.length >= 3) {
            val prefixHit = searchMemoryCache.entries
                .firstOrNull { (k, v) -> v.isNotEmpty() && (normalized.startsWith(k) || k.startsWith(normalized)) }
                ?.value
                ?.filter { t ->
                    t.title.contains(normalized, ignoreCase = true) ||
                        t.artist.contains(normalized, ignoreCase = true) ||
                        t.album.contains(normalized, ignoreCase = true)
                }
            if (!prefixHit.isNullOrEmpty()) {
                onlineResultsFlow.value = prefixHit
            }
        }

        searchJob = viewModelScope.launch {
            delay(90L)
            if (searchQueryFlow.value != query) return@launch
            isSearchingOnlineFlow.value = true
            try {
                val prefs = uiState.value.preferences
                val customUrl = prefs.customApiUrl.takeIf { it.isNotBlank() }
                val tracks = try {
                    repository.searchOnlineMusic(
                        query = query,
                        page = 1,
                        customApiUrl = customUrl,
                        enabledApiProviders = prefs.enabledApiProviders,
                        onPartialResults = { partial ->
                            if (searchQueryFlow.value == query && partial.isNotEmpty()) {
                                onlineResultsFlow.value = partial
                            }
                        }
                    ).getOrDefault(emptyList())
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    emptyList()
                }
                if (tracks.isNotEmpty()) {
                    if (searchMemoryCache.size >= 60) searchMemoryCache.clear()
                    searchMemoryCache[normalized] = tracks
                }
                if (searchQueryFlow.value == query) {
                    onlineResultsFlow.value = tracks
                }
            } finally {
                if (searchQueryFlow.value == query || searchJob?.isCancelled == true) {
                    isSearchingOnlineFlow.value = false
                }
            }
        }
    }

    fun loadMoreSearchResults() {
        val query = searchQueryFlow.value.trim()
        if (query.length < 2 || uiState.value.preferences.offlineMode || isLoadingMoreSearchFlow.value) return
        val nextPage = currentSearchPage + 1
        viewModelScope.launch {
            isLoadingMoreSearchFlow.value = true
            try {
                val prefs = uiState.value.preferences
                val customUrl = prefs.customApiUrl.takeIf { it.isNotBlank() }
                val newTracks = runCatching {
                    repository.searchOnlineMusic(query, page = nextPage, customUrl, prefs.enabledApiProviders)
                        .getOrDefault(emptyList())
                }.getOrDefault(emptyList())
                if (searchQueryFlow.value.trim() == query && newTracks.isNotEmpty()) {
                    currentSearchPage = nextPage
                    onlineResultsFlow.value = (onlineResultsFlow.value + newTracks).distinctBy { it.id }
                }
            } finally {
                isLoadingMoreSearchFlow.value = false
            }
        }
    }

    fun buildSameTypeQueue(
        targetTrack: Track,
        candidatePool: List<Track>
    ): List<Track> {
        val cleanTargetGenre = targetTrack.genre.trim().lowercase()
        val cleanTargetArtist = targetTrack.artist.trim().lowercase()
        val targetTitleWords = targetTrack.title.lowercase().split(TRACK_WORD_SPLIT_REGEX).filter { it.length >= 3 }.toSet()

        fun scoreTrack(t: Track): Int {
            if (t.id == targetTrack.id) return 10000
            var score = 0
            val tGenre = t.genre.trim().lowercase()
            val tArtist = t.artist.trim().lowercase()

            // 1. Same exact genre (highest priority)
            if (cleanTargetGenre.isNotEmpty() && tGenre.isNotEmpty()) {
                if (tGenre == cleanTargetGenre) {
                    score += 60
                } else if (tGenre.contains(cleanTargetGenre) || cleanTargetGenre.contains(tGenre)) {
                    score += 40
                }
            }

            // 2. Same artist
            if (cleanTargetArtist.isNotEmpty() && tArtist.isNotEmpty()) {
                if (tArtist == cleanTargetArtist) {
                    score += 50
                } else if (tArtist.contains(cleanTargetArtist) || cleanTargetArtist.contains(tArtist)) {
                    score += 30
                }
            }

            // 3. Same album
            if (targetTrack.album.isNotBlank() && t.album.isNotBlank() && targetTrack.album.equals(t.album, ignoreCase = true)) {
                score += 25
            }

            // 4. Same vibe / mood tags
            val tWords = t.title.lowercase().split(TRACK_WORD_SPLIT_REGEX).filter { it.length >= 3 }.toSet()
            val sharedVibes = targetTitleWords.intersect(tWords).intersect(VIBE_MATCH_WORDS)
            score += (sharedVibes.size * 20)

            // 5. Close BPM energy match
            val bpmDiff = kotlin.math.abs(targetTrack.bpm - t.bpm)
            if (bpmDiff <= 8) score += 10
            else if (bpmDiff <= 16) score += 5

            return score
        }

        val poolWithoutTarget = candidatePool.asSequence().filter { it.id != targetTrack.id }.take(120).toList()
        val scoredList = poolWithoutTarget.map { it to scoreTrack(it) }

        val sameTypeTracks = scoredList
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenBy { it.first.id })
            .map { it.first }

        val sameTypeIds = sameTypeTracks.mapTo(HashSet(sameTypeTracks.size)) { it.id }
        val globalPool = (uiState.value.globalChartTracks.asSequence() + uiState.value.allTracks.asSequence())
            .filter { it.id != targetTrack.id && it.id !in sameTypeIds }
            .take(80)
            .toList()
        val additionalSameType = globalPool
            .map { it to scoreTrack(it) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenBy { it.first.id })
            .map { it.first }

        val cohesiveQueue = (listOf(targetTrack) + sameTypeTracks + additionalSameType).distinctBy { it.id }
        return if (cohesiveQueue.size > 1) {
            cohesiveQueue.take(40)
        } else {
            (listOf(targetTrack) + poolWithoutTarget).distinctBy { it.id }.take(40)
        }
    }

    fun playTrack(track: Track, queue: List<Track> = uiState.value.visibleTracks) {
        val pool = (
            queue.asSequence().take(50) +
                uiState.value.visibleTracks.asSequence().take(50) +
                uiState.value.globalChartTracks.asSequence().take(30) +
                uiState.value.allTracks.asSequence().take(50)
            )
            .distinctBy { it.id }
            .take(140)
            .toList()
        val freshQueue = buildSameTypeQueue(track, pool)
        val variedQueue = nextSongRotator.buildVariedQueue(track, freshQueue)
        playerController.playTrack(track, variedQueue)
    }

    fun onAppBackgroundStateChanged(inBackground: Boolean) {
        playerController.handleAppBackgroundTransition(inBackground)
    }

    fun playPlaylist(playlist: Playlist, shuffle: Boolean = false) {
        if (playlist.tracks.isEmpty()) {
            emitMessage("Playlist is empty. Add some tracks first!")
            return
        }
        val tracks = if (shuffle) playlist.tracks.shuffled() else playlist.tracks
        nextSongRotator.recordQueueTransitions(tracks)
        playerController.playTrack(tracks.first(), tracks)
    }

    fun shuffleAll() {
        val pool = uiState.value.visibleTracks
        if (pool.isEmpty()) {
            emitMessage("No tracks available in current mode")
            return
        }
        val shuffled = pool.shuffled()
        nextSongRotator.recordQueueTransitions(shuffled)
        playerController.playTrack(shuffled.first(), shuffled)
    }

    fun togglePlayPause() {
        playerController.togglePlayPause()
    }

    fun setOnLocalPlaybackSyncListener(listener: ((Track, Long, Boolean) -> Unit)?) {
        playerController.onLocalPlaybackSyncEvent = listener
    }

    fun applyRemoteSyncedPlayback(track: Track, positionMs: Long, shouldPlay: Boolean) {
        playerController.applyRemoteRoomSync(track, positionMs, shouldPlay)
    }

    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()

    fun setAbLoopA() {
        playerController.setLoopPointA()
        emitMessage("A-B Loop Point A marked")
    }

    fun setAbLoopB() {
        playerController.setLoopPointB()
        emitMessage("A-B Loop Active")
    }

    fun clearAbLoop() {
        playerController.clearAbLoop()
        emitMessage("A-B Loop cleared")
    }

    fun addToQueue(track: Track) {
        playerController.addToQueue(track)
        emitMessage("Added \"${track.title}\" to queue")
    }

    fun playNext(track: Track) {
        uiState.value.playback.currentTrack?.id?.let { curId ->
            nextSongRotator.recordTransition(curId, track.id)
        }
        playerController.playNextInQueue(track)
        emitMessage("Playing \"${track.title}\" next")
    }

    fun jumpToQueueIndex(index: Int) = playerController.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)

    fun clearUpcomingQueue() {
        playerController.clearUpcomingQueue()
        emitMessage("Cleared upcoming songs from queue")
    }

    fun shuffleUpcomingQueue() {
        playerController.shuffleUpcomingQueue()
        emitMessage("Shuffled upcoming queue")
    }

    fun saveQueueAsPlaylist(name: String) {
        val queue = uiState.value.playback.queue
        if (queue.isEmpty()) {
            emitMessage("Play a song first to save the queue")
            return
        }
        val cleanName = name.trim().ifEmpty { "My Mix (${queue.size} songs)" }
        viewModelScope.launch {
            repository.saveTracksAsNewPlaylist(cleanName, queue)
            emitMessage("Saved \"$cleanName\" (${queue.size} songs)")
        }
    }

    fun clearUnusedCloudCache() {
        viewModelScope.launch {
            val cleared = repository.clearUnusedCloudCache()
            emitMessage(
                if (cleared > 0) "Cleared $cleared cached songs (favorites & downloads kept)"
                else "No extra cached songs to clear"
            )
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repository.toggleFavorite(track)
        }
    }

    fun downloadTrack(track: Track) {
        if (track.isDownloaded) {
            emitMessage("\"${track.title}\" is already saved offline")
            return
        }
        viewModelScope.launch {
            emitMessage("Downloading \"${track.title}\" to Music/SoundLoop...")
            val res = repository.downloadTrack(track)
            if (res.isSuccess) {
                emitMessage("Saved \"${track.title}\" to Music/SoundLoop")
            } else {
                val reason = res.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                emitMessage(reason ?: "Could not download \"${track.title}\"")
            }
        }
    }

    fun removeDownload(track: Track) {
        viewModelScope.launch {
            repository.removeDownload(track)
            emitMessage("Removed offline copy of \"${track.title}\"")
        }
    }

    fun downloadAllLiked() {
        viewModelScope.launch {
            val pending = uiState.value.favoriteTracks.filter { !it.isDownloaded && !it.isLocalImport }
            if (pending.isEmpty()) {
                emitMessage("All liked tracks are already downloaded offline")
                return@launch
            }
            emitMessage("Downloading ${pending.size} liked tracks...")
            repository.downloadAllTracks(pending)
            emitMessage("All liked tracks saved offline")
        }
    }

    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importLocalAudioUris(uris)
            emitMessage("Imported $count local audio file(s) to Device Audio")
        }
    }

    fun deleteLocalImport(track: Track) {
        viewModelScope.launch {
            repository.deleteLocalImport(track.id)
            emitMessage("Removed \"${track.title}\" from SoundLoop")
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            emitMessage("Created playlist \"$name\"")
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlist.id, track)
            emitMessage("Added \"${track.title}\" to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            emitMessage("Deleted playlist \"${playlist.name}\"")
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        playerController.setSleepTimerMinutes(minutes)
        if (minutes > 0) emitMessage("Sleep timer set for $minutes min")
    }

    fun setSleepAtEndOfTrack() {
        playerController.setSleepAtEndOfTrack(true)
        emitMessage("Playback will pause after this track")
    }

    fun cancelSleepTimer() {
        playerController.cancelSleepTimer()
        emitMessage("Sleep timer cancelled")
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { prefsRepository.setPlaybackSpeed(speed) }
    }

    fun setPitchSemitones(semitones: Float) {
        viewModelScope.launch { prefsRepository.setPitchSemitones(semitones) }
    }

    fun setHiResClarityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHiResClarityEnabled(enabled)
            emitMessage(if (enabled) "Hi-Res Studio Clarity ON" else "Hi-Res Studio Clarity OFF")
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setEqualizerEnabled(enabled) }
    }

    fun setEqPreset(preset: EqualizerPreset) {
        viewModelScope.launch { prefsRepository.setEqPreset(preset) }
    }

    fun setEqBand(bandIndex: Int, dbLevel: Int) {
        viewModelScope.launch {
            val current = uiState.value.preferences.eqBandLevelsDb.toMutableList()
            if (bandIndex in current.indices) {
                current[bandIndex] = dbLevel.coerceIn(-12, 12)
                prefsRepository.setCustomEqBands(current)
            }
        }
    }

    fun setBassBoost(strength: Int) {
        viewModelScope.launch { prefsRepository.setBassBoost(strength) }
    }

    fun setVirtualizer(strength: Int) {
        viewModelScope.launch { prefsRepository.setVirtualizer(strength) }
    }

    fun setReverbPreset(preset: Int) {
        viewModelScope.launch { prefsRepository.setReverbPreset(preset) }
    }

    fun setLiveWallpaperTheme(theme: LiveWallpaperTheme) {
        viewModelScope.launch {
            prefsRepository.setLiveWallpaperTheme(theme)
            emitMessage("Live HD Wallpaper: ${theme.title}")
        }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch {
            prefsRepository.setAudioQuality(quality)
            emitMessage("Audio engine set to ${quality.label}")
        }
    }

    fun setSmoothnessMode(mode: PlaybackSmoothnessMode) {
        viewModelScope.launch {
            prefsRepository.setSmoothnessMode(mode)
            emitMessage("Buffering mode: ${mode.title}")
        }
    }

    fun applySoundProfile(profile: SoundProfile) {
        viewModelScope.launch {
            prefsRepository.applySoundProfile(profile)
            emitMessage("Sound profile: ${profile.title}")
        }
    }

    fun setSoftFadeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSoftFadeEnabled(enabled)
        }
    }

    fun setVolumeLevelingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setVolumeLevelingEnabled(enabled)
        }
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSkipSilenceEnabled(enabled)
        }
    }

    fun setMasterOutputTrim(trim: Float) {
        viewModelScope.launch {
            prefsRepository.setMasterOutputTrim(trim)
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepository.setCrossfadeSeconds(seconds) }
    }

    fun setOfflineMode(enabled: Boolean) {
        if (enabled && isAutoSyncingHindiFlow.value) {
            hindiAutoSyncJob?.cancel()
            hindiAutoSyncJob = null
            isAutoSyncingHindiFlow.value = false
        }
        viewModelScope.launch {
            prefsRepository.setOfflineMode(enabled)
            emitMessage(if (enabled) "Offline Mode enabled" else "Online + Offline streaming active")
        }
    }

    fun setWifiOnlyDownload(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setWifiOnlyDownload(enabled) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDarkTheme(enabled) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDynamicColor(enabled) }
    }

    fun setFrostedGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setFrostedGlassEnabled(enabled)
            emitMessage(if (enabled) "Frosted Glass ON" else "Frosted Glass OFF (Matte)")
        }
    }

    fun setNowPlayingFrostedBackdrop(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNowPlayingFrostedBackdrop(enabled)
            emitMessage(if (enabled) "Now Playing Frosted Glass Aura ON" else "Pure Midnight Solid Player ON")
        }
    }

    fun setSongVideoModeAllowed(allowed: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSongVideoModeAllowed(allowed)
            emitMessage(if (allowed) "In-App Song Video Mode Enabled" else "Song Video Mode Disabled")
        }
    }

    fun setAccentColor(accent: AppAccentColor) {
        viewModelScope.launch {
            prefsRepository.setAccentColor(accent)
            emitMessage("Theme Accent: ${accent.title}")
        }
    }

    fun setPlayerDeckStyle(style: PlayerDeckStyle) {
        viewModelScope.launch {
            prefsRepository.setPlayerDeckStyle(style)
            emitMessage("Player Style: ${style.title}")
        }
    }

    fun setVisualizerPattern(pattern: VisualizerPattern) {
        viewModelScope.launch {
            prefsRepository.setVisualizerPattern(pattern)
            emitMessage("Visualizer: ${pattern.title}")
        }
    }

    fun setNightcoreEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNightcoreEnabled(enabled)
            emitMessage(if (enabled) "⚡ Nightcore Mode Active (1.25x tempo + 2st pitch)" else "Nightcore Mode OFF")
        }
    }

    fun setSlowedReverbEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSlowedReverbEnabled(enabled)
            emitMessage(if (enabled) "🌧️ Slowed + Reverb Active (0.85x + Hall Reverb)" else "Slowed + Reverb OFF")
        }
    }

    fun redeemExtensionCode(code: String) {
        val currentInstalled = uiState.value.preferences.installedExtensionCodes
        val result = SoundLoopExtensionManager.redeemExtensionCode(code, currentInstalled)
        lastRedeemResultFlow.value = result

        when (result) {
            is ExtensionRedeemResult.Success -> {
                viewModelScope.launch {
                    if (result.isAllUnlocked) {
                        SoundLoopExtensionManager.OFFICIAL_EXTENSIONS.forEach { ext ->
                            prefsRepository.installExtensionCode(ext.code)
                        }
                        prefsRepository.installExtensionCode("GODMODE")
                    } else {
                        prefsRepository.installExtensionCode(result.extension.code)
                        if (!result.extension.customApiUrl.isNullOrBlank()) {
                            prefsRepository.setCustomApiUrl(result.extension.customApiUrl)
                        }
                        when (result.extension.code) {
                            "CYBERPUNK_NEON" -> {
                                prefsRepository.setLiveWallpaperTheme(LiveWallpaperTheme.CYBERPUNK_MAGENTA)
                                prefsRepository.setAccentColor(AppAccentColor.MAGENTA)
                            }
                            "VINYL_STUDIO_RETRO" -> {
                                prefsRepository.setPlayerDeckStyle(PlayerDeckStyle.TURNTABLE_VINYL)
                            }
                            "SUPER_BASS_8D" -> {
                                prefsRepository.applySoundProfile(SoundProfile.DEEP_SUB_BASS)
                                prefsRepository.setBassBoost(600)
                                prefsRepository.setVirtualizer(500)
                            }
                            "NIGHTCORE_LOFI_FX" -> {
                                prefsRepository.setNightcoreEnabled(true)
                            }
                        }
                    }
                    emitMessage(result.message)
                }
            }
            is ExtensionRedeemResult.Error -> {
                emitMessage(result.message)
            }
        }
    }

    fun toggleExtension(code: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.toggleExtensionCode(code, enabled)
            emitMessage(if (enabled) "Extension '$code' enabled" else "Extension '$code' disabled")
        }
    }

    fun clearRedeemResult() {
        lastRedeemResultFlow.value = null
    }

    fun setCustomApiUrl(url: String) {
        viewModelScope.launch {
            prefsRepository.setCustomApiUrl(url)
            emitMessage(if (url.isNotBlank()) "Custom API Provider: $url" else "Custom API Provider reset")
        }
    }

    fun setApiProviderEnabled(providerId: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setApiProviderEnabled(providerId, enabled)
            emitMessage(if (enabled) "API Engine enabled" else "API Engine paused")
        }
    }

    fun enableAllApiProviders() {
        viewModelScope.launch {
            prefsRepository.setAllApiProvidersEnabled()
            emitMessage("All ${com.example.data.model.MusicApiProvider.entries.size} Music APIs enabled")
        }
    }

    // ---- 100+ Settings & Power Features Setters / Actions ----

    fun seekRelativeSeconds(deltaSec: Int) {
        playerController.seekRelativeSeconds(deltaSec)
    }

    fun reverseUpcomingQueue() {
        playerController.reverseUpcomingQueue()
        emitMessage("Reversed upcoming queue order")
    }

    fun deduplicateUpcomingQueue() {
        val removed = playerController.deduplicateUpcomingQueue()
        emitMessage(
            if (removed > 0) "Removed $removed duplicate songs from queue"
            else "Queue has no duplicates"
        )
    }

    fun setStopAfterSongsCount(count: Int?) {
        playerController.setStopAfterSongsCount(count)
        emitMessage(
            if (count != null) "Music will stop after $count song(s)"
            else "Stop-after-songs timer cleared"
        )
    }

    fun setAmoledPureBlackBg(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAmoledPureBlackBg(enabled) }
    }

    fun setArtworkCornerStyle(style: ArtworkCornerStyle) {
        viewModelScope.launch {
            prefsRepository.setArtworkCornerStyle(style)
            emitMessage("Artwork corner: ${style.title}")
        }
    }

    fun setMiniPlayerProgressStyle(style: MiniPlayerProgressStyle) {
        viewModelScope.launch { prefsRepository.setMiniPlayerProgressStyle(style) }
    }

    fun setPlayPauseFadeMs(ms: Int) {
        viewModelScope.launch { prefsRepository.setPlayPauseFadeMs(ms) }
    }

    fun setCrossfadeCurve(curve: CrossfadeCurve) {
        viewModelScope.launch {
            prefsRepository.setCrossfadeCurve(curve)
            emitMessage("Crossfade curve: ${curve.title}")
        }
    }

    fun setLimiterPreset(preset: LimiterPreset) {
        viewModelScope.launch {
            prefsRepository.setLimiterPreset(preset)
            emitMessage("Limiter mode: ${preset.title}")
        }
    }

    fun setPreservePitchEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setPreservePitchEnabled(enabled) }
    }

    fun setLofiFilterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setLofiFilterEnabled(enabled)
            emitMessage(if (enabled) "Warm Lo-Fi Tape Filter ON" else "Lo-Fi Tape Filter OFF")
        }
    }

    fun setSpatial8dEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSpatial8dEnabled(enabled)
            emitMessage(if (enabled) "8D surround on" else "8D surround off")
        }
    }

    fun setNeuralHarmonicEnhancer(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNeuralHarmonicEnhancer(enabled)
            emitMessage(if (enabled) "Warm clarity on" else "Warm clarity off")
        }
    }

    fun setSolfeggio432Hz(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSolfeggio432Hz(enabled)
            emitMessage(if (enabled) "432 Hz tuning on" else "432 Hz tuning off")
        }
    }

    fun setPreampGainMb(gainMb: Int) {
        viewModelScope.launch { prefsRepository.setPreampGainMb(gainMb) }
    }

    fun setChannelBalance(balance: Float) {
        viewModelScope.launch { prefsRepository.setChannelBalance(balance) }
    }

    fun setMonoDownmixEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setMonoDownmixEnabled(enabled)
            emitMessage(if (enabled) "Mono Downmix active (Single-earbud safe)" else "Stereo Output restored")
        }
    }

    fun setGaplessPlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setGaplessPlaybackEnabled(enabled) }
    }

    fun setPauseOnHeadsetUnplug(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setPauseOnHeadsetUnplug(enabled) }
    }

    fun setPauseOnAudioFocusLoss(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setPauseOnAudioFocusLoss(enabled) }
    }

    fun setAutoPlayRelatedEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutoPlayRelatedEnabled(enabled) }
    }

    fun setFadeOutOnSleepEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setFadeOutOnSleepEnabled(enabled) }
    }

    fun setSeekStepSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepository.setSeekStepSeconds(seconds) }
    }

    fun setReplayThresholdSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepository.setReplayThresholdSeconds(seconds) }
    }

    fun setAutoResumeLastTrack(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutoResumeLastTrack(enabled) }
    }

    fun setShakeToSkipEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setShakeToSkipEnabled(enabled)
            emitMessage(if (enabled) "Shake Phone to Skip ON" else "Shake-to-Skip OFF")
        }
    }

    fun setShakeSensitivity(sensitivity: Float) {
        viewModelScope.launch { prefsRepository.setShakeSensitivity(sensitivity) }
    }

    fun setKeepScreenOnPlayer(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setKeepScreenOnPlayer(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setDoubleTapSeekEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDoubleTapSeekEnabled(enabled) }
    }

    fun setSwipeArtworkToSkip(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setSwipeArtworkToSkip(enabled) }
    }

    fun setShowSeekStepButtons(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowSeekStepButtons(enabled) }
    }

    fun setShowRemainingTime(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowRemainingTime(enabled) }
    }

    fun setCarModeLargeControls(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setCarModeLargeControls(enabled)
            emitMessage(if (enabled) "Car / Drive Large Controls ON" else "Standard Player Controls")
        }
    }

    fun setLyricsFontScale(scale: LyricsFontScale) {
        viewModelScope.launch { prefsRepository.setLyricsFontScale(scale) }
    }

    fun setLyricsAlignment(alignment: LyricsTextAlignment) {
        viewModelScope.launch { prefsRepository.setLyricsAlignment(alignment) }
    }

    fun setLyricsAutoScroll(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setLyricsAutoScroll(enabled) }
    }

    fun setAutoFetchLyricsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutoFetchLyricsEnabled(enabled) }
    }

    fun setHomeLayoutCompact(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHomeLayoutCompact(enabled) }
    }

    fun setShowHomeSearchBar(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeSearchBar(enabled) }
    }

    fun setShowHomeHudChips(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeHudChips(enabled) }
    }

    fun setShowHomeSingersRow(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeSingersRow(enabled) }
    }

    fun setShowHomeCharts(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeCharts(enabled) }
    }

    fun setShowHomeRadio(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeRadio(enabled) }
    }

    fun setShowHomePlaylists(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomePlaylists(enabled) }
    }

    fun setShowHomeRecent(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHomeRecent(enabled) }
    }

    fun setLockQueueEdits(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setLockQueueEdits(enabled) }
    }

    fun setAutoCacheLimitTracks(limit: Int) {
        viewModelScope.launch {
            prefsRepository.setAutoCacheLimitTracks(limit)
            if (limit > 0) {
                val pruned = repository.enforceCacheLimit(limit)
                if (pruned > 0) emitMessage("Auto-Cache cap pruned $pruned old tracks")
            }
        }
    }

    fun resetAllPreferences() {
        viewModelScope.launch {
            prefsRepository.resetAllPreferences()
            emitMessage("All SoundLoop settings restored to Studio Defaults")
        }
    }

    fun startPomodoroFocus(minutes: Int, label: String = "Deep Focus") {
        pomodoroJob?.cancel()
        val total = (minutes.coerceIn(1, 120)) * 60L
        pomodoroFlow.value = PomodoroState(
            remainingSec = total,
            totalSec = total,
            modeLabel = label,
            isRunning = true
        )
        emitMessage("Started $label ($minutes min focus timer)")
        pomodoroJob = viewModelScope.launch {
            var left = total
            while (left > 0 && isActive) {
                delay(1000L)
                left--
                pomodoroFlow.value = PomodoroState(
                    remainingSec = left,
                    totalSec = total,
                    modeLabel = label,
                    isRunning = true
                )
            }
            if (isActive) {
                if (playerController.state.value.isPlaying) {
                    playerController.togglePlayPause()
                }
                pomodoroFlow.value = PomodoroState()
                emitMessage("Focus session \"$label\" complete! Take a short break.")
            }
        }
    }

    fun cancelPomodoro() {
        pomodoroJob?.cancel()
        pomodoroFlow.value = PomodoroState()
        emitMessage("Focus timer stopped")
    }

    fun updateTrackMetadata(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        bpm: Int
    ) {
        viewModelScope.launch {
            repository.updateTrackMetadata(trackId, title, artist, album, genre, bpm)
            emitMessage("Updated tags for \"$title\"")
        }
    }

    fun saveCustomLyrics(trackId: String, rawLyricsText: String) {
        val cleanLines = rawLyricsText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val durationMs = uiState.value.allTracks.firstOrNull { it.id == trackId }?.durationMs
            ?.takeIf { it > 0L } ?: 180_000L
        val stepMs = if (cleanLines.isNotEmpty()) (durationMs / cleanLines.size).coerceAtLeast(1500L) else 3000L
        val lyricObjs = cleanLines.mapIndexed { idx, line ->
            LyricLine(timestampMs = idx * stepMs, text = line)
        }
        viewModelScope.launch {
            repository.updateTrackCustomLyrics(trackId, lyricObjs)
            if (lyricObjs.isNotEmpty()) {
                playerController.updateCurrentTrackLyrics(trackId, lyricObjs)
            }
            emitMessage("Saved ${lyricObjs.size} custom lyric lines")
        }
    }

    fun removeDuplicateTracks() {
        viewModelScope.launch {
            val removed = repository.removeDuplicateTracks(uiState.value.allTracks)
            emitMessage(
                if (removed > 0) "Cleaned $removed duplicate songs from library"
                else "Library is already clean — 0 duplicates found"
            )
        }
    }

    fun generateSmartPlaylist(type: String) {
        val all = uiState.value.allTracks
        val favorites = uiState.value.favoriteTracks
        val recent = uiState.value.recentTracks
        val offline = uiState.value.offlineTracks
        val (name, picks) = when (type) {
            "HINDI" -> "Top Hindi Mix" to all.filter {
                it.genre in setOf("Bollywood", "Romantic", "Hindi", "90s Retro", "Sufi", "Acoustic")
            }.shuffled().take(30)
            "GOLD90S" -> "90s Gold Collection" to all.filter {
                it.genre.equals("90s Retro", ignoreCase = true) ||
                    it.title.contains("90s", true) ||
                    it.artist.contains("Kumar Sanu", true) ||
                    it.artist.contains("Udit Narayan", true) ||
                    it.artist.contains("Alka Yagnik", true)
            }.ifEmpty { all.filter { it.genre in setOf("Romantic", "Bollywood") } }.shuffled().take(25)
            "WORKOUT" -> "High Energy 120+ BPM" to all.filter { it.bpm >= 118 }.ifEmpty { all }.shuffled().take(25)
            "RECENT" -> "Recently Played Mix" to recent.take(25)
            else -> "Liked Offline Vault" to (favorites + offline).distinctBy { it.id }.take(30)
        }
        if (picks.isEmpty()) {
            emitMessage("Not enough matching songs for $name yet")
            return
        }
        viewModelScope.launch {
            repository.saveTracksAsNewPlaylist(name, picks)
            emitMessage("Generated \"$name\" (${picks.size} songs)")
        }
    }

    fun buildBackupExportText(): String {
        val state = uiState.value
        val sb = StringBuilder()
        sb.appendLine("SoundLoop Studio Backup — Developed by Pankaj")
        sb.appendLine("Tracks Indexed: ${state.allTracks.size} | Favorites: ${state.favoriteTracks.size} | Offline: ${state.offlineTracks.size}")
        sb.appendLine()
        sb.appendLine("=== Playlists (${state.playlists.size}) ===")
        state.playlists.forEach { pl ->
            sb.appendLine("* ${pl.name} (${pl.tracks.size} songs) - ${pl.description}")
            pl.tracks.take(25).forEach { t ->
                sb.appendLine("   - ${t.title} — ${t.artist} [${t.genre}]")
            }
        }
        sb.appendLine()
        sb.appendLine("=== Liked Favorites (${state.favoriteTracks.size}) ===")
        state.favoriteTracks.take(50).forEach { t ->
            sb.appendLine(" - ${t.title} — ${t.artist} (${t.album})")
        }
        return sb.toString()
    }

    private val proExclusiveGroupsByName: Map<String, Set<String>> by lazy {
        ProSettings2000Catalog.allSettings
            .filter { !it.exclusiveGroup.isNullOrBlank() }
            .groupBy { it.exclusiveGroup!! }
            .mapValues { (_, items) -> items.map { it.id }.toSet() }
    }

    fun applyProMatrixSetting(setting: ProMatrixSetting) {
        viewModelScope.launch {
            val siblings = setting.exclusiveGroup?.let { proExclusiveGroupsByName[it] }.orEmpty()
            prefsRepository.applyProMatrixSetting(setting, siblings)
            emitMessage("Applied #${setting.number}: ${setting.title}")
        }
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    fun setOutputPrecision(precision: AudioOutputPrecision) = viewModelScope.launch {
        prefsRepository.setOutputPrecision(precision)
        playerController.refreshAudioOutputDevices()
        emitMessage("Output precision set to ${precision.label}")
    }

    fun setPreferUsbDac(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setPreferUsbDac(enabled)
        playerController.refreshAudioOutputDevices()
    }

    fun setBitPerfectOutput(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBitPerfectOutput(enabled)
    }

    fun setAllowDacsWithoutVolumeControl(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setAllowDacsWithoutVolumeControl(enabled)
    }

    fun setConvertLowerSpecDacs(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setConvertLowerSpecDacs(enabled)
    }

    fun setInAppVolumeControl(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setInAppVolumeControl(enabled)
    }

    fun setVideoInMiniPlayer(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setVideoInMiniPlayer(enabled)
    }

    fun getActiveVolumeFraction(): Float {
        val prefs = uiState.value.preferences
        return if (prefs.inAppVolumeControl) {
            prefs.inAppVolume
        } else {
            playerController.getSystemVolumeFraction()
        }
    }

    fun setActiveVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (uiState.value.preferences.inAppVolumeControl) {
            viewModelScope.launch {
                prefsRepository.setInAppVolume(clamped)
            }
        } else {
            playerController.setSystemVolumeFraction(clamped)
        }
    }

    fun importSpotifyPlaylist(
        rawUrlOrId: String,
        languagePreference: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (isImportingSpotifyPlaylistFlow.value) return
        viewModelScope.launch {
            isImportingSpotifyPlaylistFlow.value = true
            val providers = uiState.value.preferences.enabledApiProviders
            val result = repository.importSpotifyPlaylist(
                rawUrlOrId = rawUrlOrId,
                languagePreference = languagePreference,
                enabledProviders = providers
            )
            isImportingSpotifyPlaylistFlow.value = false
            result.onSuccess { playlist ->
                emitMessage("Imported \"${playlist.name}\" (${playlist.tracks.size} songs)")
                if (playlist.tracks.isNotEmpty()) {
                    playTrack(playlist.tracks.first(), playlist.tracks)
                }
                onComplete(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not import Spotify playlist")
                onComplete(false)
            }
        }
    }

    fun openCuratedSpotifyPlaylist(
        curated: com.example.data.remote.CuratedSpotifyPlaylist,
        shuffle: Boolean = false
    ) {
        if (loadingSpotifyPlaylistIdFlow.value == curated.id) return
        viewModelScope.launch {
            loadingSpotifyPlaylistIdFlow.value = curated.id
            val providers = uiState.value.preferences.enabledApiProviders
            val tracks = repository.fetchCuratedSpotifyPlaylist(curated, providers)
            loadingSpotifyPlaylistIdFlow.value = null
            if (tracks.isNotEmpty()) {
                val ordered = if (shuffle) tracks.shuffled() else tracks
                playTrack(ordered.first(), ordered)
                emitMessage("Playing ${curated.title} (${tracks.size} HD songs)")
            } else {
                emitMessage("Could not load ${curated.title} right now")
            }
        }
    }

    private data class LibraryBundle(
        val all: List<Track>,
        val favs: List<Track>,
        val offline: List<Track>,
        val recent: List<Track>,
        val playlists: List<Playlist>
    )

    private data class SearchBundle(
        val query: String,
        val onlineResults: List<Track>,
        val isSearching: Boolean,
        val isLoadingMoreSearch: Boolean
    )

    private data class RadioBundle(
        val stations: List<LiveRadioStation>,
        val selectedTag: String,
        val isLoading: Boolean
    )

    private data class LiveDiscoveryBundle(
        val charts: List<Track>,
        val isLoadingCharts: Boolean,
        val isFetchingLyrics: Boolean,
        val isLoadingMoreCatalog: Boolean,
        val catalogPage: Int
    )

    private data class SingerBundle(
        val name: String?,
        val tracks: List<Track>,
        val isLoading: Boolean
    )

    private data class ExtraStatusBundle(
        val isAutoSyncingHindi: Boolean,
        val autoSyncHindiAddedCount: Int,
        val singer: SingerBundle,
        val platformTrending: com.example.data.model.PlatformTrendingBundle,
        val isLoadingPlatformTrending: Boolean
    )

    private data class StatusBundle(
        val discovery: LiveDiscoveryBundle,
        val radio: RadioBundle,
        val isReady: Boolean,
        val lastRedeemResult: ExtensionRedeemResult?,
        val isAutoSyncingHindi: Boolean,
        val autoSyncHindiAddedCount: Int,
        val singer: SingerBundle,
        val platformTrending: com.example.data.model.PlatformTrendingBundle,
        val isLoadingPlatformTrending: Boolean
    )

    private data class MetaBundle(
        val prefs: SoundLoopPreferences,
        val genre: String,
        val search: SearchBundle
    )

    companion object {
        private val TRACK_WORD_SPLIT_REGEX = Regex("[\\s,_\\-|()\\[\\]]+")
        private val VIBE_MATCH_WORDS = setOf(
            "lofi", "lo-fi", "chill", "slowed", "reverb", "acoustic", "romantic",
            "sad", "remix", "bhajan", "devotional", "party", "bass", "mashup",
            "unplugged", "punjabi", "bollywood", "rock", "pop", "hiphop", "rap"
        )
    }
}
