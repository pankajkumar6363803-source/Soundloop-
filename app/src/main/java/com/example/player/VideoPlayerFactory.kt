package com.example.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import com.example.data.remote.ResolvedVideoStream
import com.example.data.remote.WorldVideosApi
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/**
 * Shared ultra-fast Media3 ExoPlayer factory & MediaSource builder for Worldwide HD Videos
 * and In-Player Official Music Videos. Ensures OkHttpDataSource always attaches matching
 * User-Agent/Referer/Origin headers, uses HlsMediaSource for extensionless YouTube HLS
 * manifests, merges adaptive 1080p H.264 + AAC streams with period-offset alignment,
 * prevents AudioSink UnexpectedDiscontinuityException with generous PCM buffers, and
 * supports software decoder fallback on older/budget devices.
 */
@OptIn(UnstableApi::class)
object VideoPlayerFactory {

    /**
     * Jitter-proof AudioTrack buffer sizing shared across video, music, and Live TV engines
     * so HLS segment boundaries, adaptive track switches, and device CPU spikes never trigger
     * AudioSink$UnexpectedDiscontinuityException or audio underrun glitches.
     */
    fun createStableAudioTrackBufferSizeProvider(): DefaultAudioTrackBufferSizeProvider =
        DefaultAudioTrackBufferSizeProvider.Builder()
            .setMinPcmBufferDurationUs(400_000)
            .setMaxPcmBufferDurationUs(1_500_000)
            .setPcmBufferMultiplicationFactor(4)
            .build()

    /**
     * Attaches a non-fatal AnalyticsListener that intercepts AudioSink discontinuities
     * (e.g., UnexpectedDiscontinuityException) and triggers [onRepeatedDiscontinuity]
     * only if the stream emits 3+ discontinuities within 6 seconds so playback self-heals
     * cleanly by switching to a single-clock muxed/HLS mirror.
     */
    fun attachAudioSinkRecoveryListener(
        player: ExoPlayer,
        tag: String = "SoundLoopVideo",
        onRepeatedDiscontinuity: (() -> Unit)? = null
    ): AnalyticsListener {
        val listener = object : AnalyticsListener {
            private var windowStartMs = 0L
            private var discontinuityCount = 0

            override fun onAudioSinkError(
                eventTime: AnalyticsListener.EventTime,
                audioSinkError: Exception
            ) {
                val now = System.currentTimeMillis()
                val isDiscontinuity = audioSinkError is AudioSink.UnexpectedDiscontinuityException
                Log.w(tag, "Handled non-fatal audio sink issue: ${audioSinkError.javaClass.simpleName}: ${audioSinkError.message}")
                if (!isDiscontinuity) return
                if (now - windowStartMs > 6_000L) {
                    windowStartMs = now
                    discontinuityCount = 1
                } else {
                    discontinuityCount++
                }
                if (discontinuityCount >= 3) {
                    discontinuityCount = 0
                    windowStartMs = now
                    onRepeatedDiscontinuity?.invoke()
                }
            }
        }
        player.addAnalyticsListener(listener)
        return listener
    }

    fun createTrackSelector(context: Context): DefaultTrackSelector =
        DefaultTrackSelector(context.applicationContext).apply {
            parameters = buildUponParameters()
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowVideoNonSeamlessAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .setAudioOffloadPreferences(
                    androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(
                            androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                        )
                        .build()
                )
                .build()
        }

    fun createVideoPlayer(
        context: Context,
        trackSelector: DefaultTrackSelector,
        forceSoftwareDecoder: Boolean = false
    ): ExoPlayer {
        val appCtx = context.applicationContext
        val bufferSizeProvider = createStableAudioTrackBufferSizeProvider()
        val renderersFactory = object : DefaultRenderersFactory(appCtx) {
            override fun buildAudioSink(
                ctx: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(ctx)
                .setAudioTrackBufferSizeProvider(bufferSizeProvider)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(false)
                .build()
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            setEnableDecoderFallback(true)
            if (forceSoftwareDecoder) {
                setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                    val all = MediaCodecSelector.DEFAULT.getDecoderInfos(
                        mimeType, requiresSecureDecoder, requiresTunnelingDecoder
                    )
                    all.sortedByDescending { info ->
                        val name = info.name.lowercase(Locale.US)
                        name.contains("c2.android") || name.contains("omx.google")
                    }
                }
            }
        }

        // Fast start (450ms) with enough cushion to avoid instant underruns & rebuffer loops
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 12_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 450,
                /* bufferForPlaybackAfterRebufferMs = */ 1_100
            )
            .setBackBuffer(/* backBufferDurationMs = */ 20_000, /* retainBackBufferFromKeyframe = */ true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val baseDataSource = OkHttpDataSource.Factory(WorldVideosApi.streamingHttpClient)
            .setUserAgent(WorldVideosApi.BROWSER_UA)
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Connection" to "keep-alive"
                )
            )

        return ExoPlayer.Builder(appCtx, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(baseDataSource))
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, false)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                setSeekParameters(SeekParameters.CLOSEST_SYNC)
            }
    }

    fun buildMediaSource(stream: ResolvedVideoStream): MediaSource {
        val cleanUrl = stream.url.trim()
        val isHls = stream.isHls ||
            cleanUrl.contains(".m3u8", ignoreCase = true) ||
            cleanUrl.contains("manifest/hls", ignoreCase = true)

        val headers = buildMap {
            stream.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
            stream.origin?.takeIf { it.isNotBlank() }?.let { put("Origin", it) }
            put("User-Agent", stream.userAgent)
            put("Accept", "*/*")
            put("Connection", "keep-alive")
            if (!isHls) {
                put("Accept-Encoding", "identity")
            }
        }
        val dataSourceFactory = OkHttpDataSource.Factory(WorldVideosApi.streamingHttpClient)
            .setUserAgent(stream.userAgent)
            .setDefaultRequestProperties(headers)

        val errorPolicy = object : DefaultLoadErrorHandlingPolicy(6) {
            override fun getRetryDelayMsFor(loadErrorInfo: androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                return if (base == C.TIME_UNSET) C.TIME_UNSET else base.coerceAtMost(1_200L)
            }
        }

        val primaryItem = MediaItem.Builder()
            .setUri(Uri.parse(cleanUrl))
            .apply {
                if (isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .build()

        val primarySource: MediaSource = if (isHls) {
            HlsMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(errorPolicy)
                .setAllowChunklessPreparation(true)
                .createMediaSource(primaryItem)
        } else {
            ProgressiveMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(errorPolicy)
                .createMediaSource(primaryItem)
        }

        val audioUrl = stream.audioUrl?.trim()
        if (!audioUrl.isNullOrBlank() && audioUrl.toHttpUrlOrNull() != null && !isHls) {
            val audioHeaders = buildMap {
                stream.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
                stream.origin?.takeIf { it.isNotBlank() }?.let { put("Origin", it) }
                put("User-Agent", stream.userAgent)
                put("Accept", "*/*")
                put("Connection", "keep-alive")
                put("Accept-Encoding", "identity")
            }
            val audioDataSourceFactory = OkHttpDataSource.Factory(WorldVideosApi.streamingHttpClient)
                .setUserAgent(stream.userAgent)
                .setDefaultRequestProperties(audioHeaders)
            val audioItem = MediaItem.fromUri(Uri.parse(audioUrl))
            val audioSource = ProgressiveMediaSource.Factory(audioDataSourceFactory)
                .setLoadErrorHandlingPolicy(errorPolicy)
                .createMediaSource(audioItem)
            // Align period time offsets and clip durations to eliminate AudioSink timestamp discontinuities
            return MergingMediaSource(
                /* adjustPeriodTimeOffsets = */ true,
                /* clipDurations = */ true,
                primarySource,
                audioSource
            )
        }

        return primarySource
    }
}
