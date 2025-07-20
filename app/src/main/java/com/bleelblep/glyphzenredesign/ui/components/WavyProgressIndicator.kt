package com.bleelblep.glyphzenredesign.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

/**
 * Default values for WavyProgressIndicator components
 */
object WavyProgressIndicatorDefaults {
    val indicatorColor: Color @Composable get() = MaterialTheme.colorScheme.primary
    val trackColor: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    val LinearIndicatorStrokeWidth: Dp = 4.dp
    val LinearTrackStrokeWidth: Dp = 4.dp

    val LinearIndicatorTrackGapSize: Dp = 2.dp
    val LinearIndeterminateWavelength: Dp = 24.dp
}

/**
 * Linear wavy progress indicator with expressive animations
 * Following Material 3 Expressive design principles
 */
@Composable
fun LinearWavyProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    strokeWidth: Dp = WavyProgressIndicatorDefaults.LinearIndicatorStrokeWidth,
    trackStrokeWidth: Dp = WavyProgressIndicatorDefaults.LinearTrackStrokeWidth,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    amplitude: Float = 1.0f,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearIndeterminateWavelength,
    waveSpeed: Dp = wavelength
) {
    val density = LocalDensity.current

    // Animate the wave movement
    val infiniteTransition = rememberInfiniteTransition(label = "wavyProgress")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = with(density) { wavelength.toPx() },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1000 * wavelength.value / waveSpeed.value).toInt(),
                easing = LinearEasing
            )
        ),
        label = "waveOffset"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(strokeWidth.coerceAtLeast(4.dp) + gapSize * 2)
            .clipToBounds()
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val centerY = canvasHeight / 2

        val wavelengthPx = with(density) { wavelength.toPx() }
        val amplitudePx = amplitude * (with(density) { strokeWidth.toPx() } / 2) * 0.8f
        val strokeWidthPx = with(density) { strokeWidth.toPx() }
        val trackStrokeWidthPx = with(density) { trackStrokeWidth.toPx() }

        // Draw track (background wavy line)
        drawWavyLine(
            centerY = centerY,
            width = canvasWidth,
            wavelength = wavelengthPx,
            amplitude = amplitudePx * 0.5f, // Less amplitude for track
            offset = waveOffset * 0.3f, // Slower animation for track
            strokeWidth = trackStrokeWidthPx,
            color = trackColor
        )

        // Draw progress indicator (foreground wavy line)
        drawWavyLine(
            centerY = centerY,
            width = canvasWidth,
            wavelength = wavelengthPx,
            amplitude = amplitudePx,
            offset = waveOffset,
            strokeWidth = strokeWidthPx,
            color = color
        )
    }
}

/**
 * Linear wavy progress indicator with determinate progress
 * Following Material 3 Expressive design principles
 */
@Composable
fun LinearWavyProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    strokeWidth: Dp = WavyProgressIndicatorDefaults.LinearIndicatorStrokeWidth,
    trackStrokeWidth: Dp = WavyProgressIndicatorDefaults.LinearTrackStrokeWidth,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    amplitude: Float = 1.0f,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearIndeterminateWavelength,
    waveSpeed: Dp = wavelength
) {
    val density = LocalDensity.current

    // Animate the wave movement
    val infiniteTransition = rememberInfiniteTransition(label = "wavyProgressDeterminate")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = with(density) { wavelength.toPx() },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1000 * wavelength.value / waveSpeed.value).toInt(),
                easing = LinearEasing
            )
        ),
        label = "waveOffset"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(strokeWidth.coerceAtLeast(4.dp) + gapSize * 2)
            .clipToBounds()
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val centerY = canvasHeight / 2

        val wavelengthPx = with(density) { wavelength.toPx() }
        val amplitudePx = amplitude * (with(density) { strokeWidth.toPx() } / 2) * 0.8f
        val strokeWidthPx = with(density) { strokeWidth.toPx() }
        val trackStrokeWidthPx = with(density) { trackStrokeWidth.toPx() }

        // Draw track (full width background)
        drawWavyLine(
            centerY = centerY,
            width = canvasWidth,
            wavelength = wavelengthPx,
            amplitude = amplitudePx * 0.5f,
            offset = waveOffset * 0.3f,
            strokeWidth = trackStrokeWidthPx,
            color = trackColor
        )

        // Draw progress indicator (clipped to progress width)
        val progressWidth = canvasWidth * progress.coerceIn(0f, 1f)
        if (progressWidth > 0) {
            drawWavyLine(
                centerY = centerY,
                width = progressWidth,
                wavelength = wavelengthPx,
                amplitude = amplitudePx,
                offset = waveOffset,
                strokeWidth = strokeWidthPx,
                color = color
            )
        }
    }
}

/**
 * Draw a wavy line using Canvas with proper Material 3 styling
 */
private fun DrawScope.drawWavyLine(
    centerY: Float,
    width: Float,
    wavelength: Float,
    amplitude: Float,
    offset: Float,
    strokeWidth: Float,
    color: Color
) {
    val path = Path()

    // Start from the left edge
    var x = 0f
    val startY = centerY + amplitude * sin((offset) * 2 * PI / wavelength).toFloat()
    path.moveTo(x, startY)

    // Draw the wavy line with smooth curves
    while (x <= width) {
        val y = centerY + amplitude * sin((x + offset) * 2 * PI / wavelength).toFloat()
        path.lineTo(x, y)
        x += 2f // Step size for smoothness
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * Preview component demonstrating different wavy progress indicator configurations
 * Showcasing Material 3 Expressive design patterns
 */
@Preview(showBackground = true)
@Composable
fun WavyProgressIndicatorPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Material 3 Expressive Wavy Progress Indicators",
                style = MaterialTheme.typography.headlineSmall
            )

            // Indeterminate progress indicator
            Text(
                text = "Indeterminate (flowing waves)",
                style = MaterialTheme.typography.bodyMedium
            )
            LinearWavyProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )

            // Determinate progress with different amplitudes
            Text(
                text = "30% Progress - High amplitude",
                style = MaterialTheme.typography.bodyMedium
            )
            LinearWavyProgressIndicator(
                progress = 0.3f,
                amplitude = 1.0f,
                wavelength = 32.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "60% Progress - Medium amplitude",
                style = MaterialTheme.typography.bodyMedium
            )
            LinearWavyProgressIndicator(
                progress = 0.6f,
                amplitude = 0.6f,
                wavelength = 24.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "90% Progress - Low amplitude", style = MaterialTheme.typography.bodyMedium)
            LinearWavyProgressIndicator(
                progress = 0.9f,
                amplitude = 0.3f,
                wavelength = 16.dp,
                modifier = Modifier.fillMaxWidth()
            )

            // Fast wave speed
            Text(text = "Fast wave speed", style = MaterialTheme.typography.bodyMedium)
            LinearWavyProgressIndicator(
                progress = 0.75f,
                amplitude = 0.8f,
                wavelength = 20.dp,
                waveSpeed = 10.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
} 