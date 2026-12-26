package com.example

import com.example.data.model.AudioOutputPrecision
import com.example.data.remote.SpotifyPlaylistApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class SpotifyPlaylistApiTest {

    @Test
    fun extractSpotifyPlaylistId_parsesAllValidFormatsAndRejectsInvalid() {
        assertEquals(
            "37i9dQZEVXbLZ52XmnySJg",
            SpotifyPlaylistApi.extractSpotifyPlaylistId("https://open.spotify.com/playlist/37i9dQZEVXbLZ52XmnySJg?si=abc123")
        )
        assertEquals(
            "37i9dQZF1DX0XUfTFmNBRM",
            SpotifyPlaylistApi.extractSpotifyPlaylistId("https://open.spotify.com/intl-hi/playlist/37i9dQZF1DX0XUfTFmNBRM")
        )
        assertEquals(
            "37i9dQZEVXbMDoHDwVN2tF",
            SpotifyPlaylistApi.extractSpotifyPlaylistId("spotify:playlist:37i9dQZEVXbMDoHDwVN2tF")
        )
        assertEquals(
            "37i9dQZF1DXcBWIGoYBM5M",
            SpotifyPlaylistApi.extractSpotifyPlaylistId("  37i9dQZF1DXcBWIGoYBM5M  ")
        )
        assertNull(SpotifyPlaylistApi.extractSpotifyPlaylistId("https://example.com/not-spotify"))
        assertNull(SpotifyPlaylistApi.extractSpotifyPlaylistId(""))
    }

    @Test
    fun parseEmbedNextData_extractsPlaylistTitleCoverAndTracks() {
        val sampleHtml = """
            <html>
              <body>
                <script id="__NEXT_DATA__" type="application/json">
                {
                  "props": {
                    "pageProps": {
                      "state": {
                        "data": {
                          "entity": {
                            "name": "Top 50 - India",
                            "coverArt": {
                              "sources": [
                                { "url": "https://i.scdn.co/image/small", "width": 300 },
                                { "url": "https://i.scdn.co/image/large", "width": 640 }
                              ]
                            },
                            "trackList": [
                              {
                                "title": "Kesariya",
                                "subtitle": "Arijit Singh, Pritam",
                                "duration": 268000
                              },
                              {
                                "title": "Tum Hi Ho",
                                "subtitle": "Mithoon\u00A0Arijit Singh",
                                "duration": 262000
                              }
                            ]
                          }
                        }
                      }
                    }
                  }
                }
                </script>
              </body>
            </html>
        """.trimIndent()

        val (title, coverUrl, seeds) = SpotifyPlaylistApi.parseEmbedNextData(sampleHtml)
        assertEquals("Top 50 - India", title)
        assertEquals("https://i.scdn.co/image/large", coverUrl)
        assertEquals(2, seeds.size)
        assertEquals("Kesariya", seeds[0].title)
        assertEquals("Arijit Singh, Pritam", seeds[0].artist)
        assertEquals(268_000L, seeds[0].durationMs)
        assertEquals("Tum Hi Ho", seeds[1].title)
        assertEquals("Mithoon Arijit Singh", seeds[1].artist)
    }

    @Test
    fun curatedSpotifyPlaylists_hasUniqueValidPlaylistsAndLanguagePrefs() {
        val playlists = SpotifyPlaylistApi.CURATED_SPOTIFY_PLAYLISTS
        assertTrue(playlists.size >= 10)
        assertEquals(playlists.size, playlists.map { it.id }.distinct().size)
        playlists.forEach { item ->
            assertTrue(item.title.isNotBlank())
            assertTrue(item.spotifyPlaylistId.length >= 16)
            assertTrue(item.fallbackSearchQuery.isNotBlank())
        }
        assertTrue("No Preference" in SpotifyPlaylistApi.LANGUAGE_PREFERENCES)
        assertTrue("Hindi" in SpotifyPlaylistApi.LANGUAGE_PREFERENCES)
    }

    @Test
    fun audioOutputPrecision_covers16Bit24BitAnd32BitFloat() {
        assertEquals(16, AudioOutputPrecision.PCM_16.bitDepth)
        assertEquals(24, AudioOutputPrecision.PCM_24.bitDepth)
        assertEquals(32, AudioOutputPrecision.FLOAT_32.bitDepth)
        assertEquals("24-bit", AudioOutputPrecision.PCM_24.shortBadge)
        assertEquals("32-bit float", AudioOutputPrecision.FLOAT_32.shortBadge)
    }
}
