package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ConnectedAccountsStore
import com.example.data.remote.LinkedPlatform
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedAccountsSheet(
    accountsStore: ConnectedAccountsStore,
    isDark: Boolean,
    onSynced: (LinkedPlatform) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sheetBg = if (isDark) Color(0xFF101218).copy(alpha = 0.94f) else Color(0xFFF6F7F9).copy(alpha = 0.96f)
    val textPrimary = if (isDark) Color.White else Color(0xFF111318)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF5E6472)
    val glassFill = if (isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.045f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.78f)))
    }
    val glassBorder = if (isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.07f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.08f)))
    }

    var editingPlatform by remember { mutableStateOf<LinkedPlatform?>(null) }
    var draftInput by remember { mutableStateOf("") }
    var linkingPlatform by remember { mutableStateOf<LinkedPlatform?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.16f))
            )
        },
        modifier = Modifier.testTag("connected_accounts_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Connected Accounts",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "Sync your music taste to both Home & Video feeds",
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = textPrimary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(glassFill)
                    .border(0.85.dp, glassBorder, RoundedCornerShape(22.dp))
            ) {
                LinkedPlatform.entries.forEachIndexed { idx, platform ->
                    val st = accountsStore.getState(platform)
                    val isBusy = linkingPlatform == platform
                    val isEditing = editingPlatform == platform
                    val icon = when (platform) {
                        LinkedPlatform.YOUTUBE -> Icons.Filled.PlayArrow
                        LinkedPlatform.YOUTUBE_MUSIC -> Icons.Filled.MusicNote
                        LinkedPlatform.SPOTIFY -> Icons.Filled.GraphicEq
                    }
                    val accentDot = when (platform) {
                        LinkedPlatform.YOUTUBE -> Color(0xFFFF4D4F)
                        LinkedPlatform.YOUTUBE_MUSIC -> Color(0xFFFF7A45)
                        LinkedPlatform.SPOTIFY -> Color(0xFF1DB954)
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accentDot.copy(alpha = 0.16f))
                                    .border(0.7.dp, accentDot.copy(alpha = 0.42f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = accentDot, modifier = Modifier.size(20.dp))
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = platform.displayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    if (st.isLinked) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Linked", tint = accentDot, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Text(
                                    text = if (st.isLinked) {
                                        "${st.accountLabel} • ${st.syncedTracks.size} tracks synced"
                                    } else {
                                        "Not linked • Tap to connect"
                                    },
                                    fontSize = 12.sp,
                                    color = textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = textPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else if (st.isLinked) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(accentDot.copy(alpha = 0.16f))
                                            .clickable {
                                                linkingPlatform = platform
                                                scope.launch {
                                                    val res = accountsStore.resync(platform)
                                                    linkingPlatform = null
                                                    if (res.isSuccess) {
                                                        Toast.makeText(context, "${platform.displayName} refreshed!", Toast.LENGTH_SHORT).show()
                                                        onSynced(platform)
                                                    } else {
                                                        Toast.makeText(context, res.exceptionOrNull()?.message ?: "Refresh failed", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Sync", color = accentDot, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                                            .clickable {
                                                accountsStore.unlink(platform)
                                                Toast.makeText(context, "${platform.displayName} unlinked", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Unlink", color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White else Color(0xFF111318))
                                        .clickable {
                                            editingPlatform = if (isEditing) null else platform
                                            draftInput = st.sourceUrl
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                        .testTag("link_btn_${platform.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEditing) "Cancel" else "Link",
                                        color = if (isDark) Color(0xFF101216) else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (isEditing && !st.isLinked) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                                        .border(
                                            0.7.dp,
                                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Link, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (draftInput.isEmpty()) {
                                            Text(platform.hintPlaceholder, color = textSecondary, fontSize = 13.sp)
                                        }
                                        BasicTextField(
                                            value = draftInput,
                                            onValueChange = { draftInput = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary, fontSize = 13.sp),
                                            cursorBrush = SolidColor(textPrimary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("link_input_${platform.name.lowercase()}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(platform.webLaunchUrl))
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = textPrimary, modifier = Modifier.size(15.dp))
                                            Text("Open ${platform.displayName}", color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(accentDot)
                                            .clickable {
                                                val value = draftInput.trim()
                                                if (value.isEmpty()) {
                                                    Toast.makeText(context, "Paste a link or enter @handle", Toast.LENGTH_SHORT).show()
                                                    return@clickable
                                                }
                                                linkingPlatform = platform
                                                scope.launch {
                                                    val res = accountsStore.linkAccount(platform, value)
                                                    linkingPlatform = null
                                                    if (res.isSuccess) {
                                                        editingPlatform = null
                                                        draftInput = ""
                                                        Toast.makeText(context, "${platform.displayName} synced to Home & Video!", Toast.LENGTH_SHORT).show()
                                                        onSynced(platform)
                                                    } else {
                                                        Toast.makeText(context, res.exceptionOrNull()?.message ?: "Could not link", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Connect & Sync", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (idx < LinkedPlatform.entries.lastIndex) {
                            HorizontalDivider(
                                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f),
                                modifier = Modifier.padding(start = 66.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Paste any public playlist link, channel URL, @handle, or favorite artist from YouTube, YouTube Music, or Spotify. Your Home songs and SoundLoop Video feed will sync automatically.",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
