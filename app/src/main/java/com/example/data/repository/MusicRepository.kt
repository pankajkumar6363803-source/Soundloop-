package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.audio.AudioDownloader
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PlaylistWithTracksEntity
import com.example.data.local.SeedCatalog
import com.example.data.local.SoundLoopDatabase
import com.example.data.local.TrackEntity
import com.example.data.model.CoverArtwork
import com.example.data.model.LyricLine
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.remote.LiveRadioStation
import com.example.data.remote.OnlineMusicApi
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class MusicRepository(private val context: Context) {

    private val db = SoundLoopDatabase.getInstance(context)
    private val trackDao = db.trackDao()
    private val playlistDao = db.playlistDao()
    private val historyDao = db.historyDao()
    private val downloader = AudioDownloader(context)
    private val onlineApi = OnlineMusicApi()
    private val json = Json { ignoreUnknownKeys = true }

    private data class CachedLyrics(
        val hash: Int,
        val length: Int,
        val lines: List<LyricLine>
    )

    private val lyricsParseCache = ConcurrentHashMap<String, CachedLyrics>()

    val downloadProgress: StateFlow<Map<String, Float>> = downloader.progressMap

    val allTracks: Flow<List<Track>> = trackDao.observeAllTracks().map { list ->
        list.map { it.toDomain() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val favoriteTracks: Flow<List<Track>> = trackDao.observeFavoriteTracks().map { list ->
        list.map { it.toDomain() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val offlineTracks: Flow<List<Track>> = trackDao.observeOfflineTracks().map { list ->
        list.map { it.toDomain() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val playlists: Flow<List<Playlist>> = playlistDao.observePlaylistsWithTracks().map { list ->
        list.map { it.toDomain() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val recentTracks: Flow<List<Track>> = historyDao.observeRecentTracks().map { list ->
        list.map { it.toDomain() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    suspend fun ensureLocalBaseReady() = withContext(Dispatchers.IO) {
        downloader.cleanupOrphanTempFiles()
        trackDao.deleteLegacyShortAndInstrumentalTracks()
        val metaPrefs = context.getSharedPreferences("soundloop_catalog_meta", Context.MODE_PRIVATE)
        val isCleanIndiaV6Ready = metaPrefs.getBoolean("clean_india_trending_v6", false)
        if (!isCleanIndiaV6Ready) {
            trackDao.deleteUnpinnedRemoteCatalog()
            playlistDao.deletePlaylist("pl_bhojpuri")
            metaPrefs.edit()
                .putBoolean("category_verified_v3", true)
                .putBoolean("clean_india_trending_v6", true)
                .apply()
        } else if (trackDao.getSaavnVocalCount() < 8) {
            trackDao.deleteCachedNonVocalRemoteTracks()
        }
        SeedCatalog.initialPlaylists.forEach { pl ->
            playlistDao.insertPlaylist(pl)
        }
    }

    suspend fun syncStarterCatalogIfNeeded() = withContext(Dispatchers.IO) {
        val metaPrefs = context.getSharedPreferences("soundloop_catalog_meta", Context.MODE_PRIVATE)
        val isIndiaTrendingV6Ready = metaPrefs.getBoolean("india_trending_synced_v6", false)
        if (trackDao.getSaavnVocalCount() < 40 || trackDao.getDistinctGenreCount() < 6 || !isIndiaTrendingV6Ready) {
            val vocalCatalog = runCatching { onlineApi.fetchStarterVocalCatalog() }
                .getOrDefault(emptyList())
                .filter { !com.example.data.model.isRestrictedFromHomeTrack(it) }
            if (vocalCatalog.isNotEmpty()) {
                trackDao.insertTracksIgnore(vocalCatalog.map { it.toEntity() })
                val crossRefs = vocalCatalog.mapIndexed { idx, track ->
                    val plId = when (track.genre) {
                        "Romantic" -> "pl_romantic"
                        "Bollywood", "90s Retro", "Acoustic" -> "pl_bollywood"
                        "Lo-Fi" -> "pl_lofi"
                        else -> "pl_neon"
                    }
                    PlaylistTrackCrossRef(playlistId = plId, trackId = track.id, position = idx)
                }
                playlistDao.insertCrossRefs(crossRefs)
                metaPrefs.edit().putBoolean("india_trending_synced_v6", true).apply()
            }
        }
    }

    suspend fun ensureSeeded() {
        ensureLocalBaseReady()
        syncStarterCatalogIfNeeded()
    }

    suspend fun loadVocalCatalogForGenre(genre: String, page: Int = 1): Int = withContext(Dispatchers.IO) {
        val fetched = runCatching {
            if (genre == "All" && page == 1) {
                onlineApi.fetchStarterVocalCatalog()
            } else {
                onlineApi.fetchGenreVocalTracks(genre, page)
            }
        }.getOrDefault(emptyList())
            .filter {
                genre.equals("Bhojpuri", ignoreCase = true) ||
                    genre.equals("Devotional", ignoreCase = true) ||
                    !com.example.data.model.isRestrictedFromHomeTrack(it)
            }
        if (fetched.isNotEmpty()) {
            trackDao.insertTracksIgnore(fetched.map { it.toEntity() })
        }
        fetched.size
    }

    suspend fun loadCatalogForLanguage(language: String, page: Int = 1): Int = withContext(Dispatchers.IO) {
        val fetched = runCatching {
            onlineApi.fetchLanguageCatalog(language, page)
        }.getOrDefault(emptyList())
            .filter {
                language.equals("Bhojpuri", ignoreCase = true) ||
                    language.equals("Devotional", ignoreCase = true) ||
                    !com.example.data.model.isRestrictedFromHomeTrack(it)
            }
        if (fetched.isNotEmpty()) {
            trackDao.insertTracksIgnore(fetched.map { it.toEntity() })
        }
        fetched.size
    }

    suspend fun loadMegaBatchCatalog(page: Int = 1): Int = withContext(Dispatchers.IO) {
        val fetched = runCatching {
            onlineApi.fetchMegaBatchCatalog(page)
        }.getOrDefault(emptyList())
            .filter { !com.example.data.model.isRestrictedFromHomeTrack(it) }
        if (fetched.isNotEmpty()) {
            trackDao.insertTracksIgnore(fetched.map { it.toEntity() })
        }
        fetched.size
    }

    suspend fun loadHindiMegaBatch(batchIndex: Int = 1): Int = withContext(Dispatchers.IO) {
        val beforeCount = trackDao.getTrackCount()
        val fetched = runCatching {
            onlineApi.fetchHindiMegaBatch(batchIndex)
        }.getOrDefault(emptyList())
        if (fetched.isNotEmpty()) {
            trackDao.insertTracksIgnore(fetched.map { it.toEntity() })
        }
        (trackDao.getTrackCount() - beforeCount).coerceAtLeast(0)
    }

    suspend fun fetchSongsForSinger(
        singerName: String,
        page: Int = 1,
        customApiUrl: String? = null,
        enabledApiProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS
    ): List<Track> = withContext(Dispatchers.IO) {
        val fetched = runCatching {
            onlineApi.fetchSongsForSinger(
                singerName = singerName,
                page = page,
                customApiUrl = customApiUrl,
                enabledProviders = enabledApiProviders
            )
        }.getOrDefault(emptyList())
        if (fetched.isNotEmpty()) {
            trackDao.insertTracksIgnore(fetched.map { it.toEntity() })
        }
        fetched
    }

    suspend fun searchOnlineMusic(
        query: String,
        page: Int = 1,
        customApiUrl: String? = null,
        enabledApiProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS,
        onPartialResults: ((List<Track>) -> Unit)? = null
    ): Result<List<Track>> {
        return try {
            onlineApi.searchWorldwideSongs(
                query = query,
                limit = 40,
                page = page,
                customApiUrl = customApiUrl,
                enabledProviders = enabledApiProviders,
                onPartialResults = onPartialResults
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun fetchGlobalCharts(): Result<List<Track>> {
        return runCatching {
            onlineApi.fetchGlobalCharts(limit = 20)
        }.getOrElse { Result.success(emptyList()) }
    }

    suspend fun fetchPlatformTrendingBundle(): com.example.data.model.PlatformTrendingBundle {
        return runCatching {
            onlineApi.fetchPlatformTrendingBundle()
        }.getOrDefault(com.example.data.model.PlatformTrendingBundle())
    }

    suspend fun fetchLiveRadioStations(tag: String = "bollywood"): List<LiveRadioStation> {
        return runCatching {
            onlineApi.fetchLiveRadioStations(tag)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAndCacheLyrics(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        val fetched = onlineApi.fetchSyncedLyrics(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            durationMs = track.durationMs
        )
        if (fetched.isNotEmpty()) {
            val encoded = json.encodeToString(fetched)
            if (trackDao.getTrackById(track.id) != null) {
                trackDao.updateTrackLyrics(track.id, encoded)
            }
        }
        fetched
    }

    suspend fun isAudioUrlPlayable(url: String): Boolean = withContext(Dispatchers.IO) {
        onlineApi.isAudioUrlPlayable(url)
    }

    suspend fun refreshPlayableTrack(
        track: Track,
        enabledProviders: Set<String> = OnlineMusicApi.DEFAULT_API_PROVIDERS
    ): Track? = withContext(Dispatchers.IO) {
        val refreshed = onlineApi.refreshAudioTrackStream(track, enabledProviders) ?: return@withContext null
        val (freshUrl, freshQuality) = refreshed
        if (trackDao.getTrackById(track.id) != null) {
            trackDao.updateTrackStreamUrl(
                trackId = track.id,
                streamUrl = freshUrl,
                qualityLabel = freshQuality,
                updatedAtMs = System.currentTimeMillis()
            )
        }
        track.copy(
            streamUrl = freshUrl,
            qualityLabel = freshQuality,
            addedAtMs = System.currentTimeMillis()
        )
    }

    fun isMatchingTrack(candidate: Track, target: Track): Boolean {
        return onlineApi.isStrictTrackMatch(
            candTitle = candidate.title,
            candArtist = candidate.artist,
            targetTitle = target.title,
            targetArtist = target.artist,
            candDurationMs = candidate.durationMs,
            targetDurationMs = target.durationMs
        )
    }

    suspend fun ensureTrackPersisted(track: Track) = withContext(Dispatchers.IO) {
        if (trackDao.getTrackById(track.id) == null) {
            trackDao.insertTrack(track.toEntity())
        }
    }

    suspend fun toggleFavorite(track: Track) {
        ensureTrackPersisted(track)
        trackDao.updateFavorite(track.id, !track.isFavorite)
    }

    suspend fun downloadTrack(track: Track): Result<Unit> {
        if (downloader.isDownloading(track.id)) {
            return Result.failure(IllegalStateException("Download already in progress"))
        }
        ensureTrackPersisted(track)
        var result = downloader.downloadTrackForOffline(track)
        if (result.isFailure) {
            val refreshed: Pair<String, String>? = runCatching {
                onlineApi.refreshAudioTrackStream(track)
            }.getOrNull()
            val freshUrl = refreshed?.first
            val freshQuality = refreshed?.second ?: track.qualityLabel
            if (!freshUrl.isNullOrBlank() && freshUrl != track.streamUrl) {
                val updatedTrack = track.copy(streamUrl = freshUrl, qualityLabel = freshQuality)
                result = downloader.downloadTrackForOffline(updatedTrack)
                if (result.isSuccess) {
                    trackDao.updateTrackStreamUrl(
                        trackId = track.id,
                        streamUrl = freshUrl,
                        qualityLabel = freshQuality,
                        updatedAtMs = System.currentTimeMillis()
                    )
                }
            }
        }
        return result.map { file ->
            trackDao.updateDownloadState(
                trackId = track.id,
                isDownloaded = true,
                localPath = file.absolutePath,
                sizeBytes = file.length()
            )
        }
    }

    suspend fun removeDownload(track: Track) {
        downloader.deleteDownloadedFile(track.localFilePath)
        trackDao.updateDownloadState(
            trackId = track.id,
            isDownloaded = false,
            localPath = null,
            sizeBytes = 0L
        )
    }

    suspend fun downloadAllTracks(tracks: List<Track>) = supervisorScope {
        val pending = tracks.filter { !it.isDownloaded && !it.isLocalImport && !downloader.isDownloading(it.id) }
        if (pending.isEmpty()) return@supervisorScope
        val batchSemaphore = Semaphore(3)
        pending.forEach { track ->
            launch(Dispatchers.IO) {
                batchSemaphore.withPermit {
                    runCatching { downloadTrack(track) }
                }
            }
        }
    }

    suspend fun resolvePlayableFallbackFile(track: Track): File {
        return downloader.getOrSynthesizePlayableFallback(track)
    }

    suspend fun recordPlay(track: Track) {
        ensureTrackPersisted(track)
        historyDao.recordPlay(ListeningHistoryEntity(trackId = track.id, playedAtMs = System.currentTimeMillis()))
    }

    suspend fun createPlaylist(name: String, description: String): Playlist {
        val id = "pl_${UUID.randomUUID().toString().take(8)}"
        val entity = PlaylistEntity(
            id = id,
            name = name.trim(),
            description = description.trim().ifEmpty { "Custom SoundLoop Mix" },
            coverArtwork = CoverArtwork.HERO_STUDIO.name,
            createdAtMs = System.currentTimeMillis()
        )
        playlistDao.insertPlaylist(entity)
        return Playlist(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            coverArtwork = CoverArtwork.HERO_STUDIO,
            createdAtMs = entity.createdAtMs,
            tracks = emptyList()
        )
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) {
        ensureTrackPersisted(track)
        playlistDao.insertCrossRef(PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id))
    }

    suspend fun saveTracksAsNewPlaylist(name: String, tracks: List<Track>): Playlist = withContext(Dispatchers.IO) {
        val created = createPlaylist(name, "Saved queue mix (${tracks.size} songs)")
        if (tracks.isNotEmpty()) {
            trackDao.insertTracksIgnore(tracks.map { it.toEntity() })
            val refs = tracks.mapIndexed { idx, t ->
                PlaylistTrackCrossRef(playlistId = created.id, trackId = t.id, position = idx)
            }
            playlistDao.insertCrossRefs(refs)
        }
        created
    }

    suspend fun importSpotifyPlaylist(
        rawUrlOrId: String,
        languagePreference: String,
        enabledProviders: Set<String>
    ): Result<Playlist> = withContext(Dispatchers.IO) {
        val importedResult = com.example.data.remote.SpotifyPlaylistApi.importPublicPlaylist(
            rawUrlOrId = rawUrlOrId,
            languagePreference = languagePreference,
            onlineApi = onlineApi,
            enabledProviders = enabledProviders
        )
        importedResult.map { imported ->
            val id = "pl_sp_${UUID.randomUUID().toString().take(8)}"
            val entity = PlaylistEntity(
                id = id,
                name = imported.playlistTitle.trim().ifEmpty { "Spotify Mix" },
                description = imported.description,
                coverArtwork = CoverArtwork.DESI_MIDNIGHT.name,
                createdAtMs = System.currentTimeMillis()
            )
            playlistDao.insertPlaylist(entity)
            if (imported.matchedTracks.isNotEmpty()) {
                trackDao.insertTracksIgnore(imported.matchedTracks.map { it.toEntity() })
                val refs = imported.matchedTracks.mapIndexed { idx, t ->
                    PlaylistTrackCrossRef(playlistId = id, trackId = t.id, position = idx)
                }
                playlistDao.insertCrossRefs(refs)
            }
            Playlist(
                id = id,
                name = entity.name,
                description = entity.description,
                coverArtwork = CoverArtwork.DESI_MIDNIGHT,
                createdAtMs = entity.createdAtMs,
                tracks = imported.matchedTracks
            )
        }
    }

    suspend fun fetchCuratedSpotifyPlaylist(
        curated: com.example.data.remote.CuratedSpotifyPlaylist,
        enabledProviders: Set<String>
    ): List<Track> = withContext(Dispatchers.IO) {
        val tracks = com.example.data.remote.SpotifyPlaylistApi.fetchCuratedPlaylistTracks(
            curated = curated,
            onlineApi = onlineApi,
            enabledProviders = enabledProviders
        )
        if (tracks.isNotEmpty()) {
            trackDao.insertTracksIgnore(tracks.map { it.toEntity() })
        }
        tracks
    }

    suspend fun clearUnusedCloudCache(): Int = withContext(Dispatchers.IO) {
        val removableCount = trackDao.getUnpinnedRemoteCacheCount()
        trackDao.deleteUnpinnedRemoteCatalog()
        removableCount
    }

    suspend fun getStorageStats(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val unpinnedCount = trackDao.getUnpinnedRemoteCacheCount()
        val offlineBytes = trackDao.getOfflineDownloadSizeBytes()
        unpinnedCount to offlineBytes
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun updateTrackMetadata(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        bpm: Int
    ) = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext
        trackDao.updateTrackMetadata(
            trackId = trackId,
            title = title.trim(),
            artist = artist.trim().ifEmpty { "Unknown Artist" },
            album = album.trim().ifEmpty { "SoundLoop" },
            genre = genre.trim().ifEmpty { "Hindi" },
            bpm = bpm.coerceIn(40, 220)
        )
    }

    suspend fun updateTrackCustomLyrics(trackId: String, lines: List<LyricLine>) = withContext(Dispatchers.IO) {
        val encoded = json.encodeToString(lines)
        trackDao.updateTrackLyrics(trackId, encoded)
    }

    suspend fun removeDuplicateTracks(allTracks: List<Track>): Int = withContext(Dispatchers.IO) {
        val seen = mutableSetOf<String>()
        val duplicateIds = mutableListOf<String>()
        // Keep downloaded/favorite/local copies first
        val prioritized = allTracks.sortedByDescending {
            (if (it.isDownloaded) 4 else 0) + (if (it.isFavorite) 2 else 0) + (if (it.isLocalImport) 1 else 0)
        }
        prioritized.forEach { t ->
            val signature = "${t.title.trim().lowercase()}|${t.artist.trim().lowercase()}"
            if (!seen.add(signature)) {
                if (!t.isDownloaded && !t.isFavorite && !t.isLocalImport) {
                    duplicateIds += t.id
                }
            }
        }
        duplicateIds.chunked(250).forEach { chunk ->
            trackDao.deleteTracksByIds(chunk)
        }
        duplicateIds.size
    }

    suspend fun enforceCacheLimit(maxEntries: Int): Int = withContext(Dispatchers.IO) {
        if (maxEntries <= 0) return@withContext 0
        val currentUnpinned = trackDao.getUnpinnedRemoteCacheCount()
        val excess = currentUnpinned - maxEntries
        if (excess <= 0) return@withContext 0
        val oldIds = trackDao.getOldestUnpinnedTrackIds(excess)
        oldIds.chunked(250).forEach { chunk ->
            trackDao.deleteTracksByIds(chunk)
        }
        oldIds.size
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        if (newName.isNotBlank()) {
            playlistDao.renamePlaylist(playlistId, newName.trim())
        }
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var imported = 0
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val meta = extractAudioMetadata(uri)
            val entity = TrackEntity(
                id = "local_${uri.toString().hashCode().toUInt()}",
                title = meta.title,
                artist = meta.artist,
                album = meta.album,
                genre = "Device Audio",
                durationMs = meta.durationMs,
                streamUrl = "",
                localFilePath = null,
                contentUri = uri.toString(),
                artworkUrl = null,
                coverArtwork = CoverArtwork.ACOUSTIC_TAPE.name,
                accentColorHex = 0xFFFFB84D,
                lyricsJson = "[]",
                bpm = 100,
                qualityLabel = "Local Lossless",
                isFavorite = false,
                isDownloaded = true,
                downloadSizeBytes = meta.sizeBytes,
                isLocalImport = true,
                synthSeed = 1,
                addedAtMs = System.currentTimeMillis()
            )
            trackDao.insertTrack(entity)
            imported++
        }
        imported
    }

    suspend fun deleteLocalImport(trackId: String) {
        trackDao.deleteLocalTrack(trackId)
    }

    private data class LocalAudioMeta(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val sizeBytes: Long
    )

    private fun extractAudioMetadata(uri: Uri): LocalAudioMeta {
        var displayName = "Imported Track"
        var sizeBytes = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    displayName = cursor.getString(nameIdx)?.substringBeforeLast(".") ?: displayName
                }
                if (sizeIdx >= 0) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        var title = displayName
        var artist = "Local Device"
        var album = "Imported Files"
        var duration = 180_000L

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                title = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                artist = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let {
                album = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
                if (it > 0) duration = it
            }
        } catch (_: Exception) {
            // Fallback to OpenableColumns metadata
        } finally {
            runCatching { retriever.release() }
        }

        return LocalAudioMeta(title, artist, album, duration, sizeBytes)
    }

    private fun TrackEntity.toDomain(): Track {
        val parsedLyrics = if (lyricsJson.isBlank() || lyricsJson == "[]") {
            emptyList()
        } else {
            val h = lyricsJson.hashCode()
            val len = lyricsJson.length
            val cached = lyricsParseCache[id]
            if (cached != null && cached.hash == h && cached.length == len) {
                cached.lines
            } else {
                val decoded = runCatching {
                    json.decodeFromString<List<LyricLine>>(lyricsJson)
                }.getOrDefault(emptyList())
                if (lyricsParseCache.size > 2000) lyricsParseCache.clear()
                lyricsParseCache[id] = CachedLyrics(h, len, decoded)
                decoded
            }
        }
        val artwork = runCatching { CoverArtwork.valueOf(coverArtwork) }
            .getOrDefault(CoverArtwork.LOFI_TOKYO)

        return Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            durationMs = durationMs,
            streamUrl = streamUrl,
            localFilePath = localFilePath,
            contentUri = contentUri,
            artworkUrl = artworkUrl,
            coverArtwork = artwork,
            accentColorHex = accentColorHex,
            lyrics = parsedLyrics,
            bpm = bpm,
            qualityLabel = qualityLabel,
            isFavorite = isFavorite,
            isDownloaded = isDownloaded,
            downloadSizeBytes = downloadSizeBytes,
            isLocalImport = isLocalImport,
            synthSeed = synthSeed,
            addedAtMs = addedAtMs
        )
    }

    private fun Track.toEntity(): TrackEntity {
        return TrackEntity(
            id = id,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            durationMs = durationMs,
            streamUrl = streamUrl,
            localFilePath = localFilePath,
            contentUri = contentUri,
            artworkUrl = artworkUrl,
            coverArtwork = coverArtwork.name,
            accentColorHex = accentColorHex,
            lyricsJson = json.encodeToString(lyrics),
            bpm = bpm,
            qualityLabel = qualityLabel,
            isFavorite = isFavorite,
            isDownloaded = isDownloaded,
            downloadSizeBytes = downloadSizeBytes,
            isLocalImport = isLocalImport,
            synthSeed = synthSeed,
            addedAtMs = addedAtMs
        )
    }

    private fun PlaylistWithTracksEntity.toDomain(): Playlist {
        val artwork = runCatching { CoverArtwork.valueOf(playlist.coverArtwork) }
            .getOrDefault(CoverArtwork.LOFI_TOKYO)
        return Playlist(
            id = playlist.id,
            name = playlist.name,
            description = playlist.description,
            coverArtwork = artwork,
            createdAtMs = playlist.createdAtMs,
            tracks = tracks.map { it.toDomain() }
        )
    }
}
