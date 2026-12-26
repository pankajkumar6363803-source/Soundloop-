package com.example.data.remote

import okhttp3.Dns
import okhttp3.EventListener
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Lightweight system DNS TTL cache with async background refresh.
 * Delegates directly to Android's native system resolver.
 */
object FastCachedDns : Dns {
    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long
    )

    private const val TTL_MS = 5 * 60 * 1000L
    private const val STALE_REFRESH_THRESHOLD_MS = 60 * 1000L

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val inFlightRefreshes = ConcurrentHashMap.newKeySet<String>()
    private val warmExecutor = Executors.newFixedThreadPool(3) { runnable ->
        Thread(runnable, "FastDnsWarm").apply { isDaemon = true }
    }

    val eventListenerFactory: EventListener.Factory = EventListener.Factory {
        EventListener.NONE
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val cleanHost = hostname.trim()
        if (cleanHost.isBlank()) return Dns.SYSTEM.lookup(hostname)

        val now = System.currentTimeMillis()
        val cached = cache[cleanHost]
        if (cached != null && cached.addresses.isNotEmpty() && now < cached.expiresAtMs) {
            if (cached.expiresAtMs - now < STALE_REFRESH_THRESHOLD_MS) {
                triggerAsyncRefresh(cleanHost)
            }
            return cached.addresses
        }

        val entry = resolveFresh(cleanHost, now)
        if (entry != null && entry.addresses.isNotEmpty()) {
            return entry.addresses
        }
        if (cached != null && cached.addresses.isNotEmpty()) {
            return cached.addresses
        }
        return Dns.SYSTEM.lookup(cleanHost)
    }

    fun warmUpCommonHosts() {
        val hosts = listOf(
            "www.jiosaavn.com",
            "aac.saavncdn.com",
            "c.saavncdn.com",
            "saavn.sumit.co",
            "saavn.dev",
            "youtubei.googleapis.com",
            "www.youtube-nocookie.com",
            "www.youtube.com",
            "music.youtube.com",
            "i.ytimg.com",
            "api.dailymotion.com",
            "www.dailymotion.com",
            "api.deezer.com",
            "itunes.apple.com",
            "api.audius.co",
            "api.jamendo.com",
            "de1.api.radio-browser.info",
            "lrclib.net"
        )
        hosts.forEach { host ->
            if (cache.containsKey(host)) return@forEach
            runCatching {
                warmExecutor.execute {
                    runCatching { resolveFresh(host, System.currentTimeMillis()) }
                }
            }
        }
    }

    private fun triggerAsyncRefresh(hostname: String) {
        if (!inFlightRefreshes.add(hostname)) return
        runCatching {
            warmExecutor.execute {
                try {
                    resolveFresh(hostname, System.currentTimeMillis())
                } catch (_: Exception) {
                } finally {
                    inFlightRefreshes.remove(hostname)
                }
            }
        }.onFailure {
            inFlightRefreshes.remove(hostname)
        }
    }

    private fun resolveFresh(hostname: String, now: Long): CacheEntry? {
        val resolved = runCatching { Dns.SYSTEM.lookup(hostname) }.getOrNull().orEmpty()
        if (resolved.isEmpty()) return null
        val entry = CacheEntry(addresses = resolved, expiresAtMs = now + TTL_MS)
        cache[hostname] = entry
        return entry
    }
}
