package com.voidmusic.player.playback

data class EqualizerBand(
    val index: Int,
    val centerFreqHz: Int,
    val label: String,
    val levelMillibels: Int
)

data class EqualizerState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val selectedPreset: String = "Phonk",
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bands: List<EqualizerBand> = emptyList(),
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 0,
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0
)

object VoidEqPresets {
    val presetNames: List<String> = listOf(
        "Phonk",
        "Bass Boost",
        "Deep Bass",
        "Electronic",
        "Rock",
        "Pop",
        "Classical",
        "Custom"
    )

    /**
     * Normalized band multipliers in [-1f, +1f] across 5 canonical frequency bands:
     * 60 Hz (Sub/Bass), 230 Hz (Warmth/Punch), 910 Hz (Mids), 3.6 kHz (Presence/Cowbell), 14 kHz (Air/Hi-Hats)
     */
    fun getNormalizedCurve(presetName: String): List<Float> = when (presetName) {
        "Phonk" -> listOf(0.88f, 0.52f, -0.18f, 0.48f, 0.72f)
        "Bass Boost" -> listOf(0.82f, 0.50f, 0.05f, 0.0f, 0.08f)
        "Deep Bass" -> listOf(0.95f, 0.68f, -0.10f, -0.15f, 0.10f)
        "Electronic" -> listOf(0.65f, 0.35f, -0.15f, 0.42f, 0.68f)
        "Rock" -> listOf(0.45f, 0.22f, -0.12f, 0.38f, 0.55f)
        "Pop" -> listOf(0.18f, 0.32f, 0.40f, 0.25f, 0.15f)
        "Classical" -> listOf(0.32f, 0.12f, -0.08f, 0.24f, 0.46f)
        else -> listOf(0f, 0f, 0f, 0f, 0f)
    }

    fun defaultBassBoostForPreset(presetName: String): Int = when (presetName) {
        "Phonk" -> 620
        "Bass Boost" -> 760
        "Deep Bass" -> 900
        "Electronic" -> 420
        else -> 0
    }

    fun defaultVirtualizerForPreset(presetName: String): Int = when (presetName) {
        "Phonk" -> 380
        "Electronic" -> 450
        "Classical" -> 300
        else -> 0
    }
}
