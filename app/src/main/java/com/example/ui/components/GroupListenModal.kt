package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.Track
import com.example.data.repository.authStateFlow
import com.example.ui.GroupListenViewModel
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenTogetherBottomSheet(
    currentTrack: Track?,
    getPositionMs: () -> Long,
    isPlaying: Boolean,
    glassEnabled: Boolean,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = auth?.currentUser)

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Silent Credential Manager sign-in attempt on open when signed out
    LaunchedEffect(currentUser?.uid, auth) {
        if (auth != null && currentUser == null) {
            isSigningIn = true
            runCatching {
                attemptGoogleSignIn(
                    context = context,
                    silentOnly = true
                )
            }
            isSigningIn = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (glassEnabled) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier.testTag("listen_together_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FrostedGlassSurface(
                        glassEnabled = glassEnabled,
                        shape = CircleShape,
                        accentColor = EmeraldPulse,
                        tintAlpha = 0.62f,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = EmeraldPulse)
                        }
                    }
                    Column {
                        Text(
                            text = "Listen Together",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Real-time group playback with friends",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("listen_together_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Listen Together")
                }
            }

            if (auth == null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Group sync service is currently unavailable. Please check your internet connection and Google Play Services.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val signedInUser = currentUser
                if (signedInUser == null) {
                    ListenTogetherSignInGate(
                        glassEnabled = glassEnabled,
                        isSigningIn = isSigningIn,
                        authError = authError,
                        onGoogleSignInClick = {
                            scope.launch {
                                isSigningIn = true
                                authError = null
                                val res = attemptGoogleSignIn(context = context, silentOnly = false)
                                isSigningIn = false
                                res.onFailure { err ->
                                    if (err !is GetCredentialCancellationException) {
                                        authError = err.localizedMessage ?: "Google Sign-In failed. Try again."
                                    }
                                }
                            }
                        }
                    )
                } else {
                    key(signedInUser.uid) {
                        val groupVm: GroupListenViewModel = viewModel(
                            key = signedInUser.uid,
                            factory = GroupListenViewModel.Factory
                        )
                        val groupState by groupVm.uiState.collectAsStateWithLifecycle()

                        LaunchedEffect(groupState.statusMessage) {
                            groupState.statusMessage?.let {
                                onShowMessage(it)
                                groupVm.clearMessages()
                            }
                        }

                        AuthenticatedGroupRoomContent(
                            user = signedInUser,
                            groupVm = groupVm,
                            currentTrack = currentTrack,
                            getPositionMs = getPositionMs,
                            isPlaying = isPlaying,
                            glassEnabled = glassEnabled,
                            onShowMessage = onShowMessage,
                            onSignOutClick = {
                                scope.launch {
                                    groupVm.detachBeforeSignOut()
                                    withContext(NonCancellable) {
                                        runCatching {
                                            CredentialManager.create(context)
                                                .clearCredentialState(ClearCredentialStateRequest())
                                        }
                                        runCatching { auth.signOut() }
                                    }
                                    onShowMessage("Signed out from Listen Together")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListenTogetherSignInGate(
    glassEnabled: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit
) {
    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(22.dp),
        accentColor = CyanWave,
        tintAlpha = 0.5f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(EmeraldPulse, CyanWave))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = Color(0xFF002116),
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = "Group Live Music Sync Room",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sign in with Google to create or join a live music room with friends. Whenever anyone changes a song, pauses, plays, or seeks, every member's player updates together in real time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!authError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF330B10),
                    border = BorderStroke(1.dp, Color(0xFFFF4757)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFB4BC),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onGoogleSignInClick,
                enabled = !isSigningIn,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_sign_in_btn")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF002116)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connecting Google Account...", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.Login, contentDescription = null, tint = Color(0xFF002116))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign in with Google", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedGroupRoomContent(
    user: FirebaseUser,
    groupVm: GroupListenViewModel,
    currentTrack: Track?,
    getPositionMs: () -> Long,
    isPlaying: Boolean,
    glassEnabled: Boolean,
    onShowMessage: (String) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val groupState by groupVm.uiState.collectAsStateWithLifecycle()

    var roomNameInput by remember { mutableStateOf("") }
    var customCodeInput by remember { mutableStateOf("") }
    var joinCodeInput by remember { mutableStateOf("") }
    var anyoneCanControlOnCreate by remember { mutableStateOf(true) }

    // Signed-in User Account Strip
    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(18.dp),
        accentColor = EmeraldPulse,
        tintAlpha = 0.42f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldPulse)
                Column {
                    Text(
                        text = user.displayName ?: "Signed-In Listener",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email ?: user.uid.take(12),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                onClick = onSignOutClick,
                modifier = Modifier.testTag("google_sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberPro)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sign Out", color = AmberPro)
            }
        }
    }

    // Error Banner
    groupState.errorMessage?.let { err ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF330B10),
            border = BorderStroke(1.dp, Color(0xFFFF4757)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB4BC),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { groupVm.clearMessages() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss error", tint = Color(0xFFFFB4BC), modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    // Active Connected Room Card
    val activeRoom = groupState.activeRoom
    if (activeRoom != null) {
        val isHost = activeRoom.hostUid == user.uid
        FrostedGlassSurface(
            glassEnabled = glassEnabled,
            shape = RoundedCornerShape(22.dp),
            accentColor = EmeraldPulse,
            tintAlpha = 0.58f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_room_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeRoom.roomName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${activeRoom.memberCount} Listening Together • ${if (isHost) "You are Host" else "Host: ${activeRoom.hostName}"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = EmeraldPulse.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, EmeraldPulse)
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPulse,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Big Room Code Copy & Share Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ROOM CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeRoom.roomCode,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyanWave
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("SoundLoop Room Code", activeRoom.roomCode))
                                    onShowMessage("Room code ${activeRoom.roomCode} copied!")
                                },
                                modifier = Modifier.testTag("copy_room_code_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Room Code", tint = CyanWave)
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my SoundLoop Listen Together room \"${activeRoom.roomName}\"! Open SoundLoop > Listen Together and enter code: ${activeRoom.roomCode}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Invite Friends to Room"))
                                },
                                modifier = Modifier.testTag("share_room_code_btn")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Invite Friends", tint = EmeraldPulse)
                            }
                        }
                    }
                }

                // Now Synced Song Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = CyanWave, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (activeRoom.activeTrackTitle.isNotBlank()) {
                            "Synced: ${activeRoom.activeTrackTitle} • by ${activeRoom.lastChangedByName}"
                        } else {
                            "Play any cloud song to sync everyone immediately!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Everyone Can Change Song",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "When ON, any friend changing song or seeking updates all listeners",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activeRoom.anyoneCanControl,
                            onCheckedChange = { groupVm.toggleAnyoneCanControl(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EmeraldPulse,
                                checkedTrackColor = EmeraldPulse.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.testTag("anyone_can_control_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentTrack != null && currentTrack.streamUrl.startsWith("http") &&
                        (isHost || activeRoom.anyoneCanControl)
                    ) {
                        Button(
                            onClick = {
                                groupVm.syncPlaybackToRoom(currentTrack, getPositionMs(), isPlaying)
                                onShowMessage("Synced \"${currentTrack.title}\" to room!")
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanWave),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_current_song_btn")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = Color(0xFF00212B), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Current Song", color = Color(0xFF00212B), fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { groupVm.leaveRoom() },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(if (currentTrack != null) 0.7f else 1f)
                            .testTag("leave_room_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Leave")
                    }
                }
            }
        }
    }

    // Join Existing Room Card
    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(20.dp),
        accentColor = CyanWave,
        tintAlpha = 0.45f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Join Friend's Room",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            OutlinedTextField(
                value = joinCodeInput,
                onValueChange = { joinCodeInput = it.uppercase() },
                placeholder = { Text("Enter Room Code (e.g. K7X9P2)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanWave,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_room_code_input")
            )
            Button(
                onClick = {
                    if (joinCodeInput.isNotBlank()) {
                        groupVm.joinRoom(joinCodeInput)
                        joinCodeInput = ""
                    }
                },
                enabled = joinCodeInput.trim().length >= 4 && !groupState.isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = CyanWave),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_room_btn")
            ) {
                Text("Join & Sync Live", color = Color(0xFF00212B), fontWeight = FontWeight.Bold)
            }
        }
    }

    // Create New Listen Together Room Card
    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(20.dp),
        accentColor = EmeraldPulse,
        tintAlpha = 0.45f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = EmeraldPulse)
                Text(
                    text = "Create New Listen Together Room",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            OutlinedTextField(
                value = roomNameInput,
                onValueChange = { roomNameInput = it },
                placeholder = { Text("Room Name (e.g. Late Night Vibes)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_name_input")
            )
            OutlinedTextField(
                value = customCodeInput,
                onValueChange = { customCodeInput = it.uppercase() },
                placeholder = { Text("Optional Custom Code (or leave blank)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_custom_code_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Allow anyone in room to change songs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = anyoneCanControlOnCreate,
                    onCheckedChange = { anyoneCanControlOnCreate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = EmeraldPulse,
                        checkedTrackColor = EmeraldPulse.copy(alpha = 0.35f)
                    )
                )
            }
            Button(
                onClick = {
                    val effectiveName = roomNameInput.trim().ifBlank { "${user.displayName ?: "My"} Listening Room" }
                    groupVm.createRoom(
                        roomName = effectiveName,
                        customCode = customCodeInput.takeIf { it.isNotBlank() },
                        initialTrack = currentTrack,
                        playbackPositionMs = getPositionMs(),
                        playingNow = isPlaying,
                        anyoneCanControl = anyoneCanControlOnCreate
                    )
                    roomNameInput = ""
                    customCodeInput = ""
                },
                enabled = !groupState.isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_btn")
            ) {
                if (groupState.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF002116))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Create Room & Invite Friends", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
            }
        }
    }

    // Recent / Saved Rooms
    if (groupState.joinedRooms.isNotEmpty()) {
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        Text(
            text = "Your Recent Sync Rooms",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        groupState.joinedRooms.forEach { saved ->
            val isCurrent = groupState.activeRoomCode == saved.roomId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCurrent) EmeraldPulse.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isCurrent && !groupState.isBusy) {
                        groupVm.joinRoom(saved.roomId)
                    }
                    .testTag("saved_room_${saved.roomId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = saved.roomName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Code: ${saved.roomId} • ${saved.role}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanWave
                        )
                    }
                    if (isCurrent) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = EmeraldPulse)
                    } else {
                        Text("Join", style = MaterialTheme.typography.labelLarge, color = EmeraldPulse)
                    }
                }
            }
        }
    }
}

private suspend fun attemptGoogleSignIn(
    context: Context,
    silentOnly: Boolean
): Result<FirebaseUser> {
    val credentialManager = CredentialManager.create(context)
    val webClientId = context.getString(R.string.default_web_client_id)

    val option = if (silentOnly) {
        GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .setServerClientId(webClientId)
            .build()
    } else {
        GetSignInWithGoogleOption.Builder(webClientId).build()
    }

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()

    return try {
        val result = credentialManager.getCredential(
            context = context,
            request = request
        )
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Google authentication succeeded without Firebase user"))
            Result.success(user)
        } else {
            Result.failure(IllegalStateException("Unsupported credential type"))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
