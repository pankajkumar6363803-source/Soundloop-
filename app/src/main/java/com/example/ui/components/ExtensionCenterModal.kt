package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.extension.ExtensionRedeemResult
import com.example.data.extension.SoundLoopExtension
import com.example.data.model.ApiProviderCategory
import com.example.data.model.MusicApiProvider
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtensionCenterBottomSheet(
    extensions: List<SoundLoopExtension>,
    lastRedeemResult: ExtensionRedeemResult?,
    enabledApiProviders: Set<String>,
    customApiUrl: String,
    glassEnabled: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onRedeemCode: (String) -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onToggleApiProvider: (String, Boolean) -> Unit,
    onSaveCustomApiUrl: (String) -> Unit,
    onClearRedeemResult: () -> Unit,
    onEnableAllApis: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputCode by remember { mutableStateOf("") }
    var apiUrlInput by remember(customApiUrl) { mutableStateOf(customApiUrl) }
    var selectedApiCategory by remember { mutableStateOf(ApiProviderCategory.INDIA_MUSIC) }
    var apiSearchQuery by remember { mutableStateOf("") }
    var visibleApiLimit by remember { mutableStateOf(18) }

    val quickCodes = listOf(
        "WORLD_STREAM_PRO",
        "BOLLYWOOD_HQ",
        "BHOJPURI_BLAST",
        "PUNJABI_DRIFT",
        "SUPER_BASS_8D",
        "VINYL_STUDIO_RETRO",
        "CYBERPUNK_NEON",
        "NIGHTCORE_LOFI_FX",
        "GODMODE"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (glassEnabled) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier.testTag("extension_center_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrostedGlassSurface(
                        glassEnabled = glassEnabled,
                        shape = CircleShape,
                        accentColor = CyanWave,
                        tintAlpha = 0.6f,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp)) {
                            Icon(Icons.Filled.Extension, contentDescription = null, tint = CyanWave)
                        }
                    }
                    Column {
                        Text(
                            text = "Extensions & Plugin Center",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Worldwide Streams • Custom APIs • Studio Mods",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanWave
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("extension_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Celebratory Banner on Successful Redeem
            AnimatedVisibility(
                visible = lastRedeemResult != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut()
            ) {
                when (lastRedeemResult) {
                    is ExtensionRedeemResult.Success -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF00291D),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, EmeraldPulse),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldPulse)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = lastRedeemResult.extension.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldPulse
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearRedeemResult,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = lastRedeemResult.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    lastRedeemResult.extension.capabilities.forEach { cap ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = cap, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is ExtensionRedeemResult.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF330B10),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF4757)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lastRedeemResult.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFB4BC)
                                )
                                IconButton(onClick = onClearRedeemResult, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = Color(0xFFFFB4BC), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    null -> {}
                }
            }

            // Extension Code / API URL Input Box
            FrostedGlassSurface(
                glassEnabled = glassEnabled,
                shape = RoundedCornerShape(22.dp),
                accentColor = CyanWave,
                tintAlpha = 0.5f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = AmberPro, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enter Extension Code or Custom API URL",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Text(
                        text = "Paste any extension code (e.g. WORLD_STREAM_PRO, GODMODE) or custom audio stream API URL to unlock features immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it },
                        placeholder = { Text("Code or https://my-music-api.com...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanWave,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
                        ),
                        trailingIcon = {
                            if (inputCode.isNotBlank()) {
                                IconButton(onClick = { inputCode = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("extension_code_input")
                    )

                    Button(
                        onClick = {
                            if (inputCode.isNotBlank()) {
                                onRedeemCode(inputCode)
                                inputCode = ""
                            }
                        },
                        enabled = inputCode.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanWave),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_extension_btn")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = Color(0xFF00212B))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install & Activate Extension", color = Color(0xFF00212B), fontWeight = FontWeight.Bold)
                    }

                    // Quick Tap Sample Codes
                    Text(
                        text = "One-Tap Official Test Codes:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCodes.forEach { code ->
                            FilterChip(
                                selected = false,
                                onClick = { onRedeemCode(code) },
                                label = { Text(code) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (code == "GODMODE") Icons.Filled.FlashOn else Icons.Filled.Extension,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (code == "GODMODE") AmberPro else CyanWave
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("quick_code_$code")
                            )
                        }
                    }
                }
            }

            // World & All-India Multi-API Streaming Engine Control Hub
            FrostedGlassSurface(
                glassEnabled = glassEnabled,
                shape = RoundedCornerShape(22.dp),
                accentColor = EmeraldPulse,
                tintAlpha = 0.48f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_providers_hub")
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                            val audioProvidersCount = remember {
                                MusicApiProvider.entries.count { it.category != ApiProviderCategory.HD_VIDEO }
                            }
                            Column {
                                Text(
                                    text = "All-India & World Music APIs ($audioProvidersCount)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${MusicApiProvider.entries.count { it.category != ApiProviderCategory.HD_VIDEO && it.id in enabledApiProviders }}/$audioProvidersCount Full-Song HD Audio Engines Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPulse
                                )
                            }
                        }
                        if (enabledApiProviders.size < MusicApiProvider.entries.size) {
                            OutlinedButton(
                                onClick = onEnableAllApis,
                                shape = CircleShape,
                                modifier = Modifier.testTag("enable_all_apis_btn")
                            ) {
                                Text("All On", color = EmeraldPulse)
                            }
                        }
                    }

                    // Fast Category Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(ApiProviderCategory.entries.filter { it != ApiProviderCategory.HD_VIDEO }) { category ->
                            val count = remember(category) {
                                if (category == ApiProviderCategory.ALL) {
                                    MusicApiProvider.entries.count { it.category != ApiProviderCategory.HD_VIDEO }
                                } else {
                                    MusicApiProvider.entries.count { it.category == category }
                                }
                            }
                            FilterChip(
                                selected = selectedApiCategory == category,
                                onClick = {
                                    selectedApiCategory = category
                                    visibleApiLimit = 18
                                },
                                label = { Text("${category.label} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPulse.copy(alpha = 0.25f),
                                    selectedLabelColor = EmeraldPulse
                                ),
                                modifier = Modifier.testTag("api_cat_${category.name.lowercase()}")
                            )
                        }
                    }

                    // Instant Search across all 500 APIs
                    val focusManager = LocalFocusManager.current
                    OutlinedTextField(
                        value = apiSearchQuery,
                        onValueChange = {
                            apiSearchQuery = it
                            visibleApiLimit = 18
                        },
                        placeholder = { Text("Search ${MusicApiProvider.entries.size} APIs (e.g. JioSaavn, iTunes, Deezer, LrcLib...)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Search,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (apiSearchQuery.isNotBlank()) {
                                IconButton(onClick = { apiSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear API search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPulse,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_search_input")
                    )

                    val filteredProviders = remember(selectedApiCategory, apiSearchQuery) {
                        val q = apiSearchQuery.trim().lowercase()
                        MusicApiProvider.entries.filter { p ->
                            if (p.category == ApiProviderCategory.HD_VIDEO) return@filter false
                            val matchCat = selectedApiCategory == ApiProviderCategory.ALL || p.category == selectedApiCategory
                            val matchQuery = q.isBlank() ||
                                p.title.lowercase().contains(q) ||
                                p.subtitle.lowercase().contains(q) ||
                                p.badge.lowercase().contains(q)
                            matchCat && matchQuery
                        }
                    }
                    val visibleProviders = remember(filteredProviders, visibleApiLimit, apiSearchQuery) {
                        val cap = if (apiSearchQuery.isNotBlank()) maxOf(visibleApiLimit, 36) else visibleApiLimit
                        filteredProviders.take(cap)
                    }

                    visibleProviders.forEach { provider ->
                        val isProviderEnabled = provider.id in enabledApiProviders
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isProviderEnabled) Color.White.copy(alpha = 0.06f)
                                    else Color.White.copy(alpha = 0.02f)
                                )
                                .clickable { onToggleApiProvider(provider.id, !isProviderEnabled) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = provider.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isProviderEnabled) EmeraldPulse.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f)
                                    ) {
                                        Text(
                                            text = provider.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isProviderEnabled) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = provider.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isProviderEnabled,
                                onCheckedChange = { onToggleApiProvider(provider.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldPulse,
                                    checkedTrackColor = EmeraldPulse.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("api_switch_${provider.id.lowercase()}")
                            )
                        }
                    }

                    if (filteredProviders.size > visibleProviders.size) {
                        val remainingCount = filteredProviders.size - visibleProviders.size
                        val nextBatch = minOf(45, remainingCount)
                        TextButton(
                            onClick = { visibleApiLimit += 45 },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("show_all_filtered_apis_btn")
                        ) {
                            Text(
                                text = "Show $nextBatch more ($remainingCount remaining)",
                                color = CyanWave,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SettingsInputAntenna, contentDescription = null, tint = CyanWave, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Custom Music API Endpoint URL",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    OutlinedTextField(
                        value = apiUrlInput,
                        onValueChange = { apiUrlInput = it },
                        placeholder = { Text("https://api.example.com/songs") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPulse,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_api_url_input")
                    )

                    Button(
                        onClick = { onSaveCustomApiUrl(apiUrlInput.trim()) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_custom_api_btn")
                    ) {
                        Text(
                            text = if (apiUrlInput.isBlank()) "Clear Custom API" else "Connect & Save API Endpoint",
                            color = Color(0xFF002116),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Installed & Available Extensions Catalog
            Text(
                text = "Installed & Active Extensions (${extensions.count { it.isEnabled }}/${extensions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            extensions.forEach { ext ->
                ExtensionCardItem(
                    extension = ext,
                    glassEnabled = glassEnabled,
                    accentColor = accentColor,
                    onToggle = { enabled -> onToggleExtension(ext.code, enabled) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtensionCardItem(
    extension: SoundLoopExtension,
    glassEnabled: Boolean,
    accentColor: Color,
    onToggle: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (extension.isEnabled) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
            }
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (extension.isEnabled) extension.category.badgeColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ext_item_${extension.code.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = extension.category.badgeColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = extension.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = extension.category.badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Column {
                        Text(
                            text = extension.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (extension.isEnabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Code: ${extension.code} • ${extension.author}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = extension.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = extension.category.badgeColor,
                        checkedTrackColor = extension.category.badgeColor.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("toggle_ext_${extension.code.lowercase()}")
                )
            }

            Text(
                text = extension.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Capabilities Pill Chips
            if (extension.capabilities.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    extension.capabilities.take(3).forEach { cap ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.06f)
                        ) {
                            Text(
                                text = "• $cap",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
