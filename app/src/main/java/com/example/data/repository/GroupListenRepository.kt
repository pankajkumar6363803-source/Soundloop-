package com.example.data.repository

import com.example.data.model.JamRoom
import com.example.data.model.JoinedRoomRef
import com.example.data.model.Track
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    trySend(currentUser)
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class GroupListenRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }

    fun normalizeRoomCode(raw: String): String {
        return raw.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9_-]"), "")
            .take(32)
    }

    suspend fun createRoom(
        roomName: String,
        customCode: String?,
        initialTrack: Track?,
        playbackPositionMs: Long,
        playingNow: Boolean,
        anyoneCanControl: Boolean
    ): Result<JamRoom> {
        val database = db ?: return Result.failure(IllegalStateException("Cloud Listen Together is unavailable right now"))
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val uid = user.uid
        val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Host").take(80)
        val normalizedCustom = customCode?.let(::normalizeRoomCode)?.takeIf { it.length >= 4 }
        val roomCode = normalizedCustom ?: generateRoomCode()
        val roomPath = "jam_rooms/$roomCode"

        return try {
            val roomRef = database.collection("jam_rooms").document(roomCode)
            val existing = roomRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Room code $roomCode already exists. Try another or join it."))
            }

            val createMap = JamRoom.buildCreateMap(
                roomCode = roomCode,
                roomName = roomName,
                hostUid = uid,
                hostName = displayName,
                initialTrack = initialTrack,
                playbackPositionMs = playbackPositionMs,
                playingNow = playingNow,
                anyoneCanControl = anyoneCanControl
            )

            val memberRef = roomRef.collection("members").document(uid)
            val memberMap = mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "roomId" to roomCode,
                "joinedAt" to FieldValue.serverTimestamp(),
                "lastSeenAt" to FieldValue.serverTimestamp()
            )

            val joinedRef = database.collection("users").document(uid).collection("joined_rooms").document(roomCode)
            val cleanRoomName = (createMap["roomName"] as? String) ?: roomCode
            val joinedMap = mapOf(
                "userId" to uid,
                "roomId" to roomCode,
                "roomName" to cleanRoomName,
                "role" to "HOST",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = database.batch()
            batch.set(roomRef, createMap)
            batch.set(memberRef, memberMap)
            batch.set(joinedRef, joinedMap)
            batch.commit().await()

            val snap = roomRef.get().await()
            val created = snap.toObject(JamRoom::class.java)
                ?: JamRoom(
                    id = roomCode,
                    roomCode = roomCode,
                    roomName = cleanRoomName,
                    hostUid = uid,
                    hostName = displayName,
                    activeTrackId = initialTrack?.id ?: "",
                    activeTrackTitle = initialTrack?.title ?: "",
                    activeTrackArtist = initialTrack?.artist ?: "",
                    activeTrackAlbum = initialTrack?.album ?: "",
                    activeTrackGenre = initialTrack?.genre ?: "",
                    activeTrackStreamUrl = initialTrack?.streamUrl?.takeIf { it.startsWith("http") } ?: "",
                    activeTrackArtworkUrl = initialTrack?.artworkUrl?.takeIf { it.startsWith("http") },
                    activeTrackDurationMs = initialTrack?.durationMs ?: 0L,
                    playbackPositionMs = playbackPositionMs,
                    playingNow = playingNow,
                    anyoneCanControl = anyoneCanControl,
                    lastChangedByUid = uid,
                    lastChangedByName = displayName,
                    syncVersion = 1L,
                    memberCount = 1
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String): Result<JamRoom> {
        val database = db ?: return Result.failure(IllegalStateException("Cloud Listen Together is unavailable right now"))
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val roomCode = normalizeRoomCode(rawCode)
        if (roomCode.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid Room Code (4+ letters/numbers)."))
        }
        val uid = user.uid
        val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Listener").take(80)
        val roomPath = "jam_rooms/$roomCode"

        return try {
            val roomRef = database.collection("jam_rooms").document(roomCode)
            val roomSnap = roomRef.get().await()
            if (!roomSnap.exists()) {
                return Result.failure(
                    FirebaseFirestoreException(
                        "Room $roomCode not found",
                        FirebaseFirestoreException.Code.NOT_FOUND
                    )
                )
            }
            val roomObj = roomSnap.toObject(JamRoom::class.java)
                ?: return Result.failure(IllegalStateException("Invalid room data"))

            val memberRef = roomRef.collection("members").document(uid)
            val memberSnap = memberRef.get().await()
            val joinedRef = database.collection("users").document(uid).collection("joined_rooms").document(roomCode)
            val joinedSnap = joinedRef.get().await()
            val role = if (roomObj.hostUid == uid) "HOST" else "LISTENER"

            val batch = database.batch()
            if (!memberSnap.exists()) {
                batch.set(
                    memberRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "roomId" to roomCode,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    roomRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    memberRef,
                    mapOf(
                        "displayName" to displayName,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!joinedSnap.exists()) {
                batch.set(
                    joinedRef,
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomCode,
                        "roomName" to roomObj.roomName.take(80),
                        "role" to role,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    joinedRef,
                    mapOf(
                        "roomName" to roomObj.roomName.take(80),
                        "role" to role,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            val refreshed = roomRef.get().await().toObject(JamRoom::class.java) ?: roomObj
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        val user = auth?.currentUser ?: return Result.success(Unit)
        val uid = user.uid
        val roomPath = "jam_rooms/$roomCode"
        return try {
            val roomRef = database.collection("jam_rooms").document(roomCode)
            val memberRef = roomRef.collection("members").document(uid)
            val memberSnap = memberRef.get().await()
            if (memberSnap.exists()) {
                val roomSnap = roomRef.get().await()
                val batch = database.batch()
                batch.delete(memberRef)
                val currentCount = roomSnap.getLong("memberCount") ?: 0L
                if (roomSnap.exists() && currentCount > 0L) {
                    batch.update(
                        roomRef,
                        mapOf(
                            "memberCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun pushRoomPlaybackSync(
        roomCode: String,
        track: Track,
        playbackPositionMs: Long,
        playingNow: Boolean,
        nextSyncVersion: Long
    ): Result<Unit> {
        val database = db ?: return Result.failure(IllegalStateException("Cloud Listen Together is unavailable right now"))
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        if (!track.streamUrl.startsWith("http")) {
            return Result.failure(IllegalArgumentException("Only cloud songs can sync across listeners"))
        }
        val uid = user.uid
        val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Listener").take(80)
        val roomPath = "jam_rooms/$roomCode"

        return try {
            val updates = mutableMapOf<String, Any?>(
                "activeTrackId" to track.id.take(128),
                "activeTrackTitle" to track.title.take(200),
                "activeTrackArtist" to track.artist.take(200),
                "activeTrackAlbum" to track.album.take(200),
                "activeTrackGenre" to track.genre.take(80),
                "activeTrackStreamUrl" to track.streamUrl.take(1000),
                "activeTrackArtworkUrl" to track.artworkUrl?.takeIf { it.startsWith("http") }?.take(1000),
                "activeTrackDurationMs" to track.durationMs.coerceIn(0L, 86_400_000L),
                "playbackPositionMs" to playbackPositionMs.coerceIn(0L, 86_400_000L),
                "playingNow" to playingNow,
                "lastChangedByUid" to uid,
                "lastChangedByName" to displayName,
                "syncVersion" to nextSyncVersion.coerceAtLeast(2L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            database.collection("jam_rooms").document(roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun setAnyoneCanControl(roomCode: String, allowed: Boolean): Result<Unit> {
        val database = db ?: return Result.failure(IllegalStateException("Cloud Listen Together is unavailable right now"))
        val roomPath = "jam_rooms/$roomCode"
        return try {
            database.collection("jam_rooms").document(roomCode).update(
                mapOf(
                    "anyoneCanControl" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<JamRoom?> {
        val database = db ?: return flowOf(null)
        if (auth?.currentUser == null || roomCode.isBlank()) return flowOf(null)
        val roomPath = "jam_rooms/$roomCode"
        return callbackFlow<JamRoom?> {
            val registration = database.collection("jam_rooms")
                .document(roomCode)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.GET, roomPath)
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val room = snapshot.toObject(
                            JamRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        trySend(room)
                    } else {
                        trySend(null)
                    }
                }
            awaitClose { registration.remove() }
        }.catch { emit(null) }
    }

    fun observeMyJoinedRooms(userId: String): Flow<List<JoinedRoomRef>> {
        val database = db ?: return flowOf(emptyList())
        if (auth?.currentUser == null || userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/joined_rooms"
        return callbackFlow {
            val registration = database.collection("users")
                .document(userId)
                .collection("joined_rooms")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(20)
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, path)
                        close(error)
                        return@addSnapshotListener
                    }
                    val list = snapshots?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            JoinedRoomRef::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }.catch { emit(emptyList()) }
    }
}
