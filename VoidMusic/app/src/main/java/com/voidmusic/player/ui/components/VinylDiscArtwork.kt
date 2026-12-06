package com.voidmusic.player.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun VinylDiscArtwork(
    artworkUri: Uri?,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    var rotationAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            rotationAngle = (rotationAngle + 1.2f) % 360f
            delay(16L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "vinylPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 6f,
        animationSpec = tween(420),
        label = "tonearm"
    )

    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        // Outer neon aura ring
        Box(
            modifier = Modifier
                .fillMaxSize(0.95f)
                .shadow(
                    elevation = 24.dp,
                    shape = CircleShape,
                    ambientColor = accentColor,
                    spotColor = secondaryAccent
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF16161F),
                            Color(0xFF0A0A0F),
                            Color(0xFF050508)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isPlaying) glowAlpha else 0.25f),
                            secondaryAccent.copy(alpha = if (isPlaying) glowAlpha else 0.20f),
                            accentColor.copy(alpha = if (isPlaying) glowAlpha else 0.25f)
                        )
                    ),
                    shape = CircleShape
                )
                .graphicsLayer {
                    rotationZ = rotationAngle
                },
            contentAlignment = Alignment.Center
        ) {
            // Vinyl concentric grooves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                for (step in 1..11) {
                    val r = maxR * (0.42f + step * 0.048f)
                    drawCircle(
                        color = Color.White.copy(alpha = if (step % 3 == 0) 0.08f else 0.035f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Center album artwork label
            ArtworkImage(
                artworkUri = artworkUri,
                contentDescription = "Vinyl center artwork",
                shape = CircleShape,
                iconSize = 36.dp,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxSize(0.46f)
                    .border(2.dp, accentColor.copy(alpha = 0.7f), CircleShape)
            )

            // Spindle hole
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF08080C))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            )
        }

        // Minimalist futuristic tonearm overlay (top-right corner)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            val pivot = Offset(size.width * 0.88f, size.height * 0.10f)
            val rad = Math.toRadians(armAngle.toDouble())
            val armLen = size.minDimension * 0.38f
            val tip = Offset(
                x = pivot.x - (Math.sin(rad) * armLen).toFloat(),
                y = pivot.y + (Math.cos(rad) * armLen).toFloat()
            )
            drawLine(
                color = Color(0xFFD4D4E0).copy(alpha = 0.75f),
                start = pivot,
                end = tip,
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = accentColor,
                radius = 10f,
                center = pivot
            )
            drawCircle(
                color = secondaryAccent,
                radius = 5f,
                center = tip
            )
        }
    }
}
