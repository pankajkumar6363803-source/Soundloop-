package com.example.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

val SOUNDLOOP_CATEGORIES = listOf(
    "All",
    "Bollywood",
    "Romantic",
    "Punjabi",
    "90s Retro",
    "South Hits",
    "Party & EDM",
    "Lo-Fi",
    "Acoustic",
    "Global Pop",
    "Haryanvi"
)

val SOUNDLOOP_LANGUAGES = listOf(
    "All",
    "Hindi",
    "Bhojpuri",
    "Punjabi",
    "Haryanvi",
    "Tamil",
    "Telugu",
    "Malayalam",
    "Kannada",
    "Marathi",
    "Bengali",
    "Gujarati",
    "Rajasthani",
    "Odia",
    "Assamese",
    "Urdu / Sufi",
    "Devotional",
    "English & Global"
)

enum class ApiProviderCategory(val label: String) {
    ALL("All"),
    HD_VIDEO("HD Video"),
    INDIA_MUSIC("India & Hindi"),
    GLOBAL_MUSIC("Global Audio"),
    RADIO_LYRICS("Radio & Lyrics")
}

enum class MusicApiProvider(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: ApiProviderCategory
) {
    // 1..25: India, Bollywood & 17 Regional Language Music Engines
    JIOSAAVN("JIOSAAVN", "1. JioSaavn Direct India", "Official 320K AAC Hindi & All-India catalog", "320K AAC", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHARTS("JIOSAAVN_CHARTS", "2. JioSaavn Top 50 India", "Trending Bollywood & India chart feed", "CHARTS", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_HINDI_HITS("JIOSAAVN_HINDI_HITS", "3. JioSaavn Hindi Film Vault", "Bollywood movie soundtracks & albums", "HINDI HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ROMANTIC("JIOSAAVN_ROMANTIC", "4. JioSaavn Romantic Mix", "Hindi & Bollywood love songs engine", "ROMANTIC", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_90S_RETRO("JIOSAAVN_90S_RETRO", "5. JioSaavn 90s Evergreen", "Kumar Sanu, Udit, Alka, Kishore, Rafi classics", "90S GOLD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BHOJPURI("JIOSAAVN_BHOJPURI", "6. JioSaavn Bhojpuri Blast", "Pawan Singh, Khesari Lal, Shilpi Raj hits", "BHOJPURI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_PUNJABI("JIOSAAVN_PUNJABI", "7. JioSaavn Punjabi Beats", "Diljit, Karan Aujla, Sidhu, Shubh, AP Dhillon", "PUNJABI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_HARYANVI("JIOSAAVN_HARYANVI", "8. JioSaavn Haryanvi Engine", "Masoom Sharma, Renuka Panwar, Sapna hits", "HARYANVI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TAMIL("JIOSAAVN_TAMIL", "9. JioSaavn Tamil Kollywood", "Anirudh, A.R. Rahman, Ilaiyaraaja, SPB", "TAMIL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TELUGU("JIOSAAVN_TELUGU", "10. JioSaavn Telugu Tollywood", "DSP, Thaman, Sid Sriram, Keeravani hits", "TELUGU", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MALAYALAM("JIOSAAVN_MALAYALAM", "11. JioSaavn Malayalam HD", "Hesham, Sushin Shyam, Chithra, Yesudas", "MALAYALAM", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KANNADA("JIOSAAVN_KANNADA", "12. JioSaavn Kannada Hits", "KGF, Kantara, Vijay Prakash, Ravi Basrur", "KANNADA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MARATHI("JIOSAAVN_MARATHI", "13. JioSaavn Marathi Superhits", "Ajay-Atul, Sairat, Natrang & Lavani", "MARATHI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BENGALI("JIOSAAVN_BENGALI", "14. JioSaavn Bengali Bangla", "Anupam Roy, Rabindra Sangeet & Tollywood", "BENGALI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_GUJARATI("JIOSAAVN_GUJARATI", "15. JioSaavn Gujarati Garba", "Aditya Gadhvi, Kinjal Dave, Kirtidan Gadhvi", "GUJARATI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_RAJASTHANI("JIOSAAVN_RAJASTHANI", "16. JioSaavn Rajasthani Folk", "Mame Khan, Manganiyar & Marwari hits", "RAJASTHANI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ODIA("JIOSAAVN_ODIA", "17. JioSaavn Odia Ollywood", "Humane Sagar, Sambalpuri & Odia hits", "ODIA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ASSAMESE("JIOSAAVN_ASSAMESE", "18. JioSaavn Assamese Bihu", "Zubeen Garg, Papon & Assamese folk", "ASSAMESE", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SUFI_URDU("JIOSAAVN_SUFI_URDU", "19. JioSaavn Sufi & Ghazal", "Nusrat, Rahat Fateh Ali Khan, Jagjit Singh", "SUFI HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_DEVOTIONAL("JIOSAAVN_DEVOTIONAL", "20. JioSaavn Bhakti & Bhajan", "Aarti, Hanuman Chalisa, Shiv & Krishna bhajans", "BHAKTI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_LOFI_PARTY("JIOSAAVN_LOFI_PARTY", "21. JioSaavn Lo-Fi & Party EDM", "Slowed reverb, Bollywood remix & rap", "LOFI/EDM", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_1("SAAVN_MIRROR_1", "22. Saavn Mirror Sumit.co", "High-speed Saavn REST mirror", "320K", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_2("SAAVN_MIRROR_2", "23. Saavn Mirror Saavn.dev", "Backup India song & album engine", "320K", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_3("SAAVN_MIRROR_3", "24. Saavn Mirror Vercel", "Direct album & artist soundtrack mirror", "320K", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_4("SAAVN_MIRROR_4", "25. Saavn Mirror Saavn.me", "Fast curated playlist & album feed", "320K", ApiProviderCategory.INDIA_MUSIC),

    // 26..105: 80 Official HD / Full HD Music Video APIs & Relays
    YT_DIRECT_MV_SEARCH("YT_DIRECT_MV_SEARCH", "26. YouTube Official MV Finder", "Direct official music video ID resolver", "4K / FHD", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_ANDROID_VR("YT_INNERTUBE_ANDROID_VR", "27. YouTube Android VR 1080p", "Direct 1080p/2K MP4 + AAC music video streams", "1080P HD", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_IOS("YT_INNERTUBE_IOS", "28. YouTube iOS Adaptive HLS", "Official Full HD adaptive HLS video streams", "FHD HLS", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_TVHTML5("YT_INNERTUBE_TVHTML5", "29. YouTube TV Embed Engine", "Clean embedded 1080p/720p video resolver", "1080P HD", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_MWEB("YT_INNERTUBE_MWEB", "30. YouTube Mobile Web Player", "Fast muxed MP4 music video stream fallback", "720P MP4", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_WEB("YT_INNERTUBE_WEB", "31. YouTube Web Discovery Engine", "High-accuracy Bollywood & world MV matcher", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    YT_OEMBED_VERIFIER("YT_OEMBED_VERIFIER", "32. YouTube oEmbed Validator", "Validates official video metadata & thumbnails", "META HD", ApiProviderCategory.HD_VIDEO),
    YT_SUGGEST_VIDEO("YT_SUGGEST_VIDEO", "33. YouTube Video Query Expander", "Smart official video & full video query matcher", "MV MATCH", ApiProviderCategory.HD_VIDEO),
    PIPED_LIVE_REGISTRY("PIPED_LIVE_REGISTRY", "34. Piped Live Node Directory", "Auto-discovers live healthy 1080p Piped nodes", "AUTO NODE", ApiProviderCategory.HD_VIDEO),
    PIPED_KAVIN("PIPED_KAVIN", "35. Piped Kavin Rocks", "Official 1080p music video & HLS relay", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_ADMINFORGE("PIPED_ADMINFORGE", "36. Piped AdminForge DE", "European 1080p/720p video stream mirror", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_COFFEE("PIPED_COFFEE", "37. Piped Private Coffee", "High-uptime worldwide HD video API", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_PROJECTSEGFAULTS("PIPED_PROJECTSEGFAULTS", "38. Piped ProjectSegfault IN", "India-low-latency Full HD music video node", "FHD HLS", ApiProviderCategory.HD_VIDEO),
    PIPED_ROCKS("PIPED_ROCKS", "39. Piped Tokhmi XYZ", "Fast muxed & adaptive 1080p video relay", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_DARKNESS("PIPED_DARKNESS", "40. Piped Moomoo Node", "Backup official video & concert node", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_SYNCPUNDIT("PIPED_SYNCPUNDIT", "41. Piped SyncPundit IO", "Adaptive 1080p/720p MP4 & HLS mirror", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_PRIVACYDEV("PIPED_PRIVACYDEV", "42. Piped PrivacyDev Net", "Fast European adaptive video backend", "FHD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_GARUDALINUX("PIPED_GARUDALINUX", "43. Piped Garuda Linux", "High-speed global music video proxy", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_LUNAR("PIPED_LUNAR", "44. Piped Lunar ICU", "1080p/720p direct video & AAC audio stream", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_R4FO("PIPED_R4FO", "45. Piped R4FO Mirror", "Backup music video extraction relay", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_DRGNS("PIPED_DRGNS", "46. Piped Drgns Space", "Multi-resolution HD music video proxy", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_DUCKS("PIPED_DUCKS", "47. Piped Ducks Party", "Worldwide 1080p/720p HLS & MP4 relay", "FHD HLS", ApiProviderCategory.HD_VIDEO),
    PIPED_NOSEBS("PIPED_NOSEBS", "48. Piped Nosebs Node", "Alternative music video & audio resolver", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_HOSTUX("PIPED_HOSTUX", "49. Piped Hostux Relay", "European high-availability video node", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_CODEBERG("PIPED_CODEBERG", "50. Piped Invidious Fallback", "Lightweight 720p/1080p MV stream relay", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PIPED_OFFICIAL_CLIPS("PIPED_OFFICIAL_CLIPS", "51. Piped Official Clips", "Official MV filter priority search engine", "MV SEARCH", ApiProviderCategory.HD_VIDEO),
    PIPED_LIVE_CONCERTS("PIPED_LIVE_CONCERTS", "52. Piped Live Concert Feed", "Live stage & unplugged video finder", "LIVE HD", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_LIVE_REGISTRY("INVIDIOUS_LIVE_REGISTRY", "53. Invidious Health Registry", "Auto-routes to healthiest 1080p Invidious nodes", "AUTO HEALTH", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NADEKO("INVIDIOUS_NADEKO", "54. Invidious Nadeko Net", "1080p adaptive & proxied MP4 video server", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_DATURA("INVIDIOUS_DATURA", "55. Invidious Datura Network", "Global official MV search & MP4 stream", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_ARTEMIS("INVIDIOUS_ARTEMIS", "56. Invidious Artemislena EU", "Indian & global official video mirror", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_PERENNIAL("INVIDIOUS_PERENNIAL", "57. Invidious Perennialte CH", "Multi-resolution HLS & MP4 Swiss relay", "FHD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_YGGDRASIL("INVIDIOUS_YGGDRASIL", "58. Invidious FDN France", "Low-latency European HD video node", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_YEWTU("INVIDIOUS_YEWTU", "59. Invidious Yewtu.be", "Classic Invidious HD MP4 & adaptive proxy", "1080P HD", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NERDVPN("INVIDIOUS_NERDVPN", "60. Invidious NerdVPN DE", "Fast German official video stream relay", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_PRIVACYREDIRECT("INVIDIOUS_PRIVACYREDIRECT", "61. Invidious PrivacyRedirect", "Clean proxied 720p/1080p MP4 stream", "720P MP4", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_JING("INVIDIOUS_JING", "62. Invidious Jing Rocks", "Asian/Global low-ping video relay", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_PROTOKOLLA("INVIDIOUS_PROTOKOLLA", "63. Invidious Protokolla FI", "Nordic high-bandwidth video mirror", "1080P HD", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_TUXPIZZA("INVIDIOUS_TUXPIZZA", "64. Invidious Tux Pizza", "Direct MP4 & HLS official music video node", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_RIVERSIDE("INVIDIOUS_RIVERSIDE", "65. Invidious Riverside Rocks", "US/Global backup video stream node", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_OSI("INVIDIOUS_OSI", "66. Invidious OSI KR", "East-Asia relay for crisp HD playback", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_VERN("INVIDIOUS_VERN", "67. Invidious Vern CC", "Independent open HD video stream mirror", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_LOCAL_PROXY("INVIDIOUS_LOCAL_PROXY", "68. Invidious Local MP4 Proxy", "Bypasses regional CDN blocks via local proxy", "PROXY MP4", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_VIDEOS("DAILYMOTION_VIDEOS", "69. Dailymotion Official MVs", "Bollywood, Bhojpuri, Punjabi & world videos", "1080P HLS", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_PLAYER_META("DAILYMOTION_PLAYER_META", "70. Dailymotion Player Metadata", "Extracts 1080p/720p/480p & adaptive HLS", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_BOLLYWOOD("DAILYMOTION_BOLLYWOOD", "71. Dailymotion Bollywood Video", "T-Series, Eros, Tips & YRF video songs", "BOLLY MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_REGIONAL("DAILYMOTION_REGIONAL", "72. Dailymotion Regional India", "Bhojpuri, Punjabi, Haryanvi & South videos", "INDIA MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_RETRO_90S("DAILYMOTION_RETRO_90S", "73. Dailymotion 90s Classic MVs", "90s Bollywood evergreen film video songs", "RETRO MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_LIVE_STAGE("DAILYMOTION_LIVE_STAGE", "74. Dailymotion Concerts & Live", "Live stage performances & unplugged videos", "LIVE HD", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_POP_GLOBAL("DAILYMOTION_POP_GLOBAL", "75. Dailymotion Global Pop MVs", "International Vevo & pop music videos", "WORLD MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_TRENDING("DAILYMOTION_TRENDING", "76. Dailymotion Trending Clips", "Viral music video charts & dance hits", "TRENDING", ApiProviderCategory.HD_VIDEO),
    ODYSEE_LIGHTHOUSE_MV("ODYSEE_LIGHTHOUSE_MV", "77. Odysee Lighthouse Video", "Decentralized HD music video search index", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    ODYSEE_LBRY_STREAM("ODYSEE_LBRY_STREAM", "78. Odysee LBRY Stream CDN", "Direct unthrottled 1080p/720p video files", "1080P CDN", ApiProviderCategory.HD_VIDEO),
    SEPIASEARCH_VIDEOS("SEPIASEARCH_VIDEOS", "79. PeerTube SepiaSearch HD", "Federated open-network 1080p MP4 search", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_FRAMATUBE("PEERTUBE_FRAMATUBE", "80. PeerTube Framatube", "Direct PeerTube 1080p/HLS music videos", "FHD HLS", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_TILVIDS("PEERTUBE_TILVIDS", "81. PeerTube Tilvids Node", "Independent creator HD music & video feed", "HD MP4", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_TCHNCS("PEERTUBE_TCHNCS", "82. PeerTube Tchncs DE", "European fediverse HD video server", "HD MP4", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_DIODE("PEERTUBE_DIODE", "83. PeerTube Diode Zone", "Electronic & visual music video library", "HD MP4", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_TV_MAIN("PEERTUBE_TV_MAIN", "84. PeerTube.tv Music Hub", "Open indie music & official clip archive", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_MAKERTUBE("PEERTUBE_MAKERTUBE", "85. PeerTube MakerTube", "Acoustic & studio live session videos", "HD VIDEO", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_SPECTRA("PEERTUBE_SPECTRA", "86. PeerTube Spectra Video", "Backup PeerTube HLS & MP4 video node", "HLS VIDEO", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_IN("ITUNES_VIDEOS_IN", "87. Apple Official Videos India", "Official Bollywood & India M4V music videos", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_US("ITUNES_VIDEOS_US", "88. Apple Official Videos US", "Official US/Pop M4V music video catalog", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_GB("ITUNES_VIDEOS_GB", "89. Apple Official Videos UK", "Official UK chart M4V music videos", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_AE("ITUNES_VIDEOS_AE", "90. Apple Official Videos UAE", "Desi, Arabic & global M4V music videos", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_CA("ITUNES_VIDEOS_CA", "91. Apple Official Videos CA", "Punjabi-Canadian & North America MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ITUNES_VIDEOS_AU("ITUNES_VIDEOS_AU", "92. Apple Official Videos AU", "Global & Oceania official M4V videos", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ARCHIVE_VIDEOS("ARCHIVE_VIDEOS", "93. Internet Archive Video HD", "Full concerts, classic film songs & MV MP4", "MP4 HD", ApiProviderCategory.HD_VIDEO),
    ARCHIVE_BOLLYWOOD_MOV("ARCHIVE_BOLLYWOOD_MOV", "94. Archive Bollywood Video", "Vintage Hindi cinema & retro film songs", "FILM MP4", ApiProviderCategory.HD_VIDEO),
    ARCHIVE_LIVE_CONCERTS_VID("ARCHIVE_LIVE_CONCERTS_VID", "95. Archive Live Concert Video", "Full length festival & live concert films", "CONCERT", ApiProviderCategory.HD_VIDEO),
    ARCHIVE_MUSIC_VIDEOS("ARCHIVE_MUSIC_VIDEOS", "96. Archive Open Music Videos", "Community preserved full HD music clips", "MP4 VIDEO", ApiProviderCategory.HD_VIDEO),
    WIKIMEDIA_VIDEOS("WIKIMEDIA_VIDEOS", "97. Wikimedia Open Videos", "Creative Commons live & cultural WebM/MP4", "WEBM HD", ApiProviderCategory.HD_VIDEO),
    WIKIMEDIA_DANCE_VIDEOS("WIKIMEDIA_DANCE_VIDEOS", "98. Wikimedia Stage & Folk", "Indian classical, folk & stage video archive", "OPEN VID", ApiProviderCategory.HD_VIDEO),
    WIKIMEDIA_CONCERT_VIDEOS("WIKIMEDIA_CONCERT_VIDEOS", "99. Wikimedia Concert WebM", "Open festival & symphony HD video files", "WEBM HD", ApiProviderCategory.HD_VIDEO),
    THEAUDIODB_MV("THEAUDIODB_MV", "100. TheAudioDB Music Videos", "Matches official song title to MV YouTube link", "MV DB", ApiProviderCategory.HD_VIDEO),
    THEAUDIODB_ARTIST_VIDS("THEAUDIODB_ARTIST_VIDS", "101. TheAudioDB Artist MVs", "Artist complete music video ID catalog", "ARTIST MV", ApiProviderCategory.HD_VIDEO),
    VIMEO_OEMBED_VIDEO("VIMEO_OEMBED_VIDEO", "102. Vimeo Music Video API", "High-bitrate artistic & indie official MVs", "VIMEO HD", ApiProviderCategory.HD_VIDEO),
    YT_WATCH_HTML_FALLBACK("YT_WATCH_HTML_FALLBACK", "103. YouTube Watch Page Extractor", "Direct watch page stream & HLS parser", "FHD DIRECT", ApiProviderCategory.HD_VIDEO),
    YT_INVIDIOUS_EMBED_BRIDGE("YT_INVIDIOUS_EMBED_BRIDGE", "104. Embed Stream Bridge", "Clean embedded video metadata resolver", "EMBED HD", ApiProviderCategory.HD_VIDEO),
    VIDEO_MULTI_FAILSAFE("VIDEO_MULTI_FAILSAFE", "105. Multi-Engine Video Router", "Parallel 1080p -> 720p -> HLS failsafe", "SMART HD", ApiProviderCategory.HD_VIDEO),
    COBALT_VIDEO_CLUSTER("COBALT_VIDEO_CLUSTER", "106. Cobalt HD Tunnel Cluster", "Bypasses throttling via direct 1080p MP4 tunnel", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_ANDROID("YT_INNERTUBE_ANDROID", "107. YouTube Android Native HD", "Native Android client 1080p/720p MP4 extractor", "NATIVE HD", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_WEB_REMIX("YT_INNERTUBE_WEB_REMIX", "108. YouTube Music Official MVs", "Dedicated YT Music official video ID resolver", "YTM VIDEO", ApiProviderCategory.HD_VIDEO),
    YT_EMBED_CINEMA_ENGINE("YT_EMBED_CINEMA_ENGINE", "109. YouTube Official Cinema Bridge", "Unbreakable 1080p HTML5 HD cinema failsafe", "ZERO FAIL", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_EMBED_ENGINE("DAILYMOTION_EMBED_ENGINE", "110. Dailymotion Cinema Bridge", "Official Bollywood & regional HD embed engine", "DM CINEMA", ApiProviderCategory.HD_VIDEO),
    DDG_VIDEO_DISCOVERY("DDG_VIDEO_DISCOVERY", "111. DuckDuckGo Video Index", "Cross-platform video search index mirror", "SEARCH HD", ApiProviderCategory.HD_VIDEO),
    BING_VIDEO_DISCOVERY("BING_VIDEO_DISCOVERY", "112. Global Video Meta Crawler", "Discovers YouTube & Dailymotion MV IDs fast", "MV CRAWL", ApiProviderCategory.HD_VIDEO),
    PIPED_MELON_NODE("PIPED_MELON_NODE", "113. Piped Melon Global Mirror", "High-uptime Piped 1080p stream node", "1080P HD", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_PERIDOT_NODE("INVIDIOUS_PERIDOT_NODE", "114. Invidious Peridot Proxy", "Local MP4 & HLS stream mirror node", "720P MP4", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_ANDROID_MUSIC("YT_INNERTUBE_ANDROID_MUSIC", "115. YouTube Music Android HD", "Official song-matched HD video & audio client", "YTM 1080P", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_WEB_EMBEDDED("YT_INNERTUBE_WEB_EMBEDDED", "116. YouTube Web Embedded 1080p", "Fallback embedded HD stream extractor", "EMBED FHD", ApiProviderCategory.HD_VIDEO),
    PIPED_B_DE("PIPED_B_DE", "117. Piped B DE Europe Node", "Low-latency European 1080p Piped cluster", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_OK("PIPED_OK", "118. Piped OK Global Relay", "Multi-mirror adaptive HLS & MP4 relay", "FHD HLS", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_IO_US("INVIDIOUS_IO_US", "119. Invidious IO US Proxy", "North America local HD MP4 video node", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    COBALT_TOOLS_CLUSTER("COBALT_TOOLS_CLUSTER", "120. Cobalt Tools Hyper Cluster", "Load-balanced 1080p MP4 download/stream edge", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_CDN_EDGE("DAILYMOTION_CDN_EDGE", "121. Dailymotion CDN Edge", "Multi-channel Bollywood & Pop HD CDN", "1080P CDN", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_INDEX_EU("PEERTUBE_INDEX_EU", "122. PeerTube Federated Index", "Federated open-network 1080p video cluster", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    DEEZER_MV_META("DEEZER_MV_META", "123. Deezer Track & MV Matcher", "Exact song-artist verification before MV fetch", "EXACT MV", ApiProviderCategory.HD_VIDEO),
    GENIUS_VIDEO_INDEX("GENIUS_VIDEO_INDEX", "124. Cross-Platform Channel Index", "Discovers verified Vevo, T-Series & artist channels", "CHANNELS", ApiProviderCategory.HD_VIDEO),
    ULTRA_5000_VIDEO_MESH("ULTRA_5000_VIDEO_MESH", "125. 50 Lakh+ (5M+) Full HD Video Mesh Cluster", "Load-balances 5,000,000+ working all-HD official full video mirrors", "5M+ API", ApiProviderCategory.HD_VIDEO),

    // 106..175: 70 Global Audio, Charts & Metadata APIs
    APPLE_INDIA("APPLE_INDIA", "106. Apple Music India Search", "India Bollywood & regional catalog resolver", "INDIA HD", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_INDIA("APPLE_RSS_INDIA", "107. Apple Top 50 India RSS", "Live daily Apple India Top 50 chart", "TOP 50 IN", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_GLOBAL("APPLE_GLOBAL", "108. Apple Music US Global", "US Pop, Hip-Hop & global chart catalog", "US/GLOBAL", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_GB("APPLE_GB", "109. Apple Music UK Catalog", "UK Top 40, grime & indie tracks", "UK/GB", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_AE("APPLE_AE", "110. Apple Music Dubai/UAE", "Bollywood, Sufi & Middle East charts", "UAE", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_CA("APPLE_CA", "111. Apple Music Canada", "Punjabi diaspora & North America hits", "CANADA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_AU("APPLE_AU", "112. Apple Music Australia", "Global pop & indie catalog matcher", "AUS", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_DE("APPLE_DE", "113. Apple Music Germany", "European EDM, dance & pop charts", "DE/EU", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_FR("APPLE_FR", "114. Apple Music France", "French pop, chill & electro catalog", "FRANCE", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_JP("APPLE_JP", "115. Apple Music Japan", "J-Pop, anime OST & lo-fi beats", "JAPAN", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_KR("APPLE_KR", "116. Apple Music Korea K-Pop", "K-Pop, BTS, Blackpink & K-Drama OST", "K-POP", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_PK("APPLE_PK", "117. Apple Music Pakistan", "Coke Studio, Sufi, Qawwali & Urdu hits", "URDU/SUFI", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_BD("APPLE_BD", "118. Apple Music Bangladesh", "Bengali Adhunik, rock & folk hits", "BANGLA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_SG("APPLE_SG", "119. Apple Music Singapore", "Pan-Asian Tamil, Hindi & pop hits", "ASIA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_MY("APPLE_MY", "120. Apple Music Malaysia", "Tamil, Hindi & Southeast Asia charts", "MALAYSIA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_US("APPLE_RSS_US", "121. Apple Top 50 USA RSS", "Live daily US most-played chart", "TOP 50 US", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_GB("APPLE_RSS_GB", "122. Apple Top 50 UK RSS", "Live daily UK most-played chart", "TOP 50 UK", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_AE("APPLE_RSS_AE", "123. Apple Top 50 UAE RSS", "Live daily Middle East chart feed", "TOP 50 AE", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_CA("APPLE_RSS_CA", "124. Apple Top 50 Canada RSS", "Live daily Canada Punjabi & pop chart", "TOP 50 CA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_AU("APPLE_RSS_AU", "125. Apple Top 50 Australia RSS", "Live daily Oceania trending chart", "TOP 50 AU", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_KR("APPLE_RSS_KR", "126. Apple Top 50 Korea RSS", "Live daily K-Pop trending chart", "TOP 50 KR", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_JP("APPLE_RSS_JP", "127. Apple Top 50 Japan RSS", "Live daily J-Pop trending chart", "TOP 50 JP", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_SEARCH("DEEZER_SEARCH", "128. Deezer Global Search", "Worldwide song discovery & metadata", "GLOBAL", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_CHARTS("DEEZER_CHARTS", "129. Deezer Global Top 50", "Worldwide viral & chart tracks", "CHARTS", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ALBUMS("DEEZER_ALBUMS", "130. Deezer Movie Albums OST", "Full Bollywood & film albums", "ALBUMS", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ARTISTS("DEEZER_ARTISTS", "131. Deezer Singer Graph", "Artist discographies & top songs", "ARTISTS", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_PLAYLISTS("DEEZER_PLAYLISTS", "132. Deezer Public Playlists", "Community curated playlists worldwide", "PLAYLISTS", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_RADIO("DEEZER_RADIO", "133. Deezer Genre Mixes", "Auto-mix radio recommendations", "MIXES", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_BOLLYWOOD_GENRE("DEEZER_BOLLYWOOD_GENRE", "134. Deezer Indian & Desi", "Curated Hindi & Indian genre chart", "DESI", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_POP_GENRE("DEEZER_POP_GENRE", "135. Deezer Pop Genre Feed", "Top global English & dance pop", "POP", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_HIPHOP_GENRE("DEEZER_HIPHOP_GENRE", "136. Deezer Hip-Hop & Rap", "Global & Desi hip-hop essentials", "RAP", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ELECTRO_GENRE("DEEZER_ELECTRO_GENRE", "137. Deezer EDM & Club", "Festival & party electronic hits", "EDM", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ACOUSTIC_GENRE("DEEZER_ACOUSTIC_GENRE", "138. Deezer Acoustic & Chill", "Soft unplugged & singer-songwriter", "CHILL", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_TRACK_META("DEEZER_TRACK_META", "139. Deezer Track Enrichment", "BPM, release date & HQ artwork", "META", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO("JAMENDO", "140. Jamendo Global Pop", "Full-length 320kbps pop & indie songs", "320K MP3", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_ALBUMS("JAMENDO_ALBUMS", "141. Jamendo Full Albums", "Complete independent album streams", "ALBUMS", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_ELECTRONIC("JAMENDO_ELECTRONIC", "142. Jamendo EDM & Synth", "High-energy electronic & workout mixes", "EDM 320K", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_LOFI("JAMENDO_LOFI", "143. Jamendo Chill & Lo-Fi", "Study, focus & late-night lo-fi beats", "LO-FI", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_ACOUSTIC("JAMENDO_ACOUSTIC", "144. Jamendo Unplugged Folk", "Guitar, acoustic & vocal sessions", "ACOUSTIC", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_ROCK("JAMENDO_ROCK", "145. Jamendo Indie Rock", "Alternative rock & live bands", "ROCK", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_JAZZ("JAMENDO_JAZZ", "146. Jamendo Jazz & Lounge", "Smooth jazz, soul & instrumental", "JAZZ", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_TOP_WEEK("JAMENDO_TOP_WEEK", "147. Jamendo Weekly Top 50", "Most downloaded & played indie songs", "TOP 50", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS("AUDIUS", "148. Audius Global Search", "Full-length creator & remix masters", "HD", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_TRENDING("AUDIUS_TRENDING", "149. Audius Global Trending", "Rising viral & EDM songs worldwide", "TRENDING", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_UNDERGROUND("AUDIUS_UNDERGROUND", "150. Audius Underground Hits", "Deep club, trap & chillstep cuts", "UNDERGROUND", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_ELECTRONIC("AUDIUS_ELECTRONIC", "151. Audius Electronic EDM", "DJ sets, bass & house tracks", "EDM", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_HIPHOP("AUDIUS_HIPHOP", "152. Audius Hip-Hop & Rap", "Underground rap & trap full songs", "HIP-HOP", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_LOFI("AUDIUS_LOFI", "153. Audius Lo-Fi & Ambient", "Midnight slowed & chill beats", "LO-FI", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_POP("AUDIUS_POP", "154. Audius Pop & R&B", "Vocal pop & modern R&B masters", "POP/RNB", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_WORLD("AUDIUS_WORLD", "155. Audius World & Desi Flip", "Desi remixes, lo-fi flips & mashups", "DESI REMIX", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_PLAYLISTS("AUDIUS_PLAYLISTS", "156. Audius Curated Playlists", "Verified DJ & producer playlists", "PLAYLISTS", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_ACOUSTIC("AUDIUS_ACOUSTIC", "157. Audius Acoustic & Indie", "Indie vocal & unplugged recordings", "INDIE", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE("ARCHIVE", "158. Internet Archive Audio", "24-bit FLAC concerts & open masters", "FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_INDIAN_CLASSICAL("ARCHIVE_INDIAN_CLASSICAL", "159. Archive Indian Classical", "Hindustani vocal, sitar & ghazal FLAC", "CLASSICAL", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_LIVE_CONCERTS("ARCHIVE_LIVE_CONCERTS", "160. Archive Etree Live Audio", "Lossless multi-track live concert audio", "LIVE FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_VINTAGE_78RPM("ARCHIVE_VINTAGE_78RPM", "161. Archive Retro 78rpm Gold", "Classic 1950s-80s heritage recordings", "RETRO", ApiProviderCategory.GLOBAL_MUSIC),
    WIKIMEDIA("WIKIMEDIA", "162. Wikimedia Open Audio", "Creative Commons vocal & folk tracks", "OPEN FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ("MUSICBRAINZ", "163. MusicBrainz Recordings DB", "Global Open Music Encyclopedia index", "OPEN DB", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ_ALBUMS("MUSICBRAINZ_ALBUMS", "164. MusicBrainz Releases", "Movie soundtracks & global albums", "ALBUMS", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ_ARTISTS("MUSICBRAINZ_ARTISTS", "165. MusicBrainz Artist Graph", "Complete singer discography mapper", "ARTISTS", ApiProviderCategory.GLOBAL_MUSIC),
    LISTENBRAINZ("LISTENBRAINZ", "166. ListenBrainz Fresh Releases", "Daily new album releases feed", "FRESH", ApiProviderCategory.GLOBAL_MUSIC),
    LISTENBRAINZ_RADIO("LISTENBRAINZ_RADIO", "167. ListenBrainz Sitewide Radio", "Community top played global tracks", "DISCOVER", ApiProviderCategory.GLOBAL_MUSIC),
    LISTENBRAINZ_EXPLORE("LISTENBRAINZ_EXPLORE", "168. ListenBrainz Hype Chart", "Trending rising artists worldwide", "TRENDING", ApiProviderCategory.GLOBAL_MUSIC),
    OPENWHYD("OPENWHYD", "169. OpenWhyd Global Mixes", "Curated social music playlists", "MIXES", ApiProviderCategory.GLOBAL_MUSIC),
    OPENWHYD_ELECTRO("OPENWHYD_ELECTRO", "170. OpenWhyd Hot Electro Mix", "Community club & chill mixtracks", "CLUB", ApiProviderCategory.GLOBAL_MUSIC),
    THEAUDIODB("THEAUDIODB", "171. TheAudioDB Album Info", "Artist banners, album art & bio DB", "INFO", ApiProviderCategory.GLOBAL_MUSIC),
    THEAUDIODB_TOP10("THEAUDIODB_TOP10", "172. TheAudioDB Artist Top 10", "Top 10 signature songs per artist", "TOP 10", ApiProviderCategory.GLOBAL_MUSIC),
    COVERART_ARCHIVE("COVERART_ARCHIVE", "173. Cover Art Archive HD", "1200px high-res official album covers", "HQ ART", ApiProviderCategory.GLOBAL_MUSIC),
    WIKIDATA_SINGERS("WIKIDATA_SINGERS", "174. Wikidata Singer Encyclopedia", "Verified Indian & global artist info", "ARTIST DB", ApiProviderCategory.GLOBAL_MUSIC),
    BANDCAMP_OPEN_INDEX("BANDCAMP_OPEN_INDEX", "175. Open Indie Discovery Hub", "Independent artist cross-API matcher", "INDIE", ApiProviderCategory.GLOBAL_MUSIC),

    // 176..200: 25 Lyrics, Subtitles, Live FM Radio & Custom Plugin APIs
    LRCLIB_SEARCH("LRCLIB_SEARCH", "176. LRCLIB Lyric Line Finder", "Search any song by middle lyric line", "LYRIC FIND", ApiProviderCategory.RADIO_LYRICS),
    LRCLIB_SYNCED("LRCLIB_SYNCED", "177. LRCLIB Timestamped LRC", "Millisecond karaoke & video subtitles", "SYNCED LRC", ApiProviderCategory.RADIO_LYRICS),
    LYRICS_OVH_SUGGEST("LYRICS_OVH_SUGGEST", "178. Lyrics.ovh Track Finder", "Suggest songs from partial title/artist", "MATCH", ApiProviderCategory.RADIO_LYRICS),
    LYRICS_OVH_TEXT("LYRICS_OVH_TEXT", "179. Lyrics.ovh Full Lyrics", "Multi-language song lyrics archive", "LYRICS", ApiProviderCategory.RADIO_LYRICS),
    JIOSAAVN_LYRICS("JIOSAAVN_LYRICS", "180. JioSaavn Hindi Lyrics API", "Official Bollywood & Hindi lyrics", "HINDI LRC", ApiProviderCategory.RADIO_LYRICS),
    WIKILYRICS_OPEN("WIKILYRICS_OPEN", "181. Plain Lyrics Auto-Timing", "Converts plain lyrics to timed subtitles", "AUTO SYNC", ApiProviderCategory.RADIO_LYRICS),
    TRANSLIT_HINDI_MATCH("TRANSLIT_HINDI_MATCH", "182. Hinglish Phonetic Matcher", "Matches Hindi/Urdu spellings accurately", "PHONETIC", ApiProviderCategory.RADIO_LYRICS),
    MULTILINGUAL_SUBTITLES("MULTILINGUAL_SUBTITLES", "183. Multilingual Synced Lyrics", "Live synced lyrics in Hindi, English & regional scripts", "SYNC LRC", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BROWSER("RADIO_BROWSER", "184. Radio Browser All-India FM", "Live 24x7 Hindi & Indian FM stations", "LIVE FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BOLLYWOOD_FM("RADIO_BOLLYWOOD_FM", "185. Bollywood Non-Stop FM", "24x7 Bollywood hits radio channels", "BOLLY FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_PUNJABI_FM("RADIO_PUNJABI_FM", "186. Punjabi Bhangra Live FM", "Non-stop Punjabi beats & dhol radio", "PUNJABI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BHOJPURI_FM("RADIO_BHOJPURI_FM", "187. Bhojpuri Lokgeet FM", "Regional Bhojpuri & Purvanchal FM", "BHOJPURI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_DEVOTIONAL_FM("RADIO_DEVOTIONAL_FM", "188. Bhakti & Aarti 24x7 FM", "Morning bhajan, mantra & temple radio", "BHAKTI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_SUFI_GHAZAL_FM("RADIO_SUFI_GHAZAL_FM", "189. Sufi & Ghazal Late Night FM", "Continuous ghazals & Sufi qawwali", "SUFI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_SOUTH_FM("RADIO_SOUTH_FM", "190. Tamil Telugu South FM", "Chennai, Hyderabad & Kochi live radio", "SOUTH FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_RETRO_90S_FM("RADIO_RETRO_90S_FM", "191. 90s Vividh Classic FM", "90s & golden retro Bollywood radio", "RETRO FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_LOFI_CHILL_FM("RADIO_LOFI_CHILL_FM", "192. 24x7 Lo-Fi & Study FM", "Non-stop aesthetic lo-fi beats radio", "LO-FI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_GLOBAL_POP_FM("RADIO_GLOBAL_POP_FM", "193. Global Top 40 Pop FM", "International hits live radio streams", "WORLD FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_EDM_PARTY_FM("RADIO_EDM_PARTY_FM", "194. Club EDM & Dance Live FM", "24x7 DJ party & electronic radio", "PARTY FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_DE1("RADIO_MIRROR_DE1", "195. Radio Mirror DE1 Backup", "European Radio-Browser failover node", "MIRROR DE", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_NL1("RADIO_MIRROR_NL1", "196. Radio Mirror NL1 Backup", "Netherlands Radio-Browser failover node", "MIRROR NL", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_AT1("RADIO_MIRROR_AT1", "197. Radio Mirror AT1 Backup", "Austrian Radio-Browser failover node", "MIRROR AT", ApiProviderCategory.RADIO_LYRICS),
    CUSTOM_API("CUSTOM_API", "198. Custom Music Server API", "Connect your own Subsonic/REST song API", "CUSTOM", ApiProviderCategory.RADIO_LYRICS),
    CUSTOM_VIDEO_API("CUSTOM_VIDEO_API", "209. Custom Audio Mirror Endpoint", "User-configured external audio mirror", "CUSTOM", ApiProviderCategory.RADIO_LYRICS),
    ULTRA_5000_AUDIO_MESH("ULTRA_5000_AUDIO_MESH", "210. 500+ India & World Song Mesh", "Streams full-length original songs across 500+ India & global APIs", "500+ SONG", ApiProviderCategory.INDIA_MUSIC),
    SOUNDLOOP_HYBRID_ROUTER("SOUNDLOOP_HYBRID_ROUTER", "211. SoundLoop Parallel Aggregator", "Merges & verifies working HD Audio Song APIs", "AUDIO SYNC", ApiProviderCategory.RADIO_LYRICS),

    // 222..315: +94 India Bollywood, Regional, Label, Singer & Chart HD Full-Song APIs (120 INDIA_MUSIC total)
    SAAVN_MIRROR_5("SAAVN_MIRROR_5", "222. Saavn Mirror Sigma", "High-speed Saavn REST 320K AAC node", "320K", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_6("SAAVN_MIRROR_6", "223. Saavn Mirror Apex", "Low-latency India full song backup relay", "320K", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_7("SAAVN_MIRROR_7", "224. Saavn Edge Mumbai IN", "West India 320K AAC Bollywood relay", "320K IN", ApiProviderCategory.INDIA_MUSIC),
    SAAVN_MIRROR_8("SAAVN_MIRROR_8", "225. Saavn Edge Delhi IN", "North India 320K Hindi & Punjabi relay", "320K IN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TRENDING_TODAY("JIOSAAVN_TRENDING_TODAY", "226. JioSaavn India Viral 50", "Real-time viral & Instagram-trending India songs", "VIRAL 50", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_2025("JIOSAAVN_BOLLYWOOD_2025", "227. JioSaavn Bollywood 2025-26", "Latest theatrical Hindi film soundtracks", "NEW FILM", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_2010S("JIOSAAVN_BOLLYWOOD_2010S", "228. JioSaavn 2010s Modern Classics", "Aashiqui 2, Yeh Jawaani & Kabir Singh era", "2010S", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_2000S("JIOSAAVN_BOLLYWOOD_2000S", "229. JioSaavn 2000s Superhits", "DDLJ, Kal Ho Naa Ho, Veer-Zaara & Emraan era", "2000S", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_80S("JIOSAAVN_BOLLYWOOD_80S", "230. JioSaavn 80s Disco & Love", "Bappi Lahiri, RD Burman & 80s cinema gold", "80S GOLD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_70S("JIOSAAVN_BOLLYWOOD_70S", "231. JioSaavn 70s Retro Legends", "Kishore Kumar, Lata, Rafi & RD Burman gems", "70S GOLD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BOLLYWOOD_60S("JIOSAAVN_BOLLYWOOD_60S", "232. JioSaavn 50s-60s Black & White", "SD Burman, Mukesh, Shamshad Begum heritage", "HERITAGE", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TSERIES_HITS("JIOSAAVN_TSERIES_HITS", "233. T-Series Official Audio Vault", "Latest T-Series Bollywood & singles in 320K", "T-SERIES", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_YRF_MUSIC("JIOSAAVN_YRF_MUSIC", "234. YRF Music Soundtracks", "Yash Raj Films romantic & blockbuster OSTs", "YRF HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SONY_INDIA("JIOSAAVN_SONY_INDIA", "235. Sony Music India Official", "Sony Bollywood, South & Indie Pop catalog", "SONY IN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ZEE_MUSIC("JIOSAAVN_ZEE_MUSIC", "236. Zee Music Company Vault", "Zee film & singles Bollywood catalog", "ZEE HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TIPS_OFFICIAL("JIOSAAVN_TIPS_OFFICIAL", "237. Tips Official Film Catalog", "90s-2020s Tips evergreen Hindi soundtracks", "TIPS HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SAREGAMA_CARVAAN("JIOSAAVN_SAREGAMA_CARVAAN", "238. Saregama Carvaan Archive", "Original restored Bollywood & ghazal masters", "CARVAAN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ARIJIT_SINGH("JIOSAAVN_ARIJIT_SINGH", "239. Arijit Singh Complete HD", "All Arijit Singh Bollywood & soulful hits", "ARIJIT", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SHREYA_GHOSHAL("JIOSAAVN_SHREYA_GHOSHAL", "240. Shreya Ghoshal Vault", "Shreya Ghoshal Hindi & regional melodies", "SHREYA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ATIF_ASLAM("JIOSAAVN_ATIF_ASLAM", "241. Atif Aslam Classics HD", "Tere Sang Yaara, Jeene Laga Hoon & unplugged", "ATIF", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_JUBIN_NAUTIYAL("JIOSAAVN_JUBIN_NAUTIYAL", "242. Jubin Nautiyal Hits", "Tum Hi Aana, Lut Gaye & romantic ballads", "JUBIN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_VISHAL_MISHRA("JIOSAAVN_VISHAL_MISHRA", "243. Vishal Mishra Originals", "Pehle Bhi Main, Kaise Hua & acoustic singles", "VISHAL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ARMAAN_MALIK("JIOSAAVN_ARMAAN_MALIK", "244. Armaan Malik Melodies", "Bol Do Na Zara, Main Rahoon Ya Rahoon & pop", "ARMAAN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_DARSHAN_RAVAL("JIOSAAVN_DARSHAN_RAVAL", "245. Darshan Raval Indie Pop", "Tera Zikr, Chogada & monsoon indie hits", "DARSHAN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SONU_NIGAM("JIOSAAVN_SONU_NIGAM", "246. Sonu Nigam Evergreen", "Kal Ho Naa Ho, Abhi Mujh Mein Kahin & gold", "SONU HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KK_TRIBUTE("JIOSAAVN_KK_TRIBUTE", "247. KK Krishnakumar Forever", "Zara Sa, Tu Hi Meri Shab Hai & rock ballads", "KK GOLD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MOHIT_CHAUHAN("JIOSAAVN_MOHIT_CHAUHAN", "248. Mohit Chauhan Acoustic", "Rockstar, Tum Se Hi & Silk Route classics", "MOHIT", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_PRITAM_MIX("JIOSAAVN_PRITAM_MIX", "249. Pritam Chakraborty OST", "Ae Dil Hai Mushkil, Barfi & Yeh Jawaani", "PRITAM", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_AR_RAHMAN_HINDI("JIOSAAVN_AR_RAHMAN_HINDI", "250. A.R. Rahman Hindi Masters", "Rockstar, Dil Se, Rang De Basanti & Roja", "RAHMAN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MITHUN_LOVE("JIOSAAVN_MITHUN_LOVE", "251. Mithoon Soulful Hindi", "Tum Hi Ho, Sanam Re & Anwar deep melodies", "MITHOON", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SACHET_PARAMPARA("JIOSAAVN_SACHET_PARAMPARA", "252. Sachet-Parampara Duo", "Bekhayali, Maiyya Mainu & viral duets", "SACHET", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KUMAR_SANU("JIOSAAVN_KUMAR_SANU", "253. Kumar Sanu 90s Vault", "Aashiqui, Baazigar, Saajan & Nadeem-Shravan", "SANU 90S", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_UDIT_ALKA("JIOSAAVN_UDIT_ALKA", "254. Udit Narayan & Alka Duets", "90s Bollywood superhit romantic duets", "DUETS", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KISHORE_KUMAR("JIOSAAVN_KISHORE_KUMAR", "255. Kishore Kumar Golden 50", "Pal Pal Dil Ke Paas, Mere Sapno Ki Rani", "KISHORE", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MOHD_RAFI("JIOSAAVN_MOHD_RAFI", "256. Mohammed Rafi Evergreen", "Kya Hua Tera Wada, Likhe Jo Khat Tujhe", "RAFI HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_LATA_ASHA("JIOSAAVN_LATA_ASHA", "257. Lata & Asha Timeless", "Lag Ja Gale, Chura Liya & evergreen vocals", "LEGENDS", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_JAGJIT_GHAZAL("JIOSAAVN_JAGJIT_GHAZAL", "258. Jagjit Singh Ghazals", "Hothon Se Chhu Lo Tum & late night ghazals", "GHAZAL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_DILJIT_DOSANJH("JIOSAAVN_DILJIT_DOSANJH", "259. Diljit Dosanjh Punjabi", "Lover, Born To Shine, Do You Know & G.O.A.T.", "DILJIT", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KARAN_AUJLA("JIOSAAVN_KARAN_AUJLA", "260. Karan Aujla Punjabi Flow", "Softly, Tauba Tauba, Making Memories & hits", "AUJLA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SIDHU_MOOSE("JIOSAAVN_SIDHU_MOOSE", "261. Sidhu Moose Wala Vault", "295, So High, The Last Ride & Punjabi legends", "MOOSE", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_AP_DHILLON("JIOSAAVN_AP_DHILLON", "262. AP Dhillon & Gurinder Gill", "Excuses, Brown Munde, With You & Insane", "AP/GG", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SHUBH_BEATS("JIOSAAVN_SHUBH_BEATS", "263. Shubh Worldwide Punjabi", "Cheques, Still Rollin, One Love & King Shit", "SHUBH", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_GURU_RANDHAWA("JIOSAAVN_GURU_RANDHAWA", "264. Guru Randhawa Dance Hits", "Lahore, High Rated Gabru, Suit Suit & pop", "GURU", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_B_PRAAK("JIOSAAVN_B_PRAAK", "265. B Praak & Jaani Emotional", "Filhall, Mann Bharryaa, Teri Mitti & sad", "B PRAAK", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BADSHAH_RAP("JIOSAAVN_BADSHAH_RAP", "266. Badshah Party & Desi Rap", "Jugnu, Kar Gayi Chull, Genda Phool & club", "BADSHAH", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_HONEY_SINGH("JIOSAAVN_HONEY_SINGH", "267. Yo Yo Honey Singh Classics", "Blue Eyes, Desi Kalakaar, Millionaire hits", "YO YO", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_NEHA_KAKKAR("JIOSAAVN_NEHA_KAKKAR", "268. Neha Kakkar Dance Floor", "Kala Chashma, Dilbar, Aankh Marey & sangeet", "NEHA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_DIVINE_HIPHOP("JIOSAAVN_DIVINE_HIPHOP", "269. Divine, Raftaar & Kr\$na", "Desi Hip-Hop, Gully Boy & underground bars", "DESI RAP", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_INDIE_INDIA("JIOSAAVN_INDIE_INDIA", "270. Anuv Jain, Prateek & Ritviz", "Husn, Jo Tum Mere Ho, Kasoor & Hindi Indie", "INDIE IN", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_COKE_STUDIO("JIOSAAVN_COKE_STUDIO", "271. Coke Studio India & Bharat", "Live unplugged folk-fusion masterpieces", "COKE ST", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MTV_UNPLUGGED("JIOSAAVN_MTV_UNPLUGGED", "272. MTV Unplugged Bollywood", "Acoustic studio versions by top vocalists", "UNPLUGGED", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_WEDDING_SANGEET("JIOSAAVN_WEDDING_SANGEET", "273. Indian Wedding & Sangeet", "Mehendi, Baraat, Haldi & non-stop dhol hits", "WEDDING", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_GYM_WORKOUT("JIOSAAVN_GYM_WORKOUT", "274. Bollywood Gym & Workout", "High-BPM Indian cardio & motivation anthems", "WORKOUT", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_LONG_DRIVE("JIOSAAVN_LONG_DRIVE", "275. Highway Long Drive Hindi", "Night cruiser romantic & chill road trip mix", "DRIVE HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MONSOON_RAIN("JIOSAAVN_MONSOON_RAIN", "276. Barsaat & Monsoon Melodies", "Rainy evening Bollywood romantic classics", "MONSOON", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SAD_HEARTBREAK("JIOSAAVN_SAD_HEARTBREAK", "277. Dard & Heartbreak Vault", "Emotional Hindi breakup & soulful ballads", "SAD HITS", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_PATRIOTIC_INDIA("JIOSAAVN_PATRIOTIC_INDIA", "278. Deshbhakti & Jai Hind", "Maa Tujhe Salaam, Teri Mitti & patriotic", "INDIA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_HINDUSTANI_CLASSICAL("JIOSAAVN_HINDUSTANI_CLASSICAL", "279. Hindustani Raga & Sitar", "Pt. Ravi Shankar, Zakir Hussain & Khayal", "CLASSICAL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CARNATIC_CLASSICAL("JIOSAAVN_CARNATIC_CLASSICAL", "280. Carnatic Vocal & Veena", "MS Subbulakshmi, Yesudas & South classical", "CARNATIC", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_QAWWALI_LIVE("JIOSAAVN_QAWWALI_LIVE", "281. Nusrat & Sabri Qawwali", "Kun Faya Kun, Tajdar-e-Haram & Sufi nights", "QAWWALI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KASHMIRI_DOGRI("JIOSAAVN_KASHMIRI_DOGRI", "282. Kashmiri & Pahadi Folk", "Himachali, Garhwali & Kashmiri mountain songs", "PAHADI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MAITHILI_VIDEHA("JIOSAAVN_MAITHILI_VIDEHA", "283. Maithili Lokgeet & Vivah", "Maithili Thakur, Mithila folk & festive songs", "MAITHILI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KONKANI_GOA("JIOSAAVN_KONKANI_GOA", "284. Konkani & Goa Vibes", "Goan coastal melodies & Konkani classics", "KONKANI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MANIPURI_NE("JIOSAAVN_MANIPURI_NE", "285. North-East Indie & Folk", "Shillong rock, Manipuri & Naga indie vocals", "NE INDIA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SINDHI_KUTCHI("JIOSAAVN_SINDHI_KUTCHI", "286. Sindhi & Kutchi Heritage", "Sindhi Jhulelal folk & Kutchi acoustic gems", "SINDHI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_TULU_COASTAL("JIOSAAVN_TULU_COASTAL", "287. Tulu & Mangalore Coastal", "Coastal Karnataka folk, Yakshagana & cinema", "TULU", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ANIRUDH_TAMIL("JIOSAAVN_ANIRUDH_TAMIL", "288. Anirudh Ravichander Tamil", "Leo, Jailer, Vikram & Kollywood chartbusters", "ANIRUDH", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ILAIYARAAJA_GOLD("JIOSAAVN_ILAIYARAAJA_GOLD", "289. Ilaiyaraaja Symphony", "Maestro 80s-90s Tamil & Telugu classics", "MAESTRO", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SID_SRIRAM_SOUTH("JIOSAAVN_SID_SRIRAM_SOUTH", "290. Sid Sriram South Romance", "Inkem Inkem, Samajavaragamana & soul hits", "SID SRIRAM", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_THAMAN_DSP("JIOSAAVN_THAMAN_DSP", "291. Thaman S & Devi Sri Prasad", "Pushpa, Ala Vaikunthapurramuloo & mass beats", "TOLLYWOOD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MALAYALAM_NEW("JIOSAAVN_MALAYALAM_NEW", "292. Sushin Shyam & Vineeth", "Aavesham, Premalu & Manjummel Boys OSTs", "MOLLYWOOD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_KANNADA_SANDALWOOD("JIOSAAVN_KANNADA_SANDALWOOD", "293. Ravi Basrur & Ajaneesh", "KGF, Kantara, SSE & Sandalwood blockbusters", "KANNADA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MARATHI_AJAY_ATUL("JIOSAAVN_MARATHI_AJAY_ATUL", "294. Ajay-Atul Marathi Pride", "Sairat, Natrang, Zingaat & devotional abhang", "AJAY-ATUL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_BANGLA_RABINDRA("JIOSAAVN_BANGLA_RABINDRA", "295. Bangla Rock & Rabindra", "Fossils, Anjan Dutt, Monali & Puja specials", "BANGLA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_GUJARATI_GARBA_DJ("JIOSAAVN_GUJARATI_GARBA_DJ", "296. Navratri Garba & Dandiya", "Non-stop Dakla, Khalasi & Gujarati folk", "GARBA HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_PAWAN_KHESARI("JIOSAAVN_PAWAN_KHESARI", "297. Pawan Singh & Khesari Lal", "Direct Bhojpuri stage & film superhits", "BHOJPURI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SHILPI_NEELKAMAL("JIOSAAVN_SHILPI_NEELKAMAL", "298. Shilpi Raj & Neelkamal", "Latest Bhojpuri duets & viral lokgeet", "LOKGEET", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_MASOOM_RENUKA("JIOSAAVN_MASOOM_RENUKA", "299. Masoom Sharma & Renuka", "Latest Haryanvi DJ & Desi Jaat anthems", "HARYANVI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_HINDI_50("JIOSAAVN_CHART_HINDI_50", "300. JioSaavn Weekly Hindi Top 50", "Official synced chart playlist #1134543272", "TOP 50 HI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_ROMANCE_50("JIOSAAVN_CHART_ROMANCE_50", "301. JioSaavn Love Top 50", "Official synced romance chart #946682072", "TOP 50 ♥", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_PUNJABI_50("JIOSAAVN_CHART_PUNJABI_50", "302. JioSaavn Punjabi Top 50", "Official synced Punjabi chart #158225777", "TOP 50 PA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_RETRO_50("JIOSAAVN_CHART_RETRO_50", "303. JioSaavn Retro Evergreen 50", "Official synced retro Hindi classics #49", "TOP 50 90S", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_BHOJPURI_50("JIOSAAVN_CHART_BHOJPURI_50", "304. JioSaavn Bhojpuri Top 50", "Trending Bhojpuri chart playlist feed", "TOP 50 BJ", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_TAMIL_50("JIOSAAVN_CHART_TAMIL_50", "305. JioSaavn Tamil Top 50", "Chennai Kollywood top 50 chart feed", "TOP 50 TA", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_TELUGU_50("JIOSAAVN_CHART_TELUGU_50", "306. JioSaavn Telugu Top 50", "Hyderabad Tollywood top 50 chart feed", "TOP 50 TE", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_CHART_DEVOTIONAL("JIOSAAVN_CHART_DEVOTIONAL", "307. JioSaavn Bhakti Top 50", "Morning aarti, Hanuman Chalisa & bhajans", "TOP BHAKTI", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_EDM_BOLLYWOOD("JIOSAAVN_EDM_BOLLYWOOD", "308. Bollywood Club Mashup HD", "DJ Chetas, Lijo George & club remixes", "CLUB MIX", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_LOFI_BOLLYWOOD("JIOSAAVN_LOFI_BOLLYWOOD", "309. Bollywood Midnight Lo-Fi", "320K slowed + reverb Hindi study & chill", "LOFI HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_SPEED_RECORDS("JIOSAAVN_SPEED_RECORDS", "310. Speed Records Punjabi", "Official Punjabi video-synced audio catalog", "SPEED HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_WHITE_HILL("JIOSAAVN_WHITE_HILL", "311. White Hill Music Vault", "Punjabi & Haryanvi studio singles", "WHITE HILL", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_DESI_MUSIC_FACTORY("JIOSAAVN_DESI_MUSIC_FACTORY", "312. Desi Music Factory", "Tony Kakkar, Neha Kakkar & pop hits", "DMF HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_THINK_MUSIC("JIOSAAVN_THINK_MUSIC", "313. Think Music South India", "Tamil & Malayalam official soundtracks", "THINK HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_ADITYA_MUSIC("JIOSAAVN_ADITYA_MUSIC", "314. Aditya Music Tollywood", "Classic & modern Telugu movie audio", "ADITYA HD", ApiProviderCategory.INDIA_MUSIC),
    JIOSAAVN_LAHARI_MUSIC("JIOSAAVN_LAHARI_MUSIC", "315. Lahari Music South Vault", "Kannada, Telugu & Tamil heritage OSTs", "LAHARI HD", ApiProviderCategory.INDIA_MUSIC),

    // 316..355: +40 HD Video, Piped, Invidious, Cobalt & Apple MV APIs (140 HD_VIDEO total)
    PIPED_NODE_21("PIPED_NODE_21", "316. Piped Kavin Libre Node", "Zero-throttling 1080p MP4 & HLS node", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_NODE_22("PIPED_NODE_22", "317. Piped Europe Edge S1", "Fast European adaptive 1080p stream node", "1080P HD", ApiProviderCategory.HD_VIDEO),
    PIPED_NODE_23("PIPED_NODE_23", "318. Piped India Mumbai Mirror", "Low-ping Indian ISP bypass video relay", "IN 1080P", ApiProviderCategory.HD_VIDEO),
    PIPED_NODE_24("PIPED_NODE_24", "319. Piped Singapore Asia Edge", "South-Asia CDN adaptive HLS video node", "SG 1080P", ApiProviderCategory.HD_VIDEO),
    PIPED_NODE_25("PIPED_NODE_25", "320. Piped Frankfurt Fiber", "High-bandwidth 1080p/720p MV failover", "DE 1080P", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NODE_21("INVIDIOUS_NODE_21", "321. Invidious EU Proxy S2", "Local MP4 proxy avoiding CDN IP locks", "PROXY MP4", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NODE_22("INVIDIOUS_NODE_22", "322. Invidious Asia Relay S3", "Optimized H.264 720p/1080p Asia mirror", "720P MP4", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NODE_23("INVIDIOUS_NODE_23", "323. Invidious US East Mirror", "Multi-format muxed & adaptive relay", "1080P HD", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NODE_24("INVIDIOUS_NODE_24", "324. Invidious Canada Mirror", "Backup lossless AAC + AVC video node", "AVC+AAC", ApiProviderCategory.HD_VIDEO),
    INVIDIOUS_NODE_25("INVIDIOUS_NODE_25", "325. Invidious Tokyo Edge", "Fast Pacific adaptive HLS video node", "HLS 1080", ApiProviderCategory.HD_VIDEO),
    COBALT_NODE_3("COBALT_NODE_3", "326. Cobalt Hyper Tunnel EU", "Direct non-throttled H.264 1080p stream", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    COBALT_NODE_4("COBALT_NODE_4", "327. Cobalt Hyper Tunnel SG", "Low-latency Asia mobile carrier tunnel", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_ANDROID_VR_2("YT_INNERTUBE_ANDROID_VR_2", "328. InnerTube VR High-FPS", "60fps H.264 + AAC official video resolver", "60FPS HD", ApiProviderCategory.HD_VIDEO),
    YT_INNERTUBE_IOS_2("YT_INNERTUBE_IOS_2", "329. InnerTube iOS HLS Pro", "Master playlist ABR 360p-1080p switcher", "ABR HLS", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_OFFICIAL_T_SERIES("DAILYMOTION_OFFICIAL_T_SERIES", "330. Dailymotion T-Series Official", "Verified T-Series Bollywood 1080p clips", "T-SERIES", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_SONY_INDIA("DAILYMOTION_SONY_INDIA", "331. Dailymotion Sony Music IN", "Sony India official Hindi & Tamil MVs", "SONY MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_ZEE_MUSIC("DAILYMOTION_ZEE_MUSIC", "332. Dailymotion Zee Music HD", "Zee Music official Bollywood MVs", "ZEE MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_YRF_FILMS("DAILYMOTION_YRF_FILMS", "333. Dailymotion YRF Films", "Yash Raj Films theatrical video songs", "YRF MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_TIPS_OFFICIAL("DAILYMOTION_TIPS_OFFICIAL", "334. Dailymotion Tips Official", "90s-2020s Tips evergreen Hindi videos", "TIPS MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_EROS_NOW("DAILYMOTION_EROS_NOW", "335. Dailymotion Eros Now MV", "Classic Bollywood movie song HD archive", "EROS MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_SAREEGAMA_VID("DAILYMOTION_SAREEGAMA_VID", "336. Dailymotion Saregama Video", "Restored retro & classical Indian videos", "RETRO MV", ApiProviderCategory.HD_VIDEO),
    DAILYMOTION_SPEED_RECORDS("DAILYMOTION_SPEED_RECORDS", "337. Dailymotion Speed Punjabi", "Verified Punjabi & Haryanvi official MVs", "PUNJABI MV", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_NODE_8("PEERTUBE_NODE_8", "338. PeerTube Kolektiva Video", "Federated indie acoustic & live HD node", "HD MP4", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_NODE_9("PEERTUBE_NODE_9", "339. PeerTube Tilvids Music", "Direct HLS 1080p creator concert clips", "HLS HD", ApiProviderCategory.HD_VIDEO),
    PEERTUBE_NODE_10("PEERTUBE_NODE_10", "340. PeerTube Fediverse Live", "Cross-instance open music video search", "FEDIVERSE", ApiProviderCategory.HD_VIDEO),
    ODYSEE_CDN_NODE_2("ODYSEE_CDN_NODE_2", "341. Odysee Europe CDN", "Unthrottled direct MP4 music video CDN", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    ODYSEE_CDN_NODE_3("ODYSEE_CDN_NODE_3", "342. Odysee Asia CDN", "Low-latency regional music clip mirror", "1080P MP4", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_DE("APPLE_MV_DE", "343. Apple Official Videos DE", "German & European M4V music video catalog", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_FR("APPLE_MV_FR", "344. Apple Official Videos FR", "French & Mediterranean official MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_JP("APPLE_MV_JP", "345. Apple Official Videos JP", "J-Pop & anime theme official MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_KR("APPLE_MV_KR", "346. Apple Official Videos KR", "K-Pop 1080p dance & performance MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_BR("APPLE_MV_BR", "347. Apple Official Videos BR", "Brazil & Latin official M4V video hits", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_MX("APPLE_MV_MX", "348. Apple Official Videos MX", "Latin urban & Spanish official MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_SG("APPLE_MV_SG", "349. Apple Official Videos SG", "Southeast Asia Hindi, Tamil & Pop MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    APPLE_MV_MY("APPLE_MV_MY", "350. Apple Official Videos MY", "Malaysia Tamil & Hindi official MVs", "APPLE MV", ApiProviderCategory.HD_VIDEO),
    ARCHIVE_CONCERT_HD_2("ARCHIVE_CONCERT_HD_2", "351. Archive Symphony Video", "Full HD orchestral & stage concerts", "CONCERT", ApiProviderCategory.HD_VIDEO),
    VIDEO_HLS_ADAPTIVE_TURBO("VIDEO_HLS_ADAPTIVE_TURBO", "352. Adaptive ABR 4G/5G Engine", "Switches 1080p->720p->480p without pausing", "ZERO STALL", ApiProviderCategory.HD_VIDEO),
    VIDEO_720P_DATA_SAVER_HD("VIDEO_720P_DATA_SAVER_HD", "353. Smooth 720p H.264 Guard", "Fallback H.264 stream for all budget phones", "H.264 SAFE", ApiProviderCategory.HD_VIDEO),
    VIDEO_HARDWARE_DECODER_SYNC("VIDEO_HARDWARE_DECODER_SYNC", "354. OEM Hardware Codec Bridge", "Auto-recovers Snapdragon/MediaTek decoders", "CODEC SYNC", ApiProviderCategory.HD_VIDEO),
    VIDEO_OFFICIAL_CHANNEL_GUARD("VIDEO_OFFICIAL_CHANNEL_GUARD", "355. First-Upload Channel Verifier", "Prioritizes original official artist channel", "VERIFIED", ApiProviderCategory.HD_VIDEO),

    // 356..425: +70 Global Audio, Charts & Metadata APIs (140 GLOBAL_MUSIC total)
    APPLE_IT("APPLE_IT", "356. Apple Music Italy", "Italian pop, classical & Mediterranean hits", "ITALY", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_ES("APPLE_ES", "357. Apple Music Spain", "Spanish pop, flamenco & Latin charts", "SPAIN", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_BR("APPLE_BR", "358. Apple Music Brazil", "Bossa nova, funk carioca & Sertanejo hits", "BRAZIL", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_MX("APPLE_MX", "359. Apple Music Mexico", "Latin urban, mariachi & corridos charts", "MEXICO", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_NL("APPLE_NL", "360. Apple Music Netherlands", "Dutch EDM, trance & Amsterdam club hits", "NL EDM", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_SE("APPLE_SE", "361. Apple Music Sweden", "Scandinavian pop & electronic producers", "SWEDEN", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_NO("APPLE_NO", "362. Apple Music Norway", "Alan Walker, Kygo & Nordic chill catalog", "NORWAY", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_CH("APPLE_CH", "363. Apple Music Switzerland", "Alpine pop, classical & German/French", "SWISS", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_AT("APPLE_AT", "364. Apple Music Austria", "Vienna classical & European dance charts", "AUSTRIA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_ID("APPLE_ID", "365. Apple Music Indonesia", "Indonesian pop, indie & Javanese charts", "INDONESIA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_TH("APPLE_TH", "366. Apple Music Thailand", "T-Pop, Asian ballads & chillwave hits", "THAILAND", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_PH("APPLE_PH", "367. Apple Music Philippines", "OPM love songs, acoustic & global pop", "OPM/PH", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_VN("APPLE_VN", "368. Apple Music Vietnam", "V-Pop & Southeast Asian chill melodies", "VIETNAM", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_ZA("APPLE_ZA", "369. Apple Music South Africa", "Amapiano, Afro-house & soulful vocals", "AMAPIANO", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_NG("APPLE_NG", "370. Apple Music Nigeria", "Burna Boy, Wizkid, Rema & Afrobeats charts", "AFROBEATS", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_EG("APPLE_EG", "371. Apple Music Egypt", "Arabic pop, Amr Diab & classical oud", "ARABIC", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_SA("APPLE_SA", "372. Apple Music Saudi Arabia", "Khaleeji, Desi diaspora & Middle East top", "KSA", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_TR("APPLE_TR", "373. Apple Music Turkey", "Turkish pop, Anatolian rock & deep house", "TURKEY", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_NZ("APPLE_NZ", "374. Apple Music New Zealand", "Oceania indie, Lorde & Pacific pop", "NZ", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_IE("APPLE_IE", "375. Apple Music Ireland", "Celtic folk, U2 & Irish acoustic rock", "IRELAND", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_DE("APPLE_RSS_DE", "376. Apple Top 50 Germany RSS", "Live daily German chart feed", "TOP 50 DE", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_FR("APPLE_RSS_FR", "377. Apple Top 50 France RSS", "Live daily French chart feed", "TOP 50 FR", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_BR("APPLE_RSS_BR", "378. Apple Top 50 Brazil RSS", "Live daily Brazil viral chart feed", "TOP 50 BR", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_MX("APPLE_RSS_MX", "379. Apple Top 50 Mexico RSS", "Live daily Mexico most-played chart", "TOP 50 MX", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_ES("APPLE_RSS_ES", "380. Apple Top 50 Spain RSS", "Live daily Spain most-played chart", "TOP 50 ES", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_IT("APPLE_RSS_IT", "381. Apple Top 50 Italy RSS", "Live daily Italy most-played chart", "TOP 50 IT", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_ID("APPLE_RSS_ID", "382. Apple Top 50 Indonesia RSS", "Live daily Indonesia trending chart", "TOP 50 ID", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_TH("APPLE_RSS_TH", "383. Apple Top 50 Thailand RSS", "Live daily Thailand trending chart", "TOP 50 TH", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_PH("APPLE_RSS_PH", "384. Apple Top 50 Philippines RSS", "Live daily Manila trending chart", "TOP 50 PH", ApiProviderCategory.GLOBAL_MUSIC),
    APPLE_RSS_NG("APPLE_RSS_NG", "385. Apple Top 50 Nigeria RSS", "Live daily Afrobeats trending chart", "TOP 50 NG", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_LATIN_GENRE("DEEZER_LATIN_GENRE", "386. Deezer Latin & Reggaeton", "Despacito, Bad Bunny, Shakira & salsa", "LATIN", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_RNB_SOUL("DEEZER_RNB_SOUL", "387. Deezer R&B & Neo-Soul", "Smooth Weeknd, SZA & classic Motown", "R&B SOUL", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ROCK_ALT("DEEZER_ROCK_ALT", "388. Deezer Rock & Alternative", "Classic rock, Coldplay, Linkin Park & indie", "ROCK HD", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_JAZZ_BLUES("DEEZER_JAZZ_BLUES", "389. Deezer Jazz & Blues Lounge", "Late night saxophone, blues & piano", "JAZZ", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_CLASSICAL_HD("DEEZER_CLASSICAL_HD", "390. Deezer Symphony Classical", "Mozart, Beethoven, Hans Zimmer scores", "CLASSICAL", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_LOFI_BEATS("DEEZER_LOFI_BEATS", "391. Deezer Study Lo-Fi Focus", "Curated chillhop & late-night beats", "LO-FI", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_KPOP_CHART("DEEZER_KPOP_CHART", "392. Deezer K-Pop Global 50", "BTS, BLACKPINK, Stray Kids & NewJeans", "K-POP", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_AFRICAN_AFROBEATS("DEEZER_AFRICAN_AFROBEATS", "393. Deezer Afrobeats Global", "Amapiano & West African dance hits", "AFRO", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_ARABIC_SUFI("DEEZER_ARABIC_SUFI", "394. Deezer Arabic & Orient", "Middle Eastern modern pop & classical", "ARABIC", ApiProviderCategory.GLOBAL_MUSIC),
    DEEZER_WORKOUT_ENERGY("DEEZER_WORKOUT_ENERGY", "395. Deezer Cardio Workout Mix", "High-tempo 135+ BPM fitness tracks", "FITNESS", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_AMBIENT("JAMENDO_AMBIENT", "396. Jamendo Deep Ambient", "320K full-length meditation soundscapes", "AMBIENT", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_CHILLOUT("JAMENDO_CHILLOUT", "397. Jamendo Chillout Lounge", "Downtempo chill & sunset vocal tracks", "CHILLOUT", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_SYNTHWAVE("JAMENDO_SYNTHWAVE", "398. Jamendo Synthwave 80s", "Retrowave, cyber & night-drive masters", "SYNTH", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_WORLD_FOLK("JAMENDO_WORLD_FOLK", "399. Jamendo World Ethnic Folk", "Cross-cultural acoustic world recordings", "WORLD", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_CLASSICAL("JAMENDO_CLASSICAL", "400. Jamendo Piano & Strings", "Full-length neoclassical piano solos", "PIANO", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_METAL_ALT("JAMENDO_METAL_ALT", "401. Jamendo Hard Rock & Metal", "High-energy guitar riffs & indie rock", "ROCK", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_SOUNDTRACK("JAMENDO_SOUNDTRACK", "402. Jamendo Cinema Soundtracks", "Epic orchestral film & trailer scores", "OST 320K", ApiProviderCategory.GLOBAL_MUSIC),
    JAMENDO_NEW_RELEASES("JAMENDO_NEW_RELEASES", "403. Jamendo Daily New Tracks", "Freshly published full Creative Commons audio", "NEW 320K", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_MIRROR_DP1("AUDIUS_MIRROR_DP1", "404. Audius Discovery Node 1", "Decentralized full-song master failover", "DP1 HD", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_MIRROR_DP2("AUDIUS_MIRROR_DP2", "405. Audius Discovery Node 2", "Backup Audius high-uptime audio gateway", "DP2 HD", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_MIRROR_DP3("AUDIUS_MIRROR_DP3", "406. Audius Discovery Node 3", "Low-latency third Audius audio mirror", "DP3 HD", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_DRUM_BASS("AUDIUS_DRUM_BASS", "407. Audius Drum & Bass Club", "174 BPM liquid DnB & rave cuts", "DNB", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_HOUSE_TECHNO("AUDIUS_HOUSE_TECHNO", "408. Audius House & Techno", "Deep house, melodic techno & DJ sets", "HOUSE", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_CHILLWAVE("AUDIUS_CHILLWAVE", "409. Audius Chillwave & Dream", "Dream pop, vaporwave & relaxing beats", "DREAM", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_LATIN_URBAN("AUDIUS_LATIN_URBAN", "410. Audius Latin & Reggaeton", "Full-length Latin electronic remixes", "LATIN", ApiProviderCategory.GLOBAL_MUSIC),
    AUDIUS_AFRO_FUSION("AUDIUS_AFRO_FUSION", "411. Audius Afro-House Fusion", "Global Afro-tech & percussion grooves", "AFRO", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_FLAC_MASTERS("ARCHIVE_FLAC_MASTERS", "412. Archive 24-Bit Studio FLAC", "Uncompressed studio audio preservation", "24B FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_JAZZ_SESSIONS("ARCHIVE_JAZZ_SESSIONS", "413. Archive Golden Jazz Vault", "Classic swing, bebop & live jazz clubs", "JAZZ FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_CLASSICAL_SYMPHONY("ARCHIVE_CLASSICAL_SYMPHONY", "414. Archive Orchestra Hall", "Full symphony & opera lossless streams", "SYMPHONY", ApiProviderCategory.GLOBAL_MUSIC),
    ARCHIVE_WORLD_HERITAGE("ARCHIVE_WORLD_HERITAGE", "415. Archive World Folk Masters", "Ethnomusicology & rare vocal recordings", "HERITAGE", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ_COVER_ART_2("MUSICBRAINZ_COVER_ART_2", "416. Cover Art Archive 1200px", "Ultra-crisp vinyl & album front sleeves", "ART 1200", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ_ISRC_LOOKUP("MUSICBRAINZ_ISRC_LOOKUP", "417. MusicBrainz ISRC Matcher", "Cross-matches exact studio recordings globally", "ISRC DB", ApiProviderCategory.GLOBAL_MUSIC),
    MUSICBRAINZ_LABEL_INDEX("MUSICBRAINZ_LABEL_INDEX", "418. MusicBrainz Label Graph", "Links albums to official record labels", "LABELS", ApiProviderCategory.GLOBAL_MUSIC),
    LISTENBRAINZ_FRESH_GLOBAL("LISTENBRAINZ_FRESH_GLOBAL", "419. ListenBrainz Weekly Radar", "Weekly global indie & chart radar", "RADAR", ApiProviderCategory.GLOBAL_MUSIC),
    LISTENBRAINZ_SIMILAR_TRACKS("LISTENBRAINZ_SIMILAR_TRACKS", "420. ListenBrainz Auto-Queue AI", "Finds next matching tracks automatically", "SIMILAR", ApiProviderCategory.GLOBAL_MUSIC),
    OPENWHYD_CHILL_INDIE("OPENWHYD_CHILL_INDIE", "421. OpenWhyd Chill Playlists", "Hand-picked community acoustic mixes", "CHILL", ApiProviderCategory.GLOBAL_MUSIC),
    OPENWHYD_HIPHOP_MIX("OPENWHYD_HIPHOP_MIX", "422. OpenWhyd Hip-Hop Vault", "Curated boom-bap, trap & rap playlists", "RAP MIX", ApiProviderCategory.GLOBAL_MUSIC),
    THEAUDIODB_DISCOGRAPHY("THEAUDIODB_DISCOGRAPHY", "423. TheAudioDB Album Bio", "Complete artist bio & release year lookup", "BIO DB", ApiProviderCategory.GLOBAL_MUSIC),
    WIKIMEDIA_FLAC_ARCHIVE("WIKIMEDIA_FLAC_ARCHIVE", "424. Wikimedia OGG/FLAC Vault", "Open-licensed classical & vocal tracks", "OPEN FLAC", ApiProviderCategory.GLOBAL_MUSIC),
    INTERNET_ARCHIVE_WORLD_VOCALS("INTERNET_ARCHIVE_WORLD_VOCALS", "425. Archive Open Vocal Masters", "Multi-language public vocal recordings", "VOCAL", ApiProviderCategory.GLOBAL_MUSIC),

    // 426..500: +75 Radio, Lyrics, Subtitles & Carrier Anti-Drop Engines (100 RADIO_LYRICS total -> 500 GRAND TOTAL)
    RADIO_MIRROR_FR1("RADIO_MIRROR_FR1", "426. Radio Mirror FR1 France", "French Radio-Browser high-uptime mirror", "MIRROR FR", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_US1("RADIO_MIRROR_US1", "427. Radio Mirror US1 East", "North America Radio-Browser failover node", "MIRROR US", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_ES1("RADIO_MIRROR_ES1", "428. Radio Mirror ES1 Spain", "European Radio-Browser Spanish backup node", "MIRROR ES", ApiProviderCategory.RADIO_LYRICS),
    RADIO_HINDI_CLASSIC_24X7("RADIO_HINDI_CLASSIC_24X7", "429. Hindi Evergreen 24x7 FM", "Lata, Rafi, Kishore & Mukesh all-day radio", "CLASSIC FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BOLLYWOOD_ROMANCE_FM("RADIO_BOLLYWOOD_ROMANCE_FM", "430. Ishq Romantic Hindi FM", "Non-stop Bollywood love songs radio", "LOVE FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_HINDI_NEWS_INDIE_FM("RADIO_HINDI_NEWS_INDIE_FM", "431. India Indie & Pop Live FM", "24x7 Indian independent singer radio", "INDIE FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MARATHI_FM("RADIO_MARATHI_FM", "432. Marathi Pune & Mumbai FM", "Live Marathi bhavgeet, lavani & hits FM", "MARATHI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BENGALI_FM("RADIO_BENGALI_FM", "433. Kolkata Bangla Live FM", "Rabindra Sangeet & Bengali film radio", "BANGLA FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_GUJARATI_FM("RADIO_GUJARATI_FM", "434. Ahmedabad Garba & Sugam FM", "24x7 Gujarati folk & garba live radio", "GUJARAT FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_KANNADA_FM("RADIO_KANNADA_FM", "435. Bengaluru Kannada Live FM", "Sandalwood film songs & old Kannada FM", "KANNADA FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MALAYALAM_FM("RADIO_MALAYALAM_FM", "436. Kochi Malayalam Live FM", "Kerala film melodies & Yesudas radio", "KERALA FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_TELUGU_FM("RADIO_TELUGU_FM", "437. Hyderabad Tollywood Live FM", "24x7 Telugu superhit movie radio", "TELUGU FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_TAMIL_FM("RADIO_TAMIL_FM", "438. Chennai Kollywood Live FM", "Ilaiyaraaja, Rahman & Anirudh 24x7 FM", "TAMIL FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_HARYANVI_FM("RADIO_HARYANVI_FM", "439. Rohtak Haryanvi Hits FM", "24x7 Haryanvi & Desi beat live radio", "HARYANVI", ApiProviderCategory.RADIO_LYRICS),
    RADIO_RAJASTHANI_FM("RADIO_RAJASTHANI_FM", "440. Jaipur Marwari Folk FM", "Rajasthani folk, bhajan & desert beats FM", "MARWARI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_ASSAMESE_FM("RADIO_ASSAMESE_FM", "441. Guwahati Bihu Live FM", "Assamese Bihu & Zubeen Garg radio", "ASSAM FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_ODIA_FM("RADIO_ODIA_FM", "442. Bhubaneswar Odia Live FM", "Sambalpuri & Ollywood 24x7 radio", "ODIA FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_KOLLYWOOD_LIVE_FM("RADIO_KOLLYWOOD_LIVE_FM", "443. Kollywood Non-Stop Radio", "Continuous Tamil chartbuster live stream", "TAMIL HD", ApiProviderCategory.RADIO_LYRICS),
    RADIO_TOLLYWOOD_LIVE_FM("RADIO_TOLLYWOOD_LIVE_FM", "444. Tollywood Non-Stop Radio", "Continuous Telugu hit song live stream", "TELUGU HD", ApiProviderCategory.RADIO_LYRICS),
    RADIO_DANCE_WORKOUT_FM("RADIO_DANCE_WORKOUT_FM", "445. Gym & Cardio Non-Stop FM", "High-energy workout radio 24x7", "GYM FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MEDITATION_ZEN_FM("RADIO_MEDITATION_ZEN_FM", "446. Zen Flute & Meditation FM", "Bansuri, sitar & calm morning radio", "ZEN FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_SLEEP_AMBIENT_FM("RADIO_SLEEP_AMBIENT_FM", "447. Deep Sleep Rain & Piano FM", "Soft ambient & night relaxation radio", "SLEEP FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_JAZZ_CAFE_FM("RADIO_JAZZ_CAFE_FM", "448. Midnight Jazz Cafe FM", "Smooth saxophone & acoustic cafe radio", "JAZZ FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_CLASSIC_ROCK_FM("RADIO_CLASSIC_ROCK_FM", "449. Classic Rock Legends FM", "70s-90s guitar rock non-stop radio", "ROCK FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_80S_SYNTH_FM("RADIO_80S_SYNTH_FM", "450. 80s Retro Pop & Synth FM", "1980s disco, new wave & synth classics", "80S FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_90S_ENGLISH_FM("RADIO_90S_ENGLISH_FM", "451. 90s Eurodance & Pop FM", "1990s global chart & acoustic radio", "90S POP FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_LATIN_REGGAETON_FM("RADIO_LATIN_REGGAETON_FM", "452. Latin Salsa & Fiesta FM", "24x7 Latin dance & reggaeton live FM", "LATIN FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_ARABIC_CHILL_FM("RADIO_ARABIC_CHILL_FM", "453. Dubai Chill & Orient FM", "Middle East lounge & Arabic vocal radio", "DUBAI FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_KPOP_24X7_FM("RADIO_KPOP_24X7_FM", "454. Seoul K-Pop 24x7 Live FM", "Non-stop Korean pop & drama OST radio", "KPOP FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_ANIME_OST_FM("RADIO_ANIME_OST_FM", "455. Anime & J-Rock 24x7 FM", "Tokyo anime openings & J-Pop live stream", "ANIME FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_ACOUSTIC_UNPLUGGED_FM("RADIO_ACOUSTIC_UNPLUGGED_FM", "456. Acoustic Guitar & Vocal FM", "Soft singer-songwriter unplugged radio", "ACOUSTIC", ApiProviderCategory.RADIO_LYRICS),
    RADIO_GYM_PUMP_FM("RADIO_GYM_PUMP_FM", "457. Bass & Trap Gym Pump FM", "Heavy bass workout & running radio", "BASS FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_CAR_DRIVE_FM("RADIO_CAR_DRIVE_FM", "458. Night Highway Cruise FM", "Curated road trip & long drive FM", "DRIVE FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_RAIN_SLEEP_FM("RADIO_RAIN_SLEEP_FM", "459. Nature Rain & Sleep FM", "Calming rainfall & soft instrumental FM", "RAIN FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_GAZAL_NIGHTS_FM("RADIO_GAZAL_NIGHTS_FM", "460. Ghazal Mehfil 24x7 FM", "Mehdi Hassan, Ghulam Ali & Jagjit radio", "MEHFIL FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_QAWWALI_LIVE_FM("RADIO_QAWWALI_LIVE_FM", "461. Sufi Qawwali Darbar FM", "24x7 Sufi & qawwali live broadcasts", "SUFI LIVE", ApiProviderCategory.RADIO_LYRICS),
    RADIO_BHAKTI_SANGEET_FM("RADIO_BHAKTI_SANGEET_FM", "462. Vrindavan Bhakti Radio", "Krishna, Ram & Shiv bhajan 24x7 FM", "VRINDAVAN", ApiProviderCategory.RADIO_LYRICS),
    LRCLIB_EXACT_MATCH("LRCLIB_EXACT_MATCH", "463. LRCLIB Duration Exact Match", "Matches lyrics by exact song duration", "EXACT LRC", ApiProviderCategory.RADIO_LYRICS),
    LRCLIB_BY_ID("LRCLIB_BY_ID", "464. LRCLIB Fast ID Cache", "Instant millisecond LRC cache lookup", "FAST LRC", ApiProviderCategory.RADIO_LYRICS),
    LRCLIB_KARAOKE_SYNC("LRCLIB_KARAOKE_SYNC", "465. LRCLIB Line-by-Line Sync", "Highlights active singing line live", "KARAOKE", ApiProviderCategory.RADIO_LYRICS),
    LRCLIB_ROMANIZED_HINDI("LRCLIB_ROMANIZED_HINDI", "466. Romanized Hindi LRC", "Clean Hinglish + Devanagari lyric support", "HINDI LRC", ApiProviderCategory.RADIO_LYRICS),
    LYRICS_OVH_V2_MIRROR("LYRICS_OVH_V2_MIRROR", "467. Lyrics.ovh v2 Backup", "Secondary multi-language text lyrics API", "LYRICS V2", ApiProviderCategory.RADIO_LYRICS),
    JIOSAAVN_LYRICS_V2("JIOSAAVN_LYRICS_V2", "468. JioSaavn Film Lyrics Pro", "Official film credits & Hindi verse text", "FILM LRC", ApiProviderCategory.RADIO_LYRICS),
    JIOSAAVN_LYRICS_HINDI_SYNC("JIOSAAVN_LYRICS_HINDI_SYNC", "469. Hindi Verse Auto-Timer", "Distributes song verse timestamps cleanly", "AUTO LRC", ApiProviderCategory.RADIO_LYRICS),
    APPLE_LYRIC_WORD_MATCH("APPLE_LYRIC_WORD_MATCH", "470. Apple Chorus Title Finder", "Finds song names from remembered chorus", "CHORUS", ApiProviderCategory.RADIO_LYRICS),
    DEEZER_LYRIC_TITLE_SYNC("DEEZER_LYRIC_TITLE_SYNC", "471. Deezer Lyric Search Bridge", "Matches partial lyric queries to tracks", "MATCH", ApiProviderCategory.RADIO_LYRICS),
    SUBTITLE_SRT_EXPORTER("SUBTITLE_SRT_EXPORTER", "472. Lyrics SRT Formatter", "Exports synced LRC timestamps cleanly", "LRC SRT", ApiProviderCategory.RADIO_LYRICS),
    SUBTITLE_VTT_PARSER("SUBTITLE_VTT_PARSER", "473. Multi-Format LRC/VTT Parser", "Parses LRC, VTT & plain lyrics cleanly", "VTT/LRC", ApiProviderCategory.RADIO_LYRICS),
    SUBTITLE_AUTO_ALIGNER("SUBTITLE_AUTO_ALIGNER", "474. Lyric Offset Auto-Aligner", "Keeps subtitles synced after seeks", "SYNC", ApiProviderCategory.RADIO_LYRICS),
    KARAOKE_DUAL_LANG_SYNC("KARAOKE_DUAL_LANG_SYNC", "475. Dual Script Lyric Display", "Displays Unicode Hindi/Punjabi/Tamil text", "UNICODE", ApiProviderCategory.RADIO_LYRICS),
    PHONETIC_URDU_MATCH("PHONETIC_URDU_MATCH", "476. Urdu & Ghazal Matcher", "Normalizes q/k/z/ph phonetic spellings", "URDU SYNC", ApiProviderCategory.RADIO_LYRICS),
    PHONETIC_PUNJABI_MATCH("PHONETIC_PUNJABI_MATCH", "477. Punjabi Spell Matcher", "Matches aa/a/ee/i Hinglish Punjabi queries", "PUNJABI", ApiProviderCategory.RADIO_LYRICS),
    PHONETIC_TAMIL_MATCH("PHONETIC_TAMIL_MATCH", "478. Tamil/Telugu Search Matcher", "Normalizes South movie & song titles", "SOUTH", ApiProviderCategory.RADIO_LYRICS),
    PHONETIC_BHOJPURI_MATCH("PHONETIC_BHOJPURI_MATCH", "479. Bhojpuri Phonetic Matcher", "Matches Bhojpuri title spelling variants", "BHOJPURI", ApiProviderCategory.RADIO_LYRICS),
    DNS_DOH_CLOUDFLARE_EDGE("DNS_DOH_CLOUDFLARE_EDGE", "480. Cloudflare 1.1.1.1 DoH Guard", "Bypasses carrier DNS blocks via 1.1.1.1", "DOH 1.1", ApiProviderCategory.RADIO_LYRICS),
    DNS_DOH_GOOGLE_EDGE("DNS_DOH_GOOGLE_EDGE", "481. Google 8.8.8.8 DoH Guard", "Secondary DoH resolver for 4G/5G phones", "DOH 8.8", ApiProviderCategory.RADIO_LYRICS),
    SMART_NETWORK_GUARD("SMART_NETWORK_GUARD", "482. Auto Carrier Network Guard", "Smooth playback across mobile data & Wi-Fi", "NET OK", ApiProviderCategory.RADIO_LYRICS),
    TLS_LEGACY_COMPAT_BRIDGE("TLS_LEGACY_COMPAT_BRIDGE", "483. Android 7-16 TLS Bridge", "Enables Modern + Legacy TLS on all phones", "TLS 1.2/3", ApiProviderCategory.RADIO_LYRICS),
    STREAM_KEEPALIVE_RECOVERY("STREAM_KEEPALIVE_RECOVERY", "484. Zero-Drop Stream Keepalive", "Retries mid-song socket drops at exact ms", "ZERO DROP", ApiProviderCategory.RADIO_LYRICS),
    CDN_403_TOKEN_REFRESHER("CDN_403_TOKEN_REFRESHER", "485. Expired CDN 403 Refresher", "Silently renews expired audio URLs", "AUTO 403", ApiProviderCategory.RADIO_LYRICS),
    AUDIO_320K_BITRATE_ROUTER("AUDIO_320K_BITRATE_ROUTER", "486. 320K -> 160K Smart Fallback", "Steps down bitrate smoothly on slow 4G", "ADAPTIVE", ApiProviderCategory.RADIO_LYRICS),
    AUDIO_160K_SAVER_ROUTER("AUDIO_160K_SAVER_ROUTER", "487. 160K Low-Data AAC Engine", "Saves mobile data without audio stalls", "160K AAC", ApiProviderCategory.RADIO_LYRICS),
    LOW_RAM_BUFFER_SHIELD("LOW_RAM_BUFFER_SHIELD", "488. 2GB-4GB RAM Safe Buffer", "Prevents OOM crashes on budget Androids", "RAM SAFE", ApiProviderCategory.RADIO_LYRICS),
    WIFI_CARRIER_HANDOFF_GUARD("WIFI_CARRIER_HANDOFF_GUARD", "489. Wi-Fi <-> 5G Seamless Handoff", "Resumes mid-song when switching networks", "HANDOFF", ApiProviderCategory.RADIO_LYRICS),
    OEM_HAL_SAFE_EQ_BYPASS("OEM_HAL_SAFE_EQ_BYPASS", "490. OEM Safe AudioEffect Guard", "Prevents MIUI/OneUI/ColorOS DSP crashes", "OEM SAFE", ApiProviderCategory.RADIO_LYRICS),
    SEAMLESS_CROSSFADE_SYNC("SEAMLESS_CROSSFADE_SYNC", "491. Zero-Gap Crossfade Engine", "Smooth volume ramp & gapless transition", "GAPLESS", ApiProviderCategory.RADIO_LYRICS),
    NEXT_TRACK_PREFETCH_EDGE("NEXT_TRACK_PREFETCH_EDGE", "492. Next-Song Pre-Resolver", "Pre-fetches next audio track before end", "PREFETCH", ApiProviderCategory.RADIO_LYRICS),
    HOME_CHARTS_DEDUP_ENGINE("HOME_CHARTS_DEDUP_ENGINE", "493. Home Clean Chart Curating", "Keeps Home Bollywood, Romantic & India Hits", "CLEAN HOME", ApiProviderCategory.RADIO_LYRICS),
    AUDIO_VIDEO_POS_BRIDGE("AUDIO_VIDEO_POS_BRIDGE", "494. Playback Position Lock", "Preserves exact millisecond on resume", "POS SYNC", ApiProviderCategory.RADIO_LYRICS),
    QUEUE_OFFLINE_CACHE_SYNC("QUEUE_OFFLINE_CACHE_SYNC", "495. Local Cache Smart Fallback", "Plays cached/downloaded tracks off-grid", "CACHE", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_GB1("RADIO_MIRROR_GB1", "496. Radio Browser UK Global", "Worldwide BBC & UK pop radio index", "UK FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_JP1("RADIO_MIRROR_JP1", "497. Radio Browser Asia/JP", "Tokyo, Singapore & Asia-Pacific FM index", "ASIA FM", ApiProviderCategory.RADIO_LYRICS),
    RADIO_MIRROR_IN1("RADIO_MIRROR_IN1", "498. Radio Browser India Node", "Direct Indian regional FM directory node", "INDIA FM", ApiProviderCategory.RADIO_LYRICS),
    CUSTOM_SUBSONIC_BRIDGE("CUSTOM_SUBSONIC_BRIDGE", "499. Subsonic / Navidrome REST", "Connects personal home music servers", "SUBSONIC", ApiProviderCategory.RADIO_LYRICS),
    GLOBAL_ZERO_DROP_ROUTER("GLOBAL_ZERO_DROP_ROUTER", "500. SoundLoop All-Phone Mesh", "Coordinates all HD audio music APIs", "AUDIO MESH", ApiProviderCategory.RADIO_LYRICS)
}

@Serializable
data class LyricLine(
    val timestampMs: Long,
    val text: String
)

enum class CoverArtwork {
    HERO_STUDIO,
    LOFI_TOKYO,
    SYNTHWAVE_CHROME,
    ACOUSTIC_TAPE,
    DESI_MIDNIGHT,
    FOCUS_EMERALD,
    ELECTRONIC_PRISM
}

enum class LiveWallpaperTheme(
    val title: String,
    val subtitle: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color
) {
    OBSIDIAN_NEON(
        "Obsidian Neon",
        "Deep black with cyan & emerald glow",
        Color(0xFF0B0D14),
        Color(0xFF0F172A),
        Color(0xFF022B22)
    ),
    EMERALD_CYBER(
        "Emerald Cyber",
        "Vibrant mint & dark cyber green",
        Color(0xFF002116),
        Color(0xFF0B2B20),
        Color(0xFF004D38)
    ),
    MIDNIGHT_PURPLE(
        "Midnight Purple",
        "Cosmic deep violet & pink aura",
        Color(0xFF12091F),
        Color(0xFF1E1033),
        Color(0xFF2A0845)
    ),
    GOLDEN_SUNSET(
        "Golden Sunset Luxe",
        "Warm bronze, amber & rich obsidian",
        Color(0xFF1A1208),
        Color(0xFF2E1F0C),
        Color(0xFF4A3008)
    ),
    DEEP_AURORA(
        "Deep Aurora",
        "Electric ocean blue & teal northern lights",
        Color(0xFF05101F),
        Color(0xFF0B223F),
        Color(0xFF0E4C6E)
    ),
    CYBERPUNK_MAGENTA(
        "Cyberpunk Magenta",
        "Neon magenta, electric pink & dark void",
        Color(0xFF1F0A1D),
        Color(0xFF330F2F),
        Color(0xFF4A0A41)
    ),
    OLED_ABSOLUTE_BLACK(
        "OLED Absolute Black",
        "True 100% black for extreme battery saving & contrast",
        Color(0xFF000000),
        Color(0xFF050505),
        Color(0xFF0A0A0A)
    ),
    COSMIC_NEBULA_DEEP(
        "Cosmic Nebula Deep",
        "Deep space stardust & violet nebula",
        Color(0xFF0A0014),
        Color(0xFF16032B),
        Color(0xFF2E0854)
    )
}

enum class AppAccentColor(val title: String, val color: Color, val hex: Long) {
    EMERALD("Emerald Pulse", Color(0xFF00E5A3), 0xFF00E5A3L),
    CYAN("Cyber Cyan", Color(0xFF2EE5FF), 0xFF2EE5FFL),
    MAGENTA("Neon Magenta", Color(0xFFFF2A85), 0xFFFF2A85L),
    AMBER("Sunset Amber", Color(0xFFFFA726), 0xFFFFA726L),
    PURPLE("Cosmic Violet", Color(0xFFA78BFA), 0xFFA78BFAL),
    CRIMSON("Crimson Fire", Color(0xFFFF4757), 0xFFFF4757L),
    DIAMOND("Diamond Ice", Color(0xFFE2E8F0), 0xFFE2E8F0L)
}

enum class PlayerDeckStyle(val title: String, val subtitle: String) {
    CLASSIC_ART("Album Art", "Clean cover art with live audio wave"),
    TURNTABLE_VINYL("Vinyl Player", "Spinning vinyl record with tonearm"),
    SPECTRUM_VISUALIZER("Spectrum Bars", "Live audio bars animation"),
    MINIMAL_ZEN("Minimal", "Simple distraction-free player"),
    FUTURISTIC_HOLOGRAM("Futuristic Hologram", "Cyberpunk orbital laser rings & neural pulse")
}

enum class VisualizerPattern(val title: String) {
    BARS_SPECTRUM("Bars"),
    SINE_WAVE("Wave"),
    PULSE_HALO("Ring"),
    NEURAL_ORBIT("Orbit")
}

enum class AudioOutputPrecision(
    val label: String,
    val shortBadge: String,
    val bitDepth: Int
) {
    PCM_16("16-bit PCM", "16-bit PCM", 16),
    PCM_24("24-bit Hi-Res", "24-bit", 24),
    FLOAT_32("32-bit float", "32-bit float", 32)
}

enum class AudioQuality(val label: String, val badge: String, val bitrateInfo: String) {
    STANDARD_128("Standard", "160 kbps", "AAC 160 kbps • Saves mobile data"),
    HIGH_320("High", "320 kbps", "320 kbps • Clear everyday sound"),
    LOSSLESS_FLAC("HD Audio", "HD", "High-res audio • Best detail")
}

enum class PlaybackSmoothnessMode(
    val title: String,
    val subtitle: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferAfterRebufferMs: Int
) {
    TURBO_ZERO_LATENCY(
        title = "Turbo Zero-Latency",
        subtitle = "Instant start • Sub-second buffer & adaptive anti-lag stream",
        minBufferMs = 12_000,
        maxBufferMs = 40_000,
        bufferForPlaybackMs = 450,
        bufferAfterRebufferMs = 900
    ),
    FAST_START(
        title = "Fast Start",
        subtitle = "15s buffer • Starts quickly on fast data",
        minBufferMs = 15_000,
        maxBufferMs = 45_000,
        bufferForPlaybackMs = 1_000,
        bufferAfterRebufferMs = 2_500
    ),
    ULTRA_SMOOTH(
        title = "Balanced Smooth",
        subtitle = "35s buffer • Snappy zero-stutter smooth playback",
        minBufferMs = 35_000,
        maxBufferMs = 105_000,
        bufferForPlaybackMs = 650,
        bufferAfterRebufferMs = 1_600
    ),
    MARATHON_ZERO_DROP(
        title = "Weak Network Shield",
        subtitle = "60s buffer • Best for slow or patchy signal",
        minBufferMs = 60_000,
        maxBufferMs = 150_000,
        bufferForPlaybackMs = 2_500,
        bufferAfterRebufferMs = 5_000
    )
}

enum class SoundProfile(val title: String, val subtitle: String) {
    ORIGINAL_PURE("Original", "Natural balanced sound with clear voice"),
    VELVET_SMOOTH("Soft & Warm", "Gentle highs and comfortable listening"),
    CRYSTAL_VOCAL("Clear Voice", "Brings singer vocals forward cleanly"),
    WARM_ANALOG("Classic Warm", "Rich mids and smooth tone"),
    DEEP_SUB_BASS("Extra Bass", "Deeper bass while keeping vocals clean"),
    HI_FI_STAGE("Live Stage", "Wide stereo sound with crisp clarity")
}

data class PlaybackProgressState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sleepTimerRemainingSec: Long? = null
)

enum class CrossfadeCurve(val title: String) {
    LINEAR("Linear"),
    EQUAL_POWER("Equal Power"),
    SMOOTH_S_CURVE("Silky S-Curve")
}

enum class LimiterPreset(
    val title: String,
    val thresholdDb: Float,
    val ratio: Float,
    val attackMs: Float,
    val releaseMs: Float
) {
    GENTLE("Gentle Studio", -2.5f, 1.8f, 5.0f, 65.0f),
    BALANCED("Balanced Clarity", -1.5f, 2.2f, 3.0f, 45.0f),
    BROADCAST("Broadcast Loud", -0.8f, 3.5f, 1.5f, 30.0f)
}

enum class ArtworkCornerStyle(val title: String, val cornerDp: Int) {
    SHARP("Sharp", 6),
    ROUNDED("Rounded", 24),
    PILL("Soft Pill", 44),
    CIRCLE("Vinyl Circle", 150)
}

enum class MiniPlayerProgressStyle(val title: String) {
    THIN_BAR("Thin Bar"),
    GLOW_BAR("Glow Thick Bar"),
    HIDDEN("Hidden")
}

enum class LyricsFontScale(val title: String, val multiplier: Float) {
    COMPACT("Compact", 0.85f),
    NORMAL("Default", 1.0f),
    LARGE("Large", 1.22f),
    EXTRA_LARGE("Stage XL", 1.42f)
}

enum class LyricsTextAlignment(val title: String) {
    START("Left Aligned"),
    CENTER("Center Stage")
}

enum class EqualizerPreset(val displayName: String, val bands: List<Int>) {
    FLAT("Flat Studio", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Deep Bass", listOf(7, 5, 0, 1, 2)),
    ELECTRONIC("Electronic", listOf(5, 3, -1, 4, 6)),
    ACOUSTIC("Acoustic Warm", listOf(3, 2, 1, 3, 2)),
    VOCAL_CLARITY("Vocal Focus", listOf(-2, 1, 5, 4, 2)),
    LATE_NIGHT("Late Night", listOf(3, 1, 0, -2, -3)),
    ROCK_PUNCH("Rock Punch", listOf(5, 3, -1, 3, 5)),
    POP_SPARK("Pop Spark", listOf(-1, 2, 4, 3, 2)),
    CLASSICAL_HALL("Classical", listOf(3, 1, 0, 2, 4)),
    JAZZ_CLUB("Jazz Club", listOf(3, 2, 2, 3, 1)),
    HIPHOP_SUB("Hip-Hop Sub", listOf(6, 4, 0, 1, 3)),
    BOLLYWOOD_CINEMA("Bollywood Mix", listOf(4, 2, 3, 4, 3)),
    SUFI_WARM("Sufi & Acoustic", listOf(2, 3, 4, 2, -1)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

enum class RepeatMode {
    OFF, ALL, ONE
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val streamUrl: String,
    val localFilePath: String? = null,
    val contentUri: String? = null,
    val artworkUrl: String? = null,
    val coverArtwork: CoverArtwork = CoverArtwork.LOFI_TOKYO,
    val accentColorHex: Long = 0xFF00E5A3,
    val lyrics: List<LyricLine> = emptyList(),
    val bpm: Int = 92,
    val qualityLabel: String = "Hi-Res Lossless",
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = false,
    val downloadSizeBytes: Long = 0L,
    val isLocalImport: Boolean = false,
    val synthSeed: Int = 1,
    val addedAtMs: Long = 0L
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val coverArtwork: CoverArtwork = CoverArtwork.LOFI_TOKYO,
    val createdAtMs: Long = 0L,
    val tracks: List<Track> = emptyList()
)

data class SoundLoopPreferences(
    val darkTheme: Boolean = true,
    val dynamicColor: Boolean = false,
    val frostedGlassEnabled: Boolean = true,
    val amoledPureBlackBg: Boolean = false,
    val liveWallpaperTheme: LiveWallpaperTheme = LiveWallpaperTheme.OBSIDIAN_NEON,
    val accentColor: AppAccentColor = AppAccentColor.EMERALD,
    val playerDeckStyle: PlayerDeckStyle = PlayerDeckStyle.CLASSIC_ART,
    val visualizerPattern: VisualizerPattern = VisualizerPattern.BARS_SPECTRUM,
    val artworkCornerStyle: ArtworkCornerStyle = ArtworkCornerStyle.ROUNDED,
    val miniPlayerProgressStyle: MiniPlayerProgressStyle = MiniPlayerProgressStyle.THIN_BAR,
    val offlineMode: Boolean = false,
    val wifiOnlyDownload: Boolean = false,
    val audioQuality: AudioQuality = AudioQuality.LOSSLESS_FLAC,
    val smoothnessMode: PlaybackSmoothnessMode = PlaybackSmoothnessMode.ULTRA_SMOOTH,
    val soundProfile: SoundProfile = SoundProfile.ORIGINAL_PURE,
    val softFadeEnabled: Boolean = true,
    val playPauseFadeMs: Int = 180,
    val crossfadeCurve: CrossfadeCurve = CrossfadeCurve.SMOOTH_S_CURVE,
    val volumeLevelingEnabled: Boolean = false,
    val limiterPreset: LimiterPreset = LimiterPreset.BALANCED,
    val skipSilenceEnabled: Boolean = false,
    val masterOutputTrim: Float = 1.0f,
    val crossfadeSeconds: Int = 4,
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Float = 0f,
    val preservePitchEnabled: Boolean = true,
    val nightcoreEnabled: Boolean = false,
    val slowedReverbEnabled: Boolean = false,
    val lofiFilterEnabled: Boolean = false,
    val spatial8dEnabled: Boolean = false,
    val lyricsVoiceEnabled: Boolean = false,
    val hiResClarityEnabled: Boolean = false,
    val preampGainMb: Int = 280,
    val channelBalance: Float = 0f, // -1.0 Left .. +1.0 Right
    val monoDownmixEnabled: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val eqBandLevelsDb: List<Int> = EqualizerPreset.FLAT.bands,
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val reverbPreset: Int = 0, // 0=None, 1=SmallRoom, 2=MediumHall, 3=LargeHall, 4=Plate
    val gaplessPlaybackEnabled: Boolean = true,
    val pauseOnHeadsetUnplug: Boolean = true,
    val pauseOnAudioFocusLoss: Boolean = true,
    val autoPlayRelatedEnabled: Boolean = true,
    val fadeOutOnSleepEnabled: Boolean = true,
    val seekStepSeconds: Int = 10,
    val replayThresholdSeconds: Int = 4,
    val autoResumeLastTrack: Boolean = true,
    val lastPlayedTrackId: String = "",
    val lastPlayedPositionMs: Long = 0L,
    val shakeToSkipEnabled: Boolean = false,
    val shakeSensitivity: Float = 1.0f,
    val keepScreenOnPlayer: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val doubleTapSeekEnabled: Boolean = true,
    val swipeArtworkToSkip: Boolean = true,
    val showSeekStepButtons: Boolean = true,
    val showRemainingTime: Boolean = true,
    val carModeLargeControls: Boolean = false,
    val lyricsFontScale: LyricsFontScale = LyricsFontScale.NORMAL,
    val lyricsAlignment: LyricsTextAlignment = LyricsTextAlignment.START,
    val lyricsAutoScroll: Boolean = true,
    val autoFetchLyricsEnabled: Boolean = true,
    val homeLayoutCompact: Boolean = false,
    val showHomeSearchBar: Boolean = true,
    val showHomeHudChips: Boolean = true,
    val showHomeSingersRow: Boolean = true,
    val showHomeCharts: Boolean = true,
    val showHomeRadio: Boolean = true,
    val showHomePlaylists: Boolean = true,
    val showHomeRecent: Boolean = true,
    val lockQueueEdits: Boolean = false,
    val autoCacheLimitTracks: Int = 0, // 0 = Unlimited
    val installedExtensionCodes: Set<String> = setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ"),
    val enabledExtensionCodes: Set<String> = setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ"),
    val enabledApiProviders: Set<String> = MusicApiProvider.entries.map { it.id }.toSet(),
    val neuralHarmonicEnhancer: Boolean = false,
    val solfeggio432Hz: Boolean = false,
    val customApiUrl: String = "",
    val proMatrixActiveIds: Set<String> = emptySet(),
    val nowPlayingFrostedBackdrop: Boolean = true,
    val songVideoModeAllowed: Boolean = false,
    val outputPrecision: AudioOutputPrecision = AudioOutputPrecision.FLOAT_32,
    val preferUsbDac: Boolean = true,
    val bitPerfectOutput: Boolean = true,
    val allowDacsWithoutVolumeControl: Boolean = false,
    val convertLowerSpecDacs: Boolean = false,
    val inAppVolumeControl: Boolean = false,
    val inAppVolume: Float = 1.0f,
    val videoInMiniPlayer: Boolean = false
)

private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
private val MULTI_SPACE_REGEX = Regex("""\s+""")
private val SINGER_SPLIT_REGEX = Regex("""[,&/|]+|\s+(?:feat\.?|ft\.?|x|with)\s+""", RegexOption.IGNORE_CASE)

private fun normalizeSearchText(raw: String): String {
    if (raw.isEmpty()) return ""
    val sb = StringBuilder(raw.length)
    var lastWasSpace = true
    for (i in 0 until raw.length) {
        val ch = raw[i]
        if (ch.isLetterOrDigit()) {
            sb.append(ch.lowercaseChar())
            lastWasSpace = false
        } else if (!lastWasSpace) {
            sb.append(' ')
            lastWasSpace = true
        }
    }
    if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
        sb.setLength(sb.length - 1)
    }
    return sb.toString()
}

fun matchesSmartTrackQuery(track: Track, rawQuery: String): Boolean {
    val normalizedQuery = normalizeSearchText(rawQuery)
    if (normalizedQuery.isEmpty()) return true

    val titleNorm = normalizeSearchText(track.title)
    if (titleNorm.contains(normalizedQuery)) return true

    val artistNorm = normalizeSearchText(track.artist)
    if (artistNorm.contains(normalizedQuery)) return true

    val albumNorm = normalizeSearchText(track.album)
    if (albumNorm.contains(normalizedQuery)) return true

    val genreNorm = normalizeSearchText(track.genre)
    if (genreNorm.contains(normalizedQuery)) return true

    val lyricsList = track.lyrics
    if (lyricsList.isNotEmpty()) {
        for (i in lyricsList.indices) {
            if (normalizeSearchText(lyricsList[i].text).contains(normalizedQuery)) {
                return true
            }
        }
    }

    val tokens = normalizedQuery.split(' ').filter { it.length >= 2 }
    if (tokens.size <= 1) return false

    val metaBlob = "$titleNorm $artistNorm $albumNorm $genreNorm"
    if (tokens.all { metaBlob.contains(it) }) return true

    if (lyricsList.isEmpty()) return false
    val lyricsBuilder = StringBuilder(metaBlob.length + lyricsList.size * 24)
    lyricsBuilder.append(metaBlob)
    for (i in lyricsList.indices) {
        lyricsBuilder.append(' ').append(normalizeSearchText(lyricsList[i].text))
    }
    val fullSearchBlob = lyricsBuilder.toString()
    return tokens.all { token -> fullSearchBlob.contains(token) }
}

private val HOME_RESTRICTED_WORD_REGEX = Regex(
    """\b(?:bhojpuri|purvanchal|magahi|maithili|devotional|bhajan|bhakti|aarti|arti|chalisa|mantra|kirtan|stotram|stotra|hanuman|bholenath|mahadev|shambhu|suprabhatam|kawad|bol\s+bam|chhath|gurbani|shabad|naat|gospel|sai\s+baba|khatu\s+shyam|jaat|gujjar|gujjaran|yadav|ahir|ahiraan|rajput|rajputana|thakur|thakurwaad|pandit|pandat|brahman|brahmin|chamar|jatav|bhumihar|kurmi|kshatriya|kshtriya|biradari|caste|babhan|paswan)\b""",
    RegexOption.IGNORE_CASE
)

private val HOME_RESTRICTED_ARTIST_KEYWORDS = listOf(
    "pawan singh", "khesari", "shilpi raj", "neelkamal", "nirahua",
    "ritesh pandey", "pramod premi", "awdhesh premi", "arvind akela", "kallu",
    "gunjan singh", "manoj tiwari", "samar singh", "ankush raja", "tuntun yadav",
    "chandan chanchal", "kalpana patowary", "hansraj raghuwanshi", "jaya kishori",
    "lakhbir singh", "anup jalota", "gulshan kumar"
)

fun isRestrictedFromHomeText(text: String): Boolean {
    if (text.isBlank()) return false
    val lower = text.lowercase()
    if (HOME_RESTRICTED_WORD_REGEX.containsMatchIn(lower)) return true
    return HOME_RESTRICTED_ARTIST_KEYWORDS.any { it in lower }
}

fun isRestrictedFromHomeTrack(track: Track): Boolean {
    val g = track.genre.trim()
    if (g.equals("Bhojpuri", ignoreCase = true) || g.equals("Devotional", ignoreCase = true)) {
        return true
    }
    return isRestrictedFromHomeText("${track.title} ${track.artist} ${track.album} ${track.genre}")
}

fun resolveTrackLanguage(track: Track): String {
    val g = track.genre.trim().lowercase()
    val blob = "${track.genre} ${track.title} ${track.artist} ${track.album}".lowercase()

    return when {
        g == "bhojpuri" || listOf(
            "bhojpuri", "pawan singh", "khesari", "shilpi raj", "neelkamal",
            "nirahua", "ritesh pandey", "pramod premi", "awdhesh premi", "arvind akela", "kallu", "gunjan singh"
        ).any { it in blob } -> "Bhojpuri"

        g == "haryanvi" || listOf(
            "haryanvi", "masoom sharma", "renuka panwar", "sapna choudhary",
            "gulzaar chhaniwala", "pranjal dahiya", "raju punjabi", "diler kharkiya", "ajay hooda"
        ).any { it in blob } -> "Haryanvi"

        g == "punjabi" || listOf(
            "punjabi", "diljit dosanjh", "karan aujla", "ap dhillon", "sidhu moose",
            "shubh", "guru randhawa", "harrdy sandhu", "ammy virk", "parmish verma",
            "b praak", "babbu maan", "gippy grewal", "talwiinder", "garry sandhu"
        ).any { it in blob } -> "Punjabi"

        g == "tamil" || listOf(
            "tamil", "kollywood", "anirudh", "ilaiyaraaja", "yuvan shankar",
            "harris jayaraj", "gv prakash", "vijay antony", "sp balasubrahmanyam"
        ).any { it in blob } -> "Tamil"

        g == "telugu" || listOf(
            "telugu", "tollywood", "devi sri prasad", "thaman", "sid sriram",
            "pushpa", "kalki", "rrr", "keeravani", "mani sharma"
        ).any { it in blob } -> "Telugu"

        g == "malayalam" || listOf(
            "malayalam", "mollywood", "hesham abdul", "sushin shyam", "ks chithra", "vineeth sreenivasan", "yesudas"
        ).any { it in blob } -> "Malayalam"

        g == "kannada" || listOf(
            "kannada", "sandalwood", "kgf", "kantara", "vijay prakash", "ravi basrur", "sanjith hegde", "puneeth"
        ).any { it in blob } -> "Kannada"

        g == "marathi" || listOf(
            "marathi", "ajay-atul", "ajay atul", "sairat", "lavani", "vaishali samant", "avadhoot gupte", "natrang"
        ).any { it in blob } -> "Marathi"

        g == "bengali" || listOf(
            "bengali", "bangla", "tollywood bangla", "anupam roy", "rupam islam", "rabindra sangeet", "nachiketa", "shreya ghoshal bengali"
        ).any { it in blob } -> "Bengali"

        g == "gujarati" || listOf(
            "gujarati", "garba", "dandiya", "aditya gadhvi", "kinjal dave", "kirtidan gadhvi", "jigardan gadhavi"
        ).any { it in blob } -> "Gujarati"

        g == "rajasthani" || listOf(
            "rajasthani", "marwari", "mame khan", "manganiyar", "ghoomar", "kesariya balam", "kapila"
        ).any { it in blob } -> "Rajasthani"

        g == "odia" || listOf(
            "odia", "oriya", "ollywood", "humane sagar", "aseema panda", "mantu chhuria", "sambalpuri"
        ).any { it in blob } -> "Odia"

        g == "assamese" || listOf(
            "assamese", "oxomiya", "zubeen garg", "bihu", "papon", "angaraag mahanta"
        ).any { it in blob } -> "Assamese"

        g == "urdu / sufi" || listOf(
            "urdu", "sufi", "qawwali", "ghazal", "nusrat fateh", "rahat fateh", "jagjit singh", "abida parveen", "ghulam ali", "mehdi hassan"
        ).any { it in blob } -> "Urdu / Sufi"

        g == "devotional" || listOf(
            "bhajan", "aarti", "chalisa", "mantra", "bhakti", "stotram", "hanuman", "mahadev", "shiv", "krishna", "khatu shyam", "gayatri", "hansraj raghuwanshi", "jaya kishori"
        ).any { it in blob } -> "Devotional"

        g == "south hits" -> "Tamil"

        g in setOf("bollywood", "hindi", "romantic", "90s retro", "lo-fi", "acoustic", "party & edm") &&
            !listOf("ed sheeran", "taylor swift", "weeknd", "dua lipa", "justin bieber", "billie eilish", "coldplay", "alan walker", "marshmello", "david guetta", "audius", "jamendo").any { it in blob } -> "Hindi"

        g == "global pop" || listOf(
            "english", "ed sheeran", "taylor swift", "the weeknd", "dua lipa", "justin bieber",
            "ariana grande", "billie eilish", "bruno mars", "coldplay", "maroon 5", "drake",
            "post malone", "olivia rodrigo", "sabrina carpenter", "adele", "sia", "alan walker", "audius", "jamendo"
        ).any { it in blob } -> "English & Global"

        else -> "Hindi"
    }
}

data class SingerProfile(
    val name: String,
    val category: String,
    val accentHex: Long,
    val savedCount: Int = 0,
    val artworkUrl: String? = null
)

val SOUNDLOOP_SINGER_CATEGORIES = listOf(
    "All",
    "Hindi",
    "90s & Legends",
    "Punjabi",
    "Haryanvi",
    "Sufi & Ghazal",
    "South & Regional",
    "Rap & Party",
    "Global Pop",
    "Library Artists"
)

val SOUNDLOOP_FEATURED_SINGERS: List<SingerProfile> = listOf(
    // Modern Hindi & Bollywood
    SingerProfile("Arijit Singh", "Hindi", 0xFF00E5A3L),
    SingerProfile("Shreya Ghoshal", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Atif Aslam", "Hindi", 0xFFA78BFAL),
    SingerProfile("Jubin Nautiyal", "Hindi", 0xFF00E5A3L),
    SingerProfile("Vishal Mishra", "Hindi", 0xFFFFB84DL),
    SingerProfile("Armaan Malik", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Darshan Raval", "Hindi", 0xFFFF5C7CL),
    SingerProfile("Sonu Nigam", "Hindi", 0xFF00E5A3L),
    SingerProfile("KK", "Hindi", 0xFFA78BFAL),
    SingerProfile("Mohit Chauhan", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Shaan", "Hindi", 0xFFFFB84DL),
    SingerProfile("Sunidhi Chauhan", "Hindi", 0xFFFF5C7CL),
    SingerProfile("Neha Kakkar", "Hindi", 0xFFFF5C7CL),
    SingerProfile("B Praak", "Hindi", 0xFF00E5A3L),
    SingerProfile("Sachet Tandon", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Parampara Tandon", "Hindi", 0xFFA78BFAL),
    SingerProfile("Palak Muchhal", "Hindi", 0xFFFF5C7CL),
    SingerProfile("Shilpa Rao", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Asees Kaur", "Hindi", 0xFF00E5A3L),
    SingerProfile("Monali Thakur", "Hindi", 0xFFFFB84DL),
    SingerProfile("Stebin Ben", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Papon", "Hindi", 0xFF00E5A3L),
    SingerProfile("Amit Trivedi", "Hindi", 0xFFA78BFAL),
    SingerProfile("Pritam", "Hindi", 0xFFFFB84DL),
    SingerProfile("A.R. Rahman", "Hindi", 0xFF00E5A3L),
    SingerProfile("Himesh Reshammiya", "Hindi", 0xFFFF5C7CL),
    SingerProfile("Anuv Jain", "Hindi", 0xFF2EE5FFL),
    SingerProfile("Prateek Kuhad", "Hindi", 0xFFA78BFAL),
    SingerProfile("Mithoon", "Hindi", 0xFF00E5A3L),

    // 90s & Evergreen Legends
    SingerProfile("Kumar Sanu", "90s & Legends", 0xFFFFB84DL),
    SingerProfile("Udit Narayan", "90s & Legends", 0xFF00E5A3L),
    SingerProfile("Alka Yagnik", "90s & Legends", 0xFFFF5C7CL),
    SingerProfile("Lata Mangeshkar", "90s & Legends", 0xFFFFB84DL),
    SingerProfile("Kishore Kumar", "90s & Legends", 0xFF2EE5FFL),
    SingerProfile("Mohammed Rafi", "90s & Legends", 0xFF00E5A3L),
    SingerProfile("Asha Bhosle", "90s & Legends", 0xFFFF5C7CL),
    SingerProfile("Mukesh", "90s & Legends", 0xFFA78BFAL),
    SingerProfile("Kavita Krishnamurthy", "90s & Legends", 0xFF2EE5FFL),
    SingerProfile("Abhijeet", "90s & Legends", 0xFFFFB84DL),
    SingerProfile("Sadhana Sargam", "90s & Legends", 0xFFFF5C7CL),
    SingerProfile("Hariharan", "90s & Legends", 0xFF00E5A3L),
    SingerProfile("Roop Kumar Rathod", "90s & Legends", 0xFFA78BFAL),
    SingerProfile("Vinod Rathod", "90s & Legends", 0xFF2EE5FFL),
    SingerProfile("Anuradha Paudwal", "90s & Legends", 0xFFFFB84DL),
    SingerProfile("Hemant Kumar", "90s & Legends", 0xFFA78BFAL),
    SingerProfile("Manna Dey", "90s & Legends", 0xFF00E5A3L),

    // Punjabi
    SingerProfile("Diljit Dosanjh", "Punjabi", 0xFF00E5A3L),
    SingerProfile("Karan Aujla", "Punjabi", 0xFF2EE5FFL),
    SingerProfile("Sidhu Moose Wala", "Punjabi", 0xFFFF5C7CL),
    SingerProfile("AP Dhillon", "Punjabi", 0xFFA78BFAL),
    SingerProfile("Shubh", "Punjabi", 0xFF00E5A3L),
    SingerProfile("Guru Randhawa", "Punjabi", 0xFFFFB84DL),
    SingerProfile("Harrdy Sandhu", "Punjabi", 0xFF2EE5FFL),
    SingerProfile("Ammy Virk", "Punjabi", 0xFF00E5A3L),
    SingerProfile("Parmish Verma", "Punjabi", 0xFFFF5C7CL),
    SingerProfile("Babbu Maan", "Punjabi", 0xFFFFB84DL),
    SingerProfile("Gippy Grewal", "Punjabi", 0xFF2EE5FFL),
    SingerProfile("Talwiinder", "Punjabi", 0xFFA78BFAL),
    SingerProfile("Jass Manak", "Punjabi", 0xFFFF5C7CL),
    SingerProfile("Garry Sandhu", "Punjabi", 0xFF00E5A3L),
    SingerProfile("Bohemia", "Punjabi", 0xFFFFB84DL),

    // Haryanvi
    SingerProfile("Masoom Sharma", "Haryanvi", 0xFF00E5A3L),
    SingerProfile("Renuka Panwar", "Haryanvi", 0xFFFF5C7CL),
    SingerProfile("Sapna Choudhary", "Haryanvi", 0xFFFFB84DL),
    SingerProfile("Gulzaar Chhaniwala", "Haryanvi", 0xFF2EE5FFL),
    SingerProfile("Raju Punjabi", "Haryanvi", 0xFFA78BFAL),
    SingerProfile("Pranjal Dahiya", "Haryanvi", 0xFFFF5C7CL),

    // Sufi & Ghazal
    SingerProfile("Nusrat Fateh Ali Khan", "Sufi & Ghazal", 0xFFA78BFAL),
    SingerProfile("Rahat Fateh Ali Khan", "Sufi & Ghazal", 0xFF00E5A3L),
    SingerProfile("Jagjit Singh", "Sufi & Ghazal", 0xFFFFB84DL),
    SingerProfile("Kailash Kher", "Sufi & Ghazal", 0xFF2EE5FFL),
    SingerProfile("Pankaj Udhas", "Sufi & Ghazal", 0xFFFFB84DL),
    SingerProfile("Abida Parveen", "Sufi & Ghazal", 0xFFA78BFAL),
    SingerProfile("Ghulam Ali", "Sufi & Ghazal", 0xFF00E5A3L),

    // South & Regional
    SingerProfile("Anirudh Ravichander", "South & Regional", 0xFF2EE5FFL),
    SingerProfile("Sid Sriram", "South & Regional", 0xFF00E5A3L),
    SingerProfile("Ilaiyaraaja", "South & Regional", 0xFFFFB84DL),
    SingerProfile("S.P. Balasubrahmanyam", "South & Regional", 0xFFA78BFAL),
    SingerProfile("K.S. Chithra", "South & Regional", 0xFFFF5C7CL),
    SingerProfile("Devi Sri Prasad", "South & Regional", 0xFF2EE5FFL),
    SingerProfile("Thaman S", "South & Regional", 0xFF00E5A3L),
    SingerProfile("Hesham Abdul Wahab", "South & Regional", 0xFFA78BFAL),
    SingerProfile("Vijay Prakash", "South & Regional", 0xFFFFB84DL),
    SingerProfile("Ajay-Atul", "South & Regional", 0xFF00E5A3L),
    SingerProfile("Anupam Roy", "South & Regional", 0xFF2EE5FFL),
    SingerProfile("Zubeen Garg", "South & Regional", 0xFFFF5C7CL),
    SingerProfile("Aditya Gadhvi", "South & Regional", 0xFFFFB84DL),
    SingerProfile("Mame Khan", "South & Regional", 0xFFA78BFAL),
    SingerProfile("Humane Sagar", "South & Regional", 0xFF00E5A3L),

    // Rap & Party
    SingerProfile("Badshah", "Rap & Party", 0xFF2EE5FFL),
    SingerProfile("Yo Yo Honey Singh", "Rap & Party", 0xFFFFB84DL),
    SingerProfile("Mika Singh", "Rap & Party", 0xFF00E5A3L),
    SingerProfile("Sukhwinder Singh", "Rap & Party", 0xFFFF5C7CL),
    SingerProfile("Raftaar", "Rap & Party", 0xFFA78BFAL),
    SingerProfile("Divine", "Rap & Party", 0xFF2EE5FFL),
    SingerProfile("King", "Rap & Party", 0xFF00E5A3L),

    // Global Pop
    SingerProfile("The Weeknd", "Global Pop", 0xFFA78BFAL),
    SingerProfile("Ed Sheeran", "Global Pop", 0xFF00E5A3L),
    SingerProfile("Taylor Swift", "Global Pop", 0xFFFF5C7CL),
    SingerProfile("Dua Lipa", "Global Pop", 0xFF2EE5FFL),
    SingerProfile("Justin Bieber", "Global Pop", 0xFFFFB84DL),
    SingerProfile("Billie Eilish", "Global Pop", 0xFF00E5A3L),
    SingerProfile("Ariana Grande", "Global Pop", 0xFFFF5C7CL),
    SingerProfile("Bruno Mars", "Global Pop", 0xFFFFB84DL),
    SingerProfile("Coldplay", "Global Pop", 0xFF2EE5FFL),
    SingerProfile("Alan Walker", "Global Pop", 0xFF2EE5FFL),
    SingerProfile("Imagine Dragons", "Global Pop", 0xFFA78BFAL),
    SingerProfile("Post Malone", "Global Pop", 0xFF00E5A3L),
    SingerProfile("Adele", "Global Pop", 0xFFFFB84DL)
)

fun matchesSingerName(track: Track, singerName: String): Boolean {
    val normSinger = normalizeSearchText(singerName)
    if (normSinger.isBlank()) return false
    val artistBlob = normalizeSearchText(track.artist)
    val titleBlob = normalizeSearchText(track.title)
    return matchesPreNormalizedSinger(artistBlob, titleBlob, normSinger)
}

private fun matchesPreNormalizedSinger(
    artistBlob: String,
    titleBlob: String,
    normSinger: String
): Boolean {
    if (artistBlob.contains(normSinger) || titleBlob.contains(normSinger)) return true
    val tokens = normSinger.split(" ").filter { it.length >= 3 }
    return tokens.size >= 2 && tokens.all { artistBlob.contains(it) }
}

fun buildAllSingerProfiles(tracks: List<Track>): List<SingerProfile> {
    val accentPalette = listOf(0xFF00E5A3L, 0xFF2EE5FFL, 0xFFA78BFAL, 0xFFFFB84DL, 0xFFFF5C7CL)
    val merged = linkedMapOf<String, SingerProfile>()

    val normalizedTracks = tracks.map { track ->
        Triple(track, normalizeSearchText(track.artist), normalizeSearchText(track.title))
    }

    SOUNDLOOP_FEATURED_SINGERS.forEach { featured ->
        val normFeatured = normalizeSearchText(featured.name)
        var count = 0
        var art: String? = null
        normalizedTracks.forEach { (track, artistNorm, titleNorm) ->
            if (matchesPreNormalizedSinger(artistNorm, titleNorm, normFeatured)) {
                count++
                if (art == null && !track.artworkUrl.isNullOrBlank()) {
                    art = track.artworkUrl
                }
            }
        }
        merged[featured.name.lowercase()] = featured.copy(
            savedCount = count,
            artworkUrl = art
        )
    }

    val dynamicCounts = linkedMapOf<String, Pair<Int, String?>>()
    val canonicalNames = linkedMapOf<String, String>()

    tracks.forEach { track ->
        if (track.isLocalImport) return@forEach
        track.artist.split(SINGER_SPLIT_REGEX).forEach { rawPart ->
            val cleaned = rawPart.trim()
            val key = cleaned.lowercase()
            if (cleaned.length >= 2 &&
                !key.startsWith("live fm") &&
                !key.contains("unknown") &&
                !merged.containsKey(key)
            ) {
                canonicalNames.putIfAbsent(key, cleaned)
                val existing = dynamicCounts[key]
                val art = existing?.second ?: track.artworkUrl
                dynamicCounts[key] = ((existing?.first ?: 0) + 1) to art
            }
        }
    }

    dynamicCounts.entries
        .sortedByDescending { it.value.first }
        .take(180)
        .forEachIndexed { idx, (key, pair) ->
            val displayName = canonicalNames[key] ?: return@forEachIndexed
            merged[key] = SingerProfile(
                name = displayName,
                category = "Library Artists",
                accentHex = accentPalette[idx % accentPalette.size],
                savedCount = pair.first,
                artworkUrl = pair.second
            )
        }

    return merged.values.toList()
}
