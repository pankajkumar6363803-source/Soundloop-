package com.example.ui.components.youtube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.remote.WorldVideoItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class YouTubeComment(
    val id: String,
    val author: String,
    val text: String,
    val timestampMs: Long,
    val likes: Int = 0,
    val isLikedByMe: Boolean = false,
    val isUserPost: Boolean = false
)

enum class YouTubeNavTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    SUBS("Official"),
    YOU("You")
}

@Stable
class YouTubeUserStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("soundloop_youtube_store", Context.MODE_PRIVATE)

    val likedVideoIds = mutableStateListOf<String>()
    val dislikedVideoIds = mutableStateListOf<String>()
    val watchLaterVideos = mutableStateListOf<WorldVideoItem>()
    val watchHistory = mutableStateListOf<WorldVideoItem>()
    val subscribedChannels = mutableStateListOf<String>()
    val notInterestedIds = mutableStateListOf<String>()
    val searchHistory = mutableStateListOf<String>()
    val commentsByVideoId = mutableStateMapOf<String, List<YouTubeComment>>()

    var hasUnreadNotifications by mutableStateOf(prefs.getBoolean(KEY_UNREAD_NOTIF, true))
        private set

    init {
        load()
    }

    fun videoKey(item: WorldVideoItem): String = "${item.source}:${item.videoId}"

    fun isLiked(item: WorldVideoItem): Boolean = likedVideoIds.contains(videoKey(item))
    fun isDisliked(item: WorldVideoItem): Boolean = dislikedVideoIds.contains(videoKey(item))
    fun isWatchLater(item: WorldVideoItem): Boolean = watchLaterVideos.any { videoKey(it) == videoKey(item) }
    fun isSubscribed(channel: String): Boolean =
        subscribedChannels.any { it.equals(channel.trim(), ignoreCase = true) }

    fun toggleLike(item: WorldVideoItem) {
        val k = videoKey(item)
        if (likedVideoIds.contains(k)) {
            likedVideoIds.remove(k)
        } else {
            likedVideoIds.add(0, k)
            dislikedVideoIds.remove(k)
            saveVideoSnapshot(item)
        }
        persistIds(KEY_LIKED, likedVideoIds)
        persistIds(KEY_DISLIKED, dislikedVideoIds)
    }

    fun toggleDislike(item: WorldVideoItem) {
        val k = videoKey(item)
        if (dislikedVideoIds.contains(k)) {
            dislikedVideoIds.remove(k)
        } else {
            dislikedVideoIds.add(0, k)
            likedVideoIds.remove(k)
        }
        persistIds(KEY_LIKED, likedVideoIds)
        persistIds(KEY_DISLIKED, dislikedVideoIds)
    }

    fun toggleWatchLater(item: WorldVideoItem): Boolean {
        val k = videoKey(item)
        val existingIdx = watchLaterVideos.indexOfFirst { videoKey(it) == k }
        val added = if (existingIdx >= 0) {
            watchLaterVideos.removeAt(existingIdx)
            false
        } else {
            watchLaterVideos.add(0, item)
            true
        }
        persistVideos(KEY_WATCH_LATER, watchLaterVideos)
        return added
    }

    fun recordHistory(item: WorldVideoItem) {
        val k = videoKey(item)
        watchHistory.removeAll { videoKey(it) == k }
        watchHistory.add(0, item)
        while (watchHistory.size > 60) {
            watchHistory.removeAt(watchHistory.lastIndex)
        }
        persistVideos(KEY_HISTORY, watchHistory)
    }

    fun clearHistory() {
        watchHistory.clear()
        persistVideos(KEY_HISTORY, watchHistory)
    }

    fun toggleSubscribe(channel: String): Boolean {
        val clean = channel.trim()
        if (clean.isEmpty()) return false
        val idx = subscribedChannels.indexOfFirst { it.equals(clean, ignoreCase = true) }
        val nowSubbed = if (idx >= 0) {
            subscribedChannels.removeAt(idx)
            false
        } else {
            subscribedChannels.add(0, clean)
            true
        }
        persistIds(KEY_SUBS, subscribedChannels)
        return nowSubbed
    }

    fun markNotInterested(item: WorldVideoItem) {
        val k = videoKey(item)
        if (!notInterestedIds.contains(k)) {
            notInterestedIds.add(0, k)
            persistIds(KEY_NOT_INTERESTED, notInterestedIds)
        }
    }

    fun addSearchQuery(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        searchHistory.removeAll { it.equals(q, ignoreCase = true) }
        searchHistory.add(0, q)
        while (searchHistory.size > 15) {
            searchHistory.removeAt(searchHistory.lastIndex)
        }
        persistIds(KEY_SEARCH_HISTORY, searchHistory)
    }

    fun removeSearchQuery(query: String) {
        searchHistory.removeAll { it.equals(query, ignoreCase = true) }
        persistIds(KEY_SEARCH_HISTORY, searchHistory)
    }

    fun clearSearchHistory() {
        searchHistory.clear()
        persistIds(KEY_SEARCH_HISTORY, searchHistory)
    }

    fun markNotificationsRead() {
        hasUnreadNotifications = false
        prefs.edit().putBoolean(KEY_UNREAD_NOTIF, false).apply()
    }

    fun getComments(item: WorldVideoItem): List<YouTubeComment> {
        val k = videoKey(item)
        return commentsByVideoId[k] ?: emptyList()
    }

    fun addComment(item: WorldVideoItem, text: String, author: String = "You") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val k = videoKey(item)
        val current = commentsByVideoId[k].orEmpty().toMutableList()
        current.add(
            0,
            YouTubeComment(
                id = UUID.randomUUID().toString(),
                author = author,
                text = clean,
                timestampMs = System.currentTimeMillis(),
                likes = 0,
                isLikedByMe = false,
                isUserPost = true
            )
        )
        commentsByVideoId[k] = current
        persistComments()
    }

    fun deleteComment(item: WorldVideoItem, commentId: String) {
        val k = videoKey(item)
        val current = commentsByVideoId[k].orEmpty().filterNot { it.id == commentId }
        commentsByVideoId[k] = current
        persistComments()
    }

    fun toggleCommentLike(item: WorldVideoItem, commentId: String) {
        val k = videoKey(item)
        val updated = commentsByVideoId[k].orEmpty().map { c ->
            if (c.id == commentId) {
                val nowLiked = !c.isLikedByMe
                c.copy(
                    isLikedByMe = nowLiked,
                    likes = (c.likes + if (nowLiked) 1 else -1).coerceAtLeast(0)
                )
            } else c
        }
        commentsByVideoId[k] = updated
        persistComments()
    }

    fun likedVideosFrom(pool: List<WorldVideoItem>): List<WorldVideoItem> {
        val byKey = (watchHistory + watchLaterVideos + pool).associateBy { videoKey(it) }
        return likedVideoIds.mapNotNull { byKey[it] }
    }

    private fun saveVideoSnapshot(item: WorldVideoItem) {
        // Keep liked videos available even after feed refreshes by recording in history snapshot if absent
        if (watchHistory.none { videoKey(it) == videoKey(item) }) {
            recordHistory(item)
        }
    }

    private fun load() {
        likedVideoIds.clear()
        likedVideoIds.addAll(readStringList(KEY_LIKED))
        dislikedVideoIds.clear()
        dislikedVideoIds.addAll(readStringList(KEY_DISLIKED))
        subscribedChannels.clear()
        subscribedChannels.addAll(readStringList(KEY_SUBS))
        notInterestedIds.clear()
        notInterestedIds.addAll(readStringList(KEY_NOT_INTERESTED))
        searchHistory.clear()
        searchHistory.addAll(readStringList(KEY_SEARCH_HISTORY))
        watchLaterVideos.clear()
        watchLaterVideos.addAll(readVideoList(KEY_WATCH_LATER))
        watchHistory.clear()
        watchHistory.addAll(readVideoList(KEY_HISTORY))
        readComments()
    }

    private fun readStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistIds(key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun persistVideos(key: String, list: List<WorldVideoItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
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
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun readVideoList(key: String): List<WorldVideoItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val videoId = o.optString("videoId")
                    if (videoId.isBlank()) continue
                    add(
                        WorldVideoItem(
                            id = o.optString("id", videoId),
                            videoId = videoId,
                            source = o.optString("source", "YouTube"),
                            title = o.optString("title"),
                            artistOrChannel = o.optString("artistOrChannel"),
                            category = o.optString("category", "All"),
                            durationText = o.optString("durationText"),
                            durationSec = o.optLong("durationSec", 0L),
                            viewsText = o.optString("viewsText"),
                            viewCount = o.optLong("viewCount", 0L),
                            resolutionLabel = o.optString("resolutionLabel", "HD 720p"),
                            thumbnailUrl = o.optString("thumbnailUrl"),
                            isLive = o.optBoolean("isLive", false),
                            isVerifiedChannel = o.optBoolean("isVerifiedChannel", false),
                            uploadAgeDays = o.optLong("uploadAgeDays", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistComments() {
        val root = JSONObject()
        commentsByVideoId.forEach { (videoKey, list) ->
            val arr = JSONArray()
            list.forEach { c ->
                arr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("author", c.author)
                        put("text", c.text)
                        put("timestampMs", c.timestampMs)
                        put("likes", c.likes)
                        put("isLikedByMe", c.isLikedByMe)
                        put("isUserPost", c.isUserPost)
                    }
                )
            }
            root.put(videoKey, arr)
        }
        prefs.edit().putString(KEY_COMMENTS, root.toString()).apply()
    }

    private fun readComments() {
        val raw = prefs.getString(KEY_COMMENTS, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = root.optJSONArray(k) ?: continue
                val parsed = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            YouTubeComment(
                                id = o.optString("id", UUID.randomUUID().toString()),
                                author = o.optString("author", "You"),
                                text = o.optString("text"),
                                timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                                likes = o.optInt("likes", 0),
                                isLikedByMe = o.optBoolean("isLikedByMe", false),
                                isUserPost = o.optBoolean("isUserPost", false)
                            )
                        )
                    }
                }
                if (parsed.isNotEmpty()) {
                    commentsByVideoId[k] = parsed
                }
            }
        }
    }

    companion object {
        private const val KEY_LIKED = "liked_ids"
        private const val KEY_DISLIKED = "disliked_ids"
        private const val KEY_WATCH_LATER = "watch_later"
        private const val KEY_HISTORY = "watch_history"
        private const val KEY_SUBS = "subscribed_channels"
        private const val KEY_NOT_INTERESTED = "not_interested_ids"
        private const val KEY_SEARCH_HISTORY = "search_history"
        private const val KEY_COMMENTS = "comments_json"
        private const val KEY_UNREAD_NOTIF = "unread_notif"
    }
}

internal fun formatUploadAge(days: Long): String = when {
    days <= 0L -> "Today"
    days == 1L -> "1 day ago"
    days < 7L -> "$days days ago"
    days < 30L -> "${days / 7} weeks ago"
    days < 365L -> "${days / 30} months ago"
    else -> {
        val yrs = days / 365
        if (yrs == 1L) "1 year ago" else "$yrs years ago"
    }
}

internal fun formatRelativeTimestamp(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        diffSec < 604800L -> "${diffSec / 86400L}d ago"
        else -> "${diffSec / 604800L}w ago"
    }
}
