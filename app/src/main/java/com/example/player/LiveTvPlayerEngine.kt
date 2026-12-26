package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import com.example.data.model.LiveTvChannel
import com.example.data.model.TvAspectMode
import com.example.data.model.TvBufferMode
import com.example.data.model.TvQualityOption
import com.example.data.model.TvTrackOption
import com.example.data.remote.FastCachedDns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LiveTvPlayerState(
    val channel: LiveTvChannel? = null,
    val activeStreamIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val availableQualities: List<TvQualityOption> = listOf(
        TvQualityOption.AUTO,
        TvQualityOption.DATA_SAVER_360P,
        TvQualityOption.AUDIO_ONLY
    ),
    val selectedQuality: TvQualityOption = TvQualityOption.AUTO,
    val availableAudioTracks: List<TvTrackOption> = emptyList(),
    val availableSubtitleTracks: List<TvTrackOption> = emptyList(),
    val subtitlesEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val aspectMode: TvAspectMode = TvAspectMode.FIT,
    val bufferMode: TvBufferMode = TvBufferMode.ULTRA_SMOOTH,
    val softwareDecoderFallback: Boolean = false,
    val keepScreenOn: Boolean = true,
    val isRetryingMirror: Boolean = false
)

@OptIn(UnstableApi::class)
class LiveTvPlayerEngine(private val context: Context) {

    private val okHttpClient = OkHttpClient.Builder()
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 48
                maxRequestsPerHost = 12
            }
        )
        .connectionPool(ConnectionPool(16, 4, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .dns(FastCachedDns)
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val _state = MutableStateFlow(LiveTvPlayerState())
    val state: StateFlow<LiveTvPlayerState> = _state.asStateFlow()

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private var trackSelector: DefaultTrackSelector? = null
    private var decoderRetryAttempted = false
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stallWatchdogJob: Job? = null

    private fun startStallWatchdog() {
        stallWatchdogJob?.cancel()
        stallWatchdogJob = engineScope.launch {
            delay(6_000L)
            val cur = _state.value
            val ch = cur.channel ?: return@launch
            if (cur.isBuffering && cur.errorMessage == null) {
                if (cur.activeStreamIndex + 1 < ch.streams.size) {
                    val nextIdx = cur.activeStreamIndex + 1
                    _state.update {
                        it.copy(isRetryingMirror = true, activeStreamIndex = nextIdx)
                    }
                    playChannelStream(ch, nextIdx, cur.bufferMode, cur.softwareDecoderFallback)
                } else if (!decoderRetryAttempted && !cur.softwareDecoderFallback) {
                    decoderRetryAttempted = true
                    _state.update { it.copy(softwareDecoderFallback = true, isRetryingMirror = true) }
                    rebuildPlayer(cur.bufferMode, forceDecoderFallback = true)
                    playChannelStream(ch, 0, cur.bufferMode, true)
                }
            }
        }
    }

    private fun cancelStallWatchdog() {
        stallWatchdogJob?.cancel()
        stallWatchdogJob = null
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update {
                        it.copy(isBuffering = true, errorMessage = null)
                    }
                    startStallWatchdog()
                }
                Player.STATE_READY -> {
                    cancelStallWatchdog()
                    decoderRetryAttempted = false
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isRetryingMirror = false,
                            errorMessage = null
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    cancelStallWatchdog()
                    _state.update {
                        it.copy(isBuffering = false, isPlaying = false)
                    }
                }
                Player.STATE_IDLE -> {
                    cancelStallWatchdog()
                    _state.update {
                        it.copy(isBuffering = false)
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _state.update {
                    it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
                }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateAvailableTracks(tracks)
        }

        override fun onPlayerError(error: PlaybackException) {
            val cur = _state.value
            val ch = cur.channel
            if (ch != null && cur.activeStreamIndex + 1 < ch.streams.size) {
                val nextIdx = cur.activeStreamIndex + 1
                _state.update {
                    it.copy(
                        isRetryingMirror = true,
                        isBuffering = true,
                        errorMessage = null,
                        activeStreamIndex = nextIdx
                    )
                }
                playChannelStream(ch, nextIdx, cur.bufferMode, cur.softwareDecoderFallback)
                return
            }

            if (ch != null && !decoderRetryAttempted && !cur.softwareDecoderFallback) {
                decoderRetryAttempted = true
                _state.update {
                    it.copy(
                        softwareDecoderFallback = true,
                        isBuffering = true,
                        isRetryingMirror = true,
                        errorMessage = null
                    )
                }
                rebuildPlayer(cur.bufferMode, forceDecoderFallback = true)
                playChannelStream(ch, 0, cur.bufferMode, true)
                return
            }

            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    isRetryingMirror = false,
                    errorMessage = friendlyErrorMessage(error)
                )
            }
        }
    }

    private fun ensurePlayer(
        bufferMode: TvBufferMode = _state.value.bufferMode,
        forceDecoderFallback: Boolean = _state.value.softwareDecoderFallback
    ): ExoPlayer {
        val existing = _playerFlow.value
        if (existing != null) return existing
        return rebuildPlayer(bufferMode, forceDecoderFallback)
    }

    private fun rebuildPlayer(
        bufferMode: TvBufferMode,
        forceDecoderFallback: Boolean
    ): ExoPlayer {
        releasePlayerOnly()

        val selector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowVideoNonSeamlessAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .setExceedVideoConstraintsIfNecessary(false)
                .build()
        }
        trackSelector = selector

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                ctx: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): androidx.media3.exoplayer.audio.AudioSink =
                androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(ctx)
                    .setAudioTrackBufferSizeProvider(VideoPlayerFactory.createStableAudioTrackBufferSizeProvider())
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            setEnableDecoderFallback(true)
            if (forceDecoderFallback) {
                setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                    val all = androidx.media3.exoplayer.mediacodec.MediaCodecSelector.DEFAULT
                        .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                    all.sortedByDescending { info ->
                        val n = info.name.lowercase(Locale.US)
                        n.contains("c2.android") || n.contains("omx.google")
                    }
                }
            }
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferMode.minBufferMs.coerceAtLeast(10_000),
                bufferMode.maxBufferMs.coerceAtLeast(45_000),
                bufferMode.bufferForPlaybackMs.coerceAtLeast(450),
                bufferMode.bufferForPlaybackAfterRebufferMs.coerceAtLeast(1_100)
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(selector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.volume = if (_state.value.isMuted) 0f else 1f
        player.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
        player.addListener(listener)
        VideoPlayerFactory.attachAudioSinkRecoveryListener(player, tag = "SoundLoopTv")
        _playerFlow.value = player
        return player
    }

    fun playChannel(channel: LiveTvChannel) {
        decoderRetryAttempted = false
        _state.update {
            it.copy(
                channel = channel,
                activeStreamIndex = 0,
                isBuffering = true,
                errorMessage = null,
                isRetryingMirror = false,
                videoWidth = 0,
                videoHeight = 0,
                selectedQuality = if (it.selectedQuality.isAudioOnly) it.selectedQuality else TvQualityOption.AUTO,
                availableQualities = listOf(
                    TvQualityOption.AUTO,
                    TvQualityOption.DATA_SAVER_360P,
                    TvQualityOption.AUDIO_ONLY
                ),
                availableAudioTracks = emptyList(),
                availableSubtitleTracks = emptyList()
            )
        }
        playChannelStream(channel, 0, _state.value.bufferMode, _state.value.softwareDecoderFallback)
    }

    private fun playChannelStream(
        channel: LiveTvChannel,
        streamIndex: Int,
        bufferMode: TvBufferMode,
        decoderFallback: Boolean
    ) {
        val stream = channel.streams.getOrNull(streamIndex) ?: return
        val cleanStreamUrl = stream.url.trim()
        if (cleanStreamUrl.toHttpUrlOrNull() == null) {
            switchNextMirror()
            return
        }
        val player = ensurePlayer(bufferMode, decoderFallback)
        val headers = buildMap<String, String> {
            stream.referrer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
            stream.userAgent?.takeIf { it.isNotBlank() }?.let { put("User-Agent", it) }
        }
        val userAgent = stream.userAgent?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(userAgent)
            .apply {
                if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
            }

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(cleanStreamUrl))
            .setMediaId(channel.id)
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(3_000L)
                    .setMinPlaybackSpeed(0.97f)
                    .setMaxPlaybackSpeed(1.03f)
                    .build()
            )
        if (stream.isHls) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val mediaItem = mediaItemBuilder.build()

        val errorPolicy = DefaultLoadErrorHandlingPolicy(4)
        val mediaSource = if (stream.isHls) {
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .setLoadErrorHandlingPolicy(errorPolicy)
                .createMediaSource(mediaItem)
        } else {
            DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(errorPolicy)
                .createMediaSource(mediaItem)
        }

        player.stop()
        player.setMediaSource(mediaSource)
        applyQualitySelection(_state.value.selectedQuality)
        player.prepare()
        player.playWhenReady = true
        startStallWatchdog()
    }

    fun retryCurrentChannel() {
        val ch = _state.value.channel ?: return
        playChannel(ch)
    }

    fun switchNextMirror() {
        val cur = _state.value
        val ch = cur.channel ?: return
        if (ch.streams.size <= 1) {
            retryCurrentChannel()
            return
        }
        val nextIdx = (cur.activeStreamIndex + 1) % ch.streams.size
        _state.update {
            it.copy(
                activeStreamIndex = nextIdx,
                isBuffering = true,
                isRetryingMirror = true,
                errorMessage = null
            )
        }
        playChannelStream(ch, nextIdx, cur.bufferMode, cur.softwareDecoderFallback)
    }

    fun togglePlayPause() {
        val player = _playerFlow.value ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun pause() {
        _playerFlow.value?.pause()
    }

    fun resume() {
        val player = _playerFlow.value ?: return
        if (_state.value.channel != null && _state.value.errorMessage == null) {
            player.play()
        }
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        _playerFlow.value?.volume = if (next) 0f else 1f
        _state.update { it.copy(isMuted = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playerFlow.value?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setAspectMode(mode: TvAspectMode) {
        _state.update { it.copy(aspectMode = mode) }
    }

    fun cycleAspectMode() {
        val entries = TvAspectMode.entries
        val next = entries[(entries.indexOf(_state.value.aspectMode) + 1) % entries.size]
        _state.update { it.copy(aspectMode = next) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _state.update { it.copy(keepScreenOn = enabled) }
    }

    fun setBufferMode(mode: TvBufferMode) {
        if (_state.value.bufferMode == mode) return
        _state.update { it.copy(bufferMode = mode) }
        val ch = _state.value.channel ?: return
        rebuildPlayer(mode, _state.value.softwareDecoderFallback)
        playChannelStream(ch, _state.value.activeStreamIndex, mode, _state.value.softwareDecoderFallback)
    }

    fun setSoftwareDecoderFallback(enabled: Boolean) {
        if (_state.value.softwareDecoderFallback == enabled) return
        _state.update { it.copy(softwareDecoderFallback = enabled) }
        val ch = _state.value.channel ?: return
        decoderRetryAttempted = true
        rebuildPlayer(_state.value.bufferMode, enabled)
        playChannelStream(ch, _state.value.activeStreamIndex, _state.value.bufferMode, enabled)
    }

    fun selectQuality(option: TvQualityOption) {
        _state.update { it.copy(selectedQuality = option) }
        applyQualitySelection(option)
    }

    private fun applyQualitySelection(option: TvQualityOption) {
        val selector = trackSelector ?: return
        val builder = selector.buildUponParameters()
        when {
            option.isAudioOnly -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            }
            option.isAuto -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .clearVideoSizeConstraints()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            }
            option.maxHeight > 0 -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .setMaxVideoSize(Int.MAX_VALUE, option.maxHeight)
            }
        }
        selector.setParameters(builder)
    }

    fun selectAudioTrack(option: TvTrackOption) {
        val player = _playerFlow.value ?: return
        val selector = trackSelector ?: return
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        selector.setParameters(
            selector.buildUponParameters()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .addOverride(override)
        )
    }

    fun selectSubtitleTrack(option: TvTrackOption?) {
        val player = _playerFlow.value ?: return
        val selector = trackSelector ?: return
        val builder = selector.buildUponParameters()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            _state.update { it.copy(subtitlesEnabled = false) }
        } else {
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .addOverride(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            _state.update { it.copy(subtitlesEnabled = true) }
        }
        selector.setParameters(builder)
    }

    private fun updateAvailableTracks(tracks: Tracks) {
        val heights = sortedSetOf<Int>(compareByDescending { it })
        val audioOpts = mutableListOf<TvTrackOption>()
        val subOpts = mutableListOf<TvTrackOption>()

        tracks.groups.forEachIndexed { gIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        if (fmt.height > 0 && group.isTrackSupported(tIdx)) {
                            heights.add(fmt.height)
                        }
                    }
                }
                C.TRACK_TYPE_AUDIO -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.takeIf { it != "und" }
                        val label = fmt.label?.takeIf { it.isNotBlank() }
                            ?: lang?.let { Locale.forLanguageTag(it).displayLanguage }?.takeIf { it.isNotBlank() }
                            ?: "Audio ${audioOpts.size + 1}"
                        audioOpts.add(
                            TvTrackOption(
                                id = "aud_${gIdx}_$tIdx",
                                label = label,
                                language = lang,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = group.isTrackSelected(tIdx)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.takeIf { it != "und" }
                        val label = fmt.label?.takeIf { it.isNotBlank() }
                            ?: lang?.let { Locale.forLanguageTag(it).displayLanguage }?.takeIf { it.isNotBlank() }
                            ?: "CC ${subOpts.size + 1}"
                        subOpts.add(
                            TvTrackOption(
                                id = "sub_${gIdx}_$tIdx",
                                label = label,
                                language = lang,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = group.isTrackSelected(tIdx)
                            )
                        )
                    }
                }
            }
        }

        val qualities = buildList {
            add(TvQualityOption.AUTO)
            heights.forEach { h ->
                val tag = when {
                    h >= 2160 -> "${h}p (4K UHD)"
                    h >= 1440 -> "${h}p (2K QHD)"
                    h >= 1080 -> "${h}p (Full HD)"
                    h >= 720 -> "${h}p (HD)"
                    h >= 480 -> "${h}p (SD)"
                    else -> "${h}p"
                }
                add(TvQualityOption(id = "h_$h", label = tag, maxHeight = h))
            }
            if (heights.none { it <= 360 }) {
                add(TvQualityOption.DATA_SAVER_360P)
            }
            add(TvQualityOption.AUDIO_ONLY)
        }

        _state.update {
            it.copy(
                availableQualities = qualities,
                availableAudioTracks = audioOpts,
                availableSubtitleTracks = subOpts,
                subtitlesEnabled = subOpts.any { sub -> sub.isSelected }
            )
        }
    }

    private fun friendlyErrorMessage(error: PlaybackException): String {
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "Channel server unreachable right now. Try another stream."
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                "Channel stream is temporarily offline or geo-blocked."
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED ->
                "Decoder issue detected. Try switching quality or retry."
            else -> "Unable to play this live stream right now."
        }
    }

    fun releasePlayerOnly() {
        cancelStallWatchdog()
        _playerFlow.value?.let { player ->
            runCatching {
                player.removeListener(listener)
                player.stop()
                player.release()
            }
        }
        _playerFlow.value = null
        trackSelector = null
    }

    fun release() {
        releasePlayerOnly()
        engineScope.cancel()
        _state.value = LiveTvPlayerState()
    }
}
