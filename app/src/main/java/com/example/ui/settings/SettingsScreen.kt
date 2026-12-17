package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.PlayerPreferences
import com.example.model.AspectMode
import com.example.model.ThemeMode

@Composable
fun SettingsScreen(
    preferences: PlayerPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onDefaultAspectChange: (AspectMode) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onSeekIncrementChange: (Int) -> Unit,
    onAutoResumeChange: (Boolean) -> Unit,
    onGesturesEnabledChange: (Boolean) -> Unit,
    onAutoPipChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Player Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Customize V-PLAY cinema appearance, playback behavior, and gestures",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance Section
        item {
            SettingsCard(title = "Appearance") {
                SettingChipGroup(
                    icon = Icons.Rounded.Palette,
                    label = "Theme",
                    options = ThemeMode.entries.map { it.label to (preferences.themeMode == it) },
                    onSelect = { index -> onThemeModeChange(ThemeMode.entries[index]) }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Material You Dynamic Color",
                        subtitle = "Match wallpaper palette on Android 12+",
                        checked = preferences.dynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }
        }

        // Playback Section
        item {
            SettingsCard(title = "Playback Defaults") {
                SettingChipGroup(
                    icon = Icons.Rounded.AspectRatio,
                    label = "Default Aspect Mode",
                    options = AspectMode.entries.map { it.label to (preferences.defaultAspectMode == it) },
                    onSelect = { index -> onDefaultAspectChange(AspectMode.entries[index]) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                SettingChipGroup(
                    icon = Icons.Rounded.Speed,
                    label = "Default Playback Speed",
                    options = speeds.map { "${it}x" to (preferences.defaultSpeed == it) },
                    onSelect = { index -> onDefaultSpeedChange(speeds[index]) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val seekSteps = listOf(5, 10, 15, 30)
                SettingChipGroup(
                    icon = Icons.Rounded.FastForward,
                    label = "Double-Tap & Skip Interval",
                    options = seekSteps.map { "${it}s" to (preferences.seekIncrementSec == it) },
                    onSelect = { index -> onSeekIncrementChange(seekSteps[index]) }
                )
            }
        }

        // Behavior & Gestures
        item {
            SettingsCard(title = "Controls & Experience") {
                SettingSwitchRow(
                    icon = Icons.Rounded.Restore,
                    title = "Auto-Resume Playback",
                    subtitle = "Continue from where you left off",
                    checked = preferences.autoResume,
                    onCheckedChange = onAutoResumeChange
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingSwitchRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Cinema Touch Gestures",
                    subtitle = "Swipe for brightness, volume, and precision scrubbing",
                    checked = preferences.gesturesEnabled,
                    onCheckedChange = onGesturesEnabledChange
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Auto Picture-in-Picture",
                        subtitle = "Shrink video into floating window when leaving app",
                        checked = preferences.autoEnterPip,
                        onCheckedChange = onAutoPipChange
                    )
                }
            }
        }

        // Supported Formats Info
        item {
            SettingsCard(title = "Supported Formats & Engine") {
                Text(
                    text = "Containers: MP4, MKV, WebM, MOV, TS, M2TS, FLV, AVI, 3GP, OGG\n" +
                        "Streaming: HLS (.m3u8), MPEG-DASH (.mpd), SmoothStreaming (.ism), RTSP, HTTP/HTTPS\n" +
                        "Codecs: H.264/AVC, H.265/HEVC, VP9, AV1, AAC, Opus, Vorbis, FLAC, AC-3\n" +
                        "Subtitles: Embedded + External SRT, WebVTT, TTML, SSA/ASS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.size(6.dp))
                OutlinedButton(
                    onClick = onClearHistory,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_history_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Watch History & Resume Times")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingChipGroup(
    icon: ImageVector,
    label: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { idx, (text, selected) ->
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(idx) },
                    label = { Text(text) }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
