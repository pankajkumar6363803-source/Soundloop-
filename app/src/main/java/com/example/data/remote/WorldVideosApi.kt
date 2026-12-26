package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real worldwide HD/Full HD video & music video item.
 * Zero fake/demo sample files — every entry resolves live via YouTube InnerTube,
 * Piped API live mesh, Invidious API live mesh, or Dailymotion public APIs.
 */
data class WorldVideoItem(
    val id: String,
    val videoId: String,
    val source: String, // "YouTube", "Dailymotion", "Odysee", "PeerTube", "Archive", "Vimeo", "Piped", "Invidious"
    val title: String,
    val artistOrChannel: String,
    val category: String,
    val durationText: String,
    val durationSec: Long = 0L,
    val viewsText: String,
    val viewCount: Long = 0L,
    val resolutionLabel: String, // "1080p Full HD", "HD 720p", "4K UHD"
    val thumbnailUrl: String,
    val isLive: Boolean = false,
    val isVerifiedChannel: Boolean = false,
    val uploadAgeDays: Long = 0L
)

/**
 * Fully qualified playable stream carrying the exact headers and container flags
 * required by Media3 ExoPlayer so googlevideo.com / Dailymotion / Piped CDNs never
 * return 403 Forbidden or container parsing errors.
 */
data class ResolvedVideoStream(
    val url: String,
    val audioUrl: String? = null,
    val isHls: Boolean = false,
    val userAgent: String,
    val referer: String? = null,
    val origin: String? = null,
    val sourceLabel: String,
    val qualityHeight: Int = 720,
    val isVerified: Boolean = false,
    val probeLatencyMs: Long = Long.MAX_VALUE
)

object WorldVideosApi {

    val CATEGORIES = listOf(
        "All",
        "Movies HD",
        "South Movies",
        "Bollywood HD",
        "Punjabi Beats",
        "South Hits",
        "Bhojpuri HD",
        "Haryanvi Hits",
        "Trending Worldwide",
        "Global Pop",
        "Live Concerts",
        "Lo-Fi & Chill",
        "4K Cinema",
        "Sports Highlights"
    )

    private val MOVIE_CATEGORIES = setOf("Movies HD", "South Movies")

    const val ANDROID_UA =
        "com.google.android.youtube/20.10.38 (Linux; U; Android 14; en_US) gzip"
    const val ANDROID_VR_UA =
        "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 14; en_US) gzip"
    const val ANDROID_TESTSUITE_UA =
        "com.google.android.youtube/1.9 (Linux; U; Android 11) gzip"
    const val IOS_UA =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)"
    const val MWEB_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
    const val TV_EMBED_UA =
        "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
    // Dailymotion's cdndirector returns 403 Forbidden to spoofed Chrome/okhttp/ExoPlayer UAs;
    // verified 100% 200/206 OK for master m3u8, variant m3u8, and H.264+AAC .ts segments.
    const val DAILYMOTION_STREAM_UA = "curl/8.4.0"
    const val DAILYMOTION_REFERER = "https://www.dailymotion.com/"
    const val YOUTUBE_REFERER = "https://www.youtube.com/"

    private val DEFAULT_PIPED_NODES: List<String>
        get() = VideoApiDirectory.healthyUrls(VideoApiDirectory.PIPED_ENDPOINTS, livePipedNodes)

    private val DEFAULT_INVIDIOUS_NODES: List<String>
        get() = VideoApiDirectory.healthyUrls(VideoApiDirectory.INVIDIOUS_ENDPOINTS, liveInvidiousNodes)

    private val DEFAULT_COBALT_NODES: List<String>
        get() = VideoApiDirectory.healthyUrls(VideoApiDirectory.COBALT_ENDPOINTS)

    private val livePipedNodes = CopyOnWriteArrayList<String>()
    private val liveInvidiousNodes = CopyOnWriteArrayList<String>()
    private val failedProxyNodes = ConcurrentHashMap<String, Long>()
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var lastRegistryRefreshMs: Long = 0L
    private const val REGISTRY_TTL_MS = 30 * 60 * 1000L
    private const val PROXY_COOLDOWN_MS = 5 * 60 * 1000L

    private val allConnectionSpecs = listOf(
        ConnectionSpec.MODERN_TLS,
        ConnectionSpec.COMPATIBLE_TLS,
        ConnectionSpec.CLEARTEXT
    )

    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

    private val sessionCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (cookies.isEmpty()) return
            val host = url.host.lowercase(Locale.ROOT)
            val key = when {
                host.endsWith("dailymotion.com") || host.endsWith("dmcdn.net") -> "dailymotion"
                host.endsWith("odysee.com") || host.endsWith("odycdn.com") -> "odysee"
                else -> host
            }
            val list = cookieStore.getOrPut(key) { Collections.synchronizedList(mutableListOf()) }
            synchronized(list) {
                for (c in cookies) {
                    list.removeAll { it.name == c.name }
                    if (c.expiresAt > System.currentTimeMillis()) {
                        list.add(c)
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val host = url.host.lowercase(Locale.ROOT)
            val key = when {
                host.endsWith("dailymotion.com") || host.endsWith("dmcdn.net") -> "dailymotion"
                host.endsWith("odysee.com") || host.endsWith("odycdn.com") -> "odysee"
                else -> host
            }
            val list = cookieStore[key] ?: return emptyList()
            val now = System.currentTimeMillis()
            synchronized(list) {
                list.removeAll { it.expiresAt <= now }
                return list.toList()
            }
        }
    }

    val streamingHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dispatcher(Dispatcher().apply {
                maxRequests = 72
                maxRequestsPerHost = 20
            })
            .connectionPool(ConnectionPool(28, 6, TimeUnit.MINUTES))
            .connectionSpecs(allConnectionSpecs)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .dns(FastCachedDns)
            .cookieJar(sessionCookieJar)
            .pingInterval(20, TimeUnit.SECONDS)
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(22, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    // Shares the EXACT SAME ConnectionPool, FastCachedDns & CookieJar so Dailymotion's IP/cookie
    // bound tokens issued by www.dailymotion.com work cleanly on cdndirector & vod3.cf.dmcdn.net!
    private val apiClient: OkHttpClient by lazy {
        streamingHttpClient.newBuilder()
            .connectTimeout(4500, TimeUnit.MILLISECONDS)
            .readTimeout(7000, TimeUnit.MILLISECONDS)
            .callTimeout(9000, TimeUnit.MILLISECONDS)
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        streamingHttpClient.newBuilder()
            .connectTimeout(1200, TimeUnit.MILLISECONDS)
            .readTimeout(1400, TimeUnit.MILLISECONDS)
            .callTimeout(1800, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val feedCache = ConcurrentHashMap<String, Pair<Long, List<WorldVideoItem>>>()
    private val streamCache = ConcurrentHashMap<String, Pair<Long, List<ResolvedVideoStream>>>()
    private val trackVideoCache = ConcurrentHashMap<String, Pair<Long, Pair<WorldVideoItem, List<ResolvedVideoStream>>>>()
    private val channelListCache = ConcurrentHashMap<String, Pair<Long, List<WorldVideoItem>>>()
    private val userVideoOverrides = ConcurrentHashMap<String, WorldVideoItem>()
    private val failedStreamUrls = ConcurrentHashMap<String, Long>()
    private const val FAILED_STREAM_TTL_MS = 5 * 60 * 1000L
    @Volatile
    private var overridePrefs: SharedPreferences? = null
    private const val FEED_TTL_MS = 90 * 1000L

    fun markStreamUrlFailed(url: String) {
        val clean = url.trim()
        if (clean.isNotBlank()) {
            failedStreamUrls[clean] = System.currentTimeMillis()
        }
    }

    private fun isStreamUrlFailed(url: String): Boolean {
        val ts = failedStreamUrls[url.trim()] ?: return false
        if (System.currentTimeMillis() - ts > FAILED_STREAM_TTL_MS) {
            failedStreamUrls.remove(url.trim())
            return false
        }
        return true
    }
    private const val STREAM_TTL_MS = 4 * 60 * 1000L

    fun init(context: Context) {
        if (overridePrefs == null) {
            val prefs = context.applicationContext.getSharedPreferences("soundloop_video_overrides", Context.MODE_PRIVATE)
            overridePrefs = prefs
            loadUserOverrides(prefs)
        }
    }

    private fun loadUserOverrides(prefs: SharedPreferences) {
        runCatching {
            val raw = prefs.getString("user_video_overrides_json", null) ?: return
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val itemObj = obj.optJSONObject(key) ?: continue
                val item = parseVideoItemFromJson(itemObj)
                if (item != null) {
                    userVideoOverrides[key] = item
                }
            }
        }
    }

    private fun persistUserOverrides() {
        val prefs = overridePrefs ?: return
        backgroundScope.launch {
            runCatching {
                val root = JSONObject()
                userVideoOverrides.forEach { (k, v) ->
                    root.put(k, videoItemToJson(v))
                }
                prefs.edit().putString("user_video_overrides_json", root.toString()).apply()
            }
        }
    }

    fun setTrackVideoOverride(trackKey: String, video: WorldVideoItem) {
        userVideoOverrides[trackKey] = video
        trackVideoCache.remove(trackKey)
        streamCache.remove("${video.source}_${video.videoId}")
        persistUserOverrides()
    }

    fun getTrackVideoOverride(trackKey: String): WorldVideoItem? = userVideoOverrides[trackKey]

    fun clearTrackVideoOverride(trackKey: String) {
        userVideoOverrides.remove(trackKey)
        trackVideoCache.remove(trackKey)
        persistUserOverrides()
    }

    suspend fun searchVideosForSelection(query: String): List<WorldVideoItem> = withContext(Dispatchers.IO) {
        val cleanQ = query.trim()
        if (cleanQ.isBlank()) return@withContext emptyList()
        val pool = LinkedHashMap<String, WorldVideoItem>()
        coroutineScope {
            val ytJob = async {
                runCatching { getVideos(category = "All", searchQuery = cleanQ, forceRefresh = true) }
                    .getOrDefault(emptyList())
            }
            val ytMusicJob = async {
                if (!cleanQ.contains("official", ignoreCase = true) && !cleanQ.contains("video", ignoreCase = true)) {
                    runCatching { getVideos(category = "All", searchQuery = "$cleanQ official video", forceRefresh = true) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }
            val dmJob = async {
                runCatching { searchDailymotionVideos(cleanQ, category = "All", limit = 10) }
                    .getOrDefault(emptyList())
            }
            val all = ytJob.await() + ytMusicJob.await() + dmJob.await()
            for (item in all) {
                val key = "${item.source}_${item.videoId}"
                pool.putIfAbsent(key, item)
            }
        }
        pool.values.toList()
    }

    private fun videoItemToJson(item: WorldVideoItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("videoId", item.videoId)
        put("source", item.source)
        put("title", item.title)
        put("artistOrChannel", item.artistOrChannel)
        put("category", item.category)
        put("durationText", item.durationText)
        put("durationSec", item.durationSec)
        put("viewsText", item.viewsText)
        put("viewCount", item.viewCount)
        put("resolutionLabel", item.resolutionLabel)
        put("thumbnailUrl", item.thumbnailUrl)
        put("isLive", item.isLive)
        put("isVerifiedChannel", item.isVerifiedChannel)
        put("uploadAgeDays", item.uploadAgeDays)
    }

    private fun parseVideoItemFromJson(o: JSONObject): WorldVideoItem? = runCatching {
        val vid = o.optString("videoId", "")
        if (vid.isBlank()) return@runCatching null
        WorldVideoItem(
            id = o.optString("id", "yt_$vid"),
            videoId = vid,
            source = o.optString("source", "YouTube"),
            title = o.optString("title", ""),
            artistOrChannel = o.optString("artistOrChannel", ""),
            category = o.optString("category", "Music Video"),
            durationText = o.optString("durationText", "HD"),
            durationSec = o.optLong("durationSec", 0L),
            viewsText = o.optString("viewsText", ""),
            viewCount = o.optLong("viewCount", 0L),
            resolutionLabel = o.optString("resolutionLabel", "1080p Full HD"),
            thumbnailUrl = o.optString("thumbnailUrl", ""),
            isLive = o.optBoolean("isLive", false),
            isVerifiedChannel = o.optBoolean("isVerifiedChannel", false),
            uploadAgeDays = o.optLong("uploadAgeDays", 0L)
        )
    }.getOrNull()

    private val cachedVisitorData = AtomicReference<String>("")

    private val officialChannelHints = listOf(
        "t-series", "tseries", "zee music", "yrf", "sony music", "saregama",
        "tips official", "speed records", "desi melodies", "dm - desi",
        "white hill", "geet mp3", "vevo", "universal music", "warner music",
        "atlantic records", "republic records", "columbia records", "aditya music",
        "lahari music", "junglee music", "wave music", "bhojpuri", "shemaroo",
        "eros now", "jjust music", "vyrloriginals", "vyr", "sony liv", "panj-aab",
        "times music", "svp", "sonotek", "nav haryanvi", "coke studio", "official",
        "hamaar bhojpuri", "think music", "sun tv", "anand audio", "saga hits"
    )

    private val officialMovieChannelHints = listOf(
        "goldmines", "shemaroo", "rajshri", "ultra", "pen movies", "nh studioz",
        "t-series", "venus", "b4u", "rkd", "aditya movies", "yrf", "dharma",
        "eros now", "wave music", "sony", "zee studios", "zee cinema", "balaji",
        "tips", "saregama", "sun nxt", "disney", "reliance entertainment", "official",
        "cinema", "movies", "films"
    )

    private val unwantedMusicVideoWords = listOf(
        "karaoke", "instrumental", "reaction", "review", "tutorial", "guitar lesson",
        "piano cover", "whatsapp status", "status video", "shorts", "#short", "8d audio",
        "slowed", "reverb", "sped up", "chipmunk", "nightcore", "mashup", "jukebox",
        "non stop", "nonstop", "teaser", "promo", "making of", "behind the scenes",
        "full movie", "hindi dubbed movie", "podcast", "interview", "roast", "vlog"
    )

    private val unwantedMovieNoiseWords = listOf(
        "trailer", "teaser", "promo", "review", "explained", "explanation",
        "summary", "recap", "reaction", "roast", "making of", "interview",
        "comedy scene", "best scene", "climax scene", "whatsapp status", "shorts",
        "#short", "jukebox", "mashup", "audio book", "podcast", "news", "first look"
    )

    private suspend fun OkHttpClient.executeCancellable(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = newCall(request)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) {
                        cont.resume(response)
                    } else {
                        runCatching { response.close() }
                    }
                }
            })
        }

    private fun categoryQuery(category: String): String = when (category) {
        "All" -> "india trending songs official music video"
        "Movies HD" -> "new hindi full movie bollywood official hd"
        "South Movies" -> "south indian hindi dubbed full movie hd goldmines"
        "Trending Worldwide" -> "official music video song hd"
        "Bollywood", "Bollywood HD" -> "bollywood hindi official video song"
        "Punjabi", "Punjabi Beats" -> "punjabi official music video song"
        "South", "South Hits" -> "tamil telugu official video song"
        "Bhojpuri", "Bhojpuri HD" -> "bhojpuri official video song"
        "Haryanvi", "Haryanvi Hits" -> "haryanvi official video song"
        "Pop", "Global Pop" -> "english pop official music video"
        "Concerts", "Live Concerts" -> "live concert full performance music"
        "Chill", "Lo-Fi & Chill" -> "lofi chill beats music"
        "4K", "4K Cinema" -> "4k hdr nature scenic ultra hd"
        "Sports", "Sports Highlights" -> "cricket football highlights match"
        else -> "bollywood hindi official video song"
    }

    private fun categoryDailymotionConfig(category: String): Triple<String?, String, Int> = when (category) {
        // Never combine search= with sort=trending on Dailymotion (returns empty).
        "All" -> Triple("music", "relevance", 2)
        "Movies HD", "South Movies" -> Triple("shortfilms", "relevance", 45)
        "Trending Worldwide" -> Triple("music", "visited-month", 2)
        "Bollywood", "Bollywood HD" -> Triple("music", "relevance", 2)
        "Punjabi", "Punjabi Beats" -> Triple("music", "relevance", 2)
        "South", "South Hits" -> Triple("music", "relevance", 2)
        "Bhojpuri", "Bhojpuri HD" -> Triple("music", "relevance", 2)
        "Haryanvi", "Haryanvi Hits" -> Triple("music", "relevance", 2)
        "Pop", "Global Pop" -> Triple("music", "relevance", 2)
        "Concerts", "Live Concerts" -> Triple("music", "relevance", 3)
        "Chill", "Lo-Fi & Chill" -> Triple("music", "relevance", 2)
        "4K", "4K Cinema" -> Triple("travel", "relevance", 1)
        "Sports", "Sports Highlights" -> Triple("sport", "relevance", 1)
        else -> Triple(null, "relevance", 1)
    }

    private fun isProxyCoolingDown(node: String): Boolean {
        val until = failedProxyNodes[node] ?: return false
        if (System.currentTimeMillis() > until) {
            failedProxyNodes.remove(node)
            return false
        }
        return true
    }

    private fun markProxyFailed(node: String) {
        failedProxyNodes[node] = System.currentTimeMillis() + PROXY_COOLDOWN_MS
    }

    private fun activePipedNodes(): List<String> =
        (livePipedNodes + DEFAULT_PIPED_NODES).distinct().sortedBy { if (isProxyCoolingDown(it)) 1 else 0 }

    private fun activeInvidiousNodes(): List<String> =
        (liveInvidiousNodes + DEFAULT_INVIDIOUS_NODES).distinct().sortedBy { if (isProxyCoolingDown(it)) 1 else 0 }

    private suspend fun ensureLiveRegistriesFresh(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRegistryRefreshMs < REGISTRY_TTL_MS && livePipedNodes.isNotEmpty() && liveInvidiousNodes.isNotEmpty()) return
        lastRegistryRefreshMs = now
        coroutineScope {
            async {
                runCatching {
                    val req = Request.Builder()
                        .url("https://piped-instances.kavin.rocks/")
                        .header("User-Agent", BROWSER_UA)
                        .build()
                    apiClient.executeCancellable(req).use { resp ->
                        if (!resp.isSuccessful) return@use
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        val healthy = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val url = obj.optString("api_url", "").trimEnd('/')
                            if (url.startsWith("https://") && !obj.optBoolean("cdn", false)) {
                                healthy.add(url)
                            }
                        }
                        if (healthy.isNotEmpty()) {
                            val top = healthy.distinct().take(60)
                            livePipedNodes.clear()
                            livePipedNodes.addAll(top)
                            VideoApiDirectory.registerLiveNodes(VideoApiKind.PIPED, top)
                        }
                    }
                }
            }
            async {
                runCatching {
                    val req = Request.Builder()
                        .url("https://api.invidious.io/instances.json?sort_by=health")
                        .header("User-Agent", BROWSER_UA)
                        .build()
                    apiClient.executeCancellable(req).use { resp ->
                        if (!resp.isSuccessful) return@use
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        val healthy = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            val entry = arr.optJSONArray(i) ?: continue
                            val meta = entry.optJSONObject(1) ?: continue
                            if (!meta.optBoolean("api", false)) continue
                            val uri = meta.optString("uri", "").trimEnd('/')
                            if (uri.startsWith("https://")) healthy.add(uri)
                        }
                        if (healthy.isNotEmpty()) {
                            val top = healthy.distinct().take(60)
                            liveInvidiousNodes.clear()
                            liveInvidiousNodes.addAll(top)
                            VideoApiDirectory.registerLiveNodes(VideoApiKind.INVIDIOUS, top)
                        }
                    }
                }
            }
            async {
                runCatching {
                    val req = Request.Builder()
                        .url("https://instances.joinpeertube.org/api/v1/instances?healthy=true&count=80")
                        .header("User-Agent", BROWSER_UA)
                        .build()
                    apiClient.executeCancellable(req).use { resp ->
                        if (!resp.isSuccessful) return@use
                        val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@use
                        val healthy = mutableListOf<String>()
                        for (i in 0 until data.length()) {
                            val obj = data.optJSONObject(i) ?: continue
                            val host = obj.optString("host", "").trim()
                            if (host.isNotBlank() && !host.contains(" ")) {
                                healthy.add("https://$host")
                            }
                        }
                        if (healthy.isNotEmpty()) {
                            VideoApiDirectory.registerLiveNodes(VideoApiKind.PEERTUBE, healthy.distinct().take(80))
                        }
                    }
                }
            }
        }
    }

    /**
     * Fetches real videos & songs from any public YouTube or YouTube Music playlist ID.
     */
    suspend fun fetchPlaylistVideos(playlistId: String): List<WorldVideoItem> = withContext(Dispatchers.IO) {
        val cleanId = playlistId.trim()
        if (cleanId.isBlank()) return@withContext emptyList()
        val browseId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"
        val items = runCatching {
            fetchInnerTubeBrowseVideos(browseId = browseId, params = null, category = "All")
        }.getOrDefault(emptyList())
        if (items.isNotEmpty()) return@withContext items
        // Fallback via Piped playlist endpoint if InnerTube blocks browse
        val pipedNodes = activePipedNodes().take(5)
        for (node in pipedNodes) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("${node.trimEnd('/')}/playlists/$cleanId")
                    .header("User-Agent", BROWSER_UA)
                    .build()
                apiClient.executeCancellable(req).use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<WorldVideoItem>()
                    val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("relatedStreams")
                        ?: return@use emptyList<WorldVideoItem>()
                    val out = mutableListOf<WorldVideoItem>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val url = obj.optString("url", "")
                        val vid = url.substringAfter("v=", "").substringBefore("&").trim()
                        if (vid.length != 11) continue
                        val title = obj.optString("title", "").trim()
                        if (title.isBlank()) continue
                        val dur = obj.optLong("duration", 0L)
                        val views = obj.optLong("views", 0L)
                        out.add(
                            WorldVideoItem(
                                id = "yt_$vid",
                                videoId = vid,
                                source = "YouTube",
                                title = title,
                                artistOrChannel = obj.optString("uploaderName", "YouTube"),
                                category = "All",
                                durationText = if (dur <= 0L) "HD" else formatSec(dur),
                                durationSec = dur,
                                viewsText = formatViews(views),
                                viewCount = views,
                                resolutionLabel = "1080p Full HD",
                                thumbnailUrl = obj.optString("thumbnail", "").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                isVerifiedChannel = obj.optBoolean("uploaderVerified", false)
                            )
                        )
                    }
                    out
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return@withContext found
        }
        emptyList()
    }

    private fun isRealOriginalIndiaSong(item: WorldVideoItem): Boolean {
        if (item.videoId.isBlank() || item.title.isBlank()) return false
        if (item.isLive) return false
        if (item.durationSec in 1L..79L || item.durationSec > 900L) return false
        val lowerTitle = item.title.lowercase(Locale.ROOT)
        if (unwantedMusicVideoWords.any { lowerTitle.contains(it) }) return false
        return true
    }

    private fun isRealOriginalMovie(item: WorldVideoItem): Boolean {
        if (item.videoId.isBlank() || item.title.isBlank()) return false
        if (item.isLive) return false
        // Reject trailers, teasers, shorts, reviews & song clips; accept genuine full-length films (>= 45 min)
        if (item.durationSec in 1L..2699L) return false
        val lowerTitle = item.title.lowercase(Locale.ROOT)
        if (unwantedMovieNoiseWords.any { lowerTitle.contains(it) }) return false
        if (lowerTitle.contains("trailer") || lowerTitle.contains("teaser")) return false
        return true
    }

    private fun viewCountScoreBonus(viewCount: Long): Int {
        if (viewCount <= 0L) return 0
        // Smooth logarithmic scale: 100 views -> ~32, 10K -> ~64, 1M -> ~96, 100M -> ~128, 1B -> ~144
        return (kotlin.math.log10(viewCount.coerceAtLeast(10L).toDouble()) * 16.0).toInt()
    }

    private fun uploadAgeScoreBonus(uploadAgeDays: Long): Int = when {
        uploadAgeDays >= 730L -> 28 // 2+ years old original upload
        uploadAgeDays >= 365L -> 22
        uploadAgeDays >= 90L -> 15
        uploadAgeDays >= 30L -> 10
        uploadAgeDays >= 7L -> 4
        else -> 0
    }

    private val strictVariantRejectWords = listOf(
        "slowed", "reverb", "lofi", "lo-fi", "8d audio", "sped up", "nightcore",
        "chipmunk", "remix", "cover", "karaoke", "instrumental", "unplugged",
        "acoustic", "mashup", "jukebox", "whatsapp status", "status video",
        "reaction", "review", "tutorial", "teaser", "promo", "trailer",
        "lyrical", "lyrics", "ringtone", "ai cover"
    )

    internal fun isStrictSameVideoCandidate(
        original: WorldVideoItem,
        candidate: WorldVideoItem
    ): Boolean {
        if (candidate.videoId == original.videoId && candidate.source == original.source) return true
        val origLow = original.title.lowercase(Locale.ROOT)
        val candLow = candidate.title.lowercase(Locale.ROOT)
        val isMovie = original.durationSec >= 2700L || original.category in MOVIE_CATEGORIES

        if (isMovie && candidate.durationSec in 1L..2399L) return false
        if (!isMovie && candidate.durationSec in 1L..59L) return false
        if (!isMovie && original.durationSec > 60L && candidate.durationSec > 0L) {
            if (kotlin.math.abs(candidate.durationSec - original.durationSec) > 150L) return false
        }

        // Reject slowed+reverb / lofi / remix / cover / lyrical substitutes unless original itself IS one!
        if (!isMovie) {
            for (word in strictVariantRejectWords) {
                if (candLow.contains(word) && !origLow.contains(word)) {
                    return false
                }
            }
        } else {
            for (word in unwantedMovieNoiseWords) {
                if (candLow.contains(word) && !origLow.contains(word)) {
                    return false
                }
            }
        }

        val cleanOrig = cleanSongQueryPart(original.title).lowercase(Locale.ROOT)
        val coreSegment = cleanOrig.substringBefore(" - ").substringBefore("|").trim()
        val coreTokens = coreSegment
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 && it !in genericTitleStopWords }
            .distinct()
        val allTokens = cleanOrig
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 && it !in genericTitleStopWords }
            .distinct()

        // Primary distinctive words of the song/movie title MUST match!
        val primaryWord = (coreTokens.firstOrNull() ?: allTokens.firstOrNull())
        if (!primaryWord.isNullOrBlank() && !candLow.contains(primaryWord)) {
            return false
        }
        val activeTokens = if (coreTokens.isNotEmpty()) coreTokens else allTokens
        if (activeTokens.isEmpty()) return isStrictTitleWordsMatch(original.title, candidate.title)
        val hits = activeTokens.count { candLow.contains(it) }
        val needed = when {
            activeTokens.size == 1 -> 1
            activeTokens.size == 2 -> 2
            else -> kotlin.math.ceil(activeTokens.size * 0.65).toInt().coerceAtLeast(2)
        }
        return hits >= needed
    }

    private fun scoreRealMovieItem(item: WorldVideoItem): Int {
        val lowerTitle = item.title.lowercase(Locale.ROOT)
        val lowerChannel = item.artistOrChannel.lowercase(Locale.ROOT)
        var score = viewCountScoreBonus(item.viewCount) + uploadAgeScoreBonus(item.uploadAgeDays)
        if (item.isVerifiedChannel) score += 45
        if (officialMovieChannelHints.any { lowerChannel.contains(it) }) score += 50
        if (lowerTitle.contains("full movie")) score += 35
        if (lowerTitle.contains("hd") || lowerTitle.contains("1080p") || lowerTitle.contains("4k")) score += 15
        if (item.durationSec >= 5400L) score += 25 // 90+ mins full feature film
        else if (item.durationSec >= 3600L) score += 15
        if (item.source == "YouTube") score += 28
        if (item.viewCount in 1L..999L) score -= 55
        return score
    }

    private fun scoreRealSongVideoItem(item: WorldVideoItem): Int {
        val lowerTitle = item.title.lowercase(Locale.ROOT)
        val lowerChannel = item.artistOrChannel.lowercase(Locale.ROOT)
        var score = viewCountScoreBonus(item.viewCount) + uploadAgeScoreBonus(item.uploadAgeDays)
        if (item.isVerifiedChannel) score += 55
        if (officialChannelHints.any { lowerChannel.contains(it) }) score += 48
        if (lowerTitle.contains("official music video") || lowerTitle.contains("official video")) score += 30
        else if (lowerTitle.contains("full video") || lowerTitle.contains("video song")) score += 20
        if (lowerTitle.contains("lyrical") || lowerTitle.contains("audio song")) score -= 28
        for (bad in listOf("slowed", "reverb", "lofi", "lo-fi", "cover", "remix", "unplugged")) {
            if (lowerTitle.contains(bad)) score -= 65
        }
        if (item.durationSec in 150L..420L) score += 14
        if (item.source == "YouTube") score += 32
        if (item.viewCount in 1L..999L) score -= 65
        return score
    }

    suspend fun getVideos(
        category: String = "Trending Worldwide",
        searchQuery: String = "",
        forceRefresh: Boolean = false
    ): List<WorldVideoItem> = withContext(Dispatchers.IO) {
        val cleanQuery = searchQuery.trim()
        val effectiveQuery = if (cleanQuery.isNotEmpty()) cleanQuery else categoryQuery(category)
        val cacheKey = "${category.lowercase(Locale.ROOT)}|${cleanQuery.lowercase(Locale.ROOT)}"

        if (!forceRefresh) {
            feedCache[cacheKey]?.let { (ts, items) ->
                if (System.currentTimeMillis() - ts < FEED_TTL_MS && items.isNotEmpty()) {
                    return@withContext items
                }
            }
        }

        // "All" tab (when not custom searching): India Trending official HD music videos across YouTube + instant-play Dailymotion HD mirrors
        if (cleanQuery.isEmpty() && category == "All") {
            val blendedFeed = coroutineScope {
                val ytJob = async {
                    runCatching { getIndiaTrendingYouTubeSongs(forceRefresh = forceRefresh) }.getOrDefault(emptyList())
                }
                val dmJob = async {
                    runCatching {
                        searchDailymotionVideos(
                            query = "bollywood hindi official video song hd",
                            category = "All",
                            channel = "music",
                            sort = "relevance",
                            minMinutes = 2,
                            limit = 28
                        )
                    }.getOrDefault(emptyList())
                }
                val dmPunjabiJob = async {
                    runCatching {
                        searchDailymotionVideos(
                            query = "punjabi tamil telugu official video song hd",
                            category = "All",
                            channel = "music",
                            sort = "relevance",
                            minMinutes = 2,
                            limit = 16
                        )
                    }.getOrDefault(emptyList())
                }
                val ytList = ytJob.await()
                val dmList = (dmJob.await() + dmPunjabiJob.await())
                    .distinctBy { it.videoId }
                    .filter { isRealOriginalIndiaSong(it) }
                    .sortedByDescending { scoreRealSongVideoItem(it) }
                // Official verified YouTube music videos FIRST, interleaved with clean official Dailymotion HD uploads
                val merged = LinkedHashMap<String, WorldVideoItem>()
                val maxLen = maxOf(ytList.size, dmList.size)
                for (i in 0 until maxLen) {
                    ytList.getOrNull(i)?.let { merged.putIfAbsent("${it.source}_${it.videoId}", it) }
                    dmList.getOrNull(i)?.let { merged.putIfAbsent("${it.source}_${it.videoId}", it) }
                }
                merged.values.toList()
            }
            if (blendedFeed.isNotEmpty()) {
                feedCache[cacheKey] = System.currentTimeMillis() to blendedFeed
            }
            return@withContext blendedFeed
        }

        val isMovieCategory = cleanQuery.isEmpty() && category in MOVIE_CATEGORIES
        val isSongTab = cleanQuery.isEmpty() && category in setOf(
            "Bollywood HD", "Punjabi Beats", "South Hits", "Bhojpuri HD",
            "Haryanvi Hits", "Trending Worldwide", "Global Pop"
        )

        val secondaryQuery = if (cleanQuery.isEmpty()) {
            when (category) {
                "Movies HD" -> "goldmines bollywood hindi full movie hd official"
                "South Movies" -> "new south hindi dubbed full movie official hd"
                "Bollywood HD" -> "arijit singh bollywood official video song hindi"
                "Punjabi Beats" -> "diljit dosanjh karan aujla punjabi official video song"
                "South Hits" -> "pushpa rrr telugu tamil official video song"
                "Bhojpuri HD" -> "pawan singh khesari lal bhojpuri official video song"
                "Haryanvi Hits" -> "sapna choudhary haryanvi official video song"
                "Global Pop" -> "taylor swift weeknd ed sheeran official music video"
                "Trending Worldwide" -> "new trending hindi punjabi english official video song"
                "Live Concerts" -> "arijit singh coldplay live concert full show"
                "Lo-Fi & Chill" -> "hindi lofi chill beats music"
                "4K Cinema" -> "4k drone nature mountain ocean ultra hd"
                "Sports Highlights" -> "ipl cricket highlights goal football"
                else -> ""
            }
        } else ""

        // Query YouTube InnerTube (gl=IN) + Dailymotion + Odysee (+ PeerTube where relevant) in parallel
        // so every single tab carries real original HD videos & movies!
        val results = coroutineScope {
            val ytPrimaryJob = async {
                runCatching { searchInnerTubeVideos(effectiveQuery, category) }.getOrDefault(emptyList())
            }
            val ytSecondaryJob = async {
                if (secondaryQuery.isNotBlank()) {
                    runCatching { searchInnerTubeVideos(secondaryQuery, category) }.getOrDefault(emptyList())
                } else emptyList()
            }
            val (channel, sortMode, minMinutes) = if (cleanQuery.isNotEmpty()) {
                Triple(null, "relevance", 1)
            } else {
                categoryDailymotionConfig(category)
            }
            val dmPrimaryJob = async {
                runCatching {
                    val primary = searchDailymotionVideos(
                        query = effectiveQuery,
                        category = category,
                        channel = channel,
                        sort = sortMode,
                        minMinutes = minMinutes,
                        limit = 40
                    )
                    if (primary.size >= 12 || isMovieCategory) {
                        if (primary.size >= 8) primary
                        else {
                            val broader = searchDailymotionVideos(
                                query = effectiveQuery,
                                category = category,
                                channel = null,
                                sort = "relevance",
                                minMinutes = if (isMovieCategory) 40 else 1,
                                limit = 30
                            )
                            (primary + broader).distinctBy { it.videoId }
                        }
                    } else {
                        val broader = searchDailymotionVideos(
                            query = effectiveQuery,
                            category = category,
                            channel = null,
                            sort = "relevance",
                            minMinutes = 1,
                            limit = 30
                        )
                        (primary + broader).distinctBy { it.videoId }
                    }
                }.getOrDefault(emptyList())
            }
            val dmSecondaryJob = async {
                if (secondaryQuery.isNotBlank()) {
                    runCatching {
                        searchDailymotionVideos(
                            query = secondaryQuery,
                            category = category,
                            channel = null,
                            sort = if (isMovieCategory) "relevance" else "visited",
                            minMinutes = if (isMovieCategory) 40 else 2,
                            limit = 25
                        )
                    }.getOrDefault(emptyList())
                } else emptyList()
            }
            val odyseeJob = async {
                runCatching { searchOdyseeVideos(effectiveQuery, category, limit = 16) }
                    .getOrDefault(emptyList())
            }
            val peertubeJob = async {
                if (category == "4K Cinema" || category == "Global Pop" || category == "Live Concerts" || cleanQuery.isNotEmpty()) {
                    runCatching { searchPeerTubeVideos(effectiveQuery, category, limit = 10) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }

            val archiveJob = async {
                if (isMovieCategory || category == "Live Concerts" || category == "4K Cinema" || cleanQuery.isNotEmpty()) {
                    runCatching {
                        searchInternetArchiveVideos(effectiveQuery, category, isMovie = isMovieCategory, limit = 10)
                    }.getOrDefault(emptyList())
                } else emptyList()
            }
            val vimeoJob = async {
                if (category == "4K Cinema" || category == "Global Pop" || category == "Live Concerts" || cleanQuery.isNotEmpty()) {
                    runCatching { searchVimeoPublicVideos(effectiveQuery, category, limit = 8) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }

            val rawYt = (ytPrimaryJob.await() + ytSecondaryJob.await()).distinctBy { it.videoId }
            val rawDmAll = (dmPrimaryJob.await() + dmSecondaryJob.await()).distinctBy { it.videoId }
            // Strip spammy 21-view reuploads on Dailymotion whenever high-view videos exist
            val dmHighViews = rawDmAll.filter { it.viewCount >= 1_500L }
            val rawDm = if (dmHighViews.size >= 4 || rawYt.isNotEmpty()) dmHighViews else rawDmAll
            val rawOdy = odyseeJob.await()
            val rawPt = peertubeJob.await()
            val rawArch = archiveJob.await()
            val rawVimeo = vimeoJob.await()

            val queryLow = cleanQuery.lowercase(Locale.ROOT)
            fun isOriginalSearchClean(item: WorldVideoItem): Boolean {
                if (item.videoId.isBlank() || item.title.isBlank() || item.isLive) return false
                val tLow = item.title.lowercase(Locale.ROOT)
                return strictVariantRejectWords.none { w -> tLow.contains(w) && !queryLow.contains(w) }
            }

            val ytList = when {
                isMovieCategory -> rawYt.filter { isRealOriginalMovie(it) }.sortedByDescending { scoreRealMovieItem(it) }
                isSongTab -> rawYt.filter { isRealOriginalIndiaSong(it) }.sortedByDescending { scoreRealSongVideoItem(it) }
                cleanQuery.isNotEmpty() -> rawYt.filter { isOriginalSearchClean(it) }.ifEmpty { rawYt }
                    .sortedByDescending { scoreRealSongVideoItem(it) }
                else -> rawYt.filter { isRealOriginalIndiaSong(it) }.ifEmpty { rawYt }
                    .sortedByDescending { scoreRealSongVideoItem(it) }
            }
            val dmList = when {
                isMovieCategory -> rawDm.filter { isRealOriginalMovie(it) }.sortedByDescending { scoreRealMovieItem(it) }
                isSongTab -> rawDm.filter { isRealOriginalIndiaSong(it) }.sortedByDescending { scoreRealSongVideoItem(it) }
                cleanQuery.isNotEmpty() -> rawDm.filter { isOriginalSearchClean(it) }.ifEmpty { rawDm }
                    .sortedByDescending { scoreRealSongVideoItem(it) }
                else -> rawDm.filter { isRealOriginalIndiaSong(it) }.ifEmpty { rawDm }
                    .sortedByDescending { scoreRealSongVideoItem(it) }
            }
            val odyList = when {
                isMovieCategory -> rawOdy.filter { isRealOriginalMovie(it) }
                isSongTab -> rawOdy.filter { isRealOriginalIndiaSong(it) }
                else -> rawOdy
            }
            val ptList = when {
                isMovieCategory -> rawPt.filter { isRealOriginalMovie(it) }
                isSongTab -> rawPt.filter { isRealOriginalIndiaSong(it) }
                else -> rawPt
            }
            val archList = when {
                isMovieCategory -> rawArch.filter { isRealOriginalMovie(it) }
                else -> rawArch
            }

            val merged = LinkedHashMap<String, WorldVideoItem>()
            if (isMovieCategory) {
                val buckets = listOf(ytList, archList, dmList, odyList)
                val maxLen = buckets.maxOfOrNull { it.size } ?: 0
                for (i in 0 until maxLen) {
                    for (b in buckets) {
                        val item = b.getOrNull(i) ?: continue
                        merged.putIfAbsent("${item.source}_${item.videoId}", item)
                    }
                }
            } else {
                // Prioritize official YouTube videos FIRST across all tabs & searches, interleaved cleanly with Dailymotion HD/Odysee
                val buckets = listOf(ytList, dmList, odyList, archList, rawVimeo, ptList)
                val maxLen = buckets.maxOfOrNull { it.size } ?: 0
                for (i in 0 until maxLen) {
                    for (b in buckets) {
                        val item = b.getOrNull(i) ?: continue
                        merged.putIfAbsent("${item.source}_${item.videoId}", item)
                    }
                }
            }
            merged.values.toList()
        }

        val finalResults = if (results.isNotEmpty()) {
            results
        } else {
            backgroundScope.launch { runCatching { ensureLiveRegistriesFresh() } }
            coroutineScope {
                val pipedJob = async {
                    raceNodesForSearch(activePipedNodes().take(3)) { base ->
                        searchPipedVideos(base, effectiveQuery, category)
                    }
                }
                val invJob = async {
                    raceNodesForSearch(activeInvidiousNodes().take(3)) { base ->
                        searchInvidiousVideos(base, effectiveQuery, category)
                    }
                }
                val merged = LinkedHashMap<String, WorldVideoItem>()
                for (list in listOf(pipedJob.await(), invJob.await())) {
                    for (item in list) {
                        if (item.videoId.isBlank() || item.title.isBlank()) continue
                        if (isMovieCategory && !isRealOriginalMovie(item)) continue
                        merged.putIfAbsent("yt_${item.videoId}", item)
                    }
                }
                merged.values.toList()
            }
        }

        if (finalResults.isNotEmpty()) {
            feedCache[cacheKey] = System.currentTimeMillis() to finalResults
        }
        finalResults
    }

    /**
     * Strictly fetches ONLY India Trending all-song YouTube HD official music videos:
     * 1) YouTube India Trending Music Chart (FEtrending music + FEmusic_trending, gl=IN)
     * 2) Parallel YouTube InnerTube (gl=IN) official song searches across Hindi/Bollywood, Punjabi,
     *    South (Telugu/Tamil), Bhojpuri, Haryanvi & Indian Pop.
     * Filters out shorts, status clips, trailers, karaoke, reactions, podcasts & multi-hour jukeboxes.
     */
    suspend fun getIndiaTrendingYouTubeSongs(
        forceRefresh: Boolean = false
    ): List<WorldVideoItem> = withContext(Dispatchers.IO) {
        val cacheKey = "__india_trending_yt_songs__"
        if (!forceRefresh) {
            feedCache[cacheKey]?.let { (ts, items) ->
                if (System.currentTimeMillis() - ts < FEED_TTL_MS && items.isNotEmpty()) {
                    return@withContext items
                }
            }
        }

        val indiaQueries = listOf(
            "trending hindi songs india official music video",
            "new bollywood video song t-series zee music official",
            "trending punjabi official music video song",
            "trending telugu tamil official video song",
            "trending bhojpuri official video song",
            "trending haryanvi official video song"
        )

        val buckets = coroutineScope {
            val chartBrowseJob = async {
                runCatching {
                    fetchInnerTubeBrowseVideos(
                        browseId = "FEtrending",
                        params = "4gINGgt5dG1hX2NoYXJ0cw==",
                        category = "All"
                    )
                }.getOrDefault(emptyList())
            }
            val topIndiaChartPlaylistJob = async {
                runCatching {
                    fetchInnerTubeBrowseVideos(
                        browseId = "VLPL4fGSI1pDJn4pTWyM3t61lISZvu_7r65H",
                        params = null,
                        category = "All"
                    )
                }.getOrDefault(emptyList())
            }
            val musicTrendingBrowseJob = async {
                runCatching {
                    fetchInnerTubeBrowseVideos(
                        browseId = "FEmusic_trending",
                        params = null,
                        category = "All"
                    )
                }.getOrDefault(emptyList())
            }
            val searchJobs = indiaQueries.map { q ->
                async {
                    runCatching { searchInnerTubeVideos(q, "All") }.getOrDefault(emptyList())
                }
            }
            listOf(
                chartBrowseJob.await(),
                topIndiaChartPlaylistJob.await(),
                musicTrendingBrowseJob.await()
            ) + searchJobs.map { it.await() }
        }

        val merged = LinkedHashMap<String, WorldVideoItem>()
        // Put India Trending Music chart hits FIRST, then interleave across Hindi/Punjabi/South/Bhojpuri/Haryanvi
        val filteredBuckets = buckets.map { list ->
            list.filter { isRealOriginalIndiaSong(it) }
                .sortedByDescending { scoreRealSongVideoItem(it) }
        }

        filteredBuckets.take(3).forEach { chartList ->
            chartList.forEach { item ->
                merged.putIfAbsent(item.videoId, item)
            }
        }
        val langBuckets = filteredBuckets.drop(3)
        val maxLen = langBuckets.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxLen) {
            for (b in langBuckets) {
                val item = b.getOrNull(i) ?: continue
                merged.putIfAbsent(item.videoId, item)
            }
        }

        // If InnerTube endpoints didn't return anything (extreme ISP edge case), pull via Piped/Invidious IN nodes
        if (merged.isEmpty()) {
            backgroundScope.launch { runCatching { ensureLiveRegistriesFresh() } }
            val fallbackYt = coroutineScope {
                val queries = listOf(
                    "india trending hindi bollywood official music video",
                    "punjabi bhojpuri south trending official video song"
                )
                queries.map { q ->
                    async {
                        val piped = raceNodesForSearch(activePipedNodes().take(4)) { base ->
                            searchPipedVideos(base, q, "All")
                        }
                        if (piped.isNotEmpty()) piped
                        else raceNodesForSearch(activeInvidiousNodes().take(4)) { base ->
                            searchInvidiousVideos(base, q, "All")
                        }
                    }
                }.flatMap { it.await() }
            }
            fallbackYt.filter { isRealOriginalIndiaSong(it) }
                .forEach { merged.putIfAbsent(it.videoId, it) }
        }

        val result = merged.values.toList()
        if (result.isNotEmpty()) {
            feedCache[cacheKey] = System.currentTimeMillis() to result
        }
        result
    }

    /**
     * Quietly warms the default "All" tab (India Trending YouTube HD song videos) and top 6
     * playable streams so opening Videos starts smoothly on the first tap.
     */
    fun warmDefaultFeedInBackground() {
        backgroundScope.launch {
            launch { runCatching { ensureLiveRegistriesFresh() } }
            runCatching {
                val all = getIndiaTrendingYouTubeSongs(forceRefresh = false)
                all.take(6).forEach { item ->
                    launch { runCatching { resolvePlayableStreams(item, allowTitleFallback = false) } }
                }
            }
        }
    }

    /**
     * Discovers every channel and platform where this exact song/movie/video is uploaded,
     * keeping the verified original earliest/most-viewed YouTube channel first, followed by
     * alternate official YouTube uploads and clean matching Dailymotion/Odysee/PeerTube/Archive/Vimeo uploads.
     * Strictly rejects slowed+reverb / lofi / remix / cover / lyrical mismatches!
     */
    suspend fun findChannelsForVideo(item: WorldVideoItem): List<WorldVideoItem> = withContext(Dispatchers.IO) {
        val cleanTitle = cleanSongQueryPart(item.title).ifBlank { item.title.trim() }
        if (cleanTitle.isBlank()) return@withContext listOf(item)
        val isMovie = item.durationSec >= 2700L || item.category in MOVIE_CATEGORIES
        val cacheKey = "${cleanTitle.lowercase(Locale.ROOT)}|${if (isMovie) "mov" else "vid"}"
        channelListCache[cacheKey]?.let { (ts, list) ->
            if (System.currentTimeMillis() - ts < FEED_TTL_MS && list.isNotEmpty()) {
                val withCur = buildList {
                    val hasCur = list.any { it.videoId == item.videoId && it.source == item.source }
                    if (!hasCur) add(item)
                    addAll(list)
                }
                return@withContext withCur
            }
        }

        val ytQuery = if (isMovie) "$cleanTitle full movie" else "$cleanTitle official video"
        val collected = coroutineScope {
            val ytJob = async {
                runCatching { searchInnerTubeVideos(ytQuery, item.category) }.getOrDefault(emptyList())
            }
            val dmJob = async {
                runCatching {
                    searchDailymotionVideos(
                        query = cleanTitle,
                        category = item.category,
                        minMinutes = if (isMovie) 40 else 1,
                        limit = 14
                    )
                }.getOrDefault(emptyList())
            }
            val odyJob = async {
                runCatching { searchOdyseeVideos(cleanTitle, item.category, limit = 8) }
                    .getOrDefault(emptyList())
            }
            val ptJob = async {
                runCatching { searchPeerTubeVideos(cleanTitle, item.category, limit = 6) }
                    .getOrDefault(emptyList())
            }
            val archJob = async {
                if (isMovie) {
                    runCatching { searchInternetArchiveVideos(cleanTitle, item.category, isMovie = true, limit = 6) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }
            val vimeoJob = async {
                if (!isMovie) {
                    runCatching { searchVimeoPublicVideos(cleanTitle, item.category, limit = 5) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }
            ytJob.await() + dmJob.await() + odyJob.await() + ptJob.await() + archJob.await() + vimeoJob.await()
        }

        val map = LinkedHashMap<String, WorldVideoItem>()
        map["${item.source}_${item.videoId}"] = item
        collected.filter { isStrictSameVideoCandidate(item, it) }.forEach { cand ->
            map.putIfAbsent("${cand.source}_${cand.videoId}", cand)
        }

        val sorted = map.values.sortedByDescending { cand ->
            if (isMovie) scoreRealMovieItem(cand) else scoreRealSongVideoItem(cand)
        }
        if (sorted.isNotEmpty()) {
            channelListCache[cacheKey] = System.currentTimeMillis() to sorted
        }
        sorted
    }

    /**
     * Rescue resolver used ONLY if every mirror of the requested video itself fails to play.
     * Returns BOTH the strictly-matched replacement [WorldVideoItem] (never slowed/reverb/lofi/cover)
     * AND its playable streams so the UI always updates title & channel honestly.
     */
    suspend fun resolveFallbackStreamsByTitle(
        item: WorldVideoItem,
        excludeIds: Set<String> = emptySet()
    ): Pair<WorldVideoItem, List<ResolvedVideoStream>>? = withContext(Dispatchers.IO) {
        if (item.title.isBlank()) return@withContext null
        val isMovie = item.durationSec >= 2700L || item.category in MOVIE_CATEGORIES
        val dmMinMins = if (isMovie) 40 else 1
        val titleParts = item.title
            .split(Regex("\\s*\\|\\s*|\\s+-\\s+|\\s+–\\s+"))
            .map { cleanSongQueryPart(it) }
            .filter { it.length >= 2 }
        val coreTitle = titleParts.firstOrNull()
            ?: cleanSongQueryPart(item.title).ifBlank { item.title }
        val contextHint = titleParts.getOrNull(1)
            ?.takeIf { !it.equals(coreTitle, ignoreCase = true) && it.length in 3..26 }
        val richQuery = if (contextHint != null) "$coreTitle $contextHint" else coreTitle
        val shortChannel = item.artistOrChannel
            .replace("Official", "", ignoreCase = true)
            .replace("VEVO", "", ignoreCase = true)
            .trim()
        val ytQuery = if (isMovie) "$richQuery full movie" else "$richQuery official video"
        val combinedResults = coroutineScope {
            val dmJob = async {
                runCatching {
                    searchDailymotionVideos(
                        query = richQuery,
                        category = item.category,
                        minMinutes = dmMinMins,
                        limit = 18
                    )
                }.getOrDefault(emptyList())
            }
            val dmCoreJob = async {
                if (richQuery != coreTitle) {
                    runCatching {
                        searchDailymotionVideos(
                            query = coreTitle,
                            category = item.category,
                            minMinutes = dmMinMins,
                            limit = 16
                        )
                    }.getOrDefault(emptyList())
                } else emptyList()
            }
            val dmArtistJob = async {
                if (shortChannel.length >= 3 && !shortChannel.equals("Dailymotion", ignoreCase = true) && !shortChannel.equals("YouTube", ignoreCase = true)) {
                    runCatching {
                        searchDailymotionVideos(
                            query = "$coreTitle $shortChannel",
                            category = item.category,
                            minMinutes = dmMinMins,
                            limit = 12
                        )
                    }.getOrDefault(emptyList())
                } else emptyList()
            }
            val odyJob = async {
                runCatching { searchOdyseeVideos(richQuery, item.category, limit = 12) }
                    .getOrDefault(emptyList())
            }
            val ytJob = async {
                runCatching { searchInnerTubeVideos(ytQuery, item.category) }
                    .getOrDefault(emptyList())
            }
            val archJob = async {
                if (isMovie) {
                    runCatching { searchInternetArchiveVideos(coreTitle, item.category, isMovie = true, limit = 6) }
                        .getOrDefault(emptyList())
                } else emptyList()
            }
            val ptJob = async {
                runCatching { searchPeerTubeVideos(richQuery, item.category, limit = 10) }
                    .getOrDefault(emptyList())
            }
            dmArtistJob.await() + dmJob.await() + dmCoreJob.await() + odyJob.await() + ytJob.await() + archJob.await() + ptJob.await()
        }

        val allPool = combinedResults
            .filter { "${it.source}:${it.videoId}" !in excludeIds && it.videoId != item.videoId }
            .distinctBy { "${it.source}:${it.videoId}" }

        // 1) Prefer strict exact matches FIRST
        val strictMatches = allPool.filter { isStrictSameVideoCandidate(item, it) }
        // 2) Clean official-label primary-title matches ONLY (never swap to unrelated/fake/remix videos)
        val cleanCoreMatches = allPool.filter { cand ->
            val candLow = cand.title.lowercase(Locale.ROOT)
            val origLow = item.title.lowercase(Locale.ROOT)
            val badFree = strictVariantRejectWords
                .none { w -> candLow.contains(w) && !origLow.contains(w) }
            val durOk = if (isMovie) cand.durationSec !in 1L..2399L else (cand.durationSec == 0L || item.durationSec == 0L || kotlin.math.abs(cand.durationSec - item.durationSec) <= 150L)
            badFree && durOk && isStrictTitleWordsMatch(item.title, cand.title)
        }
        val rescuePool = (strictMatches + cleanCoreMatches)
            .distinctBy { "${it.source}:${it.videoId}" }

        // Prioritize YouTube official uploads FIRST, then verified Dailymotion/Odysee mirrors of the exact same video
        val ordered = rescuePool
            .sortedByDescending { cand ->
                val base = if (isMovie) scoreRealMovieItem(cand) else scoreRealSongVideoItem(cand)
                val hintBonus = if (contextHint != null && cand.title.contains(contextHint, ignoreCase = true)) 25 else 0
                val strictBonus = if (cand in strictMatches) 45 else 0
                val ytBonus = if (cand.source == "YouTube") 20 else 0
                base + hintBonus + strictBonus + ytBonus
            }
            .take(12)

        // Probe candidates in parallel batches of 4 for 4x faster <1.5s recovery!
        for (wave in ordered.chunked(4)) {
            val waveResults = coroutineScope {
                wave.map { cand ->
                    async {
                        val streams = runCatching {
                            resolvePlayableStreams(cand, allowTitleFallback = false)
                        }.getOrDefault(emptyList())
                        val verifiedOnly = streams.filter { it.isVerified }
                        if (verifiedOnly.isNotEmpty()) cand to verifiedOnly else null
                    }
                }.mapNotNull { it.await() }
            }
            if (waveResults.isNotEmpty()) {
                return@withContext waveResults.first()
            }
        }
        null
    }

    fun invalidateStreamCache(item: WorldVideoItem) {
        streamCache.remove("${item.source}_${item.videoId}")
    }

    /**
     * Resolves and HTTP-probes real playable HD/Full HD streams across YouTube InnerTube,
     * Watch HTML, Cobalt, Piped, Invidious, Dailymotion, Odysee, PeerTube, Internet Archive & Vimeo.
     * Notice: [allowTitleFallback] defaults to false so selecting a specific video or channel ALWAYS
     * plays that exact video's real stream rather than silently swapping to another upload.
     */
    suspend fun resolvePlayableStreams(
        item: WorldVideoItem,
        allowTitleFallback: Boolean = false
    ): List<ResolvedVideoStream> = withContext(Dispatchers.IO) {
        val cacheKey = "${item.source}_${item.videoId}"
        streamCache[cacheKey]?.let { (ts, streams) ->
            if (System.currentTimeMillis() - ts < STREAM_TTL_MS && streams.isNotEmpty()) {
                return@withContext streams
            }
        }

        val resultStreams: List<ResolvedVideoStream> = when (item.source) {
            "Dailymotion" -> {
                val dmStreams = resolveDailymotionStreams(item.videoId)
                if (dmStreams.isNotEmpty()) {
                    dmStreams.map { it.copy(isVerified = true) }
                } else if (allowTitleFallback && item.title.isNotBlank()) {
                    resolveCrossPlatformRescueStreams(item)
                } else emptyList()
            }
            "Odysee" -> {
                val odyStreams = resolveOdyseeStreams(item.videoId)
                if (odyStreams.isNotEmpty()) {
                    odyStreams.map { it.copy(isVerified = true) }
                } else if (allowTitleFallback && item.title.isNotBlank()) {
                    resolveCrossPlatformRescueStreams(item)
                } else emptyList()
            }
            "PeerTube" -> {
                val pt = resolvePeerTubeStreams(item.videoId).map { it.copy(isVerified = true) }
                if (pt.isNotEmpty()) pt
                else if (allowTitleFallback && item.title.isNotBlank()) resolveCrossPlatformRescueStreams(item)
                else emptyList()
            }
            "Archive" -> {
                val arch = resolveInternetArchiveStreams(item.videoId)
                if (arch.isNotEmpty()) arch
                else if (allowTitleFallback && item.title.isNotBlank()) resolveCrossPlatformRescueStreams(item)
                else emptyList()
            }
            "Vimeo" -> {
                val vim = resolveVimeoStreams(item.videoId)
                if (vim.isNotEmpty()) vim
                else if (allowTitleFallback && item.title.isNotBlank()) resolveCrossPlatformRescueStreams(item)
                else emptyList()
            }
            else -> {
                val ytCandidates = resolveYoutubeVideoStreams(item.videoId)
                if (ytCandidates.isNotEmpty()) {
                    val rankedYt = rankStreams(ytCandidates)
                    verifyTopStreams(rankedYt)
                } else if (item.title.isNotBlank()) {
                    // Only fetch cross-platform rescue streams if YouTube returned 0 streams
                    val rescueStreams = resolveCrossPlatformRescueStreams(item, strictOnly = !allowTitleFallback)
                    rankStreams(rescueStreams)
                } else {
                    emptyList()
                }
            }
        }

        if (resultStreams.isNotEmpty()) {
            streamCache[cacheKey] = System.currentTimeMillis() to resultStreams
        }
        resultStreams
    }

    private val genericTitleStopWords = setOf(
        "song", "songs", "video", "videos", "official", "full", "music", "audio",
        "hindi", "punjabi", "tamil", "telugu", "bhojpuri", "haryanvi", "english",
        "new", "latest", "best", "top", "superhit", "hit", "hits", "hd", "4k", "1080p",
        "720p", "uhd", "movie", "movies", "film", "films", "dubbed", "track", "title",
        "feat", "from", "the", "and", "with", "for", "you", "love", "dil", "mere", "meri",
        "tera", "teri", "mein", "hai", "hain", "tum", "hum", "live", "original", "version"
    )

    private fun extractDistinctiveTokens(rawTitle: String): List<String> =
        cleanSongQueryPart(rawTitle)
            .lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 && it !in genericTitleStopWords }
            .distinct()

    private fun isStrictTitleWordsMatch(originalTitle: String, candidateTitle: String): Boolean {
        val candLow = candidateTitle.lowercase(Locale.ROOT)
        // Extract the primary song/video title segment BEFORE actor/credit pipes ("Darshana | Hridayam | Pranav | ...")
        val primarySegment = originalTitle
            .split(Regex("\\s*\\|\\s*|\\s+-\\s+|\\s+–\\s+"))
            .map { cleanSongQueryPart(it) }
            .firstOrNull { it.length >= 2 }
            ?: originalTitle
        val primaryTokens = extractDistinctiveTokens(primarySegment)
        if (primaryTokens.isNotEmpty()) {
            val pHits = primaryTokens.count { candLow.contains(it) }
            val pNeeded = when {
                primaryTokens.size == 1 -> 1
                primaryTokens.size == 2 -> 2
                else -> kotlin.math.ceil(primaryTokens.size * 0.65).toInt().coerceAtLeast(2)
            }
            if (pHits >= pNeeded) return true
        }
        val tokens = extractDistinctiveTokens(originalTitle)
        if (tokens.isEmpty()) {
            val rawTokens = cleanSongQueryPart(primarySegment)
                .lowercase(Locale.ROOT)
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= 2 }
                .distinct()
            if (rawTokens.isEmpty()) return false
            val hits = rawTokens.count { candLow.contains(it) }
            return hits >= rawTokens.size.coerceAtMost(2)
        }
        val hits = tokens.count { candLow.contains(it) }
        val needed = when {
            tokens.size == 1 -> 1
            tokens.size == 2 -> 2
            tokens.size <= 4 -> 2
            else -> kotlin.math.ceil(tokens.size * 0.5).toInt().coerceAtLeast(2)
        }
        return hits >= needed
    }

    private fun isRelaxedMatchCandidate(original: WorldVideoItem, candidate: WorldVideoItem): Boolean {
        val origLow = original.title.lowercase(Locale.ROOT)
        val candLow = candidate.title.lowercase(Locale.ROOT)
        val isMovie = original.durationSec >= 2700L || original.category in MOVIE_CATEGORIES
        if (isMovie && candidate.durationSec in 1L..2399L) return false
        if (!isMovie && candidate.durationSec in 1L..59L) return false
        if (!isMovie && original.durationSec > 60L && candidate.durationSec > 0L) {
            if (kotlin.math.abs(candidate.durationSec - original.durationSec) > 120L) return false
        }
        for (word in strictVariantRejectWords) {
            if (candLow.contains(word) && !origLow.contains(word)) return false
        }
        return isStrictTitleWordsMatch(original.title, candidate.title)
    }

    private suspend fun resolveCrossPlatformRescueStreams(
        item: WorldVideoItem,
        strictOnly: Boolean = false
    ): List<ResolvedVideoStream> =
        coroutineScope {
            val isMovie = item.durationSec >= 2700L || item.category in MOVIE_CATEGORIES
            val cleanTitle = cleanSongQueryPart(item.title).ifBlank { item.title }
            val dmJob = async {
                val rawDm = runCatching {
                    searchDailymotionVideos(
                        query = cleanTitle,
                        category = item.category,
                        minMinutes = if (isMovie) 40 else 1,
                        limit = 12
                    )
                }.getOrDefault(emptyList()).filter { it.videoId != item.videoId }
                val strict = rawDm.filter { isStrictSameVideoCandidate(item, it) }
                val chosen = if (strict.isNotEmpty() || strictOnly) strict else rawDm.filter { isRelaxedMatchCandidate(item, it) }
                chosen.sortedByDescending { if (isMovie) scoreRealMovieItem(it) else scoreRealSongVideoItem(it) }
                    .take(3)
                    .flatMap { resolveDailymotionStreams(it.videoId) }
            }
            val odyJob = async {
                val rawOdy = runCatching { searchOdyseeVideos(cleanTitle, item.category, limit = 8) }
                    .getOrDefault(emptyList()).filter { it.videoId != item.videoId }
                val strict = rawOdy.filter { isStrictSameVideoCandidate(item, it) }
                val chosen = if (strict.isNotEmpty() || strictOnly) strict else rawOdy.filter { isRelaxedMatchCandidate(item, it) }
                chosen.take(2)
                    .flatMap { resolveOdyseeStreams(it.videoId) }
            }
            val ptJob = async {
                val rawPt = runCatching { searchPeerTubeVideos(cleanTitle, item.category, limit = 8) }
                    .getOrDefault(emptyList())
                val strict = rawPt.filter { isStrictSameVideoCandidate(item, it) }
                val chosen = if (strict.isNotEmpty() || strictOnly) strict else rawPt.filter { isRelaxedMatchCandidate(item, it) }
                chosen.take(2)
                    .flatMap { resolvePeerTubeStreams(it.videoId) }
            }
            val archJob = async {
                if (isMovie || item.category == "Live Concerts" || item.category == "4K Cinema") {
                    runCatching { searchInternetArchiveVideos(cleanTitle, item.category, isMovie = isMovie, limit = 5) }
                        .getOrDefault(emptyList())
                        .filter { isStrictSameVideoCandidate(item, it) || (!strictOnly && isRelaxedMatchCandidate(item, it)) }
                        .take(2)
                        .flatMap { resolveInternetArchiveStreams(it.videoId) }
                } else emptyList()
            }
            val wikiJob = async {
                runCatching { searchWikimediaVideoStreams(cleanTitle, limit = 3) }.getOrDefault(emptyList())
            }
            val streams = dmJob.await() + odyJob.await() + ptJob.await() + archJob.await() + wikiJob.await()
            streams.distinctBy { "${it.url}|${it.audioUrl.orEmpty()}" }
        }

    /**
     * Lightweight background warmer so tapping the top visible video starts in <500ms!
     */
    suspend fun prewarmVideo(item: WorldVideoItem) {
        withContext(Dispatchers.IO) {
            runCatching {
                val streams = resolvePlayableStreams(item, allowTitleFallback = false)
                if (streams.isEmpty()) {
                    resolveFallbackStreamsByTitle(item)
                }
            }
        }
    }

    /**
     * Quietly warms up to [maxConcurrent] feed videos in parallel without saturating mobile bandwidth.
     */
    fun smartPrewarmBatch(items: List<WorldVideoItem>, maxConcurrent: Int = 3) {
        if (items.isEmpty()) return
        backgroundScope.launch {
            val sem = Semaphore(maxConcurrent)
            coroutineScope {
                items.forEach { v ->
                    launch {
                        sem.withPermit {
                            prewarmVideo(v)
                        }
                    }
                }
            }
        }
    }

    /**
     * Searches & resolves the REAL ORIGINAL official HD music video for a playing Track.
     * Filters out karaoke/cover/remix/shorts/reaction clips unless the Track itself is one.
     */
    private val noiseBracketRegex = Regex("\\([^)]*(from|feat|ft\\.|official|audio|video|remix|version|hd|4k|lyrics|full)[^)]*\\)|\\[[^]]*]", RegexOption.IGNORE_CASE)
    private val noiseSuffixRegex = Regex("\\s*[-–|]\\s*(official.*|full.*|audio.*|lyric.*|hd.*|4k.*|t-series.*|zee music.*|sony music.*|saregama.*|yrf.*)$", RegexOption.IGNORE_CASE)

    private fun cleanSongQueryPart(raw: String): String =
        raw.replace(noiseBracketRegex, " ")
            .replace(noiseSuffixRegex, " ")
            .replace(Regex("\\s*\\|.*$"), " ")
            .replace(Regex("[:;,]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /**
     * Quietly resolves & caches the currently playing song's official HD music video in the
     * background so tapping the Video icon in Now Playing starts instantly.
     */
    private val youtubeIdExactRegex = Regex("^[A-Za-z0-9_-]{11}$")
    private val youtubeUrlIdRegex = Regex("(?:youtube\\.com/watch\\?v=|youtu\\.be/|yt_stream://|youtube\\.com/shorts/)([A-Za-z0-9_-]{11})")

    private fun extractDirectYoutubeId(track: Track): String? {
        val rawId = track.id.trim()
        val stripped = rawId.removePrefix("yt_").removePrefix("youtube_")
        if (youtubeIdExactRegex.matches(stripped) &&
            (rawId.startsWith("yt_") || rawId.startsWith("youtube_"))
        ) {
            return stripped
        }
        youtubeUrlIdRegex.find(track.streamUrl)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    private fun trackCacheKey(track: Track): String =
        track.id.ifBlank { "${track.title}|${track.artist}".lowercase(Locale.ROOT) }

    /** Synchronously peek the already-resolved official video for instant 0ms launch. */
    fun peekCachedVideoForTrack(track: Track): Pair<WorldVideoItem, List<ResolvedVideoStream>>? {
        val key = trackCacheKey(track)
        val entry = trackVideoCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first >= STREAM_TTL_MS) return null
        val alive = entry.second.second.filterNot { isStreamUrlFailed(it.url) }
        if (alive.isEmpty()) return null
        return entry.second.first to alive
    }

    fun isVideoPrewarmed(track: Track): Boolean = peekCachedVideoForTrack(track) != null

    fun prewarmVideoForTrack(track: Track) {
        if (track.title.isBlank()) return
        if (isVideoPrewarmed(track)) return
        backgroundScope.launch {
            runCatching { findAndResolveVideoForTrack(track) }
        }
    }

    /**
     * Ultra-fast universal music video finder for ANY song (Bollywood, Bhojpuri, Haryanvi,
     * Punjabi, South, 90s, Indie, Global Pop):
     * 1) Checks user override & in-memory cache for instant 0ms start.
     * 2) Fast-paths directly if the track already carries a YouTube video ID.
     * 3) Runs 2-3 razor-sharp official queries + Dailymotion direct IN PARALLEL (no bandwidth saturation).
     * 4) Races the top matched candidates IN PARALLEL so the very first verified HD stream wins immediately.
     */
    suspend fun checkYoutubeOEmbedPlayable(videoId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) return@withContext false
        runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$cleanId&format=json")
                .header("User-Agent", MWEB_UA)
                .build()
            probeClient.executeCancellable(req).use { resp ->
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun findAndResolveVideoForTrack(
        track: Track,
        excludeVideoIds: Set<String> = emptySet()
    ): Pair<WorldVideoItem, List<ResolvedVideoStream>>? =
        withContext(Dispatchers.IO) {
            val cacheKey = track.id.ifBlank { "${track.title}|${track.artist}".lowercase(Locale.ROOT) }
            val userOverride = getTrackVideoOverride(cacheKey)
            if (userOverride != null && userOverride.videoId !in excludeVideoIds) {
                val streams = resolvePlayableStreams(userOverride, allowTitleFallback = false)
                if (streams.isNotEmpty()) {
                    val enriched = userOverride to streams
                    trackVideoCache[cacheKey] = System.currentTimeMillis() to enriched
                    return@withContext enriched
                }
            }
            if (excludeVideoIds.isEmpty()) {
                trackVideoCache[cacheKey]?.let { (ts, cached) ->
                    if (System.currentTimeMillis() - ts < STREAM_TTL_MS) {
                        val alive = cached.second.filterNot { isStreamUrlFailed(it.url) }
                        if (alive.isNotEmpty()) {
                            return@withContext cached.first to alive
                        }
                    }
                }
            }

            // Direct YouTube ID fast-path: skip search completely for <0.5s instant official video!
            val directYtId = extractDirectYoutubeId(track)
            if (directYtId != null && directYtId !in excludeVideoIds) {
                val directItem = WorldVideoItem(
                    id = "yt_direct_$directYtId",
                    videoId = directYtId,
                    source = "YouTube",
                    title = track.title,
                    artistOrChannel = track.artist,
                    category = "Music Video",
                    durationText = "",
                    durationSec = (track.durationMs / 1000L).coerceAtLeast(0L),
                    viewsText = "",
                    resolutionLabel = "1080p Full HD",
                    thumbnailUrl = track.artworkUrl?.takeIf { it.isNotBlank() }
                        ?: "https://i.ytimg.com/vi/$directYtId/hqdefault.jpg",
                    isVerifiedChannel = true
                )
                val directStreams = runCatching {
                    resolvePlayableStreams(directItem, allowTitleFallback = false)
                }.getOrDefault(emptyList()).filterNot { isStreamUrlFailed(it.url) }
                if (directStreams.isNotEmpty()) {
                    val result = directItem to directStreams
                    if (excludeVideoIds.isEmpty()) {
                        trackVideoCache[cacheKey] = System.currentTimeMillis() to result
                    }
                    return@withContext result
                }
            }

            val cleanTitle = cleanSongQueryPart(track.title).ifBlank { track.title.trim() }
            val cleanArtist = cleanSongQueryPart(
                track.artist
                    .split(",", "&", "feat.", "feat", "ft.", "|")
                    .firstOrNull()
                    .orEmpty()
            )

            // Laser-sharp queries avoid saturating OkHttp dispatcher while still guaranteeing official hits
            val queries = linkedSetOf<String>().apply {
                if (cleanArtist.isNotBlank()) {
                    add("$cleanTitle $cleanArtist official video".trim())
                    add("$cleanTitle $cleanArtist".trim())
                } else {
                    add("$cleanTitle official music video".trim())
                    add("$cleanTitle video song".trim())
                }
            }.toList()

            // Search all smart query variants + direct Dailymotion IN PARALLEL for maximum coverage & speed
            val pool = LinkedHashMap<String, WorldVideoItem>()
            val batches = coroutineScope {
                val queryJobs = queries.map { q ->
                    async {
                        runCatching { getVideos(category = "Music Video", searchQuery = q) }
                            .getOrDefault(emptyList())
                    }
                }
                val dmDirectJob = async {
                    val dmQuery = if (cleanArtist.isNotBlank()) "$cleanTitle $cleanArtist" else cleanTitle
                    runCatching { searchDailymotionVideos(dmQuery, "Music Video") }
                        .getOrDefault(emptyList())
                }
                queryJobs.map { it.await() } + listOf(dmDirectJob.await())
            }

            for (batch in batches) {
                for (item in batch) {
                    if (item.videoId in excludeVideoIds) continue
                    val key = if (item.source == "Dailymotion") "dm_${item.videoId}" else "yt_${item.videoId}"
                    pool.putIfAbsent(key, item)
                }
            }

            // Ultra-broad title-only safety net for obscure/regional tracks
            if (pool.isEmpty()) {
                val broad = runCatching { getVideos(category = "Music Video", searchQuery = cleanTitle) }
                    .getOrDefault(emptyList())
                for (item in broad) {
                    if (item.videoId in excludeVideoIds) continue
                    val key = if (item.source == "Dailymotion") "dm_${item.videoId}" else "yt_${item.videoId}"
                    pool.putIfAbsent(key, item)
                }
            }

            if (pool.isEmpty()) return@withContext null

            val trackLow = track.title.lowercase(Locale.ROOT)
            val artistTokens = cleanArtist.lowercase(Locale.ROOT)
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= 3 }
                .distinct()
            val trackSec = (track.durationMs / 1000L).coerceAtLeast(0L)

            val strictlyMatchedOfficial = pool.values.filter { cand ->
                val candLow = cand.title.lowercase(Locale.ROOT)
                val chanLow = cand.artistOrChannel.lowercase(Locale.ROOT)
                val variantClean = strictVariantRejectWords.none { w -> candLow.contains(w) && !trackLow.contains(w) }
                val durReasonable = (cand.durationSec == 0L || cand.durationSec in 80L..720L || (trackSec > 0L && kotlin.math.abs(cand.durationSec - trackSec) <= 150L))
                val artistOrOfficial = artistTokens.isEmpty() ||
                    artistTokens.any { candLow.contains(it) || chanLow.contains(it) } ||
                    cand.isVerifiedChannel ||
                    officialChannelHints.any { chanLow.contains(it) }
                variantClean && durReasonable && artistOrOfficial && isStrictTitleWordsMatch(track.title, cand.title)
            }
            val strictTitleFallback = if (strictlyMatchedOfficial.isNotEmpty()) {
                strictlyMatchedOfficial
            } else {
                pool.values.filter { cand ->
                    val candLow = cand.title.lowercase(Locale.ROOT)
                    strictVariantRejectWords.none { w -> candLow.contains(w) && !trackLow.contains(w) } &&
                        isStrictTitleWordsMatch(track.title, cand.title)
                }
            }
            if (strictTitleFallback.isEmpty()) return@withContext null

            val rankedCandidates = strictTitleFallback
                .sortedByDescending { scoreMusicVideoMatch(track, cleanArtist, it) }
                .take(16)

            // Race candidates in parallel waves of 4 so the FIRST real playable official HD stream wins on 1 tap!
            val waves = rankedCandidates.chunked(4)
            for (wave in waves) {
                val winner = raceCandidatesForPlayableStream(wave, track)
                if (winner != null && winner.second.isNotEmpty()) {
                    if (excludeVideoIds.isEmpty()) {
                        trackVideoCache[cacheKey] = System.currentTimeMillis() to winner
                    }
                    return@withContext winner
                }
            }

            // Final cross-platform official-label rescue strictly matching this exact song title & singer
            val topRef = rankedCandidates.firstOrNull() ?: WorldVideoItem(
                id = "track_ref_${track.id}",
                videoId = track.id,
                source = "SoundLoop",
                title = "${track.title} ${cleanArtist}".trim(),
                artistOrChannel = cleanArtist.ifBlank { track.artist },
                category = "All",
                durationText = "",
                durationSec = (track.durationMs / 1000L).coerceAtLeast(0L),
                viewsText = "",
                resolutionLabel = "1080p Full HD",
                thumbnailUrl = track.artworkUrl.orEmpty()
            )
            val rescued = runCatching {
                resolveFallbackStreamsByTitle(topRef, excludeIds = excludeVideoIds)
            }.getOrNull()
            if (rescued != null && rescued.second.isNotEmpty()) {
                val enriched = rescued.first.copy(
                    thumbnailUrl = rescued.first.thumbnailUrl.ifBlank { track.artworkUrl.orEmpty() }
                ) to rescued.second
                if (excludeVideoIds.isEmpty()) {
                    trackVideoCache[cacheKey] = System.currentTimeMillis() to enriched
                }
                return@withContext enriched
            }
            null
        }

    private suspend fun raceCandidatesForPlayableStream(
        candidates: List<WorldVideoItem>,
        track: Track
    ): Pair<WorldVideoItem, List<ResolvedVideoStream>>? = coroutineScope {
        if (candidates.isEmpty()) return@coroutineScope null
        val results = arrayOfNulls<Pair<WorldVideoItem, List<ResolvedVideoStream>>?>(candidates.size)
        val jobs = candidates.mapIndexed { idx, candidate ->
            async {
                val streams = runCatching {
                    resolvePlayableStreams(candidate, allowTitleFallback = false)
                }.getOrDefault(emptyList())
                val verified = streams.filter { it.isVerified }
                val chosen = if (verified.isNotEmpty()) verified else streams
                if (chosen.isNotEmpty()) {
                    val enriched = candidate.copy(
                        thumbnailUrl = candidate.thumbnailUrl.ifBlank { track.artworkUrl.orEmpty() }
                    )
                    synchronized(results) { results[idx] = enriched to chosen }
                }
            }
        }
        val start = System.currentTimeMillis()
        var firstSuccessAt = 0L
        while (System.currentTimeMillis() - start < 4_000L) {
            val topHit = synchronized(results) { results[0] }
            if (topHit != null) {
                jobs.forEach { it.cancel() }
                return@coroutineScope topHit
            }
            val anyHit = synchronized(results) { results.any { it != null } }
            if (anyHit) {
                if (firstSuccessAt == 0L) firstSuccessAt = System.currentTimeMillis()
                val allFinished = jobs.none { it.isActive }
                if (allFinished || System.currentTimeMillis() - firstSuccessAt >= 350L) {
                    break
                }
            } else if (jobs.none { it.isActive }) {
                break
            }
            delay(40L)
        }
        jobs.forEach { it.cancel() }
        synchronized(results) { results.firstOrNull { it != null } }
    }

    internal fun scoreMusicVideoMatch(track: Track, cleanArtist: String, item: WorldVideoItem): Int {
        val trackTitleLower = track.title.lowercase(Locale.ROOT).trim()
        val trackArtistLower = cleanArtist.lowercase(Locale.ROOT).trim()
        val vidTitleLower = item.title.lowercase(Locale.ROOT)
        val channelLower = item.artistOrChannel.lowercase(Locale.ROOT)
        var score = viewCountScoreBonus(item.viewCount) + uploadAgeScoreBonus(item.uploadAgeDays)
        if (item.isVerifiedChannel) score += 55

        // Title match
        if (trackTitleLower.isNotBlank() && vidTitleLower.contains(trackTitleLower)) {
            score += 55
        } else {
            val words = trackTitleLower.split(Regex("\\s+")).filter { it.length >= 3 }
            val matched = words.count { vidTitleLower.contains(it) }
            if (words.isNotEmpty()) score += (matched * 40) / words.size
        }

        // Artist / singer match (heavy weight so same-name wrong singer videos never outrank original artist!)
        if (trackArtistLower.length >= 3) {
            val artistWords = trackArtistLower.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }
            val matchedArtist = vidTitleLower.contains(trackArtistLower) ||
                channelLower.contains(trackArtistLower) ||
                (artistWords.isNotEmpty() && artistWords.any { vidTitleLower.contains(it) || channelLower.contains(it) })
            if (matchedArtist) {
                score += 65
            } else if (!item.isVerifiedChannel && officialChannelHints.none { channelLower.contains(it) }) {
                score -= 75
            }
        }

        // Official channel / official music video boost
        if (officialChannelHints.any { channelLower.contains(it) }) score += 45
        if (vidTitleLower.contains("official music video")) score += 42
        else if (vidTitleLower.contains("official video")) score += 36
        else if (vidTitleLower.contains("full video")) score += 24
        else if (vidTitleLower.contains("video song")) score += 18
        else if (vidTitleLower.contains("audio") && !vidTitleLower.contains("video")) score -= 25

        // Duration match (±15s ideal for original song!)
        val trackSec = (track.durationMs / 1000L)
        if (trackSec > 30L && item.durationSec > 30L) {
            val diff = kotlin.math.abs(trackSec - item.durationSec)
            when {
                diff <= 15L -> score += 28
                diff <= 35L -> score += 16
                diff <= 75L -> score += 4
                diff > 180L -> score -= 22
            }
        }

        // Penalize non-original / unwanted variants unless the track itself requests them
        for (bad in unwantedMusicVideoWords) {
            if (vidTitleLower.contains(bad) && !trackTitleLower.contains(bad)) {
                score -= 70
            }
        }
        for (alt in listOf("cover", "remix", "unplugged", "lofi", "lo-fi", "live", "lyrical")) {
            if (vidTitleLower.contains(alt) && !trackTitleLower.contains(alt)) {
                score -= 55
            }
        }

        // Prefer YouTube Real Original Most-Viewed Video FIRST (verified cross-source fallback handles playback guarantees)
        if (item.source == "YouTube") score += 32
        if (item.viewCount in 1L..999L) score -= 60
        if (item.isLive) score -= 35
        return score
    }

    private fun rankStreams(candidates: List<ResolvedVideoStream>): List<ResolvedVideoStream> {
        val seen = HashSet<String>()
        return candidates
            .filter { s ->
                s.url.startsWith("https://") &&
                    s.url.trim().toHttpUrlOrNull() != null &&
                    (s.audioUrl.isNullOrBlank() || s.audioUrl.trim().toHttpUrlOrNull() != null) &&
                    !s.url.contains("commondatastorage.googleapis.com") &&
                    seen.add("${s.url}|${s.audioUrl.orEmpty()}")
            }
            .sortedByDescending { s ->
                var priority = 0
                when {
                    // Muxed single-socket 1080p/720p MP4 (instant start, zero dual-socket sync stall)
                    !s.isHls && s.audioUrl == null && s.qualityHeight >= 1080 -> priority += 268
                    !s.isHls && s.audioUrl == null && s.qualityHeight >= 720 -> priority += 262
                    // Fast verified single-stream HLS (Dailymotion CDN / Invidious HLS / Piped HLS / WatchHLS)
                    s.isHls && s.sourceLabel.contains("Dailymotion") -> priority += 256
                    s.isHls && s.sourceLabel.contains("Invidious") -> priority += 254
                    s.isHls && s.sourceLabel.contains("Piped") -> priority += 250
                    s.isHls && s.sourceLabel.contains("IOS") -> priority += 210
                    s.isHls -> priority += 242
                    // Verified Muxed 360p/480p MP4 (nearly 100% playable & zero-buffer on congested networks)
                    !s.isHls && s.audioUrl == null && s.qualityHeight >= 360 -> priority += 240
                    // Dual-socket MergingMediaSource (H.264 + AAC) — great 1080p when fast, otherwise behind single-socket HD
                    s.audioUrl != null && s.qualityHeight >= 1080 -> priority += 236
                    s.audioUrl != null && s.qualityHeight >= 720 -> priority += 224
                    else -> priority += 120
                }
                if (s.sourceLabel.contains("Cobalt")) priority += 26
                if (s.sourceLabel.contains("Invidious Proxy")) priority += 24
                if (s.sourceLabel.contains("ANDROID_VR")) priority += 20
                if (s.sourceLabel.contains("Dailymotion CDN")) priority += 22
                if (s.sourceLabel.contains("Odysee")) priority += 20
                if (s.sourceLabel.contains("Invidious")) priority += 16
                if (s.sourceLabel.contains("Piped")) priority += 14
                if (s.probeLatencyMs in 1L..450L) priority += 60
                else if (s.probeLatencyMs in 451L..950L) priority += 30
                else if (s.probeLatencyMs in 1_600L until Long.MAX_VALUE) priority -= 45
                if (isStreamUrlFailed(s.url)) priority -= 500
                priority
            }
    }

    /**
     * Real payload throughput & HLS-media-segment probe: reads actual media bytes (not just
     * 4KB headers) so PO-token / n-throttled / 403-after-handshake googlevideo URLs are rejected
     * BEFORE ExoPlayer ever enters an endless buffering loop!
     */
    private suspend fun verifyTopStreams(ranked: List<ResolvedVideoStream>): List<ResolvedVideoStream> =
        coroutineScope {
            if (ranked.isEmpty()) return@coroutineScope emptyList()
            val nonFailed = ranked.filterNot { isStreamUrlFailed(it.url) }.ifEmpty { ranked }
            val head = nonFailed.take(5)
            val headUrls = head.map { it.url }.toSet()
            val probeResults = arrayOfNulls<Boolean>(head.size)
            val verifiedStreams = Collections.synchronizedList(mutableListOf<ResolvedVideoStream>())
            val failedUrls = Collections.synchronizedSet(mutableSetOf<String>())

            val probeJobs = head.mapIndexed { idx, stream ->
                async {
                    val vLat = probeStreamLatencyMs(stream)
                    val ok = if (vLat < 0L) false else if (stream.audioUrl != null) {
                        probeRawUrlLatencyMs(stream.audioUrl, stream, isHlsUrl = false) >= 0L
                    } else true
                    probeResults[idx] = ok
                    if (ok) {
                        verifiedStreams.add(stream.copy(isVerified = true, probeLatencyMs = vLat))
                    } else {
                        failedUrls.add(stream.url)
                        markStreamUrlFailed(stream.url)
                    }
                }
            }

            // Fast race: settle within 220ms after the FIRST verified stream lands (max 1.8s)
            val start = System.currentTimeMillis()
            var firstVerifiedAt = 0L
            while (System.currentTimeMillis() - start < 1_800L && probeJobs.any { it.isActive }) {
                if (verifiedStreams.isNotEmpty()) {
                    if (firstVerifiedAt == 0L) firstVerifiedAt = System.currentTimeMillis()
                    if (System.currentTimeMillis() - firstVerifiedAt >= 220L) break
                }
                delay(30L)
            }
            probeJobs.forEach { it.cancel() }

            val verifiedSorted = synchronized(verifiedStreams) {
                verifiedStreams.sortedBy { it.probeLatencyMs }
            }
            val verifiedUrlSet = verifiedSorted.map { it.url }.toSet()
            val failedSnapshot = synchronized(failedUrls) { failedUrls.toSet() }
            // Put verified FIRST, unprobed NEXT, and known-failed LAST so dead 403/404 streams never stall index 0!
            val unprobed = nonFailed.filter { it.url !in verifiedUrlSet && it.url !in failedSnapshot && it.url !in headUrls }
            val stillPendingHead = head.filter { it.url !in verifiedUrlSet && it.url !in failedSnapshot }
            val demotedFailed = ranked.filter { it.url in failedSnapshot || isStreamUrlFailed(it.url) }
                .filterNot { it.url in verifiedUrlSet }
            (verifiedSorted + stillPendingHead + unprobed + demotedFailed)
                .distinctBy { "${it.url}|${it.audioUrl.orEmpty()}" }
        }

    private suspend fun probeStreamReachable(stream: ResolvedVideoStream): Boolean =
        probeStreamLatencyMs(stream) >= 0L

    private suspend fun probeStreamLatencyMs(stream: ResolvedVideoStream): Long =
        probeRawUrlLatencyMs(
            url = stream.url,
            stream = stream,
            isHlsUrl = stream.isHls ||
                stream.url.contains(".m3u8", ignoreCase = true) ||
                stream.url.contains("manifest/hls", ignoreCase = true),
            hlsDepth = 0
        )

    private suspend fun probeRawUrlLatencyMs(
        url: String,
        stream: ResolvedVideoStream,
        isHlsUrl: Boolean = false,
        hlsDepth: Int = 0
    ): Long {
        val t0 = System.currentTimeMillis()
        val statusOk = runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", stream.userAgent)
                .header("Accept", "*/*")
            if (!isHlsUrl) {
                reqBuilder.header("Range", "bytes=0-2047")
            }
            stream.referer?.let { reqBuilder.header("Referer", it) }
            stream.origin?.let { reqBuilder.header("Origin", it) }
            probeClient.executeCancellable(reqBuilder.build()).use { resp ->
                val code = resp.code
                val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                val ok = (code in 200..299 || code == 302 || code == 301) &&
                    !contentType.contains("text/html")
                if (!ok) return@use false

                val src = resp.body?.source() ?: return@use false
                if (!isHlsUrl) {
                    var readTotal = 0L
                    val buf = okio.Buffer()
                    while (readTotal < 2_048L) {
                        val n = src.read(buf, 2_048L)
                        if (n <= 0L) break
                        readTotal += n
                        buf.clear()
                    }
                    return@use readTotal > 0L
                }

                val snippet = run {
                    src.request(2048L)
                    src.buffer.clone().readUtf8(minOf(src.buffer.size, 2048L))
                }
                snippet.contains("#EXTM3U")
            }
        }.getOrDefault(false)

        if (!statusOk) return -1L
        return (System.currentTimeMillis() - t0).coerceAtLeast(1L)
    }

    private suspend fun raceNodesForSearch(
        nodes: List<String>,
        searchCall: suspend (String) -> List<WorldVideoItem>
    ): List<WorldVideoItem> = coroutineScope {
        val winner = AtomicReference<List<WorldVideoItem>?>(null)
        val jobs = nodes.map { node ->
            async {
                val res = runCatching { searchCall(node) }.getOrDefault(emptyList())
                if (res.isNotEmpty()) {
                    winner.compareAndSet(null, res)
                }
            }
        }
        val start = System.currentTimeMillis()
        while (winner.get() == null && System.currentTimeMillis() - start < 3_800L && jobs.any { it.isActive }) {
            delay(35L)
        }
        jobs.forEach { it.cancel() }
        winner.get().orEmpty()
    }

    private suspend fun ensureVisitorData(): String {
        val existing = cachedVisitorData.get()
        if (existing.isNotBlank()) return existing
        return runCatching {
            val bodyObj = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20250301.01.00")
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
            }
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))
                .header("User-Agent", BROWSER_UA)
                .header("Content-Type", "application/json")
                .header("Origin", "https://www.youtube.com")
                .build()
            probeClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) ""
                else {
                    val vd = JSONObject(resp.body?.string().orEmpty())
                        .optJSONObject("responseContext")
                        ?.optString("visitorData", "")
                        .orEmpty()
                    if (vd.isNotBlank()) cachedVisitorData.set(vd)
                    vd
                }
            }
        }.getOrDefault("")
    }

    private suspend fun fetchInnerTubeBrowseVideos(
        browseId: String,
        params: String?,
        category: String
    ): List<WorldVideoItem> {
        val bodyObj = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", "2.20250301.01.00")
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
            put("browseId", browseId)
            if (!params.isNullOrBlank()) {
                put("params", params)
            }
        }
        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", BROWSER_UA)
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .build()

        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val raw = resp.body?.string().orEmpty()
            return parseInnerTubeAnyJson(raw, category)
        }
    }

    private suspend fun searchInnerTubeVideos(query: String, category: String): List<WorldVideoItem> {
        val bodyObj = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", "2.20250301.01.00")
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
            put("query", query)
            // IMPORTANT: raw Base64 protobuf string in JSON body (never URL-encoded!)
            put("params", "EgIQAQ==")
        }
        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
            .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", BROWSER_UA)
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .build()

        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val raw = resp.body?.string().orEmpty()
            return parseInnerTubeAnyJson(raw, category)
        }
    }

    internal fun parseInnerTubeSearchJson(raw: String, category: String): List<WorldVideoItem> =
        parseInnerTubeAnyJson(raw, category)

    internal fun parseInnerTubeAnyJson(raw: String, category: String): List<WorldVideoItem> {
        val out = mutableListOf<WorldVideoItem>()
        val seenIds = HashSet<String>()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return out
        root.optJSONObject("responseContext")?.optString("visitorData", "")?.takeIf { it.isNotBlank() }?.let { vd ->
            if (cachedVisitorData.get().isBlank()) cachedVisitorData.compareAndSet("", vd)
        }

        fun extractText(obj: JSONObject?, key: String): String {
            val sub = obj?.optJSONObject(key) ?: return ""
            val simple = sub.optString("simpleText", "")
            if (simple.isNotBlank()) return simple
            val runs = sub.optJSONArray("runs") ?: return ""
            val sb = StringBuilder()
            for (k in 0 until runs.length()) {
                sb.append(runs.optJSONObject(k)?.optString("text", "").orEmpty())
            }
            return sb.toString()
        }

        fun maybeAddRenderer(vr: JSONObject) {
            if (out.size >= 48) return
            val vidId = vr.optString("videoId", "")
            if (vidId.length != 11 || !seenIds.add(vidId)) return
            val title = extractText(vr, "title").trim()
            if (title.isBlank()) return
            val channel = extractText(vr, "ownerText")
                .ifBlank { extractText(vr, "shortBylineText") }
                .ifBlank { extractText(vr, "longBylineText") }
                .ifBlank { "YouTube" }
            val durationText = extractText(vr, "lengthText")
            val durSec = parseDurationSec(durationText)
            val isLive = durationText.isBlank()
            if (!isLive && durSec in 1L..44L) return
            val viewsText = extractText(vr, "shortViewCountText")
                .ifBlank { extractText(vr, "viewCountText") }
                .ifBlank { "Full HD" }
            val viewNum = parseViewsCount(viewsText)
            val badgesArr = vr.optJSONArray("ownerBadges")
            var isVerifiedCh = false
            if (badgesArr != null) {
                for (b in 0 until badgesArr.length()) {
                    val style = badgesArr.optJSONObject(b)
                        ?.optJSONObject("metadataBadgeRenderer")
                        ?.optString("style", "")
                        .orEmpty()
                    if (style.contains("OFFICIAL_ARTIST", ignoreCase = true) ||
                        style.contains("VERIFIED", ignoreCase = true)
                    ) {
                        isVerifiedCh = true
                        break
                    }
                }
            }
            val pubText = extractText(vr, "publishedTimeText")
            val ageDays = parseUploadAgeDays(pubText)
            val thumbs = vr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            val thumbUrl = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url", "")
                ?.takeIf { it.startsWith("https://") }
                ?: "https://i.ytimg.com/vi/$vidId/hqdefault.jpg"
            out.add(
                WorldVideoItem(
                    id = "yt_$vidId",
                    videoId = vidId,
                    source = "YouTube",
                    title = title,
                    artistOrChannel = channel,
                    category = category,
                    durationText = if (isLive) "LIVE" else durationText,
                    durationSec = durSec,
                    viewsText = viewsText,
                    viewCount = viewNum,
                    resolutionLabel = if (title.contains("4k", ignoreCase = true)) "4K UHD" else "1080p Full HD",
                    thumbnailUrl = thumbUrl,
                    isLive = isLive,
                    isVerifiedChannel = isVerifiedCh,
                    uploadAgeDays = ageDays
                )
            )
        }

        fun walkJson(node: Any?) {
            if (out.size >= 48) return
            when (node) {
                is JSONObject -> {
                    for (key in listOf("videoRenderer", "gridVideoRenderer", "playlistVideoRenderer", "compactVideoRenderer")) {
                        node.optJSONObject(key)?.let { maybeAddRenderer(it) }
                    }
                    val keys = node.keys()
                    while (keys.hasNext() && out.size < 48) {
                        val k = keys.next()
                        if (k == "responseContext" || k == "trackingParams") continue
                        walkJson(node.opt(k))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        if (out.size >= 48) break
                        walkJson(node.opt(i))
                    }
                }
            }
        }

        walkJson(root)
        return out
    }

    private suspend fun searchPipedVideos(base: String, query: String, category: String): List<WorldVideoItem> {
        val cleanBase = base.trimEnd('/')
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("$cleanBase/search?q=$encoded&filter=videos")
            .header("User-Agent", BROWSER_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = runCatching { JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") }.getOrNull()
                ?: return emptyList()
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("type", "stream") != "stream") continue
                val urlPath = obj.optString("url", "")
                val vidId = urlPath.substringAfter("v=").substringBefore("&")
                if (vidId.length != 11) continue
                val dur = obj.optLong("duration", 0L)
                if (dur in 1L..44L) continue
                val views = obj.optLong("views", 0L)
                out.add(
                    WorldVideoItem(
                        id = "yt_$vidId",
                        videoId = vidId,
                        source = "Piped",
                        title = obj.optString("title", ""),
                        artistOrChannel = obj.optString("uploaderName", "Piped HD"),
                        category = category,
                        durationText = if (dur <= 0L) "LIVE" else formatSec(dur),
                        durationSec = dur,
                        viewsText = formatViews(views),
                        viewCount = views,
                        resolutionLabel = "1080p Full HD",
                        thumbnailUrl = obj.optString("thumbnail", "").takeIf { it.startsWith("https://") }
                            ?: "https://i.ytimg.com/vi/$vidId/hqdefault.jpg",
                        isLive = dur <= 0L
                    )
                )
                if (out.size >= 25) break
            }
            return out
        }
    }

    private suspend fun searchInvidiousVideos(base: String, query: String, category: String): List<WorldVideoItem> {
        val cleanBase = base.trimEnd('/')
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("$cleanBase/api/v1/search?q=$encoded&type=video&page=1")
            .header("User-Agent", BROWSER_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = runCatching { JSONArray(resp.body?.string().orEmpty()) }.getOrNull() ?: return emptyList()
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val vidId = obj.optString("videoId", "")
                if (vidId.length != 11) continue
                val dur = obj.optLong("lengthSeconds", 0L)
                if (dur in 1L..44L) continue
                val views = obj.optLong("viewCount", 0L)
                val isLive = obj.optBoolean("liveNow", false) || dur <= 0L
                val thumbs = obj.optJSONArray("videoThumbnails")
                val thumbUrl = thumbs?.optJSONObject(0)?.optString("url", "")
                    ?.takeIf { it.startsWith("https://") }
                    ?: "https://i.ytimg.com/vi/$vidId/hqdefault.jpg"
                out.add(
                    WorldVideoItem(
                        id = "yt_$vidId",
                        videoId = vidId,
                        source = "Invidious",
                        title = obj.optString("title", ""),
                        artistOrChannel = obj.optString("author", "Invidious HD"),
                        category = category,
                        durationText = if (isLive) "LIVE" else formatSec(dur),
                        durationSec = dur,
                        viewsText = formatViews(views),
                        viewCount = views,
                        resolutionLabel = "1080p Full HD",
                        thumbnailUrl = thumbUrl,
                        isLive = isLive
                    )
                )
                if (out.size >= 25) break
            }
            return out
        }
    }

    private suspend fun searchDailymotionTrending(
        channel: String,
        limit: Int = 35,
        category: String
    ): List<WorldVideoItem> {
        val url = "https://api.dailymotion.com/videos?channel=$channel&sort=trending&longer_than=1&fields=id,title,owner.screenname,duration,views_total,thumbnail_720_url&limit=$limit"
        return executeDailymotionListRequest(url, category)
    }

    private suspend fun searchDailymotionVideos(
        query: String,
        category: String,
        channel: String? = null,
        sort: String = "relevance",
        minMinutes: Int = 1,
        limit: Int = 30
    ): List<WorldVideoItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val chParam = if (!channel.isNullOrBlank()) "&channel=$channel" else ""
        val url = "https://api.dailymotion.com/videos?search=$encoded$chParam&longer_than=$minMinutes&fields=id,title,owner.screenname,duration,views_total,thumbnail_720_url&limit=$limit&sort=$sort"
        return executeDailymotionListRequest(url, category)
    }

    private suspend fun executeDailymotionListRequest(
        url: String,
        category: String
    ): List<WorldVideoItem> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DAILYMOTION_STREAM_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = runCatching { JSONObject(resp.body?.string().orEmpty()).optJSONArray("list") }.getOrNull()
                ?: return emptyList()
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dmId = obj.optString("id", "")
                if (dmId.isBlank()) continue
                val dur = obj.optLong("duration", 0L)
                if (dur in 1L..59L) continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val lowerTitle = title.lowercase(Locale.ROOT)
                if (lowerTitle.contains("whatsapp status") || lowerTitle.contains("#shorts")) continue
                val views = obj.optLong("views_total", 0L)
                out.add(
                    WorldVideoItem(
                        id = "dm_$dmId",
                        videoId = dmId,
                        source = "Dailymotion",
                        title = title,
                        artistOrChannel = obj.optString("owner.screenname", "Dailymotion"),
                        category = category,
                        durationText = if (dur <= 0L) "HD" else formatSec(dur),
                        durationSec = dur,
                        viewsText = formatViews(views),
                        viewCount = views,
                        resolutionLabel = "HD Video",
                        thumbnailUrl = obj.optString("thumbnail_720_url", "")
                    )
                )
            }
            return out
        }
    }

    /**
     * Searches Odysee / LBRY videos and resolves full metadata (title, channel, duration, thumbnail)
     * in one batch RPC. Every item exposes a direct progressive video/mp4 stream that plays
     * natively in ExoPlayer and downloads directly as a real .mp4 file!
     */
    suspend fun searchOdyseeVideos(
        query: String,
        category: String,
        limit: Int = 16
    ): List<WorldVideoItem> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchReq = Request.Builder()
            .url("https://lighthouse.odysee.tv/search?s=$encoded&size=$limit&mediaType=video")
            .header("User-Agent", DAILYMOTION_STREAM_UA)
            .build()
        val claimIds = apiClient.executeCancellable(searchReq).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val arr = JSONArray(resp.body?.string().orEmpty())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cid = obj.optString("claimId", "")
                    if (cid.isNotBlank()) add(cid)
                }
            }
        }
        if (claimIds.isEmpty()) return@runCatching emptyList()

        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("method", "claim_search")
            put("params", JSONObject().apply {
                put("claim_ids", JSONArray(claimIds))
                put("page_size", claimIds.size.coerceAtMost(25))
            })
            put("id", 1)
        }
        val metaReq = Request.Builder()
            .url("https://api.na-backend.odysee.com/api/v1/proxy?m=claim_search")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", DAILYMOTION_STREAM_UA)
            .header("Content-Type", "application/json")
            .build()
        apiClient.executeCancellable(metaReq).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val items = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("result")
                ?.optJSONArray("items")
                ?: return@runCatching emptyList()
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val claimId = obj.optString("claim_id", "")
                val name = obj.optString("name", "")
                if (claimId.isBlank() || name.isBlank()) continue
                val v = obj.optJSONObject("value") ?: continue
                if (v.optString("stream_type", "") != "video") continue
                val dur = v.optJSONObject("video")?.optLong("duration", 0L) ?: 0L
                if (dur in 1L..59L) continue
                val title = v.optString("title", name).trim()
                val channel = obj.optJSONObject("signing_channel")
                    ?.optJSONObject("value")
                    ?.optString("title", "")
                    .orEmpty()
                    .ifBlank { "Odysee HD" }
                val thumb = v.optJSONObject("thumbnail")?.optString("url", "").orEmpty()
                val encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
                out.add(
                    WorldVideoItem(
                        id = "ody_$claimId",
                        videoId = "$encodedName/$claimId",
                        source = "Odysee",
                        title = title,
                        artistOrChannel = channel,
                        category = category,
                        durationText = if (dur <= 0L) "HD" else formatSec(dur),
                        durationSec = dur,
                        viewsText = "Direct MP4",
                        resolutionLabel = "HD MP4",
                        thumbnailUrl = thumb
                    )
                )
            }
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveOdyseeStreams(encodedNameAndClaimId: String): List<ResolvedVideoStream> {
        if (!encodedNameAndClaimId.contains("/")) return emptyList()
        val downloadRedirectUrl = "https://odysee.com/\$/download/$encodedNameAndClaimId"
        val resolvedDirectUrl = runCatching {
            val req = Request.Builder()
                .url(downloadRedirectUrl)
                .header("User-Agent", BROWSER_UA)
                .header("Range", "bytes=0-1024")
                .build()
            probeClient.executeCancellable(req).use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                if ((resp.isSuccessful || resp.code == 206) && !ct.contains("text/html")) {
                    resp.request.url.toString()
                } else null
            }
        }.getOrNull() ?: return emptyList()

        return buildList {
            if (resolvedDirectUrl != downloadRedirectUrl) {
                add(
                    ResolvedVideoStream(
                        url = resolvedDirectUrl,
                        isHls = false,
                        userAgent = BROWSER_UA,
                        sourceLabel = "Odysee Direct MP4",
                        qualityHeight = 720,
                        isVerified = true
                    )
                )
            }
            add(
                ResolvedVideoStream(
                    url = downloadRedirectUrl,
                    isHls = false,
                    userAgent = DAILYMOTION_STREAM_UA,
                    sourceLabel = "Odysee HD MP4",
                    qualityHeight = 720,
                    isVerified = true
                )
            )
        }
    }

    /**
     * Searches PeerTube global decentralized index (sepiasearch.org) for worldwide music,
     * concerts, and 4K scenic videos exposing direct MP4 and HLS streams.
     */
    private suspend fun searchPeerTubeVideos(
        query: String,
        category: String,
        limit: Int = 10
    ): List<WorldVideoItem> = coroutineScope {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchBases = listOf("https://sepiasearch.org") +
            VideoApiDirectory.healthyUrls(VideoApiDirectory.PEERTUBE_ENDPOINTS).take(3)
        val results = searchBases.map { base ->
            async {
                val t0 = System.currentTimeMillis()
                val items = runCatching {
                    val req = Request.Builder()
                        .url("$base/api/v1/search/videos?search=$encoded&count=$limit&sort=-views")
                        .header("User-Agent", DAILYMOTION_STREAM_UA)
                        .build()
                    apiClient.executeCancellable(req).use { resp ->
                        if (!resp.isSuccessful) {
                            VideoApiDirectory.reportFailure(base)
                            return@use emptyList()
                        }
                        val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                            ?: return@use emptyList()
                        val out = mutableListOf<WorldVideoItem>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val uuid = obj.optString("uuid", "")
                            val fallbackHost = base.removePrefix("https://").substringBefore("/")
                            val host = obj.optJSONObject("account")?.optString("host", "").orEmpty().ifBlank { fallbackHost }
                            if (uuid.isBlank() || host.isBlank()) continue
                            val dur = obj.optLong("duration", 0L)
                            if (dur in 1L..59L) continue
                            val title = obj.optString("name", "").trim()
                            if (title.isBlank()) continue
                            val views = obj.optLong("views", 0L)
                            val thumbPath = obj.optString("thumbnailPath", "").ifBlank { obj.optString("previewPath", "") }
                            val thumb = if (thumbPath.startsWith("http")) thumbPath else if (thumbPath.startsWith("/")) "https://$host$thumbPath" else ""
                            val channel = obj.optJSONObject("channel")?.optString("displayName", host).orEmpty().ifBlank { host }
                            out.add(
                                WorldVideoItem(
                                    id = "pt_${host}_$uuid",
                                    videoId = "$host|$uuid",
                                    source = "PeerTube",
                                    title = title,
                                    artistOrChannel = channel,
                                    category = category,
                                    durationText = if (dur <= 0L) "HD" else formatSec(dur),
                                    durationSec = dur,
                                    viewsText = formatViews(views),
                                    viewCount = views,
                                    resolutionLabel = "HD Video",
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                        VideoApiDirectory.reportSuccess(base, System.currentTimeMillis() - t0)
                        out
                    }
                }.getOrElse {
                    VideoApiDirectory.reportFailure(base)
                    emptyList()
                }
                items
            }
        }
        results.flatMap { it.await() }.distinctBy { it.videoId }.take(limit)
    }

    private suspend fun searchWikimediaVideoStreams(
        query: String,
        limit: Int = 3
    ): List<ResolvedVideoStream> = runCatching {
        val encoded = URLEncoder.encode("$query filetype:video", "UTF-8")
        val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=$limit&prop=videoinfo&viprop=url|size|mime&format=json"
        val t0 = System.currentTimeMillis()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "SoundLoopAndroid/1.0")
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) {
                VideoApiDirectory.reportFailure("https://commons.wikimedia.org/w/api.php")
                return@use emptyList()
            }
            val pages = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("query")
                ?.optJSONObject("pages") ?: return@use emptyList()
            val out = mutableListOf<ResolvedVideoStream>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val p = pages.optJSONObject(keys.next()) ?: continue
                val fileTitle = p.optString("title", "").removePrefix("File:")
                // Strictly verify file title matches the requested video/song (never return random clips!)
                if (!isStrictTitleWordsMatch(query, fileTitle)) continue
                val vi = p.optJSONArray("videoinfo")?.optJSONObject(0) ?: continue
                val vUrl = vi.optString("url", "")
                val mime = vi.optString("mime", "").lowercase(Locale.ROOT)
                if (vUrl.startsWith("https://") && (mime.contains("mp4") || mime.contains("webm"))) {
                    out.add(
                        ResolvedVideoStream(
                            url = vUrl,
                            isHls = false,
                            userAgent = "SoundLoopAndroid/1.0",
                            sourceLabel = "Wikimedia HD",
                            qualityHeight = vi.optInt("height", 720).coerceAtLeast(360),
                            isVerified = true
                        )
                    )
                }
            }
            VideoApiDirectory.reportSuccess("https://commons.wikimedia.org/w/api.php", System.currentTimeMillis() - t0)
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveAppleMusicVideoStreams(
        query: String,
        limit: Int = 4
    ): List<ResolvedVideoStream> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&entity=musicVideo&country=IN&limit=$limit"
        val t0 = System.currentTimeMillis()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) {
                VideoApiDirectory.reportFailure("https://itunes.apple.com/search?entity=musicVideo&country=IN")
                return@use emptyList()
            }
            val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")
                ?: return@use emptyList()
            val out = mutableListOf<ResolvedVideoStream>()
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val trackName = obj.optString("trackName", "")
                val artistName = obj.optString("artistName", "")
                if (!isStrictTitleWordsMatch(query, "$trackName $artistName")) continue
                val preview = obj.optString("previewUrl", "")
                if (preview.startsWith("https://")) {
                    out.add(
                        ResolvedVideoStream(
                            url = preview,
                            isHls = false,
                            userAgent = BROWSER_UA,
                            sourceLabel = "Music Video HD",
                            qualityHeight = 720,
                            isVerified = true
                        )
                    )
                }
            }
            VideoApiDirectory.reportSuccess("https://itunes.apple.com/search?entity=musicVideo&country=IN", System.currentTimeMillis() - t0)
            out
        }
    }.getOrDefault(emptyList())

    /**
     * Searches Internet Archive (archive.org) for open classic movies, concerts, and HD MP4 archives.
     */
    private suspend fun searchInternetArchiveVideos(
        query: String,
        category: String,
        isMovie: Boolean = false,
        limit: Int = 8
    ): List<WorldVideoItem> = runCatching {
        val rawQ = if (isMovie) "($query) AND mediatype:(movies)" else "($query) AND mediatype:(movies)"
        val encoded = URLEncoder.encode(rawQ, "UTF-8")
        val url = "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier,title,creator,downloads,item_size&sort[]=downloads+desc&rows=$limit&output=json"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val docs = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("response")
                ?.optJSONArray("docs") ?: return@runCatching emptyList()
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val identifier = doc.optString("identifier", "").trim()
                val title = doc.optString("title", "").trim()
                if (identifier.isBlank() || title.isBlank()) continue
                val downloads = doc.optLong("downloads", 0L)
                val creator = doc.optString("creator", "").ifBlank { "Internet Archive" }
                out.add(
                    WorldVideoItem(
                        id = "arch_$identifier",
                        videoId = identifier,
                        source = "Archive",
                        title = title,
                        artistOrChannel = creator,
                        category = category,
                        durationText = if (isMovie) "Full Film" else "HD",
                        durationSec = if (isMovie) 5400L else 240L,
                        viewsText = formatViews(downloads),
                        viewCount = downloads,
                        resolutionLabel = "Archive MP4",
                        thumbnailUrl = "https://archive.org/services/img/$identifier"
                    )
                )
            }
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveInternetArchiveStreams(identifier: String): List<ResolvedVideoStream> = runCatching {
        val req = Request.Builder()
            .url("https://archive.org/metadata/$identifier")
            .header("User-Agent", BROWSER_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val json = JSONObject(resp.body?.string().orEmpty())
            val files = json.optJSONArray("files") ?: return@runCatching emptyList()
            val out = mutableListOf<ResolvedVideoStream>()
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name", "")
                val lower = name.lowercase(Locale.ROOT)
                if (!lower.endsWith(".mp4")) continue
                val encodedPath = name.split("/").joinToString("/") {
                    URLEncoder.encode(it, "UTF-8").replace("+", "%20")
                }
                val h = f.optInt("height", 720).takeIf { it > 0 } ?: 720
                out.add(
                    ResolvedVideoStream(
                        url = "https://archive.org/download/$identifier/$encodedPath",
                        isHls = false,
                        userAgent = BROWSER_UA,
                        sourceLabel = "Archive ${h}p MP4",
                        qualityHeight = h,
                        isVerified = true
                    )
                )
            }
            out.sortedByDescending { it.qualityHeight }.take(3)
        }
    }.getOrDefault(emptyList())

    /**
     * Searches Vimeo public video feed for worldwide HD creative music videos, concerts & 4K cinema.
     */
    private suspend fun searchVimeoPublicVideos(
        query: String,
        category: String,
        limit: Int = 8
    ): List<WorldVideoItem> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://vimeo.com/api/v2/channel/music/videos.json")
            .header("User-Agent", BROWSER_UA)
            .build()
        // Note: Vimeo public search endpoint without token; inspect channel/tag JSON when matching query words
        val tagSlug = query.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "").take(24).ifBlank { "music" }
        val tagReq = Request.Builder()
            .url("https://vimeo.com/api/v2/channel/$tagSlug/videos.json")
            .header("User-Agent", BROWSER_UA)
            .build()
        val chosenReq = if (encoded.isNotBlank()) tagReq else req
        apiClient.executeCancellable(chosenReq).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val arr = JSONArray(resp.body?.string().orEmpty())
            val out = mutableListOf<WorldVideoItem>()
            for (i in 0 until arr.length().coerceAtMost(limit)) {
                val obj = arr.optJSONObject(i) ?: continue
                val vid = obj.optLong("id", 0L).toString()
                if (vid == "0") continue
                val dur = obj.optLong("duration", 0L)
                if (dur in 1L..59L) continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val plays = obj.optLong("stats_number_of_plays", 0L)
                out.add(
                    WorldVideoItem(
                        id = "vim_$vid",
                        videoId = vid,
                        source = "Vimeo",
                        title = title,
                        artistOrChannel = obj.optString("user_name", "Vimeo"),
                        category = category,
                        durationText = formatSec(dur),
                        durationSec = dur,
                        viewsText = formatViews(plays),
                        viewCount = plays,
                        resolutionLabel = "HD Video",
                        thumbnailUrl = obj.optString("thumbnail_large", "")
                    )
                )
            }
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveVimeoStreams(vimeoId: String): List<ResolvedVideoStream> = runCatching {
        val req = Request.Builder()
            .url("https://player.vimeo.com/video/$vimeoId/config")
            .header("User-Agent", BROWSER_UA)
            .header("Referer", "https://vimeo.com/")
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val json = JSONObject(resp.body?.string().orEmpty())
            val prog = json.optJSONObject("request")?.optJSONObject("files")?.optJSONArray("progressive")
                ?: return@runCatching emptyList()
            val out = mutableListOf<ResolvedVideoStream>()
            for (i in 0 until prog.length()) {
                val f = prog.optJSONObject(i) ?: continue
                val u = f.optString("url", "")
                if (!u.startsWith("https://")) continue
                val h = f.optInt("height", 720)
                out.add(
                    ResolvedVideoStream(
                        url = u,
                        isHls = false,
                        userAgent = BROWSER_UA,
                        referer = "https://vimeo.com/",
                        sourceLabel = "Vimeo ${h}p MP4",
                        qualityHeight = h,
                        isVerified = true
                    )
                )
            }
            out.sortedByDescending { it.qualityHeight }
        }
    }.getOrDefault(emptyList())

    private suspend fun fetchCobaltVideoStreams(youtubeVideoId: String): List<ResolvedVideoStream> =
        coroutineScope {
            val ytUrl = "https://www.youtube.com/watch?v=$youtubeVideoId"
            val winner = AtomicReference<List<ResolvedVideoStream>>(emptyList())
            val jobs = DEFAULT_COBALT_NODES.take(6).map { base ->
                async {
                    val t0 = System.currentTimeMillis()
                    runCatching {
                        val payload = JSONObject().apply {
                            put("url", ytUrl)
                            put("videoQuality", "1080")
                            put("youtubeVideoCodec", "h264")
                            put("filenameStyle", "basic")
                        }
                        val req = Request.Builder()
                            .url("${base.trimEnd('/')}/")
                            .post(payload.toString().toRequestBody("application/json".toMediaType()))
                            .header("Accept", "application/json")
                            .header("Content-Type", "application/json")
                            .header("User-Agent", BROWSER_UA)
                            .build()
                        probeClient.executeCancellable(req).use { resp ->
                            if (!resp.isSuccessful) {
                                VideoApiDirectory.reportFailure(base)
                                return@runCatching
                            }
                            val json = JSONObject(resp.body?.string().orEmpty())
                            val direct = json.optString("url", "")
                            if (direct.startsWith("https://")) {
                                VideoApiDirectory.reportSuccess(base, System.currentTimeMillis() - t0)
                                winner.compareAndSet(
                                    emptyList(),
                                    listOf(
                                        ResolvedVideoStream(
                                            url = direct,
                                            isHls = direct.contains(".m3u8", ignoreCase = true),
                                            userAgent = BROWSER_UA,
                                            sourceLabel = "Cobalt HD MP4",
                                            qualityHeight = 1080
                                        )
                                    )
                                )
                            } else {
                                VideoApiDirectory.reportFailure(base)
                            }
                        }
                    }.onFailure { VideoApiDirectory.reportFailure(base) }
                }
            }
            val start = System.currentTimeMillis()
            while (winner.get().isEmpty() && System.currentTimeMillis() - start < 2_800L && jobs.any { it.isActive }) {
                delay(30L)
            }
            jobs.forEach { it.cancel() }
            winner.get()
        }

    private suspend fun fetchYoutubeWatchHtmlStreams(videoId: String): List<ResolvedVideoStream> = runCatching {
        val req = Request.Builder()
            .url("https://www.youtube.com/watch?v=$videoId&bpctr=9999999999&has_verified=1")
            .header("User-Agent", BROWSER_UA)
            .header("Accept-Language", "en-IN,en;q=0.9")
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val html = resp.body?.string().orEmpty()
            val marker = "var ytInitialPlayerResponse = "
            val start = html.indexOf(marker)
            if (start < 0) return@use emptyList()
            val jsonStart = start + marker.length
            val end = html.indexOf(";</script>", jsonStart).takeIf { it > jsonStart }
                ?: html.indexOf(";\n", jsonStart).takeIf { it > jsonStart }
                ?: return@use emptyList()
            val json = JSONObject(html.substring(jsonStart, end))
            if (json.optJSONObject("playabilityStatus")?.optString("status", "") != "OK") {
                return@use emptyList()
            }
            val sd = json.optJSONObject("streamingData") ?: return@use emptyList()
            val out = mutableListOf<ResolvedVideoStream>()
            sd.optString("hlsManifestUrl", "").takeIf { it.startsWith("https://") }?.let { hls ->
                out.add(
                    ResolvedVideoStream(
                        url = hls,
                        isHls = true,
                        userAgent = BROWSER_UA,
                        referer = YOUTUBE_REFERER,
                        origin = "https://www.youtube.com",
                        sourceLabel = "WatchHLS HD",
                        qualityHeight = 1080
                    )
                )
            }
            val formats = sd.optJSONArray("formats")
            if (formats != null) {
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val u = f.optString("url", "")
                    if (!u.startsWith("https://")) continue
                    val h = f.optInt("height", 360)
                    out.add(
                        ResolvedVideoStream(
                            url = u,
                            isHls = false,
                            userAgent = BROWSER_UA,
                            referer = YOUTUBE_REFERER,
                            origin = "https://www.youtube.com",
                            sourceLabel = "Watch ${h}p MP4",
                            qualityHeight = h
                        )
                    )
                }
            }
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun resolvePeerTubeStreams(hostAndUuid: String): List<ResolvedVideoStream> = runCatching {
        val parts = hostAndUuid.split("|")
        if (parts.size != 2) return@runCatching emptyList()
        val (host, uuid) = parts
        val req = Request.Builder()
            .url("https://$host/api/v1/videos/$uuid")
            .header("User-Agent", DAILYMOTION_STREAM_UA)
            .build()
        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val json = JSONObject(resp.body?.string().orEmpty())
            val out = mutableListOf<ResolvedVideoStream>()
            val files = json.optJSONArray("files")
            if (files != null) {
                for (i in 0 until files.length()) {
                    val f = files.optJSONObject(i) ?: continue
                    val u = f.optString("fileUrl", "")
                    if (!u.startsWith("https://")) continue
                    val h = f.optJSONObject("resolution")?.optInt("id", 480) ?: 480
                    out.add(
                        ResolvedVideoStream(
                            url = u,
                            isHls = false,
                            userAgent = DAILYMOTION_STREAM_UA,
                            sourceLabel = "PeerTube ${h}p MP4",
                            qualityHeight = h
                        )
                    )
                }
            }
            val playlists = json.optJSONArray("streamingPlaylists")
            if (playlists != null) {
                for (i in 0 until playlists.length()) {
                    val pl = playlists.optJSONObject(i) ?: continue
                    val u = pl.optString("playlistUrl", "")
                    if (!u.startsWith("https://")) continue
                    out.add(
                        ResolvedVideoStream(
                            url = u,
                            isHls = true,
                            userAgent = DAILYMOTION_STREAM_UA,
                            sourceLabel = "PeerTube HLS HD",
                            qualityHeight = 1080
                        )
                    )
                }
            }
            out.sortedByDescending { if (!it.isHls && it.qualityHeight >= 720) 300 + it.qualityHeight else if (it.isHls) 250 else it.qualityHeight }
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveYoutubeVideoStreams(videoId: String): List<ResolvedVideoStream> = coroutineScope {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) return@coroutineScope emptyList()

        val collected = Collections.synchronizedList(mutableListOf<ResolvedVideoStream>())

        val jobs = listOf(
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "ANDROID_VR",
                    clientVersion = "1.62.27",
                    clientNameId = "28",
                    userAgent = ANDROID_VR_UA,
                    extraFields = mapOf(
                        "deviceMake" to "Oculus",
                        "deviceModel" to "Quest 3",
                        "androidSdkVersion" to 34,
                        "osName" to "Android",
                        "osVersion" to "14"
                    )
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                    clientVersion = "2.0",
                    clientNameId = "85",
                    userAgent = TV_EMBED_UA,
                    extraFields = emptyMap(),
                    thirdPartyEmbed = true
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "ANDROID_TESTSUITE",
                    clientVersion = "1.9",
                    clientNameId = "30",
                    userAgent = ANDROID_TESTSUITE_UA,
                    extraFields = mapOf("androidSdkVersion" to 30, "osName" to "Android", "osVersion" to "11")
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "ANDROID",
                    clientVersion = "20.10.38",
                    clientNameId = "3",
                    userAgent = ANDROID_UA,
                    extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "IOS",
                    clientVersion = "20.10.4",
                    clientNameId = "5",
                    userAgent = IOS_UA,
                    extraFields = mapOf("deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.3.2.22D82")
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "WEB_EMBEDDED_PLAYER",
                    clientVersion = "1.20250301.01.00",
                    clientNameId = "56",
                    userAgent = BROWSER_UA,
                    extraFields = emptyMap(),
                    thirdPartyEmbed = true
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "IOS_MUSIC",
                    clientVersion = "7.27.0",
                    clientNameId = "26",
                    userAgent = IOS_UA,
                    extraFields = mapOf("deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.3.2.22D82")
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "ANDROID_MUSIC",
                    clientVersion = "7.27.52",
                    clientNameId = "21",
                    userAgent = ANDROID_UA,
                    extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "TVHTML5",
                    clientVersion = "7.20250301.00.00",
                    clientNameId = "7",
                    userAgent = TV_EMBED_UA,
                    extraFields = emptyMap()
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "MWEB",
                    clientVersion = "2.20250301.01.00",
                    clientNameId = "2",
                    userAgent = MWEB_UA,
                    extraFields = emptyMap()
                ).forEach { collected.add(it) }
            },
            async {
                fetchInnerTubeVideoStreams(
                    videoId = cleanId,
                    clientName = "ANDROID_CREATOR",
                    clientVersion = "23.47.101",
                    clientNameId = "14",
                    userAgent = ANDROID_UA,
                    extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
                ).forEach { collected.add(it) }
            },
            async {
                fetchYoutubeWatchHtmlStreams(cleanId).forEach { collected.add(it) }
            },
            async {
                fetchCobaltVideoStreams(cleanId).forEach { collected.add(it) }
            },
            async {
                val pipedNodes = (livePipedNodes + DEFAULT_PIPED_NODES)
                    .distinct()
                    .filter { node ->
                        val failedAt = failedProxyNodes[node] ?: 0L
                        System.currentTimeMillis() - failedAt > PROXY_COOLDOWN_MS
                    }
                    .take(4)
                pipedNodes.map { node ->
                    async { fetchPipedVideoStreams(node, cleanId).forEach { collected.add(it) } }
                }.forEach { it.await() }
            },
            async {
                val invNodes = (liveInvidiousNodes + DEFAULT_INVIDIOUS_NODES)
                    .distinct()
                    .filter { node ->
                        val failedAt = failedProxyNodes[node] ?: 0L
                        System.currentTimeMillis() - failedAt > PROXY_COOLDOWN_MS
                    }
                    .take(4)
                invNodes.map { node ->
                    async { fetchInvidiousVideoStreams(node, cleanId).forEach { collected.add(it) } }
                }.forEach { it.await() }
            }
        )

        // Ultra-fast racing: as soon as ANY high-quality stream (HLS or single-socket MP4 or 720p+) arrives, settle in <350ms!
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 2_400L && jobs.any { it.isActive }) {
            val elapsed = System.currentTimeMillis() - start
            val snapshot = synchronized(collected) { collected.toList() }
            if (snapshot.isNotEmpty()) {
                val hasTopStream = snapshot.any { it.isHls || (!it.isHls && it.audioUrl == null) || it.qualityHeight >= 720 }
                if (hasTopStream && elapsed >= 300L) {
                    break
                }
                if (elapsed >= 1_200L) {
                    break
                }
            }
            delay(35L)
        }
        jobs.forEach { it.cancel() }

        // Wave 2: if Wave 1 returned zero streams, refresh live registries and race next 12 Piped + 12 Invidious nodes!
        val firstWave = synchronized(collected) { collected.toList() }
        if (firstWave.isEmpty()) {
            runCatching { ensureLiveRegistriesFresh(force = false) }
            val wave2Piped = (livePipedNodes + DEFAULT_PIPED_NODES).distinct().drop(6).take(12)
            val wave2Inv = (liveInvidiousNodes + DEFAULT_INVIDIOUS_NODES).distinct().drop(6).take(12)
            val wave2Jobs = (
                wave2Piped.map { node ->
                    async { fetchPipedVideoStreams(node, cleanId).forEach { collected.add(it) } }
                } + wave2Inv.map { node ->
                    async { fetchInvidiousVideoStreams(node, cleanId).forEach { collected.add(it) } }
                }
            )
            val w2Start = System.currentTimeMillis()
            while (System.currentTimeMillis() - w2Start < 4_200L && wave2Jobs.any { it.isActive }) {
                if (synchronized(collected) { collected.isNotEmpty() }) {
                    delay(220L)
                    break
                }
                delay(40L)
            }
            wave2Jobs.forEach { it.cancel() }
        }

        synchronized(collected) { collected.toList() }
    }

    private suspend fun fetchInnerTubeVideoStreams(
        videoId: String,
        clientName: String,
        clientVersion: String,
        clientNameId: String,
        userAgent: String,
        extraFields: Map<String, Any>,
        thirdPartyEmbed: Boolean = false
    ): List<ResolvedVideoStream> = runCatching {
        val isNativeMobileClient = clientName == "ANDROID_VR" ||
            clientName == "ANDROID" ||
            clientName == "ANDROID_MUSIC" ||
            clientName == "ANDROID_CREATOR" ||
            clientName == "ANDROID_TESTSUITE" ||
            clientName == "IOS" ||
            clientName == "IOS_MUSIC"
        val isWebFamily = clientName == "WEB_EMBEDDED_PLAYER" || clientName == "MWEB"
        // Only send WEB visitorData on WEB-family clients; native VR/Android/TV clients reject mismatched WEB visitorData!
        val visitor = if (isWebFamily) cachedVisitorData.get().ifBlank { ensureVisitorData() } else ""
        val streamReferer = if (isNativeMobileClient || clientName == "TVHTML5") null else YOUTUBE_REFERER
        val streamOrigin = if (isNativeMobileClient || clientName == "TVHTML5") null else "https://www.youtube.com"

        val clientObj = JSONObject().apply {
            put("clientName", clientName)
            put("clientVersion", clientVersion)
            put("hl", "en")
            put("gl", "IN")
            if (visitor.isNotBlank()) put("visitorData", visitor)
            extraFields.forEach { (k, v) -> put(k, v) }
        }
        val bodyObj = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", clientObj)
                if (thirdPartyEmbed) {
                    put("thirdParty", JSONObject().apply {
                        put("embedUrl", "https://www.youtube.com")
                    })
                }
            })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }
        val reqBuilder = Request.Builder()
            .url("https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false")
            .post(bodyObj.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", userAgent)
            .header("Content-Type", "application/json")
            .header("X-YouTube-Client-Name", clientNameId)
            .header("X-YouTube-Client-Version", clientVersion)
        if (!isNativeMobileClient) {
            reqBuilder.header("Origin", "https://www.youtube.com")
            reqBuilder.header("Referer", YOUTUBE_REFERER)
        }
        if (visitor.isNotBlank()) {
            reqBuilder.header("X-Goog-Visitor-Id", visitor)
        }
        val req = reqBuilder.build()

        apiClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val json = JSONObject(resp.body?.string().orEmpty())
            val status = json.optJSONObject("playabilityStatus")?.optString("status", "")
            if (status != "OK") return@use emptyList()
            val sd = json.optJSONObject("streamingData") ?: return@use emptyList()
            val out = mutableListOf<ResolvedVideoStream>()

            // 1. Adaptive HLS master playlist (144p..1080p Full HD with audio+video)
            sd.optString("hlsManifestUrl", "").takeIf { it.startsWith("https://") }?.let { hls ->
                out.add(
                    ResolvedVideoStream(
                        url = hls,
                        isHls = true,
                        userAgent = userAgent,
                        referer = streamReferer,
                        origin = streamOrigin,
                        sourceLabel = "$clientName HLS HD",
                        qualityHeight = 1080
                    )
                )
            }

            // 2. Muxed progressive MP4 formats (guaranteed audio+video sync, single HTTP stream)
            val formats = sd.optJSONArray("formats")
            if (formats != null) {
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val u = f.optString("url", "")
                    if (!u.startsWith("https://")) continue
                    val h = f.optInt("height", 360)
                    out.add(
                        ResolvedVideoStream(
                            url = u,
                            isHls = false,
                            userAgent = userAgent,
                            referer = streamReferer,
                            origin = streamOrigin,
                            sourceLabel = "$clientName ${h}p MP4",
                            qualityHeight = h
                        )
                    )
                }
            }

            // 3. Adaptive H.264 (avc1) video + AAC (mp4a) audio -> ExoPlayer MergingMediaSource for true 1080p HD!
            val adaptive = sd.optJSONArray("adaptiveFormats")
            if (adaptive != null) {
                var bestAudioUrl: String? = null
                var bestAudioBr = -1
                val avcVideos = mutableListOf<Pair<Int, String>>()

                for (i in 0 until adaptive.length()) {
                    val af = adaptive.optJSONObject(i) ?: continue
                    val u = af.optString("url", "")
                    if (!u.startsWith("https://")) continue
                    val mime = af.optString("mimeType", "").lowercase(Locale.ROOT)
                    if (mime.startsWith("audio/mp4") || mime.contains("mp4a")) {
                        val br = af.optInt("bitrate", 0)
                        if (br > bestAudioBr) {
                            bestAudioBr = br
                            bestAudioUrl = u
                        }
                    } else if (mime.startsWith("video/mp4") && mime.contains("avc1")) {
                        val h = af.optInt("height", 0)
                        if (h in 360..1080) {
                            avcVideos.add(h to u)
                        }
                    }
                }

                if (bestAudioUrl != null && avcVideos.isNotEmpty()) {
                    val bestTop = avcVideos.maxByOrNull { it.first }
                    bestTop?.let { (h, vUrl) ->
                        out.add(
                            ResolvedVideoStream(
                                url = vUrl,
                                audioUrl = bestAudioUrl,
                                isHls = false,
                                userAgent = userAgent,
                                referer = streamReferer,
                                origin = streamOrigin,
                                sourceLabel = if (h >= 1080) "$clientName ${h}p Full HD" else "$clientName ${h}p HD",
                                qualityHeight = h
                            )
                        )
                    }
                    val best720 = avcVideos.firstOrNull { it.first == 720 }
                    if (best720 != null && best720.second != bestTop?.second) {
                        out.add(
                            ResolvedVideoStream(
                                url = best720.second,
                                audioUrl = bestAudioUrl,
                                isHls = false,
                                userAgent = userAgent,
                                referer = streamReferer,
                                origin = streamOrigin,
                                sourceLabel = "$clientName 720p HD",
                                qualityHeight = 720
                            )
                        )
                    }
                    val best480 = avcVideos.firstOrNull { it.first == 480 }
                    if (best480 != null && best480.second != bestTop?.second && best480.second != best720?.second) {
                        out.add(
                            ResolvedVideoStream(
                                url = best480.second,
                                audioUrl = bestAudioUrl,
                                isHls = false,
                                userAgent = userAgent,
                                referer = streamReferer,
                                origin = streamOrigin,
                                sourceLabel = "$clientName 480p",
                                qualityHeight = 480
                            )
                        )
                    }
                }
            }
            out
        }
    }.getOrDefault(emptyList())

    private suspend fun fetchPipedVideoStreams(base: String, videoId: String): List<ResolvedVideoStream> {
        val cleanBase = base.trimEnd('/')
        val t0 = System.currentTimeMillis()
        return runCatching {
            val req = Request.Builder()
                .url("$cleanBase/streams/$videoId")
                .header("User-Agent", BROWSER_UA)
                .build()
            apiClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                    return@use emptyList()
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!bodyStr.trimStart().startsWith("{")) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                    return@use emptyList()
                }
                val json = JSONObject(bodyStr)
                val out = mutableListOf<ResolvedVideoStream>()

                val rawHls = json.optString("hls", "")
                val hls = if (rawHls.startsWith("/")) "$cleanBase$rawHls" else rawHls
                if (hls.startsWith("https://")) {
                    out.add(
                        ResolvedVideoStream(
                            url = hls,
                            isHls = true,
                            userAgent = BROWSER_UA,
                            sourceLabel = "Piped HLS HD",
                            qualityHeight = 1080
                        )
                    )
                }

                var bestAudioUrl: String? = null
                var bestAudioBr = -1
                val audioStreams = json.optJSONArray("audioStreams")
                if (audioStreams != null) {
                    for (i in 0 until audioStreams.length()) {
                        val a = audioStreams.optJSONObject(i) ?: continue
                        val rawU = a.optString("url", "")
                        val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                        if (!u.startsWith("https://")) continue
                        val mime = a.optString("mimeType", "").lowercase(Locale.ROOT)
                        if (mime.contains("mp4") || mime.contains("m4a") || bestAudioUrl == null) {
                            val br = a.optInt("bitrate", 0)
                            if (br > bestAudioBr || (mime.contains("mp4") && bestAudioUrl == null)) {
                                bestAudioBr = br
                                bestAudioUrl = u
                            }
                        }
                    }
                }

                val videoStreams = json.optJSONArray("videoStreams")
                if (videoStreams != null) {
                    for (i in 0 until videoStreams.length()) {
                        val s = videoStreams.optJSONObject(i) ?: continue
                        val videoOnly = s.optBoolean("videoOnly", false)
                        val rawU = s.optString("url", "")
                        val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                        if (!u.startsWith("https://")) continue
                        val h = s.optInt("height", 360)
                        if (!videoOnly) {
                            out.add(
                                ResolvedVideoStream(
                                    url = u,
                                    isHls = false,
                                    userAgent = BROWSER_UA,
                                    sourceLabel = "Piped ${h}p MP4",
                                    qualityHeight = h
                                )
                            )
                        } else if (bestAudioUrl != null && h in 360..1080 &&
                            s.optString("mimeType", "").contains("mp4", ignoreCase = true)
                        ) {
                            out.add(
                                ResolvedVideoStream(
                                    url = u,
                                    audioUrl = bestAudioUrl,
                                    isHls = false,
                                    userAgent = BROWSER_UA,
                                    sourceLabel = "Piped ${h}p Full HD",
                                    qualityHeight = h
                                )
                            )
                        }
                    }
                }
                if (out.isEmpty()) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                } else {
                    VideoApiDirectory.reportSuccess(cleanBase, System.currentTimeMillis() - t0)
                }
                out
            }
        }.getOrElse {
            markProxyFailed(cleanBase)
            VideoApiDirectory.reportFailure(cleanBase)
            emptyList()
        }
    }

    private suspend fun fetchInvidiousVideoStreams(base: String, videoId: String): List<ResolvedVideoStream> {
        val cleanBase = base.trimEnd('/')
        val t0 = System.currentTimeMillis()
        return runCatching {
            val req = Request.Builder()
                .url("$cleanBase/api/v1/videos/$videoId?local=true")
                .header("User-Agent", BROWSER_UA)
                .build()
            apiClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                    return@use emptyList()
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!bodyStr.trimStart().startsWith("{")) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                    return@use emptyList()
                }
                val json = JSONObject(bodyStr)
                val out = mutableListOf<ResolvedVideoStream>()

                val rawHls = json.optString("hlsUrl", "")
                val hls = if (rawHls.startsWith("/")) "$cleanBase$rawHls" else rawHls
                if (hls.startsWith("https://")) {
                    out.add(
                        ResolvedVideoStream(
                            url = hls,
                            isHls = true,
                            userAgent = BROWSER_UA,
                            sourceLabel = "Invidious HLS HD",
                            qualityHeight = 1080
                        )
                    )
                }

                val formatStreams = json.optJSONArray("formatStreams")
                if (formatStreams != null) {
                    for (i in 0 until formatStreams.length()) {
                        val f = formatStreams.optJSONObject(i) ?: continue
                        val rawU = f.optString("url", "")
                        val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                        if (!u.startsWith("https://")) continue
                        val h = f.optString("qualityLabel", "").filter { it.isDigit() }.toIntOrNull() ?: 360
                        out.add(
                            ResolvedVideoStream(
                                url = u,
                                isHls = false,
                                userAgent = BROWSER_UA,
                                sourceLabel = "Invidious ${h}p MP4",
                                qualityHeight = h
                            )
                        )
                    }
                }

                // Also extract adaptive 1080p/720p MP4 + AAC M4A and Invidious local proxy fallback itags
                val adaptive = json.optJSONArray("adaptiveFormats")
                if (adaptive != null) {
                    var bestAudioUrl: String? = null
                    var bestAudioBr = -1
                    val mp4Videos = mutableListOf<Pair<Int, String>>()
                    for (i in 0 until adaptive.length()) {
                        val af = adaptive.optJSONObject(i) ?: continue
                        val rawU = af.optString("url", "")
                        val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                        if (!u.startsWith("https://")) continue
                        val type = af.optString("type", "").lowercase(Locale.ROOT)
                        if (type.startsWith("audio/mp4") || type.contains("mp4a")) {
                            val br = af.optString("bitrate", "0").toIntOrNull() ?: af.optInt("bitrate", 0)
                            if (br > bestAudioBr) {
                                bestAudioBr = br
                                bestAudioUrl = u
                            }
                        } else if (type.startsWith("video/mp4") && type.contains("avc1")) {
                            val h = af.optString("qualityLabel", "").filter { it.isDigit() }.toIntOrNull()
                                ?: af.optInt("height", 0)
                            if (h in 480..1080) {
                                mp4Videos.add(h to u)
                            }
                        }
                    }
                    if (bestAudioUrl != null && mp4Videos.isNotEmpty()) {
                        mp4Videos.filter { it.first >= 720 }.maxByOrNull { it.first }?.let { (h, vUrl) ->
                            out.add(
                                ResolvedVideoStream(
                                    url = vUrl,
                                    audioUrl = bestAudioUrl,
                                    isHls = false,
                                    userAgent = BROWSER_UA,
                                    sourceLabel = "Invidious ${h}p Full HD",
                                    qualityHeight = h
                                )
                            )
                        }
                    }
                }

                if (out.isEmpty() && !json.has("title")) {
                    markProxyFailed(cleanBase)
                    VideoApiDirectory.reportFailure(cleanBase)
                } else {
                    // Add Invidious server-proxied MP4 fallback mirrors (bypass direct googlevideo IP blocks!)
                    out.add(
                        ResolvedVideoStream(
                            url = "$cleanBase/latest_version?id=$videoId&itag=22&local=true",
                            isHls = false,
                            userAgent = BROWSER_UA,
                            sourceLabel = "Invidious Proxy 720p HD",
                            qualityHeight = 720
                        )
                    )
                    out.add(
                        ResolvedVideoStream(
                            url = "$cleanBase/latest_version?id=$videoId&itag=18&local=true",
                            isHls = false,
                            userAgent = BROWSER_UA,
                            sourceLabel = "Invidious Proxy 360p MP4",
                            qualityHeight = 360
                        )
                    )
                    VideoApiDirectory.reportSuccess(cleanBase, System.currentTimeMillis() - t0)
                }
                out
            }
        }.getOrElse {
            markProxyFailed(cleanBase)
            VideoApiDirectory.reportFailure(cleanBase)
            emptyList()
        }
    }

    private suspend fun resolveDailymotionStreams(dmId: String): List<ResolvedVideoStream> = runCatching {
        val metaUrl = "https://www.dailymotion.com/player/metadata/video/$dmId"
        val metaAttempts = listOf(
            DAILYMOTION_STREAM_UA to null,
            BROWSER_UA to DAILYMOTION_REFERER
        )
        var rawCandidates: List<ResolvedVideoStream> = emptyList()
        for ((metaUa, metaRef) in metaAttempts) {
            val t0 = System.currentTimeMillis()
            val req = Request.Builder()
                .url(metaUrl)
                .header("User-Agent", metaUa)
                .apply { if (!metaRef.isNullOrBlank()) header("Referer", metaRef) }
                .build()
            val parsed = runCatching {
                apiClient.executeCancellable(req).use { resp ->
                    if (!resp.isSuccessful) {
                        VideoApiDirectory.reportFailure("https://www.dailymotion.com/player/metadata/video")
                        return@use emptyList<ResolvedVideoStream>()
                    }
                    val json = JSONObject(resp.body?.string().orEmpty())
                    if (json.has("error") && !json.isNull("error")) return@use emptyList<ResolvedVideoStream>()
                    val qualities = json.optJSONObject("qualities") ?: return@use emptyList<ResolvedVideoStream>()
                    val out = mutableListOf<ResolvedVideoStream>()
                    val preferredOrder = listOf("auto", "1080", "720", "480", "380", "240")
                    for (q in preferredOrder) {
                        val arr = qualities.optJSONArray(q) ?: continue
                        for (i in 0 until arr.length()) {
                            val entry = arr.optJSONObject(i) ?: continue
                            val u = entry.optString("url", "")
                            if (!u.startsWith("https://")) continue
                            val type = entry.optString("type", "").lowercase(Locale.ROOT)
                            val isHls = type.contains("mpegurl") || u.contains(".m3u8")
                            val height = q.toIntOrNull() ?: 1080
                            out.add(
                                ResolvedVideoStream(
                                    url = u,
                                    isHls = isHls,
                                    userAgent = metaUa,
                                    referer = metaRef,
                                    origin = null,
                                    sourceLabel = if (q == "auto") "Dailymotion Auto HD" else "Dailymotion ${q}p",
                                    qualityHeight = height
                                )
                            )
                        }
                    }
                    if (out.isNotEmpty()) {
                        VideoApiDirectory.reportSuccess("https://www.dailymotion.com/player/metadata/video", System.currentTimeMillis() - t0)
                    }
                    out
                }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                rawCandidates = parsed
                break
            }
        }
        if (rawCandidates.isEmpty()) return@runCatching emptyList()

        // Verify the master HLS manifest right now using the SAME OkHttp client + CookieJar + IP session!
        // This guarantees geo-blocked or 403 manifests are rejected BEFORE ExoPlayer touches them,
        // and extracts direct vod3.cf.dmcdn.net variant mirrors for ultra-fast playback.
        val verified = mutableListOf<ResolvedVideoStream>()
        for (cand in rawCandidates) {
            if (!cand.isHls) {
                verified.add(cand)
                continue
            }
            val manifestResult = runCatching {
                val attempts = listOf(
                    DAILYMOTION_STREAM_UA to null,
                    BROWSER_UA to DAILYMOTION_REFERER
                )
                var found: Triple<String, String, String>? = null
                for ((ua, ref) in attempts) {
                    val mReq = Request.Builder()
                        .url(cand.url)
                        .header("User-Agent", ua)
                        .apply { if (!ref.isNullOrBlank()) header("Referer", ref) }
                        .build()
                    val res = apiClient.executeCancellable(mReq).use { mResp ->
                        if (!mResp.isSuccessful) null
                        else {
                            val finalUrl = mResp.request.url.toString()
                            val body = mResp.body?.string().orEmpty()
                            if (body.contains("#EXTM3U")) Triple(finalUrl, body, ua) else null
                        }
                    }
                    if (res != null) {
                        found = res
                        break
                    }
                }
                found
            }.getOrNull() ?: continue

            val (finalMasterUrl, manifestText, workingUa) = manifestResult
            val workingReferer = if (workingUa == BROWSER_UA) DAILYMOTION_REFERER else null
            val hasSplitAudio = manifestText.contains("EXT-X-MEDIA:TYPE=AUDIO", ignoreCase = true)
            if (hasSplitAudio) {
                verified.add(
                    cand.copy(
                        url = finalMasterUrl,
                        userAgent = workingUa,
                        referer = workingReferer,
                        isVerified = true
                    )
                )
            } else {
                // Extract direct CDN media variant URLs (highest quality first) alongside master HLS
                val variants = mutableListOf<Pair<Int, String>>()
                val baseUri = runCatching { java.net.URI(finalMasterUrl) }.getOrNull()
                var pendingHeight = 720
                for (rawLine in manifestText.lineSequence()) {
                    val line = rawLine.trim()
                    if (line.isEmpty()) continue
                    if (line.startsWith("#EXT-X-STREAM-INF")) {
                        val resMatch = Regex("RESOLUTION=\\d+x(\\d+)").find(line)
                        pendingHeight = resMatch?.groupValues?.get(1)?.toIntOrNull() ?: 720
                    } else if (!line.startsWith("#")) {
                        val abs = runCatching { baseUri?.resolve(line)?.toString() ?: line }.getOrDefault(line)
                        if (abs.startsWith("https://")) {
                            variants.add(pendingHeight to abs)
                        }
                    }
                }
                verified.add(
                    cand.copy(
                        url = finalMasterUrl,
                        userAgent = workingUa,
                        referer = workingReferer,
                        isVerified = true
                    )
                )
                variants.sortedByDescending { it.first }
                    .distinctBy { it.second }
                    .forEach { (h, vUrl) ->
                        verified.add(
                            ResolvedVideoStream(
                                url = vUrl,
                                isHls = true,
                                userAgent = workingUa,
                                referer = workingReferer,
                                origin = null,
                                sourceLabel = "Dailymotion CDN ${h}p",
                                qualityHeight = h,
                                isVerified = true
                            )
                        )
                    }
            }
            if (verified.isNotEmpty()) break
        }
        verified.distinctBy { it.url }
    }.getOrDefault(emptyList())

    private fun formatSec(sec: Long): String {
        val s = sec.coerceAtLeast(0L)
        val h = s / 3600
        val m = (s % 3600) / 60
        val rem = s % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, rem)
        else String.format(Locale.US, "%d:%02d", m, rem)
    }

    private fun parseDurationSec(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            1 -> parts[0]
            else -> 0L
        }
    }

    internal fun parseUploadAgeDays(text: String): Long {
        if (text.isBlank()) return 0L
        val clean = text.lowercase(Locale.ROOT).trim()
        val num = Regex("([0-9]+)").find(clean)?.groupValues?.get(1)?.toLongOrNull() ?: 1L
        return when {
            clean.contains("year") -> num * 365L
            clean.contains("month") -> num * 30L
            clean.contains("week") -> num * 7L
            clean.contains("day") -> num
            else -> 0L
        }
    }

    internal fun parseViewsCount(text: String): Long {
        if (text.isBlank()) return 0L
        val clean = text.lowercase(Locale.ROOT)
            .replace("views", "")
            .replace("view", "")
            .replace(",", "")
            .trim()
        val match = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*([kmb])?").find(clean) ?: return 0L
        val num = match.groupValues[1].toDoubleOrNull() ?: return 0L
        val multiplier = when (match.groupValues[2]) {
            "b" -> 1_000_000_000.0
            "m" -> 1_000_000.0
            "k" -> 1_000.0
            else -> 1.0
        }
        return (num * multiplier).toLong()
    }

    private fun formatViews(views: Long): String = when {
        views >= 1_000_000_000L -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000L -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
        views >= 1_000L -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
        views > 0L -> "$views views"
        else -> "HD Video"
    }
}
