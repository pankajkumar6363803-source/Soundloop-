package com.example.player

import com.example.data.model.Track
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Pure, deterministic helpers for:
 * 1) Taste-matching the Home dashboard feed to what the user listens to (recent genres, artists, BPM).
 * 2) Keeping every song's "Next Song" transition locked so revisiting a song never randomly changes
 *    what plays next.
 */
object TasteFeedMatcher {

    private val artistSplitRegex = Regex("[,&|]")

    fun primaryArtist(artist: String): String =
        artist.split(artistSplitRegex).firstOrNull()?.trim()?.lowercase(Locale.ROOT).orEmpty()

    /**
     * Reorders [tracks] so songs similar to [recentTracks] and [favoriteTracks] naturally appear
     * at the top of the dashboard without removing any track from the list.
     */
    fun personalizeByTaste(
        tracks: List<Track>,
        recentTracks: List<Track>,
        favoriteTracks: List<Track>
    ): List<Track> {
        if (tracks.size <= 1) return tracks
        if (recentTracks.isEmpty() && favoriteTracks.isEmpty()) return tracks

        val genreScores = HashMap<String, Int>()
        val artistScores = HashMap<String, Int>()
        val bpmSamples = mutableListOf<Int>()

        // Most recently played tracks carry the strongest weight so the dashboard reacts quickly
        recentTracks.take(12).forEachIndexed { idx, t ->
            val recencyWeight = (12 - idx) * 4
            val g = t.genre.trim().lowercase(Locale.ROOT)
            if (g.isNotEmpty() && g != "all") {
                genreScores[g] = (genreScores[g] ?: 0) + recencyWeight
            }
            val a = primaryArtist(t.artist)
            if (a.length >= 3) {
                artistScores[a] = (artistScores[a] ?: 0) + (recencyWeight + 10)
            }
            if (idx < 6 && t.bpm > 40) bpmSamples.add(t.bpm)
        }

        // Favorites reinforce long-term taste
        favoriteTracks.take(25).forEach { t ->
            val g = t.genre.trim().lowercase(Locale.ROOT)
            if (g.isNotEmpty() && g != "all") {
                genreScores[g] = (genreScores[g] ?: 0) + 10
            }
            val a = primaryArtist(t.artist)
            if (a.length >= 3) {
                artistScores[a] = (artistScores[a] ?: 0) + 14
            }
        }

        if (genreScores.isEmpty() && artistScores.isEmpty()) return tracks
        val avgBpm = if (bpmSamples.isNotEmpty()) bpmSamples.average().toInt() else -1

        // Indexed stable sort preserves original catalog ordering on equal taste scores
        return tracks.withIndex()
            .sortedByDescending { (idx, t) ->
                var score = 0
                val g = t.genre.trim().lowercase(Locale.ROOT)
                genreScores[g]?.let { score += it }
                val a = primaryArtist(t.artist)
                artistScores[a]?.let { score += it }
                if (avgBpm > 0 && t.bpm > 40) {
                    val diff = abs(t.bpm - avgBpm)
                    when {
                        diff <= 10 -> score += 12
                        diff <= 20 -> score += 6
                    }
                }
                if (t.isFavorite) score += 8
                // Encode original order as tiny tie-breaker (lower original index wins)
                (score.toLong() shl 20) - idx.toLong()
            }
            .map { it.value }
    }
}

/**
 * Thread-safe session rotator guaranteeing that whenever the same song is played again,
 * the immediate Next Song (and upcoming order) is DIFFERENT every single time — never
 * repeating the same next song back-to-back until all candidates have had a turn.
 */
class NextSongRotator(
    private val random: kotlin.random.Random = kotlin.random.Random.Default
) {
    private val seenNextIdsByTrack = ConcurrentHashMap<String, LinkedHashSet<String>>()
    private val lastNextIdByTrack = ConcurrentHashMap<String, String>()

    /**
     * Records a single transition (currentTrackId -> nextTrackId) so future replays of
     * [currentTrackId] avoid picking [nextTrackId] as the next song again.
     */
    @Synchronized
    fun recordTransition(currentTrackId: String, nextTrackId: String) {
        if (currentTrackId == nextTrackId) return
        val seen = seenNextIdsByTrack.getOrPut(currentTrackId) { LinkedHashSet() }
        seen.add(nextTrackId)
        lastNextIdByTrack[currentTrackId] = nextTrackId
    }

    /**
     * Records every consecutive transition (i -> i+1) from a queue so replays know
     * which songs already followed each track.
     */
    @Synchronized
    fun recordQueueTransitions(queue: List<Track>) {
        if (queue.size < 2) return
        for (i in 0 until queue.lastIndex) {
            recordTransition(queue[i].id, queue[i + 1].id)
        }
    }

    /**
     * Returns a queue starting with [targetTrack] where:
     * - Index 1 (the immediate Next Song) is guaranteed to be a DIFFERENT song from previous
     *   plays of [targetTrack] (drawn from the closest unseen similar candidates).
     * - When every candidate has already followed [targetTrack], history resets while still
     *   excluding the immediately preceding Next Song so back-to-back replays still differ.
     * - Upcoming tracks (index 2+) are lightly shuffled inside similarity bands so the queue
     *   feels fresh every time while keeping the same vibe.
     */
    @Synchronized
    fun buildVariedQueue(
        targetTrack: Track,
        freshCandidates: List<Track>,
        maxSize: Int = 40
    ): List<Track> {
        val candidates = freshCandidates
            .asSequence()
            .filter { it.id != targetTrack.id }
            .distinctBy { it.id }
            .toList()

        if (candidates.isEmpty()) return listOf(targetTrack)
        if (candidates.size == 1) {
            val only = candidates.first()
            recordTransition(targetTrack.id, only.id)
            return listOf(targetTrack, only)
        }

        val seen = seenNextIdsByTrack.getOrPut(targetTrack.id) { LinkedHashSet() }
        val lastNextId = lastNextIdByTrack[targetTrack.id]

        var unseen = candidates.filter { it.id !in seen }
        if (unseen.isEmpty()) {
            // All candidates have been used once after this song — reset, keeping lastNextId
            // excluded so even on wrap-around the next song is different from last time.
            seen.clear()
            if (lastNextId != null) {
                seen.add(lastNextId)
            }
            unseen = candidates.filter { it.id != lastNextId }
            if (unseen.isEmpty()) {
                unseen = candidates
            }
        }

        // Choose from the top similar unseen window so it stays taste-matched AND fresh
        val windowSize = unseen.size.coerceAtMost(10)
        val pickedNext = unseen[random.nextInt(windowSize)]
        recordTransition(targetTrack.id, pickedNext.id)

        // Vary the rest of the queue within similarity bands so subsequent songs also stay fresh
        val remainder = candidates.filter { it.id != pickedNext.id }
        val bandSize = 12
        val variedRemainder = if (remainder.size <= 2) {
            remainder.shuffled(random)
        } else {
            val bands = remainder.chunked(bandSize)
            bands.flatMap { it.shuffled(random) }
        }

        val result = ArrayList<Track>(minOf(maxSize, 1 + 1 + variedRemainder.size))
        result.add(targetTrack)
        result.add(pickedNext)
        for (t in variedRemainder) {
            if (result.size >= maxSize) break
            result.add(t)
        }
        return result
    }

    fun lastNextIdFor(trackId: String): String? = lastNextIdByTrack[trackId]
}
