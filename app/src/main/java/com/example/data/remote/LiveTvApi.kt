package com.example.data.remote

import android.content.Context
import com.example.data.model.LiveTvCatalogResult
import com.example.data.model.LiveTvChannel
import com.example.data.model.LiveTvCountry
import com.example.data.model.LiveTvStreamOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

class LiveTvApi(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
        .dns(FastCachedDns)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val cacheFile = File(context.cacheDir, "livetv_world_catalog_v5.json")

    @Volatile
    private var memoryCache: LiveTvCatalogResult? = null

    suspend fun loadCatalog(forceRefresh: Boolean = false): LiveTvCatalogResult =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                memoryCache?.let { return@withContext it }
                readDiskCache(allowStale = false)?.let { cached ->
                    memoryCache = cached
                    return@withContext cached
                }
            }

            val mergedCatalog = runCatching { fetchCombinedGlobalAndIndiaCatalog() }.getOrNull()
            if (mergedCatalog != null && mergedCatalog.channels.isNotEmpty()) {
                memoryCache = mergedCatalog
                writeDiskCache(mergedCatalog)
                return@withContext mergedCatalog
            }

            val m3uFallback = runCatching { fetchFromM3uMirrors() }.getOrNull()
            if (m3uFallback != null && m3uFallback.channels.isNotEmpty()) {
                memoryCache = m3uFallback
                writeDiskCache(m3uFallback)
                return@withContext m3uFallback
            }

            readDiskCache(allowStale = true)?.let { stale ->
                memoryCache = stale
                return@withContext stale
            }

            LiveTvCatalogResult(
                channels = emptyList(),
                countries = emptyList(),
                categories = emptyList(),
                totalStreamsIndexed = 0,
                fromCache = false,
                sourceLabel = "Offline"
            )
        }

    fun clearCache() {
        memoryCache = null
        runCatching { cacheFile.delete() }
    }

    private suspend fun fetchCombinedGlobalAndIndiaCatalog(): LiveTvCatalogResult = coroutineScope {
        val jsonDef = async { runCatching { fetchFromIptvOrgApi() }.getOrNull() }
        val extraSources = listOf(
            // India National & All Regional Languages (Free-to-Air open registries)
            Triple("https://iptv-org.github.io/iptv/countries/in.m3u", "IN", null),
            Triple("https://iptv-org.github.io/iptv/languages/hin.m3u", "IN", "Hindi"),
            Triple("https://iptv-org.github.io/iptv/languages/tam.m3u", "IN", "Tamil"),
            Triple("https://iptv-org.github.io/iptv/languages/tel.m3u", "IN", "Telugu"),
            Triple("https://iptv-org.github.io/iptv/languages/kan.m3u", "IN", "Kannada"),
            Triple("https://iptv-org.github.io/iptv/languages/ben.m3u", "IN", "Bengali"),
            Triple("https://iptv-org.github.io/iptv/languages/mar.m3u", "IN", "Marathi"),
            Triple("https://iptv-org.github.io/iptv/languages/pan.m3u", "IN", "Punjabi"),
            Triple("https://iptv-org.github.io/iptv/languages/guj.m3u", "IN", "Gujarati"),
            Triple("https://iptv-org.github.io/iptv/languages/mal.m3u", "IN", "Malayalam"),
            Triple("https://iptv-org.github.io/iptv/languages/urd.m3u", "IN", "Urdu"),
            Triple("https://iptv-org.github.io/iptv/languages/bho.m3u", "IN", "Bhojpuri"),
            Triple("https://iptv-org.github.io/iptv/languages/ori.m3u", "IN", "Odia"),
            Triple("https://iptv-org.github.io/iptv/languages/asm.m3u", "IN", "Assamese"),
            Triple("https://iptv-org.github.io/iptv/languages/nep.m3u", "IN", "Nepali"),
            Triple("https://iptv-org.github.io/iptv/languages/san.m3u", "IN", "Sanskrit"),
            Triple("https://iptv-org.github.io/iptv/languages/kas.m3u", "IN", "Kashmiri"),
            Triple("https://iptv-org.github.io/iptv/languages/kok.m3u", "IN", "Konkani"),
            Triple("https://iptv-org.github.io/iptv/languages/mai.m3u", "IN", "Maithili"),
            Triple("https://iptv-org.github.io/iptv/languages/mni.m3u", "IN", "Manipuri"),
            Triple("https://iptv-org.github.io/iptv/languages/snd.m3u", "IN", "Sindhi"),
            Triple("https://iptv-org.github.io/iptv/languages/sat.m3u", "IN", "Santali"),
            Triple("https://iptv-org.github.io/iptv/languages/tcy.m3u", "IN", "Tulu"),
            // Indian States & Subdivisions (Open FTA local/regional HD channels)
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-mh.m3u", "IN", "Maharashtra"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-dl.m3u", "IN", "Delhi"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-up.m3u", "IN", "Uttar Pradesh"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-br.m3u", "IN", "Bihar"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-wb.m3u", "IN", "West Bengal"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-tn.m3u", "IN", "Tamil Nadu"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-ap.m3u", "IN", "Andhra Pradesh"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-ts.m3u", "IN", "Telangana"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-ka.m3u", "IN", "Karnataka"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-kl.m3u", "IN", "Kerala"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-gj.m3u", "IN", "Gujarat"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-rj.m3u", "IN", "Rajasthan"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-pb.m3u", "IN", "Punjab"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-hr.m3u", "IN", "Haryana"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-mp.m3u", "IN", "Madhya Pradesh"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-or.m3u", "IN", "Odisha"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-as.m3u", "IN", "Assam"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-jh.m3u", "IN", "Jharkhand"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-ct.m3u", "IN", "Chhattisgarh"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-uk.m3u", "IN", "Uttarakhand"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-hp.m3u", "IN", "Himachal"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-jk.m3u", "IN", "Jammu & Kashmir"),
            Triple("https://iptv-org.github.io/iptv/subdivisions/in-ga.m3u", "IN", "Goa"),
            // Major Free-to-Air Categories Worldwide
            Triple("https://iptv-org.github.io/iptv/categories/sports.m3u", null, "Sports"),
            Triple("https://iptv-org.github.io/iptv/categories/movies.m3u", null, "Movies"),
            Triple("https://iptv-org.github.io/iptv/categories/entertainment.m3u", null, "Entertainment"),
            Triple("https://iptv-org.github.io/iptv/categories/music.m3u", null, "Music"),
            Triple("https://iptv-org.github.io/iptv/categories/news.m3u", null, "News"),
            Triple("https://iptv-org.github.io/iptv/categories/kids.m3u", null, "Kids"),
            Triple("https://iptv-org.github.io/iptv/categories/documentary.m3u", null, "Documentary"),
            Triple("https://iptv-org.github.io/iptv/categories/comedy.m3u", null, "Comedy"),
            Triple("https://iptv-org.github.io/iptv/categories/classic.m3u", null, "Classic"),
            Triple("https://iptv-org.github.io/iptv/categories/animation.m3u", null, "Animation"),
            Triple("https://iptv-org.github.io/iptv/categories/lifestyle.m3u", null, "Lifestyle"),
            Triple("https://iptv-org.github.io/iptv/categories/science.m3u", null, "Science"),
            Triple("https://iptv-org.github.io/iptv/categories/education.m3u", null, "Education"),
            Triple("https://iptv-org.github.io/iptv/categories/business.m3u", null, "Business"),
            Triple("https://iptv-org.github.io/iptv/categories/travel.m3u", null, "Travel"),
            Triple("https://iptv-org.github.io/iptv/categories/cooking.m3u", null, "Cooking"),
            Triple("https://iptv-org.github.io/iptv/categories/weather.m3u", null, "Weather"),
            Triple("https://iptv-org.github.io/iptv/categories/auto.m3u", null, "Auto"),
            Triple("https://iptv-org.github.io/iptv/categories/religious.m3u", null, "Devotional"),
            Triple("https://iptv-org.github.io/iptv/categories/family.m3u", null, "Family"),
            Triple("https://iptv-org.github.io/iptv/categories/general.m3u", null, "General"),
            Triple("https://iptv-org.github.io/iptv/categories/series.m3u", null, "Series"),
            Triple("https://iptv-org.github.io/iptv/categories/culture.m3u", null, "Culture"),
            Triple("https://iptv-org.github.io/iptv/categories/legislative.m3u", null, "Public"),
            Triple("https://iptv-org.github.io/iptv/categories/relax.m3u", null, "Relax"),
            Triple("https://iptv-org.github.io/iptv/categories/outdoor.m3u", null, "Outdoor"),
            // Major Global & South Asia Countries & Curated Free-TV Mirrors
            Triple("https://iptv-org.github.io/iptv/countries/us.m3u", "US", null),
            Triple("https://iptv-org.github.io/iptv/countries/gb.m3u", "GB", null),
            Triple("https://iptv-org.github.io/iptv/countries/pk.m3u", "PK", null),
            Triple("https://iptv-org.github.io/iptv/countries/bd.m3u", "BD", null),
            Triple("https://iptv-org.github.io/iptv/countries/np.m3u", "NP", null),
            Triple("https://iptv-org.github.io/iptv/countries/lk.m3u", "LK", null),
            Triple("https://iptv-org.github.io/iptv/countries/ae.m3u", "AE", null),
            Triple("https://raw.githubusercontent.com/Free-TV/IPTV/master/playlists/playlist_india.m3u8", "IN", null),
            Triple("https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8", null, null)
        )
        val sem = Semaphore(10)
        val m3uDefs = extraSources.map { (url, defaultCc, defaultCat) ->
            async {
                sem.withPermit {
                    val raw = fetchString(url) ?: return@withPermit null
                    parseM3uPlaylist(
                        raw = raw,
                        sourceLabel = url.substringAfterLast("/"),
                        defaultCountryCode = defaultCc,
                        defaultCategory = defaultCat
                    )
                }
            }
        }

        val jsonCatalog = jsonDef.await()
        val extraCatalogs = m3uDefs.mapNotNull { it.await() }
        val allLists = buildList {
            jsonCatalog?.let { add(it) }
            addAll(extraCatalogs)
        }
        val merged = mergeCatalogs(allLists, sourceLabel = "Global Open FTA HD Registries")
        warmUpTopHosts(merged.channels)
        merged
    }

    private fun warmUpTopHosts(channels: List<LiveTvChannel>) {
        val topHosts = channels.asSequence()
            .take(35)
            .mapNotNull { runCatching { URI(it.primaryStream.url).host }.getOrNull() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(20)
            .toList()
        topHosts.forEach { host ->
            runCatching { FastCachedDns.lookup(host) }
        }
    }

    private suspend fun fetchFromIptvOrgApi(): LiveTvCatalogResult = coroutineScope {
        val channelsDef = async { fetchString("https://iptv-org.github.io/api/channels.json") }
        val streamsDef = async { fetchString("https://iptv-org.github.io/api/streams.json") }
        val countriesDef = async { fetchString("https://iptv-org.github.io/api/countries.json") }
        val categoriesDef = async { fetchString("https://iptv-org.github.io/api/categories.json") }

        val channelsRaw = channelsDef.await() ?: error("channels unavailable")
        val streamsRaw = streamsDef.await() ?: error("streams unavailable")
        val countriesRaw = countriesDef.await()
        val categoriesRaw = categoriesDef.await()

        parseIptvOrgJson(
            channelsJson = channelsRaw,
            streamsJson = streamsRaw,
            countriesJson = countriesRaw,
            categoriesJson = categoriesRaw
        )
    }

    private fun fetchFromM3uMirrors(): LiveTvCatalogResult {
        val mirrors = listOf(
            "https://iptv-org.github.io/iptv/countries/in.m3u" to "IN",
            "https://iptv-org.github.io/iptv/categories/sports.m3u" to null,
            "https://iptv-org.github.io/iptv/index.m3u" to null,
            "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8" to null
        )
        val results = mutableListOf<LiveTvCatalogResult>()
        for ((url, cc) in mirrors) {
            val raw = fetchString(url) ?: continue
            val parsed = parseM3uPlaylist(
                raw = raw,
                sourceLabel = if (url.contains("iptv-org")) "IPTV-Org M3U" else "Free-TV Global",
                defaultCountryCode = cc,
                defaultCategory = if (url.contains("sports")) "Sports" else null
            )
            if (parsed.channels.isNotEmpty()) results.add(parsed)
        }
        if (results.isEmpty()) {
            return LiveTvCatalogResult(emptyList(), emptyList(), emptyList(), 0, false, "Unavailable")
        }
        return mergeCatalogs(results, sourceLabel = "Global M3U Mirrors")
    }

    private fun fetchString(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "SoundLoop-LiveTV/1.0 (Android)")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            res.body?.string()
        }
    }.getOrNull()

    private fun writeDiskCache(catalog: LiveTvCatalogResult) {
        runCatching {
            val root = JSONObject()
            root.put("ts", System.currentTimeMillis())
            root.put("source", catalog.sourceLabel)
            root.put("streamsTotal", catalog.totalStreamsIndexed)
            val arr = JSONArray()
            catalog.channels.take(MAX_DISK_CACHED_CHANNELS).forEach { ch ->
                val o = JSONObject()
                o.put("id", ch.id)
                o.put("n", ch.name)
                o.put("cc", ch.countryCode)
                o.put("cn", ch.countryName)
                o.put("fl", ch.countryFlag)
                if (!ch.logoUrl.isNullOrBlank()) o.put("lg", ch.logoUrl)
                o.put("q", ch.primaryQualityLabel)
                o.put("qr", ch.maxQualityRank)
                val cats = JSONArray()
                ch.categories.forEach { cats.put(it) }
                o.put("c", cats)
                val stArr = JSONArray()
                ch.streams.take(6).forEach { st ->
                    val so = JSONObject()
                    so.put("u", st.url)
                    so.put("q", st.qualityLabel)
                    so.put("r", st.qualityRank)
                    if (!st.userAgent.isNullOrBlank()) so.put("ua", st.userAgent)
                    if (!st.referrer.isNullOrBlank()) so.put("rf", st.referrer)
                    stArr.put(so)
                }
                o.put("s", stArr)
                arr.put(o)
            }
            root.put("channels", arr)
            cacheFile.writeText(root.toString())
        }
    }

    private fun readDiskCache(allowStale: Boolean): LiveTvCatalogResult? = runCatching {
        if (!cacheFile.exists()) return null
        val root = JSONObject(cacheFile.readText())
        val ts = root.optLong("ts", 0L)
        if (!allowStale && System.currentTimeMillis() - ts > CACHE_TTL_MS) return null
        val arr = root.optJSONArray("channels") ?: return null
        val channels = ArrayList<LiveTvChannel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val stArr = o.optJSONArray("s") ?: continue
            val streams = mutableListOf<LiveTvStreamOption>()
            for (j in 0 until stArr.length()) {
                val so = stArr.optJSONObject(j) ?: continue
                val url = so.optString("u").trim()
                if (url.isBlank()) continue
                streams.add(
                    LiveTvStreamOption(
                        url = url,
                        qualityLabel = so.optString("q", "HD"),
                        qualityRank = so.optInt("r", 720),
                        userAgent = so.optString("ua").takeIf { it.isNotBlank() },
                        referrer = so.optString("rf").takeIf { it.isNotBlank() }
                    )
                )
            }
            if (streams.isEmpty()) continue
            val catsArr = o.optJSONArray("c")
            val cats = mutableListOf<String>()
            if (catsArr != null) {
                for (k in 0 until catsArr.length()) {
                    catsArr.optString(k).takeIf { it.isNotBlank() }?.let(cats::add)
                }
            }
            val rank = o.optInt("qr", streams.first().qualityRank)
            channels.add(
                LiveTvChannel(
                    id = o.optString("id"),
                    name = o.optString("n"),
                    countryCode = o.optString("cc", "INT"),
                    countryName = o.optString("cn", "International"),
                    countryFlag = o.optString("fl", "\uD83C\uDF0D"),
                    categories = cats.ifEmpty { listOf("General") },
                    logoUrl = o.optString("lg").takeIf { it.isNotBlank() },
                    streams = streams,
                    primaryQualityLabel = o.optString("q", streams.first().qualityLabel),
                    maxQualityRank = rank,
                    isHd = rank >= 720
                )
            )
        }
        if (channels.isEmpty()) return null
        buildCatalogSummary(
            channels = channels,
            totalStreamsIndexed = root.optInt("streamsTotal", channels.size),
            fromCache = true,
            sourceLabel = root.optString("source", "IPTV-Org Global")
        )
    }.getOrNull()

    companion object {
        private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L
        private const val MAX_DISK_CACHED_CHANNELS = 25_000
        private const val MAX_MIRRORS_PER_CHANNEL = 10

        fun parseIptvOrgJson(
            channelsJson: String,
            streamsJson: String,
            countriesJson: String?,
            categoriesJson: String?
        ): LiveTvCatalogResult {
            val countryNames = HashMap<String, Pair<String, String>>(260)
            if (!countriesJson.isNullOrBlank()) {
                val cArr = JSONArray(countriesJson)
                for (i in 0 until cArr.length()) {
                    val o = cArr.optJSONObject(i) ?: continue
                    val code = o.optString("code").uppercase(Locale.US)
                    val name = o.optString("name").trim()
                    val flag = o.optString("flag").trim().ifBlank { countryCodeToFlag(code) }
                    if (code.isNotBlank() && name.isNotBlank()) {
                        countryNames[code] = name to flag
                    }
                }
            }

            val categoryNames = HashMap<String, String>(40)
            if (!categoriesJson.isNullOrBlank()) {
                val catArr = JSONArray(categoriesJson)
                for (i in 0 until catArr.length()) {
                    val o = catArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").lowercase(Locale.US)
                    val name = o.optString("name").trim()
                    if (id.isNotBlank() && name.isNotBlank()) {
                        categoryNames[id] = name
                    }
                }
            }

            val streamMap = HashMap<String, MutableList<LiveTvStreamOption>>(8192)
            val sArr = JSONArray(streamsJson)
            var totalStreams = 0
            for (i in 0 until sArr.length()) {
                val o = sArr.optJSONObject(i) ?: continue
                val channelId = o.optString("channel").trim()
                val url = o.optString("url").trim()
                if (channelId.isBlank() || !isPlayableStreamUrl(url)) continue
                val qualityStr = o.optString("quality").trim().ifBlank { inferQualityFromUrl(url) }
                val rank = parseQualityRank(qualityStr)
                val option = LiveTvStreamOption(
                    url = url,
                    qualityLabel = normalizeQualityLabel(qualityStr, rank),
                    qualityRank = rank,
                    userAgent = o.optString("user_agent").takeIf { it.isNotBlank() && it != "null" },
                    referrer = o.optString("referrer").takeIf { it.isNotBlank() && it != "null" }
                )
                streamMap.getOrPut(channelId) { mutableListOf() }.add(option)
                totalStreams++
            }

            val chArr = JSONArray(channelsJson)
            val result = ArrayList<LiveTvChannel>(streamMap.size.coerceAtMost(MAX_DISK_CACHED_CHANNELS))
            for (i in 0 until chArr.length()) {
                val o = chArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                if (id.isBlank()) continue
                if (o.optBoolean("is_nsfw", false)) continue
                if (!o.isNull("closed") && o.optString("closed").isNotBlank()) continue

                val rawStreams = streamMap[id] ?: continue
                val rankedStreams = rawStreams
                    .distinctBy { it.url }
                    .sortedWith(
                        compareByDescending<LiveTvStreamOption> { it.url.startsWith("https://") }
                            .thenByDescending { it.isHls }
                            .thenByDescending { it.qualityRank }
                    )
                    .take(MAX_MIRRORS_PER_CHANNEL)
                if (rankedStreams.isEmpty()) continue

                val name = o.optString("name").trim().ifBlank { id }
                val cc = o.optString("country").uppercase(Locale.US).ifBlank { "INT" }
                val (cName, cFlag) = countryNames[cc] ?: (fallbackCountryName(cc) to countryCodeToFlag(cc))
                val logo = o.optString("logo").trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
                val catsArr = o.optJSONArray("categories")
                val cats = mutableListOf<String>()
                if (catsArr != null) {
                    for (j in 0 until catsArr.length()) {
                        val rawCat = catsArr.optString(j).lowercase(Locale.US)
                        val mapped = categoryNames[rawCat] ?: rawCat.replaceFirstChar { it.uppercase() }
                        if (mapped.isNotBlank() && !mapped.equals("XXX", ignoreCase = true)) {
                            cats.add(mapped)
                        }
                    }
                }
                val best = rankedStreams.first()
                result.add(
                    LiveTvChannel(
                        id = id,
                        name = name,
                        countryCode = cc,
                        countryName = cName,
                        countryFlag = cFlag,
                        categories = cats.ifEmpty { listOf("General") },
                        logoUrl = logo,
                        streams = rankedStreams,
                        primaryQualityLabel = best.qualityLabel,
                        maxQualityRank = best.qualityRank,
                        isHd = best.qualityRank >= 720
                    )
                )
            }

            val sorted = result.sortedWith(
                compareByDescending<LiveTvChannel> { it.countryCode == "IN" }
                    .thenByDescending { it.isHd }
                    .thenByDescending { it.maxQualityRank }
                    .thenBy { it.name.lowercase(Locale.US) }
            )

            return buildCatalogSummary(
                channels = sorted,
                totalStreamsIndexed = totalStreams,
                fromCache = false,
                sourceLabel = "IPTV-Org Global"
            )
        }

        fun parseM3uPlaylist(
            raw: String,
            sourceLabel: String,
            defaultCountryCode: String? = null,
            defaultCategory: String? = null
        ): LiveTvCatalogResult {
            val lines = raw.lineSequence().iterator()
            val map = LinkedHashMap<String, LiveTvChannel>(2048)
            var currentMeta: String? = null
            var count = 0

            while (lines.hasNext()) {
                val line = lines.next().trim()
                if (line.isBlank()) continue
                if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                    currentMeta = line
                } else if (currentMeta != null && isPlayableStreamUrl(line)) {
                    count++
                    val rawName = currentMeta.substringAfterLast(",").trim().ifBlank { "Live TV $count" }
                    val cleanName = rawName.replace(Regex("\\s*\\(\\d{3,4}p\\)|\\s*\\[[^\\]]*\\]"), "").trim().ifBlank { rawName }
                    val logo = extractM3uAttr(currentMeta, "tvg-logo")?.takeIf { it.startsWith("http") }
                    val rawGroup = extractM3uAttr(currentMeta, "group-title")?.split(";")?.firstOrNull()?.trim().orEmpty()
                    val cats = buildList {
                        if (rawGroup.isNotBlank() && !rawGroup.equals("Undefined", ignoreCase = true)) add(rawGroup)
                        if (!defaultCategory.isNullOrBlank() && none { it.equals(defaultCategory, ignoreCase = true) }) add(defaultCategory)
                        if (isEmpty()) add("General")
                    }
                    val ccAttr = extractM3uAttr(currentMeta, "tvg-country")?.uppercase(Locale.US)?.take(2)
                        ?.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
                    val cc = ccAttr ?: defaultCountryCode?.uppercase(Locale.US) ?: inferCountryCodeFromName(cleanName, rawGroup)
                    val qualityStr = inferQualityFromNameOrUrl(rawName, line)
                    val rank = parseQualityRank(qualityStr)
                    val id = extractM3uAttr(currentMeta, "tvg-id").orEmpty().ifBlank {
                        "${cc}_${cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}"
                    }
                    val option = LiveTvStreamOption(
                        url = line,
                        qualityLabel = normalizeQualityLabel(qualityStr, rank),
                        qualityRank = rank
                    )
                    val existing = map[id]
                    if (existing != null) {
                        if (existing.streams.size < MAX_MIRRORS_PER_CHANNEL && existing.streams.none { it.url == line }) {
                            val updatedStreams = (existing.streams + option).sortedWith(
                                compareByDescending<LiveTvStreamOption> { it.url.startsWith("https://") }
                                    .thenByDescending { it.isHls }
                                    .thenByDescending { it.qualityRank }
                            )
                            val best = updatedStreams.first()
                            map[id] = existing.copy(
                                streams = updatedStreams,
                                primaryQualityLabel = best.qualityLabel,
                                maxQualityRank = best.qualityRank,
                                isHd = best.qualityRank >= 720,
                                logoUrl = existing.logoUrl ?: logo,
                                categories = (existing.categories + cats).distinct()
                            )
                        }
                    } else if (map.size < MAX_DISK_CACHED_CHANNELS) {
                        map[id] = LiveTvChannel(
                            id = id,
                            name = cleanName,
                            countryCode = cc,
                            countryName = fallbackCountryName(cc),
                            countryFlag = countryCodeToFlag(cc),
                            categories = cats,
                            logoUrl = logo,
                            streams = listOf(option),
                            primaryQualityLabel = option.qualityLabel,
                            maxQualityRank = rank,
                            isHd = rank >= 720
                        )
                    }
                    currentMeta = null
                }
            }

            val sorted = map.values.sortedWith(
                compareByDescending<LiveTvChannel> { it.countryCode == "IN" }
                    .thenByDescending { it.isHd }
                    .thenByDescending { it.maxQualityRank }
                    .thenBy { it.name.lowercase(Locale.US) }
            )
            return buildCatalogSummary(sorted, count, fromCache = false, sourceLabel = sourceLabel)
        }

        fun mergeCatalogs(catalogs: List<LiveTvCatalogResult>, sourceLabel: String): LiveTvCatalogResult {
            val merged = LinkedHashMap<String, LiveTvChannel>(8192)
            val nameKeyToId = HashMap<String, String>(8192)
            var totalStreams = 0

            for (cat in catalogs) {
                totalStreams += cat.totalStreamsIndexed
                for (ch in cat.channels) {
                    val normKey = "${ch.countryCode}_${ch.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}"
                    val targetKey = when {
                        merged.containsKey(ch.id) -> ch.id
                        nameKeyToId.containsKey(normKey) -> nameKeyToId[normKey]!!
                        else -> ch.id
                    }
                    val existing = merged[targetKey]
                    if (existing == null) {
                        if (merged.size < MAX_DISK_CACHED_CHANNELS) {
                            merged[targetKey] = ch
                            if (normKey.length > 4) nameKeyToId[normKey] = targetKey
                        }
                    } else {
                        val combinedStreams = (existing.streams + ch.streams)
                            .distinctBy { it.url }
                            .sortedWith(
                                compareByDescending<LiveTvStreamOption> { it.url.startsWith("https://") }
                                    .thenByDescending { it.isHls }
                                    .thenByDescending { it.qualityRank }
                            )
                            .take(MAX_MIRRORS_PER_CHANNEL)
                        val best = combinedStreams.first()
                        val mergedCats = (existing.categories + ch.categories)
                            .filterNot { it.equals("General", ignoreCase = true) }
                            .distinct()
                            .ifEmpty { listOf("General") }
                        merged[targetKey] = existing.copy(
                            logoUrl = existing.logoUrl ?: ch.logoUrl,
                            categories = mergedCats,
                            streams = combinedStreams,
                            primaryQualityLabel = best.qualityLabel,
                            maxQualityRank = best.qualityRank,
                            isHd = best.qualityRank >= 720
                        )
                    }
                }
            }

            val sorted = merged.values
                .map { ch ->
                    if (com.example.data.model.IndiaCricketChannels.matchesAnyCricketName(ch.name) &&
                        ch.categories.none { it.equals("Cricket", ignoreCase = true) }
                    ) {
                        ch.copy(categories = listOf("Cricket") + ch.categories)
                    } else ch
                }
                .sortedWith(
                    compareByDescending<LiveTvChannel> { it.categories.any { c -> c.equals("Cricket", ignoreCase = true) } }
                        .thenByDescending { it.countryCode == "IN" }
                        .thenByDescending { it.categories.any { c -> c.equals("Sports", ignoreCase = true) } }
                        .thenByDescending { it.maxQualityRank }
                        .thenBy { it.name.lowercase(Locale.US) }
                )
            return buildCatalogSummary(sorted, totalStreams, fromCache = false, sourceLabel = sourceLabel)
        }

        private fun buildCatalogSummary(
            channels: List<LiveTvChannel>,
            totalStreamsIndexed: Int,
            fromCache: Boolean,
            sourceLabel: String
        ): LiveTvCatalogResult {
            val countryCounts = HashMap<String, Triple<String, String, Int>>()
            val categoryCounts = HashMap<String, Int>()
            for (ch in channels) {
                val cur = countryCounts[ch.countryCode]
                countryCounts[ch.countryCode] = Triple(ch.countryName, ch.countryFlag, (cur?.third ?: 0) + 1)
                for (cat in ch.categories) {
                    categoryCounts[cat] = (categoryCounts[cat] ?: 0) + 1
                }
            }
            val countries = countryCounts.entries
                .map { (code, triple) -> LiveTvCountry(code, triple.first, triple.second, triple.third) }
                .sortedWith(
                    compareByDescending<LiveTvCountry> { it.code == "IN" }
                        .thenByDescending { it.channelCount }
                        .thenBy { it.name }
                )
            val categories = categoryCounts.entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(20)
            return LiveTvCatalogResult(
                channels = channels,
                countries = countries,
                categories = categories,
                totalStreamsIndexed = totalStreamsIndexed,
                fromCache = fromCache,
                sourceLabel = sourceLabel
            )
        }

        fun filterChannels(
            channels: List<LiveTvChannel>,
            query: String,
            countryCode: String?,
            category: String?,
            hdOnly: Boolean,
            favoriteIds: Set<String> = emptySet(),
            favoritesOnly: Boolean = false
        ): List<LiveTvChannel> {
            val q = query.trim().lowercase(Locale.US)
            return channels.asSequence()
                .filter { ch ->
                    if (favoritesOnly && ch.id !in favoriteIds) return@filter false
                    if (hdOnly && !ch.isHd) return@filter false
                    if (!countryCode.isNullOrBlank() && ch.countryCode != countryCode) return@filter false
                    if (!category.isNullOrBlank() && ch.categories.none { it.equals(category, ignoreCase = true) }) return@filter false
                    if (q.isNotEmpty()) {
                        val hit = ch.name.lowercase(Locale.US).contains(q) ||
                            ch.countryName.lowercase(Locale.US).contains(q) ||
                            ch.countryCode.lowercase(Locale.US) == q ||
                            ch.categories.any { it.lowercase(Locale.US).contains(q) } ||
                            ch.primaryQualityLabel.lowercase(Locale.US).contains(q)
                        if (!hit) return@filter false
                    }
                    true
                }
                .toList()
        }

        private fun isPlayableStreamUrl(url: String): Boolean {
            if (!url.startsWith("https://") && !url.startsWith("http://")) return false
            val lower = url.lowercase(Locale.US)
            return !lower.endsWith(".mp3") && !lower.endsWith(".aac") && !lower.contains("youtube.com/watch")
        }

        private fun parseQualityRank(raw: String): Int {
            val lower = raw.lowercase(Locale.US)
            return when {
                "2160" in lower || "4k" in lower || "uhd" in lower -> 2160
                "1440" in lower || "2k" in lower -> 1440
                "1080" in lower || "fhd" in lower -> 1080
                "720" in lower || "hd" in lower -> 720
                "576" in lower -> 576
                "480" in lower -> 480
                "360" in lower -> 360
                "240" in lower -> 240
                else -> 720
            }
        }

        private fun normalizeQualityLabel(raw: String, rank: Int): String {
            return when {
                rank >= 2160 -> "4K"
                rank >= 1440 -> "2K"
                rank >= 1080 -> "1080p"
                rank >= 720 -> if (raw.contains("720")) "720p" else "HD"
                rank >= 576 -> "576p"
                rank >= 480 -> "480p"
                rank >= 360 -> "360p"
                else -> "SD"
            }
        }

        private fun inferQualityFromUrl(url: String): String {
            val lower = url.lowercase(Locale.US)
            return when {
                "2160" in lower || "4k" in lower -> "2160p"
                "1080" in lower -> "1080p"
                "720" in lower -> "720p"
                "480" in lower -> "480p"
                "360" in lower -> "360p"
                else -> "HD"
            }
        }

        private fun inferQualityFromNameOrUrl(name: String, url: String): String {
            val combined = "$name $url"
            return inferQualityFromUrl(combined)
        }

        private fun extractM3uAttr(line: String, attr: String): String? {
            val regex = Regex("""$attr="([^"]*)"""", RegexOption.IGNORE_CASE)
            return regex.find(line)?.groupValues?.getOrNull(1)?.trim()
        }

        private fun inferCountryCodeFromName(name: String, group: String): String {
            val text = "$name $group".lowercase(Locale.US)
            return when {
                "india" in text || "hindi" in text || "bharat" in text || "aaj tak" in text -> "IN"
                "usa" in text || "united states" in text -> "US"
                "uk" in text || "bbc" in text -> "GB"
                "pakistan" in text -> "PK"
                "bangladesh" in text -> "BD"
                "canada" in text -> "CA"
                "australia" in text -> "AU"
                else -> "INT"
            }
        }

        fun fallbackCountryName(code: String): String {
            if (code == "INT" || code.length != 2) return "International"
            return runCatching {
                Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }
            }.getOrDefault(code)
        }

        fun countryCodeToFlag(code: String): String {
            val clean = code.uppercase(Locale.US)
            if (clean.length != 2 || clean.any { it !in 'A'..'Z' }) return "\uD83C\uDF0D"
            val first = Character.codePointAt(clean, 0) - 'A'.code + 0x1F1E6
            val second = Character.codePointAt(clean, 1) - 'A'.code + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }
    }
}
