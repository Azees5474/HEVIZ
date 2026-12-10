package com.theveloper.pixelplay.presentation.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

// Palette constants matching the glowing 3D neon-purple glass aesthetic
val NeonPurpleBright = Color(0xFFC042FF)
val NeonPurplePrimary = Color(0xFFA855F7)
val NeonPurpleDeep = Color(0xFF7E22CE)
val NeonPurpleDark = Color(0xFF581C87)
val NeonGlassFill = Color(0x38120626)
val NeonGlassBorder = Color(0x33FFFFFF)

/**
 * 3D Elevated Glowing Neon Purple Pill Button matching [New] [Popular] [Following]
 * from the reference design.
 */
@Composable
fun NeonGlassPillButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NeonPillScale"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
        animationSpec = tween(150),
        label = "NeonPillText"
    )

    val pillShape = CircleShape

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassPress { onClick() }
            .then(
                if (isSelected) {
                    Modifier
                        .shadow(
                            elevation = 14.dp,
                            shape = pillShape,
                            spotColor = NeonPurpleBright,
                            ambientColor = NeonPurplePrimary,
                            clip = false
                        )
                        .clip(pillShape)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(NeonPurpleBright, NeonPurpleDeep)
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.15f)
                                )
                            ),
                            shape = pillShape
                        )
                        .drawWithContent {
                            drawContent()
                            // Specular top highlight sheen
                            val strokeWidth = 1.2.dp.toPx()
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.5f),
                                        Color.White.copy(alpha = 0.1f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(drawContext.size.width * 0.15f, strokeWidth),
                                end = Offset(drawContext.size.width * 0.85f, strokeWidth),
                                strokeWidth = strokeWidth
                            )
                        }
                } else {
                    Modifier
                        .clip(pillShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            ),
                            shape = pillShape
                        )
                }
            )
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                color = textColor,
                fontSize = 13.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.1.sp
            )
        }
    }
}

/**
 * Circular 3D Glowing Electric Purple Play/Pause Button matching the music player
 * card in the reference image.
 */
@Composable
fun NeonGlassPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 26.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .liquidGlassPress { onClick() }
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                spotColor = NeonPurpleBright,
                ambientColor = NeonPurpleDeep,
                clip = false
            )
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonPurpleBright,
                        NeonPurplePrimary,
                        NeonPurpleDark
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        NeonPurpleBright.copy(alpha = 0.40f),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            )
            .drawWithContent {
                drawContent()
                // Top specular arc sheen
                val strokeWidth = 1.5.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.70f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(drawContext.size.width * 0.2f, strokeWidth),
                    end = Offset(drawContext.size.width * 0.8f, strokeWidth),
                    strokeWidth = strokeWidth
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Squircle Frosted Glass Action Button (Heart, Bell with badge, Share, More).
 */
@Composable
fun NeonGlassActionTile(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasBadge: Boolean = false,
    isActive: Boolean = false,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    shape: Shape = AbsoluteSmoothCornerShape(
        cornerRadiusTR = 16.dp, cornerRadiusTL = 16.dp,
        cornerRadiusBR = 16.dp, cornerRadiusBL = 16.dp,
        smoothnessAsPercentTR = 60, smoothnessAsPercentTL = 60,
        smoothnessAsPercentBR = 60, smoothnessAsPercentBL = 60
    )
) {
    Box(
        modifier = modifier
            .size(size)
            .liquidGlassPress { onClick() }
            .then(
                if (isActive) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        spotColor = NeonPurpleBright,
                        ambientColor = NeonPurpleDeep,
                        clip = false
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isActive) 0.18f else 0.09f),
                        Color.White.copy(alpha = 0.03f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isActive) NeonPurpleBright.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) NeonPurpleBright else Color.White,
            modifier = Modifier.size(iconSize)
        )

        // Glowing notification badge dot (like the bell in the image)
        if (hasBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp)
                    .size(7.dp)
                    .shadow(4.dp, CircleShape, spotColor = NeonPurpleBright)
                    .clip(CircleShape)
                    .background(NeonPurpleBright)
            )
        }
    }
}

/**
 * 3D Elevated Glowing Neon Violet Dock Item for the floating bottom navigation dock.
 */
@Composable
fun NeonGlassDockButton(
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "DockButtonScale"
    )

    val dockShape = AbsoluteSmoothCornerShape(
        cornerRadiusTR = 16.dp, cornerRadiusTL = 16.dp,
        cornerRadiusBR = 16.dp, cornerRadiusBL = 16.dp,
        smoothnessAsPercentTR = 60, smoothnessAsPercentTL = 60,
        smoothnessAsPercentBR = 60, smoothnessAsPercentBL = 60
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassPress { onClick() }
            .then(
                if (isSelected) {
                    Modifier
                        .size(width = 54.dp, height = 38.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = dockShape,
                            spotColor = NeonPurpleBright,
                            ambientColor = NeonPurpleDeep,
                            clip = false
                        )
                        .clip(dockShape)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(NeonPurpleBright, NeonPurpleDeep)
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.15f)
                                )
                            ),
                            shape = dockShape
                        )
                } else {
                    Modifier
                        .size(width = 54.dp, height = 38.dp)
                        .clip(dockShape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

/**
 * 3D Glowing Purple Toggle Switch matching the switch in the reference image.
 */
@Composable
fun NeonGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "SwitchThumbOffset"
    )

    val trackShape = CircleShape

    Box(
        modifier = modifier
            .width(56.dp)
            .height(32.dp)
            .liquidGlassPress { onCheckedChange(!checked) }
            .clip(trackShape)
            .background(Color(0x55120626))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = trackShape
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .then(
                    if (checked) {
                        Modifier
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = NeonPurpleBright,
                                ambientColor = NeonPurpleDeep,
                                clip = false
                            )
                            .clip(CircleShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(NeonPurpleBright, NeonPurpleDeep)
                                )
                            )
                            .border(1.2.dp, Color.White.copy(alpha = 0.80f), CircleShape)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f))
                    }
                )
        )
    }
}

/**
 * Sleek Neon Progress Seek Bar with 3D Glowing Bead Scrubber Thumb.
 */
@Composable
fun NeonGlassProgressBar(
    progress: Float, // 0f..1f
    onSeek: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Background track trough
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )

        // Active glowing neon purple fill
        Box(
            modifier = Modifier
                .fillMaxWidth(clampedProgress)
                .height(6.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(NeonPurpleDeep, NeonPurpleBright)
                    )
                )
        )

        // 3D Glowing Bead Scrubber Thumb
        Box(
            modifier = Modifier
                .fillMaxWidth(clampedProgress)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(16.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        spotColor = NeonPurpleBright,
                        clip = false
                    )
                    .clip(CircleShape)
                    .background(NeonPurpleBright)
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}
