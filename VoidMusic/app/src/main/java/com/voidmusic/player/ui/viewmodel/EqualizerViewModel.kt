package com.voidmusic.player.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.voidmusic.player.playback.AudioEffectsManager
import com.voidmusic.player.playback.EqualizerState
import kotlinx.coroutines.flow.StateFlow

class EqualizerViewModel(
    private val effectsManager: AudioEffectsManager
) : ViewModel() {

    val state: StateFlow<EqualizerState> = effectsManager.state

    fun setEnabled(enabled: Boolean) = effectsManager.setEnabled(enabled)
    fun selectPreset(presetName: String) = effectsManager.selectPreset(presetName)
    fun setBandLevel(bandIndex: Int, levelMillibels: Int) =
        effectsManager.setBandLevel(bandIndex, levelMillibels)
    fun setBassBoostStrength(strength: Int) = effectsManager.setBassBoostStrength(strength)
    fun setVirtualizerStrength(strength: Int) = effectsManager.setVirtualizerStrength(strength)
    fun resetFlat() = effectsManager.resetFlat()
}
