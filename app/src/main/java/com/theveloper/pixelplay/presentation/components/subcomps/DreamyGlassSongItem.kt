package com.theveloper.pixelplay.presentation.components.subcomps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.components.glass.liquidGlass
import com.theveloper.pixelplay.presentation.components.glass.liquidGlassPress
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassPlayButton
import com.theveloper.pixelplay.ui.theme.AuraSoftLilac
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

/**
 * Butter-smooth frosted glass song list item matching the reference aesthetic.
 */
@Composable
fun DreamyGlassSongItem(
    song: Song,
    isPlaying: Boolean = false,
    subtitleOverride: String? = null,
    onClick: () -> Unit = {},
    onPlayClick: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    val cardShape = androidx.compose.runtime.remember {
        AbsoluteSmoothCornerShape(
            cornerRadiusTR = 18.dp, cornerRadiusTL = 18.dp,
            cornerRadiusBR = 18.dp, cornerRadiusBL = 18.dp,
            smoothnessAsPercentTR = 60, smoothnessAsPercentTL = 60,
            smoothnessAsPercentBR = 60, smoothnessAsPercentBL = 60
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassPress { onClick() }
            .liquidGlass(
                shape = cardShape,
                backgroundColor = Color.White.copy(alpha = 0.07f),
                borderAlpha = 0.18f,
                blurRadius = 14.dp
            )
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isPlaying) 0.16f else 0.08f),
                        Color.White.copy(alpha = 0.03f)
                    )
                ),
                shape = cardShape
            )
            .clip(cardShape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Album Art & Title Column
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Square thumbnail with smooth corners
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2E1A47)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!song.albumArtUriString.isNullOrBlank()) {
                        SmartImage(
                            model = song.albumArtUriString,
                            contentDescription = song.title,
                                                        modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text(
                            text = song.title.firstOrNull()?.uppercase() ?: "♪",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitleOverride ?: "By ${song.artist.ifBlank { "Unknown Artist" }}",
                        color = AuraSoftLilac.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right: 3D Glowing Neon Glass Play Button
            NeonGlassPlayButton(
                isPlaying = isPlaying,
                onClick = onPlayClick,
                size = 36.dp,
                iconSize = 18.dp
            )
        }
    }
}
