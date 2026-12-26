package com.example.data.remote

import android.text.Html
import android.util.Base64
import com.example.data.model.CoverArtwork
import com.example.data.model.LyricLine
import com.example.data.model.MusicApiProvider
import com.example.data.model.Track
import com.example.data.model.isRestrictedFromHomeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.channels.Channel
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class LiveRadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val artworkUrl: String?,
    val tags: String,
    val country: String,
    val bitrate: Int
)

/**
 * Multi-API Full-Length Worldwide Vocal Music, Category-Verified Catalog, Live Radio & Synced Lyrics Engine:
 * 1. Direct Official JioSaavn API (www.jiosaavn.com/api.php + DES-ECB 320kbps AAC decryption) -> Complete full-length vocal songs
 * 2. Strict Language + Artist + Metadata Category Classifier -> Ensures Bollywood, Bhojpuri, Punjabi, Haryanvi,
 *    Romantic, 90s Retro, Devotional, Global Pop, Lo-Fi, Party & EDM, and Acoustic contain ONLY authentic category songs
 * 3. Deezer + iTunes Global Metadata Discovery -> Resolves worldwide hits into full-length 320kbps streams (never 30s clips)
 * 4. Audius Discovery API v1 (api.audius.co) & Internet Archive FLAC -> Full-length global/indie masters
 * 5. Radio Browser Multi-Mirror API -> 24x7 live category-synced FM radio streams
 * 6. Multi-Engine Synced Lyrics -> LRCLIB + Official JioSaavn Lyrics + Lyrics.ovh
 */
class OnlineMusicApi {

    private data class SearchCacheEntry(
        val tracks: List<Track>,
        val timestampMs: Long
    )

    private val searchCache = ConcurrentHashMap<String, SearchCacheEntry>()
    private val searchCacheTtlMs = 180_000L

    private val apiDispatcher = Dispatcher().apply {
        maxRequests = 160
        maxRequestsPerHost = 40
    }

    private val apiConnectionPool = ConnectionPool(48, 8, TimeUnit.MINUTES)

    private val allPhoneConnectionSpecs = listOf(
        ConnectionSpec.MODERN_TLS,
        ConnectionSpec.COMPATIBLE_TLS,
        ConnectionSpec.CLEARTEXT
    )

    private val client = OkHttpClient.Builder()
        .dispatcher(apiDispatcher)
        .connectionPool(apiConnectionPool)
        .connectionSpecs(allPhoneConnectionSpecs)
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .dns(FastCachedDns)
        .eventListenerFactory(FastCachedDns.eventListenerFactory)
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val videoDispatcher = Dispatcher().apply {
        maxRequests = 72
        maxRequestsPerHost = 24
    }

    private val videoClient = OkHttpClient.Builder()
        .dispatcher(videoDispatcher)
        .connectionPool(apiConnectionPool)
        .connectionSpecs(allPhoneConnectionSpecs)
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .dns(FastCachedDns)
        .eventListenerFactory(FastCachedDns.eventListenerFactory)
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .connectTimeout(3200, TimeUnit.MILLISECONDS)
        .readTimeout(4800, TimeUnit.MILLISECONDS)
        .callTimeout(5800, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .dispatcher(videoDispatcher)
        .connectionPool(apiConnectionPool)
        .connectionSpecs(allPhoneConnectionSpecs)
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .dns(FastCachedDns)
        .eventListenerFactory(FastCachedDns.eventListenerFactory)
        .retryOnConnectionFailure(false)
        .connectTimeout(2400, TimeUnit.MILLISECONDS)
        .readTimeout(3000, TimeUnit.MILLISECONDS)
        .callTimeout(3400, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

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

    private val cachedLivePipedNodes = CopyOnWriteArrayList<String>()
    private val cachedLiveInvidiousNodes = CopyOnWriteArrayList<String>()

    @Volatile
    private var lastRegistryFetchMs: Long = 0L

    @Volatile
    private var cachedYtVisitorData: String? = null

    @Volatile
    private var cachedYtVisitorAtMs: Long = 0L

    private val accentPalette = listOf(
        0xFF00E5A3L,
        0xFF2EE5FFL,
        0xFFFF5C7CL,
        0xFFFFB84DL,
        0xFFA78BFAL
    )

    private val instrumentalKeywords = listOf(
        "instrumental", "type beat", "karaoke", "backing track", "bgm",
        "dubstep", "riddim", "sample pack", "drum loop", "synth loop",
        "no vocals", "minus one"
    )

    private val bhojpuriArtists = listOf(
        "pawan singh", "khesari lal", "shilpi raj", "neelkamal", "nirahua",
        "dinesh lal yadav", "ritesh pandey", "pramod premi", "awdhesh premi",
        "ankush raja", "arvind akela", "kallu", "gunjan singh", "samar singh",
        "akanksha dubey", "antrra singh", "indus sonali", "manoj tiwari",
        "ravi kishan", "kalpana patowary", "bhojpuri"
    )

    private val punjabiArtists = listOf(
        "diljit dosanjh", "karan aujla", "ap dhillon", "sidhu moose wala",
        "shubh", "guru randhawa", "harrdy sandhu", "ammy virk", "parmish verma",
        "jass manak", "bohemia", "babbu maan", "gippy grewal", "gurinder gill",
        "talwiinder", "nimrat khaira", "sunanda sharma", "b praak", "jaani",
        "jordan sandhu", "garry sandhu", "punjabi"
    )

    private val haryanviArtists = listOf(
        "sapna choudhary", "masoom sharma", "renuka panwar", "diler kharkiya",
        "gulzaar chhaniwala", "pranjal dahiya", "khasa aala chahar", "raju punjabi",
        "amit saini rohtakiya", "ajay hooda", "kd ", "md ", "haryanvi"
    )

    private val retro90sArtists = listOf(
        "kumar sanu", "udit narayan", "alka yagnik", "sonu nigam", "lata mangeshkar",
        "kishore kumar", "asha bhosle", "abhijeet", "kavita krishnamurthy",
        "hariharan", "mohammed rafi", "mukesh", "jagjit singh", "sp balasubrahmanyam",
        "sadhana sargam", "poornima", "vinod rathod", "roop kumar rathod"
    )

    private val devotionalKeywords = listOf(
        "bhajan", "aarti", "chalisa", "mantra", "hanuman", "mahadev", "shiv",
        "shiva", "bholenath", "krishna", "radhe", "kanha", "shri ram", "ram siya",
        "mata rani", "durga", "ganesh", "ganpati", "sai baba", "khatu shyam",
        "bhakti", "stotram", "gayatri", "namo namo", "hansraj raghuwanshi",
        "gulshan kumar", "lakhbir singh", "jaya kishori", "anuradha paudwal"
    )

    private val romanticArtists = listOf(
        "arijit singh", "atif aslam", "shreya ghoshal", "jubin nautiyal",
        "arman malik", "vishal mishra", "darshan raval", "palak muchhal",
        "mohit chauhan", "rahat fateh ali khan", "sachet", "parampara",
        "mithoon", "kk", "pritam", "asees kaur", "shilpa rao"
    )

    private val partyArtists = listOf(
        "badshah", "yo yo honey singh", "honey singh", "neha kakkar",
        "tony kakkar", "mika singh", "raftaar", "ikakka", "divine",
        "nucleya", "dj chetas", "sukhe", "tanishk bagchi"
    )

    private val globalPopArtists = listOf(
        "ed sheeran", "the weeknd", "taylor swift", "dua lipa", "justin bieber",
        "ariana grande", "billie eilish", "bruno mars", "coldplay", "maroon 5",
        "drake", "charlie puth", "shawn mendes", "imagine dragons", "post malone",
        "olivia rodrigo", "sabrina carpenter", "adele", "sia", "alan walker"
    )

    private val southArtists = listOf(
        "anirudh", "a.r. rahman", "ar rahman", "ilaiyaraaja", "devi sri prasad",
        "thaman", "sid sriram", "yuvan shankar raja", "harris jayaraj", "vijay antony",
        "gv prakash", "hesam abdul wahab", "sushin shyam", "spb", "k.j. yesudas",
        "tamil", "telugu", "malayalam", "kannada", "kollywood", "tollywood"
    )

    private val hindiMasterQueries = listOf(
        "Top Hindi Bollywood Songs 2025",
        "Latest Bollywood Hindi Film Superhits 2024",
        "Arijit Singh Best Hindi Romantic Songs",
        "Arijit Singh Sad Heartbreak Bollywood",
        "Shreya Ghoshal Evergreen Hindi Superhits",
        "Atif Aslam Best Hindi Love Songs",
        "Jubin Nautiyal Latest Hindi Hits",
        "Vishal Mishra Top Hindi Songs",
        "Armaan Malik Romantic Bollywood Hits",
        "Darshan Raval Hindi Love Songs",
        "Sachet Tandon Parampara Bollywood",
        "Palak Muchhal Asees Kaur Hindi Hits",
        "Shilpa Rao Monali Thakur Hindi",
        "Mohit Chauhan Rockstar Hindi Hits",
        "KK Krishnakumar Kunnath Evergreen",
        "Sonu Nigam Best Bollywood Collection",
        "Shaan Best Hindi Romantic Songs",
        "Sunidhi Chauhan Bollywood Dance Hits",
        "Neha Kakkar Tony Kakkar Party Hindi",
        "Badshah Yo Yo Honey Singh Hindi Rap",
        "Mika Singh Sukhwinder Singh Bollywood",
        "Rahat Fateh Ali Khan Hindi Sufi",
        "Kailash Kher Hindi Sufi Collection",
        "B Praak Hindi Sad Emotional Hits",
        "Stebin Ben Papon Hindi Romantic",
        "Amit Trivedi Bollywood Best Songs",
        "Pritam Chakraborty Bollywood Superhits",
        "A.R. Rahman Hindi Film Soundtracks",
        "Vishal-Shekhar Hindi Dance Hits",
        "Shankar-Ehsaan-Loy Bollywood Gold",
        "Mithoon Tum Hi Ho Hindi Classics",
        "Salim-Sulaiman Sachin-Jigar Hindi",
        "Himesh Reshammiya 2000s Bollywood Hits",
        "Nadeem-Shravan 90s Hindi Classics",
        "Jatin-Lalit DDLJ Mohabbatein Hits",
        "Anu Malik 90s Bollywood Evergreen",
        "Kumar Sanu 90s Romantic Hindi Hits",
        "Udit Narayan Alka Yagnik 90s Gold",
        "Abhijeet Kavita Krishnamurthy Hindi",
        "Sadhana Sargam Hariharan Hindi Gold",
        "Roop Kumar Rathod Vinod Rathod Hindi",
        "Lata Mangeshkar Evergreen Hindi Classics",
        "Kishore Kumar Top 50 Retro Hindi",
        "Mohammed Rafi Golden Hits Hindi",
        "Asha Bhosle RD Burman Retro Classics",
        "Mukesh Old Classic Bollywood Hindi",
        "Jagjit Singh Best Hindi Ghazals",
        "Hemant Kumar Manna Dey Hindi Old",
        "SD Burman Laxmikant Pyarelal Hindi",
        "Kalyanji Anandji Bappi Lahiri Disco",
        "Rajesh Roshan Hindi Retro Classics",
        "Coke Studio India Hindi Unplugged",
        "MTV Unplugged Bollywood Acoustic",
        "Hindi Lofi Slowed Reverb Midnight",
        "Bollywood Mashup DJ Remix Party",
        "Hindi Deshbhakti Patriotic Songs",
        "Hindi Monsoon Rain Romantic Songs",
        "Hindi Wedding Sangeet Dance Songs",
        "Hindi Workout Gym Motivation Songs",
        "Shankar Mahadevan Bollywood Hits",
        "Kunal Ganjawala Lucky Ali Hindi",
        "Adnan Sami Jal Band Hindi Songs",
        "Usha Uthup Alisha Chinai Hindi",
        "Daler Mehndi Bollywood Party",
        "Babul Supriyo Shreya Bollywood",
        "Rochak Kohli Tanishk Bagchi Hindi",
        "Ankit Tiwari Aashiqui Hindi Hits",
        "Gajendra Verma Prateek Kuhad Indie",
        "Anuv Jain Ritviz Indian Indie Hindi",
        "Zaeden King Maan Meri Jaan Hindi",
        "MC Stan Divine Raftaar Hindi Rap",
        "Ikka Badshah Desi Hip Hop Hindi",
        "Aashiqui 2 Kabir Singh Animal Hindi",
        "Rockstar Tamasha Yeh Jawaani Hindi",
        "Stree 2 Bhool Bhulaiyaa 3 Jawan Hindi",
        "Pathaan Fighter Dunki Bollywood Songs",
        "Brahmāstra Tu Jhoothi Main Makkaar Hindi",
        "Shershaah Kalank Ae Dil Hai Mushkil",
        "Bajirao Mastani Padmaavat Hindi",
        "Ram Leela Dil Se Jab We Met Hindi",
        "Veer Zaara Kal Ho Naa Ho Kabhi Khushi",
        "3 Idiots Zindagi Na Milegi Dobara",
        "Dil Chahta Hai Lagaan Rang De Basanti",
        "Karan Johar YRF Love Songs Hindi",
        "T-Series Top Hindi Romantic Hits",
        "Sony Music India Bollywood Hits",
        "Zee Music Company Latest Hindi",
        "Saregama Carvaan Old Hindi Songs",
        "Bollywood Trending Viral Songs 2025",
        "Arijit Singh Trending Romantic Songs"
    )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun searchWorldwideSongs(
        query: String,
        limit: Int = 40,
        page: Int = 1,
        customApiUrl: String? = null,
        enabledProviders: Set<String> = DEFAULT_API_PROVIDERS,
        onPartialResults: ((List<Track>) -> Unit)? = null
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        try {
            val normalizedCacheQuery = query.trim().lowercase()
            val cacheKey = "$normalizedCacheQuery|$page|${enabledProviders.hashCode()}|${customApiUrl.orEmpty()}"
            val cached = searchCache[cacheKey]
            if (cached != null && (System.currentTimeMillis() - cached.timestampMs) < searchCacheTtlMs) {
                onPartialResults?.invoke(cached.tracks)
                return@withContext Result.success(cached.tracks)
            }

            val allowInstrumental = instrumentalKeywords.any { query.contains(it, ignoreCase = true) } ||
                query.contains("beat", ignoreCase = true)

            coroutineScope {
                val ytCatalogDeferred = async {
                    val hasYtCatalog = listOf(
                        "YT_INNERTUBE_WEB_REMIX", "YT_INNERTUBE_WEB",
                        "YT_INNERTUBE_ANDROID_MUSIC", "YT_INNERTUBE_ANDROID",
                        "ULTRA_5000_AUDIO_MESH", "SOUNDLOOP_HYBRID_ROUTER",
                        "GLOBAL_ZERO_DROP_ROUTER"
                    ).any { it in enabledProviders }
                    if (hasYtCatalog && page <= 3) {
                        val effectiveQuery = when (page) {
                            1 -> query
                            2 -> "$query official song"
                            else -> "$query original audio"
                        }
                        searchYoutubeMusicCatalog(effectiveQuery, limit = 22, allowInstrumental = allowInstrumental)
                    } else emptyList()
                }
                val jioDirectDeferred = async {
                    if (enabledProviders.any {
                            it.startsWith("JIOSAAVN") ||
                                it.startsWith("SAAVN_MIRROR") ||
                                it == "ULTRA_5000_AUDIO_MESH" ||
                                it == "SOUNDLOOP_HYBRID_ROUTER" ||
                                it == "GLOBAL_ZERO_DROP_ROUTER"
                        }
                    ) {
                        searchJioSaavnDirect(query, limit, strictCategory = null, page = page)
                    } else emptyList()
                }
                val jioChartsDeferred = async {
                    if (("JIOSAAVN_CHARTS" in enabledProviders || "JIOSAAVN_TRENDING_TODAY" in enabledProviders || "JIOSAAVN_CHART_HINDI_50" in enabledProviders) && page == 1) {
                        val qLower = query.lowercase()
                        fetchJioSaavnChartPlaylist("110858205", 10, strictCategory = null)
                            .filter { "${it.title} ${it.artist} ${it.album}".lowercase().contains(qLower.take(4)) }
                    } else emptyList()
                }
                val jioHindiVaultDeferred = async {
                    val hasHindiVault = listOf(
                        "JIOSAAVN_HINDI_HITS", "JIOSAAVN_ROMANTIC", "JIOSAAVN_90S_RETRO",
                        "JIOSAAVN_BOLLYWOOD_2025", "JIOSAAVN_BOLLYWOOD_2010S", "JIOSAAVN_BOLLYWOOD_2000S",
                        "JIOSAAVN_ARIJIT_SINGH", "JIOSAAVN_TSERIES_HITS"
                    ).any { it in enabledProviders }
                    if (hasHindiVault && page <= 2) {
                        searchJioSaavnDirect("$query hindi song", 8, strictCategory = null, page = page)
                    } else emptyList()
                }
                val jioRegionalDeferred = async {
                    val hasRegional = listOf(
                        "JIOSAAVN_BHOJPURI", "JIOSAAVN_PUNJABI", "JIOSAAVN_HARYANVI",
                        "JIOSAAVN_TAMIL", "JIOSAAVN_TELUGU", "JIOSAAVN_MALAYALAM",
                        "JIOSAAVN_KANNADA", "JIOSAAVN_MARATHI", "JIOSAAVN_BENGALI",
                        "JIOSAAVN_GUJARATI", "JIOSAAVN_RAJASTHANI", "JIOSAAVN_ODIA",
                        "JIOSAAVN_ASSAMESE", "JIOSAAVN_SUFI_URDU", "JIOSAAVN_DEVOTIONAL",
                        "JIOSAAVN_LOFI_PARTY", "JIOSAAVN_PAWAN_KHESARI", "JIOSAAVN_DILJIT_DOSANJH",
                        "JIOSAAVN_ANIRUDH_TAMIL", "JIOSAAVN_SID_SRIRAM_SOUTH", "JIOSAAVN_MARATHI_AJAY_ATUL",
                        "JIOSAAVN_BANGLA_RABINDRA", "JIOSAAVN_GUJARATI_GARBA_DJ"
                    ).any { it in enabledProviders }
                    if (hasRegional && page == 1) {
                        searchJioSaavnDirect("$query bhojpuri punjabi tamil telugu", 8, strictCategory = null, page = 1)
                    } else emptyList()
                }
                val saavnMirror1Deferred = async {
                    if (("SAAVN_MIRROR_1" in enabledProviders || "SAAVN_MIRROR_5" in enabledProviders) && page <= 2) {
                        searchSaavnFromMirrorHost("https://saavn.sumit.co", query, 12, strictCategory = null, page = page)
                    } else emptyList()
                }
                val saavnMirror2Deferred = async {
                    if (("SAAVN_MIRROR_2" in enabledProviders || "SAAVN_MIRROR_6" in enabledProviders) && page <= 2) {
                        searchSaavnFromMirrorHost("https://saavn.dev", query, 12, strictCategory = null, page = page)
                    } else emptyList()
                }
                val saavnMirror3Deferred = async {
                    if (("SAAVN_MIRROR_3" in enabledProviders || "SAAVN_MIRROR_7" in enabledProviders) && page == 1) {
                        searchSaavnFromMirrorHost("https://jiosaavn-api-privatecvc2.vercel.app", query, 8, strictCategory = null, page = page)
                    } else emptyList()
                }
                val saavnMirror4Deferred = async {
                    if (("SAAVN_MIRROR_4" in enabledProviders || "SAAVN_MIRROR_8" in enabledProviders) && page == 1) {
                        searchSaavnFromMirrorHost("https://saavn.me", query, 8, strictCategory = null, page = page)
                    } else emptyList()
                }
                val pipedNodes = buildPipedNodeList(enabledProviders)
                val invidiousNodes = buildInvidiousNodeList(enabledProviders)
                val pipedDeferred = async {
                    if (pipedNodes.isNotEmpty() && page <= 2) {
                        val effectiveQuery = if (page == 1) query else "$query full song"
                        searchPipedFullSongs(effectiveQuery, 5, allowInstrumental, pipedNodes, invidiousNodes)
                    } else emptyList()
                }
                val jamendoDeferred = async {
                    if ("JAMENDO" in enabledProviders || "JAMENDO_ALBUMS" in enabledProviders || "JAMENDO_NEW_RELEASES" in enabledProviders) {
                        val jamLimit = if ("JAMENDO_ALBUMS" in enabledProviders) 12 else 8
                        searchJamendoFullSongs(query, jamLimit, offset = (page - 1) * jamLimit)
                    } else emptyList()
                }
                val audiusDeferred = async {
                    if (("AUDIUS" in enabledProviders || "AUDIUS_MIRROR_DP1" in enabledProviders || "AUDIUS_MIRROR_DP2" in enabledProviders || "AUDIUS_MIRROR_DP3" in enabledProviders) && page <= 2) {
                        searchAudiusFullSongs(query, 8, allowInstrumental, offset = (page - 1) * 8)
                    } else emptyList()
                }
                val audiusTrendDeferred = async {
                    if (("AUDIUS_TRENDING" in enabledProviders || "AUDIUS_UNDERGROUND" in enabledProviders) && page == 1) {
                        val qTokens = query.lowercase().split(" ").filter { it.length >= 2 }
                        fetchAudiusTrending(14).filter { tr ->
                            qTokens.isEmpty() || qTokens.any { it in "${tr.title} ${tr.artist}".lowercase() }
                        }
                    } else emptyList()
                }
                val archiveDeferred = async {
                    if ("ARCHIVE" in enabledProviders && page <= 2) {
                        searchInternetArchiveFullSongs(query, 5, page = page)
                    } else emptyList()
                }
                val wikimediaDeferred = async {
                    if ("WIKIMEDIA" in enabledProviders && page <= 2) {
                        searchWikimediaAudio(query, 6, offset = (page - 1) * 6)
                    } else emptyList()
                }
                val openWhydDeferred = async {
                    if ("OPENWHYD" in enabledProviders && page == 1) {
                        searchOpenWhydGlobalPairs(query, 5)
                    } else emptyList()
                }
                val deezerSearchDeferred = async {
                    if (("DEEZER_SEARCH" in enabledProviders || "DEEZER_ARTISTS" in enabledProviders) && page <= 2) {
                        discoverGlobalTitlesFromDeezer(query, 6, indexOffset = (page - 1) * 6)
                    } else emptyList()
                }
                val deezerChartsDeferred = async {
                    if ("DEEZER_CHARTS" in enabledProviders && page == 1) {
                        discoverDeezerChartTitles(query, 5)
                    } else emptyList()
                }
                val deezerAlbumsDeferred = async {
                    if ("DEEZER_ALBUMS" in enabledProviders && page == 1) {
                        discoverDeezerAlbumPairs(query, 4)
                    } else emptyList()
                }
                val appleIndiaDeferred = async {
                    if ("APPLE_INDIA" in enabledProviders && page <= 2) {
                        discoverAppleIndiaTitles(query, 6, offset = (page - 1) * 6)
                    } else emptyList()
                }
                val appleRssIndiaDeferred = async {
                    if ("APPLE_RSS_INDIA" in enabledProviders && page == 1) {
                        discoverAppleRssIndiaTitles(query, 5)
                    } else emptyList()
                }
                val appleGlobalDeferred = async {
                    val hasIntlApple = listOf(
                        "APPLE_GLOBAL", "APPLE_GB", "APPLE_AE", "APPLE_CA", "APPLE_AU",
                        "APPLE_PK", "APPLE_BD", "APPLE_KR", "APPLE_JP",
                        "APPLE_IT", "APPLE_ES", "APPLE_BR", "APPLE_MX", "APPLE_NL",
                        "APPLE_SE", "APPLE_NO", "APPLE_CH", "APPLE_AT", "APPLE_ID",
                        "APPLE_TH", "APPLE_PH", "APPLE_VN", "APPLE_ZA", "APPLE_NG",
                        "APPLE_EG", "APPLE_SA", "APPLE_TR", "APPLE_NZ", "APPLE_IE"
                    ).any { it in enabledProviders }
                    if (hasIntlApple && page == 1) {
                        discoverAppleGlobalTitles(query, 5)
                    } else emptyList()
                }
                val appleIntlCountryDeferred = async {
                    val country = when {
                        "APPLE_GB" in enabledProviders -> "gb"
                        "APPLE_AE" in enabledProviders -> "ae"
                        "APPLE_PK" in enabledProviders -> "pk"
                        "APPLE_CA" in enabledProviders -> "ca"
                        else -> null
                    }
                    if (country != null && page == 2) {
                        discoverAppleByCountry(country, query, 5, offset = 0)
                    } else emptyList()
                }
                val musicBrainzDeferred = async {
                    if (("MUSICBRAINZ" in enabledProviders || "MUSICBRAINZ_ARTISTS" in enabledProviders) && page <= 2) {
                        discoverGlobalTitlesFromMusicBrainz(query, 5, offset = (page - 1) * 5)
                    } else emptyList()
                }
                val musicBrainzAlbumsDeferred = async {
                    if ("MUSICBRAINZ_ALBUMS" in enabledProviders && page == 1) {
                        discoverMusicBrainzAlbumPairs(query, 4)
                    } else emptyList()
                }
                val listenBrainzDeferred = async {
                    if (("LISTENBRAINZ" in enabledProviders || "LISTENBRAINZ_RADIO" in enabledProviders || "LISTENBRAINZ_EXPLORE" in enabledProviders) && page == 1) {
                        discoverFromListenBrainz(query, 5)
                    } else emptyList()
                }
                val lyricsOvhSuggestDeferred = async {
                    if (("LYRICS_OVH_SUGGEST" in enabledProviders || "LYRICS_OVH_TEXT" in enabledProviders) && page == 1) {
                        discoverLyricsOvhSuggest(query, 5)
                    } else emptyList()
                }
                val audioDbDeferred = async {
                    if (("THEAUDIODB" in enabledProviders || "THEAUDIODB_MV" in enabledProviders || "THEAUDIODB_TOP10" in enabledProviders) && page == 1) {
                        discoverTheAudioDbPairs(query, 4)
                    } else emptyList()
                }
                val lyricLineDeferred = async {
                    if (("LRCLIB_SEARCH" in enabledProviders || "LRCLIB_SYNCED" in enabledProviders) && page == 1 && query.trim().length >= 3) {
                        discoverSongsByLyricLine(query, 5)
                    } else emptyList()
                }
                val customDeferred = async {
                    if (("CUSTOM_API" in enabledProviders || "CUSTOM_VIDEO_API" in enabledProviders) && !customApiUrl.isNullOrBlank()) {
                        searchCustomApi(customApiUrl, query, 12)
                    } else emptyList()
                }

                // Single shared wall-clock deadline so stalled mirrors never stack timeouts!
                val deadlineMs = android.os.SystemClock.elapsedRealtime() + 1_900L
                val fastWaveChannel = Channel<List<Track>>(Channel.UNLIMITED)
                val fastJobs = listOf(jioDirectDeferred, ytCatalogDeferred, saavnMirror1Deferred, saavnMirror2Deferred)
                fastJobs.forEach { d ->
                    d.invokeOnCompletion { cause ->
                        if (cause == null && d.isCompleted && !d.isCancelled) {
                            val list = runCatching { d.getCompleted() }.getOrDefault(emptyList())
                            if (list.isNotEmpty()) fastWaveChannel.trySend(list)
                        }
                    }
                }
                val emittedKeys = mutableSetOf<String>()
                val partialBuffer = mutableListOf<Track>()
                if (onPartialResults != null) {
                    val fastDeadline = android.os.SystemClock.elapsedRealtime() + 950L
                    var fastReceived = 0
                    while (fastReceived < 2) {
                        val waitMs = fastDeadline - android.os.SystemClock.elapsedRealtime()
                        if (waitMs <= 0L) break
                        val chunk = withTimeoutOrNull(waitMs) { fastWaveChannel.receive() } ?: break
                        fastReceived++
                        var addedAny = false
                        chunk.forEach { tr ->
                            if (emittedKeys.add(normalizeKey(tr.title, tr.artist))) {
                                partialBuffer.add(tr)
                                addedAny = true
                            }
                        }
                        if (addedAny) {
                            onPartialResults(partialBuffer.toList())
                        }
                    }
                }

                suspend fun <T> awaitBeforeDeadline(deferred: Deferred<T>): T? {
                    val remaining = deadlineMs - android.os.SystemClock.elapsedRealtime()
                    if (remaining <= 0L) return if (deferred.isCompleted && !deferred.isCancelled) runCatching { deferred.getCompleted() }.getOrNull() else null
                    return runCatching { withTimeoutOrNull(remaining) { deferred.await() } }.getOrNull()
                }

                val ytTracks = awaitBeforeDeadline(ytCatalogDeferred).orEmpty()
                val jioTracks = awaitBeforeDeadline(jioDirectDeferred).orEmpty() +
                    awaitBeforeDeadline(jioChartsDeferred).orEmpty() +
                    awaitBeforeDeadline(jioHindiVaultDeferred).orEmpty() +
                    awaitBeforeDeadline(jioRegionalDeferred).orEmpty() +
                    awaitBeforeDeadline(saavnMirror1Deferred).orEmpty() +
                    awaitBeforeDeadline(saavnMirror2Deferred).orEmpty() +
                    awaitBeforeDeadline(saavnMirror3Deferred).orEmpty() +
                    awaitBeforeDeadline(saavnMirror4Deferred).orEmpty()
                val pipedTracks = awaitBeforeDeadline(pipedDeferred).orEmpty()
                val jamendoTracks = awaitBeforeDeadline(jamendoDeferred).orEmpty()
                val audiusTracks = awaitBeforeDeadline(audiusDeferred).orEmpty() +
                    awaitBeforeDeadline(audiusTrendDeferred).orEmpty()
                val archiveTracks = awaitBeforeDeadline(archiveDeferred).orEmpty()
                val wikimediaTracks = awaitBeforeDeadline(wikimediaDeferred).orEmpty()
                val discoveredPairs = awaitBeforeDeadline(deezerSearchDeferred).orEmpty() +
                    awaitBeforeDeadline(deezerChartsDeferred).orEmpty() +
                    awaitBeforeDeadline(deezerAlbumsDeferred).orEmpty() +
                    awaitBeforeDeadline(appleIndiaDeferred).orEmpty() +
                    awaitBeforeDeadline(appleRssIndiaDeferred).orEmpty() +
                    awaitBeforeDeadline(appleGlobalDeferred).orEmpty() +
                    awaitBeforeDeadline(appleIntlCountryDeferred).orEmpty() +
                    awaitBeforeDeadline(musicBrainzDeferred).orEmpty() +
                    awaitBeforeDeadline(musicBrainzAlbumsDeferred).orEmpty() +
                    awaitBeforeDeadline(listenBrainzDeferred).orEmpty() +
                    awaitBeforeDeadline(openWhydDeferred).orEmpty() +
                    awaitBeforeDeadline(lyricsOvhSuggestDeferred).orEmpty() +
                    awaitBeforeDeadline(audioDbDeferred).orEmpty()
                val lyricLineMatches = awaitBeforeDeadline(lyricLineDeferred).orEmpty()
                val customTracks = awaitBeforeDeadline(customDeferred).orEmpty()

                val allDeferreds = listOf(
                    ytCatalogDeferred, jioDirectDeferred, jioChartsDeferred, jioHindiVaultDeferred,
                    jioRegionalDeferred, saavnMirror1Deferred, saavnMirror2Deferred, saavnMirror3Deferred,
                    saavnMirror4Deferred, pipedDeferred, jamendoDeferred, audiusDeferred, audiusTrendDeferred,
                    archiveDeferred, wikimediaDeferred, openWhydDeferred, deezerSearchDeferred,
                    deezerChartsDeferred, deezerAlbumsDeferred, appleIndiaDeferred, appleRssIndiaDeferred,
                    appleGlobalDeferred, appleIntlCountryDeferred, musicBrainzDeferred, musicBrainzAlbumsDeferred,
                    listenBrainzDeferred, lyricsOvhSuggestDeferred, audioDbDeferred, lyricLineDeferred, customDeferred
                )
                allDeferreds.forEach { if (it.isActive) it.cancel() }
                fastWaveChannel.close()

                val seenKeys = mutableSetOf<String>()
                val combined = mutableListOf<Track>()

                fun addTrack(track: Track) {
                    val key = normalizeKey(track.title, track.artist)
                    if (seenKeys.add(key)) {
                        combined.add(track)
                    }
                }

                customTracks.forEach(::addTrack)

                val canResolveSaavn = enabledProviders.any {
                    it.startsWith("JIOSAAVN") ||
                        it.startsWith("SAAVN_MIRROR") ||
                        it == "GLOBAL_ZERO_DROP_ROUTER"
                }

                // Resolve tracks matched directly by a middle lyric line (attaching full synced lyrics)
                val resolvedLyricTracks = if (lyricLineMatches.isNotEmpty()) {
                    runCatching {
                        withTimeoutOrNull(950L) {
                            lyricLineMatches.take(4).map { match ->
                                async {
                                    runCatching {
                                        val saavnHit = if (canResolveSaavn) {
                                            searchJioSaavnDirect("${match.title} ${match.artist}", 3, strictCategory = null)
                                                .firstOrNull { isStrictTrackMatch(it.title, it.artist, match.title, match.artist) }
                                        } else null
                                        val resolved = saavnHit ?: ytTracks.firstOrNull {
                                            isStrictTrackMatch(it.title, it.artist, match.title, match.artist)
                                        }
                                        resolved?.let {
                                            if (match.lyrics.isNotEmpty()) it.copy(lyrics = match.lyrics) else it
                                        }
                                    }.getOrNull()
                                }
                            }.mapNotNull { it.await() }
                        }
                    }.getOrNull().orEmpty()
                } else emptyList()

                resolvedLyricTracks.forEach(::addTrack)
                // Add top JioSaavn direct matches + worldwide YouTube Music catalog tracks
                jioTracks.forEach(::addTrack)
                ytTracks.forEach(::addTrack)
                pipedTracks.forEach(::addTrack)

                val unresolvedPairs = discoveredPairs.distinctBy { normalizeKey(it.first, it.second) }.filter { (t, a) ->
                    !seenKeys.contains(normalizeKey(t, a))
                }.take(5)

                val resolvedCrossTracks = if (unresolvedPairs.isNotEmpty() && combined.size < 22) {
                    runCatching {
                        withTimeoutOrNull(950L) {
                            unresolvedPairs.map { (t, a) ->
                                async {
                                    runCatching {
                                        val saavnRes = if (canResolveSaavn) {
                                            searchJioSaavnDirect("$t $a", 3, strictCategory = null)
                                                .firstOrNull { isStrictTrackMatch(it.title, it.artist, t, a) }
                                        } else null
                                        saavnRes ?: searchYoutubeMusicCatalog("$t $a", limit = 4, allowInstrumental = allowInstrumental)
                                            .firstOrNull { isStrictTrackMatch(it.title, it.artist, t, a) }
                                    }.getOrNull()
                                }
                            }.mapNotNull { it.await() }
                        }
                    }.getOrNull().orEmpty()
                } else {
                    emptyList()
                }

                resolvedCrossTracks.forEach(::addTrack)
                if (combined.size < 8) {
                    jamendoTracks.forEach(::addTrack)
                    audiusTracks.forEach(::addTrack)
                    archiveTracks.forEach(::addTrack)
                    wikimediaTracks.forEach(::addTrack)
                }

                // Enforce original song + singer matching (reject fake remixes/covers/slowed/reverb unless explicitly searched)
                val qLow = normalizedCacheQuery
                val nonOriginalTerms = listOf(
                    "remix", "dj mix", "dj remix", "slowed", "reverb", "lofi", "lo-fi",
                    "sped up", "nightcore", "chipmunk", "8d audio", "karaoke", "cover",
                    "mashup", "whatsapp status", "status video", "ringtone", "ai cover",
                    "unplugged", "reprise", "female version", "male version", "instrumental"
                )
                val userWantsVariant = nonOriginalTerms.any { it in qLow }
                val qTokens = cleanQueryTerm(query)
                    .lowercase()
                    .split(Regex("[^a-z0-9]+"))
                    .filter { it.length >= 3 && it !in setOf("song", "songs", "official", "full", "audio", "video", "music", "hindi", "original", "the", "and") }
                    .distinct()

                val originalFiltered = if (!userWantsVariant) {
                    combined.filter { tr ->
                        val tLow = tr.title.lowercase()
                        nonOriginalTerms.none { term -> term in tLow }
                    }
                } else combined

                val finalBase = if (originalFiltered.size >= 3) originalFiltered else combined
                val rankedFinal = finalBase.sortedByDescending { tr ->
                    val tLow = tr.title.lowercase()
                    val aLow = tr.artist.lowercase()
                    var score = 0
                    val hits = qTokens.count { tok -> tok in tLow || tok in aLow }
                    score += hits * 35
                    if (qLow.isNotBlank() && qLow in "$tLow $aLow") score += 60
                    if (tr.id.startsWith("sv_")) score += 30 // Official 320kbps studio master
                    if ("official audio" in tLow || "full song" in tLow || "- topic" in aLow) score += 25
                    if (!userWantsVariant && nonOriginalTerms.any { it in tLow }) score -= 120
                    if (tr.durationMs in 110_000L..420_000L) score += 15
                    score
                }

                if (rankedFinal.isNotEmpty()) {
                    if (searchCache.size >= 80) searchCache.clear()
                    searchCache[cacheKey] = SearchCacheEntry(rankedFinal, System.currentTimeMillis())
                }
                Result.success(rankedFinal)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun fetchHindiMegaBatch(batchIndex: Int = 1): List<Track> = withContext(Dispatchers.IO) {
        try {
            val safeBatch = batchIndex.coerceAtLeast(1)
            val queriesPerBatch = 14
            val startIdx = ((safeBatch - 1) * queriesPerBatch) % hindiMasterQueries.size
            val saavnPage = (((safeBatch - 1) * queriesPerBatch) / hindiMasterQueries.size) + 1
            val chosenQueries = (0 until queriesPerBatch).map { offset ->
                hindiMasterQueries[(startIdx + offset) % hindiMasterQueries.size]
            }
            val chartIds = listOf("110858205", "1134543272", "946682072", "158225777", "49")
            val chosenChartId = chartIds[(safeBatch - 1) % chartIds.size]

            coroutineScope {
                val queryJobs = chosenQueries.map { q ->
                    async { searchJioSaavnDirect(q, 20, strictCategory = null, page = saavnPage).map { t ->
                        if (t.genre in setOf("Bhojpuri", "Punjabi", "Haryanvi", "Tamil", "Telugu", "Malayalam", "Kannada", "Marathi", "Bengali", "Gujarati", "Rajasthani", "Odia", "Assamese", "Global Pop")) {
                            t.copy(genre = "Bollywood")
                        } else {
                            t
                        }
                    } }
                }
                val chartJob = async { fetchJioSaavnChartPlaylist(chosenChartId, 20, strictCategory = "Bollywood") }

                (chartJob.await() + queryJobs.flatMap { it.await() })
                    .distinctBy { it.id }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchSongsForSinger(
        singerName: String,
        page: Int = 1,
        customApiUrl: String? = null,
        enabledProviders: Set<String> = DEFAULT_API_PROVIDERS
    ): List<Track> = withContext(Dispatchers.IO) {
        try {
            val clean = singerName.trim()
            if (clean.isBlank()) return@withContext emptyList()
            val safePage = page.coerceAtLeast(1)

            coroutineScope {
                val saavnDirect = async {
                    searchJioSaavnDirect(clean, limit = 25, strictCategory = null, page = safePage)
                }
                val saavnBest = async {
                    searchJioSaavnDirect("$clean best hit songs", limit = 20, strictCategory = null, page = safePage)
                }
                val worldwide = async {
                    searchWorldwideSongs(
                        query = clean,
                        limit = 35,
                        page = safePage,
                        customApiUrl = customApiUrl,
                        enabledProviders = enabledProviders
                    ).getOrDefault(emptyList())
                }
                val combined = saavnDirect.await() + saavnBest.await() + worldwide.await()
                val seen = mutableSetOf<String>()
                combined.filter { tr ->
                    val key = normalizeKey(tr.title, tr.artist)
                    seen.add(key)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchStarterVocalCatalog(): List<Track> = withContext(Dispatchers.IO) {
        try {
            coroutineScope {
                val indiaTopChart = async { fetchJioSaavnChartPlaylist("110858205", 20, strictCategory = "Bollywood") }
                val indiaTrendingHits = async { searchJioSaavnDirect("Trending Bollywood Hindi Songs 2025 2026", 18, strictCategory = "Bollywood", page = 1) }
                val bollyHits = async { searchJioSaavnDirect("Top Bollywood Hindi Film Superhits", 16, strictCategory = "Bollywood", page = 1) }
                val romantic = async { searchJioSaavnDirect("Arijit Singh Shreya Ghoshal Romantic Hindi", 16, strictCategory = "Romantic", page = 1) }
                val romanticNew = async { searchJioSaavnDirect("Vishal Mishra Atif Aslam Jubin Nautiyal Romantic", 14, strictCategory = "Romantic", page = 1) }
                val retro90s = async { searchJioSaavnDirect("Kumar Sanu Udit Narayan Alka Yagnik 90s Hindi", 12, strictCategory = "90s Retro", page = 1) }
                val punjabi = async { searchJioSaavnDirect("Diljit Dosanjh Karan Aujla Punjabi Hit", 12, strictCategory = "Punjabi", page = 1) }
                val tamil = async { searchJioSaavnDirect("Anirudh AR Rahman Tamil Superhit Songs", 10, strictCategory = null, page = 1).map { it.copy(genre = "Tamil") } }
                val telugu = async { searchJioSaavnDirect("Sid Sriram Thaman Devi Sri Prasad Telugu Hits", 10, strictCategory = null, page = 1).map { it.copy(genre = "Telugu") } }
                val malayalam = async { searchJioSaavnDirect("Hesham Abdul Wahab Sushin Shyam Malayalam Hits", 8, strictCategory = null, page = 1).map { it.copy(genre = "Malayalam") } }
                val kannada = async { searchJioSaavnDirect("KGF Kantara Vijay Prakash Kannada Hit Songs", 8, strictCategory = null, page = 1).map { it.copy(genre = "Kannada") } }
                val marathi = async { searchJioSaavnDirect("Ajay Atul Sairat Marathi Superhit Songs", 8, strictCategory = null, page = 1).map { it.copy(genre = "Marathi") } }
                val bengali = async { searchJioSaavnDirect("Anupam Roy Arijit Singh Bengali Bangla Hit Songs", 8, strictCategory = null, page = 1).map { it.copy(genre = "Bengali") } }
                val globalPop = async { searchJioSaavnDirect("Ed Sheeran Weeknd Dua Lipa Taylor Swift", 10, strictCategory = "Global Pop", page = 1) }
                val lofi = async { searchJioSaavnDirect("Hindi Lofi Slowed Reverb Vocal", 8, strictCategory = "Lo-Fi", page = 1) }
                val party = async { searchJioSaavnDirect("Badshah Honey Singh Bollywood Party Song", 8, strictCategory = "Party & EDM", page = 1) }
                val acoustic = async { searchJioSaavnDirect("Bollywood Unplugged Acoustic Coke Studio", 8, strictCategory = "Acoustic", page = 1) }

                val all = indiaTopChart.await() +
                    indiaTrendingHits.await() +
                    romantic.await() +
                    romanticNew.await() +
                    bollyHits.await() +
                    punjabi.await() +
                    retro90s.await() +
                    tamil.await() +
                    telugu.await() +
                    malayalam.await() +
                    kannada.await() +
                    marathi.await() +
                    bengali.await() +
                    globalPop.await() +
                    lofi.await() +
                    party.await() +
                    acoustic.await()

                all.filter { !isRestrictedFromHomeTrack(it) }.distinctBy { it.id }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchMegaBatchCatalog(page: Int = 1): List<Track> = withContext(Dispatchers.IO) {
        try {
            val safePage = page.coerceAtLeast(1)
            val queries = listOf(
                Triple("Top Hindi Bollywood Superhits 2024 2025", "Bollywood", safePage),
                Triple("Trending Viral India Bollywood Songs 2025 2026", "Bollywood", safePage),
                Triple("Pritam Vishal Mishra Mithoon Bollywood Songs", "Bollywood", safePage),
                Triple("Arijit Singh Shreya Ghoshal Romantic Hits", "Romantic", safePage),
                Triple("Atif Aslam Jubin Nautiyal Armaan Malik Love", "Romantic", safePage),
                Triple("Darshan Raval Sachet Parampara Romantic Hindi", "Romantic", safePage),
                Triple("Diljit Dosanjh Karan Aujla Sidhu Moose Wala Punjabi", "Punjabi", safePage),
                Triple("AP Dhillon Shubh B Praak Guru Randhawa Punjabi", "Punjabi", safePage),
                Triple("Anirudh AR Rahman Yuvan Tamil Superhit", "Tamil", safePage),
                Triple("Sid Sriram Thaman Devi Sri Prasad Telugu Hit", "Telugu", safePage),
                Triple("Hesham Abdul Wahab Sushin Shyam Malayalam Hit", "Malayalam", safePage),
                Triple("KGF Kantara Vijay Prakash Kannada Superhit", "Kannada", safePage),
                Triple("Ajay Atul Avadhoot Gupte Marathi Superhit Songs", "Marathi", safePage),
                Triple("Anupam Roy Arijit Singh Bengali Bangla Hit", "Bengali", safePage),
                Triple("Kumar Sanu Udit Narayan Alka Yagnik 90s Retro", "90s Retro", safePage),
                Triple("Sonu Nigam KK Mohit Chauhan Bollywood Classics", "90s Retro", safePage),
                Triple("Badshah Yo Yo Honey Singh Neha Kakkar Party", "Party & EDM", safePage),
                Triple("Hindi Lofi Slowed Reverb Acoustic Chill", "Lo-Fi", safePage),
                Triple("Coke Studio India Unplugged Acoustic Hindi", "Acoustic", safePage),
                Triple("The Weeknd Taylor Swift Ed Sheeran Dua Lipa Pop", "Global Pop", safePage)
            )
            coroutineScope {
                val regionalGenres = setOf(
                    "Tamil", "Telugu", "Malayalam", "Kannada", "Marathi", "Bengali",
                    "Gujarati", "Rajasthani", "Odia", "Assamese", "Urdu / Sufi"
                )
                val jioJobs = queries.map { (q, cat, p) ->
                    async {
                        if (cat in regionalGenres) {
                            searchJioSaavnDirect(q, 16, strictCategory = null, page = p).map { it.copy(genre = cat) }
                        } else {
                            searchJioSaavnDirect(q, 16, strictCategory = cat, page = p)
                        }
                    }
                }
                jioJobs.flatMap { it.await() }
                    .filter { !isRestrictedFromHomeTrack(it) }
                    .distinctBy { it.id }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchLanguageCatalog(language: String, page: Int = 1): List<Track> = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        val queries: List<String> = when (language) {
            "Hindi" -> listOf(
                "Top Bollywood Hindi Film Songs 2024 2025",
                "Arijit Singh Shreya Ghoshal Atif Aslam Hindi",
                "Kumar Sanu Udit Narayan Alka Yagnik Hindi Hits",
                "Pritam Vishal Mishra Mithoon Hindi Superhits"
            )
            "Bhojpuri" -> listOf(
                "Pawan Singh Khesari Lal Yadav Bhojpuri Hit",
                "Shilpi Raj Neelkamal Singh Ritesh Pandey Bhojpuri",
                "Arvind Akela Kallu Pramod Premi Bhojpuri DJ",
                "Nirahua Manoj Tiwari Kalpana Bhojpuri Lokgeet"
            )
            "Punjabi" -> listOf(
                "Diljit Dosanjh Karan Aujla AP Dhillon Punjabi",
                "Sidhu Moose Wala Shubh Guru Randhawa Punjabi",
                "Ammy Virk Harrdy Sandhu Parmish Verma Punjabi",
                "B Praak Babbu Maan Gippy Grewal Punjabi"
            )
            "Haryanvi" -> listOf(
                "Masoom Sharma Renuka Panwar Haryanvi Hit",
                "Sapna Choudhary Gulzaar Chhaniwala Haryanvi",
                "Pranjal Dahiya Khasa Aala Chahar Raju Punjabi",
                "Amit Saini Rohtakiya Diler Kharkiya Haryanvi"
            )
            "Tamil" -> listOf(
                "Anirudh Ravichander A.R. Rahman Tamil Superhit",
                "Yuvan Shankar Raja Harris Jayaraj Tamil Songs",
                "GV Prakash Vijay Antony Tamil Hits",
                "SP Balasubrahmanyam Ilaiyaraaja Tamil Classics"
            )
            "Telugu" -> listOf(
                "Sid Sriram Thaman S Devi Sri Prasad Telugu",
                "Pushpa Kalki RRR Telugu Superhit Songs",
                "MM Keeravani Mani Sharma Telugu Hits",
                "Anirudh Hesham Abdul Wahab Telugu"
            )
            "Malayalam" -> listOf(
                "Hesham Abdul Wahab Sushin Shyam Malayalam",
                "Vineeth Sreenivasan KS Chithra Malayalam",
                "KJ Yesudas M Jayachandran Malayalam Hits"
            )
            "Kannada" -> listOf(
                "KGF Kantara Ravi Basrur Vijay Prakash Kannada",
                "Sanjith Hegde Armaan Malik Kannada Superhits",
                "Puneeth Rajkumar Sonu Nigam Kannada Hits"
            )
            "Marathi" -> listOf(
                "Ajay Atul Sairat Natrang Marathi Superhits",
                "Avadhoot Gupte Vaishali Samant Marathi",
                "Swapnil Bandodkar Bela Shende Marathi Hits"
            )
            "Bengali" -> listOf(
                "Anupam Roy Arijit Singh Bengali Bangla Songs",
                "Rupam Islam Fossils Nachiketa Bangla",
                "Shreya Ghoshal Rabindra Sangeet Bengali"
            )
            "Gujarati" -> listOf(
                "Aditya Gadhvi Kinjal Dave Gujarati Garba",
                "Kirtidan Gadhvi Jigardan Gadhvi Gujarati",
                "Geeta Rabari Osman Mir Gujarati Hits"
            )
            "Rajasthani" -> listOf(
                "Mame Khan Manganiyar Rajasthani Folk",
                "Ghoomar Kesariya Balam Marwari Song",
                "Kapila Choudhary Rajasthani DJ Superhit"
            )
            "Odia" -> listOf(
                "Humane Sagar Aseema Panda Odia Songs",
                "Mantu Chhuria Sambalpuri Superhit Odia",
                "Kuldeep Pattanaik Diptirekha Odia Hits"
            )
            "Assamese" -> listOf(
                "Zubeen Garg Papon Assamese Hit Songs",
                "Bihu Assamese Folk Superhit Songs",
                "Deeplina Deka Shankuraj Konwar Assamese"
            )
            "Urdu / Sufi" -> listOf(
                "Nusrat Fateh Ali Khan Qawwali Sufi",
                "Rahat Fateh Ali Khan Abida Parveen Sufi",
                "Jagjit Singh Ghulam Ali Mehdi Hassan Ghazals"
            )
            "Devotional" -> listOf(
                "Hanuman Chalisa Shiv Bhajan Bhakti Hindi",
                "Jaya Kishori Lakhbir Singh Lakkha Khatu Shyam",
                "Gulshan Kumar Anuradha Paudwal Aarti Mantra"
            )
            "English & Global" -> listOf(
                "Ed Sheeran The Weeknd Taylor Swift Dua Lipa",
                "Justin Bieber Bruno Mars Ariana Grande Pop",
                "Billie Eilish Coldplay Imagine Dragons"
            )
            else -> return@withContext fetchMegaBatchCatalog(safePage)
        }

        coroutineScope {
            val strictGenre = when (language) {
                "Hindi" -> "Bollywood"
                "Bhojpuri" -> "Bhojpuri"
                "Punjabi" -> "Punjabi"
                "Haryanvi" -> "Haryanvi"
                "Devotional" -> "Devotional"
                "English & Global" -> "Global Pop"
                else -> null
            }
            val saavnTasks = queries.map { q ->
                async {
                    searchJioSaavnDirect(q, 18, strictCategory = strictGenre, page = safePage)
                        .map { t -> if (strictGenre == null) t.copy(genre = language) else t }
                }
            }
            val extraGlobal = if (language == "English & Global") {
                listOf(
                    async { searchJamendoFullSongs("vocal pop rock indie", 15, offset = (safePage - 1) * 15) },
                    async { searchAudiusFullSongs("pop dance", 12, allowInstrumental = false, offset = (safePage - 1) * 12) }
                )
            } else {
                emptyList()
            }
            (saavnTasks.flatMap { it.await() } + extraGlobal.flatMap { it.await() }).distinctBy { it.id }
        }
    }

    suspend fun fetchGenreVocalTracks(genre: String, page: Int = 1): List<Track> = withContext(Dispatchers.IO) {
        val bank: List<String> = when (genre) {
            "Bollywood" -> listOf(
                "Latest Bollywood Hindi Film Songs Arijit Singh",
                "Top Hindi Bollywood Superhit Songs",
                "Pritam Amitabh Bhattacharya Bollywood Hits",
                "Vishal Shekhar Shankar Ehsaan Loy Hindi",
                "Sunidhi Chauhan Shreya Ghoshal Bollywood",
                "2024 2025 New Hindi Film Songs",
                "Salim Sulaiman Sachin Jigar Hindi Hits",
                "Mohit Chauhan KK Bollywood Evergreen"
            )
            "Bhojpuri" -> listOf(
                "Bhojpuri Superhit Pawan Singh Khesari Lal Yadav",
                "Shilpi Raj Neelkamal Singh Ritesh Pandey Bhojpuri",
                "Arvind Akela Kallu Pramod Premi Bhojpuri",
                "Nirahua Dinesh Lal Gunjan Singh Bhojpuri",
                "Awdhesh Premi Samar Singh Bhojpuri DJ",
                "Manoj Tiwari Kalpana Bhojpuri Lokgeet"
            )
            "Punjabi" -> listOf(
                "Punjabi Top Hits Diljit Dosanjh Karan Aujla AP Dhillon",
                "Shubh Sidhu Moose Wala Guru Randhawa Punjabi",
                "Ammy Virk Harrdy Sandhu Parmish Verma Punjabi",
                "B Praak Jaani Babbu Maan Punjabi Sad Romantic",
                "Gippy Grewal Talwiinder Garry Sandhu Punjabi",
                "Yo Yo Honey Singh Jass Manak Punjabi Beats"
            )
            "South Hits" -> listOf(
                "Anirudh Ravichander A.R. Rahman Tamil Telugu Superhit Songs",
                "Sid Sriram Thaman Devi Sri Prasad Malayalam Kannada Hits",
                "Yuvan Shankar Raja Harris Jayaraj Tamil Hits",
                "GV Prakash Vijay Antony Hesham Abdul Wahab",
                "Pushpa Kalki Leo Jailer South India Songs",
                "SPB Ilaiyaraaja Evergreen Tamil Telugu"
            )
            "Romantic" -> listOf(
                "Arijit Singh Atif Aslam Hindi Romantic Love Songs",
                "Shreya Ghoshal Vishal Mishra Jubin Nautiyal Romantic",
                "Armaan Malik Darshan Raval Palak Muchhal Love",
                "Rahat Fateh Ali Khan Sachet Parampara Romantic",
                "Mithoon Asees Kaur Shilpa Rao Hindi Love",
                "Mohit Chauhan KK Sad Romantic Hindi"
            )
            "90s Retro" -> listOf(
                "Kumar Sanu Udit Narayan Alka Yagnik 90s Bollywood",
                "Sonu Nigam Kishore Kumar Lata Mangeshkar Retro Hindi",
                "Asha Bhosle Mohammed Rafi Mukesh Old Classic",
                "Abhijeet Kavita Krishnamurthy 90s Love Songs",
                "Hariharan Sadhana Sargam Jagjit Singh Ghazals",
                "Nadeem Shravan Jatin Lalit 90s Hits"
            )
            "Devotional" -> listOf(
                "Hindi Bhajan Hanuman Chalisa Shiv Bhakti",
                "Krishna Bhajan Aarti Hansraj Raghuwanshi Jubin",
                "Gulshan Kumar Anuradha Paudwal Devi Maa Aarti",
                "Jaya Kishori Lakhbir Singh Lakkha Khatu Shyam",
                "Ganesh Aarti Gayatri Mantra Shri Ram Bhajan",
                "Bholenath Mahadev Har Har Shambhu Bhakti"
            )
            "Haryanvi" -> listOf(
                "Haryanvi Hit Songs Masoom Sharma Renuka Panwar",
                "Sapna Choudhary Gulzaar Chhaniwala Diler Kharkiya",
                "Pranjal Dahiya Khasa Aala Chahar Raju Punjabi",
                "Amit Saini Rohtakiya Ajay Hooda Haryanvi DJ",
                "KD MD Desi Rock Haryanvi Latest Hits"
            )
            "Global Pop" -> listOf(
                "English Pop Hits The Weeknd Taylor Swift Dua Lipa",
                "Ed Sheeran Justin Bieber Bruno Mars Ariana Grande",
                "Billie Eilish Coldplay Imagine Dragons Maroon 5",
                "Post Malone Olivia Rodrigo Sabrina Carpenter",
                "Drake Shawn Mendes Charlie Puth Adele Sia",
                "Latin Pop Reggaeton K-Pop Global Chart Hits"
            )
            "Lo-Fi" -> listOf(
                "Hindi Lofi Slowed Reverb Chill Vocal",
                "Bollywood Lofi Mix Night Drive Songs",
                "Punjabi Lofi Slowed Reverb Midnight",
                "Arijit Singh Lofi Flip Slowed Chill",
                "English Aesthetic Lofi Vocal Chill"
            )
            "Party & EDM" -> listOf(
                "Badshah Yo Yo Honey Singh Neha Kakkar Party Hits",
                "Bollywood DJ Dance Club Remix Songs",
                "Alan Walker David Guetta Calvin Harris EDM",
                "Martin Garrix Marshmello Nucleya Party",
                "Mika Singh Raftaar Divine Desi Hip Hop"
            )
            "Acoustic" -> listOf(
                "Bollywood Unplugged Acoustic Reprise Songs",
                "Coke Studio India MTV Unplugged Vocal Songs",
                "Acoustic Guitar Cover Hindi Romantic",
                "Live Sessions Unplugged Indian Singers"
            )
            else -> listOf(
                "Top Trending Bollywood Hindi Official Original Songs",
                "India Viral Trending Hindi Studio Songs 2025",
                "Arijit Singh Shreya Ghoshal Original Romantic Hindi",
                "Diljit Dosanjh Karan Aujla Punjabi Original Hits",
                "Anirudh AR Rahman South India Original Hits",
                "The Weeknd Taylor Swift Ed Sheeran Global Official",
                "Vishal Mishra Atif Aslam Original Love Songs Hindi",
                "Kumar Sanu Udit Narayan 90s Original Gold",
                "Badshah Honey Singh Official Party Dance Hits",
                "Marathi Bengali Tamil Telugu Original Hits",
                "Coke Studio India Original Sessions"
            )
        }

        val safePage = page.coerceAtLeast(1)
        val batchSize = if (genre == "All") 4 else 3
        val startIdx = ((safePage - 1) * batchSize) % bank.size
        val saavnPageNum = ((safePage - 1) / ((bank.size / batchSize).coerceAtLeast(1))) + 1
        val chosenQueries = (0 until batchSize).map { offset -> bank[(startIdx + offset) % bank.size] }.distinct()

        val collected = coroutineScope {
            val jioTasks = chosenQueries.map { q ->
                async {
                    searchJioSaavnDirect(
                        query = q,
                        limit = 16,
                        strictCategory = if (genre == "All") null else genre,
                        page = saavnPageNum
                    )
                }
            }
            val jioResults = jioTasks.flatMap { it.await() }
            if (jioResults.isNotEmpty() || genre !in listOf("Global Pop", "Party & EDM")) {
                jioResults
            } else {
                searchAudiusFullSongs(chosenQueries.last(), 8, allowInstrumental = false)
                    .map { it.copy(genre = genre) }
            }
        }.distinctBy { it.id }

        if (genre.equals("Bhojpuri", ignoreCase = true) || genre.equals("Devotional", ignoreCase = true)) {
            collected
        } else {
            collected.filter { !isRestrictedFromHomeTrack(it) }
        }
    }

    suspend fun fetchGlobalCharts(limit: Int = 24): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            try {
                coroutineScope {
                    val trendingToday = async { fetchJioSaavnChartPlaylist("110858205", 10, strictCategory = "Bollywood") }
                    val indiaViral = async { searchJioSaavnDirect("Trending Bollywood Hindi Hit Songs 2025", 8, strictCategory = "Bollywood") }
                    val romanticTop = async { searchJioSaavnDirect("Arijit Singh Hindi Romantic Trending Songs", 6, strictCategory = "Romantic") }
                    val punjabiTop = async { searchJioSaavnDirect("Diljit Dosanjh Karan Aujla Punjabi Trending", 5, strictCategory = "Punjabi") }
                    val globalTop = async { searchJioSaavnDirect("Top English Pop Vocal Hits", 4, strictCategory = "Global Pop") }
                    val worldYtTop = async {
                        runCatching {
                            withTimeoutOrNull(1_400L) {
                                searchYoutubeMusicCatalog("India Trending Bollywood Songs 2025 Official", limit = 6, allowInstrumental = false)
                            }
                        }.getOrNull().orEmpty()
                    }

                    val combined = (
                        trendingToday.await() +
                            indiaViral.await() +
                            romanticTop.await() +
                            punjabiTop.await() +
                            worldYtTop.await() +
                            globalTop.await()
                        )
                        .filter { !isRestrictedFromHomeTrack(it) }
                        .distinctBy { it.id }
                        .take(limit)

                    Result.success(combined)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchPlatformTrendingBundle(): com.example.data.model.PlatformTrendingBundle =
        withContext(Dispatchers.IO) {
            PlatformTrendingApi(client).fetchAllPlatforms(
                fetchJioSaavn = {
                    (fetchJioSaavnChartPlaylist("110858205", 14, strictCategory = "Bollywood") +
                        searchJioSaavnDirect("Trending Hindi Songs 2025", 10, strictCategory = "Bollywood"))
                        .filter { !isRestrictedFromHomeTrack(it) }
                        .distinctBy { it.id }
                        .take(15)
                },
                fetchYouTube = {
                    (searchYoutubeMusicCatalog("YouTube Trending Music India Official", limit = 12, allowInstrumental = false) +
                        searchYoutubeMusicCatalog("Global Top Music Videos 2025 Official", limit = 8, allowInstrumental = false))
                        .filter { !isRestrictedFromHomeTrack(it) }
                        .distinctBy { it.id }
                        .take(15)
                },
                resolvePlayable = { title, artist ->
                    val query = "$title $artist".trim()
                    searchJioSaavnDirect(query, 2).firstOrNull()
                        ?: runCatching {
                            searchYoutubeMusicCatalog(query, limit = 2, allowInstrumental = false).firstOrNull()
                        }.getOrNull()
                }
            )
        }

    suspend fun fetchLiveRadioStations(tag: String = "bollywood"): List<LiveRadioStation> =
        withContext(Dispatchers.IO) {
            val mirrors = listOf(
                "https://de1.api.radio-browser.info",
                "https://at1.api.radio-browser.info",
                "https://nl1.api.radio-browser.info",
                "https://fr1.api.radio-browser.info",
                "https://us1.api.radio-browser.info",
                "https://es1.api.radio-browser.info"
            )
            val encodedTag = URLEncoder.encode(tag, "UTF-8")
            for (mirror in mirrors) {
                try {
                    val url = "$mirror/json/stations/bytag/$encodedTag?limit=25&hidebroken=true&order=clickcount&reverse=true"
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .build()

                    val stations = client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use emptyList()
                        val arr = JSONArray(response.body?.string().orEmpty())
                        val parsed = mutableListOf<LiveRadioStation>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val stream = obj.optString("url_resolved", "")
                            if (!stream.startsWith("https://")) continue
                            val name = obj.optString("name", "Live FM").trim()
                            if (name.isBlank()) continue
                            parsed.add(
                                LiveRadioStation(
                                    id = obj.optString("stationuuid", "rb_$i"),
                                    name = name,
                                    streamUrl = stream,
                                    artworkUrl = obj.optString("favicon", "").takeIf { it.startsWith("https://") },
                                    tags = obj.optString("tags", tag),
                                    country = obj.optString("country", "Global"),
                                    bitrate = obj.optInt("bitrate", 128)
                                )
                            )
                        }
                        parsed.take(12)
                    }
                    if (stations.isNotEmpty()) return@withContext stations
                } catch (_: Exception) {
                }
            }
            emptyList()
        }

    suspend fun fetchSyncedLyrics(
        trackId: String,
        title: String,
        artist: String,
        durationMs: Long
    ): List<LyricLine> = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryTerm(title)
        val cleanArtist = cleanQueryTerm(artist.substringBefore("&").substringBefore(","))

        val lrcFromSearch = queryLrcLib(cleanTitle, cleanArtist, durationMs)
        if (lrcFromSearch.isNotEmpty()) return@withContext lrcFromSearch

        if (cleanArtist.isNotBlank()) {
            val lrcTitleOnly = queryLrcLib(cleanTitle, "", durationMs)
            if (lrcTitleOnly.isNotEmpty()) return@withContext lrcTitleOnly
        }

        if (trackId.startsWith("sv_")) {
            val jioId = trackId.removePrefix("sv_")
            val jioLines = queryJioSaavnLyrics(jioId, durationMs)
            if (jioLines.isNotEmpty()) return@withContext jioLines
        }

        val ovhLines = queryLyricsOvh(cleanTitle, cleanArtist, durationMs)
        if (ovhLines.isNotEmpty()) return@withContext ovhLines

        emptyList()
    }

    private fun searchJioSaavnDirect(
        query: String,
        limit: Int,
        strictCategory: String? = null,
        page: Int = 1
    ): List<Track> {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val safePage = page.coerceAtLeast(1)
            val url = "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=$limit&p=$safePage&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()

            val directTracks = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val results = root.optJSONArray("results") ?: return@use emptyList()
                parseOfficialJioSaavnArray(results, strictCategory)
            }
            if (directTracks.isNotEmpty()) return directTracks
        } catch (_: Exception) {
        }

        return searchSaavnMirrorFallback(query, limit, strictCategory, page)
    }

    private fun fetchJioSaavnChartPlaylist(
        listId: String,
        limit: Int,
        strictCategory: String?
    ): List<Track> {
        return try {
            val url = "https://www.jiosaavn.com/api.php?__call=playlist.getDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&listid=$listId"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val root = JSONObject(response.body?.string().orEmpty())
                val songs = root.optJSONArray("list") ?: return@use emptyList()
                parseOfficialJioSaavnArray(songs, strictCategory).take(limit)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseOfficialJioSaavnArray(
        results: JSONArray,
        strictCategory: String?
    ): List<Track> {
        val list = mutableListOf<Track>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            if (id.isBlank()) continue

            val moreInfo = obj.optJSONObject("more_info")
            val encMediaUrl = moreInfo?.optString("encrypted_media_url", "")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("encrypted_media_url", "")
            if (encMediaUrl.isBlank()) continue

            val is320 = (moreInfo?.optString("320kbps", "") ?: obj.optString("320kbps", "")) == "true"
            val streamUrl = decryptJioSaavnMediaUrl(encMediaUrl, is320) ?: continue

            val durationSec = (moreInfo?.optString("duration", "") ?: obj.optString("duration", "0"))
                .toLongOrNull() ?: 0L
            val rawTitle = obj.optString("title", "").ifBlank { obj.optString("song", "Unknown Song") }
            val title = decodeHtml(rawTitle)
            val titleLower = title.lowercase()
            val isDevotionalTitle = devotionalKeywords.any { it in titleLower }
            if (durationSec < (if (isDevotionalTitle) 45L else 75L)) continue
            if (instrumentalKeywords.any { it in titleLower } && strictCategory != "Instrumental") continue

            val artistMap = moreInfo?.optJSONObject("artistMap")
            val primaryArtistsArr = artistMap?.optJSONArray("primary_artists")
            val singersArr = artistMap?.optJSONArray("artists")
            val artistNames = mutableListOf<String>()
            val sourceArr = primaryArtistsArr ?: singersArr
            if (sourceArr != null) {
                for (aIdx in 0 until minOf(2, sourceArr.length())) {
                    val role = sourceArr.optJSONObject(aIdx)?.optString("role", "") ?: ""
                    val aName = sourceArr.optJSONObject(aIdx)?.optString("name", "")
                    if (!aName.isNullOrBlank() && (role.isBlank() || role.contains("singer", true) || role.contains("primary", true))) {
                        artistNames.add(decodeHtml(aName))
                    }
                }
            }
            val rawSubtitle = decodeHtml(obj.optString("subtitle", ""))
            val subtitleArtist = rawSubtitle.substringBefore(" - ").trim()
            val artist = when {
                artistNames.isNotEmpty() -> artistNames.distinct().joinToString(", ")
                subtitleArtist.isNotBlank() -> subtitleArtist
                else -> decodeHtml(moreInfo?.optString("music", "SoundLoop Artist") ?: "SoundLoop Artist")
            }

            val album = decodeHtml(
                moreInfo?.optString("album", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: obj.optString("album", "Single")
            )

            val rawImage = obj.optString("image", "")
            val coverUrl = if (rawImage.startsWith("http")) {
                rawImage
                    .replace("http://", "https://")
                    .replace("-150x150.", "-500x500.")
                    .replace("-50x50.", "-500x500.")
            } else null

            val lang = obj.optString("language", "").lowercase().trim()
            val year = obj.optString("year", "").toIntOrNull()
                ?: moreInfo?.optString("release_date", "")?.take(4)?.toIntOrNull()
                ?: 2024

            // Strict Category Verification: never allow Hindi songs into Bhojpuri or vice versa
            if (strictCategory != null && !matchesStrictCategory(title, artist, album, rawSubtitle, lang, year, strictCategory)) {
                continue
            }

            val resolvedGenre = strictCategory
                ?: classifyPrimaryGenre(title, artist, album, rawSubtitle, lang, year)

            val coverFallback = when (resolvedGenre) {
                "Bollywood", "Romantic", "90s Retro" -> CoverArtwork.DESI_MIDNIGHT
                "Bhojpuri", "Haryanvi" -> CoverArtwork.ACOUSTIC_TAPE
                "Punjabi", "Party & EDM" -> CoverArtwork.ELECTRONIC_PRISM
                "Lo-Fi" -> CoverArtwork.LOFI_TOKYO
                "Devotional", "Acoustic" -> CoverArtwork.FOCUS_EMERALD
                else -> CoverArtwork.HERO_STUDIO
            }

            list.add(
                Track(
                    id = "sv_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = resolvedGenre,
                    durationMs = durationSec * 1000L,
                    streamUrl = streamUrl,
                    artworkUrl = coverUrl,
                    coverArtwork = coverFallback,
                    accentColorHex = accentPalette[i % accentPalette.size],
                    lyrics = emptyList(),
                    bpm = 92 + (i * 5) % 36,
                    qualityLabel = if (is320) "320kbps AAC Full" else "160kbps AAC Full",
                    synthSeed = (id.hashCode() and 0x7fffffff) % 24,
                    addedAtMs = System.currentTimeMillis()
                )
            )
        }
        return list
    }

    private fun matchesStrictCategory(
        title: String,
        artist: String,
        album: String,
        subtitle: String,
        lang: String,
        year: Int,
        category: String
    ): Boolean {
        val text = "$title $artist $album $subtitle".lowercase()
        val isBhojpuriSignal = lang == "bhojpuri" || bhojpuriArtists.any { it in text }
        val isPunjabiSignal = lang == "punjabi" || punjabiArtists.any { it in text }
        val isHaryanviSignal = lang == "haryanvi" || haryanviArtists.any { it in text }
        val isSouthSignal = lang in setOf("tamil", "telugu", "malayalam", "kannada") || southArtists.any { it in text }
        val isEnglishSignal = lang == "english" || globalPopArtists.any { it in text }
        val isDevotionalSignal = devotionalKeywords.any { it in text }
        val isLofiSignal = "lofi" in text || "lo-fi" in text || "slowed" in text || "reverb" in text
        val isAcousticSignal = "unplugged" in text || "acoustic" in text || "coke studio" in text || "reprise" in text

        return when (category) {
            "Bhojpuri" -> lang == "bhojpuri" || (isBhojpuriSignal && lang !in setOf("english", "punjabi", "haryanvi", "tamil", "telugu"))
            "Punjabi" -> lang == "punjabi" || (isPunjabiSignal && lang !in setOf("bhojpuri", "english", "haryanvi"))
            "Haryanvi" -> lang == "haryanvi" || (isHaryanviSignal && lang !in setOf("bhojpuri", "english", "punjabi"))
            "South Hits" -> isSouthSignal && lang !in setOf("bhojpuri", "haryanvi", "punjabi")
            "Global Pop" -> lang == "english" || (isEnglishSignal && lang !in setOf("hindi", "bhojpuri", "punjabi", "haryanvi"))
            "Devotional" -> isDevotionalSignal && lang !in setOf("english")
            "Lo-Fi" -> isLofiSignal
            "Acoustic" -> isAcousticSignal
            "90s Retro" -> (lang == "hindi" || lang.isBlank()) && !isBhojpuriSignal && !isEnglishSignal &&
                (year in 1965..2004 || retro90sArtists.any { it in text })
            "Romantic" -> lang == "hindi" && !isBhojpuriSignal && !isDevotionalSignal && !isLofiSignal &&
                (romanticArtists.any { it in text } || listOf("ishq", "pyaar", "pyar", "mohabbat", "dil", "tum", "sanam", "love", "romantic").any { it in text })
            "Party & EDM" -> !isBhojpuriSignal && !isDevotionalSignal &&
                (partyArtists.any { it in text } || listOf("party", "dance", "club", "dj ", "remix").any { it in text })
            "Bollywood" -> lang == "hindi" && !isBhojpuriSignal && !isPunjabiSignal && !isHaryanviSignal && !isEnglishSignal && !isSouthSignal
            else -> true
        }
    }

    private fun classifyPrimaryGenre(
        title: String,
        artist: String,
        album: String,
        subtitle: String,
        lang: String,
        year: Int
    ): String {
        val text = "$title $artist $album $subtitle".lowercase()
        return when {
            lang == "bhojpuri" || bhojpuriArtists.any { it in text } -> "Bhojpuri"
            lang == "haryanvi" || haryanviArtists.any { it in text } -> "Haryanvi"
            lang == "punjabi" || punjabiArtists.any { it in text } -> "Punjabi"
            lang == "tamil" || "tamil" in text -> "Tamil"
            lang == "telugu" || "telugu" in text -> "Telugu"
            lang == "malayalam" || "malayalam" in text -> "Malayalam"
            lang == "kannada" || "kannada" in text -> "Kannada"
            lang == "marathi" || "marathi" in text -> "Marathi"
            lang == "bengali" || "bengali" in text || "bangla" in text -> "Bengali"
            lang == "gujarati" || "gujarati" in text || "garba" in text -> "Gujarati"
            lang == "rajasthani" || "rajasthani" in text || "marwari" in text -> "Rajasthani"
            lang == "odia" || lang == "oriya" || "odia" in text || "sambalpuri" in text -> "Odia"
            lang == "assamese" || "assamese" in text || "bihu" in text -> "Assamese"
            lang == "urdu" || "qawwali" in text || "ghazal" in text -> "Urdu / Sufi"
            southArtists.any { it in text } -> "South Hits"
            lang == "english" || globalPopArtists.any { it in text } -> "Global Pop"
            devotionalKeywords.any { it in text } -> "Devotional"
            "lofi" in text || "lo-fi" in text || "slowed" in text || "reverb" in text -> "Lo-Fi"
            "unplugged" in text || "acoustic" in text || "coke studio" in text || "reprise" in text -> "Acoustic"
            partyArtists.any { it in text } || "remix" in text || "party" in text -> "Party & EDM"
            (year in 1965..2004 || retro90sArtists.any { it in text }) && lang == "hindi" -> "90s Retro"
            lang == "hindi" && romanticArtists.any { it in text } -> "Romantic"
            lang == "hindi" -> "Bollywood"
            else -> "Bollywood"
        }
    }

    private fun decryptJioSaavnMediaUrl(encryptedUrl: String, prefer320: Boolean): String? {
        return try {
            val keyBytes = "38346591".toByteArray(Charsets.UTF_8)
            val keySpec = SecretKeySpec(keyBytes, "DES")
            val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val decodedBytes = Base64.decode(encryptedUrl, Base64.DEFAULT)
            val decrypted = String(cipher.doFinal(decodedBytes), Charsets.UTF_8).trim()
            val upgraded = if (prefer320) {
                decrypted.replace("_96.mp4", "_320.mp4")
            } else {
                decrypted.replace("_96.mp4", "_160.mp4")
            }
            upgraded.replace("http://", "https://").takeIf { it.startsWith("https://") }
        } catch (_: Exception) {
            null
        }
    }

    private fun searchSaavnMirrorFallback(
        query: String,
        limit: Int,
        strictCategory: String?,
        page: Int = 1
    ): List<Track> {
        val mirrors = listOf(
            "https://saavn.sumit.co",
            "https://saavn.dev",
            "https://jiosaavn-api-privatecvc2.vercel.app",
            "https://saavn.me",
            "https://saavn-api-sigma.vercel.app",
            "https://jiosaavn-api-2-harsh-patel.vercel.app"
        )
        for (baseHost in mirrors) {
            val tracks = searchSaavnFromMirrorHost(baseHost, query, limit, strictCategory, page)
            if (tracks.isNotEmpty()) return tracks
        }
        return emptyList()
    }

    private fun searchSaavnFromMirrorHost(
        baseHost: String,
        query: String,
        limit: Int,
        strictCategory: String?,
        page: Int = 1
    ): List<Track> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val safePage = page.coerceAtLeast(1)
        val url = "$baseHost/api/search/songs?query=$encoded&limit=$limit&page=$safePage"
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val data = JSONObject(response.body?.string().orEmpty()).optJSONObject("data") ?: return@use emptyList()
                val results = data.optJSONArray("results") ?: return@use emptyList()
                val list = mutableListOf<Track>()
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val durationSec = obj.optLong("duration", 0L)
                    val title = decodeHtml(obj.optString("name", "Unknown Song"))
                    val titleLower = title.lowercase()
                    val isDevotionalTitle = devotionalKeywords.any { it in titleLower }
                    if (id.isBlank() || durationSec < (if (isDevotionalTitle) 45L else 75L)) continue
                    if (instrumentalKeywords.any { it in titleLower } && strictCategory != "Instrumental") continue
                    val dlArr = obj.optJSONArray("downloadUrl") ?: continue
                    var bestUrl = ""
                    var bestKbps = 0
                    for (j in 0 until dlArr.length()) {
                        val d = dlArr.optJSONObject(j) ?: continue
                        val u = d.optString("url", "")
                        val kbps = d.optString("quality", "").replace(Regex("[^0-9]"), "").toIntOrNull() ?: 96
                        if (u.startsWith("http") && kbps >= bestKbps) {
                            bestKbps = kbps
                            bestUrl = u.replace("http://", "https://")
                        }
                    }
                    if (bestUrl.isBlank()) continue
                    val artist = decodeHtml(obj.optString("primaryArtists", "SoundLoop Artist").ifBlank { "SoundLoop Artist" })
                    val album = decodeHtml(obj.optJSONObject("album")?.optString("name", "Single") ?: "Single")
                    val lang = obj.optString("language", "").lowercase().trim()
                    val year = obj.optString("year", "").toIntOrNull() ?: 2024
                    if (strictCategory != null && !matchesStrictCategory(title, artist, album, "", lang, year, strictCategory)) {
                        continue
                    }
                    val genre = strictCategory ?: classifyPrimaryGenre(title, artist, album, "", lang, year)
                    val imgArr = obj.optJSONArray("image")
                    val cover = imgArr?.optJSONObject(imgArr.length() - 1)?.optString("url", "")
                        ?.replace("http://", "https://")
                        ?.takeIf { it.startsWith("https://") }
                    list.add(
                        Track(
                            id = "sv_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            genre = genre,
                            durationMs = durationSec * 1000L,
                            streamUrl = bestUrl,
                            artworkUrl = cover,
                            coverArtwork = CoverArtwork.DESI_MIDNIGHT,
                            accentColorHex = accentPalette[i % accentPalette.size],
                            qualityLabel = "${bestKbps}kbps Full",
                            synthSeed = i % 24,
                            addedAtMs = System.currentTimeMillis()
                        )
                    )
                }
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun searchPipedFullSongs(
        query: String,
        limit: Int,
        allowInstrumental: Boolean,
        mirrors: List<String> = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        ),
        invidiousNodes: List<String> = listOf(
            "https://inv.nadeko.net",
            "https://iv.datura.network",
            "https://yt.artemislena.eu"
        )
    ): List<Track> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")

        for (base in mirrors) {
            try {
                val searchReq = Request.Builder()
                    .url("$base/search?q=$encoded&filter=music_songs")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build()

                data class PipedCandidate(
                    val videoId: String,
                    val title: String,
                    val artist: String,
                    val durationSec: Long,
                    val thumbnailUrl: String?
                )

                val candidates = client.newCall(searchReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@use emptyList()
                    val list = mutableListOf<PipedCandidate>()
                    for (i in 0 until items.length()) {
                        if (list.size >= limit) break
                        val obj = items.optJSONObject(i) ?: continue
                        val urlPath = obj.optString("url", "")
                        val videoId = urlPath.substringAfter("v=", "").substringAfterLast("/watch?v=").ifBlank {
                            obj.optString("id", "")
                        }
                        if (videoId.isBlank()) continue
                        val durationSec = obj.optLong("duration", 0L)
                        if (durationSec in 1L..59L || durationSec > 1200L) continue
                        val title = decodeHtml(obj.optString("title", "Unknown Song"))
                        if (!allowInstrumental && instrumentalKeywords.any { it in title.lowercase() }) continue
                        val artist = decodeHtml(
                            obj.optString("uploaderName", "Global Artist")
                                .replace(" - Topic", "")
                                .ifBlank { "Global Artist" }
                        )
                        val thumb = obj.optString("thumbnail", "").takeIf { it.startsWith("https://") }
                        list.add(PipedCandidate(videoId, title, artist, durationSec, thumb))
                    }
                    list
                }

                if (candidates.isEmpty()) continue

                val resolved = coroutineScope {
                    candidates.mapIndexed { idx, cand ->
                        async {
                            try {
                                val streamReq = Request.Builder()
                                    .url("$base/streams/${cand.videoId}")
                                    .header("User-Agent", BROWSER_USER_AGENT)
                                    .build()
                                client.newCall(streamReq).execute().use { sResp ->
                                    if (!sResp.isSuccessful) return@use null
                                    val sJson = JSONObject(sResp.body?.string().orEmpty())
                                    val audioStreams = sJson.optJSONArray("audioStreams") ?: return@use null
                                    var bestUrl = ""
                                    var bestScore = -1
                                    for (j in 0 until audioStreams.length()) {
                                        val aObj = audioStreams.optJSONObject(j) ?: continue
                                        val aUrl = aObj.optString("url", "")
                                        if (!aUrl.startsWith("https://")) continue
                                        val mime = aObj.optString("mimeType", "").lowercase()
                                        val bitrate = aObj.optInt("bitrate", 0)
                                        val score = bitrate + (if (mime.contains("mp4") || mime.contains("m4a")) 500_000 else 0)
                                        if (score > bestScore) {
                                            bestScore = score
                                            bestUrl = aUrl
                                        }
                                    }
                                    if (bestUrl.isBlank()) return@use null
                                    val resolvedDur = sJson.optLong("duration", cand.durationSec).coerceAtLeast(60L)
                                    val resolvedThumb = sJson.optString("thumbnailUrl", "").takeIf { it.startsWith("https://") }
                                        ?: cand.thumbnailUrl
                                    Track(
                                        id = "pip_${cand.videoId}",
                                        title = cand.title,
                                        artist = cand.artist,
                                        album = "Global Cloud Master",
                                        genre = classifyPrimaryGenre(cand.title, cand.artist, "", "", "", 2024),
                                        durationMs = resolvedDur * 1000L,
                                        streamUrl = bestUrl,
                                        artworkUrl = resolvedThumb,
                                        coverArtwork = CoverArtwork.HERO_STUDIO,
                                        accentColorHex = accentPalette[idx % accentPalette.size],
                                        lyrics = emptyList(),
                                        bpm = 98 + (idx * 3) % 30,
                                        qualityLabel = "HD Cloud Full",
                                        synthSeed = (cand.videoId.hashCode() and 0x7fffffff) % 24,
                                        addedAtMs = System.currentTimeMillis()
                                    )
                                }
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.mapNotNull { it.await() }
                }
                if (resolved.isNotEmpty()) return@withContext resolved
            } catch (_: Exception) {
            }
        }
        if (invidiousNodes.isNotEmpty()) searchInvidiousFallback(query, limit, allowInstrumental, invidiousNodes) else emptyList()
    }

    private fun searchInvidiousFallback(
        query: String,
        limit: Int,
        allowInstrumental: Boolean,
        invMirrors: List<String> = listOf(
            "https://inv.nadeko.net",
            "https://iv.datura.network",
            "https://yt.artemislena.eu"
        )
    ): List<Track> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        for (base in invMirrors) {
            try {
                val req = Request.Builder()
                    .url("$base/api/v1/search?q=$encoded&type=video")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build()
                val tracks = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    val list = mutableListOf<Track>()
                    for (i in 0 until arr.length()) {
                        if (list.size >= limit) break
                        val obj = arr.optJSONObject(i) ?: continue
                        val vidId = obj.optString("videoId", "")
                        val dur = obj.optLong("lengthSeconds", 0L)
                        if (vidId.isBlank() || dur in 1L..44L || dur > 1200L) continue
                        val title = decodeHtml(obj.optString("title", "Unknown Song"))
                        if (!allowInstrumental && instrumentalKeywords.any { it in title.lowercase() }) continue
                        val author = decodeHtml(obj.optString("author", "Global Artist").replace(" - Topic", ""))
                        val vReq = Request.Builder()
                            .url("$base/api/v1/videos/$vidId")
                            .header("User-Agent", BROWSER_USER_AGENT)
                            .build()
                        val audioStream = runCatching {
                            client.newCall(vReq).execute().use { vr ->
                                if (!vr.isSuccessful) return@use null
                                val vJson = JSONObject(vr.body?.string().orEmpty())
                                val adaptive = vJson.optJSONArray("adaptiveFormats") ?: return@use null
                                var chosen = ""
                                var bestBitrate = -1
                                for (k in 0 until adaptive.length()) {
                                    val af = adaptive.optJSONObject(k) ?: continue
                                    val type = af.optString("type", "")
                                    if (!type.startsWith("audio/")) continue
                                    val u = af.optString("url", "")
                                    val br = af.optInt("bitrate", 0)
                                    val score = br + (if (type.contains("mp4")) 400_000 else 0)
                                    if (u.startsWith("https://") && score > bestBitrate) {
                                        bestBitrate = score
                                        chosen = u
                                    }
                                }
                                chosen.takeIf { it.isNotBlank() }
                            }
                        }.getOrNull() ?: continue

                        val thumb = obj.optJSONArray("videoThumbnails")
                            ?.optJSONObject(0)
                            ?.optString("url", "")
                            ?.takeIf { it.startsWith("https://") }
                        list.add(
                            Track(
                                id = "inv_$vidId",
                                title = title,
                                artist = author.ifBlank { "Global Artist" },
                                album = "Global Invidious Master",
                                genre = classifyPrimaryGenre(title, author, "", "", "", 2024),
                                durationMs = dur.coerceAtLeast(60L) * 1000L,
                                streamUrl = audioStream,
                                artworkUrl = thumb,
                                coverArtwork = CoverArtwork.HERO_STUDIO,
                                accentColorHex = accentPalette[i % accentPalette.size],
                                qualityLabel = "HD Cloud Full",
                                synthSeed = (vidId.hashCode() and 0x7fffffff) % 24,
                                addedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                    list
                }
                if (tracks.isNotEmpty()) return tracks
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }

    private suspend fun searchYoutubeMusicCatalog(
        query: String,
        limit: Int,
        allowInstrumental: Boolean
    ): List<Track> = withContext(Dispatchers.IO) {
        val cleanQ = query.trim()
        if (cleanQ.isBlank()) return@withContext emptyList()

        suspend fun queryInnerTubeTracks(isMusic: Boolean): List<Track> {
            return try {
                val clientName = if (isMusic) "WEB_REMIX" else "WEB"
                val clientVersion = if (isMusic) "1.20241120.01.00" else "2.20241120.01.00"
                val clientId = if (isMusic) "67" else "1"
                val host = if (isMusic) "music.youtube.com" else "youtubei.googleapis.com"
                val payload = JSONObject().apply {
                    put("context", JSONObject().apply {
                        put("client", JSONObject().apply {
                            put("clientName", clientName)
                            put("clientVersion", clientVersion)
                            put("hl", "en")
                            put("gl", "IN")
                        })
                    })
                    put("query", if (isMusic) cleanQ else "$cleanQ song")
                }
                val req = Request.Builder()
                    .url("https://$host/youtubei/v1/search?prettyPrint=false")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .header("User-Agent", DESKTOP_CHROME_UA)
                    .header("Content-Type", "application/json")
                    .header("Origin", if (isMusic) "https://music.youtube.com" else "https://www.youtube.com")
                    .header("X-YouTube-Client-Name", clientId)
                    .header("X-YouTube-Client-Version", clientVersion)
                    .build()

                videoClient.executeCancellable(req).use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val tracks = mutableListOf<Track>()
                    val seenIds = mutableSetOf<String>()

                    fun addIfValid(vid: String, rawTitle: String, rawArtist: String, durSec: Long) {
                        if (vid.length != 11 || !seenIds.add(vid) || tracks.size >= limit) return
                        if (durSec in 1L..59L || durSec > 1200L) return
                        val title = decodeHtml(rawTitle).trim()
                        if (title.isBlank()) return
                        val lowerTitle = title.lowercase()
                        if (videoJunkKeywords.any { it in lowerTitle }) return
                        if (!allowInstrumental && instrumentalKeywords.any { it in lowerTitle }) return
                        val artist = decodeHtml(rawArtist).replace(" - Topic", "").trim().ifBlank { "Global Artist" }
                        val idx = tracks.size
                        tracks.add(
                            Track(
                                id = "yt_$vid",
                                title = title,
                                artist = artist,
                                album = if (isMusic) "YouTube Music HD" else "YouTube Global HD",
                                genre = classifyPrimaryGenre(title, artist, "", "", "", 2024),
                                durationMs = durSec.coerceAtLeast(180L) * 1000L,
                                streamUrl = "yt_stream://$vid",
                                artworkUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                                coverArtwork = CoverArtwork.HERO_STUDIO,
                                accentColorHex = accentPalette[idx % accentPalette.size],
                                lyrics = emptyList(),
                                bpm = 96 + (idx * 5) % 36,
                                qualityLabel = "YouTube HD Master",
                                synthSeed = (vid.hashCode() and 0x7fffffff) % 24,
                                addedAtMs = System.currentTimeMillis()
                            )
                        )
                    }

                    fun parseNode(node: Any?, depth: Int) {
                        if (depth > 12 || tracks.size >= limit || node == null) return
                        when (node) {
                            is JSONObject -> {
                                node.optJSONObject("musicResponsiveListItemRenderer")?.let { mrli ->
                                    val vid = mrli.optJSONObject("playlistItemData")?.optString("videoId", "")
                                        ?: mrli.optJSONObject("overlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
                                            ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
                                            ?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId", "")
                                        ?: mrli.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId", "")
                                        ?: ""
                                    if (vid.length == 11) {
                                        val cols = mrli.optJSONArray("flexColumns")
                                        var t = ""
                                        var a = "Global Artist"
                                        var d = 210L
                                        if (cols != null && cols.length() > 0) {
                                            val c0 = cols.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                                ?.optJSONObject("text")?.optJSONArray("runs")
                                            t = (0 until (c0?.length() ?: 0)).joinToString("") { c0?.optJSONObject(it)?.optString("text", "").orEmpty() }
                                            if (cols.length() > 1) {
                                                val c1 = cols.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                                    ?.optJSONObject("text")?.optJSONArray("runs")
                                                if (c1 != null && c1.length() > 0) {
                                                    a = c1.optJSONObject(0)?.optString("text", a) ?: a
                                                    for (ci in 0 until c1.length()) {
                                                        val seg = c1.optJSONObject(ci)?.optString("text", "").orEmpty().trim()
                                                        if (seg.contains(":") && seg.length in 3..7) {
                                                            d = parseDurationTextSec(seg).coerceAtLeast(60L)
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        addIfValid(vid, t, a, d)
                                    }
                                }
                                node.optJSONObject("videoRenderer")?.let { vr ->
                                    val vid = vr.optString("videoId", "")
                                    val tRuns = vr.optJSONObject("title")?.optJSONArray("runs")
                                    val t = (0 until (tRuns?.length() ?: 0)).joinToString("") { tRuns?.optJSONObject(it)?.optString("text", "").orEmpty() }
                                        .ifBlank { vr.optJSONObject("title")?.optString("simpleText", "").orEmpty() }
                                    val aRuns = vr.optJSONObject("ownerText")?.optJSONArray("runs")
                                        ?: vr.optJSONObject("longBylineText")?.optJSONArray("runs")
                                        ?: vr.optJSONObject("shortBylineText")?.optJSONArray("runs")
                                    val a = aRuns?.optJSONObject(0)?.optString("text", "Official Artist") ?: "Official Artist"
                                    val d = parseDurationTextSec(vr.optJSONObject("lengthText")?.optString("simpleText", "").orEmpty())
                                    addIfValid(vid, t, a, d)
                                }
                                val keys = node.keys()
                                while (keys.hasNext() && tracks.size < limit) {
                                    val k = keys.next()
                                    if (k == "musicResponsiveListItemRenderer" || k == "videoRenderer" ||
                                        k == "reelItemRenderer" || k == "shortsLockupViewModel") continue
                                    val child = node.opt(k)
                                    if (child is JSONObject || child is JSONArray) parseNode(child, depth + 1)
                                }
                            }
                            is JSONArray -> {
                                for (i in 0 until node.length()) {
                                    if (tracks.size >= limit) break
                                    parseNode(node.opt(i), depth + 1)
                                }
                            }
                        }
                    }

                    parseNode(root, 0)
                    tracks
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        val queryLower = cleanQ.lowercase()
        val userWantsRemixOrCover = listOf("remix", "lofi", "lo-fi", "slowed", "reverb", "cover", "unplugged", "mashup", "live")
            .any { it in queryLower }

        fun scoreOriginalSongTrack(track: Track, isMusicClient: Boolean): Int {
            val tLow = track.title.lowercase()
            val aLow = track.artist.lowercase()
            var s = if (isMusicClient) 55 else 20
            if ("official audio" in tLow || "full song" in tLow || "- topic" in aLow) s += 40
            if ("official" in tLow) s += 20
            if (!userWantsRemixOrCover) {
                val nonOriginal = listOf(
                    "remix", "dj mix", "lofi", "lo-fi", "slowed", "reverb", "cover",
                    "mashup", "karaoke", "8d audio", "unplugged", "reprise", "sped up",
                    "nightcore", "chipmunk", "ringtone", "whatsapp status"
                )
                if (nonOriginal.any { it in tLow }) s -= 140
            }
            if (track.durationMs in 110_000L..420_000L) s += 18
            return s
        }

        coroutineScope {
            val ytmJob = async { queryInnerTubeTracks(isMusic = true) }
            val ytWebJob = async { queryInnerTubeTracks(isMusic = false) }
            val ytm = runCatching { withTimeoutOrNull(1_650L) { ytmJob.await() } }.getOrNull().orEmpty()
            val ytw = runCatching { withTimeoutOrNull(1_650L) { ytWebJob.await() } }.getOrNull().orEmpty()
            (ytm.map { it to scoreOriginalSongTrack(it, true) } +
                ytw.map { it to scoreOriginalSongTrack(it, false) })
                .sortedByDescending { it.second }
                .map { it.first }
                .distinctBy { it.id }
                .take(limit)
        }
    }

    suspend fun resolveYoutubeAudioStreamUrl(videoId: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) return@withContext null

        suspend fun fetchInnerTubeAudio(
            clientName: String,
            clientVersion: String,
            clientNameId: String,
            userAgent: String,
            extraClientFields: Map<String, Any>,
            sendWebOrigin: Boolean = false
        ): Pair<String, String>? {
            return try {
                val clientObj = JSONObject().apply {
                    put("clientName", clientName)
                    put("clientVersion", clientVersion)
                    put("hl", "en")
                    put("gl", "IN")
                    extraClientFields.forEach { (k, v) -> put(k, v) }
                }
                val bodyObj = JSONObject().apply {
                    put("context", JSONObject().apply { put("client", clientObj) })
                    put("videoId", cleanId)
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
                if (sendWebOrigin) {
                    reqBuilder.header("Origin", "https://www.youtube.com")
                }

                videoClient.executeCancellable(reqBuilder.build()).use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val json = JSONObject(resp.body?.string().orEmpty())
                    if (json.optJSONObject("playabilityStatus")?.optString("status", "") != "OK") return@use null
                    val sd = json.optJSONObject("streamingData") ?: return@use null

                    val adaptive = sd.optJSONArray("adaptiveFormats")
                    var bestAudioUrl: String? = null
                    var bestAudioScore = -1
                    if (adaptive != null) {
                        for (i in 0 until adaptive.length()) {
                            val af = adaptive.optJSONObject(i) ?: continue
                            val mime = af.optString("mimeType", "").lowercase()
                            val u = af.optString("url", "")
                            if (!mime.startsWith("audio/") || !u.startsWith("https://")) continue
                            val br = af.optInt("bitrate", 0)
                            val sc = br + (if (mime.contains("mp4a") || mime.contains("mp4")) 400_000 else 0)
                            if (sc > bestAudioScore) {
                                bestAudioScore = sc
                                bestAudioUrl = u
                            }
                        }
                    }
                    if (bestAudioUrl != null && isAudioUrlPlayable(bestAudioUrl)) {
                        return@use bestAudioUrl to "YouTube HD Audio"
                    }

                    val hlsUrl = sd.optString("hlsManifestUrl", "").takeIf { it.startsWith("https://") }
                    if (hlsUrl != null && isAudioUrlPlayable(hlsUrl)) {
                        return@use hlsUrl to "YouTube HLS HD"
                    }

                    val formats = sd.optJSONArray("formats")
                    if (formats != null) {
                        for (i in 0 until formats.length()) {
                            val u = formats.optJSONObject(i)?.optString("url", "").orEmpty()
                            if (u.startsWith("https://") && isAudioUrlPlayable(u)) {
                                return@use u to "YouTube 360p Audio"
                            }
                        }
                    }
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

        coroutineScope {
            val resolvedChannel = java.util.concurrent.atomic.AtomicReference<Pair<String, String>?>(null)
            val pipedNodes = listOf(
                "https://pipedapi.kavin.rocks",
                "https://pipedapi.adminforge.de",
                "https://api.piped.private.coffee",
                "https://pipedapi.in.projectsegfau.lt",
                "https://pipedapi.tokhmi.xyz"
            )
            val invNodes = listOf(
                "https://inv.nadeko.net",
                "https://iv.datura.network",
                "https://yt.artemislena.eu",
                "https://invidious.perennialte.ch",
                "https://invidious.fdn.fr"
            )
            val jobs = listOf(
                async {
                    fetchInnerTubeAudio(
                        "ANDROID_VR", "1.60.19", "28", ANDROID_VR_USER_AGENT,
                        mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "androidSdkVersion" to 32, "osName" to "Android", "osVersion" to "12L")
                    )?.let { resolvedChannel.compareAndSet(null, it) }
                },
                async {
                    fetchInnerTubeAudio(
                        "ANDROID_TESTSUITE", "1.9", "30",
                        "com.google.android.youtube/1.9 (Linux; U; Android 11; en_US) gzip",
                        mapOf("androidSdkVersion" to 30, "osName" to "Android", "osVersion" to "11")
                    )?.let { resolvedChannel.compareAndSet(null, it) }
                },
                async {
                    fetchInnerTubeAudio(
                        "ANDROID_MUSIC", "7.29.52", "21",
                        "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14; en_US) gzip",
                        mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
                    )?.let { resolvedChannel.compareAndSet(null, it) }
                },
                async {
                    fetchInnerTubeAudio(
                        "TVHTML5", "7.20250305.12.00", "7",
                        "Mozilla/5.0 (SMART-TV; LINUX; Tizen 7.0) AppleWebKit/537.36 (KHTML, like Gecko) Version/7.0 TV Safari/537.36",
                        mapOf("deviceMake" to "Samsung", "deviceModel" to "SmartTV", "osName" to "Tizen", "osVersion" to "7.0"),
                        sendWebOrigin = true
                    )?.let { resolvedChannel.compareAndSet(null, it) }
                }
            ) + pipedNodes.map { node ->
                async {
                    fetchPipedAudioStreamUrl(node, cleanId)
                        ?.takeIf { isAudioUrlPlayable(it) }
                        ?.let { resolvedChannel.compareAndSet(null, it to "YouTube Piped HD") }
                }
            } + invNodes.map { node ->
                async {
                    fetchInvidiousAudioStreamUrl(node, cleanId)
                        ?.takeIf { isAudioUrlPlayable(it) }
                        ?.let { resolvedChannel.compareAndSet(null, it to "YouTube Invidious HD") }
                }
            }

            val start = System.currentTimeMillis()
            while (resolvedChannel.get() == null && System.currentTimeMillis() - start < 4_800L && jobs.any { it.isActive }) {
                delay(30L)
            }
            jobs.forEach { it.cancel() }
            resolvedChannel.get()
        }
    }

    private fun searchJamendoFullSongs(query: String, limit: Int, offset: Int = 0): List<Track> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://api.jamendo.com/v3.0/tracks/?client_id=56d30c95&format=json&limit=$limit&offset=$offset&search=$encoded&include=musicinfo&audioformat=mp32"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val json = JSONObject(response.body?.string().orEmpty())
                val results = json.optJSONArray("results") ?: return@use emptyList()
                val list = mutableListOf<Track>()
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val audioUrl = obj.optString("audio", "").replace("http://", "https://")
                    if (id.isBlank() || audioUrl.isBlank()) continue
                    val durationSec = obj.optLong("duration", 0L)
                    if (durationSec < 90L) continue
                    val title = decodeHtml(obj.optString("name", "Unknown Track"))
                    if (instrumentalKeywords.any { it in title.lowercase() }) continue
                    val artist = decodeHtml(obj.optString("artist_name", "Global Artist"))
                    val album = decodeHtml(obj.optString("album_name", "Single"))
                    val rawImg = obj.optString("image", "").replace("http://", "https://").takeIf { it.startsWith("https://") }
                    val musicInfo = obj.optJSONObject("musicinfo")
                    val tags = musicInfo?.optJSONObject("tags")?.optJSONArray("genres")
                    val genreTag = if (tags != null && tags.length() > 0) tags.optString(0, "Global Pop") else "Global Pop"

                    list.add(
                        Track(
                            id = "jam_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            genre = if (genreTag.contains("electronic", true) || genreTag.contains("dance", true)) "Party & EDM"
                                else if (genreTag.contains("acoustic", true)) "Acoustic"
                                else "Global Pop",
                            durationMs = (if (durationSec > 0) durationSec else 180L) * 1000L,
                            streamUrl = audioUrl,
                            artworkUrl = rawImg,
                            coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
                            accentColorHex = accentPalette[i % accentPalette.size],
                            qualityLabel = "320kbps MP3 Full",
                            synthSeed = (id.hashCode() and 0x7fffffff) % 24,
                            addedAtMs = System.currentTimeMillis()
                        )
                    )
                }
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchCustomApi(customUrl: String, query: String, limit: Int = 10): List<Track> {
        if (customUrl.isBlank() || !customUrl.startsWith("http")) return emptyList()
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val target = if (customUrl.contains("?")) "$customUrl&q=$encoded&limit=$limit" else "$customUrl?q=$encoded&limit=$limit"
            val request = Request.Builder()
                .url(target)
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                val list = mutableListOf<Track>()
                val rootObj = runCatching { JSONObject(body) }.getOrNull()
                val rootArr = runCatching { JSONArray(body) }.getOrNull()
                    ?: rootObj?.optJSONArray("data")
                    ?: rootObj?.optJSONArray("results")
                    ?: rootObj?.optJSONArray("tracks")

                if (rootArr != null) {
                    for (i in 0 until minOf(rootArr.length(), limit)) {
                        val obj = rootArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id", "c_$i")
                        val stream = obj.optString("url", "").ifBlank { obj.optString("streamUrl", "") }
                        if (stream.isBlank()) continue
                        list.add(
                            Track(
                                id = "custom_$id",
                                title = decodeHtml(obj.optString("title", "Custom Song $i")),
                                artist = decodeHtml(obj.optString("artist", "Custom Artist")),
                                album = decodeHtml(obj.optString("album", "Custom Album")),
                                genre = obj.optString("genre", "Global Pop"),
                                durationMs = obj.optLong("durationMs", 180_000L),
                                streamUrl = stream,
                                artworkUrl = obj.optString("artworkUrl", "").takeIf { it.startsWith("http") },
                                coverArtwork = CoverArtwork.HERO_STUDIO,
                                qualityLabel = "Custom Stream HD",
                                synthSeed = i % 24,
                                addedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverGlobalTitlesFromDeezer(
        query: String,
        limit: Int,
        indexOffset: Int = 0
    ): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val dzReq = Request.Builder()
                .url("https://api.deezer.com/search?q=$encoded&limit=$limit&index=$indexOffset")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(dzReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                    if (data != null) {
                        for (i in 0 until data.length()) {
                            val obj = data.optJSONObject(i) ?: continue
                            val title = obj.optString("title_short", "").ifBlank { obj.optString("title", "") }
                            val artist = obj.optJSONObject("artist")?.optString("name", "") ?: ""
                            if (title.isNotBlank() && artist.isNotBlank()) {
                                pairs.add(title to artist)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return pairs.distinctBy { normalizeKey(it.first, it.second) }
    }

    private fun discoverDeezerAlbumPairs(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://api.deezer.com/search/album?q=$encoded&limit=$limit")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until data.length()) {
                    val obj = data.optJSONObject(i) ?: continue
                    val album = obj.optString("title", "").trim()
                    val artist = obj.optJSONObject("artist")?.optString("name", "")?.trim().orEmpty()
                    if (album.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(album to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverAppleIndiaTitles(
        query: String,
        limit: Int,
        offset: Int = 0
    ): List<Pair<String, String>> = discoverAppleByCountry("in", query, limit, offset)

    private fun discoverAppleGlobalTitles(
        query: String,
        limit: Int,
        offset: Int = 0
    ): List<Pair<String, String>> = discoverAppleByCountry("us", query, limit, offset)

    private fun discoverAppleByCountry(
        country: String,
        query: String,
        limit: Int,
        offset: Int = 0
    ): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://itunes.apple.com/search?term=$encoded&country=$country&media=music&entity=song&limit=$limit&offset=$offset")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")
                    ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val title = obj.optString("trackName", "").trim()
                    val artist = obj.optString("artistName", "").trim()
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverAppleRssIndiaTitles(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val req = Request.Builder()
                .url("https://rss.applemarketingtools.com/api/v2/in/music/most-played/50/songs.json")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val results = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("feed")
                    ?.optJSONArray("results") ?: return@use emptyList()
                val qTokens = query.lowercase().split(" ").filter { it.length >= 2 }
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until results.length()) {
                    if (pairs.size >= limit) break
                    val obj = results.optJSONObject(i) ?: continue
                    val title = obj.optString("name", "").trim()
                    val artist = obj.optString("artistName", "").trim()
                    if (title.isBlank() || artist.isBlank()) continue
                    val blob = "$title $artist".lowercase()
                    if (qTokens.isEmpty() || qTokens.any { it in blob }) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverDeezerChartTitles(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val req = Request.Builder()
                .url("https://api.deezer.com/chart/0/tracks?limit=50")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                    ?: return@use emptyList()
                val qTokens = query.lowercase().split(" ").filter { it.length >= 2 }
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until data.length()) {
                    if (pairs.size >= limit) break
                    val obj = data.optJSONObject(i) ?: continue
                    val title = obj.optString("title_short", "").ifBlank { obj.optString("title", "") }.trim()
                    val artist = obj.optJSONObject("artist")?.optString("name", "")?.trim().orEmpty()
                    if (title.isBlank() || artist.isBlank()) continue
                    val blob = "$title $artist".lowercase()
                    if (qTokens.isEmpty() || qTokens.any { it in blob }) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverMusicBrainzAlbumPairs(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://musicbrainz.org/ws/2/release-group/?query=$encoded&fmt=json&limit=$limit")
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val groups = JSONObject(resp.body?.string().orEmpty()).optJSONArray("release-groups")
                    ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until groups.length()) {
                    val g = groups.optJSONObject(i) ?: continue
                    val title = g.optString("title", "").trim()
                    val artist = g.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name", "")?.trim().orEmpty()
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverLyricsOvhSuggest(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
            val req = Request.Builder()
                .url("https://api.lyrics.ovh/suggest/$encoded")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until minOf(data.length(), limit)) {
                    val obj = data.optJSONObject(i) ?: continue
                    val title = obj.optString("title_short", "").ifBlank { obj.optString("title", "") }.trim()
                    val artist = obj.optJSONObject("artist")?.optString("name", "")?.trim().orEmpty()
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverTheAudioDbPairs(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://www.theaudiodb.com/api/v1/json/2/searchalbum.php?s=$encoded")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val albums = JSONObject(resp.body?.string().orEmpty()).optJSONArray("album") ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until minOf(albums.length(), limit)) {
                    val obj = albums.optJSONObject(i) ?: continue
                    val title = obj.optString("strAlbum", "").trim()
                    val artist = obj.optString("strArtist", "").trim()
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private data class LyricMatchedSong(
        val title: String,
        val artist: String,
        val lyrics: List<LyricLine>
    )

    private fun discoverSongsByLyricLine(lyricQuery: String, limit: Int): List<LyricMatchedSong> {
        return try {
            val encoded = URLEncoder.encode(lyricQuery.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://lrclib.net/api/search?q=$encoded")
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val list = mutableListOf<LyricMatchedSong>()
                val seen = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    if (list.size >= limit) break
                    val obj = arr.optJSONObject(i) ?: continue
                    val trackName = obj.optString("trackName", "").trim()
                    val artistName = obj.optString("artistName", "").trim()
                    if (trackName.isBlank() || artistName.isBlank()) continue
                    val key = normalizeKey(trackName, artistName)
                    if (!seen.add(key)) continue
                    val syncedRaw = obj.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                    val plainRaw = obj.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                    val durMs = obj.optLong("duration", 180L).coerceAtLeast(60L) * 1000L
                    val parsedLyrics = when {
                        syncedRaw != null -> parseLrcTimestamps(syncedRaw)
                        plainRaw != null -> distributePlainLyrics(plainRaw, durMs)
                        else -> emptyList()
                    }
                    list.add(LyricMatchedSong(trackName, artistName, parsedLyrics))
                }
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverGlobalTitlesFromMusicBrainz(
        query: String,
        limit: Int,
        offset: Int = 0
    ): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://musicbrainz.org/ws/2/recording/?query=$encoded&fmt=json&limit=$limit&offset=$offset")
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val recordings = JSONObject(resp.body?.string().orEmpty()).optJSONArray("recordings") ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until recordings.length()) {
                    val rec = recordings.optJSONObject(i) ?: continue
                    val title = rec.optString("title", "").trim()
                    val credits = rec.optJSONArray("artist-credit")
                    val artist = credits?.optJSONObject(0)?.optString("name", "")?.trim().orEmpty()
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        pairs.add(title to artist)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun discoverFromListenBrainz(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://api.listenbrainz.org/1/explore/fresh-releases/?days=30&past=true&future=false"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val releases = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("payload")
                    ?.optJSONArray("releases") ?: return@use emptyList()
                val queryTokens = query.lowercase().split(" ").filter { it.length >= 2 }
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until releases.length()) {
                    if (pairs.size >= limit) break
                    val rel = releases.optJSONObject(i) ?: continue
                    val releaseName = rel.optString("release_name", "").trim()
                    val artistName = rel.optString("artist_credit_name", "").trim()
                    if (releaseName.isBlank() || artistName.isBlank()) continue
                    val blob = "$releaseName $artistName".lowercase()
                    if (queryTokens.isEmpty() || queryTokens.any { it in blob }) {
                        pairs.add(releaseName to artistName)
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchOpenWhydGlobalPairs(query: String, limit: Int): List<Pair<String, String>> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://openwhyd.org/search?q=$encoded&format=json")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                val tracksArr = runCatching { JSONObject(body).optJSONObject("results")?.optJSONArray("tracks") }.getOrNull()
                    ?: runCatching { JSONArray(body) }.getOrNull()
                    ?: return@use emptyList()
                val pairs = mutableListOf<Pair<String, String>>()
                for (i in 0 until minOf(tracksArr.length(), limit * 2)) {
                    if (pairs.size >= limit) break
                    val obj = tracksArr.optJSONObject(i) ?: continue
                    val fullName = obj.optString("name", "").trim()
                    if (fullName.isBlank()) continue
                    val parts = fullName.split(" - ", limit = 2)
                    if (parts.size == 2) {
                        pairs.add(parts[1].trim() to parts[0].trim())
                    } else {
                        pairs.add(fullName to "Worldwide Artist")
                    }
                }
                pairs.distinctBy { normalizeKey(it.first, it.second) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val audiusDiscoveryHosts = listOf(
        "https://api.audius.co",
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://discoveryprovider3.audius.co"
    )

    private fun fetchAudiusTrending(limit: Int): List<Track> {
        for (host in audiusDiscoveryHosts) {
            try {
                val url = "$host/v1/tracks/trending?limit=$limit&app_name=SoundLoop"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build()
                val tracks = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val arr = JSONObject(response.body?.string().orEmpty()).optJSONArray("data")
                        ?: return@use emptyList()
                    parseAudiusArray(arr, allowInstrumental = false).take(limit)
                }
                if (tracks.isNotEmpty()) return tracks
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }

    private fun searchAudiusFullSongs(
        query: String,
        limit: Int,
        allowInstrumental: Boolean,
        offset: Int = 0
    ): List<Track> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        for (host in audiusDiscoveryHosts) {
            try {
                val url = "$host/v1/tracks/search?query=$encoded&limit=${limit + 6}&offset=$offset&app_name=SoundLoop"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build()
                val tracks = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val arr = JSONObject(response.body?.string().orEmpty()).optJSONArray("data")
                        ?: return@use emptyList()
                    parseAudiusArray(arr, allowInstrumental).take(limit)
                }
                if (tracks.isNotEmpty()) return tracks
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }

    private fun parseAudiusArray(arr: JSONArray, allowInstrumental: Boolean): List<Track> {
        val list = mutableListOf<Track>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            if (id.isBlank()) continue
            if (!obj.optBoolean("is_streamable", true)) continue
            val durationSec = obj.optLong("duration", 0L)
            if (durationSec < 45L) continue

            val title = obj.optString("title", "Unknown Track")
            val tags = obj.optString("tags", "")
            val rawGenre = obj.optString("genre", "Global Pop")

            if (!allowInstrumental) {
                val combinedText = "$title $tags $rawGenre".lowercase()
                if (instrumentalKeywords.any { it in combinedText }) continue
            }

            val userObj = obj.optJSONObject("user")
            val artist = userObj?.optString("name", "Audius Artist") ?: "Audius Artist"
            val genre = when {
                rawGenre.contains("Electronic", ignoreCase = true) -> "Party & EDM"
                rawGenre.contains("Lo-Fi", ignoreCase = true) -> "Lo-Fi"
                rawGenre.contains("Acoustic", ignoreCase = true) -> "Acoustic"
                else -> "Global Pop"
            }
            val artworkObj = obj.optJSONObject("artwork")
            val coverUrl = artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                ?: artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }

            list.add(
                Track(
                    id = "aud_$id",
                    title = title,
                    artist = artist,
                    album = "Audius Full Master",
                    genre = genre,
                    durationMs = durationSec * 1000L,
                    streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=SoundLoop",
                    artworkUrl = coverUrl,
                    coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
                    accentColorHex = accentPalette[(i + 1) % accentPalette.size],
                    lyrics = emptyList(),
                    bpm = 100 + (i * 4) % 30,
                    qualityLabel = "MP3 Full Master",
                    synthSeed = (id.hashCode() and 0x7fffffff) % 24,
                    addedAtMs = System.currentTimeMillis()
                )
            )
        }
        return list
    }

    private fun searchInternetArchiveFullSongs(query: String, maxItems: Int, page: Int = 1): List<Track> {
        return try {
            val cleanQ = query.trim().replace(Regex("[^A-Za-z0-9 ]"), " ").trim()
            if (cleanQ.length < 3) return emptyList()
            val encodedQ = URLEncoder.encode("mediatype:audio AND ($cleanQ) AND NOT subject:audiobook", "UTF-8")
            val searchUrl = "https://archive.org/advancedsearch.php?q=$encodedQ&fl[]=identifier&fl[]=title&fl[]=creator&rows=$maxItems&page=$page&output=json"
            val req = Request.Builder().url(searchUrl).header("User-Agent", BROWSER_USER_AGENT).build()

            val identifiers = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val docs = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("response")
                    ?.optJSONArray("docs") ?: return emptyList()
                (0 until docs.length()).mapNotNull { idx ->
                    val d = docs.optJSONObject(idx) ?: return@mapNotNull null
                    val id = d.optString("identifier", "")
                    val title = d.optString("title", id)
                    val creator = d.optString("creator", "Archive Artist")
                    if (id.isNotBlank() && !title.contains("audiobook", true)) {
                        Triple(id, title, creator)
                    } else null
                }
            }

            val tracks = mutableListOf<Track>()
            for ((idx, triple) in identifiers.withIndex()) {
                val (identifier, itemTitle, creator) = triple
                val metaReq = Request.Builder()
                    .url("https://archive.org/metadata/$identifier")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build()
                client.newCall(metaReq).execute().use { metaResp ->
                    if (!metaResp.isSuccessful) return@use
                    val metaJson = JSONObject(metaResp.body?.string().orEmpty())
                    val files = metaJson.optJSONArray("files") ?: return@use
                    var flacFile: String? = null
                    var mp3File: String? = null
                    var durationSec = 0L

                    for (fIdx in 0 until files.length()) {
                        val f = files.optJSONObject(fIdx) ?: continue
                        val name = f.optString("name", "")
                        val format = f.optString("format", "")
                        val lenSec = f.optString("length", "0").toDoubleOrNull()?.toLong() ?: 0L
                        if (format.equals("Flac", ignoreCase = true) && name.endsWith(".flac", true) && flacFile == null) {
                            flacFile = name
                            if (lenSec > durationSec) durationSec = lenSec
                        } else if ((format.contains("MP3", true) || name.endsWith(".mp3", true)) && mp3File == null) {
                            mp3File = name
                            if (lenSec > durationSec) durationSec = lenSec
                        }
                    }

                    val chosenFile = flacFile ?: mp3File ?: return@use
                    if (durationSec in 1L..44L) return@use
                    val encodedFile = URLEncoder.encode(chosenFile, "UTF-8").replace("+", "%20")
                    val streamUrl = "https://archive.org/download/$identifier/$encodedFile"

                    tracks.add(
                        Track(
                            id = "ia_${identifier.hashCode().toUInt()}",
                            title = itemTitle.take(64),
                            artist = creator.ifBlank { "Internet Archive" },
                            album = "Lossless Open Archive",
                            genre = classifyPrimaryGenre(itemTitle, creator, query, "", "", 2020),
                            durationMs = if (durationSec > 45L) durationSec * 1000L else 195_000L,
                            streamUrl = streamUrl,
                            artworkUrl = "https://archive.org/services/img/$identifier",
                            coverArtwork = CoverArtwork.ACOUSTIC_TAPE,
                            accentColorHex = accentPalette[(idx + 3) % accentPalette.size],
                            lyrics = emptyList(),
                            bpm = 96,
                            qualityLabel = if (flacFile != null) "24-bit FLAC Full" else "VBR MP3 Full",
                            synthSeed = idx % 24,
                            addedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }
            tracks
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchWikimediaAudio(query: String, limit: Int, offset: Int = 0): List<Track> {
        return try {
            val cleanQ = query.trim().replace(Regex("[^A-Za-z0-9 ]"), " ").trim()
            if (cleanQ.length < 3) return emptyList()
            val encodedQ = URLEncoder.encode("$cleanQ filetype:audio", "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$encodedQ&gsrnamespace=6&gsrlimit=$limit&gsroffset=$offset&prop=imageinfo&iiprop=url|mime|extmetadata&format=json"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val pages = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("query")
                    ?.optJSONObject("pages") ?: return@use emptyList()
                val tracks = mutableListOf<Track>()
                val keys = pages.keys()
                var idx = 0
                while (keys.hasNext()) {
                    val key = keys.next()
                    val pageObj = pages.optJSONObject(key) ?: continue
                    val rawPageTitle = pageObj.optString("title", "")
                        .removePrefix("File:")
                        .substringBeforeLast(".")
                        .replace("_", " ")
                        .trim()
                    val info = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mediaUrl = info.optString("url", "")
                    val mime = info.optString("mime", "").lowercase()
                    val lowerUrl = mediaUrl.lowercase()
                    val isAudio = mime.startsWith("audio/") ||
                        lowerUrl.endsWith(".ogg") ||
                        lowerUrl.endsWith(".mp3") ||
                        lowerUrl.endsWith(".flac") ||
                        lowerUrl.endsWith(".opus") ||
                        lowerUrl.endsWith(".wav")
                    if (!mediaUrl.startsWith("https://") || !isAudio) continue
                    val extMeta = info.optJSONObject("extmetadata")
                    val rawArtist = extMeta?.optJSONObject("Artist")?.optString("value", "")
                        ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
                        ?.takeIf { it.isNotBlank() }
                        ?.take(48)
                        ?: "Wikimedia Commons"
                    tracks.add(
                        Track(
                            id = "wm_${key.hashCode().toUInt()}",
                            title = rawPageTitle.ifBlank { "Commons Audio $idx" }.take(64),
                            artist = rawArtist,
                            album = "Wikimedia Open Audio",
                            genre = classifyPrimaryGenre(rawPageTitle, rawArtist, query, "", "", 2022),
                            durationMs = 190_000L,
                            streamUrl = mediaUrl,
                            artworkUrl = null,
                            coverArtwork = CoverArtwork.FOCUS_EMERALD,
                            accentColorHex = accentPalette[(idx + 2) % accentPalette.size],
                            lyrics = emptyList(),
                            bpm = 96,
                            qualityLabel = "CC Open Audio",
                            synthSeed = idx % 24,
                            addedAtMs = System.currentTimeMillis()
                        )
                    )
                    idx++
                }
                tracks
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun queryJioSaavnLyrics(jioSongId: String, durationMs: Long): List<LyricLine> {
        if (jioSongId.isBlank()) return emptyList()
        return try {
            val url = "https://www.jiosaavn.com/api.php?__call=lyrics.getLyrics&ctx=web6dot0&api_version=4&_format=json&_marker=0&lyrics_id=$jioSongId"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val raw = JSONObject(response.body?.string().orEmpty()).optString("lyrics", "")
                if (raw.isBlank()) return@use emptyList()
                val plain = raw
                    .replace("<br>", "\n", ignoreCase = true)
                    .replace("<br/>", "\n", ignoreCase = true)
                    .replace("<br />", "\n", ignoreCase = true)
                distributePlainLyrics(decodeHtml(plain), durationMs)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun queryLrcLib(title: String, artist: String, durationMs: Long): List<LyricLine> {
        return try {
            val encodedTrack = URLEncoder.encode(title, "UTF-8")
            val encodedArtist = URLEncoder.encode(artist, "UTF-8")
            val url = if (artist.isNotBlank()) {
                "https://lrclib.net/api/search?track_name=$encodedTrack&artist_name=$encodedArtist"
            } else {
                "https://lrclib.net/api/search?q=$encodedTrack"
            }
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SoundLoop-Android/2.0 (https://soundloop.app)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val synced = item.optString("syncedLyrics", "")
                    if (synced.isNotBlank() && synced != "null") {
                        val parsed = parseLrcTimestamps(synced)
                        if (parsed.isNotEmpty()) return@use parsed
                    }
                }
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val plain = item.optString("plainLyrics", "")
                    if (plain.isNotBlank() && plain != "null") {
                        val timed = distributePlainLyrics(plain, durationMs)
                        if (timed.isNotEmpty()) return@use timed
                    }
                }
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun queryLyricsOvh(title: String, artist: String, durationMs: Long): List<LyricLine> {
        if (title.isBlank() || artist.isBlank()) return emptyList()
        return try {
            val encArtist = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
            val encTitle = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
            val url = "https://api.lyrics.ovh/v1/$encArtist/$encTitle"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val json = JSONObject(response.body?.string().orEmpty())
                val lyricsText = json.optString("lyrics", "")
                if (lyricsText.isNotBlank()) distributePlainLyrics(lyricsText, durationMs) else emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseLrcTimestamps(lrc: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")
        val lines = mutableListOf<LyricLine>()
        lrc.lineSequence().forEach { rawLine ->
            val match = regex.find(rawLine.trim())
            if (match != null) {
                val mins = match.groupValues[1].toLongOrNull() ?: 0L
                val secs = match.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = match.groupValues[3]
                val millis = when (fracStr.length) {
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    3 -> fracStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotBlank()) {
                    val ts = mins * 60_000L + secs * 1_000L + millis
                    lines.add(LyricLine(ts, text))
                }
            }
        }
        return lines.sortedBy { it.timestampMs }
    }

    private fun distributePlainLyrics(plain: String, durationMs: Long): List<LyricLine> {
        val rawLines = plain.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("[") }
            .take(70)
            .toList()
        if (rawLines.isEmpty()) return emptyList()
        val effectiveDuration = durationMs.coerceAtLeast(120_000L)
        val step = (effectiveDuration / rawLines.size.coerceAtLeast(1)).coerceIn(2_400L, 6_500L)
        return rawLines.mapIndexed { idx, line ->
            LyricLine(timestampMs = idx * step, text = line)
        }
    }

    private fun decodeHtml(input: String): String {
        if (!input.contains("&")) return input
        return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun cleanQueryTerm(raw: String): String {
        return raw
            .replace(Regex("""\|.*$"""), "")
            .replace(Regex("""\(.*?\)"""), "")
            .replace(Regex("""\[.*?]"""), "")
            .replace(Regex("""-\s*(Official.*|Full.*|Audio.*|Video.*|Lyrics.*|Lyrical.*|Single|Remix.*|Lo-Fi.*|From.*)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun normalizeKey(title: String, artist: String): String {
        val t = cleanQueryTerm(title).lowercase().replace(Regex("""[^a-z0-9]"""), "")
        val a = artist.lowercase().substringBefore(",").substringBefore("&").replace(Regex("""[^a-z0-9]"""), "")
        return "${t}_$a"
    }

    suspend fun isAudioUrlPlayable(url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val host = runCatching { java.net.URL(url).host.lowercase() }.getOrDefault("")
        val ua = if (host.contains("wikimedia.org") || host.contains("wikipedia.org")) {
            "SoundLoop-Android/2.0 (https://soundloop.app)"
        } else {
            BROWSER_USER_AGENT
        }
        repeat(2) { attempt ->
            try {
                val builder = Request.Builder()
                    .url(url)
                    .header("User-Agent", ua)
                    .header("Accept", "*/*")
                if (!url.contains(".m3u8", true) && !url.contains("zeno.fm", true) && !url.contains("icecast", true)) {
                    builder.header("Range", "bytes=0-63")
                }
                probeClient.executeCancellable(builder.build()).use { resp ->
                    if (!resp.isSuccessful) {
                        if (resp.code in setOf(401, 403, 404, 410, 451)) return false
                        if (attempt == 0 && resp.code in setOf(408, 429, 500, 502, 503, 504)) {
                            return@repeat
                        }
                        return false
                    }
                    val cType = resp.header("Content-Type").orEmpty().lowercase()
                    return !cType.contains("text/html")
                }
            } catch (_: Exception) {
                if (attempt >= 1) return false
            }
        }
        return false
    }

    private suspend fun checkHttpStreamEndpoint(
        url: String,
        userAgent: String,
        headers: Map<String, String>,
        isManifest: Boolean
    ): Boolean {
        return try {
            val host = runCatching { java.net.URL(url).host.lowercase() }.getOrDefault("")
            val resolvedUa = if (host.contains("wikimedia.org") || host.contains("wikipedia.org")) {
                "SoundLoop-Android/2.0 (https://soundloop.app)"
            } else {
                userAgent
            }
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", resolvedUa)
                .header("Accept", "*/*")
            headers.forEach { (k, v) ->
                if (!k.equals("User-Agent", true) && !k.equals("Accept", true)) {
                    builder.header(k, v)
                }
            }
            if (!isManifest) {
                builder.header("Range", "bytes=0-63")
            }
            val nextVariantUrl: String? = probeClient.executeCancellable(builder.build()).use { resp ->
                if (!resp.isSuccessful) return false
                val cType = resp.header("Content-Type").orEmpty().lowercase()
                if (cType.contains("text/html")) return false
                if (!isManifest) return true

                val bodySnippet = resp.body?.source()?.let { src ->
                    src.request(2048L)
                    src.buffer.clone().readUtf8(minOf(src.buffer.size, 2048L))
                }.orEmpty()
                if (!bodySnippet.contains("#EXTM3U")) return false

                // If master playlist points to a variant .m3u8 (e.g. Dailymotion vod3.cf.dmcdn.net), verify first variant too!
                val firstVariant = bodySnippet.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("#") && (it.contains(".m3u8", true) || it.startsWith("http")) }
                if (firstVariant != null && firstVariant.contains(".m3u8", true)) {
                    if (firstVariant.startsWith("http")) {
                        firstVariant
                    } else {
                        runCatching { java.net.URL(java.net.URL(url), firstVariant).toString() }.getOrNull()
                    }
                } else {
                    null
                }
            }

            if (nextVariantUrl != null) {
                val vBuilder = Request.Builder()
                    .url(nextVariantUrl)
                    .header("User-Agent", resolvedUa)
                    .header("Accept", "*/*")
                headers.forEach { (k, v) ->
                    if (!k.equals("User-Agent", true) && !k.equals("Accept", true)) {
                        vBuilder.header(k, v)
                    }
                }
                probeClient.executeCancellable(vBuilder.build()).use { vResp ->
                    vResp.isSuccessful && !vResp.header("Content-Type").orEmpty().contains("text/html", true)
                }
            } else {
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun normalizeMatchString(raw: String): String {
        return raw.lowercase()
            .replace(Regex("""\((?:from|feat|ft|official|lyrics|lyrical|audio|video|full|hd|4k|version|remix|reprise|slowed|reverb)[^)]*\)"""), " ")
            .replace(Regex("""\[[^\]]*\]"""), " ")
            .replace("aa", "a")
            .replace("ee", "i")
            .replace("oo", "u")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private val trackMatchStopwords = setOf(
        "the", "of", "in", "on", "at", "to", "a", "an", "and", "or", "by", "with", "from",
        "song", "songs", "music", "audio", "official", "full", "video", "hd", "4k", "lyrics",
        "lyrical", "new", "latest", "feat", "ft", "featuring", "version", "mix", "mp3"
    )

    private fun extractCoreTokens(raw: String): List<String> {
        val norm = normalizeMatchString(raw)
        val all = norm.split(" ").filter { it.isNotBlank() }
        val meaningful = all.filter { it.length >= 2 && it !in trackMatchStopwords }
        return meaningful.ifEmpty { all.filter { it.length >= 2 }.ifEmpty { all } }
    }

    fun isStrictTrackMatch(
        candTitle: String,
        candArtist: String,
        targetTitle: String,
        targetArtist: String,
        candDurationMs: Long = 0L,
        targetDurationMs: Long = 0L
    ): Boolean {
        val cleanTargetTitle = normalizeMatchString(targetTitle)
        val cleanCandTitle = normalizeMatchString(candTitle)
        if (cleanTargetTitle.isBlank() || cleanCandTitle.isBlank()) return false

        if (targetDurationMs > 45_000L && candDurationMs > 45_000L) {
            val diffRatio = kotlin.math.abs(candDurationMs - targetDurationMs).toFloat() /
                targetDurationMs.coerceAtLeast(1L).toFloat()
            if (diffRatio > 0.70f) return false
        }

        val targetTokens = extractCoreTokens(targetTitle)
        val candTokens = extractCoreTokens(candTitle)
        if (targetTokens.isEmpty() || candTokens.isEmpty()) return false

        val cleanTargetArtist = cleanQueryTerm(targetArtist.substringBefore(",").substringBefore("&")).let {
            if (it.equals("SoundLoop Artist", true) || it.equals("Unknown Artist", true)) "" else normalizeMatchString(it)
        }
        val artistTokens = cleanTargetArtist.split(" ").filter { it.length >= 2 }
        val candArtistNorm = "${normalizeMatchString(candArtist)} $cleanCandTitle"
        val artistMatches = artistTokens.isEmpty() || artistTokens.any { tok ->
            Regex("""\b${Regex.escape(tok)}\b""").containsMatchIn(candArtistNorm)
        }

        if (cleanTargetTitle == cleanCandTitle && artistMatches) return true

        val matchedCount = targetTokens.count { tTok ->
            candTokens.any { cTok -> cTok == tTok || (tTok.length >= 5 && cTok.startsWith(tTok)) }
        }
        if (matchedCount == 0) return false

        val phraseMatch = cleanTargetTitle.length >= 4 &&
            Regex("""\b${Regex.escape(cleanTargetTitle)}\b""").containsMatchIn(cleanCandTitle)

        if (targetTokens.size == 1) {
            return (phraseMatch || matchedCount == 1) && artistMatches
        }

        val ratio = matchedCount.toFloat() / targetTokens.size.toFloat()
        return phraseMatch || ratio >= 0.72f || (ratio >= 0.50f && artistMatches)
    }

    suspend fun refreshAudioTrackStream(
        track: Track,
        enabledProviders: Set<String> = DEFAULT_API_PROVIDERS
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        if (track.streamUrl.contains("aac.saavncdn.com") && track.streamUrl.contains("_320.mp4")) {
            val lowUrl = track.streamUrl.replace("_320.mp4", "_160.mp4")
            val lowOk = withTimeoutOrNull(1_200L) { isAudioUrlPlayable(lowUrl) } == true
            if (lowOk) {
                return@withContext lowUrl to "160kbps AAC Full"
            }
        }

        val isYtTrack = track.streamUrl.startsWith("yt_stream://") ||
            track.id.startsWith("yt_") ||
            track.id.startsWith("pip_") ||
            track.id.startsWith("inv_")
        val ytId = if (isYtTrack) {
            track.streamUrl.removePrefix("yt_stream://")
                .takeIf { it.length == 11 }
                ?: track.id.removePrefix("yt_").removePrefix("pip_").removePrefix("inv_")
        } else ""

        val cleanTitle = cleanQueryTerm(track.title)
        val cleanArtist = cleanQueryTerm(track.artist.substringBefore(",").substringBefore("&")).takeIf {
            !it.equals("SoundLoop Artist", true) && !it.equals("Unknown Artist", true)
        }.orEmpty()
        val query = "$cleanTitle $cleanArtist".trim().ifBlank { cleanTitle.ifBlank { track.title } }

        val (ytResolved, rawCandidates) = coroutineScope {
            val ytJob = async {
                if (ytId.length == 11) {
                    withTimeoutOrNull(4_900L) { resolveYoutubeAudioStreamUrl(ytId) }
                } else null
            }
            val jioFull = async { withTimeoutOrNull(2_800L) { searchJioSaavnDirect(query, 8, strictCategory = null, page = 1) } ?: emptyList() }
            val saavnMirror = async { withTimeoutOrNull(2_800L) { searchSaavnMirrorFallback(query, 6, strictCategory = null, page = 1) } ?: emptyList() }
            val jioTitle = async {
                if (cleanTitle.isNotBlank()) {
                    withTimeoutOrNull(2_800L) { searchJioSaavnDirect(cleanTitle, 8, strictCategory = null, page = 1) } ?: emptyList()
                } else emptyList()
            }
            val ytRes = ytJob.await()
            val cands = if (ytRes != null) {
                emptyList()
            } else {
                jioFull.await() + saavnMirror.await() + jioTitle.await()
            }
            ytRes to cands
        }

        if (ytResolved != null) return@withContext ytResolved

        val candidates = rawCandidates
            .distinctBy { it.streamUrl }
            .filter {
                it.streamUrl.startsWith("http") &&
                    it.streamUrl != track.streamUrl &&
                    !it.id.startsWith("pip_") &&
                    !it.id.startsWith("inv_") &&
                    !it.id.startsWith("jam_") &&
                    !it.id.startsWith("aud_") &&
                    !instrumentalKeywords.any { kw -> kw in it.title.lowercase() } &&
                    isStrictTrackMatch(
                        candTitle = it.title,
                        candArtist = it.artist,
                        targetTitle = track.title,
                        targetArtist = track.artist,
                        candDurationMs = it.durationMs,
                        targetDurationMs = track.durationMs
                    )
            }
            .take(8)

        if (candidates.isEmpty()) return@withContext null

        val probeResults = coroutineScope {
            candidates.map { cand ->
                async {
                    val directOk = withTimeoutOrNull(1_600L) { isAudioUrlPlayable(cand.streamUrl) } == true
                    if (directOk) {
                        cand.streamUrl to cand.qualityLabel
                    } else if (cand.streamUrl.contains("aac.saavncdn.com") && cand.streamUrl.contains("_320.mp4")) {
                        val fallback160 = cand.streamUrl.replace("_320.mp4", "_160.mp4")
                        val ok160 = withTimeoutOrNull(1_200L) { isAudioUrlPlayable(fallback160) } == true
                        if (ok160) fallback160 to "160kbps AAC Full" else null
                    } else null
                }
            }.awaitAll()
        }
        probeResults.firstOrNull { it != null }
    }

    // -------------------------------------------------------------------------
    // AUDIO NODE ROUTING & PIPED/INVIDIOUS AUDIO FALLBACKS
    // -------------------------------------------------------------------------

    private val videoJunkKeywords = listOf(
        "#shorts", "shorts", "status video", "whatsapp status", "reaction", "review",
        "making of", "behind the scenes", "interview", "teaser", "trailer", "promo",
        "ringtone", "8d audio", "sped up", "speed up", "nightcore", "bass boosted",
        "chipmunk", "meme", "parody", "funny", "minecraft", "gameplay", "podcast",
        "news", "live stream", "full movie", "jukebox", "playlist", "nonstop"
    )

    private fun parseDurationTextSec(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            2 -> parts[0] * 60L + parts[1]
            else -> 0L
        }
    }

    private fun buildPipedNodeList(enabledProviders: Set<String>): List<String> {
        val meshActive = "GLOBAL_ZERO_DROP_ROUTER" in enabledProviders
        val staticNodes = buildList {
            if ("PIPED_KAVIN" in enabledProviders || "PIPED_NODE_21" in enabledProviders || meshActive) add("https://pipedapi.kavin.rocks")
            if ("PIPED_B_DE" in enabledProviders || "PIPED_NODE_21" in enabledProviders || meshActive) add("https://pipedapi-libre.kavin.rocks")
            if ("PIPED_ADMINFORGE" in enabledProviders || "PIPED_NODE_22" in enabledProviders) add("https://pipedapi.adminforge.de")
            if ("PIPED_COFFEE" in enabledProviders || "PIPED_NODE_22" in enabledProviders) add("https://api.piped.private.coffee")
            if ("PIPED_PROJECTSEGFAULTS" in enabledProviders || "PIPED_NODE_23" in enabledProviders) add("https://pipedapi.in.projectsegfau.lt")
            if ("PIPED_ROCKS" in enabledProviders || "PIPED_NODE_24" in enabledProviders) add("https://pipedapi.tokhmi.xyz")
            if ("PIPED_OK" in enabledProviders || "PIPED_NODE_25" in enabledProviders) add("https://pipedapi.smnz.de")
            if ("PIPED_DARKNESS" in enabledProviders) add("https://pipedapi.moomoo.me")
            if ("PIPED_SYNCPUNDIT" in enabledProviders) add("https://pipedapi.syncpundit.io")
            if ("PIPED_PRIVACYDEV" in enabledProviders) add("https://api.piped.privacydev.net")
            if ("PIPED_GARUDALINUX" in enabledProviders || "PIPED_NODE_23" in enabledProviders) add("https://piped-api.garudalinux.org")
            if ("PIPED_LUNAR" in enabledProviders) add("https://piped-api.lunar.icu")
            if ("PIPED_R4FO" in enabledProviders) add("https://pipedapi.r4fo.com")
            if ("PIPED_DRGNS" in enabledProviders) add("https://pipedapi.drgns.space")
            if ("PIPED_DUCKS" in enabledProviders) add("https://pipedapi.ducks.party")
            if ("PIPED_NOSEBS" in enabledProviders) add("https://pipedapi.nosebs.ru")
        }
        return (cachedLivePipedNodes.toList() + staticNodes).distinct()
    }

    private fun buildInvidiousNodeList(enabledProviders: Set<String>): List<String> {
        val meshActive = "GLOBAL_ZERO_DROP_ROUTER" in enabledProviders
        val staticNodes = buildList {
            if ("INVIDIOUS_NADEKO" in enabledProviders || "INVIDIOUS_NODE_21" in enabledProviders || meshActive) add("https://inv.nadeko.net")
            if ("INVIDIOUS_DATURA" in enabledProviders || "INVIDIOUS_NODE_23" in enabledProviders || meshActive) add("https://iv.datura.network")
            if ("INVIDIOUS_IO_US" in enabledProviders || "INVIDIOUS_NODE_23" in enabledProviders) add("https://invidious.io.lol")
            if ("INVIDIOUS_ARTEMIS" in enabledProviders || "INVIDIOUS_NODE_21" in enabledProviders) add("https://yt.artemislena.eu")
            if ("INVIDIOUS_PERENNIAL" in enabledProviders || "INVIDIOUS_NODE_22" in enabledProviders) add("https://invidious.perennialte.ch")
            if ("INVIDIOUS_YGGDRASIL" in enabledProviders || "INVIDIOUS_NODE_24" in enabledProviders) add("https://invidious.fdn.fr")
            if ("INVIDIOUS_YEWTU" in enabledProviders || "INVIDIOUS_NODE_25" in enabledProviders) add("https://yewtu.be")
            if ("INVIDIOUS_NERDVPN" in enabledProviders) add("https://invidious.nerdvpn.de")
            if ("INVIDIOUS_PRIVACYREDIRECT" in enabledProviders) add("https://invidious.privacyredirect.com")
            if ("INVIDIOUS_JING" in enabledProviders) add("https://invidious.jing.rocks")
            if ("INVIDIOUS_PROTOKOLLA" in enabledProviders) add("https://invidious.protokolla.fi")
            if ("INVIDIOUS_TUXPIZZA" in enabledProviders) add("https://inv.tux.pizza")
            if ("INVIDIOUS_RIVERSIDE" in enabledProviders) add("https://inv.riverside.rocks")
            if ("INVIDIOUS_OSI" in enabledProviders || "INVIDIOUS_NODE_22" in enabledProviders) add("https://invidious.osi.kr")
            if ("INVIDIOUS_VERN" in enabledProviders) add("https://inv.vern.cc")
        }
        return (cachedLiveInvidiousNodes.toList() + staticNodes).distinct()
    }

    private suspend fun fetchPipedAudioStreamUrl(base: String, videoId: String): String? {
        return try {
            val cleanBase = base.trimEnd('/')
            val req = Request.Builder()
                .url("$cleanBase/streams/$videoId")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            videoClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) return@use null
                val sJson = JSONObject(resp.body?.string().orEmpty())
                val audioStreams = sJson.optJSONArray("audioStreams") ?: return@use null
                var bestAudioUrl: String? = null
                var bestAudioScore = -1
                for (j in 0 until audioStreams.length()) {
                    val a = audioStreams.optJSONObject(j) ?: continue
                    val rawU = a.optString("url", "")
                    val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                    if (!u.startsWith("https://")) continue
                    val mime = a.optString("mimeType", "").lowercase()
                    val br = a.optInt("bitrate", 0)
                    val s = br + (if (mime.contains("mp4") || mime.contains("m4a")) 500_000 else 0)
                    if (s > bestAudioScore) {
                        bestAudioScore = s
                        bestAudioUrl = u
                    }
                }
                bestAudioUrl
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchInvidiousAudioStreamUrl(base: String, videoId: String): String? {
        return try {
            val cleanBase = base.trimEnd('/')
            val req = Request.Builder()
                .url("$cleanBase/api/v1/videos/$videoId?local=true")
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            videoClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) return@use null
                val vJson = JSONObject(resp.body?.string().orEmpty())
                val adaptive = vJson.optJSONArray("adaptiveFormats") ?: return@use null
                var bestAudioUrl: String? = null
                var bestAudioScore = -1
                for (k in 0 until adaptive.length()) {
                    val af = adaptive.optJSONObject(k) ?: continue
                    val type = af.optString("type", "").lowercase()
                    val rawU = af.optString("url", "")
                    val u = if (rawU.startsWith("/")) "$cleanBase$rawU" else rawU
                    if (!type.startsWith("audio/") || !u.startsWith("https://")) continue
                    val br = af.optInt("bitrate", 0)
                    val sc = br + (if (type.contains("mp4")) 400_000 else 0)
                    if (sc > bestAudioScore) {
                        bestAudioScore = sc
                        bestAudioUrl = u
                    }
                }
                bestAudioUrl
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private const val DESKTOP_CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        private const val ANDROID_VR_USER_AGENT =
            "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 14; Quest 3) gzip"

        private const val IOS_YT_USER_AGENT =
            "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_0 like Mac OS X)"

        val DEFAULT_API_PROVIDERS: Set<String> = MusicApiProvider.entries.map { it.id }.toSet()

        fun isOfficialLabelChannel(channel: String, title: String = ""): Boolean {
            val lower = "$channel $title".lowercase()
            val labels = listOf(
                "t-series", "tseries", "zee music", "sony music", "yrf", "yash raj", "tips", "vevo",
                "speed records", "saregama", "venus", "eros now", "wave music", "times music",
                "pawan singh", "khesari", "geet mp3", "desi records", "t-series apna punjab",
                "aditya music", "junglee music", "shemaroo", "ishtar", "lahari", "desi melodies",
                "white hill", "warner music", "universal music", "atlantic records", "republic records",
                "interscope", "columbia records", "rca records", "hybe", "smtown", "jyp", "yg entertainment"
            )
            return labels.any { it in lower }
        }
    }
}
