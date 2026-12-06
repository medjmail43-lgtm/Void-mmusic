package com.voidmusic.player.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot

class WaveformVisualizerManager(private val context: Context) {

    companion object {
        const val BAR_COUNT = 28
    }

    private var visualizer: Visualizer? = null
    private var currentSessionId: Int = 0

    private val _bars = MutableStateFlow(List(BAR_COUNT) { 0.12f })
    val bars: StateFlow<List<Float>> = _bars.asStateFlow()

    private val _isUsingHardwareFft = MutableStateFlow(false)
    val isUsingHardwareFft: StateFlow<Boolean> = _isUsingHardwareFft.asStateFlow()

    @Synchronized
    fun attachToSession(audioSessionId: Int, isPlaying: Boolean) {
        if (audioSessionId <= 0) return
        val hasRecordPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasRecordPermission) {
            release()
            _isUsingHardwareFft.value = false
            return
        }

        if (currentSessionId == audioSessionId && visualizer != null) {
            try {
                visualizer?.enabled = isPlaying
            } catch (_: Throwable) {
            }
            return
        }

        release()
        currentSessionId = audioSessionId

        try {
            val vis = Visualizer(audioSessionId)
            val captureRange = Visualizer.getCaptureSizeRange()
            vis.captureSize = captureRange[1].coerceAtMost(512)
            vis.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int
                    ) {
                        // FFT listener handles bar amplitudes
                    }

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int
                    ) {
                        if (fft == null || fft.size < 4) return
                        val computed = MutableList(BAR_COUNT) { 0.08f }
                        val usableBins = (fft.size / 2).coerceAtLeast(BAR_COUNT)
                        val binsPerBar = (usableBins / BAR_COUNT).coerceAtLeast(1)

                        for (barIdx in 0 until BAR_COUNT) {
                            var sum = 0f
                            val startBin = (barIdx * binsPerBar).coerceAtLeast(1)
                            for (b in 0 until binsPerBar) {
                                val realIdx = (startBin + b) * 2
                                val imagIdx = realIdx + 1
                                if (imagIdx < fft.size) {
                                    val mag = hypot(
                                        fft[realIdx].toFloat(),
                                        fft[imagIdx].toFloat()
                                    )
                                    sum += mag
                                }
                            }
                            val avg = sum / binsPerBar
                            val normalized = (avg / 48f).coerceIn(0.08f, 1.0f)
                            computed[barIdx] = normalized
                        }
                        _bars.value = computed
                    }
                },
                Visualizer.getMaxCaptureRate() / 2,
                false,
                true
            )
            vis.enabled = isPlaying
            visualizer = vis
            _isUsingHardwareFft.value = true
        } catch (_: Throwable) {
            release()
            _isUsingHardwareFft.value = false
        }
    }

    fun setPlaying(isPlaying: Boolean) {
        try {
            visualizer?.enabled = isPlaying
        } catch (_: Throwable) {
        }
        if (!isPlaying && _isUsingHardwareFft.value) {
            _bars.value = List(BAR_COUNT) { 0.10f }
        }
    }

    @Synchronized
    fun release() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Throwable) {
        }
        visualizer = null
        currentSessionId = 0
        _isUsingHardwareFft.value = false
    }
}
