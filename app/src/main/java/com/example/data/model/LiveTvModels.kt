package com.example.data.model

data class PlatformTrendingBundle(
    val youtubeTrending: List<Track> = emptyList(),
    val spotifyTrending: List<Track> = emptyList(),
    val appleMusicTrending: List<Track> = emptyList(),
    val deezerTrending: List<Track> = emptyList(),
    val jioSaavnTrending: List<Track> = emptyList(),
    val updatedAtMs: Long = 0L
) {
    val hasAny: Boolean
        get() = youtubeTrending.isNotEmpty() ||
            spotifyTrending.isNotEmpty() ||
            appleMusicTrending.isNotEmpty() ||
            deezerTrending.isNotEmpty() ||
            jioSaavnTrending.isNotEmpty()
}

data class LiveTvStreamOption(
    val url: String,
    val qualityLabel: String = "HD",
    val qualityRank: Int = 720,
    val userAgent: String? = null,
    val referrer: String? = null
) {
    val isHls: Boolean
        get() = url.contains(".m3u8", ignoreCase = true) || url.contains("hls", ignoreCase = true)
}

data class LiveTvChannel(
    val id: String,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val countryFlag: String,
    val categories: List<String>,
    val logoUrl: String?,
    val streams: List<LiveTvStreamOption>,
    val primaryQualityLabel: String,
    val maxQualityRank: Int,
    val isHd: Boolean
) {
    val primaryStream: LiveTvStreamOption
        get() = streams.first()
}

data class LiveTvCountry(
    val code: String,
    val name: String,
    val flag: String,
    val channelCount: Int
)

enum class TvAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill / Crop"),
    ZOOM("Zoom 16:9")
}

enum class TvBufferMode(
    val label: String,
    val subtitle: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int
) {
    ULTRA_SMOOTH(
        label = "Ultra Smooth",
        subtitle = "Fast start & zero buffering on 4G/5G",
        minBufferMs = 18_000,
        maxBufferMs = 50_000,
        bufferForPlaybackMs = 800,
        bufferForPlaybackAfterRebufferMs = 1_800
    ),
    BALANCED(
        label = "Balanced",
        subtitle = "Instant channel zapping & crisp HD",
        minBufferMs = 10_000,
        maxBufferMs = 28_000,
        bufferForPlaybackMs = 550,
        bufferForPlaybackAfterRebufferMs = 1_300
    ),
    LOW_DATA(
        label = "Data Saver",
        subtitle = "Fastest start & lower mobile data use",
        minBufferMs = 6_000,
        maxBufferMs = 16_000,
        bufferForPlaybackMs = 450,
        bufferForPlaybackAfterRebufferMs = 1_000
    )
}

data class TvQualityOption(
    val id: String,
    val label: String,
    val maxHeight: Int = 0,
    val isAuto: Boolean = false,
    val isAudioOnly: Boolean = false
) {
    companion object {
        val AUTO = TvQualityOption(id = "auto", label = "Auto (Recommended)", isAuto = true)
        val DATA_SAVER_360P = TvQualityOption(id = "cap_360", label = "Data saver (360p)", maxHeight = 360)
        val AUDIO_ONLY = TvQualityOption(id = "audio_only", label = "Audio only", isAudioOnly = true)
    }
}

data class TvTrackOption(
    val id: String,
    val label: String,
    val language: String?,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class LiveTvCatalogResult(
    val channels: List<LiveTvChannel>,
    val countries: List<LiveTvCountry>,
    val categories: List<String>,
    val totalStreamsIndexed: Int,
    val fromCache: Boolean,
    val sourceLabel: String
)
