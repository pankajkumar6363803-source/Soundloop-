package com.example

import com.example.data.remote.LiveTvApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LiveTvApiTest {

    @Test
    fun parseIptvOrgJson_filtersNsfwAndClosed_prioritizesIndiaAndHd() {
        val channels = """
            [
              {"id":"ch_us","name":"US News","country":"US","categories":["news"],"is_nsfw":false,"closed":null,"logo":"https://example.com/us.png"},
              {"id":"ch_in","name":"DD National","country":"IN","categories":["general"],"is_nsfw":false,"closed":null,"logo":"https://example.com/in.png"},
              {"id":"ch_nsfw","name":"Adult","country":"US","categories":["xxx"],"is_nsfw":true,"closed":null},
              {"id":"ch_closed","name":"Old TV","country":"GB","categories":["news"],"is_nsfw":false,"closed":"2023-01-01"}
            ]
        """.trimIndent()
        val streams = """
            [
              {"channel":"ch_us","url":"https://stream.example.com/us_720.m3u8","quality":"720p"},
              {"channel":"ch_in","url":"http://stream.example.com/in_480.m3u8","quality":"480p"},
              {"channel":"ch_in","url":"https://stream.example.com/in_1080.m3u8","quality":"1080p"},
              {"channel":"ch_nsfw","url":"https://stream.example.com/nsfw.m3u8","quality":"1080p"},
              {"channel":"ch_closed","url":"https://stream.example.com/old.m3u8","quality":"720p"}
            ]
        """.trimIndent()
        val countries = """
            [
              {"code":"IN","name":"India","flag":"🇮🇳"},
              {"code":"US","name":"United States","flag":"🇺🇸"}
            ]
        """.trimIndent()
        val categories = """
            [
              {"id":"news","name":"News"},
              {"id":"general","name":"General"}
            ]
        """.trimIndent()

        val result = LiveTvApi.parseIptvOrgJson(channels, streams, countries, categories)
        assertEquals(2, result.channels.size)
        assertEquals("ch_in", result.channels.first().id)
        assertEquals("1080p", result.channels.first().primaryQualityLabel)
        assertTrue(result.channels.first().isHd)
        assertEquals(2, result.channels.first().streams.size)
        assertEquals("IN", result.countries.first().code)
    }

    @Test
    fun parseM3uPlaylist_andFilterChannels_workCorrectly() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="aaj" tvg-logo="https://example.com/a.png" group-title="News" tvg-country="IN",Aaj Tak (1080p)
            https://live.example.com/aajtak/1080.m3u8
            #EXTINF:-1 tvg-id="bbc" group-title="News" tvg-country="GB",BBC World (720p)
            https://live.example.com/bbc/720.m3u8
        """.trimIndent()

        val catalog = LiveTvApi.parseM3uPlaylist(m3u, "Test M3U")
        assertEquals(2, catalog.channels.size)

        val onlyIndia = LiveTvApi.filterChannels(
            channels = catalog.channels,
            query = "",
            countryCode = "IN",
            category = null,
            hdOnly = true
        )
        assertEquals(1, onlyIndia.size)
        assertEquals("Aaj Tak", onlyIndia.first().name)

        val searchBbc = LiveTvApi.filterChannels(
            channels = catalog.channels,
            query = "bbc",
            countryCode = null,
            category = "News",
            hdOnly = false
        )
        assertEquals(1, searchBbc.size)
        assertEquals("GB", searchBbc.first().countryCode)
    }

    @Test
    fun mergeCatalogs_combinesIndiaAndSportsMirrors_deduplicates() {
        val m3uIndia = """
            #EXTM3U
            #EXTINF:-1 tvg-id="star" group-title="Sports",Star Sports 1 HD (1080p)
            https://cdn1.example.com/star1/1080.m3u8
            #EXTINF:-1 tvg-id="ndtv" group-title="News",NDTV India (720p)
            https://cdn1.example.com/ndtv/720.m3u8
        """.trimIndent()
        val m3uSports = """
            #EXTM3U
            #EXTINF:-1 tvg-id="star" group-title="Sports",Star Sports 1 HD (1080p)
            https://cdn2.example.com/star1/1080.m3u8
            #EXTINF:-1 tvg-id="sony" group-title="Sports",Sony Sports Ten 1 (1080p)
            https://cdn2.example.com/sony1/1080.m3u8
        """.trimIndent()

        val c1 = LiveTvApi.parseM3uPlaylist(m3uIndia, "in.m3u", defaultCountryCode = "IN")
        val c2 = LiveTvApi.parseM3uPlaylist(m3uSports, "sports.m3u", defaultCountryCode = "IN", defaultCategory = "Sports")
        val merged = LiveTvApi.mergeCatalogs(listOf(c1, c2), "Merged")

        assertEquals(3, merged.channels.size)
        val star = merged.channels.first { it.id == "star" }
        assertEquals(2, star.streams.size)
        assertTrue(merged.channels.first().categories.any { it.equals("Sports", ignoreCase = true) })
        assertEquals("IN", merged.countries.first().code)
    }

    @Test
    fun indiaCricketChannels_all27PresentAndMatchCorrectly() {
        val list = com.example.data.model.IndiaCricketChannels.ALL_27
        assertEquals(27, list.size)
        assertTrue(list.all { it.officialWebUrl.startsWith("https://") })

        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="ddsports" group-title="Sports",DD Sports HD (1080p)
            https://live.example.com/ddsports/1080.m3u8
            #EXTINF:-1 tvg-id="ss1h" group-title="Sports",Star Sports 1 Hindi HD (1080p)
            https://live.example.com/ss1h/1080.m3u8
        """.trimIndent()
        val parsed = LiveTvApi.parseM3uPlaylist(m3u, "test", defaultCountryCode = "IN")

        val ddSpec = list.first { it.number == 23 }
        val ss1Spec = list.first { it.number == 1 }
        val ss1HindiSpec = list.first { it.number == 2 }

        assertEquals("ddsports", com.example.data.model.IndiaCricketChannels.matchLiveChannel(ddSpec, parsed.channels)?.id)
        assertEquals("ss1h", com.example.data.model.IndiaCricketChannels.matchLiveChannel(ss1HindiSpec, parsed.channels)?.id)
        assertEquals(null, com.example.data.model.IndiaCricketChannels.matchLiveChannel(ss1Spec, parsed.channels))
    }

    @Test
    fun parseRssScores_extractsMatchesAndLiveFlag() {
        val xml = """
            <rss><channel>
              <item>
                <title>India 245/3 * v Australia 242/10</title>
                <description>India lead by 3 runs</description>
                <guid>m1</guid>
              </item>
              <item>
                <title>England v Pakistan</title>
                <description>Match starts tomorrow</description>
                <guid>m2</guid>
              </item>
            </channel></rss>
        """.trimIndent()
        val parsed = com.example.data.remote.LiveCricketScoresApi.parseRssScores(xml)
        assertEquals(2, parsed.size)
        assertTrue(parsed[0].isLive)
        assertEquals("m1", parsed[0].id)
        assertEquals("England v Pakistan", parsed[1].title)
    }
}
