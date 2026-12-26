package com.example.data.model

import java.util.Locale

data class IndiaCricketChannelSpec(
    val number: Int,
    val name: String,
    val qualityBadge: String,
    val languages: String,
    val networkGroup: String,
    val matchAliases: List<String>,
    val officialPlatformName: String,
    val officialAppPackage: String,
    val officialWebUrl: String,
    val note: String? = null
)

object IndiaCricketChannels {
    val ALL_27: List<IndiaCricketChannelSpec> = listOf(
        IndiaCricketChannelSpec(
            number = 1,
            name = "Star Sports 1",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 1", "starsports1", "star sports 1 hd"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 2,
            name = "Star Sports 1 Hindi",
            qualityBadge = "HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 1 hindi", "starsports1hindi", "star sports hindi"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 3,
            name = "Star Sports 1 Tamil",
            qualityBadge = "HD",
            languages = "Tamil",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 1 tamil", "starsports1tamil"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 4,
            name = "Star Sports 1 Telugu",
            qualityBadge = "HD",
            languages = "Telugu",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 1 telugu", "starsports1telugu"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 5,
            name = "Star Sports 1 Kannada",
            qualityBadge = "HD",
            languages = "Kannada",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 1 kannada", "starsports1kannada"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 6,
            name = "Star Sports 2",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 2", "starsports2", "star sports 2 hd"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 7,
            name = "Star Sports 2 Hindi",
            qualityBadge = "HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 2 hindi", "starsports2hindi"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 8,
            name = "Star Sports 2 Tamil",
            qualityBadge = "HD",
            languages = "Tamil",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 2 tamil", "starsports2tamil"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 9,
            name = "Star Sports 2 Telugu",
            qualityBadge = "HD",
            languages = "Telugu",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 2 telugu", "starsports2telugu"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 10,
            name = "Star Sports 3",
            qualityBadge = "SD / HD",
            languages = "Hindi / Regional",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 3", "starsports3"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 11,
            name = "Star Sports Select 1",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports select 1", "starsportsselect1"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 12,
            name = "Star Sports Select 2",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports select 2", "starsportsselect2"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 13,
            name = "Star Sports 4K",
            qualityBadge = "4K UHD",
            languages = "English / Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("star sports 4k", "starsports4k"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 14,
            name = "Sony Sports Ten 1",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "Sony Sports",
            matchAliases = listOf("sony sports ten 1", "sony ten 1", "sonyten1", "ten 1"),
            officialPlatformName = "SonyLIV",
            officialAppPackage = "com.sonyliv",
            officialWebUrl = "https://www.sonyliv.com/sports"
        ),
        IndiaCricketChannelSpec(
            number = 15,
            name = "Sony Sports Ten 2",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "Sony Sports",
            matchAliases = listOf("sony sports ten 2", "sony ten 2", "sonyten2", "ten 2"),
            officialPlatformName = "SonyLIV",
            officialAppPackage = "com.sonyliv",
            officialWebUrl = "https://www.sonyliv.com/sports"
        ),
        IndiaCricketChannelSpec(
            number = 16,
            name = "Sony Sports Ten 3 (Hindi)",
            qualityBadge = "HD",
            languages = "Hindi",
            networkGroup = "Sony Sports",
            matchAliases = listOf("sony sports ten 3", "sony ten 3", "sonyten3", "ten 3"),
            officialPlatformName = "SonyLIV",
            officialAppPackage = "com.sonyliv",
            officialWebUrl = "https://www.sonyliv.com/sports"
        ),
        IndiaCricketChannelSpec(
            number = 17,
            name = "Sony Sports Ten 4",
            qualityBadge = "HD",
            languages = "Tamil / Telugu / Kannada",
            networkGroup = "Sony Sports",
            matchAliases = listOf("sony sports ten 4", "sony ten 4", "sonyten4", "ten 4"),
            officialPlatformName = "SonyLIV",
            officialAppPackage = "com.sonyliv",
            officialWebUrl = "https://www.sonyliv.com/sports"
        ),
        IndiaCricketChannelSpec(
            number = 18,
            name = "Sony Sports Ten 5",
            qualityBadge = "HD",
            languages = "English",
            networkGroup = "Sony Sports",
            matchAliases = listOf("sony sports ten 5", "sony ten 5", "sonyten5", "ten 5"),
            officialPlatformName = "SonyLIV",
            officialAppPackage = "com.sonyliv",
            officialWebUrl = "https://www.sonyliv.com/sports"
        ),
        IndiaCricketChannelSpec(
            number = 19,
            name = "Sports18 1",
            qualityBadge = "HD",
            languages = "English / Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("sports18 1", "sports 18 1", "sports18 hd", "sports 18"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 20,
            name = "Sports18 2",
            qualityBadge = "HD",
            languages = "Hindi / Regional",
            networkGroup = "JioStar",
            matchAliases = listOf("sports18 2", "sports 18 2"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 21,
            name = "Sports18 3",
            qualityBadge = "HD",
            languages = "Regional",
            networkGroup = "JioStar",
            matchAliases = listOf("sports18 3", "sports 18 3"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 22,
            name = "Sports18 Khel",
            qualityBadge = "SD / HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("sports18 khel", "sports 18 khel", "khel"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket"
        ),
        IndiaCricketChannelSpec(
            number = 23,
            name = "DD Sports",
            qualityBadge = "HD • FTA",
            languages = "Hindi / English",
            networkGroup = "Doordarshan (DD Free Dish)",
            matchAliases = listOf("dd sports", "ddsports", "dd sports hd"),
            officialPlatformName = "WAVES (Free)",
            officialAppPackage = "com.prasarbharati.waves",
            officialWebUrl = "https://wavespb.com/",
            note = "Free-to-Air India national sports channel"
        ),
        IndiaCricketChannelSpec(
            number = 24,
            name = "Eurosport",
            qualityBadge = "HD",
            languages = "English / Hindi",
            networkGroup = "Warner Bros. Discovery",
            matchAliases = listOf("eurosport india", "eurosport hd", "eurosport"),
            officialPlatformName = "discovery+",
            officialAppPackage = "com.discoveryplus.mobile.android",
            officialWebUrl = "https://www.discoveryplus.in/"
        ),
        IndiaCricketChannelSpec(
            number = 25,
            name = "Star Gold",
            qualityBadge = "HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("star gold", "stargold", "star gold hd"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket",
            note = "Select IPL & ICC tournaments"
        ),
        IndiaCricketChannelSpec(
            number = 26,
            name = "Star Utsav Movies",
            qualityBadge = "SD / HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("star utsav movies", "starutsavmovies", "star utsav"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket",
            note = "Select IPL & ICC tournaments"
        ),
        IndiaCricketChannelSpec(
            number = 27,
            name = "Colors Cineplex",
            qualityBadge = "HD",
            languages = "Hindi",
            networkGroup = "JioStar",
            matchAliases = listOf("colors cineplex", "colorscineplex"),
            officialPlatformName = "JioHotstar",
            officialAppPackage = "in.startv.hotstar",
            officialWebUrl = "https://www.hotstar.com/in/sports/cricket",
            note = "Select IPL & ICC tournaments"
        )
    )

    fun matchLiveChannel(spec: IndiaCricketChannelSpec, liveChannels: List<LiveTvChannel>): LiveTvChannel? {
        val exactMatch = liveChannels.firstOrNull { ch ->
            val norm = ch.name.lowercase(Locale.US)
                .replace(" hd", "")
                .replace(" sd", "")
                .replace(Regex("\\s+"), " ")
                .trim()
            val normSpec = spec.name.lowercase(Locale.US)
                .replace(" (hindi)", "")
                .trim()
            norm == normSpec || spec.matchAliases.any { alias -> norm == alias }
        }
        if (exactMatch != null) return exactMatch

        // Fallback: safe contains match preferring India channels & highest HD quality
        return liveChannels
            .filter { ch ->
                val norm = ch.name.lowercase(Locale.US)
                val isRegionalVariant = (spec.number == 1 && (norm.contains("hindi") || norm.contains("tamil") || norm.contains("telugu") || norm.contains("kannada") || norm.contains("select"))) ||
                    (spec.number == 6 && (norm.contains("hindi") || norm.contains("tamil") || norm.contains("telugu"))) ||
                    (spec.number == 19 && (norm.contains("khel") || norm.contains(" 2") || norm.contains(" 3"))) ||
                    (spec.number == 26 && !norm.contains("movies"))
                if (isRegionalVariant) return@filter false
                spec.matchAliases.any { alias ->
                    alias.length >= 6 && norm.contains(alias)
                }
            }
            .maxWithOrNull(
                compareBy<LiveTvChannel> { it.countryCode == "IN" }
                    .thenBy { it.maxQualityRank }
                    .thenBy { it.streams.size }
            )
    }

    fun matchesAnyCricketName(name: String): Boolean {
        val norm = name.lowercase(Locale.US)
        return ALL_27.any { spec ->
            spec.matchAliases.any { alias -> alias.length >= 5 && norm.contains(alias) }
        }
    }
}
