package com.voidmusic.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.voidmusic.player.domain.model.VoidThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.voidSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "void_music_settings"
)

data class VoidSettings(
    val themePreset: String = VoidThemePreset.AMOLED_BLACK.key,
    val customAccentHex: Long = 0xFF9D4EDD,
    val useCustomAccent: Boolean = false,
    val minDurationSec: Int = 5,
    val gaplessPlayback: Boolean = true,
    val crossfadeDurationSec: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val handleAudioBecomingNoisy: Boolean = true,
    val resumeOnLaunch: Boolean = true,
    val vinylModeDefault: Boolean = false,
    val phonkReactiveGlow: Boolean = true,
    val showPlaybackNotification: Boolean = true,
    val appLanguage: String = "",
    val lastQueueIdsCsv: String = "",
    val lastQueueIndex: Int = 0,
    val lastPositionMs: Long = 0L
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val USE_CUSTOM_ACCENT = booleanPreferencesKey("use_custom_accent")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val CROSSFADE_DURATION_SEC = intPreferencesKey("crossfade_duration_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val HANDLE_BECOMING_NOISY = booleanPreferencesKey("handle_becoming_noisy")
        val RESUME_ON_LAUNCH = booleanPreferencesKey("resume_on_launch")
        val VINYL_MODE_DEFAULT = booleanPreferencesKey("vinyl_mode_default")
        val PHONK_REACTIVE_GLOW = booleanPreferencesKey("phonk_reactive_glow")
        val SHOW_PLAYBACK_NOTIFICATION = booleanPreferencesKey("show_playback_notification")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LAST_QUEUE_IDS_CSV = stringPreferencesKey("last_queue_ids_csv")
        val LAST_QUEUE_INDEX = intPreferencesKey("last_queue_index")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val settingsFlow: Flow<VoidSettings> = context.voidSettingsDataStore.data.map { prefs ->
        VoidSettings(
            themePreset = prefs[Keys.THEME_PRESET] ?: VoidThemePreset.AMOLED_BLACK.key,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: 0xFF9D4EDD,
            useCustomAccent = prefs[Keys.USE_CUSTOM_ACCENT] ?: false,
            minDurationSec = prefs[Keys.MIN_DURATION_SEC] ?: 5,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeDurationSec = prefs[Keys.CROSSFADE_DURATION_SEC] ?: 0,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            handleAudioBecomingNoisy = prefs[Keys.HANDLE_BECOMING_NOISY] ?: true,
            resumeOnLaunch = prefs[Keys.RESUME_ON_LAUNCH] ?: true,
            vinylModeDefault = prefs[Keys.VINYL_MODE_DEFAULT] ?: false,
            phonkReactiveGlow = prefs[Keys.PHONK_REACTIVE_GLOW] ?: true,
            showPlaybackNotification = prefs[Keys.SHOW_PLAYBACK_NOTIFICATION] ?: true,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "",
            lastQueueIdsCsv = prefs[Keys.LAST_QUEUE_IDS_CSV] ?: "",
            lastQueueIndex = prefs[Keys.LAST_QUEUE_INDEX] ?: 0,
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        )
    }

    suspend fun getCurrentSettings(): VoidSettings = settingsFlow.first()

    suspend fun setThemePreset(presetKey: String) {
        context.voidSettingsDataStore.edit { it[Keys.THEME_PRESET] = presetKey }
    }

    suspend fun setCustomAccent(hex: Long, enabled: Boolean) {
        context.voidSettingsDataStore.edit {
            it[Keys.CUSTOM_ACCENT_HEX] = hex
            it[Keys.USE_CUSTOM_ACCENT] = enabled
        }
    }

    suspend fun setMinDurationSec(seconds: Int) {
        context.voidSettingsDataStore.edit { it[Keys.MIN_DURATION_SEC] = seconds.coerceIn(0, 120) }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setCrossfadeDurationSec(seconds: Int) {
        context.voidSettingsDataStore.edit { it[Keys.CROSSFADE_DURATION_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.voidSettingsDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setHandleAudioBecomingNoisy(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.HANDLE_BECOMING_NOISY] = enabled }
    }

    suspend fun setResumeOnLaunch(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.RESUME_ON_LAUNCH] = enabled }
    }

    suspend fun setVinylModeDefault(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.VINYL_MODE_DEFAULT] = enabled }
    }

    suspend fun setPhonkReactiveGlow(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.PHONK_REACTIVE_GLOW] = enabled }
    }

    suspend fun setShowPlaybackNotification(enabled: Boolean) {
        context.voidSettingsDataStore.edit { it[Keys.SHOW_PLAYBACK_NOTIFICATION] = enabled }
    }

    suspend fun setAppLanguage(tag: String) {
        context.voidSettingsDataStore.edit { it[Keys.APP_LANGUAGE] = tag }
    }

    suspend fun saveQueueState(songIds: List<Long>, index: Int, positionMs: Long) {
        context.voidSettingsDataStore.edit {
            it[Keys.LAST_QUEUE_IDS_CSV] = songIds.joinToString(",")
            it[Keys.LAST_QUEUE_INDEX] = index.coerceAtLeast(0)
            it[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }
}
