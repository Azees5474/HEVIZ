package com.theveloper.pixelplay.presentation.components.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Curated futuristic aesthetic palettes for local offline music tracks.
 */
data class ProceduralPalette(
    val primary: Color,
    val secondary: Color,
    val surface: Color,
    val highlight: Color
)

private val CuratedPalettes = listOf(
    // 0: Cyberpunk Neon
    ProceduralPalette(
        primary = Color(0xFF6C11EC),
        secondary = Color(0xFF00E5FF),
        surface = Color(0xFF0D0B1E),
        highlight = Color(0xFF00FFFF)
    ),
    // 1: Tokyo Sunset
    ProceduralPalette(
        primary = Color(0xFFFF007F),
        secondary = Color(0xFFFF7B00),
        surface = Color(0xFF1A051A),
        highlight = Color(0xFFFFD700)
    ),
    // 2: Emerald Aurora
    ProceduralPalette(
        primary = Color(0xFF00E676),
        secondary = Color(0xFF00B0FF),
        surface = Color(0xFF041A14),
        highlight = Color(0xFF69F0AE)
    ),
    // 3: Tokyo Midnight
    ProceduralPalette(
        primary = Color(0xFF7928CA),
        secondary = Color(0xFFFF0080),
        surface = Color(0xFF0E071A),
        highlight = Color(0xFFB388FF)
    ),
    // 4: Solar Flare
    ProceduralPalette(
        primary = Color(0xFFFF3D00),
        secondary = Color(0xFFFFC400),
        surface = Color(0xFF1C0902),
        highlight = Color(0xFFFFAB00)
    ),
    // 5: Cosmic Twilight
    ProceduralPalette(
        primary = Color(0xFF3D5AFE),
        secondary = Color(0xFFF50057),
        surface = Color(0xFF0A0C1E),
        highlight = Color(0xFF8C9EFF)
    ),
    // 6: Acid Lime & Obsidian
    ProceduralPalette(
        primary = Color(0xFFAEEA00),
        secondary = Color(0xFF00BFA5),
        surface = Color(0xFF0D1405),
        highlight = Color(0xFFCCFF90)
    ),
    // 7: Royal Amethyst
    ProceduralPalette(
        primary = Color(0xFF8E24AA),
        secondary = Color(0xFF3949AB),
        surface = Color(0xFF12081C),
        highlight = Color(0xFFCE93D8)
    ),
    // 8: Neon Coral
    ProceduralPalette(
        primary = Color(0xFFFF5252),
        secondary = Color(0xFFFF4081),
        surface = Color(0xFF1A0A0F),
        highlight = Color(0xFFFF8A80)
    ),
    // 9: Ice Crystal
    ProceduralPalette(
        primary = Color(0xFF00B0FF),
        secondary = Color(0xFF80D8FF),
        surface = Color(0xFF05141D),
        highlight = Color(0xFFE0F7FA)
    ),
    // 10: Golden Hour
    ProceduralPalette(
        primary = Color(0xFFFFAB00),
        secondary = Color(0xFFFF6D00),
        surface = Color(0xFF1C1304),
        highlight = Color(0xFFFFE57F)
    ),
    // 11: Deep Space
    ProceduralPalette(
        primary = Color(0xFF2979FF),
        secondary = Color(0xFF651FFF),
        surface = Color(0xFF080C1E),
        highlight = Color(0xFF82B1FF)
    )
)

/**
 * Returns a deterministic procedural palette derived from the title & artist text.
 */
fun getProceduralPalette(seed: String): ProceduralPalette {
    if (seed.isBlank()) return CuratedPalettes[0]
    val hash = abs(seed.hashCode())
    return CuratedPalettes[hash % CuratedPalettes.size]
}

/**
 * Returns ambient primary & secondary glow colors for any track.
 */
fun getProceduralGlowColors(title: String, artist: String? = null): Pair<Color, Color> {
    val seed = if (artist.isNullOrBlank()) title else "$title - $artist"
    val palette = getProceduralPalette(seed)
    return Pair(palette.primary, palette.secondary)
}

/**
 * Extracts a concise 1-2 letter monogram for procedural artwork badges.
 */
private fun extractMonogram(title: String): String {
    val cleaned = title.trim().filter { it.isLetterOrDigit() || it.isWhitespace() }
    val words = cleaned.split("\\s+".toRegex()).filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        words.size == 1 && words[0].length >= 2 -> words[0].take(2).uppercase()
        words.isNotEmpty() -> words[0].take(1).uppercase()
        else -> "♪"
    }
}

/**
 * Generative procedural artwork cover for tracks without embedded artwork.
 * Produces a futuristic vinyl/glass aesthetic with iridescent gradients,
 * micro-grooves, and luminous typography.
 */
@Composable
fun ProceduralArtCover(
    title: String,
    modifier: Modifier = Modifier,
    artist: String = "",
    shape: Shape = RoundedCornerShape(12.dp),
    showVinylGrooves: Boolean = true
) {
    val seed = remember(title, artist) {
        if (artist.isBlank()) title else "$title - $artist"
    }
    val palette = remember(seed) { getProceduralPalette(seed) }
    val monogram = remember(title) { extractMonogram(title) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.surface),
        contentAlignment = Alignment.Center
    ) {
        // Base mesh gradient background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Diagonal base gradient
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(palette.surface, palette.primary, palette.secondary),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Radiant neon orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.highlight.copy(alpha = 0.55f),
                        palette.secondary.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.72f, h * 0.32f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.72f, h * 0.32f)
            )

            // Deep glow corner
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.60f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.2f, h * 0.85f),
                    radius = w * 0.6f
                ),
                radius = w * 0.6f,
                center = Offset(w * 0.2f, h * 0.85f)
            )

            // Vinyl micro-grooves
            if (showVinylGrooves && w > 30f) {
                val centerOffset = Offset(w * 0.5f, h * 0.5f)
                val maxR = (w * 0.44f).coerceAtLeast(10f)
                val ringCount = 5
                for (i in 1..ringCount) {
                    val r = maxR * (i.toFloat() / (ringCount + 1))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f + (i % 2) * 0.04f),
                        radius = r,
                        center = centerOffset,
                        style = Stroke(width = 1f)
                    )
                }
            }

            // Diagonal gloss / specular sheen across upper edge
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.85f, h * 0.85f)
                )
            )
        }

        // Center Monogram Glass Badge
        Box(
            modifier = Modifier
                .size(if (showVinylGrooves) 44.dp else 36.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = monogram,
                color = Color.White,
                fontSize = if (showVinylGrooves) 16.sp else 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
