package com.example

import com.example.data.model.Track
import com.example.data.remote.WorldVideoItem
import com.example.data.remote.WorldVideosApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class WorldVideosApiTest {

    @Test
    fun parseInnerTubeSearchJson_skipsShortsAndParsesFullVideos() {
        val sampleJson = """
            {
              "contents": {
                "twoColumnSearchResultsRenderer": {
                  "primaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "itemSectionRenderer": {
                            "contents": [
                              {
                                "videoRenderer": {
                                  "videoId": "abcdefghijk",
                                  "title": { "runs": [ { "text": "Short Clip" } ] },
                                  "ownerText": { "runs": [ { "text": "Shorts Channel" } ] },
                                  "lengthText": { "simpleText": "0:28" },
                                  "shortViewCountText": { "simpleText": "10K views" },
                                  "thumbnail": { "thumbnails": [ { "url": "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg" } ] }
                                }
                              },
                              {
                                "videoRenderer": {
                                  "videoId": "12345678901",
                                  "title": { "runs": [ { "text": "Kesariya Official Video 4K" } ] },
                                  "ownerText": { "runs": [ { "text": "Sony Music India" } ] },
                                  "lengthText": { "simpleText": "4:28" },
                                  "shortViewCountText": { "simpleText": "450M views" },
                                  "thumbnail": { "thumbnails": [ { "url": "https://i.ytimg.com/vi/12345678901/hqdefault.jpg" } ] }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val parsed = WorldVideosApi.parseInnerTubeSearchJson(sampleJson, "Bollywood HD")
        assertEquals(1, parsed.size)
        assertEquals("12345678901", parsed.first().videoId)
        assertEquals("4K UHD", parsed.first().resolutionLabel)
        assertEquals(268L, parsed.first().durationSec)
    }

    @Test
    fun scoreMusicVideoMatch_prefersOriginalOfficialVideoOverRemixOrKaraoke() {
        val track = Track(
            id = "t1",
            title = "Gehra Hua",
            artist = "Arijit Singh, Irshad Kamil",
            album = "Dhurandhar",
            genre = "Bollywood",
            durationMs = 240_000L,
            streamUrl = "https://example.com/audio.mp3"
        )
        val official = WorldVideoItem(
            id = "yt_off",
            videoId = "11111111111",
            source = "YouTube",
            title = "Gehra Hua (Official Music Video) | Arijit Singh",
            artistOrChannel = "T-Series",
            category = "Music Video",
            durationText = "4:02",
            durationSec = 242L,
            viewsText = "12M views",
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/11111111111/hqdefault.jpg"
        )
        val karaoke = WorldVideoItem(
            id = "yt_kar",
            videoId = "22222222222",
            source = "YouTube",
            title = "Gehra Hua Karaoke Instrumental Version",
            artistOrChannel = "Random Karaoke",
            category = "Music Video",
            durationText = "3:55",
            durationSec = 235L,
            viewsText = "10K views",
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/22222222222/hqdefault.jpg"
        )
        val cover = WorldVideoItem(
            id = "yt_cov",
            videoId = "33333333333",
            source = "YouTube",
            title = "Gehra Hua Slowed Reverb Cover",
            artistOrChannel = "LoFi Guy",
            category = "Music Video",
            durationText = "5:20",
            durationSec = 320L,
            viewsText = "5K views",
            resolutionLabel = "720p HD",
            thumbnailUrl = "https://i.ytimg.com/vi/33333333333/hqdefault.jpg"
        )

        val officialScore = WorldVideosApi.scoreMusicVideoMatch(track, "Arijit Singh", official)
        val karaokeScore = WorldVideosApi.scoreMusicVideoMatch(track, "Arijit Singh", karaoke)
        val coverScore = WorldVideosApi.scoreMusicVideoMatch(track, "Arijit Singh", cover)

        assertTrue(officialScore > karaokeScore + 60)
        assertTrue(officialScore > coverScore + 60)
    }

    @Test
    fun categoriesContainAllAndRealMovieTabs() {
        assertEquals("All", WorldVideosApi.CATEGORIES.first())
        assertTrue("Movies HD" in WorldVideosApi.CATEGORIES)
        assertTrue("South Movies" in WorldVideosApi.CATEGORIES)
    }

    @Test
    fun parseInnerTubeAnyJson_parsesPlaylistVideoRendererForIndiaChartsAndMovies() {
        val chartJson = """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "playlistVideoListRenderer": {
                                  "contents": [
                                    {
                                      "playlistVideoRenderer": {
                                        "videoId": "qrstuvwxyz1",
                                        "title": { "runs": [ { "text": "Aaj Ki Raat - Official Video Song" } ] },
                                        "shortBylineText": { "runs": [ { "text": "Saregama Music" } ] },
                                        "lengthText": { "simpleText": "3:48" },
                                        "thumbnail": { "thumbnails": [ { "url": "https://i.ytimg.com/vi/qrstuvwxyz1/hqdefault.jpg" } ] }
                                      }
                                    },
                                    {
                                      "playlistVideoRenderer": {
                                        "videoId": "movie123456",
                                        "title": { "runs": [ { "text": "Blockbuster Full Hindi Movie HD" } ] },
                                        "shortBylineText": { "runs": [ { "text": "Goldmines" } ] },
                                        "lengthText": { "simpleText": "2:18:40" },
                                        "thumbnail": { "thumbnails": [ { "url": "https://i.ytimg.com/vi/movie123456/hqdefault.jpg" } ] }
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val parsed = WorldVideosApi.parseInnerTubeAnyJson(chartJson, "All")
        assertEquals(2, parsed.size)
        assertEquals("Saregama Music", parsed[0].artistOrChannel)
        assertEquals(228L, parsed[0].durationSec)
        assertEquals("Goldmines", parsed[1].artistOrChannel)
        assertEquals(8320L, parsed[1].durationSec)
    }

    @Test
    fun parseViewsCount_parsesBillionsMillionsThousandsAndPlainNumbers() {
        assertEquals(1_200_000_000L, WorldVideosApi.parseViewsCount("1.2B views"))
        assertEquals(450_000_000L, WorldVideosApi.parseViewsCount("450M views"))
        assertEquals(85_000L, WorldVideosApi.parseViewsCount("85K views"))
        assertEquals(63L, WorldVideosApi.parseViewsCount("63 views"))
    }

    @Test
    fun scoreMusicVideoMatch_prefersMostViewedOriginalYouTubeOverLowViewReupload() {
        val track = Track(
            id = "t_view",
            title = "Naam Chale",
            artist = "Vikram Sarkar",
            album = "Single",
            genre = "Haryanvi",
            durationMs = 200_000L,
            streamUrl = "https://example.com/naam.mp3"
        )
        val originalMostViewed = WorldVideoItem(
            id = "yt_main",
            videoId = "main1111111",
            source = "YouTube",
            title = "Naam Chale (Official Video) | Vikram Sarkar",
            artistOrChannel = "Vikram Sarkar Official",
            category = "Haryanvi Hits",
            durationText = "3:20",
            durationSec = 200L,
            viewsText = "120M views",
            viewCount = 120_000_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/main1111111/hqdefault.jpg"
        )
        val lowViewReupload = WorldVideoItem(
            id = "dm_spam",
            videoId = "dm22222",
            source = "Dailymotion",
            title = "Naam Chale (Official Video) Vikram Sarkar New Song",
            artistOrChannel = "Vibe India",
            category = "Haryanvi Hits",
            durationText = "3:20",
            durationSec = 200L,
            viewsText = "21 views",
            viewCount = 21L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://example.com/dm.jpg"
        )

        val origScore = WorldVideosApi.scoreMusicVideoMatch(track, "Vikram Sarkar", originalMostViewed)
        val spamScore = WorldVideosApi.scoreMusicVideoMatch(track, "Vikram Sarkar", lowViewReupload)

        assertTrue(origScore > spamScore + 100)
    }

    @Test
    fun parseUploadAgeDays_parsesYearsMonthsAndWeeks() {
        assertEquals(3L * 365L, WorldVideosApi.parseUploadAgeDays("3 years ago"))
        assertEquals(6L * 30L, WorldVideosApi.parseUploadAgeDays("6 months ago"))
        assertEquals(14L, WorldVideosApi.parseUploadAgeDays("2 weeks ago"))
        assertEquals(0L, WorldVideosApi.parseUploadAgeDays(""))
    }

    @Test
    fun isStrictSameVideoCandidate_rejectsSlowedReverbAndCoverSubstitutes() {
        val original = WorldVideoItem(
            id = "yt_orig",
            videoId = "sahibaOrig01",
            source = "YouTube",
            title = "Sahiba (Official Music Video) : Aditya Rikhari | T-Series",
            artistOrChannel = "T-Series",
            category = "All",
            durationText = "3:04",
            durationSec = 184L,
            viewsText = "432M views",
            viewCount = 432_000_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/sahibaOrig01/hqdefault.jpg",
            isVerifiedChannel = true,
            uploadAgeDays = 400L
        )
        val slowedReverb = WorldVideoItem(
            id = "yt_slowed",
            videoId = "sahibaSlow02",
            source = "YouTube",
            title = "Sahiba - Aditya Rikhari (Slowed + Reverb) Lo-Fi",
            artistOrChannel = "LoFi Vibes",
            category = "All",
            durationText = "3:11",
            durationSec = 191L,
            viewsText = "1.2M views",
            viewCount = 1_200_000L,
            resolutionLabel = "720p HD",
            thumbnailUrl = "https://i.ytimg.com/vi/sahibaSlow02/hqdefault.jpg"
        )
        val coverVersion = WorldVideoItem(
            id = "yt_cover",
            videoId = "sahibaCov03",
            source = "YouTube",
            title = "Sahiba Cover Version by Acoustic Singer",
            artistOrChannel = "Random Singer",
            category = "All",
            durationText = "3:05",
            durationSec = 185L,
            viewsText = "50K views",
            viewCount = 50_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/sahibaCov03/hqdefault.jpg"
        )
        val altOfficialUpload = WorldVideoItem(
            id = "dm_orig",
            videoId = "sahibaDm04",
            source = "Dailymotion",
            title = "Sahiba Aditya Rikhari Official Video",
            artistOrChannel = "Aditya Rikhari",
            category = "All",
            durationText = "3:04",
            durationSec = 184L,
            viewsText = "800K views",
            viewCount = 800_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://example.com/sahiba.jpg"
        )

        assertFalse(WorldVideosApi.isStrictSameVideoCandidate(original, slowedReverb))
        assertFalse(WorldVideosApi.isStrictSameVideoCandidate(original, coverVersion))
        assertTrue(WorldVideosApi.isStrictSameVideoCandidate(original, altOfficialUpload))
    }

    @Test
    fun scoreMusicVideoMatch_prefersVerifiedOlderOriginalChannelOverNewUnverifiedReupload() {
        val track = Track(
            id = "t_sahiba",
            title = "Sahiba",
            artist = "Aditya Rikhari",
            album = "Single",
            genre = "Hindi",
            durationMs = 184_000L,
            streamUrl = "https://example.com/sahiba.mp3"
        )
        val earliestVerified = WorldVideoItem(
            id = "yt_ver",
            videoId = "verOrig00001",
            source = "YouTube",
            title = "Sahiba (Official Music Video) : Aditya Rikhari",
            artistOrChannel = "Aditya Rikhari",
            category = "Music Video",
            durationText = "3:04",
            durationSec = 184L,
            viewsText = "250M views",
            viewCount = 250_000_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/verOrig00001/hqdefault.jpg",
            isVerifiedChannel = true,
            uploadAgeDays = 730L
        )
        val freshReupload = WorldVideoItem(
            id = "yt_new",
            videoId = "newCopy00002",
            source = "YouTube",
            title = "Sahiba (Official Music Video) : Aditya Rikhari",
            artistOrChannel = "Trend Music Clips",
            category = "Music Video",
            durationText = "3:04",
            durationSec = 184L,
            viewsText = "200K views",
            viewCount = 200_000L,
            resolutionLabel = "1080p Full HD",
            thumbnailUrl = "https://i.ytimg.com/vi/newCopy00002/hqdefault.jpg",
            isVerifiedChannel = false,
            uploadAgeDays = 10L
        )

        val verifiedScore = WorldVideosApi.scoreMusicVideoMatch(track, "Aditya Rikhari", earliestVerified)
        val reuploadScore = WorldVideosApi.scoreMusicVideoMatch(track, "Aditya Rikhari", freshReupload)
        assertTrue(verifiedScore > reuploadScore + 80)
    }
}
