package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class LinkedPlatform(
    val displayName: String,
    val hintPlaceholder: String,
    val webLaunchUrl: String
) {
    YOUTUBE(
        displayName = "YouTube",
        hintPlaceholder = "Channel, playlist URL or @handle",
        webLaunchUrl = "https://www.youtube.com/"
    ),
    YOUTUBE_MUSIC(
        displayName = "YouTube Music",
        hintPlaceholder = "YT Music playlist URL or artist",
        webLaunchUrl = "https://music.youtube.com/"
    ),
    SPOTIFY(
        displayName = "Spotify",
        hintPlaceholder = "Spotify playlist URL or artist name",
        webLaunchUrl = "https://open.spotify.com/"
    )
}

data class LinkedAccountState(
    val platform: LinkedPlatform,
    val isLinked: Boolean = false,
    val accountLabel: String = "",
    val sourceUrl: String = "",
    val playlistId: String = "",
    val syncedArtists: List<String> = emptyList(),
    val syncedTracks: List<String> = emptyList(),
    val lastSyncedMs: Long = 0L
)

@Stable
class ConnectedAccountsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("soundloop_linked_accounts", Context.MODE_PRIVATE)

    val accounts = mutableStateMapOf<LinkedPlatform, LinkedAccountState>()
    var syncVersion by mutableIntStateOf(0)
        private set

    init {
        LinkedPlatform.entries.forEach { platform ->
            accounts[platform] = loadPlatform(platform)
        }
    }

    fun getState(platform: LinkedPlatform): LinkedAccountState =
        accounts[platform] ?: LinkedAccountState(platform)

    fun linkedPlatforms(): List<LinkedPlatform> =
        LinkedPlatform.entries.filter { accounts[it]?.isLinked == true }

    fun allSyncedQueries(): List<String> {
        val out = LinkedHashSet<String>()
        LinkedPlatform.entries.forEach { p ->
            val st = accounts[p]
            if (st?.isLinked == true) {
                st.syncedArtists.filter { it.isNotBlank() }.take(12).forEach { out.add(it.trim()) }
                st.syncedTracks.filter { it.isNotBlank() }.take(18).forEach { out.add(it.trim()) }
                if (st.syncedArtists.isEmpty() && st.syncedTracks.isEmpty() && st.accountLabel.isNotBlank()) {
                    out.add(st.accountLabel.removePrefix("@").trim())
                }
            }
        }
        return out.toList()
    }

    fun allPlaylistIds(): List<String> {
        val out = LinkedHashSet<String>()
        LinkedPlatform.entries.forEach { p ->
            val st = accounts[p]
            if (st?.isLinked == true && st.playlistId.isNotBlank()) {
                out.add(st.playlistId.trim())
            }
        }
        return out.toList()
    }

    fun allSyncedArtists(): List<String> {
        val out = LinkedHashSet<String>()
        LinkedPlatform.entries.forEach { p ->
            val st = accounts[p]
            if (st?.isLinked == true) {
                st.syncedArtists.filter { it.isNotBlank() }.forEach { out.add(it.trim()) }
            }
        }
        return out.toList()
    }

    suspend fun resync(
        platform: LinkedPlatform,
        preferredLanguage: String = "Hindi"
    ): Result<LinkedAccountState> {
        val current = getState(platform)
        if (!current.isLinked || current.sourceUrl.isBlank()) {
            return Result.failure(IllegalStateException("Account not linked yet."))
        }
        return linkAccount(platform, current.sourceUrl, preferredLanguage)
    }

    fun unlink(platform: LinkedPlatform) {
        val empty = LinkedAccountState(platform)
        accounts[platform] = empty
        prefs.edit().remove("acct_${platform.name}").apply()
        syncVersion++
    }

    suspend fun linkAccount(
        platform: LinkedPlatform,
        rawInput: String,
        preferredLanguage: String = "Hindi"
    ): Result<LinkedAccountState> = withContext(Dispatchers.IO) {
        val input = rawInput.trim()
        if (input.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid link, @handle, or artist name."))
        }

        val resolvedState = when (platform) {
            LinkedPlatform.SPOTIFY -> resolveSpotifyLink(input, preferredLanguage)
            LinkedPlatform.YOUTUBE -> resolveYouTubeLink(LinkedPlatform.YOUTUBE, input)
            LinkedPlatform.YOUTUBE_MUSIC -> resolveYouTubeLink(LinkedPlatform.YOUTUBE_MUSIC, input)
        }

        withContext(Dispatchers.Main) {
            accounts[platform] = resolvedState
            persistPlatform(resolvedState)
            syncVersion++
        }
        Result.success(resolvedState)
    }

    private suspend fun resolveSpotifyLink(input: String, languagePref: String): LinkedAccountState {
        val playlistId = SpotifyPlaylistApi.extractSpotifyPlaylistId(input)
        if (playlistId != null) {
            val res = SpotifyPlaylistApi.importPublicPlaylist(
                rawUrlOrId = input,
                languagePreference = languagePref,
                onlineApi = OnlineMusicApi()
            )
            val data = res.getOrNull()
            if (data != null) {
                val artists = data.matchedTracks.map { it.artist }.filter { it.isNotBlank() }.distinct().take(30)
                val titles = data.matchedTracks.map { it.title }.filter { it.isNotBlank() }.distinct().take(60)
                return LinkedAccountState(
                    platform = LinkedPlatform.SPOTIFY,
                    isLinked = true,
                    accountLabel = data.playlistTitle.ifBlank { "Spotify Playlist" },
                    sourceUrl = input,
                    playlistId = "",
                    syncedArtists = artists,
                    syncedTracks = titles,
                    lastSyncedMs = System.currentTimeMillis()
                )
            }
        }
        // Handle artist name or Spotify profile URL cleanly
        val cleanLabel = input
            .substringAfter("open.spotify.com/artist/", input)
            .substringAfter("open.spotify.com/user/", input)
            .substringBefore("?")
            .removePrefix("@")
            .trim()
            .ifBlank { "Spotify Sync" }

        val relatedVideos = runCatching {
            WorldVideosApi.getVideos(category = "All", searchQuery = "$cleanLabel official song")
        }.getOrDefault(emptyList())

        val artists = (listOf(cleanLabel) + relatedVideos.map { it.artistOrChannel }).distinct().take(24)
        val titles = relatedVideos.map { it.title }.distinct().take(40)

        return LinkedAccountState(
            platform = LinkedPlatform.SPOTIFY,
            isLinked = true,
            accountLabel = cleanLabel,
            sourceUrl = input,
            playlistId = "",
            syncedArtists = artists,
            syncedTracks = titles,
            lastSyncedMs = System.currentTimeMillis()
        )
    }

    private fun extractYouTubePlaylistId(rawUrl: String): String {
        val listMatch = Regex("[?&]list=([a-zA-Z0-9_-]+)").find(rawUrl)
        return listMatch?.groupValues?.get(1).orEmpty()
    }

    private suspend fun resolveYouTubeLink(platform: LinkedPlatform, input: String): LinkedAccountState {
        val extractedPlaylistId = extractYouTubePlaylistId(input)
        var displayName = input
            .substringAfter("/@", input)
            .substringAfter("youtube.com/channel/", input)
            .substringAfter("youtube.com/c/", input)
            .substringBefore("/")
            .substringBefore("?")
            .trim()

        if (input.startsWith("http", ignoreCase = true)) {
            val oembedTitle = fetchYouTubeOembedAuthor(input)
            if (!oembedTitle.isNullOrBlank()) {
                displayName = oembedTitle
            } else if (extractedPlaylistId.isNotBlank()) {
                displayName = "${platform.displayName} Playlist"
            }
        }
        if (displayName.isBlank()) displayName = platform.displayName

        val searchHint = displayName.removePrefix("@").trim()
        val playlistVideos = if (extractedPlaylistId.isNotBlank()) {
            runCatching { WorldVideosApi.fetchPlaylistVideos(extractedPlaylistId) }.getOrDefault(emptyList())
        } else emptyList()

        val sampleVideos = if (playlistVideos.size >= 10) {
            playlistVideos
        } else {
            val searched = runCatching {
                WorldVideosApi.getVideos(
                    category = "All",
                    searchQuery = if (platform == LinkedPlatform.YOUTUBE_MUSIC) "$searchHint official song" else "$searchHint official video"
                )
            }.getOrDefault(emptyList())
            (playlistVideos + searched).distinctBy { "${it.source}:${it.videoId}" }
        }

        val artists = (listOf(searchHint) + sampleVideos.map { it.artistOrChannel })
            .filter { it.isNotBlank() }
            .distinct()
            .take(30)
        val titles = sampleVideos.map { it.title }.filter { it.isNotBlank() }.distinct().take(60)

        return LinkedAccountState(
            platform = platform,
            isLinked = true,
            accountLabel = displayName,
            sourceUrl = input,
            playlistId = extractedPlaylistId,
            syncedArtists = artists,
            syncedTracks = titles,
            lastSyncedMs = System.currentTimeMillis()
        )
    }

    private fun fetchYouTubeOembedAuthor(url: String): String? = runCatching {
        val encoded = URLEncoder.encode(url, "UTF-8")
        val req = Request.Builder()
            .url("https://www.youtube.com/oembed?url=$encoded&format=json")
            .header("User-Agent", WorldVideosApi.BROWSER_UA)
            .build()
        oembedClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string().orEmpty()
            val obj = JSONObject(body)
            obj.optString("author_name").takeIf { it.isNotBlank() }
                ?: obj.optString("title").takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    private fun persistPlatform(state: LinkedAccountState) {
        val obj = JSONObject().apply {
            put("isLinked", state.isLinked)
            put("accountLabel", state.accountLabel)
            put("sourceUrl", state.sourceUrl)
            put("playlistId", state.playlistId)
            put("lastSyncedMs", state.lastSyncedMs)
            put("artists", JSONArray(state.syncedArtists))
            put("tracks", JSONArray(state.syncedTracks))
        }
        prefs.edit().putString("acct_${state.platform.name}", obj.toString()).apply()
    }

    private fun loadPlatform(platform: LinkedPlatform): LinkedAccountState {
        val raw = prefs.getString("acct_${platform.name}", null) ?: return LinkedAccountState(platform)
        return runCatching {
            val obj = JSONObject(raw)
            val artistsArr = obj.optJSONArray("artists") ?: JSONArray()
            val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
            LinkedAccountState(
                platform = platform,
                isLinked = obj.optBoolean("isLinked", false),
                accountLabel = obj.optString("accountLabel"),
                sourceUrl = obj.optString("sourceUrl"),
                playlistId = obj.optString("playlistId"),
                syncedArtists = List(artistsArr.length()) { artistsArr.optString(it) }.filter { it.isNotBlank() },
                syncedTracks = List(tracksArr.length()) { tracksArr.optString(it) }.filter { it.isNotBlank() },
                lastSyncedMs = obj.optLong("lastSyncedMs", 0L)
            )
        }.getOrDefault(LinkedAccountState(platform))
    }

    companion object {
        private val oembedClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
        }
    }
}
