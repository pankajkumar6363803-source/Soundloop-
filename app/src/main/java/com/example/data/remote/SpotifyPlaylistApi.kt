package com.example.data.remote

import com.example.data.model.CoverArtwork
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CuratedSpotifyPlaylist(
    val id: String,
    val spotifyPlaylistId: String,
    val title: String,
    val subtitle: String,
    val language: String,
    val badge: String,
    val accentColorHex: Long,
    val coverArtwork: CoverArtwork,
    val fallbackSearchQuery: String
)

data class SpotifyTrackSeed(
    val title: String,
    val artist: String,
    val durationMs: Long = 0L
)

data class ImportedSpotifyPlaylistResult(
    val playlistTitle: String,
    val description: String,
    val coverUrl: String?,
    val matchedTracks: List<Track>,
    val totalSourceTracks: Int
)

object SpotifyPlaylistApi {

    val LANGUAGE_PREFERENCES: List<String> = listOf(
        "Tamil",
        "Telugu",
        "Kannada",
        "Malayalam",
        "Hindi",
        "English",
        "Multilingual",
        "No Preference",
        "Manual / Other"
    )

    val CURATED_SPOTIFY_PLAYLISTS: List<CuratedSpotifyPlaylist> = listOf(
        CuratedSpotifyPlaylist(
            id = "sp_top50_india",
            spotifyPlaylistId = "37i9dQZEVXbLZ52XmnySJg",
            title = "Top 50 - India",
            subtitle = "Daily most-played tracks across India",
            language = "Hindi",
            badge = "INDIA #1",
            accentColorHex = 0xFF1DB954L,
            coverArtwork = CoverArtwork.DESI_MIDNIGHT,
            fallbackSearchQuery = "India trending top hindi punjabi hits 2025"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_hot_hits_hindi",
            spotifyPlaylistId = "37i9dQZF1DX0XUfTFmNBRM",
            title = "Hot Hits Hindi",
            subtitle = "Hottest Hindi songs right now",
            language = "Hindi",
            badge = "HOT HITS",
            accentColorHex = 0xFFE13300L,
            coverArtwork = CoverArtwork.HERO_STUDIO,
            fallbackSearchQuery = "Arijit Singh Pritam latest Bollywood hits"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_hot_hits_punjabi",
            spotifyPlaylistId = "37i9dQZF1DWXVJK4aT7pmk",
            title = "Hot Hits Punjabi",
            subtitle = "Diljit, Karan Aujla, Shubh & AP Dhillon",
            language = "Hindi",
            badge = "PUNJABI",
            accentColorHex = 0xFF8D67ABL,
            coverArtwork = CoverArtwork.SYNTHWAVE_CHROME,
            fallbackSearchQuery = "Diljit Dosanjh Karan Aujla Shubh punjabi hits"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_bollywood_mush",
            spotifyPlaylistId = "37i9dQZF1DXd8cOUiye1o2",
            title = "Bollywood Mush",
            subtitle = "Pure Hindi romantic hits & soulful melodies",
            language = "Hindi",
            badge = "ROMANCE",
            accentColorHex = 0xFFBC5900L,
            coverArtwork = CoverArtwork.ACOUSTIC_TAPE,
            fallbackSearchQuery = "Bollywood romantic hits Arijit Shreya Jubin"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_top50_global",
            spotifyPlaylistId = "37i9dQZEVXbMDoHDwVN2tF",
            title = "Top 50 - Global",
            subtitle = "Most-streamed songs on Spotify worldwide",
            language = "English",
            badge = "GLOBAL",
            accentColorHex = 0xFF1E3264L,
            coverArtwork = CoverArtwork.LOFI_TOKYO,
            fallbackSearchQuery = "Global top hits Weeknd Billie Eilish Taylor Swift"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_todays_top_hits",
            spotifyPlaylistId = "37i9dQZF1DXcBWIGoYBM5M",
            title = "Today's Top Hits",
            subtitle = "World's biggest pop & viral chart toppers",
            language = "English",
            badge = "POP 50",
            accentColorHex = 0xFFE8115BL,
            coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
            fallbackSearchQuery = "Sabrina Carpenter Bruno Mars Lady Gaga viral pop"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_chill_hits",
            spotifyPlaylistId = "37i9dQZF1DX4WYpdgoIcn6",
            title = "Chill Hits",
            subtitle = "Kick back to the best laid-back tracks",
            language = "English",
            badge = "CHILL",
            accentColorHex = 0xFF477D95L,
            coverArtwork = CoverArtwork.FOCUS_EMERALD,
            fallbackSearchQuery = "Chill acoustic pop Anuv Jain Coldplay"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_lofi_beats",
            spotifyPlaylistId = "37i9dQZF1DWWQRwui0ExPn",
            title = "Lofi Beats",
            subtitle = "Chill beats, lofi vibes & focus mixes",
            language = "Multilingual",
            badge = "LO-FI",
            accentColorHex = 0xFF503750L,
            coverArtwork = CoverArtwork.LOFI_TOKYO,
            fallbackSearchQuery = "Hindi lofi chill slow reverb aesthetic mix"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_desi_hip_hop",
            spotifyPlaylistId = "37i9dQZF1DX3ohNx5zN99y",
            title = "Desi Hip Hop",
            subtitle = "Divine, KR\$NA, Raftaar, Badshah & Hanumankind",
            language = "Hindi",
            badge = "RAP INDIA",
            accentColorHex = 0xFFBA5D07L,
            coverArtwork = CoverArtwork.DESI_MIDNIGHT,
            fallbackSearchQuery = "Divine Raftaar Krsna Desi Hip Hop rap"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_00s_love_hindi",
            spotifyPlaylistId = "37i9dQZF1DWXtlo6ENS92N",
            title = "00s Love Hits Hindi",
            subtitle = "Emraan Hashmi, Atif Aslam, KK & Pritam classics",
            language = "Hindi",
            badge = "2000S GOLD",
            accentColorHex = 0xFF7D4B32L,
            coverArtwork = CoverArtwork.ACOUSTIC_TAPE,
            fallbackSearchQuery = "Atif Aslam KK Pritam 2000s Bollywood romantic"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_90s_love_hindi",
            spotifyPlaylistId = "37i9dQZF1DXa6iPZDcx8Qe",
            title = "90s Love Hits Hindi",
            subtitle = "Kumar Sanu, Udit Narayan & Alka Yagnik gold",
            language = "Hindi",
            badge = "90S RETRO",
            accentColorHex = 0xFF537AA1L,
            coverArtwork = CoverArtwork.FOCUS_EMERALD,
            fallbackSearchQuery = "Kumar Sanu Udit Narayan Alka Yagnik 90s hits"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_tamil_hits",
            spotifyPlaylistId = "37i9dQZF1DX1i3hvzHpcQV",
            title = "Hot Hits Tamil",
            subtitle = "Anirudh Ravichander, AR Rahman & Kollywood",
            language = "Tamil",
            badge = "TAMIL",
            accentColorHex = 0xFFD84000L,
            coverArtwork = CoverArtwork.HERO_STUDIO,
            fallbackSearchQuery = "Anirudh Ravichander AR Rahman Tamil hits"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_telugu_hits",
            spotifyPlaylistId = "37i9dQZF1DX4Im4BTs2WMg",
            title = "Hot Hits Telugu",
            subtitle = "Thaman S, DSP, Sid Sriram & Tollywood chart",
            language = "Telugu",
            badge = "TELUGU",
            accentColorHex = 0xFF006450L,
            coverArtwork = CoverArtwork.SYNTHWAVE_CHROME,
            fallbackSearchQuery = "Sid Sriram Devi Sri Prasad Thaman Telugu hits"
        ),
        CuratedSpotifyPlaylist(
            id = "sp_workout_beast",
            spotifyPlaylistId = "37i9dQZF1DX76Wlfdnj7AP",
            title = "Beast Mode Workout",
            subtitle = "High-BPM gym motivation & bass drops",
            language = "Multilingual",
            badge = "WORKOUT",
            accentColorHex = 0xFFAF2896L,
            coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
            fallbackSearchQuery = "Gym workout high bass phonk Bollywood motivation"
        )
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 3, TimeUnit.MINUTES))
            .dns(FastCachedDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private const val WEB_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private val PLAYLIST_URL_REGEX = Regex(
        "(?:spotify:playlist:|open\\.spotify\\.com/(?:intl-[a-z-]+/)?(?:embed/)?playlist/)([A-Za-z0-9]{10,40})",
        RegexOption.IGNORE_CASE
    )
    private val BARE_ID_REGEX = Regex("^[A-Za-z0-9]{16,32}$")

    fun extractSpotifyPlaylistId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        PLAYLIST_URL_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        if (BARE_ID_REGEX.matches(trimmed)) return trimmed
        return null
    }

    suspend fun importPublicPlaylist(
        rawUrlOrId: String,
        languagePreference: String = "No Preference",
        onlineApi: OnlineMusicApi,
        enabledProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS,
        maxTracks: Int = 30
    ): Result<ImportedSpotifyPlaylistResult> = withContext(Dispatchers.IO) {
        val playlistId = extractSpotifyPlaylistId(rawUrlOrId)
            ?: return@withContext Result.failure(IllegalArgumentException("Please enter a valid public Spotify playlist link (open.spotify.com/playlist/...)"))

        val (scrapedTitle, scrapedCover, scrapedSeeds) = scrapeSpotifyPlaylistMetadata(playlistId)
        val oembedFallback = if (scrapedTitle.isNullOrBlank() || scrapedCover.isNullOrBlank()) {
            fetchSpotifyOembed(playlistId)
        } else null

        val finalTitle = scrapedTitle?.takeIf { it.isNotBlank() }
            ?: oembedFallback?.first?.takeIf { it.isNotBlank() }
            ?: "Spotify Playlist ($playlistId)"
        val finalCover = scrapedCover ?: oembedFallback?.second

        if (scrapedSeeds.isEmpty()) {
            // Try searching by the title if Spotify returned oEmbed title without tracklist
            val searchSeed = finalTitle.replace("Spotify Playlist", "").trim()
            if (searchSeed.isNotBlank() && searchSeed.length >= 3) {
                val langHint = languageQueryHint(languagePreference)
                val q = listOf(searchSeed, langHint).filter { it.isNotBlank() }.joinToString(" ")
                val fallbackTracks = onlineApi.searchWorldwideSongs(
                    query = q,
                    limit = 22,
                    page = 1,
                    enabledProviders = enabledProviders
                ).getOrDefault(emptyList())
                if (fallbackTracks.isNotEmpty()) {
                    return@withContext Result.success(
                        ImportedSpotifyPlaylistResult(
                            playlistTitle = finalTitle,
                            description = "Imported from Spotify • ${fallbackTracks.size} matched HD tracks",
                            coverUrl = finalCover,
                            matchedTracks = fallbackTracks,
                            totalSourceTracks = fallbackTracks.size
                        )
                    )
                }
            }
            return@withContext Result.failure(
                IllegalStateException("Could not read tracks from this Spotify link. Make sure the playlist is Public.")
            )
        }

        val limitedSeeds = scrapedSeeds.take(maxTracks)
        val resolvedTracks = resolveSeedsToPlayableTracks(
            seeds = limitedSeeds,
            languagePreference = languagePreference,
            onlineApi = onlineApi,
            enabledProviders = enabledProviders
        )

        if (resolvedTracks.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Found ${limitedSeeds.size} tracks in \"$finalTitle\", but none could be streamed right now.")
            )
        }

        Result.success(
            ImportedSpotifyPlaylistResult(
                playlistTitle = finalTitle,
                description = "Imported from Spotify • ${resolvedTracks.size}/${limitedSeeds.size} tracks matched",
                coverUrl = finalCover,
                matchedTracks = resolvedTracks,
                totalSourceTracks = limitedSeeds.size
            )
        )
    }

    suspend fun fetchCuratedPlaylistTracks(
        curated: CuratedSpotifyPlaylist,
        onlineApi: OnlineMusicApi,
        enabledProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS
    ): List<Track> = withContext(Dispatchers.IO) {
        val scraped = runCatching {
            val (_, _, seeds) = scrapeSpotifyPlaylistMetadata(curated.spotifyPlaylistId)
            if (seeds.isNotEmpty()) {
                resolveSeedsToPlayableTracks(
                    seeds = seeds.take(22),
                    languagePreference = curated.language,
                    onlineApi = onlineApi,
                    enabledProviders = enabledProviders
                )
            } else emptyList()
        }.getOrDefault(emptyList())

        if (scraped.size >= 8) {
            return@withContext scraped
        }

        val fallback = onlineApi.searchWorldwideSongs(
            query = curated.fallbackSearchQuery,
            limit = 25,
            page = 1,
            enabledProviders = enabledProviders
        ).getOrDefault(emptyList())

        (scraped + fallback).distinctBy { it.id }
    }

    private fun scrapeSpotifyPlaylistMetadata(
        playlistId: String
    ): Triple<String?, String?, List<SpotifyTrackSeed>> {
        // Primary: Spotify Embed page carries server-rendered __NEXT_DATA__ JSON with trackList
        val embedHtml = fetchHtml("https://open.spotify.com/embed/playlist/$playlistId")
        if (!embedHtml.isNullOrBlank()) {
            val parsed = parseEmbedNextData(embedHtml)
            if (parsed.third.isNotEmpty()) return parsed
        }

        // Secondary: Public Spotify web playlist HTML meta/JSON fallback
        val pageHtml = fetchHtml("https://open.spotify.com/playlist/$playlistId")
        if (!pageHtml.isNullOrBlank()) {
            val parsedPage = parsePublicPlaylistHtml(pageHtml)
            if (parsedPage.third.isNotEmpty() || !parsedPage.first.isNullOrBlank()) {
                return parsedPage
            }
        }
        return Triple(null, null, emptyList())
    }

    internal fun parseEmbedNextData(html: String): Triple<String?, String?, List<SpotifyTrackSeed>> {
        val nextDataMarker = Regex("""<script[^>]*id=["']__NEXT_DATA__["'][^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
        val rawJson = nextDataMarker.find(html)?.groupValues?.getOrNull(1)?.trim() ?: return Triple(null, null, emptyList())
        return runCatching {
            val root = JSONObject(rawJson)
            val entity = root.optJSONObject("props")
                ?.optJSONObject("pageProps")
                ?.optJSONObject("state")
                ?.optJSONObject("data")
                ?.optJSONObject("entity")
                ?: return Triple(null, null, emptyList())

            val title = entity.optString("name").ifBlank { entity.optString("title") }.takeIf { it.isNotBlank() }
            val coverSources = entity.optJSONObject("coverArt")?.optJSONArray("sources")
            val coverUrl = extractLargestImageUrl(coverSources)

            val trackList = entity.optJSONArray("trackList") ?: JSONArray()
            val seeds = ArrayList<SpotifyTrackSeed>(trackList.length())
            for (i in 0 until trackList.length()) {
                val obj = trackList.optJSONObject(i) ?: continue
                val tTitle = obj.optString("title").trim()
                val tArtist = obj.optString("subtitle").replace('\u00A0', ' ').trim()
                val dur = obj.optLong("duration", 0L)
                if (tTitle.isNotBlank()) {
                    seeds += SpotifyTrackSeed(
                        title = tTitle,
                        artist = tArtist,
                        durationMs = dur
                    )
                }
            }
            Triple(title, coverUrl, seeds)
        }.getOrDefault(Triple(null, null, emptyList()))
    }

    private fun parsePublicPlaylistHtml(html: String): Triple<String?, String?, List<SpotifyTrackSeed>> {
        val titleMatch = Regex("""<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it) }
        val imgMatch = Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
        val descMatch = Regex("""<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it) }

        val seeds = mutableListOf<SpotifyTrackSeed>()
        // Spotify sometimes embeds track descriptions like "Listen to Playlist on Spotify. Song1 · Artist1, Song2 · Artist2..."
        if (!descMatch.isNullOrBlank()) {
            val parts = descMatch.substringAfter("Playlist ·", "").split(",", ";")
            for (p in parts) {
                val segments = p.split("·").map { it.trim() }.filter { it.isNotBlank() }
                if (segments.size >= 2) {
                    seeds += SpotifyTrackSeed(title = segments[0], artist = segments[1])
                }
            }
        }
        return Triple(titleMatch, imgMatch, seeds)
    }

    private fun fetchSpotifyOembed(playlistId: String): Pair<String?, String?>? {
        return runCatching {
            val req = Request.Builder()
                .url("https://open.spotify.com/oembed?url=https://open.spotify.com/playlist/$playlistId")
                .header("User-Agent", WEB_UA)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val title = json.optString("title").takeIf { it.isNotBlank() }
                val thumb = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                title to thumb
            }
        }.getOrNull()
    }

    private fun fetchHtml(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", WEB_UA)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-IN,en-US;q=0.9,en;q=0.8")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    private suspend fun resolveSeedsToPlayableTracks(
        seeds: List<SpotifyTrackSeed>,
        languagePreference: String,
        onlineApi: OnlineMusicApi,
        enabledProviders: Set<String>
    ): List<Track> = coroutineScope {
        val semaphore = Semaphore(4)
        val langHint = languageQueryHint(languagePreference)
        seeds.map { seed ->
            async {
                semaphore.withPermit {
                    val primaryArtist = seed.artist.split(",").firstOrNull()?.trim().orEmpty()
                    val query = buildString {
                        append(seed.title)
                        if (primaryArtist.isNotBlank()) {
                            append(' ')
                            append(primaryArtist)
                        }
                        if (langHint.isNotBlank() && seed.artist.isBlank()) {
                            append(' ')
                            append(langHint)
                        }
                    }.trim()

                    val candidates = onlineApi.searchWorldwideSongs(
                        query = query,
                        limit = 6,
                        page = 1,
                        enabledProviders = enabledProviders
                    ).getOrDefault(emptyList())

                    pickBestCandidate(seed, candidates)
                }
            }
        }.awaitAll()
            .filterNotNull()
            .distinctBy { it.id }
    }

    private fun pickBestCandidate(seed: SpotifyTrackSeed, candidates: List<Track>): Track? {
        if (candidates.isEmpty()) return null
        val targetTitle = seed.title.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
        val targetArtist = seed.artist.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
        val titleTokens = targetTitle.split(' ').filter { it.length >= 2 }
        val artistTokens = targetArtist.split(' ').filter { it.length >= 2 }

        return candidates.maxByOrNull { candidate ->
            val cTitle = candidate.title.lowercase()
            val cArtist = candidate.artist.lowercase()
            var score = 0
            if (cTitle.contains(targetTitle) || targetTitle.contains(cTitle)) score += 60
            score += titleTokens.count { cTitle.contains(it) } * 14
            score += artistTokens.count { cArtist.contains(it) || cTitle.contains(it) } * 12
            if (!cTitle.contains("instrumental") && !cTitle.contains("karaoke") && !cTitle.contains("ringtone")) {
                score += 18
            }
            if (candidate.streamUrl.startsWith("http") && !candidate.streamUrl.startsWith("yt_stream://")) {
                score += 10
            }
            score
        }
    }

    private fun languageQueryHint(pref: String): String {
        return when (pref) {
            "No Preference", "Manual / Other", "Multilingual" -> ""
            else -> pref
        }
    }

    private fun extractLargestImageUrl(sources: JSONArray?): String? {
        if (sources == null || sources.length() == 0) return null
        var bestUrl: String? = null
        var bestWidth = -1
        for (i in 0 until sources.length()) {
            val obj = sources.optJSONObject(i) ?: continue
            val url = obj.optString("url").takeIf { it.startsWith("http") } ?: continue
            val w = obj.optInt("width", 0)
            if (w >= bestWidth) {
                bestWidth = w
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
