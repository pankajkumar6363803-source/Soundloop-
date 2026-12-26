package com.example.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.JamRoom
import com.example.data.model.JoinedRoomRef
import com.example.data.model.Track
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.data.repository.GroupListenRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GroupListenUiState(
    val userId: String = "",
    val activeRoomCode: String? = null,
    val activeRoom: JamRoom? = null,
    val joinedRooms: List<JoinedRoomRef> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GroupListenViewModel(
    private val repository: GroupListenRepository,
    private val currentUserId: String
) : ViewModel() {

    private val activeRoomCodeFlow = MutableStateFlow<String?>(null)
    private val isBusyFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val errorMessageFlow = MutableStateFlow<String?>(null)

    @Volatile
    var lastSelfPushedSyncVersion: Long = 0L
        private set

    private var syncJob: Job? = null

    private val activeRoomFlow = activeRoomCodeFlow.flatMapLatest { code ->
        if (code.isNullOrBlank()) flowOf(null)
        else repository.observeRoom(code)
    }

    private val joinedRoomsFlow = repository.observeMyJoinedRooms(currentUserId)

    val uiState: StateFlow<GroupListenUiState> = combine(
        activeRoomCodeFlow,
        activeRoomFlow,
        joinedRoomsFlow,
        isBusyFlow,
        combine(statusMessageFlow, errorMessageFlow) { s, e -> s to e }
    ) { roomCode, room, joined, busy, msgs ->
        GroupListenUiState(
            userId = currentUserId,
            activeRoomCode = roomCode,
            activeRoom = room,
            joinedRooms = joined,
            isBusy = busy,
            statusMessage = msgs.first,
            errorMessage = msgs.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GroupListenUiState(userId = currentUserId)
    )

    fun createRoom(
        roomName: String,
        customCode: String?,
        initialTrack: Track?,
        playbackPositionMs: Long,
        playingNow: Boolean,
        anyoneCanControl: Boolean
    ) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            errorMessageFlow.value = null
            val res = repository.createRoom(
                roomName = roomName,
                customCode = customCode,
                initialTrack = initialTrack,
                playbackPositionMs = playbackPositionMs,
                playingNow = playingNow,
                anyoneCanControl = anyoneCanControl
            )
            isBusyFlow.value = false
            res.onSuccess { room ->
                lastSelfPushedSyncVersion = room.syncVersion
                activeRoomCodeFlow.value = room.roomCode
                statusMessageFlow.value = "Room ${room.roomCode} created! Share code so friends can listen together."
            }.onFailure { err ->
                errorMessageFlow.value = friendlyFirestoreErrorMessage(err)
            }
        }
    }

    fun joinRoom(roomCode: String) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            errorMessageFlow.value = null
            val res = repository.joinRoom(roomCode)
            isBusyFlow.value = false
            res.onSuccess { room ->
                activeRoomCodeFlow.value = room.roomCode
                statusMessageFlow.value = "Joined ${room.roomName} (${room.roomCode}) • Syncing live!"
            }.onFailure { err ->
                errorMessageFlow.value = friendlyFirestoreErrorMessage(err)
            }
        }
    }

    fun leaveRoom() {
        val code = activeRoomCodeFlow.value ?: return
        syncJob?.cancel()
        activeRoomCodeFlow.value = null
        viewModelScope.launch {
            repository.leaveRoom(code)
            statusMessageFlow.value = "Left Listen Together room $code"
        }
    }

    fun detachBeforeSignOut() {
        val code = activeRoomCodeFlow.value
        syncJob?.cancel()
        activeRoomCodeFlow.value = null
        if (code != null) {
            viewModelScope.launch {
                repository.leaveRoom(code)
            }
        }
    }

    fun toggleAnyoneCanControl(allowed: Boolean) {
        val room = uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            val res = repository.setAnyoneCanControl(room.roomCode, allowed)
            res.onSuccess {
                statusMessageFlow.value = if (allowed) {
                    "Everyone in room can change songs together"
                } else {
                    "Only Host can change songs now"
                }
            }.onFailure { err ->
                errorMessageFlow.value = friendlyFirestoreErrorMessage(err)
            }
        }
    }

    fun syncPlaybackToRoom(
        track: Track,
        playbackPositionMs: Long,
        playingNow: Boolean
    ) {
        val room = uiState.value.activeRoom ?: return
        val canControl = room.hostUid == currentUserId || room.anyoneCanControl
        if (!canControl) return
        if (!track.streamUrl.startsWith("http")) {
            statusMessageFlow.value = "Only cloud songs can sync to all room listeners"
            return
        }
        val nextVer = maxOf(room.syncVersion, lastSelfPushedSyncVersion) + 1L
        lastSelfPushedSyncVersion = nextVer

        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            val res = repository.pushRoomPlaybackSync(
                roomCode = room.roomCode,
                track = track,
                playbackPositionMs = playbackPositionMs,
                playingNow = playingNow,
                nextSyncVersion = nextVer
            )
            res.onFailure { err ->
                errorMessageFlow.value = friendlyFirestoreErrorMessage(err)
            }
        }
    }

    fun clearMessages() {
        statusMessageFlow.value = null
        errorMessageFlow.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val db = runCatching {
                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                }.getOrNull()
                val auth = runCatching { Firebase.auth }.getOrNull()
                val uid = auth?.currentUser?.uid.orEmpty()
                GroupListenViewModel(
                    repository = GroupListenRepository(db = db, auth = auth),
                    currentUserId = uid
                )
            }
        }
    }
}
