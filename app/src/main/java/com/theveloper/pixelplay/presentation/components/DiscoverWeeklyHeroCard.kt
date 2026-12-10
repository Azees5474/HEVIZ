package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.components.glass.liquidGlass
import com.theveloper.pixelplay.presentation.components.glass.liquidGlassPress
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassActionTile
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassPlayButton
import com.theveloper.pixelplay.ui.theme.AuraCosmicOrchid
import com.theveloper.pixelplay.ui.theme.AuraElectricViolet
import com.theveloper.pixelplay.ui.theme.AuraNeonRose
import com.theveloper.pixelplay.ui.theme.AuraSoftLilac
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

/**
 * "Discover weekly" hero card matching the Curated & Trending design.
 */
@Composable
fun DiscoverWeeklyHeroCard(
    title: String = "Discover weekly",
    subtitle: String = "The original slow instrumental best paly lists.",
    isFavorite: Boolean = false,
    artworkUrl: String? = null,
    onPlayClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onMoreClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cardShape = AbsoluteSmoothCornerShape(
        cornerRadiusTR = 24.dp, cornerRadiusTL = 24.dp,
        cornerRadiusBR = 24.dp, cornerRadiusBL = 24.dp,
        smoothnessAsPercentTR = 60, smoothnessAsPercentTL = 60,
        smoothnessAsPercentBR = 60, smoothnessAsPercentBL = 60
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        // Section Header
        Text(
            text = "Curated & trending",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Glassmorphic Banner Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .liquidGlass(
                    shape = cardShape,
                    backgroundColor = Color(0xFF381463).copy(alpha = 0.65f),
                    borderAlpha = 0.32f,
                    blurRadius = 20.dp
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF6B21A8).copy(alpha = 0.82f),
                            Color(0xFF4C1D95).copy(alpha = 0.75f),
                            Color(0xFF2E1065).copy(alpha = 0.88f)
                        )
                    ),
                    shape = cardShape
                )
                .clip(cardShape)
        ) {
            // Ethereal ambient bloom behind right image
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(160.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AuraNeonRose.copy(alpha = 0.35f),
                                AuraCosmicOrchid.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Right side artwork
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(160.dp)
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    SmartImage(
                        model = artworkUrl,
                        contentDescription = title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF6B21A8),
                                        Color(0xFF6B21A8).copy(alpha = 0.45f),
                                        Color.Transparent
                                    ),
                                    endX = 160f
                                )
                            )
                    )
                } else {
                    // Fallback artistic illustration
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(AuraCosmicOrchid, AuraNeonRose, Color.Transparent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            // Left side content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 20.dp, top = 20.dp, bottom = 18.dp, end = 140.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        color = AuraSoftLilac.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2
                    )
                }

                // Interactive media controls row with 3D Glowing Neon Glass Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 3D Glowing Circular Play Button
                    NeonGlassPlayButton(
                        isPlaying = false,
                        onClick = onPlayClick,
                        size = 42.dp,
                        iconSize = 22.dp
                    )

                    // Squircle Heart Favorite Button
                    NeonGlassActionTile(
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        isActive = isFavorite,
                        onClick = onFavoriteClick,
                        size = 36.dp,
                        iconSize = 18.dp
                    )

                    // Squircle Download Button
                    NeonGlassActionTile(
                        icon = Icons.Rounded.ArrowDownward,
                        contentDescription = "Download",
                        onClick = onDownloadClick,
                        size = 36.dp,
                        iconSize = 18.dp
                    )

                    // Squircle More Button
                    NeonGlassActionTile(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        onClick = onMoreClick,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                }
            }
        }
    }
}
