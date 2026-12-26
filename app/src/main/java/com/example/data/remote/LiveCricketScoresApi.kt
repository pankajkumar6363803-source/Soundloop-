package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class LiveCricketScoreItem(
    val id: String,
    val title: String,
    val description: String,
    val isLive: Boolean
)

class LiveCricketScoresApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .dns(FastCachedDns)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
) {
    suspend fun fetchLiveScores(): List<LiveCricketScoreItem> = withContext(Dispatchers.IO) {
        val raw = runCatching {
            val req = Request.Builder()
                .url("https://static.cricinfo.com/rss/livescores.xml")
                .header("User-Agent", "SoundLoop-Cricket/1.0 (Android)")
                .header("Accept", "application/rss+xml, application/xml, text/xml")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                res.body?.string()
            }
        }.getOrNull() ?: return@withContext emptyList()

        parseRssScores(raw)
    }

    companion object {
        fun parseRssScores(xml: String): List<LiveCricketScoreItem> {
            val itemRegex = Regex("""<item>(.*?)</item>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val titleRegex = Regex("""<title>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val descRegex = Regex("""<description>(.*?)</description>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val guidRegex = Regex("""<guid[^>]*>(.*?)</guid>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

            val results = mutableListOf<LiveCricketScoreItem>()
            for ((index, match) in itemRegex.findAll(xml).withIndex()) {
                val block = match.groupValues[1]
                val title = cleanXmlText(titleRegex.find(block)?.groupValues?.getOrNull(1).orEmpty())
                if (title.isBlank()) continue
                val desc = cleanXmlText(descRegex.find(block)?.groupValues?.getOrNull(1).orEmpty())
                val id = cleanXmlText(guidRegex.find(block)?.groupValues?.getOrNull(1).orEmpty())
                    .ifBlank { "match_$index" }
                val live = title.contains("*") ||
                    title.contains("/") ||
                    desc.contains("live", ignoreCase = true) ||
                    desc.contains("trail", ignoreCase = true) ||
                    desc.contains("lead", ignoreCase = true) ||
                    desc.contains("need", ignoreCase = true)
                results.add(
                    LiveCricketScoreItem(
                        id = id,
                        title = title,
                        description = desc.ifBlank { "Tap refresh for latest update" },
                        isLive = live
                    )
                )
                if (results.size >= 20) break
            }
            return results
        }

        private fun cleanXmlText(raw: String): String = raw
            .replace("<![CDATA[", "")
            .replace("]]>", "")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .trim()
    }
}
