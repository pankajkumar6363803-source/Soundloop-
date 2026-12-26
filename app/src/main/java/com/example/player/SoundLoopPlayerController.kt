package com.example.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.AudioQuality
import com.example.data.model.CrossfadeCurve
import com.example.data.model.LyricLine
import com.example.data.model.PlaybackProgressState
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.remote.OnlineMusicApi
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private const val MAX_ACTIVE_QUEUE_SIZE = 80

data class PlayerPlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Float = 0f,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val sleepTimerRemainingSec: Long? = null,
    val sleepAtEndOfTrack: Boolean = false,
    val stopAfterSongsRemaining: Int? = null,
    val playingOfflineSource: Boolean = false
)

class SoundLoopPlayerController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(
        SupervisorJob() +
            Dispatchers.Main.immediate +
            kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
    )

    private val _state = MutableStateFlow(PlayerPlaybackState())
    val state: StateFlow<PlayerPlaybackState> = _state.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    private val _exoPlayerFlow = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayerFlow: StateFlow<ExoPlayer?> = _exoPlayerFlow.asStateFlow()

    private val audioOutputMonitor = AudioOutputMonitor(context)
    val audioOutputState: StateFlow<AudioOutputDeviceState> = audioOutputMonitor.state

    fun getSystemVolumeFraction(): Float = audioOutputMonitor.getCurrentStreamVolumeFraction()

    fun setSystemVolumeFraction(fraction: Float) {
        audioOutputMonitor.setStreamVolumeFraction(fraction)
    }

    fun refreshAudioOutputDevices() {
        audioOutputMonitor.refreshNow()
    }

    var onPlaybackErrorMessage: ((String) -> Unit)? = null
    var onLocalPlaybackSyncEvent: ((Track, Long, Boolean) -> Unit)? = null
    private var suppressSyncPushUntilMs: Long = 0L

    private fun shouldNotifySync(): Boolean =
        android.os.SystemClock.elapsedRealtime() > suppressSyncPushUntilMs

    private var playbackService: PlaybackService? = null
    private var exoPlayer: ExoPlayer? = null
    private var isBound = false

    private var positionTickerJob: Job? = null
    private var consecutiveAudioErrorSkips: Int = 0
    private var sleepTimerJob: Job? = null
    private var volumeRampJob: Job? = null
    private var fallbackCatalogPool: List<Track> = emptyList()
    private var lastEnabledProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS
    private var offlineModeFlag: Boolean = false
    private var playTrackJob: Job? = null
    private var audioRecoveryJob: Job? = null
    private var nextTrackPrefetchJob: Job? = null
    private var networkRecoverJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var pendingReconnectOnNetworkRestore: Boolean = false
    @Volatile
    private var lastKnownNetworkAvailable: Boolean = true
    @Volatile
    private var softPauseInProgress: Boolean = false
    private var softStallNudgeCount: Int = 0
    private var softStallNudgeTrackId: String? = null
    private var audioTransientRetryCount: Int = 0
    private var audioRecoveryAttempts: Int = 0
    private var lastRecoveryTrackId: String? = null
    private var pendingPlayRequest: (() -> Unit)? = null
    private var playerListener: Player.Listener? = null
    private var codecRecoveryAttemptedForTrackId: String? = null
    private var desiredSpeed: Float = 1.0f
    private var desiredPitchSemitones: Float = 0f
    private var preservePitchEnabled: Boolean = true
    private var softFadeEnabled: Boolean = true
    private var playPauseFadeMs: Int = 180
    private var crossfadeCurve: CrossfadeCurve = CrossfadeCurve.SMOOTH_S_CURVE
    private var fadeOutOnSleepEnabled: Boolean = true
    private var masterOutputTrim: Float = 1.0f
    private var crossfadeSeconds: Int = 4
    private var preferredQuality: AudioQuality = AudioQuality.LOSSLESS_FLAC
    private var activeSmoothnessMode: PlaybackSmoothnessMode = PlaybackSmoothnessMode.ULTRA_SMOOTH
    private var activeSkipSilence: Boolean = false
    private var activeGapless: Boolean = true
    private var activeHeadsetUnplugPause: Boolean = true
    private var activeFocusPause: Boolean = true
    private var activeChannelBalance: Float = 0f
    private var activeMonoDownmix: Boolean = false
    private var activeSpatial8d: Boolean = false
    private var activeNeuralHarmonicEnhancer: Boolean = false
    private var activeSolfeggio432Hz: Boolean = false
    private var activeReplayThresholdSec: Int = 4
    private var activeAutoPlayRelated: Boolean = true
    private var activeOutputPrecision: AudioOutputPrecision = AudioOutputPrecision.FLOAT_32
    private var activePreferUsbDac: Boolean = true
    private var activeInAppVolumeControl: Boolean = false
    private var activeInAppVolume: Float = 1.0f
    private var audioSavedSpeed: Float = 1.0f
    private var lastConfiguredSmoothnessSvc: PlaybackService? = null

    private fun effectivePlayerVolume(): Float {
        return if (activeInAppVolumeControl) {
            (masterOutputTrim * activeInAppVolume).coerceIn(0f, 1f)
        } else {
            masterOutputTrim.coerceIn(0f, 1f)
        }
    }

    var onSaveSessionPosition: ((String, Long) -> Unit)? = null
    var onRequestRelatedAutoQueue: ((Track) -> Boolean)? = null

    private fun activeMediaPlayer(): ExoPlayer? = exoPlayer

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? PlaybackService.PlaybackBinder ?: return
            val svc = binder.getService()
            playbackService = svc
            svc.onExternalSkipNext = { skipNext() }
            svc.onExternalSkipPrevious = { skipPrevious() }
            svc.onExternalTogglePlayPause = { false }
            svc.onExternalSetPlaying = { false }
            svc.onPlayerRecreated = { newPlayer ->
                exoPlayer = newPlayer
                _exoPlayerFlow.value = newPlayer
                attachPlayerListener(newPlayer)
                applyPlaybackParameters(newPlayer)
                newPlayer.volume = effectivePlayerVolume()
                syncFromPlayer(newPlayer)
            }
            svc.configureAudioEngine(
                smoothnessMode = activeSmoothnessMode,
                skipSilence = activeSkipSilence,
                gaplessPlayback = activeGapless,
                pauseOnHeadsetUnplug = activeHeadsetUnplugPause,
                pauseOnAudioFocusLoss = activeFocusPause,
                channelBalance = activeChannelBalance,
                monoDownmix = activeMonoDownmix,
                spatial8dEnabled = activeSpatial8d,
                neuralHarmonicEnhancer = activeNeuralHarmonicEnhancer,
                solfeggio432Hz = activeSolfeggio432Hz,
                replayThresholdSec = activeReplayThresholdSec,
                outputPrecision = activeOutputPrecision,
                preferUsbDac = activePreferUsbDac,
                preferredUsbDevice = audioOutputMonitor.preferredUsbDeviceInfo
            )
            val player = svc.player
            exoPlayer = player
            _exoPlayerFlow.value = player
            attachPlayerListener(player)
            applyPlaybackParameters(player)
            player.volume = effectivePlayerVolume()
            syncFromPlayer(player)
            pendingPlayRequest?.invoke()
            pendingPlayRequest = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            exoPlayer = null
            _exoPlayerFlow.value = null
        }
    }

    private var audioDeviceObserverJob: Job? = null

    fun connect() {
        registerNetworkMonitor()
        if (audioDeviceObserverJob?.isActive != true) {
            audioDeviceObserverJob = scope.launch {
                audioOutputMonitor.state.collect {
                    playbackService?.configureAudioEngine(
                        smoothnessMode = activeSmoothnessMode,
                        skipSilence = activeSkipSilence,
                        gaplessPlayback = activeGapless,
                        pauseOnHeadsetUnplug = activeHeadsetUnplugPause,
                        pauseOnAudioFocusLoss = activeFocusPause,
                        channelBalance = activeChannelBalance,
                        monoDownmix = activeMonoDownmix,
                        spatial8dEnabled = activeSpatial8d,
                        neuralHarmonicEnhancer = activeNeuralHarmonicEnhancer,
                        solfeggio432Hz = activeSolfeggio432Hz,
                        replayThresholdSec = activeReplayThresholdSec,
                        outputPrecision = activeOutputPrecision,
                        preferUsbDac = activePreferUsbDac,
                        preferredUsbDevice = audioOutputMonitor.preferredUsbDeviceInfo
                    )
                }
            }
        }
        if (isBound) return
        val intent = Intent(context, PlaybackService::class.java)
        isBound = context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun disconnect() {
        unregisterNetworkMonitor()
        audioDeviceObserverJob?.cancel()
        audioOutputMonitor.release()
        networkRecoverJob?.cancel()
        bufferingWatchdogJob?.cancel()
        audioRecoveryJob?.cancel()
        nextTrackPrefetchJob?.cancel()
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        playerListener?.let { listener ->
            exoPlayer?.removeListener(listener)
        }
        playerListener = null
        if (isBound) {
            runCatching { context.unbindService(serviceConnection) }
            isBound = false
        }
        playbackService = null
        exoPlayer = null
        _exoPlayerFlow.value = null
    }

    private fun registerNetworkMonitor() {
        if (networkCallback != null) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        lastKnownNetworkAvailable = hasInternetConnection()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scheduleNetworkRestoreCheck(delayMs = 380L)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                if (hasInternet && (!lastKnownNetworkAvailable || pendingReconnectOnNetworkRestore)) {
                    scheduleNetworkRestoreCheck(delayMs = 380L)
                }
            }

            override fun onLost(network: Network) {
                scope.launch {
                    delay(300L)
                    if (!hasInternetConnection()) {
                        lastKnownNetworkAvailable = false
                        val p = exoPlayer
                        val activeStream = p != null && (p.playWhenReady || p.isPlaying) && !_state.value.playingOfflineSource
                        if (activeStream && !offlineModeFlag) {
                            pendingReconnectOnNetworkRestore = true
                        }
                    }
                }
            }
        }
        networkCallback = callback
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
        }.onFailure {
            runCatching {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, callback)
            }.onFailure {
                networkCallback = null
            }
        }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        networkCallback = null
    }

    private fun scheduleNetworkRestoreCheck(delayMs: Long) {
        networkRecoverJob?.cancel()
        networkRecoverJob = scope.launch {
            delay(delayMs)
            handleNetworkRestored()
        }
    }

    private fun handleNetworkRestored() {
        if (offlineModeFlag || !hasInternetConnection()) return
        val wasDown = !lastKnownNetworkAvailable
        lastKnownNetworkAvailable = true

        val curState = _state.value
        val player = exoPlayer ?: return
        val needsRecover = pendingReconnectOnNetworkRestore ||
            (wasDown && player.playWhenReady && (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_BUFFERING || player.playerError != null))
        if (!needsRecover || curState.playingOfflineSource) return

        pendingReconnectOnNetworkRestore = false
        val savedPos = maxOf(
            player.currentPosition.coerceAtLeast(0L),
            _progressState.value.positionMs.coerceAtLeast(0L)
        )
        playbackService?.recoverStreamAt(savedPos) ?: runCatching {
            val idx = player.currentMediaItemIndex.coerceIn(0, (player.mediaItemCount - 1).coerceAtLeast(0))
            if (player.mediaItemCount > 0) {
                if (player.playbackState != Player.STATE_IDLE) player.stop()
                player.seekTo(idx, savedPos)
                player.playWhenReady = true
                player.prepare()
                player.play()
            }
        }
    }

    private fun isTransientNetworkException(error: PlaybackException): Boolean {
        val httpCode = generateSequence(error as Throwable?) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()
            ?.responseCode
        if (httpCode != null) {
            if (httpCode in setOf(401, 403, 404, 410, 451)) return false
            if (httpCode == 408 || httpCode == 429 || httpCode in 500..599) return true
        }
        return generateSequence(error as Throwable?) { it.cause }.any { cause ->
            cause is SocketTimeoutException ||
                cause is ConnectException ||
                cause is UnknownHostException ||
                cause is SSLException ||
                cause is EOFException ||
                cause is IOException ||
                cause is HttpDataSource.HttpDataSourceException
        } || error.errorCode in setOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_TIMEOUT
        )
    }

    private fun startBufferingStallWatchdog(player: ExoPlayer) {
        if (bufferingWatchdogJob?.isActive == true) return
        if (_state.value.playingOfflineSource || offlineModeFlag) return
        bufferingWatchdogJob = scope.launch {
            while (isActive) {
                delay(8_500L)
                val p = activeMediaPlayer() ?: break
                if (p !== player || !p.playWhenReady || p.playbackState != Player.STATE_BUFFERING || p.isPlaying) {
                    break
                }
                if (_state.value.playingOfflineSource || offlineModeFlag) break
                val stalledPos = p.currentPosition.coerceAtLeast(0L)
                delay(1_200L)
                if (!p.playWhenReady || p.playbackState != Player.STATE_BUFFERING || p.isPlaying) {
                    break
                }
                if (!hasInternetConnection()) {
                    pendingReconnectOnNetworkRestore = true
                    continue
                }
                val curTrack = _state.value.currentTrack ?: break
                if (softStallNudgeTrackId != curTrack.id) {
                    softStallNudgeTrackId = curTrack.id
                    softStallNudgeCount = 0
                }
                if (softStallNudgeCount < 3) {
                    softStallNudgeCount++
                    playbackService?.recoverStreamAt(stalledPos) ?: runCatching {
                        val idx = p.currentMediaItemIndex.coerceIn(0, (p.mediaItemCount - 1).coerceAtLeast(0))
                        if (p.mediaItemCount > 0) {
                            p.stop()
                            p.seekTo(idx, stalledPos)
                            p.prepare()
                            p.play()
                        }
                    }
                } else {
                    val refreshed = repository.refreshPlayableTrack(curTrack, lastEnabledProviders)
                    if (refreshed != null && refreshed.streamUrl != curTrack.streamUrl && _state.value.currentTrack?.id == curTrack.id) {
                        val idx = p.currentMediaItemIndex.coerceIn(0, (p.mediaItemCount - 1).coerceAtLeast(0))
                        if (idx < p.mediaItemCount) {
                            val meta = MediaMetadata.Builder()
                                .setTitle(curTrack.title)
                                .setArtist(curTrack.artist)
                                .setAlbumTitle(curTrack.album)
                                .build()
                            val item = MediaItem.Builder()
                                .setMediaId(curTrack.id)
                                .setUri(Uri.parse(refreshed.streamUrl))
                                .setMediaMetadata(meta)
                                .build()
                            runCatching {
                                p.stop()
                                p.replaceMediaItem(idx, item)
                                p.seekTo(idx, stalledPos)
                                p.playWhenReady = true
                                p.prepare()
                                p.play()
                            }
                        }
                    }
                    break
                }
            }
        }
    }

    fun setOfflineMode(offline: Boolean) {
        offlineModeFlag = offline
    }

    fun applySmoothnessConfig(
        smoothnessMode: PlaybackSmoothnessMode,
        softFade: Boolean,
        skipSilence: Boolean,
        masterTrim: Float,
        crossfadeSec: Int,
        quality: AudioQuality,
        playPauseFadeMs: Int = this.playPauseFadeMs,
        crossfadeCurve: CrossfadeCurve = this.crossfadeCurve,
        preservePitch: Boolean = this.preservePitchEnabled,
        fadeOutOnSleep: Boolean = this.fadeOutOnSleepEnabled,
        gaplessPlayback: Boolean = this.activeGapless,
        pauseOnHeadsetUnplug: Boolean = this.activeHeadsetUnplugPause,
        pauseOnAudioFocusLoss: Boolean = this.activeFocusPause,
        channelBalance: Float = this.activeChannelBalance,
        monoDownmix: Boolean = this.activeMonoDownmix,
        spatial8dEnabled: Boolean = this.activeSpatial8d,
        neuralHarmonicEnhancer: Boolean = this.activeNeuralHarmonicEnhancer,
        solfeggio432Hz: Boolean = this.activeSolfeggio432Hz,
        replayThresholdSec: Int = this.activeReplayThresholdSec,
        autoPlayRelated: Boolean = this.activeAutoPlayRelated,
        outputPrecision: AudioOutputPrecision = this.activeOutputPrecision,
        preferUsbDac: Boolean = this.activePreferUsbDac,
        inAppVolumeControl: Boolean = this.activeInAppVolumeControl,
        inAppVolume: Float = this.activeInAppVolume
    ) {
        val clampedTrim = masterTrim.coerceIn(0.60f, 1.0f)
        val clampedInAppVol = inAppVolume.coerceIn(0f, 1f)
        val clampedCrossfade = crossfadeSec.coerceIn(0, 12)
        val clampedPpFade = playPauseFadeMs.coerceIn(0, 800)
        val clampedBalance = channelBalance.coerceIn(-1f, 1f)
        val clampedReplay = replayThresholdSec.coerceIn(2, 10)
        val svc = playbackService

        if (svc != null &&
            lastConfiguredSmoothnessSvc === svc &&
            activeSmoothnessMode == smoothnessMode &&
            softFadeEnabled == softFade &&
            activeSkipSilence == skipSilence &&
            masterOutputTrim == clampedTrim &&
            crossfadeSeconds == clampedCrossfade &&
            preferredQuality == quality &&
            this.playPauseFadeMs == clampedPpFade &&
            this.crossfadeCurve == crossfadeCurve &&
            preservePitchEnabled == preservePitch &&
            fadeOutOnSleepEnabled == fadeOutOnSleep &&
            activeGapless == gaplessPlayback &&
            activeHeadsetUnplugPause == pauseOnHeadsetUnplug &&
            activeFocusPause == pauseOnAudioFocusLoss &&
            activeChannelBalance == clampedBalance &&
            activeMonoDownmix == monoDownmix &&
            activeSpatial8d == spatial8dEnabled &&
            activeNeuralHarmonicEnhancer == neuralHarmonicEnhancer &&
            activeSolfeggio432Hz == solfeggio432Hz &&
            activeReplayThresholdSec == clampedReplay &&
            activeAutoPlayRelated == autoPlayRelated &&
            activeOutputPrecision == outputPrecision &&
            activePreferUsbDac == preferUsbDac &&
            activeInAppVolumeControl == inAppVolumeControl &&
            activeInAppVolume == clampedInAppVol
        ) {
            return
        }

        activeSmoothnessMode = smoothnessMode
        softFadeEnabled = softFade
        activeSkipSilence = skipSilence
        masterOutputTrim = clampedTrim
        crossfadeSeconds = clampedCrossfade
        preferredQuality = quality
        this.playPauseFadeMs = clampedPpFade
        this.crossfadeCurve = crossfadeCurve
        val pitchChanged = preservePitchEnabled != preservePitch
        preservePitchEnabled = preservePitch
        fadeOutOnSleepEnabled = fadeOutOnSleep
        activeGapless = gaplessPlayback
        activeHeadsetUnplugPause = pauseOnHeadsetUnplug
        activeFocusPause = pauseOnAudioFocusLoss
        activeChannelBalance = clampedBalance
        activeMonoDownmix = monoDownmix
        activeSpatial8d = spatial8dEnabled
        activeNeuralHarmonicEnhancer = neuralHarmonicEnhancer
        activeSolfeggio432Hz = solfeggio432Hz
        activeReplayThresholdSec = clampedReplay
        activeAutoPlayRelated = autoPlayRelated
        activeOutputPrecision = outputPrecision
        activePreferUsbDac = preferUsbDac
        activeInAppVolumeControl = inAppVolumeControl
        activeInAppVolume = clampedInAppVol

        if (svc != null) {
            lastConfiguredSmoothnessSvc = svc
            svc.configureAudioEngine(
                smoothnessMode = smoothnessMode,
                skipSilence = skipSilence,
                gaplessPlayback = gaplessPlayback,
                pauseOnHeadsetUnplug = pauseOnHeadsetUnplug,
                pauseOnAudioFocusLoss = pauseOnAudioFocusLoss,
                channelBalance = activeChannelBalance,
                monoDownmix = monoDownmix,
                spatial8dEnabled = spatial8dEnabled,
                neuralHarmonicEnhancer = activeNeuralHarmonicEnhancer,
                solfeggio432Hz = activeSolfeggio432Hz,
                replayThresholdSec = activeReplayThresholdSec,
                outputPrecision = activeOutputPrecision,
                preferUsbDac = activePreferUsbDac,
                preferredUsbDevice = audioOutputMonitor.preferredUsbDeviceInfo
            )
        }
        if (pitchChanged) {
            exoPlayer?.let { applyPlaybackParameters(it) }
        }
        if (_state.value.sleepTimerRemainingSec == null && volumeRampJob?.isActive != true) {
            exoPlayer?.volume = effectivePlayerVolume()
        }
    }

    fun handleAppBackgroundTransition(@Suppress("UNUSED_PARAMETER") inBackground: Boolean) {
        // Audio-only playback continues smoothly in the background via PlaybackService.
    }

    fun playTrack(track: Track, queueTracks: List<Track>) {
        val preQueue = if (queueTracks.any { it.id == track.id }) {
            queueTracks
        } else {
            listOf(track) + queueTracks
        }
        val rawQueue = if (preQueue.size <= 1 && fallbackCatalogPool.size > 1) {
            val sameType = fallbackCatalogPool.filter { it.id != track.id && it.genre.equals(track.genre, ignoreCase = true) }
            val otherType = fallbackCatalogPool.filter { it.id != track.id && !it.genre.equals(track.genre, ignoreCase = true) }
            (listOf(track) + sameType + otherType).distinctBy { it.id }.take(40)
        } else {
            preQueue
        }
        if (rawQueue.size > 1) {
            fallbackCatalogPool = rawQueue
        }
        val rawIdx = rawQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        // Window oversized catalogs so ExoPlayer & Binder never choke on 2000+ track queues
        val normalizedQueue: List<Track>
        val startIndex: Int
        if (rawQueue.size > MAX_ACTIVE_QUEUE_SIZE) {
            val fromIdx = (rawIdx - 15).coerceAtLeast(0)
            val toIdx = (fromIdx + MAX_ACTIVE_QUEUE_SIZE).coerceAtMost(rawQueue.size)
            normalizedQueue = rawQueue.subList(fromIdx, toIdx).toList()
            startIndex = (rawIdx - fromIdx).coerceIn(0, normalizedQueue.lastIndex)
        } else {
            normalizedQueue = rawQueue
            startIndex = rawIdx
        }
        codecRecoveryAttemptedForTrackId = null
        audioTransientRetryCount = 0
        softStallNudgeCount = 0
        softPauseInProgress = false
        softStallNudgeTrackId = track.id
        pendingReconnectOnNetworkRestore = false
        bufferingWatchdogJob?.cancel()
        audioRecoveryJob?.cancel()
        nextTrackPrefetchJob?.cancel()
        if (lastRecoveryTrackId != track.id) {
            lastRecoveryTrackId = track.id
            audioRecoveryAttempts = 0
        }
        playTrackJob?.cancel()
        desiredSpeed = audioSavedSpeed

        _progressState.update {
            it.copy(positionMs = 0L, durationMs = track.durationMs)
        }
        _state.update {
            it.copy(
                currentTrack = track,
                queue = normalizedQueue,
                currentIndex = startIndex,
                positionMs = 0L,
                durationMs = track.durationMs,
                playbackSpeed = audioSavedSpeed,
                isPlaying = true,
                isBuffering = true,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
        }

        val action = {
            playTrackJob = scope.launch {
                runCatching { exoPlayer?.pause() }
                runCatching {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, PlaybackService::class.java)
                    )
                }
                val needsSyncResolve = offlineModeFlag ||
                    (!isTrackLocallyAvailable(track) &&
                        !track.streamUrl.startsWith("https://") &&
                        !track.streamUrl.startsWith("http://"))
                val items = if (needsSyncResolve) {
                    withContext(Dispatchers.IO) {
                        normalizedQueue.mapIndexed { idx, qTrack ->
                            buildMediaItem(qTrack, resolveUri = idx == startIndex)
                        }
                    }
                } else {
                    withContext(Dispatchers.Default) {
                        normalizedQueue.map { qTrack ->
                            buildFastMediaItemSync(qTrack)
                        }
                    }
                }
                val isOffline = offlineModeFlag || isTrackLocallyAvailable(track)
                _state.update { it.copy(playingOfflineSource = isOffline) }
                // Always resolve active service/player AFTER IO suspension in case engine was rebuilt
                val svc = playbackService
                val activePlayer = svc?.player ?: exoPlayer ?: return@launch
                applyPlaybackParameters(activePlayer)
                smoothStartVolumeRamp(activePlayer)
                if (svc != null) {
                    svc.prepareAndPlayItems(items, startIndex, 0L, autoPlay = true)
                } else {
                    runCatching {
                        if (activePlayer.playbackState != Player.STATE_IDLE) {
                            activePlayer.stop()
                        }
                        activePlayer.setMediaItems(items, startIndex, 0L)
                        activePlayer.playWhenReady = true
                        activePlayer.prepare()
                        activePlayer.play()
                    }
                }
                scheduleNextQueueItemPrefetch(normalizedQueue, startIndex)
                repository.recordPlay(track)
            }
            Unit
        }

        if (exoPlayer != null) {
            action()
        } else {
            pendingPlayRequest = action
            connect()
        }
        if (shouldNotifySync()) {
            onLocalPlaybackSyncEvent?.invoke(track, 0L, true)
        }
    }

    fun applyRemoteRoomSync(track: Track, positionMs: Long, shouldPlay: Boolean) {
        suppressSyncPushUntilMs = android.os.SystemClock.elapsedRealtime() + 2600L
        val targetPos = positionMs.coerceAtLeast(0L)
        val current = _state.value.currentTrack
        val player = exoPlayer
        if (current != null && current.id == track.id && player != null) {
            val svc = playbackService
            val currentPos = player.currentPosition.coerceAtLeast(0L)
            if (kotlin.math.abs(currentPos - targetPos) > 2500L) {
                if (svc != null && svc.hasReleasedCodecWhilePaused) {
                    svc.updateSavedPausedPosition(_state.value.currentIndex.coerceAtLeast(0), targetPos)
                } else {
                    player.seekTo(targetPos)
                }
                _progressState.update { it.copy(positionMs = targetPos) }
                _state.update { it.copy(positionMs = targetPos) }
            }
            if (shouldPlay && !player.isPlaying) {
                svc?.resumeOrPlay() ?: run {
                    if (player.playbackState == Player.STATE_IDLE) player.prepare()
                    player.play()
                }
            } else if (!shouldPlay && player.isPlaying) {
                volumeRampJob?.cancel()
                player.pause()
            }
            return
        }

        codecRecoveryAttemptedForTrackId = null
        val queue = listOf(track)
        _progressState.update { it.copy(positionMs = targetPos, durationMs = track.durationMs) }
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = 0,
                positionMs = targetPos,
                durationMs = track.durationMs,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
        }

        val action = {
            suppressSyncPushUntilMs = android.os.SystemClock.elapsedRealtime() + 2600L
            scope.launch {
                val p = exoPlayer ?: return@launch
                val svc = playbackService
                runCatching {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, PlaybackService::class.java)
                    )
                }
                val item = withContext(Dispatchers.IO) { buildMediaItem(track, resolveUri = true) }
                val isOffline = withContext(Dispatchers.IO) { isTrackLocallyAvailable(track) } || offlineModeFlag
                _state.update { it.copy(playingOfflineSource = isOffline) }
                applyPlaybackParameters(p)
                p.volume = masterOutputTrim
                if (svc != null) {
                    svc.prepareAndPlayItems(listOf(item), 0, targetPos, autoPlay = shouldPlay)
                } else {
                    runCatching {
                        if (p.playbackState != Player.STATE_IDLE) p.stop()
                        p.setMediaItems(listOf(item), 0, targetPos)
                        p.prepare()
                        if (shouldPlay) p.play() else p.pause()
                    }
                    playbackService?.updateMediaSessionAndNotification()
                }
                repository.recordPlay(track)
            }
            Unit
        }

        if (exoPlayer != null) {
            action()
        } else {
            pendingPlayRequest = action
            connect()
        }
    }

    fun togglePlayPause() {
        val player = activeMediaPlayer() ?: return
        val wasPlaying = (player.isPlaying ||
            (player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED)) &&
            !softPauseInProgress
        if (wasPlaying) {
            volumeRampJob?.cancel()
            val fadeDur = if (softFadeEnabled && player.isPlaying) playPauseFadeMs else 0
            if (fadeDur > 0) {
                softPauseInProgress = true
                _state.update { it.copy(isPlaying = false) }
                volumeRampJob = scope.launch {
                    try {
                        val startVol = player.volume
                        val steps = 4
                        val stepDelay = (fadeDur / steps).toLong().coerceAtLeast(15L)
                        for (i in 1..steps) {
                            player.volume = startVol * (1f - i / steps.toFloat())
                            delay(stepDelay)
                        }
                        runCatching { player.pause() }
                        player.volume = masterOutputTrim
                    } finally {
                        softPauseInProgress = false
                    }
                }
            } else {
                softPauseInProgress = false
                runCatching {
                    player.playWhenReady = false
                    player.pause()
                }
                player.volume = masterOutputTrim
            }
        } else {
            softPauseInProgress = false
            volumeRampJob?.cancel()
            smoothStartVolumeRamp(player)
            playbackService?.resumeOrPlay() ?: run {
                runCatching {
                    if (player.playbackState == Player.STATE_IDLE && _state.value.currentTrack != null) {
                        player.prepare()
                    }
                    player.play()
                }
            }
        }
        if (shouldNotifySync()) {
            _state.value.currentTrack?.let { current ->
                onLocalPlaybackSyncEvent?.invoke(
                    current,
                    player.currentPosition.coerceAtLeast(0L),
                    !wasPlaying
                )
            }
        }
    }

    fun pauseForExternalMedia() {
        val player = activeMediaPlayer() ?: return
        softPauseInProgress = false
        volumeRampJob?.cancel()
        runCatching {
            player.playWhenReady = false
            player.pause()
        }
        player.volume = masterOutputTrim
        _state.update { it.copy(isPlaying = false) }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        val player = activeMediaPlayer() ?: return
        val svc = playbackService
        if (player === exoPlayer && svc != null && svc.hasReleasedCodecWhilePaused) {
            svc.updateSavedPausedPosition(_state.value.currentIndex.coerceAtLeast(0), clamped)
        } else {
            runCatching { player.seekTo(clamped) }
        }
        _progressState.update { it.copy(positionMs = clamped) }
        if (shouldNotifySync()) {
            _state.value.currentTrack?.let { current ->
                onLocalPlaybackSyncEvent?.invoke(current, clamped, player.isPlaying)
            }
        }
    }

    fun seekRelativeSeconds(deltaSec: Int) {
        val cur = _progressState.value.positionMs
        val dur = _progressState.value.durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
        val target = (cur + deltaSec * 1000L).coerceIn(0L, dur)
        seekTo(target)
    }

    fun restoreLastSessionPaused(track: Track, queueTracks: List<Track>, positionMs: Long) {
        if (_state.value.currentTrack != null) return
        val rawQueue = if (queueTracks.any { it.id == track.id }) queueTracks else listOf(track) + queueTracks
        val startIdx = rawQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0).coerceAtMost(MAX_ACTIVE_QUEUE_SIZE - 1)
        val normalizedQueue = rawQueue.take(MAX_ACTIVE_QUEUE_SIZE)
        val safePos = positionMs.coerceIn(0L, track.durationMs.coerceAtLeast(0L))
        _progressState.update { it.copy(positionMs = safePos, durationMs = track.durationMs) }
        _state.update {
            it.copy(
                currentTrack = track,
                queue = normalizedQueue,
                currentIndex = startIdx,
                positionMs = safePos,
                durationMs = track.durationMs,
                isPlaying = false
            )
        }
        val action = {
            scope.launch {
                val svc = playbackService ?: return@launch
                val items = withContext(Dispatchers.IO) {
                    normalizedQueue.mapIndexed { idx, qTrack ->
                        buildMediaItem(qTrack, resolveUri = idx == startIdx)
                    }
                }
                svc.prepareAndPlayItems(items, startIdx, safePos, autoPlay = false)
            }
            Unit
        }
        if (playbackService != null) action() else {
            pendingPlayRequest = action
            connect()
        }
    }

    fun skipNext() {
        val currentState = _state.value
        val baseQueue = currentState.queue.ifEmpty {
            currentState.currentTrack?.let { listOf(it) }.orEmpty()
        }
        val effectiveQueue = if (baseQueue.size <= 1 && fallbackCatalogPool.size > 1) {
            val cur = currentState.currentTrack
            val combined = if (cur != null) {
                val sameType = fallbackCatalogPool.filter { it.id != cur.id && it.genre.equals(cur.genre, ignoreCase = true) }
                val otherType = fallbackCatalogPool.filter { it.id != cur.id && !it.genre.equals(cur.genre, ignoreCase = true) }
                (listOf(cur) + sameType + otherType).distinctBy { it.id }.take(40)
            } else {
                fallbackCatalogPool.take(40)
            }
            combined
        } else {
            baseQueue
        }
        if (effectiveQueue.isEmpty()) {
            currentState.currentTrack?.let { onRequestRelatedAutoQueue?.invoke(it) }
            return
        }
        if (effectiveQueue.size == 1) {
            val cur = currentState.currentTrack
            if (cur != null && onRequestRelatedAutoQueue?.invoke(cur) == true) {
                return
            }
            playTrack(effectiveQueue.first(), effectiveQueue)
            return
        }

        val curIdx = currentState.currentIndex.takeIf { it in effectiveQueue.indices }
            ?: effectiveQueue.indexOfFirst { it.id == currentState.currentTrack?.id }.coerceAtLeast(0)
        val nextIdx = if (currentState.shuffleEnabled && effectiveQueue.size > 1) {
            val candidates = effectiveQueue.indices.filter { it != curIdx }
            candidates.randomOrNull() ?: ((curIdx + 1) % effectiveQueue.size)
        } else {
            (curIdx + 1) % effectiveQueue.size
        }
        val targetTrack = effectiveQueue[nextIdx]

        playTrackJob?.cancel()
        bufferingWatchdogJob?.cancel()

        switchAudioQueueTarget(targetTrack, effectiveQueue, nextIdx)
    }

    fun skipPrevious() {
        val currentState = _state.value
        val baseQueue = currentState.queue.ifEmpty {
            currentState.currentTrack?.let { listOf(it) }.orEmpty()
        }
        val effectiveQueue = if (baseQueue.size <= 1 && fallbackCatalogPool.size > 1) {
            val cur = currentState.currentTrack
            if (cur != null) {
                (listOf(cur) + fallbackCatalogPool.filter { it.id != cur.id }.take(39)).distinctBy { it.id }
            } else {
                fallbackCatalogPool.take(40)
            }
        } else {
            baseQueue
        }
        if (effectiveQueue.isEmpty()) return
        if (effectiveQueue.size == 1) {
            seekTo(0L)
            return
        }

        val curIdx = currentState.currentIndex.takeIf { it in effectiveQueue.indices }
            ?: effectiveQueue.indexOfFirst { it.id == currentState.currentTrack?.id }.coerceAtLeast(0)
        val prevIdx = if (curIdx > 0) curIdx - 1 else effectiveQueue.lastIndex
        val targetTrack = effectiveQueue[prevIdx]

        playTrackJob?.cancel()
        bufferingWatchdogJob?.cancel()

        switchAudioQueueTarget(targetTrack, effectiveQueue, prevIdx)
    }

    private fun switchAudioQueueTarget(
        targetTrack: Track,
        queue: List<Track>,
        targetIdx: Int
    ) {
        codecRecoveryAttemptedForTrackId = null
        softStallNudgeCount = 0
        audioTransientRetryCount = 0
        softPauseInProgress = false
        softStallNudgeTrackId = targetTrack.id
        audioRecoveryJob?.cancel()
        nextTrackPrefetchJob?.cancel()
        if (lastRecoveryTrackId != targetTrack.id) {
            lastRecoveryTrackId = targetTrack.id
            audioRecoveryAttempts = 0
        }
        desiredSpeed = audioSavedSpeed

        // Instant synchronous UI update on the tap so there is zero double-tap ambiguity
        _progressState.update { it.copy(positionMs = 0L, durationMs = targetTrack.durationMs) }
        _state.update {
            it.copy(
                currentTrack = targetTrack,
                queue = queue,
                currentIndex = targetIdx,
                positionMs = 0L,
                durationMs = targetTrack.durationMs,
                playbackSpeed = audioSavedSpeed,
                isPlaying = true,
                isBuffering = true,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
        }

        val action = {
            playTrackJob = scope.launch {
                val liveSvc = playbackService
                val livePlayer = liveSvc?.player ?: exoPlayer ?: return@launch
                val isOffline = offlineModeFlag || isTrackLocallyAvailable(targetTrack)
                _state.update { it.copy(playingOfflineSource = isOffline) }
                applyPlaybackParameters(livePlayer)
                smoothStartVolumeRamp(livePlayer)

                val sameQueueReady = livePlayer.mediaItemCount == queue.size &&
                    queue.indices.all { i -> livePlayer.getMediaItemAt(i).mediaId == queue[i].id }
                val targetUriInQueue = if (sameQueueReady && targetIdx in 0 until livePlayer.mediaItemCount) {
                    livePlayer.getMediaItemAt(targetIdx).localConfiguration?.uri?.toString().orEmpty()
                } else ""
                val isCachedSynthFile = targetUriInQueue.contains("soundloop_stream_cache") ||
                    targetUriInQueue.contains("/offline_audio/fallback_") ||
                    targetUriInQueue.endsWith(".wav", ignoreCase = true)
                val queueUriPlayable = targetUriInQueue.isNotBlank() &&
                    if (offlineModeFlag) {
                        !targetUriInQueue.startsWith("http")
                    } else {
                        !isCachedSynthFile &&
                            (targetUriInQueue.startsWith("https://") ||
                                targetUriInQueue.startsWith("http://") ||
                                isTrackLocallyAvailable(targetTrack))
                    }

                if (sameQueueReady && targetIdx in 0 until livePlayer.mediaItemCount && queueUriPlayable) {
                    if (liveSvc != null) {
                        liveSvc.playQueueIndex(targetIdx, autoPlay = true)
                    } else {
                        runCatching {
                            if (livePlayer.playbackState != Player.STATE_IDLE) {
                                livePlayer.stop()
                            }
                            livePlayer.seekTo(targetIdx, 0L)
                            livePlayer.playWhenReady = true
                            livePlayer.prepare()
                            livePlayer.play()
                        }
                    }
                } else {
                    val needsSyncResolve = offlineModeFlag ||
                        (!isTrackLocallyAvailable(targetTrack) &&
                            !targetTrack.streamUrl.startsWith("https://") &&
                            !targetTrack.streamUrl.startsWith("http://"))
                    val resolvedTargetItem = if (needsSyncResolve) {
                        withContext(Dispatchers.IO) { buildMediaItem(targetTrack, resolveUri = true) }
                    } else {
                        buildFastMediaItemSync(targetTrack)
                    }
                    if (sameQueueReady && targetIdx in 0 until livePlayer.mediaItemCount) {
                        runCatching {
                            if (livePlayer.playbackState != Player.STATE_IDLE) {
                                livePlayer.stop()
                            }
                            livePlayer.replaceMediaItem(targetIdx, resolvedTargetItem)
                            livePlayer.seekTo(targetIdx, 0L)
                            livePlayer.playWhenReady = true
                            livePlayer.prepare()
                            livePlayer.play()
                        }
                        liveSvc?.updateMediaSessionAndNotification()
                    } else {
                        val items = withContext(Dispatchers.Default) {
                            queue.mapIndexed { idx, qTrack ->
                                if (idx == targetIdx) resolvedTargetItem else buildFastMediaItemSync(qTrack)
                            }
                        }
                        if (liveSvc != null) {
                            liveSvc.prepareAndPlayItems(items, targetIdx, 0L, autoPlay = true)
                        } else {
                            runCatching {
                                if (livePlayer.playbackState != Player.STATE_IDLE) livePlayer.stop()
                                livePlayer.setMediaItems(items, targetIdx, 0L)
                                livePlayer.playWhenReady = true
                                livePlayer.prepare()
                                livePlayer.play()
                            }
                        }
                    }
                }
                scheduleNextQueueItemPrefetch(queue, targetIdx)
                repository.recordPlay(targetTrack)
            }
            Unit
        }

        if (exoPlayer != null) {
            action()
        } else {
            pendingPlayRequest = action
            connect()
        }
        if (shouldNotifySync()) {
            onLocalPlaybackSyncEvent?.invoke(targetTrack, 0L, true)
        }
    }

    fun toggleShuffle() {
        val player = exoPlayer ?: return
        val newShuffle = !player.shuffleModeEnabled
        player.shuffleModeEnabled = newShuffle
        _state.update { it.copy(shuffleEnabled = newShuffle) }
    }

    fun cycleRepeatMode() {
        val player = exoPlayer ?: return
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        player.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        setPlaybackSpeedAndPitch(speed, _state.value.pitchSemitones)
    }

    fun setPitchSemitones(semitones: Float) {
        setPlaybackSpeedAndPitch(_state.value.playbackSpeed, semitones)
    }

    fun setPlaybackSpeedAndPitch(speed: Float, pitchSemitones: Float) {
        val clampedSpeed = speed.coerceIn(0.25f, 2.5f)
        val clampedPitch = pitchSemitones.coerceIn(-12f, 12f)
        audioSavedSpeed = clampedSpeed
        desiredSpeed = clampedSpeed
        desiredPitchSemitones = clampedPitch
        activeMediaPlayer()?.let { applyPlaybackParameters(it) }
        _state.update { it.copy(playbackSpeed = clampedSpeed, pitchSemitones = clampedPitch) }
    }

    private fun applyPlaybackParameters(player: ExoPlayer) {
        val effectivePitch = if (!preservePitchEnabled) {
            (desiredSpeed * 2.0.pow((desiredPitchSemitones / 12.0)).toFloat()).coerceIn(0.4f, 2.5f)
        } else {
            2.0.pow((desiredPitchSemitones / 12.0)).toFloat().coerceIn(0.4f, 2.5f)
        }
        val isNatural = kotlin.math.abs(desiredSpeed - 1.0f) < 0.01f &&
            kotlin.math.abs(effectivePitch - 1.0f) < 0.01f
        val targetParams = if (isNatural) {
            PlaybackParameters.DEFAULT
        } else {
            PlaybackParameters(desiredSpeed, effectivePitch)
        }
        if (player.playbackParameters != targetParams) {
            player.playbackParameters = targetParams
        }
    }

    private fun smoothStartVolumeRamp(player: ExoPlayer) {
        if (_state.value.sleepTimerRemainingSec != null) return
        volumeRampJob?.cancel()
        val fadeMs = if (softFadeEnabled) playPauseFadeMs else 0
        if (fadeMs <= 0) {
            player.volume = masterOutputTrim
            return
        }
        volumeRampJob = scope.launch {
            val targetVol = masterOutputTrim
            val startVol = targetVol * 0.25f
            player.volume = startVol
            val steps = 8
            val stepDelay = (fadeMs / steps).toLong().coerceAtLeast(15L)
            for (i in 1..steps) {
                delay(stepDelay)
                if (_state.value.sleepTimerRemainingSec == null) {
                    val t = i / steps.toFloat()
                    val curved = when (crossfadeCurve) {
                        CrossfadeCurve.LINEAR -> t
                        CrossfadeCurve.EQUAL_POWER -> sin((t * PI / 2.0)).toFloat()
                        CrossfadeCurve.SMOOTH_S_CURVE -> t * t * (3f - 2f * t)
                    }
                    player.volume = startVol + ((targetVol - startVol) * curved)
                }
            }
            if (_state.value.sleepTimerRemainingSec == null) {
                player.volume = targetVol
            }
        }
    }

    fun setLoopPointA() {
        val pos = activeMediaPlayer()?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs
        _state.update { current ->
            val currentB = current.abLoopEndMs
            val validB = if (currentB != null && currentB > pos + 500L) currentB else null
            current.copy(abLoopStartMs = pos, abLoopEndMs = validB)
        }
    }

    fun setLoopPointB() {
        val pos = activeMediaPlayer()?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs
        val start = _state.value.abLoopStartMs ?: 0L
        if (pos > start + 500L) {
            _state.update { it.copy(abLoopStartMs = start, abLoopEndMs = pos) }
        }
    }

    fun clearAbLoop() {
        _state.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
    }

    fun updateCurrentTrackLyrics(trackId: String, lyrics: List<LyricLine>) {
        if (lyrics.isEmpty()) return
        _state.update { current ->
            val updatedCurrent = if (current.currentTrack?.id == trackId) {
                current.currentTrack.copy(lyrics = lyrics)
            } else {
                current.currentTrack
            }
            val updatedQueue = current.queue.map { qTrack ->
                if (qTrack.id == trackId) qTrack.copy(lyrics = lyrics) else qTrack
            }
            current.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
    }

    fun addToQueue(track: Track) {
        val currentQueue = _state.value.queue
        if (currentQueue.isEmpty() || _state.value.currentTrack == null) {
            playTrack(track, listOf(track))
            return
        }
        scope.launch {
            val item = buildMediaItem(track, resolveUri = true)
            exoPlayer?.addMediaItem(item)
            _state.update { it.copy(queue = it.queue + track) }
        }
    }

    fun playNextInQueue(track: Track) {
        val player = exoPlayer
        val currentIdx = _state.value.currentIndex
        if (player == null || _state.value.queue.isEmpty() || currentIdx < 0) {
            playTrack(track, listOf(track))
            return
        }
        scope.launch {
            val insertIdx = (currentIdx + 1).coerceAtMost(player.mediaItemCount)
            val item = buildMediaItem(track, resolveUri = true)
            player.addMediaItem(insertIdx, item)
            val mutable = _state.value.queue.toMutableList()
            mutable.add(insertIdx.coerceAtMost(mutable.size), track)
            _state.update { it.copy(queue = mutable) }
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val queue = _state.value.queue
        val target = queue.getOrNull(index) ?: return
        playTrackJob?.cancel()
        audioRecoveryJob?.cancel()
        nextTrackPrefetchJob?.cancel()
        bufferingWatchdogJob?.cancel()
        switchAudioQueueTarget(target, queue, index)
    }

    fun removeFromQueue(index: Int) {
        val player = exoPlayer ?: return
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices || index == _state.value.currentIndex) return
        if (index < player.mediaItemCount) {
            runCatching { player.removeMediaItem(index) }
        }
        val updated = currentQueue.toMutableList().apply { removeAt(index) }
        val newCurrentIdx = if (index < _state.value.currentIndex) {
            _state.value.currentIndex - 1
        } else {
            _state.value.currentIndex
        }
        _state.update { it.copy(queue = updated, currentIndex = newCurrentIdx) }
    }

    fun clearUpcomingQueue() {
        val player = exoPlayer ?: return
        val currentQueue = _state.value.queue
        val curIdx = _state.value.currentIndex
        if (curIdx !in currentQueue.indices || curIdx >= currentQueue.lastIndex) return
        val keepList = currentQueue.subList(0, curIdx + 1).toList()
        val removeCount = player.mediaItemCount - (curIdx + 1)
        if (removeCount > 0) {
            runCatching { player.removeMediaItems(curIdx + 1, player.mediaItemCount) }
        }
        _state.update { it.copy(queue = keepList) }
    }

    fun shuffleUpcomingQueue() {
        val player = exoPlayer ?: return
        val currentQueue = _state.value.queue
        val curIdx = _state.value.currentIndex
        if (curIdx !in currentQueue.indices || curIdx >= currentQueue.lastIndex - 1) return
        val beforeAndCurrent = currentQueue.subList(0, curIdx + 1).toList()
        val upcomingShuffled = currentQueue.subList(curIdx + 1, currentQueue.size).shuffled()
        replaceUpcomingQueue(beforeAndCurrent, upcomingShuffled)
    }

    fun reverseUpcomingQueue() {
        val currentQueue = _state.value.queue
        val curIdx = _state.value.currentIndex
        if (curIdx !in currentQueue.indices || curIdx >= currentQueue.lastIndex - 1) return
        val beforeAndCurrent = currentQueue.subList(0, curIdx + 1).toList()
        val reversed = currentQueue.subList(curIdx + 1, currentQueue.size).reversed()
        replaceUpcomingQueue(beforeAndCurrent, reversed)
    }

    fun deduplicateUpcomingQueue(): Int {
        val currentQueue = _state.value.queue
        val curIdx = _state.value.currentIndex
        if (curIdx !in currentQueue.indices || curIdx >= currentQueue.lastIndex) return 0
        val beforeAndCurrent = currentQueue.subList(0, curIdx + 1).toList()
        val seenIds = beforeAndCurrent.map { it.id }.toMutableSet()
        val upcomingUnique = currentQueue.subList(curIdx + 1, currentQueue.size).filter { seenIds.add(it.id) }
        val removed = (currentQueue.size - curIdx - 1) - upcomingUnique.size
        if (removed > 0) {
            replaceUpcomingQueue(beforeAndCurrent, upcomingUnique)
        }
        return removed
    }

    private fun replaceUpcomingQueue(beforeAndCurrent: List<Track>, newUpcoming: List<Track>) {
        val player = exoPlayer ?: return
        val curIdx = beforeAndCurrent.lastIndex
        val reordered = beforeAndCurrent + newUpcoming
        scope.launch {
            val newItems = withContext(Dispatchers.IO) {
                newUpcoming.map { buildMediaItem(it, resolveUri = false) }
            }
            if (curIdx + 1 < player.mediaItemCount) {
                runCatching {
                    player.removeMediaItems(curIdx + 1, player.mediaItemCount)
                    player.addMediaItems(newItems)
                }
            }
            _state.update { it.copy(queue = reordered) }
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _progressState.update { it.copy(sleepTimerRemainingSec = null) }
            _state.update { it.copy(sleepTimerRemainingSec = null, sleepAtEndOfTrack = false, stopAfterSongsRemaining = null) }
            return
        }
        val totalSec = minutes * 60L
        _progressState.update { it.copy(sleepTimerRemainingSec = totalSec) }
        _state.update { it.copy(sleepTimerRemainingSec = null, sleepAtEndOfTrack = false, stopAfterSongsRemaining = null) }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _progressState.update { it.copy(sleepTimerRemainingSec = remaining) }
                if (fadeOutOnSleepEnabled && remaining in 1L..8L) {
                    exoPlayer?.volume = (remaining / 8f).coerceIn(0.05f, 1f) * masterOutputTrim
                }
            }
            if (isActive) {
                exoPlayer?.pause()
                exoPlayer?.volume = masterOutputTrim
                _progressState.update { it.copy(sleepTimerRemainingSec = null) }
                _state.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun setSleepAtEndOfTrack(enabled: Boolean) {
        sleepTimerJob?.cancel()
        _progressState.update { it.copy(sleepTimerRemainingSec = null) }
        _state.update {
            it.copy(
                sleepAtEndOfTrack = enabled,
                sleepTimerRemainingSec = null,
                stopAfterSongsRemaining = null
            )
        }
    }

    fun setStopAfterSongsCount(count: Int?) {
        sleepTimerJob?.cancel()
        _progressState.update { it.copy(sleepTimerRemainingSec = null) }
        _state.update {
            it.copy(
                sleepAtEndOfTrack = false,
                sleepTimerRemainingSec = null,
                stopAfterSongsRemaining = count?.coerceAtLeast(1)
            )
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        exoPlayer?.volume = masterOutputTrim
        _progressState.update { it.copy(sleepTimerRemainingSec = null) }
        _state.update { it.copy(sleepTimerRemainingSec = null, sleepAtEndOfTrack = false, stopAfterSongsRemaining = null) }
    }

    fun syncTrackMetadata(updatedTracks: List<Track>) {
        if (updatedTracks.size > 1) {
            fallbackCatalogPool = updatedTracks.take(MAX_ACTIVE_QUEUE_SIZE)
        }
        val map = updatedTracks.associateBy { it.id }
        _state.update { current ->
            val updatedCurrent = current.currentTrack?.let { map[it.id] ?: it }
            val updatedQueue = current.queue.map { map[it.id] ?: it }
            current.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
    }

    private fun isValidHttpUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return false
        return trimmed.toHttpUrlOrNull() != null
    }

    private fun buildFastMediaItemSync(track: Track): MediaItem {
        val initialStreamUrl = if (track.streamUrl.contains("aac.saavncdn.com")) {
            when (preferredQuality) {
                AudioQuality.STANDARD_128 -> track.streamUrl.replace("_320.mp4", "_160.mp4")
                AudioQuality.HIGH_320, AudioQuality.LOSSLESS_FLAC -> track.streamUrl.replace("_160.mp4", "_320.mp4")
            }
        } else {
            track.streamUrl
        }.trim()
        val uri: Uri = when {
            !track.contentUri.isNullOrBlank() -> Uri.parse(track.contentUri)
            !track.localFilePath.isNullOrBlank() && File(track.localFilePath).exists() ->
                Uri.fromFile(File(track.localFilePath))
            !offlineModeFlag && isValidHttpUrl(initialStreamUrl) -> Uri.parse(initialStreamUrl)
            !offlineModeFlag && initialStreamUrl.startsWith("yt_stream://") -> Uri.parse(initialStreamUrl)
            else -> Uri.fromFile(
                File(context.cacheDir, "offline_audio/fallback_${track.id.hashCode().toUInt()}.wav")
            )
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun scheduleNextQueueItemPrefetch(queue: List<Track>, activeIdx: Int) {
        if (offlineModeFlag || !hasInternetConnection() || queue.size <= 1) return
        val nextIdx = (activeIdx + 1) % queue.size
        val nextTrack = queue.getOrNull(nextIdx) ?: return
        if (isTrackLocallyAvailable(nextTrack)) return
        nextTrackPrefetchJob?.cancel()
        nextTrackPrefetchJob = scope.launch {
            delay(350L)
            val resolvedItem = withContext(Dispatchers.IO) {
                buildMediaItem(nextTrack, resolveUri = true)
            }
            val p = playbackService?.player ?: exoPlayer ?: return@launch
            if (nextIdx < p.mediaItemCount &&
                p.getMediaItemAt(nextIdx).mediaId == nextTrack.id &&
                p.getMediaItemAt(nextIdx).localConfiguration?.uri != resolvedItem.localConfiguration?.uri
            ) {
                runCatching { p.replaceMediaItem(nextIdx, resolvedItem) }
            }
        }
    }

    private suspend fun buildMediaItem(track: Track, resolveUri: Boolean): MediaItem {
        val initialStreamUrl = if (track.streamUrl.contains("aac.saavncdn.com")) {
            when (preferredQuality) {
                AudioQuality.STANDARD_128 -> track.streamUrl.replace("_320.mp4", "_160.mp4")
                AudioQuality.HIGH_320, AudioQuality.LOSSLESS_FLAC -> track.streamUrl.replace("_160.mp4", "_320.mp4")
            }
        } else {
            track.streamUrl
        }
        val resolvedStreamUrl = if (
            resolveUri &&
            !offlineModeFlag &&
            !isTrackLocallyAvailable(track)
        ) {
            if (initialStreamUrl.startsWith("yt_stream://") || !isValidHttpUrl(initialStreamUrl)) {
                val refreshedTrack = repository.refreshPlayableTrack(track, OnlineMusicApi.DEFAULT_API_PROVIDERS)
                if (refreshedTrack != null && isValidHttpUrl(refreshedTrack.streamUrl)) {
                    _state.update { state ->
                        val updatedCur = if (state.currentTrack?.id == track.id) refreshedTrack else state.currentTrack
                        val updatedQueue = state.queue.map { if (it.id == track.id) refreshedTrack else it }
                        state.copy(currentTrack = updatedCur, queue = updatedQueue)
                    }
                    refreshedTrack.streamUrl.trim()
                } else {
                    val altTracks = repository.searchOnlineMusic("${track.title} ${track.artist}".trim()).getOrDefault(emptyList())
                        .ifEmpty { repository.searchOnlineMusic(track.title).getOrDefault(emptyList()) }
                    val matchedAlt = altTracks.firstOrNull { alt ->
                        isValidHttpUrl(alt.streamUrl) && repository.isMatchingTrack(alt, track)
                    }
                    matchedAlt?.streamUrl?.trim() ?: initialStreamUrl.trim()
                }
            } else {
                initialStreamUrl.trim()
            }
        } else {
            initialStreamUrl.trim()
        }
        val uri: Uri = when {
            !track.contentUri.isNullOrBlank() -> Uri.parse(track.contentUri)
            !track.localFilePath.isNullOrBlank() && File(track.localFilePath).exists() ->
                Uri.fromFile(File(track.localFilePath))
            !offlineModeFlag && isValidHttpUrl(resolvedStreamUrl) -> Uri.parse(resolvedStreamUrl)
            !offlineModeFlag && resolvedStreamUrl.startsWith("yt_stream://") -> Uri.parse(resolvedStreamUrl)
            resolveUri -> Uri.fromFile(repository.resolvePlayableFallbackFile(track))
            else -> Uri.fromFile(
                File(context.cacheDir, "offline_audio/fallback_${track.id.hashCode().toUInt()}.wav")
            )
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun attachPlayerListener(player: ExoPlayer) {
        playerListener?.let { player.removeListener(it) }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    consecutiveAudioErrorSkips = 0
                    audioTransientRetryCount = 0
                    audioRecoveryAttempts = 0
                    bufferingWatchdogJob?.cancel()
                    softStallNudgeCount = 0
                    pendingReconnectOnNetworkRestore = false
                    startPositionTicker()
                } else {
                    positionTickerJob?.cancel()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = player.duration.takeIf { it > 0 } ?: _state.value.currentTrack?.durationMs ?: 0L
                _progressState.update { it.copy(durationMs = duration) }
                _state.update { it.copy(isBuffering = buffering, durationMs = duration) }

                if (buffering && player.playWhenReady) {
                    startBufferingStallWatchdog(player)
                } else {
                    bufferingWatchdogJob?.cancel()
                }

                if (playbackState == Player.STATE_ENDED) {
                    if (activeAutoPlayRelated && _state.value.repeatMode == RepeatMode.OFF) {
                        _state.value.currentTrack?.let { finished -> onRequestRelatedAutoQueue?.invoke(finished) }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val stopSongsLeft = _state.value.stopAfterSongsRemaining
                if (_state.value.sleepAtEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    player.pause()
                    _state.update { it.copy(sleepAtEndOfTrack = false) }
                } else if (stopSongsLeft != null && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    val remaining = stopSongsLeft - 1
                    if (remaining <= 0) {
                        player.pause()
                        _state.update { it.copy(stopAfterSongsRemaining = null) }
                    } else {
                        _state.update { it.copy(stopAfterSongsRemaining = remaining) }
                    }
                } else if (crossfadeSeconds > 0 || softFadeEnabled) {
                    smoothStartVolumeRamp(player)
                }

                val idx = player.currentMediaItemIndex
                val queue = _state.value.queue
                val track = queue.getOrNull(idx)
                if (track != null) {
                    val dur = player.duration.takeIf { d -> d > 0 } ?: track.durationMs
                    val isOffline = isTrackLocallyAvailable(track) || offlineModeFlag
                    _progressState.update { it.copy(positionMs = 0L, durationMs = dur) }
                    _state.update {
                        it.copy(
                            currentTrack = track,
                            currentIndex = idx,
                            positionMs = 0L,
                            durationMs = dur,
                            playingOfflineSource = isOffline,
                            abLoopStartMs = null,
                            abLoopEndMs = null
                        )
                    }
                    scope.launch {
                        repository.recordPlay(track)
                    }
                    if (!offlineModeFlag && hasInternetConnection() && queue.size > 1) {
                        val nextIdx = (idx + 1) % queue.size
                        val nextTrack = queue.getOrNull(nextIdx)
                        if (nextTrack != null && !isTrackLocallyAvailable(nextTrack)) {
                            nextTrackPrefetchJob?.cancel()
                            nextTrackPrefetchJob = scope.launch {
                                val resolvedItem = withContext(Dispatchers.IO) {
                                    buildMediaItem(nextTrack, resolveUri = true)
                                }
                                val p = playbackService?.player ?: exoPlayer ?: return@launch
                                if (nextIdx < p.mediaItemCount &&
                                    p.getMediaItemAt(nextIdx).mediaId == nextTrack.id &&
                                    p.getMediaItemAt(nextIdx).localConfiguration?.uri != resolvedItem.localConfiguration?.uri
                                ) {
                                    runCatching { p.replaceMediaItem(nextIdx, resolvedItem) }
                                }
                            }
                        }
                    }
                    if (shouldNotifySync() &&
                        (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
                    ) {
                        onLocalPlaybackSyncEvent?.invoke(track, 0L, true)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                bufferingWatchdogJob?.cancel()
                val current = _state.value.currentTrack ?: return
                val idx = player.currentMediaItemIndex.coerceIn(0, (player.mediaItemCount - 1).coerceAtLeast(0))
                val savedPositionMs = maxOf(
                    player.currentPosition.coerceAtLeast(0L),
                    _progressState.value.positionMs.coerceAtLeast(0L)
                )
                val httpErrCode = generateSequence(error as Throwable?) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()
                    ?.responseCode
                val isHttpForbiddenOrBlocked = httpErrCode in setOf(401, 403, 404, 410, 429, 451)
                val isTransientNet = isTransientNetworkException(error)

                if (!offlineModeFlag && !hasInternetConnection() && !_state.value.playingOfflineSource) {
                    pendingReconnectOnNetworkRestore = true
                    _state.update { it.copy(isPlaying = false, isBuffering = true) }
                    return
                }

                // First absorb 4G/5G/Wi-Fi transient drops in-place at savedPositionMs (up to 3x) before mutating stream or skipping
                if (isTransientNet && audioTransientRetryCount < 3 && player.mediaItemCount > 0 && !_state.value.playingOfflineSource) {
                    audioTransientRetryCount++
                    val retryAttempt = audioTransientRetryCount
                    _state.update { it.copy(isBuffering = true) }
                    audioRecoveryJob?.cancel()
                    audioRecoveryJob = scope.launch {
                        delay(450L * retryAttempt)
                        if (!isActive || _state.value.currentTrack?.id != current.id) return@launch
                        if (!offlineModeFlag && !hasInternetConnection()) {
                            pendingReconnectOnNetworkRestore = true
                            return@launch
                        }
                        playbackService?.recoverStreamAt(savedPositionMs) ?: runCatching {
                            if (player.playbackState != Player.STATE_IDLE) player.stop()
                            player.seekTo(idx, savedPositionMs)
                            player.playWhenReady = true
                            player.prepare()
                            player.play()
                        }
                    }
                    return
                }
                audioTransientRetryCount = 0

                val hasCodecCause = generateSequence(error as Throwable?) { it.cause }
                    .any { it is IllegalStateException || it is android.media.MediaCodec.CodecException }
                val isDecoderError = hasCodecCause ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED

                if (isDecoderError && codecRecoveryAttemptedForTrackId != current.id && player.mediaItemCount > 0) {
                    codecRecoveryAttemptedForTrackId = current.id
                    runCatching {
                        player.stop()
                        player.seekTo(idx, savedPositionMs)
                        player.playWhenReady = true
                        player.prepare()
                        player.play()
                    }
                    return
                }

                // Multi-tier Audio Stream Recovery (up to 3 attempts, always preflight-verified against 403/404):
                if (lastRecoveryTrackId != current.id) {
                    lastRecoveryTrackId = current.id
                    audioRecoveryAttempts = 0
                }
                if (audioRecoveryAttempts >= 3 || player.mediaItemCount == 0) {
                    if (!offlineModeFlag && hasInternetConnection() &&
                        consecutiveAudioErrorSkips < 3 &&
                        (_state.value.queue.size > 1 || fallbackCatalogPool.size > 1)
                    ) {
                        consecutiveAudioErrorSkips++
                        skipNext()
                    } else {
                        _state.update { it.copy(isPlaying = false, isBuffering = false) }
                    }
                    return
                }
                audioRecoveryAttempts++
                val attempt = audioRecoveryAttempts
                val failedUrl = runCatching { player.getMediaItemAt(idx).localConfiguration?.uri?.toString() }.getOrNull()
                    ?: current.streamUrl

                audioRecoveryJob?.cancel()
                audioRecoveryJob = scope.launch {
                    var verifiedUrl: String? = null
                    if (attempt == 1 && failedUrl.contains("aac.saavncdn.com") && failedUrl.contains("_320.mp4")) {
                        val candidate160 = failedUrl.replace("_320.mp4", "_160.mp4")
                        if (repository.isAudioUrlPlayable(candidate160)) {
                            verifiedUrl = candidate160
                        }
                    }

                    if (verifiedUrl == null && !offlineModeFlag && hasInternetConnection()) {
                        val providerScope = OnlineMusicApi.DEFAULT_API_PROVIDERS
                        val refreshed = repository.refreshPlayableTrack(current, providerScope)
                        if (refreshed != null && refreshed.streamUrl != failedUrl) {
                            verifiedUrl = refreshed.streamUrl
                            _state.update { state ->
                                val updatedCur = if (state.currentTrack?.id == current.id) refreshed else state.currentTrack
                                val updatedQueue = state.queue.map { if (it.id == current.id) refreshed else it }
                                state.copy(currentTrack = updatedCur, queue = updatedQueue)
                            }
                        } else {
                            val artistQuery = "${current.title} ${current.artist}".trim()
                            val altTracks = if (attempt <= 2) {
                                repository.searchOnlineMusic(artistQuery).getOrDefault(emptyList())
                                    .ifEmpty { repository.searchOnlineMusic(current.title).getOrDefault(emptyList()) }
                            } else {
                                repository.searchOnlineMusic(current.title).getOrDefault(emptyList())
                            }
                            for (alt in altTracks) {
                                if (alt.streamUrl.startsWith("http") &&
                                    alt.streamUrl != failedUrl &&
                                    alt.streamUrl != current.streamUrl &&
                                    repository.isMatchingTrack(alt, current) &&
                                    repository.isAudioUrlPlayable(alt.streamUrl)
                                ) {
                                    verifiedUrl = alt.streamUrl
                                    break
                                }
                            }
                        }
                    }

                    if (!isActive || _state.value.currentTrack?.id != current.id) {
                        return@launch
                    }
                    val activePlayer = playbackService?.player ?: exoPlayer ?: return@launch
                    if (verifiedUrl != null && idx < activePlayer.mediaItemCount) {
                        val metadata = MediaMetadata.Builder()
                            .setTitle(current.title)
                            .setArtist(current.artist)
                            .setAlbumTitle(current.album)
                            .build()
                        val replacementItem = MediaItem.Builder()
                            .setMediaId(current.id)
                            .setUri(Uri.parse(verifiedUrl))
                            .setMediaMetadata(metadata)
                            .build()
                        runCatching {
                            activePlayer.stop()
                            activePlayer.replaceMediaItem(idx, replacementItem)
                            activePlayer.seekTo(idx, savedPositionMs)
                            activePlayer.playWhenReady = true
                            activePlayer.prepare()
                            activePlayer.play()
                        }
                        _state.update { it.copy(playingOfflineSource = false, isBuffering = true) }
                    } else if (!offlineModeFlag && hasInternetConnection() &&
                        consecutiveAudioErrorSkips < 3 &&
                        (_state.value.queue.size > 1 || fallbackCatalogPool.size > 1)
                    ) {
                        // Stream blocked on remote host -> fail over to next song smoothly without showing error banners
                        consecutiveAudioErrorSkips++
                        skipNext()
                    } else {
                        _state.update { it.copy(isPlaying = false, isBuffering = false) }
                    }
                }
            }
        }
        playerListener = listener
        player.addListener(listener)
    }

    private fun syncFromPlayer(player: ExoPlayer) {
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.takeIf { d -> d > 0 } ?: _state.value.durationMs
        _progressState.update { it.copy(positionMs = pos, durationMs = dur) }
        _state.update {
            it.copy(
                isPlaying = player.isPlaying,
                shuffleEnabled = player.shuffleModeEnabled,
                playbackSpeed = player.playbackParameters.speed,
                positionMs = pos,
                durationMs = dur
            )
        }
        if (player.isPlaying) startPositionTicker()
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val player = activeMediaPlayer()
                if (player != null) {
                    val dur = player.duration.takeIf { d -> d > 0 } ?: _progressState.value.durationMs
                    var pos = player.currentPosition.coerceAtLeast(0L)
                    val loopA = _state.value.abLoopStartMs
                    val loopB = _state.value.abLoopEndMs
                    if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                        player.seekTo(loopA)
                        pos = loopA
                    }
                    _progressState.update {
                        if (it.positionMs == pos && it.durationMs == dur) it
                        else it.copy(positionMs = pos, durationMs = dur)
                    }
                    val curId = _state.value.currentTrack?.id
                    if (!curId.isNullOrBlank() && pos % 5000L < 120L) {
                        onSaveSessionPosition?.invoke(curId, pos)
                    }
                }
                delay(80L)
            }
        }
    }

    private fun isTrackLocallyAvailable(track: Track): Boolean {
        if (!track.contentUri.isNullOrBlank()) return true
        return !track.localFilePath.isNullOrBlank() && File(track.localFilePath).exists()
    }

    private fun isMeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun hasInternetConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        if (activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true) {
            return true
        }
        return cm.allNetworks.any { net ->
            cm.getNetworkCapabilities(net)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }
    }
}
