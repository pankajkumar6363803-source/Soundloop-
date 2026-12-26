package com.example.data.local

import com.example.data.model.CoverArtwork

/**
 * Curated SoundLoop playlists spotlighting India Trending, Bollywood Superhits,
 * Romantic favorites, Late Night Lo-Fi, and Pan-India / Global hits.
 */
object SeedCatalog {
    val initialTracks: List<TrackEntity> = emptyList()

    val initialPlaylists: List<PlaylistEntity> = listOf(
        PlaylistEntity(
            id = "pl_bollywood",
            name = "India Trending & Bollywood",
            description = "Pan-India viral hits & top Bollywood chartbusters",
            coverArtwork = CoverArtwork.DESI_MIDNIGHT.name,
            createdAtMs = 1_000L
        ),
        PlaylistEntity(
            id = "pl_romantic",
            name = "Bollywood Romantic Gold",
            description = "Arijit Singh, Shreya Ghoshal & timeless Hindi love songs",
            coverArtwork = CoverArtwork.ACOUSTIC_TAPE.name,
            createdAtMs = 2_000L
        ),
        PlaylistEntity(
            id = "pl_lofi",
            name = "Late Night Vocal Lo-Fi",
            description = "Warm Hindi & chill late-night grooves",
            coverArtwork = CoverArtwork.LOFI_TOKYO.name,
            createdAtMs = 3_000L
        ),
        PlaylistEntity(
            id = "pl_neon",
            name = "Punjabi & Global Chart",
            description = "Punjabi anthems & worldwide pop hits",
            coverArtwork = CoverArtwork.SYNTHWAVE_CHROME.name,
            createdAtMs = 4_000L
        )
    )

    val initialCrossRefs: List<PlaylistTrackCrossRef> = emptyList()
}
