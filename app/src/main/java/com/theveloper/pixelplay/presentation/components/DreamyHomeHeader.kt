package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theveloper.pixelplay.presentation.components.glass.liquidGlassPress
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassActionTile
import com.theveloper.pixelplay.presentation.components.glass.NeonGlassPillButton
import com.theveloper.pixelplay.ui.theme.AuraCardBorder
import com.theveloper.pixelplay.ui.theme.AuraCosmicOrchid
import com.theveloper.pixelplay.ui.theme.AuraNeonRose
import com.theveloper.pixelplay.ui.theme.AuraPillActiveEnd
import com.theveloper.pixelplay.ui.theme.AuraPillActiveStart
import com.theveloper.pixelplay.ui.theme.AuraSoftLilac

/**
 * Dreamy Aura Top Bar with user avatar, greeting, search, notification actions,
 * and butter-smooth filter pills.
 */
@Composable
fun DreamyHomeHeader(
    userName: String = "Adrian Alex",
    avatarUrl: String? = null,
    selectedFilter: String = "All",
    filterOptions: List<String> = listOf("All", "New Release", "Trending", "Most played"),
    onFilterSelected: (String) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        // Top Profile & Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Avatar + Greeting
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .liquidGlassPress { onAvatarClick() }
            ) {
                // Avatar with glowing gradient ring
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(AuraCosmicOrchid, AuraNeonRose)
                            ),
                            shape = CircleShape
                        )
                        .background(Color(0xFF281347)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        SmartImage(
                            model = avatarUrl,
                            contentDescription = userName,
                                                        modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        // Fallback avatar icon
                        Text(
                            text = userName.firstOrNull()?.uppercase() ?: "A",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Hello ",
                            color = AuraSoftLilac.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "👋",
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = userName,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Right: 3D Squircle frosted glass action buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search button
                NeonGlassActionTile(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search",
                    onClick = onSearchClick
                )

                // Notification Bell button with glowing purple notification dot
                NeonGlassActionTile(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = "Notifications",
                    hasBadge = true,
                    onClick = onNotificationClick
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Horizontal scrolling Filter Pills
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            filterOptions.forEach { filterName ->
                val isSelected = filterName.equals(selectedFilter, ignoreCase = true)
                NeonGlassPillButton(
                    label = filterName,
                    isSelected = isSelected,
                    onClick = { onFilterSelected(filterName) }
                )
            }
        }
    }
}

/**
 * Butter-smooth circular action button with frosted glass sheen.
 */
@Composable
fun FrostedGlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .liquidGlassPress { onClick() }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Butter-smooth animated filter pill with spring transitions.
 */
@Composable
private fun DreamyFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PillScale"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.82f),
        label = "PillTextColor"
    )

    val pillShape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassPress { onClick() }
            .clip(pillShape)
            .then(
                if (isSelected) {
                    Modifier
                        .shadow(elevation = 10.dp, shape = pillShape, spotColor = AuraCosmicOrchid)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(AuraPillActiveStart, AuraPillActiveEnd)
                            )
                        )
                } else {
                    Modifier
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            ),
                            shape = pillShape
                        )
                }
            )
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
