package com.example.data.remote

import com.example.data.model.PlatformTrendingBundle
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class PlatformTrendingApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .dns(FastCachedDns)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
) {
    private data class ChartEntry(
        val title: String,
        val artist: String,
        val artworkUrl: String?,
        val previewUrl: String? = null,
        val durationMs: Long = 210_000L,
        val platformTag: String
    )

    suspend fun fetchAllPlatforms(
        fetchJioSaavn: suspend () -> List<Track>,
        fetchYouTube: suspend () -> List<Track>,
        resolvePlayable: suspend (title: String, artist: String) -> Track?
    ): PlatformTrendingBundle = withContext(Dispatchers.IO) {
        coroutineScope {
            val jioSaavnDef = async { runCatching { withTimeoutOrNull(7_000L) { fetchJioSaavn() }.orEmpty() }.getOrDefault(emptyList()) }
            val youtubeDef = async { runCatching { withTimeoutOrNull(7_000L) { fetchYouTube() }.orEmpty() }.getOrDefault(emptyList()) }
            val appleDef = async {
                runCatching {
                    withTimeoutOrNull(9_000L) {
                        val entries = fetchAppleMusicRss(region = "in", limit = 16)
                            .ifEmpty { fetchAppleMusicRss(region = "us", limit = 16) }
                        resolveEntriesToPlayableTracks(entries, "Apple Music", resolvePlayable)
                    }.orEmpty()
                }.getOrDefault(emptyList())
            }
            val deezerDef = async {
                runCatching {
                    withTimeoutOrNull(9_000L) {
                        val entries = fetchDeezerChart(limit = 16)
                        resolveEntriesToPlayableTracks(entries, "Deezer", resolvePlayable)
                    }.orEmpty()
                }.getOrDefault(emptyList())
            }
            val spotifyDef = async {
                runCatching {
                    withTimeoutOrNull(9_000L) {
                        val entries = fetchSpotifyDailyTop(region = "in", limit = 16)
                            .ifEmpty { fetchSpotifyDailyTop(region = "global", limit = 16) }
                            .ifEmpty { fetchSpotifyBackupFromiTunes(limit = 14) }
                        resolveEntriesToPlayableTracks(entries, "Spotify", resolvePlayable)
                    }.orEmpty()
                }.getOrDefault(emptyList())
            }

            PlatformTrendingBundle(
                youtubeTrending = youtubeDef.await(),
                spotifyTrending = spotifyDef.await(),
                appleMusicTrending = appleDef.await(),
                deezerTrending = deezerDef.await(),
                jioSaavnTrending = jioSaavnDef.await(),
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    private suspend fun resolveEntriesToPlayableTracks(
        entries: List<ChartEntry>,
        platformName: String,
        resolvePlayable: suspend (title: String, artist: String) -> Track?
    ): List<Track> = coroutineScope {
        val sem = Semaphore(6)
        entries.take(15).mapIndexed { index, entry ->
            async {
                sem.withPermit {
                    val matched = runCatching {
                        withTimeoutOrNull(4_500L) {
                            resolvePlayable(entry.title, entry.artist)
                        }
                    }.getOrNull()

                    if (matched != null && matched.durationMs >= 60_000L &&
                        matched.streamUrl.startsWith("http") &&
                        !matched.streamUrl.contains("cdns-preview") &&
                        !matched.streamUrl.contains("audio-ssl.itunes.apple.com")
                    ) {
                        matched.copy(
                            id = "${platformName.lowercase().replace(" ", "_")}_${matched.id}",
                            artworkUrl = entry.artworkUrl ?: matched.artworkUrl,
                            album = "$platformName Trending #${index + 1}"
                        )
                    } else {
                        null
                    }
                }
            }
        }.awaitAll().filterNotNull().distinctBy { "${it.title.lowercase()}_${it.artist.lowercase()}" }
    }

    private fun fetchAppleMusicRss(region: String, limit: Int): List<ChartEntry> {
        val url = "https://rss.applemarketingtools.com/api/v2/$region/music/most-played/$limit/songs.json"
        val raw = httpGet(url) ?: return emptyList()
        return parseAppleMusicRssJson(raw)
    }

    private fun fetchDeezerChart(limit: Int): List<ChartEntry> {
        val url = "https://api.deezer.com/chart/0/tracks?limit=$limit"
        val raw = httpGet(url) ?: return emptyList()
        return parseDeezerChartJson(raw)
    }

    private fun fetchSpotifyDailyTop(region: String, limit: Int): List<ChartEntry> {
        val url = "https://kworb.net/spotify/country/${region}_daily.html"
        val html = httpGet(url) ?: return emptyList()
        return parseKworbSpotifyHtml(html, limit)
    }

    private fun fetchSpotifyBackupFromiTunes(limit: Int): List<ChartEntry> {
        val url = "https://itunes.apple.com/in/rss/topsongs/limit=$limit/json"
        val raw = httpGet(url) ?: return emptyList()
        return runCatching {
            val entries = JSONObject(raw).optJSONObject("feed")?.optJSONArray("entry") ?: return@runCatching emptyList()
            val out = mutableListOf<ChartEntry>()
            for (i in 0 until entries.length()) {
                val obj = entries.optJSONObject(i) ?: continue
                val title = obj.optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
                val artist = obj.optJSONObject("im:artist")?.optString("label")?.trim().orEmpty()
                val imgs = obj.optJSONArray("im:image")
                val art = imgs?.optJSONObject(imgs.length() - 1)?.optString("label")
                    ?.replace("170x170", "500x500")
                if (title.isNotBlank() && artist.isNotBlank()) {
                    out.add(ChartEntry(title = title, artist = artist, artworkUrl = art, platformTag = "Spotify"))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
            .header("Accept", "application/json,text/html;q=0.9,*/*;q=0.8")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            res.body?.string()
        }
    }.getOrNull()

    companion object {
        private fun platformAccentHex(name: String): Long = when (name) {
            "Spotify" -> 0xFF1DB954L
            "YouTube" -> 0xFFFF3B30L
            "Apple Music" -> 0xFFFA243CL
            "Deezer" -> 0xFFA238FFL
            else -> 0xFF10B981L
        }

        private fun parseAppleMusicRssJson(raw: String): List<ChartEntry> = runCatching {
            val results = JSONObject(raw)
                .optJSONObject("feed")
                ?.optJSONArray("results") ?: return@runCatching emptyList()
            val out = mutableListOf<ChartEntry>()
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val title = obj.optString("name").trim()
                val artist = obj.optString("artistName").trim()
                val art = obj.optString("artworkUrl100")
                    .replace("100x100bb", "500x500bb")
                    .takeIf { it.startsWith("https://") }
                if (title.isNotBlank() && artist.isNotBlank()) {
                    out.add(ChartEntry(title = title, artist = artist, artworkUrl = art, platformTag = "Apple Music"))
                }
            }
            out
        }.getOrDefault(emptyList())

        private fun parseDeezerChartJson(raw: String): List<ChartEntry> = runCatching {
            val arr = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
            val out = mutableListOf<ChartEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val artist = obj.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                val albumObj = obj.optJSONObject("album")
                val art = albumObj?.optString("cover_xl")
                    ?.ifBlank { albumObj.optString("cover_big") }
                    ?.takeIf { it.startsWith("https://") }
                val preview = obj.optString("preview").takeIf { it.startsWith("https://") }
                val durMs = obj.optLong("duration", 210L).coerceAtLeast(30L) * 1000L
                if (title.isNotBlank() && artist.isNotBlank()) {
                    out.add(
                        ChartEntry(
                            title = title,
                            artist = artist,
                            artworkUrl = art,
                            previewUrl = preview,
                            durationMs = durMs,
                            platformTag = "Deezer"
                        )
                    )
                }
            }
            out
        }.getOrDefault(emptyList())

        private fun parseKworbSpotifyHtml(html: String, limit: Int): List<ChartEntry> = runCatching {
            val rowRegex = Regex(
                """<td[^>]*class="text mp"[^>]*>\s*<div>\s*<a[^>]*>([^<]+)</a>\s*-\s*<a[^>]*>([^<]+)</a>""",
                RegexOption.IGNORE_CASE
            )
            val out = mutableListOf<ChartEntry>()
            for (m in rowRegex.findAll(html)) {
                val artist = decodeHtml(m.groupValues[1].trim())
                val title = decodeHtml(m.groupValues[2].trim())
                if (title.isNotBlank() && artist.isNotBlank()) {
                    out.add(ChartEntry(title = title, artist = artist, artworkUrl = null, platformTag = "Spotify"))
                }
                if (out.size >= limit) break
            }
            out
        }.getOrDefault(emptyList())

        private fun decodeHtml(s: String): String = s
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
