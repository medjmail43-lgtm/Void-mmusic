package com.voidmusic.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.database.EqualizerConfigEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class AudioEffectsManager(
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var boundSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    init {
        scope.launch {
            val saved = repository.getEqualizerConfig()
            _state.update {
                it.copy(
                    isEnabled = saved.enabled,
                    selectedPreset = saved.presetName.ifBlank { "Phonk" },
                    bassBoostStrength = saved.bassBoostStrength.coerceIn(0, 1000),
                    virtualizerStrength = saved.virtualizerStrength.coerceIn(0, 1000)
                )
            }
        }
    }

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (boundSessionId == audioSessionId && equalizer != null) return

        releaseEffects()
        boundSessionId = audioSessionId

        scope.launch {
            val saved = repository.getEqualizerConfig()
            initHardwareEffects(audioSessionId, saved)
        }
    }

    private fun initHardwareEffects(audioSessionId: Int, saved: EqualizerConfigEntity) {
        var eqInstance: Equalizer? = null
        var eqSupported = false
        var minMb = -1500
        var maxMb = 1500
        val bands = mutableListOf<EqualizerBand>()

        try {
            eqInstance = Equalizer(0, audioSessionId)
            eqSupported = true
            val range = eqInstance.bandLevelRange
            minMb = range[0].toInt()
            maxMb = range[1].toInt()
            val numBands = eqInstance.numberOfBands.toInt()
            val savedLevels = saved.bandLevelsCsv
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }

            val presetCurve = if (saved.presetName != "Custom" && savedLevels.isEmpty()) {
                VoidEqPresets.getNormalizedCurve(saved.presetName)
            } else null

            for (i in 0 until numBands) {
                val centerHz = eqInstance.getCenterFreq(i.toShort()) / 1000
                val label = formatFreqLabel(centerHz)
                val targetLevel = when {
                    i < savedLevels.size -> savedLevels[i].coerceIn(minMb, maxMb)
                    presetCurve != null -> {
                        val norm = interpolateCurve(presetCurve, i, numBands)
                        (norm * maxMb).roundToInt().coerceIn(minMb, maxMb)
                    }
                    else -> eqInstance.getBandLevel(i.toShort()).toInt()
                }
                eqInstance.setBandLevel(i.toShort(), targetLevel.toShort())
                bands.add(
                    EqualizerBand(
                        index = i,
                        centerFreqHz = centerHz,
                        label = label,
                        levelMillibels = targetLevel
                    )
                )
            }
            eqInstance.enabled = saved.enabled
        } catch (_: Throwable) {
            eqSupported = false
            try {
                eqInstance?.release()
            } catch (_: Throwable) {
            }
            eqInstance = null
        }

        var bbInstance: BassBoost? = null
        var bbSupported = false
        try {
            bbInstance = BassBoost(0, audioSessionId)
            bbSupported = bbInstance.strengthSupported
            if (bbSupported) {
                bbInstance.setStrength(saved.bassBoostStrength.coerceIn(0, 1000).toShort())
            }
            bbInstance.enabled = saved.enabled
        } catch (_: Throwable) {
            bbSupported = false
            try {
                bbInstance?.release()
            } catch (_: Throwable) {
            }
            bbInstance = null
        }

        var virtInstance: Virtualizer? = null
        var virtSupported = false
        try {
            virtInstance = Virtualizer(0, audioSessionId)
            virtSupported = virtInstance.strengthSupported
            if (virtSupported) {
                virtInstance.setStrength(saved.virtualizerStrength.coerceIn(0, 1000).toShort())
            }
            virtInstance.enabled = saved.enabled
        } catch (_: Throwable) {
            virtSupported = false
            try {
                virtInstance?.release()
            } catch (_: Throwable) {
            }
            virtInstance = null
        }

        equalizer = eqInstance
        bassBoost = bbInstance
        virtualizer = virtInstance

        _state.value = EqualizerState(
            isSupported = eqSupported,
            isEnabled = saved.enabled,
            selectedPreset = saved.presetName.ifBlank { "Phonk" },
            minLevelMb = minMb,
            maxLevelMb = maxMb,
            bands = bands,
            bassBoostSupported = bbSupported,
            bassBoostStrength = saved.bassBoostStrength.coerceIn(0, 1000),
            virtualizerSupported = virtSupported,
            virtualizerStrength = saved.virtualizerStrength.coerceIn(0, 1000)
        )
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
        } catch (_: Throwable) {
        }
        _state.update { it.copy(isEnabled = enabled) }
        persistCurrentState()
    }

    fun selectPreset(presetName: String) {
        val current = _state.value
        if (presetName == "Custom") {
            _state.update { it.copy(selectedPreset = "Custom") }
            persistCurrentState()
            return
        }

        val curve = VoidEqPresets.getNormalizedCurve(presetName)
        val numBands = current.bands.size.coerceAtLeast(1)
        val updatedBands = current.bands.mapIndexed { idx, band ->
            val norm = interpolateCurve(curve, idx, numBands)
            val level = (norm * current.maxLevelMb).roundToInt()
                .coerceIn(current.minLevelMb, current.maxLevelMb)
            try {
                equalizer?.setBandLevel(idx.toShort(), level.toShort())
            } catch (_: Throwable) {
            }
            band.copy(levelMillibels = level)
        }

        val suggestedBass = VoidEqPresets.defaultBassBoostForPreset(presetName)
        val suggestedVirt = VoidEqPresets.defaultVirtualizerForPreset(presetName)
        try {
            if (current.bassBoostSupported) {
                bassBoost?.setStrength(suggestedBass.toShort())
            }
            if (current.virtualizerSupported) {
                virtualizer?.setStrength(suggestedVirt.toShort())
            }
        } catch (_: Throwable) {
        }

        _state.update {
            it.copy(
                selectedPreset = presetName,
                bands = updatedBands,
                bassBoostStrength = if (current.bassBoostSupported) suggestedBass else it.bassBoostStrength,
                virtualizerStrength = if (current.virtualizerSupported) suggestedVirt else it.virtualizerStrength
            )
        }
        persistCurrentState()
    }

    fun setBandLevel(bandIndex: Int, levelMillibels: Int) {
        val current = _state.value
        val clamped = levelMillibels.coerceIn(current.minLevelMb, current.maxLevelMb)
        try {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort())
        } catch (_: Throwable) {
        }
        val updatedBands = current.bands.map {
            if (it.index == bandIndex) it.copy(levelMillibels = clamped) else it
        }
        _state.update {
            it.copy(
                selectedPreset = "Custom",
                bands = updatedBands
            )
        }
        persistCurrentState()
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            if (_state.value.bassBoostSupported) {
                bassBoost?.setStrength(clamped.toShort())
            }
        } catch (_: Throwable) {
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
        persistCurrentState()
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            if (_state.value.virtualizerSupported) {
                virtualizer?.setStrength(clamped.toShort())
            }
        } catch (_: Throwable) {
        }
        _state.update { it.copy(virtualizerStrength = clamped) }
        persistCurrentState()
    }

    fun resetFlat() {
        val current = _state.value
        val updatedBands = current.bands.map { band ->
            try {
                equalizer?.setBandLevel(band.index.toShort(), 0.toShort())
            } catch (_: Throwable) {
            }
            band.copy(levelMillibels = 0)
        }
        try {
            if (current.bassBoostSupported) bassBoost?.setStrength(0)
            if (current.virtualizerSupported) virtualizer?.setStrength(0)
        } catch (_: Throwable) {
        }
        _state.update {
            it.copy(
                selectedPreset = "Custom",
                bands = updatedBands,
                bassBoostStrength = 0,
                virtualizerStrength = 0
            )
        }
        persistCurrentState()
    }

    private fun persistCurrentState() {
        val s = _state.value
        val csv = s.bands.joinToString(",") { it.levelMillibels.toString() }
        scope.launch {
            repository.saveEqualizerConfig(
                EqualizerConfigEntity(
                    id = 1,
                    enabled = s.isEnabled,
                    presetName = s.selectedPreset,
                    bandLevelsCsv = csv,
                    bassBoostStrength = s.bassBoostStrength,
                    virtualizerStrength = s.virtualizerStrength
                )
            )
        }
    }

    @Synchronized
    fun releaseEffects() {
        try {
            equalizer?.release()
        } catch (_: Throwable) {
        }
        try {
            bassBoost?.release()
        } catch (_: Throwable) {
        }
        try {
            virtualizer?.release()
        } catch (_: Throwable) {
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        boundSessionId = 0
    }

    private fun interpolateCurve(curve: List<Float>, bandIndex: Int, totalBands: Int): Float {
        if (curve.isEmpty()) return 0f
        if (totalBands <= 1) return curve.first()
        val pos = bandIndex.toFloat() / (totalBands - 1).toFloat() * (curve.size - 1)
        val low = pos.toInt().coerceIn(0, curve.lastIndex)
        val high = (low + 1).coerceIn(0, curve.lastIndex)
        val frac = pos - low
        return curve[low] + (curve[high] - curve[low]) * frac
    }

    private fun formatFreqLabel(hz: Int): String = when {
        hz >= 1000 -> {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
        }
        else -> "${hz}Hz"
    }
}
