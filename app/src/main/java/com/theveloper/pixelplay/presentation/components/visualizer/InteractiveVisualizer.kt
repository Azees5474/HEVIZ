package com.theveloper.pixelplay.presentation.components.visualizer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VisualizerStyle(val displayName: String) {
    SPECTRUM_BARS("Spectrum"),
    WAVE_RIBBON("Fluid Wave"),
    NEON_PULSE("Aura Pulse")
}

/**
 * Interactive Visualizer with fluid interpolation, multiple aesthetic modes,
 * and intensity dampening for accessibility and performance.
 */
@Composable
fun InteractiveVisualizer(
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    style: VisualizerStyle = VisualizerStyle.WAVE_RIBBON,
    height: Dp = 64.dp,
    intensity: Float = 1.0f
) {
    val effectiveIntensity by animateFloatAsState(
        targetValue = if (isPlaying) intensity else 0.15f * intensity,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "VisualizerIntensity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "VisualizerMotion")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "VisualizerPhase"
    )

    val harmonicPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "VisualizerPulse"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (style) {
                VisualizerStyle.WAVE_RIBBON -> {
                    drawFluidWaveRibbon(
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        phase = phase,
                        intensity = effectiveIntensity,
                        pulse = harmonicPulse
                    )
                }
                VisualizerStyle.SPECTRUM_BARS -> {
                    drawSpectrumBars(
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        phase = phase,
                        intensity = effectiveIntensity,
                        pulse = harmonicPulse
                    )
                }
                VisualizerStyle.NEON_PULSE -> {
                    drawNeonPulseAura(
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        phase = phase,
                        intensity = effectiveIntensity,
                        pulse = harmonicPulse
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFluidWaveRibbon(
    primaryColor: Color,
    secondaryColor: Color,
    phase: Float,
    intensity: Float,
    pulse: Float
) {
    val width = size.width
    val height = size.height
    val centerY = height * 0.5f

    val path1 = Path()
    val path2 = Path()

    val segments = 48
    val dx = width / segments

    path1.moveTo(0f, centerY)
    path2.moveTo(0f, centerY)

    for (i in 0..segments) {
        val x = i * dx
        val normalizedX = x / width

        // Multi-frequency harmonic synthesis
        val wave1 = sin(normalizedX * 4f * PI.toFloat() + phase) * 0.6f +
                sin(normalizedX * 8f * PI.toFloat() - phase * 1.5f) * 0.4f
        val wave2 = cos(normalizedX * 3.5f * PI.toFloat() - phase * 1.2f) * 0.55f +
                sin(normalizedX * 7f * PI.toFloat() + phase * 0.8f) * 0.45f

        val y1 = centerY + (wave1 * height * 0.38f * intensity * pulse)
        val y2 = centerY + (wave2 * height * 0.32f * intensity)

        if (i == 0) {
            path1.moveTo(x, y1)
            path2.moveTo(x, y2)
        } else {
            path1.lineTo(x, y1)
            path2.lineTo(x, y2)
        }
    }

    // Draw primary glowing wave
    drawPath(
        path = path1,
        brush = Brush.horizontalGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.2f),
                primaryColor.copy(alpha = 0.85f * intensity),
                secondaryColor.copy(alpha = 0.9f * intensity),
                secondaryColor.copy(alpha = 0.2f)
            )
        ),
        style = Stroke(width = 3.5.dp.toPx())
    )

    // Draw secondary soft wave ribbon
    drawPath(
        path = path2,
        brush = Brush.horizontalGradient(
            colors = listOf(
                secondaryColor.copy(alpha = 0.15f),
                secondaryColor.copy(alpha = 0.65f * intensity),
                primaryColor.copy(alpha = 0.7f * intensity),
                primaryColor.copy(alpha = 0.15f)
            )
        ),
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun DrawScope.drawSpectrumBars(
    primaryColor: Color,
    secondaryColor: Color,
    phase: Float,
    intensity: Float,
    pulse: Float
) {
    val barCount = 28
    val spacing = 4.dp.toPx()
    val totalSpacing = spacing * (barCount - 1)
    val barWidth = (size.width - totalSpacing) / barCount
    val maxBarHeight = size.height * 0.85f
    val centerY = size.height * 0.5f

    for (i in 0 until barCount) {
        val x = i * (barWidth + spacing)
        val normalizedIndex = i.toFloat() / barCount

        // Harmonic envelope with symmetrical peak in center
        val centerWeight = sin(normalizedIndex * PI.toFloat())
        val dynamicHeight = (
                sin(normalizedIndex * 6f * PI.toFloat() + phase * 2f) * 0.35f +
                        cos(normalizedIndex * 3f * PI.toFloat() - phase) * 0.45f + 0.5f
                ).coerceIn(0.1f, 1f) * maxBarHeight * centerWeight * intensity * pulse

        val top = centerY - (dynamicHeight / 2f)
        val brush = Brush.verticalGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.95f),
                secondaryColor.copy(alpha = 0.75f)
            ),
            startY = top,
            endY = top + dynamicHeight
        )

        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, top),
            size = Size(barWidth, dynamicHeight.coerceAtLeast(4.dp.toPx())),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )

        // Peak decay dot
        val peakDotY = (top - 5.dp.toPx()).coerceAtLeast(0f)
        drawCircle(
            color = primaryColor.copy(alpha = (0.8f * intensity).coerceIn(0f, 1f)),
            radius = barWidth * 0.45f,
            center = Offset(x + barWidth / 2f, peakDotY)
        )
    }
}

private fun DrawScope.drawNeonPulseAura(
    primaryColor: Color,
    secondaryColor: Color,
    phase: Float,
    intensity: Float,
    pulse: Float
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.height * 0.46f

    for (ring in 1..4) {
        val ringPhase = (phase + ring * (PI / 2f).toFloat()) % (2f * PI.toFloat())
        val normalizedPhase = ringPhase / (2f * PI.toFloat())
        val radius = maxRadius * normalizedPhase * pulse
        val alpha = ((1f - normalizedPhase) * 0.75f * intensity).coerceIn(0f, 1f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = alpha),
                    secondaryColor.copy(alpha = alpha * 0.5f),
                    Color.Transparent
                ),
                center = center,
                radius = radius.coerceAtLeast(1f)
            ),
            radius = radius,
            center = center,
            style = Stroke(width = (2.5f * (1f - normalizedPhase) + 1f).dp.toPx())
        )
    }
}

/**
 * Visualizer Style Selector chip row for quick selection in Audio Lab and Player settings.
 */
@Composable
fun VisualizerStyleSelector(
    selectedStyle: VisualizerStyle,
    onStyleSelected: (VisualizerStyle) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VisualizerStyle.values().forEach { style ->
            val isSelected = style == selectedStyle
            val backgroundColor = if (isSelected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f)
            val textColor = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            val icon = when (style) {
                VisualizerStyle.SPECTRUM_BARS -> Icons.Rounded.GraphicEq
                VisualizerStyle.WAVE_RIBBON -> Icons.Rounded.Waves
                VisualizerStyle.NEON_PULSE -> Icons.Rounded.RadioButtonChecked
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onStyleSelected(style) }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = style.displayName,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = style.displayName,
                    color = textColor,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
                )
            }
        }
    }
}
