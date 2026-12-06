package com.voidmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.voidmusic.player.BuildConfig
import com.voidmusic.player.data.VoidSettings
import com.voidmusic.player.domain.model.AccentSwatches
import com.voidmusic.player.domain.model.AppLanguage
import com.voidmusic.player.domain.model.VoidThemePreset
import com.voidmusic.player.ui.components.CustomAccentColorDialog
import com.voidmusic.player.utils.PermissionUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: VoidSettings,
    isScanning: Boolean,
    hasNotificationPermission: Boolean,
    hasVisualizerPermission: Boolean,
    onSelectThemePreset: (VoidThemePreset) -> Unit,
    onSelectCustomAccent: (Long, Boolean) -> Unit,
    onSetMinDuration: (Int) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onSetNoisyHandling: (Boolean) -> Unit,
    onSetResumeOnLaunch: (Boolean) -> Unit,
    onSetVinylModeDefault: (Boolean) -> Unit,
    onSetPhonkReactiveGlow: (Boolean) -> Unit,
    onSetShowNotification: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestVisualizerPermission: () -> Unit,
    contentBottomPadding: PaddingValues
) {
    val context = LocalContext.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCustomColorDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val currentTheme = VoidThemePreset.fromKey(settings.themePreset)
    val currentLanguage = AppLanguage.fromTag(settings.appLanguage)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Themes & Customization
        item {
            SettingsCard(title = "Themes & Appearance") {
                Text(
                    text = "Theme Style",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoidThemePreset.entries.forEach { preset ->
                        val selected = currentTheme == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectThemePreset(preset) }
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentSwatches.presets.forEach { swatch ->
                        val selected = settings.useCustomAccent && settings.customAccentHex == swatch.colorHex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.colorHex))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectCustomAccent(swatch.colorHex, true) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = swatch.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showCustomColorDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ColorLens,
                            contentDescription = "Custom color",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SwitchSettingRow(
                    title = "Vinyl Disc Player Mode",
                    subtitle = "Start full-screen player with rotating vinyl disc",
                    checked = settings.vinylModeDefault,
                    onCheckedChange = onSetVinylModeDefault
                )
                SwitchSettingRow(
                    title = "Phonk Reactive Aura",
                    subtitle = "Enable crimson & violet glow on Phonk tracks",
                    checked = settings.phonkReactiveGlow,
                    onCheckedChange = onSetPhonkReactiveGlow
                )
            }
        }

        // Audio & Equalizer Settings
        item {
            SettingsCard(title = "Audio Engine & Crossfade") {
                SwitchSettingRow(
                    title = "Gapless Playback",
                    subtitle = "Seamless track transitions with zero silence gap",
                    checked = settings.gaplessPlayback,
                    onCheckedChange = onSetGapless
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Crossfade Duration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (settings.crossfadeDurationSec == 0) "Off" else "${settings.crossfadeDurationSec}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.crossfadeDurationSec.toFloat(),
                        onValueChange = { onSetCrossfade(it.roundToInt()) },
                        valueRange = 0f..12f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                ActionSettingRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Open Equalizer & DSP",
                    subtitle = "Configure Phonk, Bass Boost, Virtualizer & 5-band EQ",
                    onClick = onOpenEqualizer
                )

                if (!hasVisualizerPermission) {
                    ActionSettingRow(
                        icon = Icons.Rounded.Equalizer,
                        title = "Enable Live FFT Waveform",
                        subtitle = "Optional audio session capture permission for hardware waveform",
                        onClick = onRequestVisualizerPermission
                    )
                }
            }
        }

        // Playback & Notifications
        item {
            SettingsCard(title = "Playback & Notifications") {
                SwitchSettingRow(
                    title = "Pause on Headset Disconnect",
                    subtitle = "Automatically pause when headphones or Bluetooth disconnect",
                    checked = settings.handleAudioBecomingNoisy,
                    onCheckedChange = onSetNoisyHandling
                )
                SwitchSettingRow(
                    title = "Resume Queue on Launch",
                    subtitle = "Restore last played queue and position at startup",
                    checked = settings.resumeOnLaunch,
                    onCheckedChange = onSetResumeOnLaunch
                )
                SwitchSettingRow(
                    title = "Playback Notification",
                    subtitle = if (hasNotificationPermission) {
                        "Lock-screen and shade controls enabled"
                    } else {
                        "Permission needed on Android 13+"
                    },
                    checked = settings.showPlaybackNotification,
                    onCheckedChange = onSetShowNotification
                )
                if (!hasNotificationPermission) {
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Allow Notification Permission")
                    }
                }
            }
        }

        // Library Scanning
        item {
            SettingsCard(title = "Library Scanning") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Minimum Track Duration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${settings.minDurationSec}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.minDurationSec.toFloat(),
                        onValueChange = { onSetMinDuration(it.roundToInt()) },
                        valueRange = 0f..60f
                    )
                }

                Button(
                    onClick = onRescanLibrary,
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderSync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isScanning) "Scanning Storage..." else "Rescan Local Audio Library")
                }
            }
        }

        // General, Language, About & Privacy
        item {
            SettingsCard(title = "General & Privacy") {
                ActionSettingRow(
                    icon = Icons.Rounded.Language,
                    title = "Language",
                    subtitle = currentLanguage.displayName,
                    onClick = { showLanguageDialog = true }
                )
                ActionSettingRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy Information",
                    subtitle = "100% offline, zero telemetry, zero internet permission",
                    onClick = { showPrivacyDialog = true }
                )
                ActionSettingRow(
                    icon = Icons.Rounded.Info,
                    title = "About VOID MUSIC",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} · Media3 + Room + DataStore",
                    onClick = { showAboutDialog = true }
                )
                ActionSettingRow(
                    icon = Icons.Rounded.Notifications,
                    title = "System App Permissions",
                    subtitle = "Manage storage and notification access in Android settings",
                    onClick = { PermissionUtils.openAppSettings(context) }
                )
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select Language") },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = lang == currentLanguage,
                                onClick = {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang.displayName)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showCustomColorDialog) {
        CustomAccentColorDialog(
            initialHex = settings.customAccentHex,
            onDismiss = { showCustomColorDialog = false },
            onApplyColor = { hex -> onSelectCustomAccent(hex, true) }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "VOID MUSIC is a 100% offline local audio player. It does not request INTERNET permission, " +
                        "does not collect analytics or telemetry, and stores all playlists, favorites, equalizer profiles, " +
                        "and settings locally on your device via Room and Jetpack DataStore."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("VOID MUSIC") },
            text = {
                Text(
                    "Version ${BuildConfig.VERSION_NAME}\n\n" +
                        "Built natively with Kotlin, Jetpack Compose, Material 3, AndroidX Media3 (ExoPlayer + MediaSessionService), " +
                        "Room Database, Jetpack DataStore, and Android AudioEffect DSP."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
