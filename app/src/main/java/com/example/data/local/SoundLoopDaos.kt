package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY addedAtMs ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY addedAtMs DESC")
    fun observeFavoriteTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isDownloaded = 1 OR isLocalImport = 1 ORDER BY addedAtMs DESC")
    fun observeOfflineTracks(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCount(): Int

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracksIgnore(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :trackId")
    suspend fun updateFavorite(trackId: String, isFavorite: Boolean)

    @Query("UPDATE tracks SET isDownloaded = :isDownloaded, localFilePath = :localPath, downloadSizeBytes = :sizeBytes WHERE id = :trackId")
    suspend fun updateDownloadState(
        trackId: String,
        isDownloaded: Boolean,
        localPath: String?,
        sizeBytes: Long
    )

    @Query("DELETE FROM tracks WHERE id = :trackId AND isLocalImport = 1")
    suspend fun deleteLocalTrack(trackId: String)

    @Query("UPDATE tracks SET artworkUrl = :artworkUrl, qualityLabel = :qualityLabel WHERE id = :trackId")
    suspend fun updateCatalogMetadata(trackId: String, artworkUrl: String?, qualityLabel: String)

    @Query("UPDATE tracks SET lyricsJson = :lyricsJson WHERE id = :trackId")
    suspend fun updateTrackLyrics(trackId: String, lyricsJson: String)

    @Query("UPDATE tracks SET streamUrl = :streamUrl, qualityLabel = :qualityLabel, addedAtMs = :updatedAtMs WHERE id = :trackId")
    suspend fun updateTrackStreamUrl(trackId: String, streamUrl: String, qualityLabel: String, updatedAtMs: Long)

    @Query("DELETE FROM tracks WHERE (streamUrl LIKE '%soundhelix%' OR streamUrl LIKE '%cdns-preview%' OR streamUrl LIKE '%dzcdn.net/stream%' OR streamUrl LIKE '%audio-ssl.itunes.apple.com%' OR streamUrl = '' OR id LIKE 'online_%' OR id LIKE 'dz_%' OR id LIKE 'jam_%' OR id LIKE 'aud_%' OR id LIKE 'ia_%' OR id LIKE '%_prev_%' OR durationMs <= 75000 OR LOWER(title) LIKE '%instrumental%' OR LOWER(title) LIKE '%karaoke%' OR LOWER(title) LIKE '%type beat%' OR LOWER(title) LIKE '%minus one%') AND isLocalImport = 0 AND isDownloaded = 0 AND isFavorite = 0")
    suspend fun deleteLegacyShortAndInstrumentalTracks()

    @Query("DELETE FROM tracks WHERE (id LIKE 'aud_%' OR id LIKE 'jam_%' OR id LIKE 'ia_%') AND isDownloaded = 0 AND isLocalImport = 0 AND isFavorite = 0")
    suspend fun deleteCachedNonVocalRemoteTracks()

    @Query("SELECT COUNT(*) FROM tracks WHERE id LIKE 'sv_%' AND isLocalImport = 0")
    suspend fun getSaavnVocalCount(): Int

    @Query("SELECT COUNT(DISTINCT genre) FROM tracks WHERE isLocalImport = 0")
    suspend fun getDistinctGenreCount(): Int

    @Query("DELETE FROM tracks WHERE isDownloaded = 0 AND isFavorite = 0 AND isLocalImport = 0")
    suspend fun deleteUnpinnedRemoteCatalog()

    @Query("SELECT COUNT(*) FROM tracks WHERE isLocalImport = 0")
    suspend fun getRemoteCatalogCount(): Int

    @Query("SELECT COALESCE(SUM(downloadSizeBytes), 0) FROM tracks WHERE isDownloaded = 1 AND isLocalImport = 0")
    suspend fun getOfflineDownloadSizeBytes(): Long

    @Query("UPDATE tracks SET title = :title, artist = :artist, album = :album, genre = :genre, bpm = :bpm WHERE id = :trackId")
    suspend fun updateTrackMetadata(trackId: String, title: String, artist: String, album: String, genre: String, bpm: Int)

    @Query("DELETE FROM tracks WHERE id IN (:trackIds)")
    suspend fun deleteTracksByIds(trackIds: List<String>)

    @Query("SELECT id FROM tracks WHERE isDownloaded = 0 AND isFavorite = 0 AND isLocalImport = 0 ORDER BY addedAtMs ASC LIMIT :limitCount")
    suspend fun getOldestUnpinnedTrackIds(limitCount: Int): List<String>

    @Query("SELECT COUNT(*) FROM tracks WHERE isDownloaded = 0 AND isFavorite = 0 AND isLocalImport = 0")
    suspend fun getUnpinnedRemoteCacheCount(): Int
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs ASC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracksEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(crossRefs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_track_cross_ref WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, newName: String)

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun getPlaylistCount(): Int
}

@Dao
interface HistoryDao {
    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN listening_history h ON t.id = h.trackId
        ORDER BY h.playedAtMs DESC
        LIMIT 12
        """
    )
    fun observeRecentTracks(): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPlay(entry: ListeningHistoryEntity)
}
