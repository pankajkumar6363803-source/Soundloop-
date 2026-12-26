package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ArtworkCornerStyle
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricsFontScale
import com.example.data.model.LyricsTextAlignment
import com.example.data.model.MiniPlayerProgressStyle
import com.example.data.model.PlaybackProgressState
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.Playlist
import com.example.data.model.RepeatMode
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.Track
import com.example.data.model.VisualizerPattern
import com.example.player.AudioOutputDeviceState
import com.example.player.PlayerPlaybackState
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private class ScallopedFlowerShape(
    private val petals: Int = 12,
    private val depthRatio: Float = 0.09f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val path = Path()
        val steps = 180
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val modulation = cos(petals * theta).toFloat()
            val r = maxR * (1f - depthRatio * (1f - modulation) * 0.5f)
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Composable
fun MiniPlayerBar(
    playback: PlayerPlaybackState,
    progressState: StateFlow<PlaybackProgressState>,
    glassEnabled: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    progressStyle: MiniPlayerProgressStyle = MiniPlayerProgressStyle.THIN_BAR,
    modifier: Modifier = Modifier
) {
    val track = playback.currentTrack ?: return
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) Color(0xFF9CA3AF) else MaterialTheme.colorScheme.onSurfaceVariant
    val liveProgress by progressState.collectAsStateWithLifecycle()
    val totalMs = liveProgress.durationMs.takeIf { it > 0L } ?: playback.durationMs
    val progress = if (totalMs > 0L) {
        (liveProgress.positionMs.toFloat() / totalMs).coerceIn(0f, 1f)
    } else 0f

    val cardShape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(cardShape)
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF3A3E4C).copy(alpha = if (glassEnabled) 0.62f else 0.90f),
                            Color(0xFF1A1D26).copy(alpha = if (glassEnabled) 0.78f else 0.96f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.88f),
                            Color(0xFFEAF0F8).copy(alpha = 0.92f)
                        )
                    )
                }
            )
            .border(
                width = 0.95.dp,
                brush = if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f),
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                        )
                    )
                },
                shape = cardShape
            )
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackCoverArt(
                    coverArtwork = track.coverArtwork,
                    accentHex = track.accentColorHex,
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.size(42.dp),
                    cornerRadius = 8.dp,
                    glassRim = false
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (playback.playingOfflineSource || track.isDownloaded) "${track.artist} • Offline" else track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_favorite_button")
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) CoralHeart else secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_play_pause_button")
                ) {
                    if (playback.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldPulse
                        )
                    } else {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = primaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next track",
                        tint = primaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (progressStyle != MiniPlayerProgressStyle.HIDDEN) {
                val smoothMiniProgress = remember(track.id) { Animatable(progress) }
                LaunchedEffect(track.id, progress) {
                    if (abs(progress - smoothMiniProgress.value) > 0.04f) {
                        smoothMiniProgress.snapTo(progress)
                    } else {
                        smoothMiniProgress.animateTo(
                            targetValue = progress,
                            animationSpec = tween(durationMillis = 85, easing = LinearEasing)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { smoothMiniProgress.value.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (progressStyle == MiniPlayerProgressStyle.GLOW_BAR) 3.dp else 2.dp),
                    color = if (progressStyle == MiniPlayerProgressStyle.GLOW_BAR) EmeraldPulse else primaryText.copy(alpha = 0.88f),
                    trackColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                )
            }
        }
    }
}

@Composable
fun FullPlayerOverlay(
    playback: PlayerPlaybackState,
    progressState: StateFlow<PlaybackProgressState>,
    downloadProgress: Float?,
    glassEnabled: Boolean,
    isFetchingLyrics: Boolean,
    onToggleGlass: (Boolean) -> Unit,
    onRefreshLyrics: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadToggle: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearLoop: () -> Unit,
    onShareTrack: (Track) -> Unit,
    onShareLyricCard: (Track, String) -> Unit,
    preferences: SoundLoopPreferences? = null,
    onSeekRelative: (Int) -> Unit = {},
    onToggleLofi: (Boolean) -> Unit = {},
    onToggleSpatial8d: (Boolean) -> Unit = {},
    onEditTrackLyrics: (Track) -> Unit = {},
    onCopyLyrics: (String) -> Unit = {},
    onToggleFrostedBackdrop: (Boolean) -> Unit = {},
    onPauseAudioForVideo: () -> Unit = {},
    onToggleSongVideoMode: (Boolean) -> Unit = {},
    audioOutputState: AudioOutputDeviceState = AudioOutputDeviceState(),
    onOpenAudioOutput: () -> Unit = {},
    volumeFraction: Float = 0.75f,
    onVolumeChange: (Float) -> Unit = {}
) {
    val track = playback.currentTrack ?: return
    val accent = Color(track.accentColorHex)
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = preferences?.hapticFeedbackEnabled ?: true
    val seekStep = preferences?.seekStepSeconds ?: 10
    val carMode = preferences?.carModeLargeControls ?: false
    fun tickHaptic() {
        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }
    var showLyrics by remember { mutableStateOf(false) }
    var showProDeck by remember { mutableStateOf(false) }
    var showInlinePosterVideo by remember { mutableStateOf(false) }
    var isInlineVideoFullscreen by remember { mutableStateOf(false) }
    val inlineVideoSync = remember(track.id) { InlineVideoSyncController() }
    var inlineVideoResumePosMs by remember(track.id) { mutableLongStateOf(0L) }
    var swipeDragAccum by remember(track.id) { mutableFloatStateOf(0f) }
    var doubleTapSeekSide by remember { mutableStateOf(0) } // -1 back, +1 forward, 0 hidden
    var doubleTapSeekNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(doubleTapSeekNonce) {
        if (doubleTapSeekNonce > 0) {
            delay(720L)
            doubleTapSeekSide = 0
        }
    }

    val isDark = preferences?.darkTheme ?: (MaterialTheme.colorScheme.background.red < 0.2f && MaterialTheme.colorScheme.background.green < 0.2f)
    val amoled = preferences?.amoledPureBlackBg ?: false
    val frostedBackdropActive = (preferences?.nowPlayingFrostedBackdrop ?: true) && glassEnabled
    val songVideoAllowed = preferences?.songVideoModeAllowed == true
    var isOfficialVideoReady by remember(track.id) {
        mutableStateOf(
            songVideoAllowed &&
                com.example.data.remote.WorldVideosApi.isVideoPrewarmed(track)
        )
    }
    LaunchedEffect(track.id, songVideoAllowed) {
        if (!songVideoAllowed) {
            showInlinePosterVideo = false
            isInlineVideoFullscreen = false
            isOfficialVideoReady = false
        } else if (!isOfficialVideoReady) {
            com.example.data.remote.WorldVideosApi.prewarmVideoForTrack(track)
            var checks = 0
            while (checks < 16 && !isOfficialVideoReady) {
                delay(500L)
                checks++
                if (com.example.data.remote.WorldVideosApi.isVideoPrewarmed(track)) {
                    isOfficialVideoReady = true
                }
            }
        }
    }
    val solidPlayerBg = when {
        amoled && isDark -> Color.Black
        isDark -> Color(0xFF07090E)
        else -> Color(0xFFF3F6FB)
    }

    BackHandler(enabled = isInlineVideoFullscreen || showInlinePosterVideo || showProDeck || showLyrics) {
        when {
            isInlineVideoFullscreen -> {
                inlineVideoResumePosMs = inlineVideoSync.positionMs.coerceAtLeast(0L)
                isInlineVideoFullscreen = false
            }
            showInlinePosterVideo -> {
                val resumeAudioMs = inlineVideoSync.positionMs
                showInlinePosterVideo = false
                inlineVideoSync.reset()
                if (resumeAudioMs > 0L) onSeek(resumeAudioMs)
            }
            showProDeck -> showProDeck = false
            showLyrics -> showLyrics = false
        }
    }

    // Responsive scale for album art when playing vs paused
    val artScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1.0f else 0.88f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "art_scale"
    )

    val deckStyle = preferences?.playerDeckStyle ?: PlayerDeckStyle.CLASSIC_ART
    val showFullBleedAnimatedArt = !showLyrics && !showInlinePosterVideo && deckStyle == PlayerDeckStyle.CLASSIC_ART

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(solidPlayerBg)
            .pointerInput(Unit) {
                detectTapGestures { /* absorb touches so underlying HomeScreen never receives taps */ }
            }
            .testTag("full_player_screen")
    ) {
        AppleMusicAmbientBackdrop(
            artworkUrl = track.artworkUrl,
            coverArtwork = track.coverArtwork,
            accentColor = accent,
            glassEnabled = frostedBackdropActive,
            isPlaying = playback.isPlaying,
            disableBlur = false,
            isDark = isDark,
            amoledBlack = amoled,
            modifier = Modifier.fillMaxSize()
        )

        // Apple Music Full-Bleed Animated Album Cover extending edge-to-edge behind top bar
        if (showFullBleedAnimatedArt) {
            val animTransition = rememberInfiniteTransition(label = "apple_animated_cover")
            val breatheScale by animTransition.animateFloat(
                initialValue = 1.01f,
                targetValue = 1.08f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
                    repeatMode = AnimRepeatMode.Reverse
                ),
                label = "cover_breathe_scale"
            )
            val driftY by animTransition.animateFloat(
                initialValue = -10f,
                targetValue = 10f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
                    repeatMode = AnimRepeatMode.Reverse
                ),
                label = "cover_drift_y"
            )
            val finalCoverScale = if (playback.isPlaying) breatheScale else 1.0f
            val finalDriftY = if (playback.isPlaying) driftY else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.64f)
                    .align(Alignment.TopCenter)
                    .clipToBounds()
            ) {
                val artModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = finalCoverScale
                        scaleY = finalCoverScale
                        translationY = finalDriftY
                    }
                if (!track.artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = track.artworkUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = artModifier
                    )
                } else {
                    Image(
                        painter = painterResource(id = track.coverArtwork.drawableResId()),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = artModifier
                    )
                }
                // Subtle top scrim for razor-sharp header legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.56f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Silky multi-stop vertical fade into tinted lower frosted glass deck
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.42f to Color.Transparent,
                                    0.68f to solidPlayerBg.copy(alpha = 0.55f),
                                    0.86f to solidPlayerBg.copy(alpha = 0.88f),
                                    1.0f to solidPlayerBg
                                )
                            )
                        )
                )
            }
        }

        val chromeHorizontalPad = 20.dp
        val stageHorizontalPad = 20.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle drag handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Clean Apple Music Minimal Top Header Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = chromeHorizontalPad)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                        .testTag("player_collapse_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (playback.playingOfflineSource || track.isDownloaded) {
                            "Playing from Downloads"
                        } else {
                            "Playing from ${track.genre.ifBlank { "SoundLoop" }}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (songVideoAllowed) {
                        IconButton(
                            onClick = {
                                tickHaptic()
                                val enableVideo = !showInlinePosterVideo
                                if (enableVideo) {
                                    inlineVideoResumePosMs = progressState.value.positionMs.coerceAtLeast(0L)
                                    showLyrics = false
                                    onPauseAudioForVideo()
                                } else {
                                    val resumeAudioMs = inlineVideoSync.positionMs
                                    isInlineVideoFullscreen = false
                                    inlineVideoSync.reset()
                                    if (resumeAudioMs > 0L) onSeek(resumeAudioMs)
                                }
                                showInlinePosterVideo = enableVideo
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_watch_video_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (showInlinePosterVideo) Color.White.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.09f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OndemandVideo,
                                    contentDescription = if (showInlinePosterVideo) "Show song poster" else "Play song video",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                if (isOfficialVideoReady && !showInlinePosterVideo) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 3.dp, end = 3.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            tickHaptic()
                            onToggleFrostedBackdrop(!(preferences?.nowPlayingFrostedBackdrop ?: true))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_frosted_glass_toggle")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (frostedBackdropActive) Color.White.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.07f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = if (frostedBackdropActive) "Turn off frosted glass backdrop" else "Turn on frosted glass backdrop",
                                tint = if (frostedBackdropActive) Color.White else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Center Area: Synced Lyrics or Aesthetic Artwork Deck
            val doubleTapEnabled = preferences?.doubleTapSeekEnabled ?: true
            val swipeSkipEnabled = preferences?.swipeArtworkToSkip ?: true
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = stageHorizontalPad)
                    .clipToBounds()
                    .pointerInput(track.id, showLyrics, showInlinePosterVideo, doubleTapEnabled, seekStep) {
                        if (!showLyrics && !showInlinePosterVideo && doubleTapEnabled) {
                            detectTapGestures(
                                onDoubleTap = { offset ->
                                    tickHaptic()
                                    if (offset.x < size.width / 2f) {
                                        onSeekRelative(-seekStep)
                                        doubleTapSeekSide = -1
                                    } else {
                                        onSeekRelative(seekStep)
                                        doubleTapSeekSide = 1
                                    }
                                    doubleTapSeekNonce += 1
                                }
                            )
                        }
                    }
                    .pointerInput(track.id, showLyrics, showInlinePosterVideo, swipeSkipEnabled) {
                        if (!showLyrics && !showInlinePosterVideo && swipeSkipEnabled) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipeDragAccum = 0f },
                                onHorizontalDrag = { _, dragAmount -> swipeDragAccum += dragAmount },
                                onDragEnd = {
                                    if (abs(swipeDragAccum) > 95f) {
                                        tickHaptic()
                                        if (swipeDragAccum < 0f) onNext() else onPrev()
                                    }
                                    swipeDragAccum = 0f
                                },
                                onDragCancel = { swipeDragAccum = 0f }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (showInlinePosterVideo && songVideoAllowed && preferences != null && !isInlineVideoFullscreen) {
                    val artCornerDp = (preferences.artworkCornerStyle.cornerDp).coerceIn(16, 26).dp
                    InlinePosterMusicVideo(
                        track = track,
                        preferences = preferences,
                        accent = accent,
                        isDark = isDark,
                        cornerRadius = artCornerDp,
                        isFullscreen = false,
                        onFullscreenChange = { enterFs ->
                            inlineVideoResumePosMs = inlineVideoSync.positionMs.coerceAtLeast(0L)
                            isInlineVideoFullscreen = enterFs
                        },
                        onPrev = onPrev,
                        onNext = onNext,
                        onExitVideoMode = {
                            val resumeAudioMs = inlineVideoSync.positionMs
                            showInlinePosterVideo = false
                            inlineVideoSync.reset()
                            if (resumeAudioMs > 0L) onSeek(resumeAudioMs)
                        },
                        onToggleSongVideoMode = onToggleSongVideoMode,
                        onPauseAudio = onPauseAudioForVideo,
                        initialPositionMs = inlineVideoResumePosMs,
                        syncController = inlineVideoSync,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (showLyrics) {
                    AestheticLyricsVideoPanel(
                        track = track,
                        progressState = progressState,
                        fallbackDurationMs = playback.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L),
                        isPlaying = playback.isPlaying,
                        isFetchingLyrics = isFetchingLyrics,
                        accent = accent,
                        glassEnabled = glassEnabled,
                        preferences = preferences,
                        onSeekToLine = onSeek,
                        onRefreshLyrics = onRefreshLyrics,
                        onShareLyricCard = { quote -> onShareLyricCard(track, quote) },
                        onEditLyrics = { onEditTrackLyrics(track) },
                        onCopyLyrics = {
                            val allText = track.lyrics.joinToString("\n") { it.text }
                            onCopyLyrics(allText)
                        }
                    )
                } else {
                    when (deckStyle) {
                        PlayerDeckStyle.TURNTABLE_VINYL -> {
                            RetroTurntableVinylDeck(
                                track = track,
                                isPlaying = playback.isPlaying,
                                accentColor = accent,
                                glassEnabled = glassEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        PlayerDeckStyle.SPECTRUM_VISUALIZER -> {
                            SpectrumVisualizerDeck(
                                track = track,
                                isPlaying = playback.isPlaying,
                                accentColor = accent,
                                glassEnabled = glassEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        PlayerDeckStyle.MINIMAL_ZEN -> {
                            MinimalZenDeck(
                                track = track,
                                isPlaying = playback.isPlaying,
                                accentColor = accent,
                                glassEnabled = glassEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        PlayerDeckStyle.FUTURISTIC_HOLOGRAM -> {
                            FuturisticHologramDeck(
                                track = track,
                                isPlaying = playback.isPlaying,
                                accentColor = accent,
                                glassEnabled = glassEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        PlayerDeckStyle.CLASSIC_ART -> {
                            // Full-bleed animated album cover is rendered seamlessly behind this stage
                            Spacer(modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                // Instant visual feedback pill for double-tap seek (-10s / +15s / custom)
                androidx.compose.animation.AnimatedVisibility(
                    visible = doubleTapSeekSide != 0 && !showLyrics && !showInlinePosterVideo,
                    enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(tween(240)),
                    modifier = Modifier
                        .align(if (doubleTapSeekSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 24.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (doubleTapSeekSide < 0) Icons.Filled.FastRewind else Icons.Filled.FastForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (doubleTapSeekSide < 0) "-${seekStep}s" else "+${seekStep}s",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Synced Lyric Preview Line right below Artwork (isolated leaf subscription)
            if (!showLyrics && track.lyrics.isNotEmpty()) {
                FullPlayerLyricPreviewLine(
                    track = track,
                    progressState = progressState,
                    horizontalPad = chromeHorizontalPad,
                    onOpenLyrics = {
                        if (track.lyrics.isEmpty() && !isFetchingLyrics) onRefreshLyrics()
                        showLyrics = true
                    }
                )
            }

            // Apple Music Clean Bottom Title, Artist & Circular Action Controls
            val appleWhite = Color.White
            val applePillFill = Color.White.copy(alpha = 0.14f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = chromeHorizontalPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        ),
                        color = appleWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = Color.White.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (downloadProgress != null) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier.size(20.dp),
                                color = appleWhite,
                                strokeWidth = 2.2.dp
                            )
                        }
                    } else if (!track.isLocalImport) {
                        IconButton(
                            onClick = onDownloadToggle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_download_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = applePillFill,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (track.isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                        contentDescription = "Download offline",
                                        tint = if (track.isDownloaded) EmeraldPulse else appleWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_favorite_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = applePillFill,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (track.isFavorite) CoralHeart else appleWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { showProDeck = !showProDeck },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_speed_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (showProDeck) Color.White else applePillFill,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = "More controls",
                                    tint = if (showProDeck) Color.Black else appleWhite,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtle Album / Source breadcrumb link matching Apple Music style
            if (track.album.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = chromeHorizontalPad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${track.album}  ›",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenQueue)
                            .padding(vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Clean Minimal Apple Seekbar + Centered Hi-Res Lossless (24-bit/32-bit float) Badge
            val videoSyncActive = showInlinePosterVideo && songVideoAllowed && preferences != null
            val activePrecision = preferences?.outputPrecision ?: AudioOutputPrecision.FLOAT_32
            val losslessBadgeText = when (activePrecision) {
                AudioOutputPrecision.PCM_16 -> "16-bit PCM"
                AudioOutputPrecision.PCM_24 -> "Hi-Res Lossless 24-bit"
                AudioOutputPrecision.FLOAT_32 -> "Hi-Res Lossless · 32-bit"
            }
            FullPlayerSeekbarSection(
                track = track,
                playback = playback,
                progressState = progressState,
                creamFill = appleWhite,
                preferences = preferences,
                horizontalPad = chromeHorizontalPad,
                losslessBadgeText = losslessBadgeText,
                onClickLosslessBadge = onOpenAudioOutput,
                videoSyncActive = videoSyncActive,
                videoPositionMs = inlineVideoSync.positionMs,
                videoDurationMs = inlineVideoSync.durationMs,
                videoIsPlaying = inlineVideoSync.isPlaying,
                onSeek = { targetMs ->
                    if (videoSyncActive && inlineVideoSync.onSeekTo != null) {
                        inlineVideoSync.onSeekTo?.invoke(targetMs)
                    } else {
                        onSeek(targetMs)
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Centered Minimalist Apple Music Transport Trio (White FastRewind, Play/Pause, FastForward)
            val prevNextSize = if (carMode) 60.dp else 52.dp
            val playSize = if (carMode) 76.dp else 64.dp
            val effectiveIsPlaying = if (videoSyncActive) inlineVideoSync.isPlaying else playback.isPlaying
            val effectiveIsBuffering = if (videoSyncActive) inlineVideoSync.isBuffering else playback.isBuffering

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = chromeHorizontalPad),
                horizontalArrangement = Arrangement.spacedBy(38.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        tickHaptic()
                        onPrev()
                    },
                    modifier = Modifier
                        .size(prevNextSize)
                        .minimumInteractiveComponentSize()
                        .testTag("player_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastRewind,
                        contentDescription = "Previous track",
                        tint = appleWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = {
                        tickHaptic()
                        if (videoSyncActive && inlineVideoSync.onTogglePlayPause != null) {
                            inlineVideoSync.onTogglePlayPause?.invoke()
                        } else {
                            onTogglePlayPause()
                        }
                    },
                    modifier = Modifier
                        .size(playSize)
                        .minimumInteractiveComponentSize()
                        .testTag("player_play_pause_btn")
                ) {
                    if (effectiveIsBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            color = appleWhite,
                            strokeWidth = 2.6.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (effectiveIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (effectiveIsPlaying) "Pause" else "Play",
                            tint = appleWhite,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        tickHaptic()
                        onNext()
                    },
                    modifier = Modifier
                        .size(prevNextSize)
                        .minimumInteractiveComponentSize()
                        .testTag("player_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Next track",
                        tint = appleWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Integrated Apple Music Volume Slider Bar
            var localVolume by remember(volumeFraction) { mutableFloatStateOf(volumeFraction.coerceIn(0f, 1f)) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = chromeHorizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (localVolume <= 0.02f) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = "Lower volume",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
                Slider(
                    value = localVolume,
                    onValueChange = { next ->
                        localVolume = next
                        onVolumeChange(next)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White.copy(alpha = 0.88f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .testTag("player_volume_slider")
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Higher volume",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Apple Music Bottom Utility Dock: Lyrics | [ Headphones DAC | Equalizer/Video ] | Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = chromeHorizontalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showLyrics = !showLyrics },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_lyrics_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lyrics,
                        contentDescription = "Toggle synced lyrics",
                        tint = if (showLyrics) Color.White else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Centered Frosted Capsule: Audio Output (Headphones/DAC) + Equalizer/DSP
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                                .background(
                                    if (audioOutputState.isUsbDacConnected) Color.White.copy(alpha = 0.20f)
                                    else Color.Transparent
                                )
                                .clickable(onClick = onOpenAudioOutput)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("player_audio_output_btn")
                        ) {
                            Icon(
                                imageVector = if (audioOutputState.isUsbDacConnected) Icons.Filled.Usb else Icons.Filled.Headphones,
                                contentDescription = "Audio Output & 24-bit DAC",
                                tint = if (audioOutputState.isUsbDacConnected) Color(0xFF4ADE80) else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(22.dp)
                                .background(Color.White.copy(alpha = 0.18f))
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                                .clickable(onClick = onOpenEqualizer)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("player_eq_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Equalizer,
                                contentDescription = "Equalizer & Sound Studio",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_queue_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Up next queue",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Active Output Device Pill (e.g. "This phone" or connected USB DAC name)
            Text(
                text = audioOutputState.activeDeviceName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                ),
                color = if (audioOutputState.isUsbDacConnected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAudioOutput)
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .testTag("player_active_device_label")
            )

            if (showProDeck) {
                Spacer(modifier = Modifier.height(8.dp))
                FrostedGlassSurface(
                    glassEnabled = glassEnabled,
                    shape = RoundedCornerShape(20.dp),
                    accentColor = accent,
                    tintAlpha = 0.64f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = chromeHorizontalPad)
                        .testTag("player_pro_deck")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = playback.shuffleEnabled,
                                onClick = {
                                    tickHaptic()
                                    onToggleShuffle()
                                },
                                label = { Text("Shuffle", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                modifier = Modifier.testTag("player_shuffle_btn")
                            )
                            FilterChip(
                                selected = playback.repeatMode != RepeatMode.OFF,
                                onClick = onCycleRepeat,
                                label = {
                                    Text(
                                        text = when (playback.repeatMode) {
                                            RepeatMode.ONE -> "Repeat 1"
                                            RepeatMode.ALL -> "Repeat All"
                                            RepeatMode.OFF -> "Repeat"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (playback.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                modifier = Modifier.testTag("player_repeat_btn")
                            )
                            FilterChip(
                                selected = playback.sleepAtEndOfTrack,
                                onClick = onOpenSleepTimer,
                                label = { Text("Sleep", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = onOpenAddToPlaylist,
                                label = { Text("Playlist", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                modifier = Modifier.testTag("player_add_playlist_btn")
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onShareTrack(track) },
                                label = { Text("Share", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                modifier = Modifier.testTag("player_share_btn")
                            )
                            FilterChip(
                                selected = glassEnabled,
                                onClick = { onToggleGlass(!glassEnabled) },
                                label = { Text("Ambient", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                modifier = Modifier.testTag("player_glass_toggle_pill")
                            )
                            FilterChip(
                                selected = preferences?.lofiFilterEnabled == true,
                                onClick = { onToggleLofi(preferences?.lofiFilterEnabled != true) },
                                label = { Text("Lo-Fi", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = preferences?.spatial8dEnabled == true,
                                onClick = { onToggleSpatial8d(preferences?.spatial8dEnabled != true) },
                                label = { Text("8D Spatial", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        // Speed pills (scrollable 0.5x..2.0x)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Speed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                FilterChip(
                                    selected = abs(playback.playbackSpeed - spd) < 0.02f,
                                    onClick = { onSpeedChange(spd) },
                                    label = { Text("${spd}x", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        // Pitch Shifter (-12 to +12 semitones)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pitch ${if (playback.pitchSemitones > 0) "+" else ""}${playback.pitchSemitones.roundToInt()}st",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanWave,
                                modifier = Modifier.width(82.dp)
                            )
                            Slider(
                                value = playback.pitchSemitones,
                                onValueChange = { onPitchChange(it.roundToInt().toFloat()) },
                                valueRange = -12f..12f,
                                steps = 23,
                                colors = SliderDefaults.colors(thumbColor = CyanWave, activeTrackColor = CyanWave),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_pitch_slider")
                            )
                            TextButton(onClick = { onPitchChange(0f) }) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // A-B Chorus Loop Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Loop, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                            Text("A-B Loop", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(modifier = Modifier.weight(1f))
                            FilterChip(
                                selected = playback.abLoopStartMs != null,
                                onClick = onSetLoopA,
                                label = {
                                    Text(
                                        text = playback.abLoopStartMs?.let { "A ${formatTimeMs(it)}" } ?: "Set A",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("player_loop_a_btn")
                            )
                            FilterChip(
                                selected = playback.abLoopEndMs != null,
                                onClick = onSetLoopB,
                                label = {
                                    Text(
                                        text = playback.abLoopEndMs?.let { "B ${formatTimeMs(it)}" } ?: "Set B",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("player_loop_b_btn")
                            )
                            if (playback.abLoopStartMs != null) {
                                TextButton(onClick = onClearLoop) {
                                    Text("Clear", style = MaterialTheme.typography.labelSmall, color = CoralHeart)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showInlinePosterVideo && songVideoAllowed && preferences != null && isInlineVideoFullscreen) {
            val artCornerDp = (preferences.artworkCornerStyle.cornerDp).coerceIn(16, 26).dp
            InlinePosterMusicVideo(
                track = track,
                preferences = preferences,
                accent = accent,
                isDark = isDark,
                cornerRadius = artCornerDp,
                isFullscreen = true,
                onFullscreenChange = { enterFs ->
                    inlineVideoResumePosMs = inlineVideoSync.positionMs.coerceAtLeast(0L)
                    isInlineVideoFullscreen = enterFs
                },
                onPrev = onPrev,
                onNext = onNext,
                onExitVideoMode = {
                    val resumeAudioMs = inlineVideoSync.positionMs
                    isInlineVideoFullscreen = false
                    showInlinePosterVideo = false
                    inlineVideoSync.reset()
                    if (resumeAudioMs > 0L) onSeek(resumeAudioMs)
                },
                onToggleSongVideoMode = onToggleSongVideoMode,
                onPauseAudio = onPauseAudioForVideo,
                initialPositionMs = inlineVideoResumePosMs,
                syncController = inlineVideoSync,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun FullPlayerLyricPreviewLine(
    track: Track,
    progressState: StateFlow<PlaybackProgressState>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onOpenLyrics: () -> Unit
) {
    val liveProgress by progressState.collectAsStateWithLifecycle()
    val posMs = liveProgress.positionMs
    val activeLyricLine = remember(track.lyrics, posMs) {
        track.lyrics.lastOrNull { it.timestampMs <= posMs }?.text
            ?: track.lyrics.firstOrNull()?.text
    }
    if (!activeLyricLine.isNullOrBlank()) {
        Text(
            text = activeLyricLine,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            ),
            color = Color.White.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .clickable(onClick = onOpenLyrics)
                .padding(vertical = 2.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun FullPlayerSeekbarSection(
    track: Track,
    playback: PlayerPlaybackState,
    progressState: StateFlow<PlaybackProgressState>,
    creamFill: Color,
    preferences: SoundLoopPreferences?,
    horizontalPad: androidx.compose.ui.unit.Dp,
    losslessBadgeText: String = "Hi-Res Lossless",
    onClickLosslessBadge: () -> Unit = {},
    videoSyncActive: Boolean = false,
    videoPositionMs: Long = 0L,
    videoDurationMs: Long = 0L,
    videoIsPlaying: Boolean = false,
    onSeek: (Long) -> Unit
) {
    val liveProgress by progressState.collectAsStateWithLifecycle()
    var isDraggingSlider by remember(track.id) { mutableStateOf(false) }
    var dragPositionMs by remember(track.id) { mutableLongStateOf(0L) }
    var seekHoldTargetMs by remember(track.id) { mutableStateOf<Long?>(null) }

    val sourcePosMs = if (videoSyncActive) videoPositionMs else liveProgress.positionMs
    val sourceDurMs = if (videoSyncActive) {
        videoDurationMs.takeIf { it > 0L }
            ?: liveProgress.durationMs.takeIf { it > 0L }
            ?: playback.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    } else {
        liveProgress.durationMs.takeIf { it > 0L }
            ?: playback.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    }
    val sourceIsPlaying = if (videoSyncActive) videoIsPlaying else playback.isPlaying

    val heldSeekMs = seekHoldTargetMs
    LaunchedEffect(heldSeekMs, sourcePosMs) {
        if (heldSeekMs != null) {
            if (abs(sourcePosMs - heldSeekMs) < 1800L) {
                seekHoldTargetMs = null
            } else {
                kotlinx.coroutines.delay(900L)
                seekHoldTargetMs = null
            }
        }
    }

    val totalMs = sourceDurMs
    val activePosMs = when {
        isDraggingSlider -> dragPositionMs.coerceIn(0L, totalMs)
        seekHoldTargetMs != null -> seekHoldTargetMs!!.coerceIn(0L, totalMs)
        else -> sourcePosMs.coerceIn(0L, totalMs)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
    ) {
        val progressFrac = if (totalMs > 0L) (activePosMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
        Slider(
            value = progressFrac,
            onValueChange = { frac ->
                isDraggingSlider = true
                dragPositionMs = (frac * totalMs).toLong().coerceIn(0L, totalMs)
            },
            onValueChangeFinished = {
                val finalMs = dragPositionMs.coerceIn(0L, totalMs)
                seekHoldTargetMs = finalMs
                onSeek(finalMs)
                isDraggingSlider = false
            },
            colors = SliderDefaults.colors(
                thumbColor = creamFill,
                activeTrackColor = creamFill,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .testTag("player_seekbar")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTimeMs(activePosMs),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f)
            )

            // Centered Clickable Hi-Res Lossless / Loop / Sleep Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClickLosslessBadge)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("player_hires_badge")
            ) {
                when {
                    playback.abLoopStartMs != null -> {
                        val loopLabel = if (playback.abLoopEndMs != null) {
                            "Loop ${formatTimeMs(playback.abLoopStartMs)}–${formatTimeMs(playback.abLoopEndMs)}"
                        } else {
                            "Loop A ${formatTimeMs(playback.abLoopStartMs)}"
                        }
                        Text(loopLabel, style = MaterialTheme.typography.labelSmall, color = creamFill)
                    }
                    liveProgress.sleepTimerRemainingSec != null -> {
                        Text(
                            text = "Sleep ${formatTimeMs((liveProgress.sleepTimerRemainingSec ?: 0L) * 1000L)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPro
                        )
                    }
                    playback.stopAfterSongsRemaining != null -> {
                        Text(
                            text = "Stop in ${playback.stopAfterSongsRemaining}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPro
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = losslessBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.76f)
                        )
                    }
                }
            }

            Text(
                text = if (preferences?.showRemainingTime == true) {
                    "-${formatTimeMs((totalMs - activePosMs).coerceAtLeast(0L))}"
                } else {
                    formatTimeMs(totalMs)
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun EchoWavySeekbar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val waveAmpFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "echoWaveAmp"
    )
    val phase = if (isPlaying || waveAmpFactor > 0.02f) {
        val transition = rememberInfiniteTransition(label = "echoWavePhase")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI.toFloat()),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart
            ),
            label = "echoWaveShift"
        ).value
    } else {
        0f
    }

    val currentDuration by rememberUpdatedState(safeDuration)
    val currentOnPreview by rememberUpdatedState(onSeekPreview)
    val currentOnCommit by rememberUpdatedState(onSeekCommit)
    var latestDragMs by remember { mutableLongStateOf(positionMs) }
    val wavePath = remember { Path() }

    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val targetMs = ((offset.x / w).coerceIn(0f, 1f) * currentDuration).toLong()
                    currentOnCommit(targetMs)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        latestDragMs = ((offset.x / w).coerceIn(0f, 1f) * currentDuration).toLong()
                        currentOnPreview(latestDragMs)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        latestDragMs = ((change.position.x / w).coerceIn(0f, 1f) * currentDuration).toLong()
                        currentOnPreview(latestDragMs)
                    },
                    onDragEnd = {
                        currentOnCommit(latestDragMs)
                    },
                    onDragCancel = {
                        currentOnCommit(latestDragMs)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val cy = size.height / 2f
            val strokePx = 3.dp.toPx()
            val thumbW = 4.5.dp.toPx()
            val thumbH = 18.dp.toPx()
            val thumbX = (fraction * size.width).coerceIn(thumbW / 2f, (size.width - thumbW / 2f).coerceAtLeast(thumbW / 2f))
            val gapAfterThumb = (thumbX + thumbW + 3.dp.toPx()).coerceAtMost(size.width)

            if (gapAfterThumb < size.width) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(gapAfterThumb, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            val activeEnd = (thumbX - thumbW / 2f - 3.dp.toPx()).coerceAtLeast(0f)
            if (activeEnd > 1f) {
                val maxAmp = 3.1.dp.toPx() * waveAmpFactor
                if (maxAmp < 0.25f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(0f, cy),
                        end = Offset(activeEnd, cy),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                } else {
                    val wavelengthPx = 22.dp.toPx().coerceAtLeast(12f)
                    val angularFreq = (2f * PI.toFloat()) / wavelengthPx
                    wavePath.reset()
                    val step = (wavelengthPx / 4f).coerceIn(8f, 16f)
                    var x = 0f
                    wavePath.moveTo(0f, cy + maxAmp * sin(-phase))
                    x += step
                    while (x < activeEnd) {
                        val edgeFade = ((activeEnd - x) / 10f).coerceIn(0f, 1f)
                        val y = cy + maxAmp * edgeFade * sin(x * angularFreq - phase)
                        wavePath.lineTo(x, y)
                        x += step
                    }
                    wavePath.lineTo(activeEnd, cy)
                    drawPath(
                        path = wavePath,
                        color = activeColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
            )
        }
    }
}

@Composable
private fun SleepTimerDockTile(
    sleepAtEndOfTrack: Boolean,
    progressState: StateFlow<PlaybackProgressState>,
    creamAltFill: Color,
    dockTileBg: Color,
    darkInk: Color,
    onOpenSleepTimer: () -> Unit
) {
    val liveProgress by progressState.collectAsStateWithLifecycle()
    val sleepActive = liveProgress.sleepTimerRemainingSec != null || sleepAtEndOfTrack
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onOpenSleepTimer)
            .testTag("player_sleep_btn"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (sleepActive) creamAltFill else dockTileBg,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Bedtime,
                    contentDescription = "Sleep timer",
                    tint = if (sleepActive) darkInk else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AestheticLyricsVideoPanel(
    track: Track,
    progressState: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
    isPlaying: Boolean,
    isFetchingLyrics: Boolean,
    accent: Color,
    glassEnabled: Boolean,
    preferences: SoundLoopPreferences? = null,
    onSeekToLine: (Long) -> Unit,
    onRefreshLyrics: () -> Unit,
    onShareLyricCard: (String) -> Unit,
    onEditLyrics: () -> Unit = {},
    onCopyLyrics: () -> Unit = {}
) {
    val liveProgress by progressState.collectAsStateWithLifecycle()
    val durationMs = liveProgress.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
    val positionMs = liveProgress.positionMs.coerceIn(0L, durationMs)
    val activeIndex = remember(track.lyrics, positionMs) {
        if (track.lyrics.isEmpty()) 0
        else track.lyrics.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
    }
    val activeLine = track.lyrics.getOrNull(activeIndex)
    val nextTimestamp = track.lyrics.getOrNull(activeIndex + 1)?.timestampMs ?: durationMs
    val lineDuration = (nextTimestamp - (activeLine?.timestampMs ?: 0L)).coerceAtLeast(800L)
    val lineProgress = if (activeLine != null) {
        ((positionMs - activeLine.timestampMs).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val listState = rememberLazyListState()
    val autoScroll = preferences?.lyricsAutoScroll ?: true
    LaunchedEffect(activeIndex, track.id, autoScroll) {
        if (autoScroll && track.lyrics.isNotEmpty()) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(28.dp),
        accentColor = accent,
        tintAlpha = 0.50f,
        modifier = Modifier
            .fillMaxSize()
            .testTag("aesthetic_lyrics_video_panel")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Soft Album Artwork Backdrop Layer for Lyrics Video Mode
            val lyricsBlurMod = Modifier.fillMaxSize()

            if (!track.artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = lyricsBlurMod.alpha(0.38f)
                )
            } else {
                Image(
                    painter = painterResource(id = track.coverArtwork.drawableResId()),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = lyricsBlurMod.alpha(0.35f)
                )
            }

            // 2. Kinetic Canvas Light Particles & Beat Wave
            KineticLyricsVideoCanvas(
                isPlaying = isPlaying,
                accentColor = accent,
                bpm = track.bpm,
                modifier = Modifier.fillMaxSize()
            )

            // 3. Dark gradient scrim for crisp legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF070910).copy(alpha = 0.56f),
                                Color(0xFF070910).copy(alpha = 0.38f),
                                Color(0xFF070910).copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Lyrics Video Toolbar: Live Sync Refresh, Copy, Edit, Share Quote
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldPulse.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "SYNCED LYRICS",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onEditLyrics,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EditNote,
                                contentDescription = "Edit custom lyrics",
                                tint = AmberPro
                            )
                        }
                        if (track.lyrics.isNotEmpty()) {
                            IconButton(
                                onClick = onCopyLyrics,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lyrics_copy_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy all lyrics",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshLyrics,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_refresh_btn")
                        ) {
                            if (isFetchingLyrics) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanWave
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh lyrics",
                                    tint = CyanWave
                                )
                            }
                        }

                        if (activeLine != null) {
                            IconButton(
                                onClick = { onShareLyricCard(activeLine.text) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lyrics_share_quote_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share lyric quote",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                if (track.lyrics.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { lineProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }

                if (track.lyrics.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isFetchingLyrics) {
                            CircularProgressIndicator(color = EmeraldPulse)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Finding lyrics for \"${track.title}\"...",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Lyrics,
                                contentDescription = null,
                                tint = CyanWave,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Tap below to load lyrics for \"${track.title}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onRefreshLyrics,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFF002116))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Lyrics", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(track.lyrics) { index, line ->
                            val isActive = index == activeIndex
                            val lineScale by animateFloatAsState(
                                targetValue = if (isActive) 1.03f else 0.96f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "lyric_line_scale"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = lineScale
                                        scaleY = lineScale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isActive) {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    accent.copy(alpha = 0.22f),
                                                    CyanWave.copy(alpha = 0.14f),
                                                    Color.White.copy(alpha = 0.08f)
                                                )
                                            )
                                        } else {
                                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        }
                                    )
                                    .clickable {
                                        onSeekToLine(line.timestampMs)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val fontScaleMult = preferences?.lyricsFontScale?.multiplier ?: 1.0f
                                val lyricsAlign = if (preferences?.lyricsAlignment == LyricsTextAlignment.CENTER) {
                                    TextAlign.Center
                                } else {
                                    TextAlign.Start
                                }
                                Text(
                                    text = line.text,
                                    style = if (isActive) {
                                        MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (23f * fontScaleMult).sp,
                                            lineHeight = (30f * fontScaleMult).sp
                                        )
                                    } else {
                                        MaterialTheme.typography.titleMedium.copy(
                                            fontSize = (16f * fontScaleMult).sp,
                                            lineHeight = (22f * fontScaleMult).sp
                                        )
                                    },
                                    color = if (isActive) Color.White else Color.White.copy(alpha = 0.56f),
                                    textAlign = lyricsAlign,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSeekbarLyricsStrip(
    track: Track,
    positionMs: Long,
    isPlaying: Boolean,
    isFetchingLyrics: Boolean,
    accent: Color,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val activeIdx = remember(track.lyrics, positionMs) {
        if (track.lyrics.isEmpty()) -1
        else track.lyrics.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
    }
    val currentText = when {
        isFetchingLyrics && track.lyrics.isEmpty() -> "Finding lyrics for \"${track.title}\"..."
        activeIdx >= 0 -> track.lyrics[activeIdx].text
        else -> "Tap to view lyrics"
    }

    val shimmerShift = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "seekbar_lyrics_fx")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 700f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart
            ),
            label = "shimmer_shift"
        )
        animated
    } else {
        320f
    }

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(Color.White, accent, CyanWave, Color.White),
        start = Offset(shimmerShift - 260f, 0f),
        end = Offset(shimmerShift + 260f, 0f)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = if (isExpanded) 0.24f else 0.14f),
                        CyanWave.copy(alpha = 0.08f),
                        Color.Black.copy(alpha = 0.18f)
                    )
                )
            )
            .border(
                width = 0.8.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.50f),
                        CyanWave.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("seekbar_live_lyrics_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lyrics,
            contentDescription = "Synced Lyrics",
            tint = accent,
            modifier = Modifier.size(16.dp)
        )

        AnimatedContent(
            targetState = currentText,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(320)) { it / 2 } + fadeIn(tween(260)))
                    .togetherWith(slideOutVertically(animationSpec = tween(240)) { -it / 2 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "seekbar_lyric_line_anim"
        ) { animatedLine ->
            Text(
                text = animatedLine,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    brush = shimmerBrush
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.18f)
        ) {
            Text(
                text = if (isExpanded) "ART" else "LYRICS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerBottomSheet(
    preferences: SoundLoopPreferences,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onChangeBand: (Int, Int) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onChangeReverbPreset: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k")
    val reverbLabels = listOf("Off", "Small Room", "Med Hall", "Large Hall", "Studio Plate")
    val sheetColor = if (preferences.frostedGlassEnabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "5-Band EQ, Bass Boost & Surround",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPulse
                    )
                }
                Switch(
                    checked = preferences.equalizerEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FrostedGlassSurface(
                glassEnabled = preferences.frostedGlassEnabled,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                EqualizerCurveCanvas(
                    bandLevelsDb = preferences.eqBandLevelsDb,
                    accentColor = if (preferences.equalizerEnabled) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = preferences.eqPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPulse.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldPulse
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            preferences.eqBandLevelsDb.forEachIndexed { idx, levelDb ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bandLabels.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(48.dp)
                    )
                    Slider(
                        value = levelDb.toFloat(),
                        onValueChange = { onChangeBand(idx, it.toInt()) },
                        valueRange = -12f..12f,
                        enabled = preferences.equalizerEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPulse,
                            activeTrackColor = EmeraldPulse
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (levelDb > 0) "+" else ""}${levelDb}dB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bass Boost",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(96.dp)
                )
                Slider(
                    value = preferences.bassBoostStrength.toFloat(),
                    onValueChange = { onChangeBassBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = preferences.equalizerEnabled,
                    colors = SliderDefaults.colors(thumbColor = AmberPro, activeTrackColor = AmberPro),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${preferences.bassBoostStrength / 10}%",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.End
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3D Surround",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(96.dp)
                )
                Slider(
                    value = preferences.virtualizerStrength.toFloat(),
                    onValueChange = { onChangeVirtualizer(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = preferences.equalizerEnabled,
                    colors = SliderDefaults.colors(thumbColor = CyanWave, activeTrackColor = CyanWave),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${preferences.virtualizerStrength / 10}%",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Studio Reverb Stage", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                reverbLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = preferences.reverbPreset == idx,
                        enabled = preferences.equalizerEnabled,
                        onClick = { onChangeReverbPreset(idx) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QueueBottomSheet(
    playback: PlayerPlaybackState,
    glassEnabled: Boolean,
    onDismiss: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onShuffleQueue: () -> Unit = {},
    onClearUpcoming: () -> Unit = {},
    onSaveQueueAsPlaylist: (String) -> Unit = {},
    lockQueueEdits: Boolean = false,
    onReverseQueue: () -> Unit = {},
    onDeduplicateQueue: () -> Unit = {}
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (glassEnabled) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Up Next (${playback.queue.size} songs)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (lockQueueEdits) {
                    Surface(shape = CircleShape, color = AmberPro.copy(alpha = 0.2f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = AmberPro, modifier = Modifier.size(14.dp))
                            Text("Locked", style = MaterialTheme.typography.labelSmall, color = AmberPro)
                        }
                    }
                }
            }
            if (playback.queue.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!lockQueueEdits) {
                        FilterChip(
                            selected = false,
                            onClick = onShuffleQueue,
                            leadingIcon = {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Shuffle Next") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = onReverseQueue,
                            label = { Text("Reverse") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = onDeduplicateQueue,
                            label = { Text("Remove Dupes") }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showSaveDialog = true },
                        leadingIcon = {
                            Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Save Playlist") }
                    )
                    if (!lockQueueEdits) {
                        FilterChip(
                            selected = false,
                            onClick = onClearUpcoming,
                            leadingIcon = {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Clear Next") }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (playback.queue.isEmpty()) {
                Text(
                    text = "Queue is empty. Tap any song to play.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(playback.queue) { index, item ->
                        val isActive = index == playback.currentIndex
                        FrostedGlassSurface(
                            glassEnabled = glassEnabled,
                            shape = RoundedCornerShape(14.dp),
                            accentColor = Color(item.accentColorHex),
                            tintAlpha = if (isActive) 0.60f else 0.34f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToIndex(index) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackCoverArt(
                                    coverArtwork = item.coverArtwork,
                                    accentHex = item.accentColorHex,
                                    artworkUrl = item.artworkUrl,
                                    modifier = Modifier.size(42.dp),
                                    cornerRadius = 8.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isActive) EmeraldPulse else MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (!isActive && !lockQueueEdits) {
                                    IconButton(
                                        onClick = { onRemoveIndex(index) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove from queue",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var mixName by remember { mutableStateOf("Queue Mix") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Queue as Playlist") },
            text = {
                OutlinedTextField(
                    value = mixName,
                    onValueChange = { mixName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveQueueAsPlaylist(mixName)
                        showSaveDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerBottomSheet(
    progressState: StateFlow<PlaybackProgressState>,
    endOfTrack: Boolean,
    glassEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    stopAfterSongsRemaining: Int? = null,
    onSelectStopAfterSongs: (Int) -> Unit = {}
) {
    val liveProgress by progressState.collectAsStateWithLifecycle()
    val remainingSec = liveProgress.sleepTimerRemainingSec
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (glassEnabled) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sleep Timer",
                style = MaterialTheme.typography.titleLarge
            )
            if (remainingSec != null) {
                Text(
                    text = "Music will pause in ${formatTimeMs(remainingSec * 1000L)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberPro
                )
            } else if (stopAfterSongsRemaining != null) {
                Text(
                    text = "Music will pause after $stopAfterSongsRemaining song(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberPro
                )
            } else if (endOfTrack) {
                Text(
                    text = "Music will pause after this song",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberPro
                )
            }

            listOf(10, 15, 30, 45, 60).forEach { mins ->
                FrostedGlassSurface(
                    glassEnabled = glassEnabled,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectMinutes(mins)
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "$mins minutes",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }

            Text("Stop After Song Count", style = MaterialTheme.typography.titleSmall, color = CyanWave)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = endOfTrack,
                    onClick = {
                        onSelectEndOfTrack()
                        onDismiss()
                    },
                    label = { Text("End of 1st Track") }
                )
                listOf(2, 3, 5).forEach { songCount ->
                    FilterChip(
                        selected = stopAfterSongsRemaining == songCount,
                        onClick = {
                            onSelectStopAfterSongs(songCount)
                            onDismiss()
                        },
                        label = { Text("After $songCount Songs") }
                    )
                }
            }

            if (remainingSec != null || endOfTrack || stopAfterSongsRemaining != null) {
                Button(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralHeart),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Turn Off Timer", color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    glassEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadToggle: () -> Unit,
    onShare: () -> Unit,
    onDeleteLocal: (() -> Unit)? = null,
    onEditTagsAndLyrics: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (glassEnabled) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FrostedGlassSurface(
                glassEnabled = glassEnabled,
                shape = RoundedCornerShape(16.dp),
                accentColor = Color(track.accentColorHex),
                tintAlpha = 0.45f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackCoverArt(
                        coverArtwork = track.coverArtwork,
                        accentHex = track.accentColorHex,
                        artworkUrl = track.artworkUrl,
                        modifier = Modifier.size(54.dp),
                        cornerRadius = 12.dp,
                        glassRim = glassEnabled
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${track.qualityLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OptionSheetRow(Icons.Filled.PlayArrow, "Play Next") { onPlayNext(); onDismiss() }
            OptionSheetRow(Icons.AutoMirrored.Filled.QueueMusic, "Add to Queue") { onAddToQueue(); onDismiss() }
            OptionSheetRow(Icons.Filled.PlaylistAdd, "Add to Playlist") { onDismiss(); onAddToPlaylist() }
            OptionSheetRow(Icons.Filled.EditNote, "Edit Song Tags & Lyrics") { onDismiss(); onEditTagsAndLyrics() }
            OptionSheetRow(
                if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (track.isFavorite) "Remove from Liked Songs" else "Save to Liked Songs"
            ) { onToggleFavorite(); onDismiss() }

            if (!track.isLocalImport) {
                OptionSheetRow(
                    if (track.isDownloaded) Icons.Filled.DeleteOutline else Icons.Filled.Download,
                    if (track.isDownloaded) "Remove Offline Download (${formatFileSize(track.downloadSizeBytes)})" else "Download for Offline"
                ) { onDownloadToggle(); onDismiss() }
            } else if (onDeleteLocal != null) {
                OptionSheetRow(Icons.Filled.DeleteOutline, "Remove Device Audio") { onDeleteLocal(); onDismiss() }
            }

            OptionSheetRow(Icons.Filled.Share, "Share Track") { onShare(); onDismiss() }
        }
    }
}

@Composable
private fun OptionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun PlaylistPickerDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNew: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { pl ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlaylist(pl) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = EmeraldPulse)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                Text("${pl.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                TextButton(onClick = onCreateNew) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Playlist")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New SoundLoop Playlist", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Vibe / Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name, description)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_playlist_btn")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
