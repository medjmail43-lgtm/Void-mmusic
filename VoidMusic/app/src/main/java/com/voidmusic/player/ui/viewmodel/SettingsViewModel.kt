package com.voidmusic.player.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.data.SettingsDataStore
import com.voidmusic.player.data.VoidSettings
import com.voidmusic.player.domain.model.AppLanguage
import com.voidmusic.player.domain.model.VoidThemePreset
import com.voidmusic.player.utils.LocaleHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val repository: MusicRepository
) : ViewModel() {

    val settings: StateFlow<VoidSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoidSettings())

    fun setThemePreset(preset: VoidThemePreset) {
        viewModelScope.launch {
            settingsDataStore.setThemePreset(preset.key)
            if (preset == VoidThemePreset.DYNAMIC_ARTWORK) {
                settingsDataStore.setCustomAccent(settings.value.customAccentHex, enabled = false)
            }
        }
    }

    fun setCustomAccent(colorHex: Long, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setCustomAccent(colorHex, enabled)
        }
    }

    fun setMinDurationSec(seconds: Int) {
        viewModelScope.launch {
            settingsDataStore.setMinDurationSec(seconds)
            repository.scanLibrary()
        }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setGaplessPlayback(enabled)
        }
    }

    fun setCrossfadeDurationSec(seconds: Int) {
        viewModelScope.launch {
            settingsDataStore.setCrossfadeDurationSec(seconds)
        }
    }

    fun setHandleAudioBecomingNoisy(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setHandleAudioBecomingNoisy(enabled)
        }
    }

    fun setResumeOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setResumeOnLaunch(enabled)
        }
    }

    fun setVinylModeDefault(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setVinylModeDefault(enabled)
        }
    }

    fun setPhonkReactiveGlow(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPhonkReactiveGlow(enabled)
        }
    }

    fun setShowPlaybackNotification(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowPlaybackNotification(enabled)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsDataStore.setAppLanguage(language.tag)
            LocaleHelper.applyLanguage(language.tag)
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            repository.scanLibrary()
        }
    }
}
