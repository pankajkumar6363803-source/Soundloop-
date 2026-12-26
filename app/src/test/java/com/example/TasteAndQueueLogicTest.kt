package com.example

import com.example.data.model.Track
import com.example.player.NextSongRotator
import com.example.player.TasteFeedMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class TasteAndQueueLogicTest {

    private fun track(id: String, title: String, artist: String, genre: String, bpm: Int = 100) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        genre = genre,
        durationMs = 210_000L,
        streamUrl = "https://example.com/$id.mp3",
        bpm = bpm
    )

    @Test
    fun personalizeByTaste_floatsMatchingGenreAndArtistToTopWithoutDroppingTracks() {
        val pop = track("1", "Pop Hit", "Star A", "Pop", 120)
        val rock = track("2", "Rock Song", "Band B", "Rock", 130)
        val punjabi1 = track("3", "Punjabi Anthem", "Diljit Dosanjh", "Punjabi", 104)
        val punjabi2 = track("4", "Punjabi Beat", "Karan Aujla", "Punjabi", 100)

        val recent = listOf(track("r1", "Lover", "Diljit Dosanjh", "Punjabi", 102))
        val personalized = TasteFeedMatcher.personalizeByTaste(
            tracks = listOf(pop, rock, punjabi2, punjabi1),
            recentTracks = recent,
            favoriteTracks = emptyList()
        )

        assertEquals(4, personalized.size)
        assertEquals("3", personalized[0].id)
        assertEquals("4", personalized[1].id)
    }

    @Test
    fun nextSongRotator_picksDifferentNextSongEveryTimeSameSongReplays() {
        val rotator = NextSongRotator(random = Random(42))
        val a = track("a", "Song A", "Artist 1", "Bollywood")
        val b = track("b", "Song B", "Artist 1", "Bollywood")
        val c = track("c", "Song C", "Artist 1", "Bollywood")
        val d = track("d", "Song D", "Artist 2", "Bollywood")
        val pool = listOf(a, b, c, d)

        val firstNext = rotator.buildVariedQueue(a, pool)[1].id
        val secondNext = rotator.buildVariedQueue(a, pool)[1].id
        val thirdNext = rotator.buildVariedQueue(a, pool)[1].id

        // All 3 plays after A must pick 3 distinct next songs
        assertEquals(3, setOf(firstNext, secondNext, thirdNext).size)

        // 4th play wraps around — must still NOT repeat the immediately previous (3rd) next song
        val fourthNext = rotator.buildVariedQueue(a, pool)[1].id
        assertNotEquals(thirdNext, fourthNext)
    }

    @Test
    fun nextSongRotator_avoidsRepeatingRecordedManualTransition() {
        val rotator = NextSongRotator(random = Random(7))
        val a = track("a", "Song A", "Artist 1", "Bollywood")
        val b = track("b", "Song B", "Artist 1", "Bollywood")
        val c = track("c", "Song C", "Artist 1", "Bollywood")

        rotator.recordTransition("a", "b")
        val nextAfterReplay = rotator.buildVariedQueue(a, listOf(a, b, c))[1].id
        assertEquals("c", nextAfterReplay)
    }
}
