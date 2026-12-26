package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioDeviceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata as Media3Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import android.net.Uri
import android.net.wifi.WifiManager
import androidx.media3.datasource.ResolvingDataSource
import com.example.data.remote.OnlineMusicApi
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import com.example.MainActivity
import com.example.R
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.remote.FastCachedDns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Background media playback foreground service backed by ExoPlayer and native Android MediaSession.
 * Uses audio-only renderers (zero video MediaCodec allocations), adaptive smoothness buffer control,
 * and deterministic MediaCodec release on track switches, stops, completion, and idle pauses.
 */
class PlaybackService : Service() {

    inner class PlaybackBinder : Binder() {
        fun getService(): PlaybackService = this@PlaybackService
    }

    private val binder = PlaybackBinder()
    private val serviceScope = CoroutineScope(
        SupervisorJob() +
            Dispatchers.Main.immediate +
            kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
    )

    private val onlineMusicApi by lazy { OnlineMusicApi() }

    lateinit var player: ExoPlayer
        private set

    var onPlayerRecreated: ((ExoPlayer) -> Unit)? = null
    var onExternalSkipNext: (() -> Unit)? = null
    var onExternalSkipPrevious: (() -> Unit)? = null
    var onExternalTogglePlayPause: (() -> Boolean)? = null
    var onExternalSetPlaying: ((Boolean) -> Boolean)? = null

    private var mediaSession: MediaSession? = null
    private var isForegroundStarted = false
    private var idleCodecReleaseJob: Job? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ipcExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "SoundLoopServiceIpc").apply { isDaemon = true }
    }
    private var cachedContentIntent: PendingIntent? = null
    private var cachedPrevIntent: PendingIntent? = null
    private var cachedPlayPauseIntent: PendingIntent? = null
    private var cachedNextIntent: PendingIntent? = null

    @Volatile
    private var wifiLockDesiredActive: Boolean = false
    private var pendingMediaSessionUpdate: Boolean = false
    private val mediaSessionUpdateRunnable = Runnable {
        pendingMediaSessionUpdate = false
        applyMediaSessionAndNotificationNow()
    }

    private val stereoProcessor = StereoBalanceAudioProcessor()
    private var sharedMediaSourceFactory: DefaultMediaSourceFactory? = null
    private var sharedBandwidthMeter: DefaultBandwidthMeter? = null
    @Volatile
    private var wifiLock: WifiManager.WifiLock? = null
    private val mediaCookieStore = ConcurrentHashMap<String, List<Cookie>>()
    private val zeroDropLoadErrorPolicy = object : DefaultLoadErrorHandlingPolicy(12) {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            val httpErr = generateSequence(loadErrorInfo.exception as Throwable?) { it.cause }
                .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                .firstOrNull()
            if (httpErr != null) {
                if (httpErr.responseCode in setOf(401, 403, 404, 410, 451)) {
                    return C.TIME_UNSET
                }
                if (httpErr.responseCode == 416 && loadErrorInfo.errorCount > 1) {
                    return C.TIME_UNSET
                }
            }
            val step = (loadErrorInfo.errorCount - 1).coerceIn(0, 4)
            return minOf(250L * (1L shl step), 4_000L)
        }

        override fun getMinimumLoadableRetryCount(dataType: Int): Int = 12
    }
    private val mediaOkHttpClient: OkHttpClient by lazy {
        val mediaDispatcher = Dispatcher().apply {
            maxRequests = 96
            maxRequestsPerHost = 24
        }
        OkHttpClient.Builder()
            .dispatcher(mediaDispatcher)
            .connectionPool(ConnectionPool(32, 8, TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .dns(FastCachedDns)
            .eventListenerFactory(FastCachedDns.eventListenerFactory)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(22, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .cookieJar(object : CookieJar {
                override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                    if (cookies.isNotEmpty()) {
                        mediaCookieStore[url.host] = cookies
                    }
                }

                override fun loadForRequest(url: HttpUrl): List<Cookie> {
                    val host = url.host
                    val exact = mediaCookieStore[host]
                    if (!exact.isNullOrEmpty()) return exact
                    val parentDomain = host.split(".").takeLast(2).joinToString(".")
                    return mediaCookieStore.entries
                        .firstOrNull { it.key == parentDomain || it.key.endsWith(".$parentDomain") }
                        ?.value ?: emptyList()
                }
            })
            .addInterceptor { chain ->
                val orig = chain.request()
                val host = orig.url.host.lowercase()
                val reqBuilder = orig.newBuilder()
                val existingUa = orig.header("User-Agent")
                val ua = when {
                    host.contains("wikimedia.org") || host.contains("wikipedia.org") ->
                        "SoundLoop-Android/2.0 (https://soundloop.app)"
                    existingUa != null && !existingUa.contains("ExoPlayer", ignoreCase = true) && !existingUa.contains("SoundLoop", ignoreCase = true) ->
                        existingUa
                    host.contains("dailymotion.com") || host.contains("dmcdn.net") ->
                        DESKTOP_CHROME_UA
                    else ->
                        MOBILE_CHROME_UA
                }
                reqBuilder.header("User-Agent", ua)
                if (orig.header("Accept") == null) {
                    reqBuilder.header("Accept", "*/*")
                }
                if ((host.contains("dailymotion.com") || host.contains("dmcdn.net")) && orig.header("Referer") == null) {
                    reqBuilder.header("Referer", "https://www.dailymotion.com/")
                } else if ((host.contains("odysee.com") || host.contains("odycdn.com")) && orig.header("Referer") == null) {
                    reqBuilder.header("Referer", "https://odysee.com/")
                }
                chain.proceed(reqBuilder.build())
            }
            .build()
    }
    private var activeSmoothnessMode: PlaybackSmoothnessMode = PlaybackSmoothnessMode.ULTRA_SMOOTH
    private var activeSkipSilence: Boolean = false
    private var activeGaplessPlayback: Boolean = true
    private var activePauseOnHeadsetUnplug: Boolean = true
    private var activePauseOnAudioFocusLoss: Boolean = true
    private var activeReplayThresholdMs: Long = 4000L
    private var activeOutputPrecision: AudioOutputPrecision = AudioOutputPrecision.FLOAT_32
    private var activePreferUsbDac: Boolean = true
    private var preferredAudioDeviceInfo: AudioDeviceInfo? = null
    private var servicePlayerListener: Player.Listener? = null

    var hasReleasedCodecWhilePaused: Boolean = false
        private set
    private var savedResumeIndex: Int = 0
    private var savedResumePositionMs: Long = 0L

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initCachedPendingIntents()
        player = buildExoPlayer(activeSmoothnessMode, activeSkipSilence)
        attachServicePlayerListener(player)

        mediaSession = MediaSession(this, "SoundLoopMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (onExternalSetPlaying?.invoke(true) != true) {
                        resumeOrPlay()
                    }
                }

                override fun onPause() {
                    if (onExternalSetPlaying?.invoke(false) != true) {
                        player.pause()
                    }
                }

                override fun onSkipToNext() {
                    onExternalSkipNext?.invoke() ?: skipToNext()
                }

                override fun onSkipToPrevious() {
                    onExternalSkipPrevious?.invoke() ?: skipToPrevious()
                }

                override fun onSeekTo(pos: Long) {
                    seekToPosition(pos)
                }

                override fun onStop() {
                    stopAndReleaseCodec()
                    stopForegroundNotification()
                }
            })
            isActive = true
        }
    }

    private val isEmulatorRuntime: Boolean by lazy {
        val hw = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val device = Build.DEVICE.lowercase()
        hw.contains("ranchu") ||
            hw.contains("goldfish") ||
            hw.contains("cuttlefish") ||
            product.startsWith("sdk_gphone") ||
            product.contains("emulator") ||
            product.contains("vsoc") ||
            device.startsWith("emu") ||
            device.startsWith("vsoc") ||
            fingerprint.startsWith("generic") ||
            model.contains("emulator") ||
            model.contains("android sdk built for")
    }

    @OptIn(UnstableApi::class)
    private fun buildExoPlayer(
        smoothnessMode: PlaybackSmoothnessMode,
        skipSilence: Boolean
    ): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpDataSourceFactory = OkHttpDataSource.Factory(mediaOkHttpClient)
            .setUserAgent(MOBILE_CHROME_UA)
            .setDefaultRequestProperties(mapOf("Accept" to "*/*"))

        // Dedicated audio-only RenderersFactory routed through StereoBalanceAudioProcessor.
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildCameraMotionRenderers(
                context: Context,
                extensionRendererMode: Int,
                out: ArrayList<Renderer>
            ) {
                // Intentionally empty: not needed for audio playback.
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                val floatRequested = activeOutputPrecision != AudioOutputPrecision.PCM_16
                return DefaultAudioSink.Builder(context)
                    .setAudioTrackBufferSizeProvider(VideoPlayerFactory.createStableAudioTrackBufferSizeProvider())
                    .setEnableFloatOutput((enableFloatOutput || floatRequested) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    .setEnableAudioTrackPlaybackParams(false)
                    .setAudioProcessors(arrayOf(stereoProcessor))
                    .build()
            }
        }
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)

        val startBufMs = smoothnessMode.bufferForPlaybackMs.coerceIn(350, 850)
        val rebufMs = smoothnessMode.bufferAfterRebufferMs.coerceIn(850, 1_800)
        val minBufMs = smoothnessMode.minBufferMs.coerceAtLeast(18_000)
        val maxBufMs = smoothnessMode.maxBufferMs.coerceAtLeast(75_000)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                minBufMs,
                maxBufMs,
                startBufMs,
                rebufMs
            )
            .setBackBuffer(45_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val bandwidthMeter = sharedBandwidthMeter ?: DefaultBandwidthMeter.Builder(this)
            .setInitialBitrateEstimate(if (isEmulatorRuntime) 4_000_000L else 8_000_000L)
            .setResetOnNetworkTypeChange(true)
            .build()
            .also { sharedBandwidthMeter = it }

        httpDataSourceFactory.setTransferListener(bandwidthMeter)

        val baseDataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)
        val resolvingDataSourceFactory = ResolvingDataSource.Factory(baseDataSourceFactory) { dataSpec ->
            val uri = dataSpec.uri
            val raw = uri.toString().trim()
            val scheme = uri.scheme?.lowercase().orEmpty()
            when {
                scheme == "yt_stream" || raw.startsWith("yt_stream://") -> {
                    val vidId = raw.removePrefix("yt_stream://").trim().take(11)
                    val resolvedUrl = if (vidId.length == 11) {
                        runBlocking {
                            withTimeoutOrNull(5_500L) {
                                onlineMusicApi.resolveYoutubeAudioStreamUrl(vidId)?.first?.trim()
                            }
                        }
                    } else null
                    if (!resolvedUrl.isNullOrBlank() && resolvedUrl.toHttpUrlOrNull() != null) {
                        dataSpec.withUri(Uri.parse(resolvedUrl))
                    } else {
                        throw IOException("YouTube audio stream unavailable for $vidId")
                    }
                }
                scheme == "http" || scheme == "https" -> {
                    if (raw.toHttpUrlOrNull() == null) {
                        throw IOException("Malformed stream URL rejected before HTTP request")
                    }
                    dataSpec
                }
                scheme in setOf("file", "content", "asset", "android.resource", "data") -> dataSpec
                else -> throw IOException("Unsupported stream scheme: $scheme")
            }
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(resolvingDataSourceFactory)
            .setLoadErrorHandlingPolicy(zeroDropLoadErrorPolicy)
        sharedMediaSourceFactory = mediaSourceFactory

        return ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setBandwidthMeter(bandwidthMeter)
            .setAudioAttributes(audioAttributes, activePauseOnAudioFocusLoss)
            .setHandleAudioBecomingNoisy(activePauseOnHeadsetUnplug)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setReleaseTimeoutMs(2000L)
            .setDetachSurfaceTimeoutMs(2000L)
            .build().apply {
                skipSilenceEnabled = skipSilence
                pauseAtEndOfMediaItems = !activeGaplessPlayback
                setSeekParameters(SeekParameters.DEFAULT)
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .setAudioOffloadPreferences(
                        TrackSelectionParameters.AudioOffloadPreferences.Builder()
                            .setAudioOffloadMode(
                                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                            )
                            .build()
                    )
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && activePreferUsbDac && preferredAudioDeviceInfo != null) {
                    runCatching { setPreferredAudioDevice(preferredAudioDeviceInfo) }
                }
                VideoPlayerFactory.attachAudioSinkRecoveryListener(this, tag = "SoundLoopAudio")
            }
    }

    private fun attachServicePlayerListener(targetPlayer: ExoPlayer) {
        servicePlayerListener?.let { old -> targetPlayer.removeListener(old) }
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioEffectsController.attachToAudioSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val activeStreaming = isPlaying || targetPlayer.playWhenReady
                updateWifiLockState(activeStreaming)
                if (activeStreaming) {
                    idleCodecReleaseJob?.cancel()
                    if (isPlaying) hasReleasedCodecWhilePaused = false
                } else if (targetPlayer.playbackState != Player.STATE_IDLE && targetPlayer.playbackState != Player.STATE_ENDED) {
                    scheduleIdleCodecRelease()
                }
                updateMediaSessionAndNotification()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                updateWifiLockState(playWhenReady || targetPlayer.isPlaying)
                if (playWhenReady) {
                    idleCodecReleaseJob?.cancel()
                } else if (!targetPlayer.isPlaying && targetPlayer.playbackState != Player.STATE_IDLE && targetPlayer.playbackState != Player.STATE_ENDED) {
                    scheduleIdleCodecRelease()
                }
                updateMediaSessionAndNotification()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateMediaSessionAndNotification()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !targetPlayer.playWhenReady) {
                    scheduleIdleCodecRelease()
                }
                updateMediaSessionAndNotification()
            }
        }
        servicePlayerListener = listener
        targetPlayer.addListener(listener)
    }

    @OptIn(UnstableApi::class)
    fun configureAudioEngine(
        smoothnessMode: PlaybackSmoothnessMode,
        skipSilence: Boolean,
        gaplessPlayback: Boolean = activeGaplessPlayback,
        pauseOnHeadsetUnplug: Boolean = activePauseOnHeadsetUnplug,
        pauseOnAudioFocusLoss: Boolean = activePauseOnAudioFocusLoss,
        channelBalance: Float = stereoProcessor.channelBalance,
        monoDownmix: Boolean = stereoProcessor.monoDownmix,
        spatial8dEnabled: Boolean = stereoProcessor.spatial8dEnabled,
        neuralHarmonicEnhancer: Boolean = stereoProcessor.neuralHarmonicEnhancer,
        solfeggio432Hz: Boolean = stereoProcessor.solfeggio432Hz,
        replayThresholdSec: Int = (activeReplayThresholdMs / 1000L).toInt(),
        outputPrecision: AudioOutputPrecision = activeOutputPrecision,
        preferUsbDac: Boolean = activePreferUsbDac,
        preferredUsbDevice: AudioDeviceInfo? = preferredAudioDeviceInfo
    ) {
        activeSkipSilence = skipSilence
        activeGaplessPlayback = gaplessPlayback
        activeReplayThresholdMs = replayThresholdSec.coerceIn(2, 10) * 1000L
        stereoProcessor.channelBalance = channelBalance.coerceIn(-1f, 1f)
        stereoProcessor.monoDownmix = monoDownmix
        stereoProcessor.spatial8dEnabled = spatial8dEnabled
        stereoProcessor.neuralHarmonicEnhancer = neuralHarmonicEnhancer
        stereoProcessor.solfeggio432Hz = solfeggio432Hz

        if (activePreferUsbDac != preferUsbDac || preferredAudioDeviceInfo !== preferredUsbDevice) {
            activePreferUsbDac = preferUsbDac
            preferredAudioDeviceInfo = preferredUsbDevice
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching {
                    player.setPreferredAudioDevice(if (preferUsbDac) preferredUsbDevice else null)
                }
            }
        }

        if (player.skipSilenceEnabled != skipSilence) {
            player.skipSilenceEnabled = skipSilence
        }
        if (player.pauseAtEndOfMediaItems != !gaplessPlayback) {
            player.pauseAtEndOfMediaItems = !gaplessPlayback
        }
        if (activePauseOnHeadsetUnplug != pauseOnHeadsetUnplug) {
            activePauseOnHeadsetUnplug = pauseOnHeadsetUnplug
            runCatching { player.setHandleAudioBecomingNoisy(pauseOnHeadsetUnplug) }
        }
        if (activePauseOnAudioFocusLoss != pauseOnAudioFocusLoss) {
            activePauseOnAudioFocusLoss = pauseOnAudioFocusLoss
            val attrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
            runCatching { player.setAudioAttributes(attrs, pauseOnAudioFocusLoss) }
        }
        if (smoothnessMode == activeSmoothnessMode && outputPrecision == activeOutputPrecision) return
        activeSmoothnessMode = smoothnessMode
        activeOutputPrecision = outputPrecision

        // Rebuild ExoPlayer with new LoadControl buffer durations while preserving queue, buffering intent & position cleanly
        val oldPlayer = player
        val items = (0 until oldPlayer.mediaItemCount).map { oldPlayer.getMediaItemAt(it) }
        val idx = oldPlayer.currentMediaItemIndex.coerceAtLeast(0)
        val pos = if (hasReleasedCodecWhilePaused) savedResumePositionMs else oldPlayer.currentPosition.coerceAtLeast(0L)
        val shouldKeepPlaying = oldPlayer.isPlaying || (oldPlayer.playWhenReady && oldPlayer.playbackState != Player.STATE_ENDED)
        val shuffle = oldPlayer.shuffleModeEnabled
        val repeat = oldPlayer.repeatMode
        val params = oldPlayer.playbackParameters
        val vol = oldPlayer.volume

        servicePlayerListener?.let { oldPlayer.removeListener(it) }
        oldPlayer.stop()
        oldPlayer.release()

        val newPlayer = buildExoPlayer(smoothnessMode, skipSilence).apply {
            shuffleModeEnabled = shuffle
            repeatMode = repeat
            playbackParameters = params
            volume = vol
        }
        player = newPlayer
        attachServicePlayerListener(newPlayer)

        if (items.isNotEmpty()) {
            val safeIdx = idx.coerceIn(0, items.lastIndex)
            newPlayer.setMediaItems(items, safeIdx, pos)
            if (shouldKeepPlaying) {
                hasReleasedCodecWhilePaused = false
                newPlayer.prepare()
                newPlayer.playWhenReady = true
                newPlayer.play()
            } else {
                savedResumeIndex = safeIdx
                savedResumePositionMs = pos
                hasReleasedCodecWhilePaused = true
            }
        }
        onPlayerRecreated?.invoke(newPlayer)
    }

    private fun scheduleIdleCodecRelease() {
        idleCodecReleaseJob?.cancel()
        idleCodecReleaseJob = serviceScope.launch {
            delay(25_000L)
            if (!player.playWhenReady && !player.isPlaying && player.playbackState != Player.STATE_IDLE && player.mediaItemCount > 0) {
                savedResumeIndex = player.currentMediaItemIndex.coerceAtLeast(0)
                savedResumePositionMs = player.currentPosition.coerceAtLeast(0L)
                hasReleasedCodecWhilePaused = true
                player.stop()
            }
        }
    }

    fun prepareAndPlayItems(
        items: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true
    ) {
        if (items.isEmpty()) return
        idleCodecReleaseJob?.cancel()
        hasReleasedCodecWhilePaused = false
        val safeStartIdx = startIndex.coerceIn(0, items.lastIndex)
        val safeStartPos = startPositionMs.coerceAtLeast(0L)
        savedResumeIndex = safeStartIdx
        savedResumePositionMs = safeStartPos
        runCatching {
            player.setMediaItems(items, safeStartIdx, safeStartPos)
            player.playWhenReady = autoPlay
            player.prepare()
            if (autoPlay) {
                player.play()
            } else {
                player.pause()
            }
        }
        updateMediaSessionAndNotification()
    }

    fun playQueueIndex(targetIdx: Int, autoPlay: Boolean = true) {
        idleCodecReleaseJob?.cancel()
        val count = player.mediaItemCount
        if (count <= 0 || targetIdx !in 0 until count) return
        hasReleasedCodecWhilePaused = false
        savedResumeIndex = targetIdx
        savedResumePositionMs = 0L
        runCatching {
            if (player.playbackState != Player.STATE_IDLE) {
                player.stop()
            }
            player.seekTo(targetIdx, 0L)
            player.playWhenReady = autoPlay
            player.prepare()
            if (autoPlay) player.play() else player.pause()
        }
        updateMediaSessionAndNotification()
    }

    fun resumeOrPlay() {
        idleCodecReleaseJob?.cancel()
        if (player.mediaItemCount == 0) return
        runCatching {
            if (hasReleasedCodecWhilePaused || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                val targetIdx = if (player.playbackState == Player.STATE_ENDED) {
                    player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                } else {
                    savedResumeIndex.coerceIn(0, player.mediaItemCount - 1)
                }
                val targetPos = if (player.playbackState == Player.STATE_ENDED) 0L else savedResumePositionMs.coerceAtLeast(0L)
                hasReleasedCodecWhilePaused = false
                player.seekTo(targetIdx, targetPos)
                player.playWhenReady = true
                player.prepare()
                player.play()
            } else {
                player.playWhenReady = true
                player.play()
            }
        }
    }

    fun skipToNext() {
        idleCodecReleaseJob?.cancel()
        val count = player.mediaItemCount
        if (count <= 0) return
        val curIdx = player.currentMediaItemIndex.takeIf { it in 0 until count } ?: 0
        val targetIdx = if (player.shuffleModeEnabled && player.hasNextMediaItem() && player.nextMediaItemIndex in 0 until count) {
            player.nextMediaItemIndex
        } else {
            (curIdx + 1) % count
        }
        runCatching {
            hasReleasedCodecWhilePaused = false
            if (player.playbackState != Player.STATE_IDLE) {
                player.stop()
            }
            player.seekTo(targetIdx, 0L)
            player.playWhenReady = true
            player.prepare()
            player.play()
        }
    }

    fun skipToPrevious() {
        idleCodecReleaseJob?.cancel()
        val count = player.mediaItemCount
        if (count <= 0) return
        if (count == 1) {
            seekToPosition(0L)
            if (hasReleasedCodecWhilePaused || player.playbackState == Player.STATE_IDLE) {
                resumeOrPlay()
            }
            return
        }
        val curIdx = player.currentMediaItemIndex.takeIf { it in 0 until count } ?: 0
        val prevIdx = if (player.shuffleModeEnabled && player.hasPreviousMediaItem() && player.previousMediaItemIndex in 0 until count) {
            player.previousMediaItemIndex
        } else {
            if (curIdx > 0) curIdx - 1 else count - 1
        }
        runCatching {
            hasReleasedCodecWhilePaused = false
            if (player.playbackState != Player.STATE_IDLE) {
                player.stop()
            }
            player.seekTo(prevIdx, 0L)
            player.playWhenReady = true
            player.prepare()
            player.play()
        }
    }

    fun seekToPosition(posMs: Long) {
        val clamped = posMs.coerceAtLeast(0L)
        savedResumePositionMs = clamped
        if (!hasReleasedCodecWhilePaused && player.playbackState != Player.STATE_IDLE) {
            runCatching { player.seekTo(clamped) }
        }
    }

    fun updateSavedPausedPosition(index: Int, positionMs: Long) {
        savedResumeIndex = index.coerceAtLeast(0)
        savedResumePositionMs = positionMs.coerceAtLeast(0L)
    }

    fun stopAndReleaseCodec() {
        idleCodecReleaseJob?.cancel()
        updateWifiLockState(false)
        savedResumeIndex = player.currentMediaItemIndex.coerceAtLeast(0)
        savedResumePositionMs = player.currentPosition.coerceAtLeast(0L)
        hasReleasedCodecWhilePaused = player.mediaItemCount > 0
        runCatching { player.stop() }
    }

    fun recoverStreamAt(positionMs: Long) {
        idleCodecReleaseJob?.cancel()
        if (player.mediaItemCount == 0) return
        val targetIdx = player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
        val safePos = positionMs.coerceAtLeast(0L)
        hasReleasedCodecWhilePaused = false
        savedResumeIndex = targetIdx
        savedResumePositionMs = safePos
        updateWifiLockState(true)
        runCatching {
            if (player.playbackState != Player.STATE_IDLE) {
                player.stop()
            }
            player.seekTo(targetIdx, safePos)
            player.playWhenReady = true
            player.prepare()
            player.play()
        }
        updateMediaSessionAndNotification()
    }

    private fun updateWifiLockState(active: Boolean) {
        if (wifiLockDesiredActive == active) return
        wifiLockDesiredActive = active
        val appCtx = applicationContext
        runCatching {
            ipcExecutor.execute {
                runCatching {
                    if (wifiLockDesiredActive) {
                        val lock = wifiLock ?: run {
                            val wm = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                                ?: return@runCatching
                            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                            } else {
                                @Suppress("DEPRECATION")
                                WifiManager.WIFI_MODE_FULL_HIGH_PERF
                            }
                            wm.createWifiLock(mode, "SoundLoop:HdMediaStream").apply {
                                setReferenceCounted(false)
                            }.also { wifiLock = it }
                        }
                        if (!lock.isHeld) {
                            lock.acquire()
                        }
                    } else {
                        wifiLock?.let { lock ->
                            if (lock.isHeld) lock.release()
                        }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ensureForegroundNotification()
            stopAndReleaseCodec()
            stopForegroundNotification()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureForegroundNotification()
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                if (onExternalTogglePlayPause?.invoke() != true) {
                    val active = player.isPlaying || (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING)
                    if (active) runCatching { player.pause() } else resumeOrPlay()
                }
            }
            ACTION_NEXT -> onExternalSkipNext?.invoke() ?: skipToNext()
            ACTION_PREV -> onExternalSkipPrevious?.invoke() ?: skipToPrevious()
        }
        return START_NOT_STICKY
    }

    private fun initCachedPendingIntents() {
        cachedContentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        cachedPrevIntent = serviceActionPendingIntent(ACTION_PREV, 1)
        cachedPlayPauseIntent = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 2)
        cachedNextIntent = serviceActionPendingIntent(ACTION_NEXT, 3)
    }

    private fun ensureForegroundNotification() {
        if (isForegroundStarted) return
        val currentItem = player.currentMediaItem
        val title = currentItem?.mediaMetadata?.title?.toString() ?: "SoundLoop"
        val artist = currentItem?.mediaMetadata?.artist?.toString() ?: "Hi-Res Audio"
        val notification = buildNotification(title, artist, player.isPlaying)
        runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            isForegroundStarted = true
        }
    }

    fun updateMediaSessionAndNotification() {
        if (pendingMediaSessionUpdate) return
        pendingMediaSessionUpdate = true
        mainHandler.post(mediaSessionUpdateRunnable)
    }

    private fun applyMediaSessionAndNotificationNow() {
        val currentItem = player.currentMediaItem
        val title = currentItem?.mediaMetadata?.title?.toString() ?: "SoundLoop"
        val artist = currentItem?.mediaMetadata?.artist?.toString() ?: "SoundLoop Pro"
        val duration = player.duration.takeIf { it > 0 } ?: 0L
        val position = if (hasReleasedCodecWhilePaused) {
            savedResumePositionMs
        } else {
            player.currentPosition.coerceAtLeast(0L)
        }
        val isPlayingNow = player.isPlaying
        val speedNow = player.playbackParameters.speed

        val session = mediaSession
        if (session != null) {
            val pbState = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP
                )
                .setState(
                    if (isPlayingNow) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    position,
                    speedNow
                )
                .build()
            val metadata = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
                .build()
            runCatching {
                ipcExecutor.execute {
                    runCatching {
                        session.setPlaybackState(pbState)
                        session.setMetadata(metadata)
                    }
                }
            }
        }

        if (currentItem != null && (isPlayingNow || isForegroundStarted)) {
            if (!isForegroundStarted) {
                val notification = buildNotification(title, artist, isPlayingNow)
                runCatching {
                    val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    }
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                    isForegroundStarted = true
                }
            } else {
                val appCtx = applicationContext
                runCatching {
                    ipcExecutor.execute {
                        runCatching {
                            val notification = buildNotification(title, artist, isPlayingNow)
                            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            nm.notify(NOTIFICATION_ID, notification)
                        }
                    }
                }
            }
        }
    }

    private fun stopForegroundNotification() {
        if (isForegroundStarted) {
            runCatching {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            }
            isForegroundStarted = false
        }
    }

    private fun buildNotification(title: String, artist: String, isPlaying: Boolean): Notification {
        val contentIntent = cachedContentIntent ?: PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ).also { cachedContentIntent = it }

        val prevIntent = cachedPrevIntent ?: serviceActionPendingIntent(ACTION_PREV, 1).also { cachedPrevIntent = it }
        val playPauseIntent = cachedPlayPauseIntent ?: serviceActionPendingIntent(ACTION_PLAY_PAUSE, 2).also { cachedPlayPauseIntent = it }
        val nextIntent = cachedNextIntent ?: serviceActionPendingIntent(ACTION_NEXT, 3).also { cachedNextIntent = it }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return builder
            .setContentTitle(title)
            .setContentText(artist)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(contentIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (isPlaying) "Pause" else "Play",
                    playPauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .setStyle(mediaStyle)
            .build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SoundLoop Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls for SoundLoop"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopAndReleaseCodec()
            stopSelf()
        }
    }

    override fun onDestroy() {
        idleCodecReleaseJob?.cancel()
        mainHandler.removeCallbacks(mediaSessionUpdateRunnable)
        pendingMediaSessionUpdate = false
        updateWifiLockState(false)
        ipcExecutor.execute {
            runCatching {
                wifiLock?.let { if (it.isHeld) it.release() }
                wifiLock = null
            }
        }
        ipcExecutor.shutdown()
        serviceScope.cancel()
        AudioEffectsController.release()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        servicePlayerListener?.let { player.removeListener(it) }
        player.release()
        super.onDestroy()
    }

    companion object {
        private const val MOBILE_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val DESKTOP_CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val CHANNEL_ID = "soundloop_playback_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_PLAY_PAUSE = "com.example.soundloop.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.soundloop.ACTION_NEXT"
        const val ACTION_PREV = "com.example.soundloop.ACTION_PREV"
        const val ACTION_STOP = "com.example.soundloop.ACTION_STOP"
    }
}
