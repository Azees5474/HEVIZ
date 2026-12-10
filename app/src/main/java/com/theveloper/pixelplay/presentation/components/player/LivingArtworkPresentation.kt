package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ColorTransitionEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Living ambient glow that radiates softly behind the album artwork.
 * Interpolates color changes smoothly across track transitions and adds
 * subtle floating harmonic motion.
 */
@Composable
fun LivingArtworkAmbientGlow(
    primaryGlowColor: Color,
    secondaryGlowColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    glowSize: Dp = 280.dp,
    intensity: Float = 0.55f
) {
    // Smooth color interpolation across song changes
    val animatedPrimaryColor by animateColorAsState(
        targetValue = primaryGlowColor.copy(alpha = (intensity * 0.75f).coerceIn(0f, 1f)),
        animationSpec = tween(durationMillis = 750, easing = ColorTransitionEasing),
        label = "LivingGlowPrimaryColor"
    )

    val animatedSecondaryColor by animateColorAsState(
        targetValue = secondaryGlowColor.copy(alpha = (intensity * 0.45f).coerceIn(0f, 1f)),
        animationSpec = tween(durationMillis = 850, easing = ColorTransitionEasing),
        label = "LivingGlowSecondaryColor"
    )

    // Gentle breathing harmonic oscillation
    val infiniteTransition = rememberInfiniteTransition(label = "LivingArtworkBreathing")
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isPlaying) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowBreatheScale"
    )

    val floatOffsetY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = if (isPlaying) 5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowFloatOffsetY"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Base outer diffuse aura
        Box(
            modifier = Modifier
                .size(glowSize * 1.25f)
                .offset(y = (floatOffsetY * 0.8f).dp)
                .graphicsLayer {
                    scaleX = breatheScale * 1.1f
                    scaleY = breatheScale * 1.1f
                    alpha = 0.65f
                }
                .blur(56.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimaryColor,
                            animatedSecondaryColor,
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Core warm vibrant aura behind the artwork
        Box(
            modifier = Modifier
                .size(glowSize)
                .offset(y = floatOffsetY.dp)
                .graphicsLayer {
                    scaleX = breatheScale
                    scaleY = breatheScale
                    alpha = 0.9f
                }
                .blur(36.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimaryColor,
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
    }
}

/**
 * Depth and subtle floating container for the album artwork card.
 */
@Composable
fun LivingArtworkContainer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ArtworkFloatMotion")

    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = if (isPlaying) 3f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ArtworkFloatY"
    )

    val subtleTilt by infiniteTransition.animateFloat(
        initialValue = -0.75f,
        targetValue = if (isPlaying) 0.75f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ArtworkSubtleTilt"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = floatY
                rotationZ = subtleTilt
                // Subtle perspective camera distance
                cameraDistance = 12f * density
            },
        content = content
    )
}
