package com.opentune.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opentune.playback.AudioLevels
import kotlin.math.cos
import kotlin.math.sin

/**
 * Real-time audio spectrum visualizer rendered with Compose Canvas.
 * Connects to [AudioLevels] to produce responsive, fluid spectrum bars that dance to the music.
 */
@Composable
fun AudioSpectrumVisualizer(
    playing: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 28,
    barWidth: Dp = 4.dp,
    barSpacing: Dp = 3.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.secondary,
) {
    DisposableEffect(playing) {
        if (playing) AudioLevels.hold()
        onDispose { if (playing) AudioLevels.release() }
    }

    val bars = remember { mutableStateListOf(*Array(barCount) { 0.08f }) }
    val animatedPrimary by animateColorAsState(primaryColor, tween(600), label = "vizPrimary")
    val animatedAccent by animateColorAsState(accentColor, tween(600), label = "vizAccent")

    LaunchedEffect(playing) {
        if (!playing) {
            // Decay bars to resting position when paused
            while (bars.any { it > 0.08f }) {
                withFrameNanos {
                    for (i in bars.indices) {
                        bars[i] = (bars[i] - 0.03f).coerceAtLeast(0.06f)
                    }
                }
            }
            return@LaunchedEffect
        }

        var phase = 0.0
        while (true) {
            withFrameNanos { now ->
                phase += 0.08
                val level = AudioLevels.at(now)?.let { it.bass * 0.75f + it.level * 0.25f } ?: 0.12f
                val bass = AudioLevels.at(now)?.bass ?: 0.10f

                for (i in 0 until barCount) {
                    val normalizedIdx = i.toFloat() / barCount.toFloat()
                    // Bass emphasis on lower indices, tapering to sparkle on highs
                    val freqBias = if (normalizedIdx < 0.35f) {
                        bass * 1.35f * (1f - normalizedIdx * 0.8f)
                    } else {
                        level * (0.5f + 0.5f * sin(phase + i * 0.65).toFloat().coerceAtLeast(0f))
                    }
                    val harmonic = (sin(phase * 1.5 + i * 0.45) * 0.15f + cos(phase * 0.8 + i * 0.9) * 0.10f).toFloat()
                    val target = ((freqBias + harmonic).coerceIn(0.06f, 1.0f))

                    // Smooth attack and release physics
                    val current = bars[i]
                    val speed = if (target > current) 0.35f else 0.18f
                    bars[i] = current + (target - current) * speed
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val totalWidth = size.width
        val maxHeight = size.height
        val totalBarsWidth = barCount * (barWidth.toPx() + barSpacing.toPx()) - barSpacing.toPx()
        val startX = (totalWidth - totalBarsWidth) / 2f

        val gradient = Brush.verticalGradient(
            colors = listOf(animatedPrimary, animatedAccent),
            startY = maxHeight,
            endY = 0f,
        )

        for (i in 0 until barCount) {
            val barH = (bars[i] * maxHeight).coerceIn(4f, maxHeight)
            val x = startX + i * (barWidth.toPx() + barSpacing.toPx())
            val y = maxHeight - barH

            drawRoundRect(
                brush = gradient,
                topLeft = Offset(x, y),
                size = Size(barWidth.toPx(), barH),
                cornerRadius = CornerRadius(barWidth.toPx() / 2f, barWidth.toPx() / 2f),
            )
        }
    }
}

/**
 * Pulsating ambient halo glow behind album art that reacts dynamically to music bass pulses.
 */
@Composable
fun ArtworkReactiveAura(
    playing: Boolean,
    glowColor: Color,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(playing) {
        if (playing) AudioLevels.hold()
        onDispose { if (playing) AudioLevels.release() }
    }

    val swell = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    LaunchedEffect(playing) {
        if (!playing) {
            swell.floatValue = 0f
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos { now ->
                val bass = AudioLevels.at(now)?.bass ?: 0f
                val target = (bass * 1.4f).coerceIn(0f, 1f)
                swell.floatValue += (target - swell.floatValue) * 0.25f
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val radius = (size.minDimension / 2f) * (0.85f + 0.35f * swell.floatValue)
        val center = Offset(size.width / 2f, size.height / 2f)
        val alpha = (0.25f + 0.45f * swell.floatValue).coerceIn(0f, 0.75f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = alpha), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}
