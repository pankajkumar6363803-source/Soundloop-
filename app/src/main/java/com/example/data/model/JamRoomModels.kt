package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class JamRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val roomName: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val activeTrackId: String = "",
    val activeTrackTitle: String = "",
    val activeTrackArtist: String = "",
    val activeTrackAlbum: String = "",
    val activeTrackGenre: String = "",
    val activeTrackStreamUrl: String = "",
    val activeTrackArtworkUrl: String? = null,
    val activeTrackDurationMs: Long = 0L,
    val playbackPositionMs: Long = 0L,
    val playingNow: Boolean = false,
    val anyoneCanControl: Boolean = true,
    val lastChangedByUid: String = "",
    val lastChangedByName: String = "",
    val syncVersion: Long = 1L,
    val memberCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toTrack(): Track? {
        if (activeTrackId.isBlank() || !activeTrackStreamUrl.startsWith("http")) return null
        return Track(
            id = activeTrackId,
            title = activeTrackTitle.ifBlank { "Synced Song" },
            artist = activeTrackArtist.ifBlank { "SoundLoop Live Room" },
            album = activeTrackAlbum.ifBlank { roomName },
            genre = activeTrackGenre.ifBlank { "Global Pop" },
            durationMs = activeTrackDurationMs.coerceAtLeast(180_000L),
            streamUrl = activeTrackStreamUrl,
            artworkUrl = activeTrackArtworkUrl,
            coverArtwork = CoverArtwork.HERO_STUDIO,
            qualityLabel = "Room Synced HD"
        )
    }

    companion object {
        fun buildCreateMap(
            roomCode: String,
            roomName: String,
            hostUid: String,
            hostName: String,
            initialTrack: Track?,
            playbackPositionMs: Long,
            playingNow: Boolean,
            anyoneCanControl: Boolean
        ): Map<String, Any> {
            val cleanHostName = hostName.trim().ifBlank { "Listener" }.take(80)
            val cleanRoomName = roomName.trim().ifBlank { "$cleanHostName's Room" }.take(80)
            val cleanStream = initialTrack?.streamUrl?.takeIf { it.startsWith("http") }?.take(1000) ?: ""
            val map = mutableMapOf<String, Any>(
                "roomCode" to roomCode.take(32),
                "roomName" to cleanRoomName,
                "hostUid" to hostUid.take(128),
                "hostName" to cleanHostName,
                "activeTrackId" to (initialTrack?.id?.take(128) ?: ""),
                "activeTrackTitle" to (initialTrack?.title?.take(200) ?: ""),
                "activeTrackArtist" to (initialTrack?.artist?.take(200) ?: ""),
                "activeTrackAlbum" to (initialTrack?.album?.take(200) ?: ""),
                "activeTrackGenre" to (initialTrack?.genre?.take(80) ?: ""),
                "activeTrackStreamUrl" to cleanStream,
                "activeTrackDurationMs" to (initialTrack?.durationMs ?: 0L).coerceIn(0L, 86_400_000L),
                "playbackPositionMs" to playbackPositionMs.coerceIn(0L, 86_400_000L),
                "playingNow" to playingNow,
                "anyoneCanControl" to anyoneCanControl,
                "lastChangedByUid" to hostUid.take(128),
                "lastChangedByName" to cleanHostName,
                "syncVersion" to 1L,
                "memberCount" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val artUrl = initialTrack?.artworkUrl?.takeIf { it.startsWith("http") }?.take(1000)
            if (artUrl != null) {
                map["activeTrackArtworkUrl"] = artUrl
            }
            return map
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RoomMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val roomId: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinedRoomRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val role: String = "LISTENER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
