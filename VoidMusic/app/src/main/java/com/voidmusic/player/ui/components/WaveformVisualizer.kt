package com.voidmusic.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.voidmusic.player.playback.WaveformVisualizerManager
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WaveformVisualizer(
    isPlaying: Boolean,
    hardwareBars: List<Float>,
    isHardwareActive: Boolean,
    primaryAccent: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    var phaseTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, isHardwareActive) {
        while (isPlaying && !isHardwareActive) {
            phaseTick += 1L
            delay(55L)
        }
    }

    val barCount = WaveformVisualizerManager.BAR_COUNT

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        val totalWidth = size.width
        val maxHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.56f).coerceAtLeast(3f)

        val gradient = Brush.verticalGradient(
            colors = listOf(secondaryAccent, primaryAccent, primaryAccent.copy(alpha = 0.45f))
        )

        for (i in 0 until barCount) {
            val amplitude = if (isHardwareActive && i < hardwareBars.size) {
                hardwareBars[i]
            } else if (isPlaying) {
                val t = phaseTick * 0.24f
                val waveA = abs(sin((i * 0.42f + t).toDouble())).toFloat()
                val waveB = abs(sin((i * 0.21f - t * 0.7f).toDouble() + PI / 4)).toFloat()
                val centerWeight = 1f - (abs(i - barCount / 2f) / (barCount / 2f)) * 0.35f
                ((0.18f + 0.82f * (waveA * 0.65f + waveB * 0.35f)) * centerWeight).coerceIn(0.12f, 1.0f)
            } else {
                0.12f
            }

            val barH = (maxHeight * amplitude).coerceAtLeast(4f)
            val x = i * slotWidth + (slotWidth - barWidth) / 2f
            val y = (maxHeight - barH) / 2f

            drawRoundRect(
                brush = gradient,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
