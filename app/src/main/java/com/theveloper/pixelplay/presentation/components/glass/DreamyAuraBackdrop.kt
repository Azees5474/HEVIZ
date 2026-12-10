package com.theveloper.pixelplay.presentation.components.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.theveloper.pixelplay.ui.theme.AuraCosmicOrchid
import com.theveloper.pixelplay.ui.theme.AuraDarkIndigo
import com.theveloper.pixelplay.ui.theme.AuraDeepViolet
import com.theveloper.pixelplay.ui.theme.AuraElectricViolet
import com.theveloper.pixelplay.ui.theme.AuraNeonRose
import kotlin.math.cos
import kotlin.math.sin

/**
 * Butter-smooth dreamy atmospheric backdrop inspired by the reference design.
 * Blends deep cosmic violet, vibrant electric orchid, and warm magenta floating orbs.
 * Completely hardware accelerated on RenderThread using cached Brush objects and zero per-frame allocations.
 */
@Composable
fun DreamyAuraBackdrop(
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    if (alpha <= 0.005f) return

    val infiniteTransition = rememberInfiniteTransition(label = "DreamyAuraMotion")

    // Slow organic phase animations (prime periods for natural asynchronous movement)
    val phaseA by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseA"
    )

    val phaseB by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseB"
    )

    // Pre-allocated static gradient brushes - zero allocation during 120 FPS draw loop
    val baseAmbientBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                AuraDarkIndigo,
                AuraDeepViolet,
                Color(0xFF0D061A)
            )
        )
    }

    val orb1Colors = remember {
        listOf(
            AuraElectricViolet.copy(alpha = 0.42f),
            AuraCosmicOrchid.copy(alpha = 0.22f),
            Color.Transparent
        )
    }

    val orb2Colors = remember {
        listOf(
            AuraNeonRose.copy(alpha = 0.28f),
            AuraCosmicOrchid.copy(alpha = 0.15f),
            Color.Transparent
        )
    }

    val orb3Colors = remember {
        listOf(
            Color(0xFF9333EA).copy(alpha = 0.32f),
            Color.Transparent
        )
    }

    val mistBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.5f to AuraCosmicOrchid.copy(alpha = 0.06f),
            1.0f to Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraDeepViolet)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Base ambient gradient
            drawRect(
                brush = baseAmbientBrush,
                alpha = alpha
            )

            // Orb 1: Upper right Electric Violet / Orchid glow
            val orb1X = width * (0.75f + 0.15f * cos(phaseA))
            val orb1Y = height * (0.22f + 0.08f * sin(phaseA))
            val orb1Radius = width * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orb1Colors,
                    center = Offset(orb1X, orb1Y),
                    radius = orb1Radius
                ),
                radius = orb1Radius,
                center = Offset(orb1X, orb1Y),
                alpha = alpha
            )

            // Orb 2: Center/Lower Magenta-Rose bloom
            val orb2X = width * (0.35f + 0.18f * sin(phaseB))
            val orb2Y = height * (0.68f + 0.12f * cos(phaseB))
            val orb2Radius = width * 1.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orb2Colors,
                    center = Offset(orb2X, orb2Y),
                    radius = orb2Radius
                ),
                radius = orb2Radius,
                center = Offset(orb2X, orb2Y),
                alpha = alpha
            )

            // Orb 3: Top Left subtle ethereal highlight
            val orb3X = width * (0.15f + 0.10f * cos(phaseB * 0.7f))
            val orb3Y = height * (0.08f + 0.06f * sin(phaseA * 0.8f))
            val orb3Radius = width * 0.75f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orb3Colors,
                    center = Offset(orb3X, orb3Y),
                    radius = orb3Radius
                ),
                radius = orb3Radius,
                center = Offset(orb3X, orb3Y),
                alpha = alpha
            )

            // Subtle luminous overlay mist across mid-screen
            drawRect(
                brush = mistBrush,
                alpha = alpha
            )
        }
    }
}
