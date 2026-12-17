package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.R
import com.example.model.VideoFormatUtils
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.ElectricCyan
import java.util.Locale

@Composable
fun CustomPlayerControls(
    uiState: PlayerUiState,
    visible: Boolean,
    seekIncrementSec: Int,
    supportsPip: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onCycleAspect: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleStatsHud: () -> Unit,
    onRotateScreen: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenTracksSheet: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var speedMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Locked Floating Unlock Pill
        AnimatedVisibility(
            visible = uiState.isLocked && visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 24.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        onUserInteraction()
                        onToggleLock()
                    }
                    .testTag("unlock_controls_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.tap_to_unlock),
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.player_locked)} • ${stringResource(R.string.tap_to_unlock)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Full Custom Controls Overlay (when unlocked)
        AnimatedVisibility(
            visible = visible && !uiState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.78f),
                            0.28f to Color.Black.copy(alpha = 0.15f),
                            0.70f to Color.Black.copy(alpha = 0.18f),
                            1.0f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // TOP BAR
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = uiState.currentVideo?.title ?: "V-PLAY",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val format = uiState.currentVideo?.formatLabel
                            if (!format.isNullOrBlank()) {
                                PlayerBadge(text = format, accent = ElectricCyan)
                            }
                            if (uiState.videoHeight > 0) {
                                val res = if (uiState.videoHeight >= 2160) "4K" else "${uiState.videoHeight}p"
                                PlayerBadge(text = res, accent = AuroraViolet)
                            }
                            if (uiState.isLive) {
                                PlayerBadge(text = "LIVE", accent = CinemaCoral)
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            onUserInteraction()
                            onToggleStatsHud()
                        },
                        modifier = Modifier.testTag("player_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Stream Info",
                            tint = if (uiState.showStatsHud) ElectricCyan else Color.White
                        )
                    }

                    if (supportsPip) {
                        IconButton(
                            onClick = {
                                onUserInteraction()
                                onEnterPip()
                            },
                            modifier = Modifier.testTag("player_pip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture-in-Picture",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onUserInteraction()
                            onToggleLock()
                        },
                        modifier = Modifier.testTag("player_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = "Lock Controls",
                            tint = Color.White
                        )
                    }
                }

                // CENTER TRANSPORT CONTROLS
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onUserInteraction()
                                onSeekBy(-seekIncrementSec * 1000L)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("player_seek_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Rewind $seekIncrementSec seconds",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Surface(
                        color = ElectricCyan.copy(alpha = 0.22f),
                        shape = CircleShape,
                        modifier = Modifier.size(74.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (uiState.isBuffering) {
                                CircularProgressIndicator(
                                    color = ElectricCyan,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(66.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    onUserInteraction()
                                    onTogglePlayPause()
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("player_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onUserInteraction()
                                onSeekBy(seekIncrementSec * 1000L)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("player_seek_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Forward $seekIncrementSec seconds",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // BOTTOM SEEKBAR & ACTION PILLS
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Timecodes + Custom Seekbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = VideoFormatUtils.formatDuration(uiState.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )

                        CinemaSeekBar(
                            positionMs = uiState.positionMs,
                            bufferedPositionMs = uiState.bufferedPositionMs,
                            durationMs = uiState.durationMs,
                            isLive = uiState.isLive,
                            onSeekTo = { target ->
                                onUserInteraction()
                                onSeekTo(target)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_seek_bar")
                        )

                        Text(
                            text = if (uiState.isLive) "LIVE" else VideoFormatUtils.formatDuration(uiState.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isLive) CinemaCoral else Color.White.copy(alpha = 0.8f)
                        )
                    }

                    // Quick Action Pill Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            val speedLabel = String.format(Locale.US, "%.2gx", uiState.playbackSpeed)
                            ControlActionChip(
                                icon = Icons.Rounded.Speed,
                                label = speedLabel,
                                isActive = uiState.playbackSpeed != 1.0f,
                                onClick = {
                                    onUserInteraction()
                                    speedMenuExpanded = true
                                },
                                modifier = Modifier.testTag("player_speed_button")
                            )
                            DropdownMenu(
                                expanded = speedMenuExpanded,
                                onDismissRequest = { speedMenuExpanded = false }
                            ) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${speed}x",
                                                fontWeight = if (uiState.playbackSpeed == speed) FontWeight.Bold else FontWeight.Normal,
                                                color = if (uiState.playbackSpeed == speed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onSpeedSelected(speed)
                                            speedMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ControlActionChip(
                            icon = Icons.Rounded.ClosedCaption,
                            label = "Tracks / CC",
                            isActive = uiState.externalSubtitleUri != null,
                            onClick = {
                                onUserInteraction()
                                onOpenTracksSheet()
                            },
                            modifier = Modifier.testTag("player_tracks_button")
                        )

                        ControlActionChip(
                            icon = Icons.Rounded.AspectRatio,
                            label = uiState.aspectMode.label,
                            isActive = false,
                            onClick = {
                                onUserInteraction()
                                onCycleAspect()
                            },
                            modifier = Modifier.testTag("player_aspect_button")
                        )

                        ControlActionChip(
                            icon = if (uiState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            label = when (uiState.repeatMode) {
                                Player.REPEAT_MODE_ONE -> "Loop 1"
                                Player.REPEAT_MODE_ALL -> "Loop All"
                                else -> "Loop Off"
                            },
                            isActive = uiState.repeatMode != Player.REPEAT_MODE_OFF,
                            onClick = {
                                onUserInteraction()
                                onCycleRepeat()
                            },
                            modifier = Modifier.testTag("player_repeat_button")
                        )

                        ControlActionChip(
                            icon = if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            label = if (uiState.isMuted) "Muted" else "Audio",
                            isActive = uiState.isMuted,
                            onClick = {
                                onUserInteraction()
                                onToggleMute()
                            },
                            modifier = Modifier.testTag("player_mute_button")
                        )

                        ControlActionChip(
                            icon = Icons.Rounded.ScreenRotation,
                            label = "Rotate",
                            isActive = false,
                            onClick = {
                                onUserInteraction()
                                onRotateScreen()
                            },
                            modifier = Modifier.testTag("player_rotate_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaSeekBar(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    isLive: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val activeFraction = if (isDragging) {
        dragFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else if (isLive) {
        1f
    } else {
        0f
    }

    val bufferedFraction = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(durationMs, isLive) {
                if (durationMs <= 0L) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val targetMs = (dragFraction * durationMs).toLong()
                        isDragging = false
                        onSeekTo(targetMs)
                    },
                    onDragCancel = { isDragging = false }
                )
            }
            .pointerInput(durationMs, isLive) {
                if (durationMs <= 0L) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.pressed && !isDragging) {
                            val tapFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                            onSeekTo((tapFraction * durationMs).toLong())
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val trackHeight = 4.dp.toPx()
            val yCenter = size.height / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            // Base track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(0f, yCenter - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = corner
            )

            // Buffered track
            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = ElectricCyan.copy(alpha = 0.35f),
                    topLeft = Offset(0f, yCenter - trackHeight / 2f),
                    size = Size(size.width * bufferedFraction, trackHeight),
                    cornerRadius = corner
                )
            }

            // Active progress gradient
            val activeWidth = (size.width * activeFraction).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(ElectricCyan, AuroraViolet)),
                    topLeft = Offset(0f, yCenter - trackHeight / 2f),
                    size = Size(activeWidth, trackHeight),
                    cornerRadius = corner
                )
            }

            // Thumb glow + core
            val thumbX = activeWidth.coerceIn(0f, size.width)
            val thumbRadius = if (isDragging) 9.dp.toPx() else 6.5.dp.toPx()
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.35f),
                radius = thumbRadius * 1.7f,
                center = Offset(thumbX, yCenter)
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(thumbX, yCenter)
            )
        }
    }
}

@Composable
private fun ControlActionChip(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isActive) ElectricCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) ElectricCyan else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) ElectricCyan else Color.White
            )
        }
    }
}

@Composable
private fun PlayerBadge(
    text: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.2f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
