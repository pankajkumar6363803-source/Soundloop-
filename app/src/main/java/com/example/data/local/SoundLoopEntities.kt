package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "tracks",
    indices = [
        Index("isFavorite"),
        Index("isDownloaded"),
        Index("isLocalImport"),
        Index("genre"),
        Index("addedAtMs")
    ]
)
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val streamUrl: String,
    val localFilePath: String? = null,
    val contentUri: String? = null,
    val artworkUrl: String? = null,
    val coverArtwork: String,
    val accentColorHex: Long,
    val lyricsJson: String,
    val bpm: Int,
    val qualityLabel: String,
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = false,
    val downloadSizeBytes: Long = 0L,
    val isLocalImport: Boolean = false,
    val synthSeed: Int = 1,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverArtwork: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int = 0
)

data class PlaylistWithTracksEntity(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<TrackEntity>
)

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey val trackId: String,
    val playedAtMs: Long
)
