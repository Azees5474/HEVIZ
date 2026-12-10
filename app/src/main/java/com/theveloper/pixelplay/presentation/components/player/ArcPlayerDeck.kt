package com.theveloper.pixelplay.presentation.components.player

import android.view.MotionEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theveloper.pixelplay.presentation.components.glass.liquidGlass
import com.theveloper.pixelplay.presentation.components.glass.liquidGlassPress
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassPlayButton
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassActionTile
import com.theveloper.pixelplay.ui.theme.AuraCosmicOrchid
import com.theveloper.pixelplay.ui.theme.AuraElectricViolet
import com.theveloper.pixelplay.ui.theme.AuraNeonRose
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature Arc / Dome Now Playing Deck.
 * Features a radial seek arc with glowing scrubber, centered heart action,
 * shuffle / repeat wings, and an animated swirling cosmic vortex Play/Pause button.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ArcPlayerDeck(
    isPlaying: Boolean,
    progressFraction: Float,
    isFavorite: Boolean,
    isShuffleActive: Boolean,
    isRepeatActive: Boolean,
    onSeek: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFavoriteClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var draggingFraction by remember { mutableStateOf<Float?>(null) }
    val displayFraction = draggingFraction ?: progressFraction.coerceIn(0f, 1f)

    // Cosmic portal rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "PortalVortex")
    val portalRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 6000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "portalRotation"
    )

    val portalPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "portalPulse"
    )

    // Dome glass surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .liquidGlass(
                shape = RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp),
                backgroundColor = Color(0xFF28114A).copy(alpha = 0.82f),
                borderAlpha = 0.28f,
                blurRadius = 24.dp
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF581C87).copy(alpha = 0.85f),
                        Color(0xFF2E1065).copy(alpha = 0.95f),
                        Color(0xFF130826)
                    )
                ),
                shape = RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp)
            )
            .clip(RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp))
    ) {
        // --- Radial Arc Seek Track ---
        // Arc spans from 195° (bottom left) to -15° / 345° (bottom right)
        val startAngle = 195f
        val sweepAngle = 150f

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val arcCenter = Offset(size.width / 2f, size.height * 0.92f)
                            val dx = offset.x - arcCenter.x
                            val dy = offset.y - arcCenter.y
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f
                            // Map angle to progress: startAngle (195°) -> 0f, 345° -> 1f
                            if (angle in 190f..350f) {
                                val fraction = ((angle - startAngle) / sweepAngle).coerceIn(0f, 1f)
                                draggingFraction = fraction
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val arcCenter = Offset(size.width / 2f, size.height * 0.92f)
                            val dx = change.position.x - arcCenter.x
                            val dy = change.position.y - arcCenter.y
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f
                            if (angle in 190f..350f) {
                                val fraction = ((angle - startAngle) / sweepAngle).coerceIn(0f, 1f)
                                draggingFraction = fraction
                            }
                        },
                        onDragEnd = {
                            draggingFraction?.let { onSeek(it) }
                            draggingFraction = null
                        },
                        onDragCancel = {
                            draggingFraction = null
                        }
                    )
                }
        ) {
            val width = size.width
            val height = size.height

            // The center of the circle from which the arc is cut
            val arcCenter = Offset(width / 2f, height * 0.90f)
            val arcRadius = width * 0.44f
            val arcRect = Size(arcRadius * 2f, arcRadius * 2f)
            val topLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius)

            // Inactive Background Arc
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active Progress Arc
            val activeSweep = (sweepAngle * displayFraction).coerceAtLeast(1f)
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        AuraCosmicOrchid,
                        Color.White
                    )
                ),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Glowing Thumb Bead on the Arc
            val thumbAngleRad = Math.toRadians((startAngle + activeSweep).toDouble())
            val thumbX = arcCenter.x + arcRadius * cos(thumbAngleRad).toFloat()
            val thumbY = arcCenter.y + arcRadius * sin(thumbAngleRad).toFloat()

            // Outer soft glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        AuraCosmicOrchid.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(thumbX, thumbY),
                    radius = 16.dp.toPx()
                ),
                radius = 16.dp.toPx(),
                center = Offset(thumbX, thumbY)
            )

            // Core solid white thumb
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(thumbX, thumbY)
            )
        }

        // --- Controls Layer ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Heart Favorite Icon positioned right beneath the arc apex
            Box(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .size(36.dp)
                    .liquidGlassPress { onFavoriteClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) AuraNeonRose else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Central Control Row: Shuffle, Previous, Swirling Portal Play/Pause, Next, Repeat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp, start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Shuffle Button (Left wing)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassPress { onShuffleClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleActive) AuraNeonRose else Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Previous Track Button
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassPress { onPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Center: SWIRLING COSMIC PORTAL PLAY/PAUSE
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = if (isPlaying) portalPulse else 1f
                            scaleY = if (isPlaying) portalPulse else 1f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Outer Cosmic Swirling Vortex Ring
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .rotate(portalRotation)
                            .clip(CircleShape)
                            .border(
                                width = 3.dp,
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        AuraElectricViolet,
                                        Color(0xFF38BDF8),
                                        AuraNeonRose,
                                        AuraCosmicOrchid,
                                        AuraElectricViolet
                                    )
                                ),
                                shape = CircleShape
                            )
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF9333EA).copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // 3D Glowing Neon Purple Play/Pause Button
                    NeonGlassPlayButton(
                        isPlaying = isPlaying,
                        onClick = onPlayPause,
                        size = 62.dp,
                        iconSize = 32.dp
                    )
                }

                // Next Track Button
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassPress { onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Repeat Button (Right wing)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassPress { onRepeatClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (isRepeatActive) AuraNeonRose else Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
