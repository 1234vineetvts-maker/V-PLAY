package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.compose.ContentFrame
import com.example.model.AspectMode
import com.example.model.VideoFormatUtils
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GestureHudType {
    BRIGHTNESS,
    VOLUME,
    SEEK_PREVIEW,
    DOUBLE_TAP_BACK,
    DOUBLE_TAP_FORWARD
}

@Composable
fun PlayerScreen(
    playerViewModel: PlayerViewModel,
    videoId: Long?,
    streamUri: String?,
    streamTitle: String?,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()
    val prefs by playerViewModel.preferences.collectAsStateWithLifecycle()

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionCounter by remember { mutableIntStateOf(0) }
    var showTracksSheet by remember { mutableStateOf(false) }

    // Gesture HUD state
    var activeHud by remember { mutableStateOf<GestureHudType?>(null) }
    var hudValue by remember { mutableFloatStateOf(0f) }
    var hudSeekTargetMs by remember { mutableLongStateOf(0L) }
    var hudSeekDeltaMs by remember { mutableLongStateOf(0L) }

    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let { playerViewModel.attachExternalSubtitle(it, takePersistable = true) }
        }
    )

    // Load requested video
    LaunchedEffect(videoId, streamUri) {
        when {
            videoId != null && videoId > 0L -> playerViewModel.loadVideoById(videoId)
            !streamUri.isNullOrBlank() -> playerViewModel.loadVideoByUri(streamUri, streamTitle)
        }
    }

    // Auto-hide controls after 3.5s while playing
    LaunchedEffect(controlsVisible, uiState.isPlaying, uiState.isLocked, interactionCounter, showTracksSheet) {
        if (controlsVisible && uiState.isPlaying && !showTracksSheet) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUD after feedback
    LaunchedEffect(activeHud, hudValue, hudSeekTargetMs) {
        if (activeHud == GestureHudType.DOUBLE_TAP_BACK || activeHud == GestureHudType.DOUBLE_TAP_FORWARD) {
            delay(750L)
            activeHud = null
        }
    }

    // Keep screen on & hide system bars in full-screen player
    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            playerViewModel.persistProgressNow()
        }
    }

    // Pause on background unless entering PiP
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isInPipMode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isInPipMode) {
                playerViewModel.pauseIfPlaying()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        playerViewModel.persistProgressNow()
        playerViewModel.pauseIfPlaying()
        onNavigateBack()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("player_screen_root")
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Video Surface Container (aspect-mode aware)
        val videoModifier = when (uiState.aspectMode) {
            AspectMode.FIT, AspectMode.FILL -> Modifier.fillMaxSize()
            AspectMode.RATIO_16_9 -> Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.Center)
            AspectMode.RATIO_4_3 -> Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .align(Alignment.Center)
        }

        val contentScale = when (uiState.aspectMode) {
            AspectMode.FIT -> ContentScale.Fit
            AspectMode.FILL -> ContentScale.Crop
            AspectMode.RATIO_16_9, AspectMode.RATIO_4_3 -> ContentScale.FillBounds
        }

        ContentFrame(
            player = playerViewModel.player,
            modifier = videoModifier,
            contentScale = contentScale,
            keepContentOnReset = false
        )

        // Gesture Input Layer (disabled in PiP mode)
        if (!isInPipMode) {
            var dragMode by remember { mutableStateOf<GestureHudType?>(null) }
            var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
            var dragStartVolume by remember { mutableIntStateOf(5) }
            var dragStartPositionMs by remember { mutableLongStateOf(0L) }
            var accumulatedDx by remember { mutableFloatStateOf(0f) }
            var accumulatedDy by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uiState.isLocked, prefs.gesturesEnabled, prefs.seekIncrementSec) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                interactionCounter++
                            },
                            onDoubleTap = { offset ->
                                if (uiState.isLocked) return@detectTapGestures
                                val third = totalWidthPx / 3f
                                when {
                                    offset.x < third -> {
                                        val delta = -prefs.seekIncrementSec * 1000L
                                        playerViewModel.seekBy(delta)
                                        activeHud = GestureHudType.DOUBLE_TAP_BACK
                                    }
                                    offset.x > third * 2f -> {
                                        val delta = prefs.seekIncrementSec * 1000L
                                        playerViewModel.seekBy(delta)
                                        activeHud = GestureHudType.DOUBLE_TAP_FORWARD
                                    }
                                    else -> {
                                        playerViewModel.togglePlayPause()
                                    }
                                }
                            }
                        )
                    }
                    .pointerInput(uiState.isLocked, prefs.gesturesEnabled, uiState.durationMs) {
                        if (!prefs.gesturesEnabled || uiState.isLocked) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                dragMode = null
                                accumulatedDx = 0f
                                accumulatedDy = 0f
                                dragStartPositionMs = playerViewModel.player.currentPosition
                                val lp = activity?.window?.attributes
                                dragStartBrightness = if (lp != null && lp.screenBrightness >= 0f) {
                                    lp.screenBrightness
                                } else {
                                    0.5f
                                }
                                dragStartVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedDx += dragAmount.x
                                accumulatedDy += dragAmount.y

                                if (dragMode == null && (abs(accumulatedDx) > 22f || abs(accumulatedDy) > 22f)) {
                                    dragMode = if (abs(accumulatedDx) > abs(accumulatedDy)) {
                                        GestureHudType.SEEK_PREVIEW
                                    } else if (change.position.x < totalWidthPx / 2f) {
                                        GestureHudType.BRIGHTNESS
                                    } else {
                                        GestureHudType.VOLUME
                                    }
                                }

                                when (dragMode) {
                                    GestureHudType.BRIGHTNESS -> {
                                        val delta = -accumulatedDy / (totalHeightPx * 0.7f)
                                        val next = (dragStartBrightness + delta).coerceIn(0.02f, 1f)
                                        activity?.window?.let { win ->
                                            val attrs = win.attributes
                                            attrs.screenBrightness = next
                                            win.attributes = attrs
                                        }
                                        hudValue = next
                                        activeHud = GestureHudType.BRIGHTNESS
                                    }

                                    GestureHudType.VOLUME -> {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val deltaSteps = ((-accumulatedDy / (totalHeightPx * 0.65f)) * maxVol).roundToInt()
                                        val nextVol = (dragStartVolume + deltaSteps).coerceIn(0, maxVol)
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                        hudValue = nextVol.toFloat() / maxVol.toFloat()
                                        activeHud = GestureHudType.VOLUME
                                    }

                                    GestureHudType.SEEK_PREVIEW -> {
                                        val dur = uiState.durationMs
                                        if (dur > 0L) {
                                            val deltaMs = ((accumulatedDx / totalWidthPx) * 90_000f).toLong()
                                            val target = (dragStartPositionMs + deltaMs).coerceIn(0L, dur)
                                            hudSeekTargetMs = target
                                            hudSeekDeltaMs = target - dragStartPositionMs
                                            activeHud = GestureHudType.SEEK_PREVIEW
                                        }
                                    }

                                    else -> Unit
                                }
                            },
                            onDragEnd = {
                                if (dragMode == GestureHudType.SEEK_PREVIEW && uiState.durationMs > 0L) {
                                    playerViewModel.seekTo(hudSeekTargetMs)
                                }
                                dragMode = null
                                activeHud = null
                            },
                            onDragCancel = {
                                dragMode = null
                                activeHud = null
                            }
                        )
                    }
            )
        }

        // Custom Controls Overlay (hidden in PiP mode)
        if (!isInPipMode) {
            CustomPlayerControls(
                uiState = uiState,
                visible = controlsVisible,
                seekIncrementSec = prefs.seekIncrementSec,
                supportsPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
                onBack = {
                    playerViewModel.persistProgressNow()
                    playerViewModel.pauseIfPlaying()
                    onNavigateBack()
                },
                onTogglePlayPause = playerViewModel::togglePlayPause,
                onSeekTo = playerViewModel::seekTo,
                onSeekBy = playerViewModel::seekBy,
                onSpeedSelected = playerViewModel::setPlaybackSpeed,
                onCycleAspect = playerViewModel::cycleAspectMode,
                onCycleRepeat = playerViewModel::cycleRepeatMode,
                onToggleMute = playerViewModel::toggleMute,
                onToggleLock = playerViewModel::toggleLock,
                onToggleStatsHud = playerViewModel::toggleStatsHud,
                onRotateScreen = {
                    activity?.let { act ->
                        val isPortrait = act.resources.configuration.orientation ==
                            android.content.res.Configuration.ORIENTATION_PORTRAIT
                        act.requestedOrientation = if (isPortrait) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    }
                },
                onEnterPip = onEnterPip,
                onOpenTracksSheet = { showTracksSheet = true },
                onUserInteraction = { interactionCounter++ }
            )
        }

        // Gesture Feedback HUD
        AnimatedVisibility(
            visible = activeHud != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            GestureHudCard(
                hudType = activeHud,
                valueFraction = hudValue,
                seekTargetMs = hudSeekTargetMs,
                seekDeltaMs = hudSeekDeltaMs,
                seekIncrementSec = prefs.seekIncrementSec
            )
        }

        // Technical Stream Info HUD
        AnimatedVisibility(
            visible = uiState.showStatsHud && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 72.dp, start = 16.dp)
        ) {
            StreamStatsOverlay(uiState = uiState)
        }

        // Error State Card
        if (uiState.errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CinemaCoral,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Playback Error",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = uiState.errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = playerViewModel::retryPlayback) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }

    if (showTracksSheet) {
        TracksAndSubtitlesSheet(
            uiState = uiState,
            onSelectVideoQuality = playerViewModel::selectVideoQuality,
            onSelectAudioTrack = playerViewModel::selectAudioTrack,
            onSelectSubtitleTrack = playerViewModel::selectSubtitleTrack,
            onPickExternalSubtitle = {
                subtitlePickerLauncher.launch(
                    arrayOf(
                        "application/x-subrip",
                        "text/vtt",
                        "application/ttml+xml",
                        "text/plain",
                        "*/*"
                    )
                )
            },
            onDismiss = { showTracksSheet = false }
        )
    }
}

@Composable
private fun GestureHudCard(
    hudType: GestureHudType?,
    valueFraction: Float,
    seekTargetMs: Long,
    seekDeltaMs: Long,
    seekIncrementSec: Int
) {
    if (hudType == null) return
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (hudType) {
                GestureHudType.BRIGHTNESS -> {
                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "Brightness ${(valueFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                GestureHudType.VOLUME -> {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "Volume ${(valueFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                GestureHudType.SEEK_PREVIEW -> {
                    val sign = if (seekDeltaMs >= 0) "+" else "-"
                    val deltaSec = abs(seekDeltaMs) / 1000L
                    Text(
                        text = VideoFormatUtils.formatDuration(seekTargetMs),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$sign${deltaSec}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }

                GestureHudType.DOUBLE_TAP_BACK -> {
                    Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "-${seekIncrementSec}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                GestureHudType.DOUBLE_TAP_FORWARD -> {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "+${seekIncrementSec}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamStatsOverlay(uiState: PlayerUiState) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "MEDIA TELEMETRY",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan
            )
            Text(
                text = "Resolution: ${uiState.videoWidth} × ${uiState.videoHeight}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
            uiState.videoCodec?.let {
                Text(
                    text = "Video Codec: $it",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            uiState.audioCodec?.let {
                Text(
                    text = "Audio Codec: $it",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            uiState.fps?.let {
                Text(
                    text = "Frame Rate: ${it.toInt()} fps",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            uiState.bitrateKbps?.let {
                Text(
                    text = "Bitrate: $it kbps",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
