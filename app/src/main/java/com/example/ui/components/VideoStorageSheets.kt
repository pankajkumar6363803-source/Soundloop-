package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.VideoSaveMode
import com.example.data.remote.VideoStorageStore
import com.example.ui.theme.EmeraldPulse

/**
 * Shown once on first launch right after splash: asks the user where SoundLoop should
 * save offline videos & audio using Android's zero-broad-permission folder picker (SAF),
 * MediaStore Gallery, or private inside-app storage.
 */
@Composable
fun StartupStorageSetupDialog(
    isDark: Boolean,
    storageStore: VideoStorageStore,
    onPickFolder: () -> Unit,
    onChooseGallery: () -> Unit,
    onChooseInApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColor = if (isDark) Color(0xFF141822).copy(alpha = 0.96f) else Color(0xFFF8FAFC).copy(alpha = 0.98f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF64748B)
    val borderBrush = Brush.verticalGradient(
        if (isDark) listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
        else listOf(Color.White, Color.Black.copy(alpha = 0.08f))
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(surfaceColor)
                .border(1.dp, borderBrush, RoundedCornerShape(28.dp))
                .padding(22.dp)
                .testTag("startup_storage_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(EmeraldPulse.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = "Storage permission",
                    tint = EmeraldPulse,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Allow Storage & Save Location",
                    color = textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose where downloaded videos should be saved on your phone — pick any folder, save to Gallery, or keep them inside SoundLoop.",
                    color = textMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StorageOptionCard(
                    icon = Icons.Filled.FolderOpen,
                    title = "Choose Phone Folder",
                    subtitle = storageStore.customFolderLabel?.let { "Current: $it" } ?: "Grant folder access to save directly there",
                    selected = storageStore.defaultMode == VideoSaveMode.CUSTOM_FOLDER && storageStore.hasValidCustomFolder(),
                    isDark = isDark,
                    onClick = onPickFolder
                )
                StorageOptionCard(
                    icon = Icons.Filled.VideoLibrary,
                    title = "Save Inside SoundLoop App",
                    subtitle = "Private offline storage • Plays inside Downloads",
                    selected = storageStore.defaultMode == VideoSaveMode.APP_INTERNAL,
                    isDark = isDark,
                    onClick = onChooseInApp
                )
                StorageOptionCard(
                    icon = Icons.Filled.PhoneAndroid,
                    title = "Gallery (Movies/SoundLoop)",
                    subtitle = "Appears in Phone Gallery & Files app",
                    selected = storageStore.defaultMode == VideoSaveMode.GALLERY_MOVIES,
                    isDark = isDark,
                    onClick = onChooseGallery
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Not now", color = textMuted, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = onPickFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF06150E)),
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("startup_choose_folder_btn")
                ) {
                    Text("Allow Folder", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Frosted glass bottom sheet allowing the user to pick whether to save a downloaded video
 * to a custom phone folder (SAF), Movies/SoundLoop Gallery, or privately inside SoundLoop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoDownloadDestinationSheet(
    title: String = "Save Video To",
    isDark: Boolean,
    storageStore: VideoStorageStore,
    onPickFolder: () -> Unit,
    onConfirm: (VideoSaveMode, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDark) Color(0xFF111520).copy(alpha = 0.96f) else Color(0xFFF8FAFC).copy(alpha = 0.98f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF64748B)

    var selectedMode by remember { mutableStateOf(storageStore.defaultMode) }
    var rememberChoice by remember { mutableStateOf(storageStore.alwaysUseDefault) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.54f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.16f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("download_destination_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose folder storage or keep this video inside SoundLoop.",
                    color = textMuted,
                    fontSize = 12.sp
                )
            }

            StorageOptionCard(
                icon = Icons.Filled.FolderOpen,
                title = "Phone Folder",
                subtitle = if (storageStore.hasValidCustomFolder()) {
                    "Folder: ${storageStore.customFolderLabel ?: "Selected"} (tap Change to switch)"
                } else {
                    "Tap to grant folder access on phone"
                },
                selected = selectedMode == VideoSaveMode.CUSTOM_FOLDER,
                isDark = isDark,
                trailingLabel = if (storageStore.hasValidCustomFolder()) "Change" else "Choose",
                onTrailingClick = onPickFolder,
                onClick = {
                    if (!storageStore.hasValidCustomFolder()) {
                        onPickFolder()
                    } else {
                        selectedMode = VideoSaveMode.CUSTOM_FOLDER
                    }
                }
            )

            StorageOptionCard(
                icon = Icons.Filled.VideoLibrary,
                title = "Inside SoundLoop App",
                subtitle = "Offline private storage • Appears in You → Downloads",
                selected = selectedMode == VideoSaveMode.APP_INTERNAL,
                isDark = isDark,
                onClick = { selectedMode = VideoSaveMode.APP_INTERNAL }
            )

            StorageOptionCard(
                icon = Icons.Filled.PhoneAndroid,
                title = "Movies / SoundLoop (Gallery)",
                subtitle = "Visible in Phone Gallery & Files app",
                selected = selectedMode == VideoSaveMode.GALLERY_MOVIES,
                isDark = isDark,
                onClick = { selectedMode = VideoSaveMode.GALLERY_MOVIES }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Always save here automatically",
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = rememberChoice,
                    onCheckedChange = { rememberChoice = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldPulse
                    )
                )
            }

            Button(
                onClick = {
                    if (selectedMode == VideoSaveMode.CUSTOM_FOLDER && !storageStore.hasValidCustomFolder()) {
                        onPickFolder()
                    } else {
                        onConfirm(selectedMode, rememberChoice)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF06150E)),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("download_destination_confirm_btn")
            ) {
                Text("Save Video", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StorageOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    isDark: Boolean,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> EmeraldPulse.copy(alpha = if (isDark) 0.16f else 0.14f)
        isDark -> Color.White.copy(alpha = 0.06f)
        else -> Color.Black.copy(alpha = 0.04f)
    }
    val border = if (selected) EmeraldPulse.copy(alpha = 0.72f) else {
        if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    }
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF64748B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) EmeraldPulse else textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingLabel != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
                    .clickable(onClick = onTrailingClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(trailingLabel, color = textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Selected",
                tint = EmeraldPulse,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
