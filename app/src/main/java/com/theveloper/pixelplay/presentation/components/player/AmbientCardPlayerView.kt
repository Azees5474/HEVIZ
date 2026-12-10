package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.theveloper.pixelplay.data.preferences.PlayerCustomAction
import com.theveloper.pixelplay.presentation.components.player.CustomizePlayerButtonBottomSheet

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.components.OptimizedAlbumArt
import com.theveloper.pixelplay.presentation.components.SafeOriginalAlbumArtSize
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.utils.formatDuration
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Ambient Card Player View matching the reference design with high-performance 120 FPS animations:
 * - Dynamic color theme adapting smoothly to the song cover art.
 * - Hardware-accelerated card sliding gesture: swipe left for previous song, swipe right for next song.
 * - Zero-recomposition drag loop via graphicsLayer lambdas.
 * - Isolated playback progress section to prevent recomposition spikes during playback ticks.
 * - Soundwave progress bar with seeking and lyrics button.
 * - Vibrant circular Play/Pause button with the album's signature accent color.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AmbientCardPlayerView(
    currentSong: Song?,
    currentPlaybackQueue: ImmutableList<Song>,
    currentMediaItemIndex: Int,
    isPlayingProvider: () -> Boolean,
    currentPositionProvider: () -> Long,
    totalDurationValue: Long,
    isFavoriteProvider: () -> Boolean,
    repeatModeProvider: () -> Int,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onCollapse: () -> Unit,
    onShowQueueClicked: () -> Unit,
    onToggleLyrics: () -> Unit,
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    onAddToPlaylist: () -> Unit = {},
    isShuffleEnabledProvider: () -> Boolean = { false },
    onShuffleToggle: () -> Unit = {},
    onSleepTimerToggle: () -> Unit = {},
    onMoreOptionsClicked: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    var showCustomizeButtonSheet by remember { mutableStateOf(false) }

    // Observe album art color scheme from ViewModel
    val colorSchemePair by playerViewModel.currentAlbumArtColorSchemePair.collectAsStateWithLifecycle()
    val darkScheme = colorSchemePair?.dark

    // Compute dynamic adaptive colors derived from the album cover art
    val topThemeColor = remember(darkScheme) {
        darkScheme?.let {
            Color(
                red = ((it.primary.red * 0.7f) + (it.surfaceVariant.red * 0.3f)).coerceIn(0.4f, 0.95f),
                green = ((it.primary.green * 0.7f) + (it.surfaceVariant.green * 0.3f)).coerceIn(0.35f, 0.90f),
                blue = ((it.primary.blue * 0.7f) + (it.surfaceVariant.blue * 0.3f)).coerceIn(0.25f, 0.85f),
                alpha = 1f
            )
        } ?: Color(0xFFC88D58) // Default warm amber
    }

    val midThemeColor = remember(darkScheme) {
        darkScheme?.let {
            Color(
                red = (it.secondary.red * 0.65f + it.tertiary.red * 0.35f).coerceIn(0.25f, 0.75f),
                green = (it.secondary.green * 0.65f + it.tertiary.green * 0.35f).coerceIn(0.18f, 0.65f),
                blue = (it.secondary.blue * 0.65f + it.tertiary.blue * 0.35f).coerceIn(0.12f, 0.55f),
                alpha = 1f
            )
        } ?: Color(0xFF8B4722)
    }

    val bottomThemeColor = remember(darkScheme) {
        darkScheme?.let {
            Color(
                red = (it.surfaceContainerLowest.red * 0.4f + it.tertiary.red * 0.6f * 0.5f).coerceIn(0.08f, 0.28f),
                green = (it.surfaceContainerLowest.green * 0.4f + it.tertiary.green * 0.6f * 0.2f).coerceIn(0.04f, 0.16f),
                blue = (it.surfaceContainerLowest.blue * 0.4f + it.tertiary.blue * 0.6f * 0.2f).coerceIn(0.03f, 0.14f),
                alpha = 1f
            )
        } ?: Color(0xFF38100C)
    }

    // Prominent vibrant play button color
    val vibrantPlayAccent = remember(darkScheme) {
        darkScheme?.let {
            val isWarmRed = it.error.red > 0.65f
            if (isWarmRed) it.error
            else if (it.tertiary.red > 0.5f && it.tertiary.red > it.tertiary.blue) it.tertiary
            else Color(0xFFFF3B30) // Vibrant red accent matching reference
        } ?: Color(0xFFFF3B30)
    }

    // Butter-smooth color transition animations when changing songs
    val animatedTopColor by animateColorAsState(targetValue = topThemeColor, animationSpec = tween(400, easing = FastOutSlowInEasing), label = "topColor")
    val animatedMidColor by animateColorAsState(targetValue = midThemeColor, animationSpec = tween(400, easing = FastOutSlowInEasing), label = "midColor")
    val animatedBottomColor by animateColorAsState(targetValue = bottomThemeColor, animationSpec = tween(400, easing = FastOutSlowInEasing), label = "bottomColor")
    val animatedPlayAccent by animateColorAsState(targetValue = vibrantPlayAccent, animationSpec = tween(400, easing = FastOutSlowInEasing), label = "playAccent")

    // Card moving animation physics
    val dragOffsetX = remember { Animatable(0f) }
    var dragDirection by remember { mutableIntStateOf(0) } // -1 = swipe left, 1 = swipe right, 0 = idle

    // Nearby songs for card deck peek effect
    val nextSong = remember(currentMediaItemIndex, currentPlaybackQueue) {
        if (currentMediaItemIndex in currentPlaybackQueue.indices && currentMediaItemIndex + 1 in currentPlaybackQueue.indices) {
            currentPlaybackQueue[currentMediaItemIndex + 1]
        } else null
    }
    val previousSong = remember(currentMediaItemIndex, currentPlaybackQueue) {
        if (currentMediaItemIndex in currentPlaybackQueue.indices && currentMediaItemIndex - 1 in currentPlaybackQueue.indices) {
            currentPlaybackQueue[currentMediaItemIndex - 1]
        } else null
    }

    val backgroundBrush = remember(animatedTopColor, animatedMidColor, animatedBottomColor) {
        Brush.verticalGradient(
            colors = listOf(
                animatedTopColor,
                animatedMidColor,
                animatedBottomColor
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Top Navigation Bar ───────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_arrow_back_24),
                        contentDescription = "Collapse Player",
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "Now Playing",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White.copy(alpha = 0.95f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShowQueueClicked,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_queue_music_24),
                            contentDescription = "Queue",
                            tint = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoreOptionsClicked,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_more_vert_24),
                            contentDescription = "More Options",
                            tint = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Album Art Card with Card Moving Swiping Animation ────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val swipeThresholdPx = with(density) { 80.dp.toPx() }

                // Underlying peek card (card deck illusion)
                val peekSong = if (dragDirection <= 0) previousSong else nextSong
                if (peekSong != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                val offset = dragOffsetX.value
                                val progress = (abs(offset) / (swipeThresholdPx * 2f)).coerceIn(0f, 1f)
                                val s = 0.88f + (0.12f * progress)
                                scaleX = s
                                scaleY = s
                                alpha = (0.28f + (0.65f * progress)).coerceIn(0f, 1f)
                                translationX = if (dragDirection <= 0) (35.dp.toPx() * (1f - progress)) else (-35.dp.toPx() * (1f - progress))
                            }
                            .shadow(16.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                    ) {
                        OptimizedAlbumArt(
                            uri = peekSong.albumArtUriString,
                            title = peekSong.title,
                            modifier = Modifier.fillMaxSize(),
                            targetSize = SafeOriginalAlbumArtSize,
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // Main Interactive Swipable Card - transforms pure in graphicsLayer (no recomposition lag)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val offset = dragOffsetX.value
                            translationX = offset
                            rotationZ = (offset / 180f).coerceIn(-12f, 12f)
                            val pull = (abs(offset) / 1200f).coerceIn(0f, 0.12f)
                            scaleX = 1f - pull
                            scaleY = 1f - pull
                            shadowElevation = 24.dp.toPx()
                        }
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(28.dp),
                            spotColor = Color.Black.copy(alpha = 0.5f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragDirection = 0
                                },
                                onDragEnd = {
                                    val offset = dragOffsetX.value
                                    coroutineScope.launch {
                                        if (offset < -swipeThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOffsetX.animateTo(-swipeThresholdPx * 3.5f, tween(180, easing = FastOutSlowInEasing))
                                            onPrevious()
                                            dragOffsetX.snapTo(swipeThresholdPx * 2.0f)
                                            dragDirection = 0
                                            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                                        } else if (offset > swipeThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOffsetX.animateTo(swipeThresholdPx * 3.5f, tween(180, easing = FastOutSlowInEasing))
                                            onNext()
                                            dragOffsetX.snapTo(-swipeThresholdPx * 2.0f)
                                            dragDirection = 0
                                            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                                        } else {
                                            dragDirection = 0
                                            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    dragDirection = 0
                                    coroutineScope.launch {
                                        dragOffsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    if (dragAmount < 0) dragDirection = -1 else if (dragAmount > 0) dragDirection = 1
                                    coroutineScope.launch {
                                        dragOffsetX.snapTo(dragOffsetX.value + dragAmount)
                                    }
                                }
                            )
                        }
                ) {
                    if (currentSong != null) {
                        OptimizedAlbumArt(
                            uri = currentSong.albumArtUriString,
                            title = currentSong.title,
                            modifier = Modifier.fillMaxSize(),
                            targetSize = SafeOriginalAlbumArtSize,
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.DarkGray.copy(alpha = 0.5f))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ── Song Metadata (Title, Artist, Surround Badge, Heart Like) ─────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = currentSong?.title ?: "Unknown Track",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong?.displayArtist ?: "Unknown Artist",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp
                        ),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Audio Badge (Surround / Spatial Audio / Dolby icon)
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.rounded_surround_sound_24),
                                contentDescription = "Audio Quality",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Add to Playlist Button
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddToPlaylist()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_playlist_add_24),
                            contentDescription = "Add to playlist",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Heart / Favorite Button
                    val isFavorite = isFavoriteProvider()
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFavoriteToggle()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isFavorite) R.drawable.rounded_favorite_24 else R.drawable.round_favorite_border_24
                            ),
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFF3B30) else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Audio Waveform Progress Seeker (Isolated for Butter-Smooth Performance) ──
            PlaybackProgressSection(
                songId = currentSong?.id,
                currentPositionProvider = currentPositionProvider,
                totalDurationValue = totalDurationValue,
                isPlayingProvider = isPlayingProvider,
                onSeek = onSeek,
                onToggleLyrics = onToggleLyrics,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // ── 5-Button Controls Row ─────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Repeat Mode Button
                val repeatMode = repeatModeProvider()
                val isRepeatActive = repeatMode != Player.REPEAT_MODE_OFF
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRepeatToggle()
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> R.drawable.rounded_repeat_one_on_24
                                Player.REPEAT_MODE_ALL -> R.drawable.rounded_repeat_on_24
                                else -> R.drawable.rounded_repeat_24
                            }
                        ),
                        contentDescription = "Repeat",
                        tint = if (isRepeatActive) animatedPlayAccent else Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Previous Track Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPrevious()
                    },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_skip_previous_24),
                        contentDescription = "Previous Song",
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Center Vibrant Circular Play/Pause Button
                val isPlaying = isPlayingProvider()
                Surface(
                    shape = CircleShape,
                    color = animatedPlayAccent,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayPause()
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying) R.drawable.rounded_pause_24 else R.drawable.rounded_play_arrow_24
                            ),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Next Track Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNext()
                    },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_skip_next_24),
                        contentDescription = "Next Song",
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Customizable Action Button (defaults to Add to Playlist, long-press to customize)
                val customAction by playerViewModel.playerCustomAction.collectAsStateWithLifecycle()
                val isShuffle = isShuffleEnabledProvider()
                val isFavorite = isFavoriteProvider()

                val customIconRes = when (customAction) {
                    PlayerCustomAction.ADD_TO_PLAYLIST -> R.drawable.rounded_playlist_add_24
                    PlayerCustomAction.QUEUE -> R.drawable.rounded_queue_music_24
                    PlayerCustomAction.SHUFFLE -> R.drawable.rounded_shuffle_24
                    PlayerCustomAction.REPEAT -> when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.drawable.rounded_repeat_one_on_24
                        Player.REPEAT_MODE_ALL -> R.drawable.rounded_repeat_on_24
                        else -> R.drawable.rounded_repeat_24
                    }
                    PlayerCustomAction.FAVORITE -> if (isFavorite) R.drawable.rounded_favorite_24 else R.drawable.round_favorite_border_24
                    PlayerCustomAction.SLEEP_TIMER -> R.drawable.rounded_timer_24
                    PlayerCustomAction.MORE_OPTIONS -> R.drawable.rounded_more_vert_24
                }

                val customIconTint = when (customAction) {
                    PlayerCustomAction.SHUFFLE -> if (isShuffle) animatedPlayAccent else Color.White.copy(alpha = 0.75f)
                    PlayerCustomAction.REPEAT -> if (isRepeatActive) animatedPlayAccent else Color.White.copy(alpha = 0.75f)
                    PlayerCustomAction.FAVORITE -> if (isFavorite) Color(0xFFFF3B30) else Color.White.copy(alpha = 0.75f)
                    PlayerCustomAction.ADD_TO_PLAYLIST -> Color.White.copy(alpha = 0.95f)
                    else -> Color.White.copy(alpha = 0.75f)
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (customAction) {
                                    PlayerCustomAction.ADD_TO_PLAYLIST -> onAddToPlaylist()
                                    PlayerCustomAction.QUEUE -> onShowQueueClicked()
                                    PlayerCustomAction.SHUFFLE -> onShuffleToggle()
                                    PlayerCustomAction.REPEAT -> onRepeatToggle()
                                    PlayerCustomAction.FAVORITE -> onFavoriteToggle()
                                    PlayerCustomAction.SLEEP_TIMER -> onSleepTimerToggle()
                                    PlayerCustomAction.MORE_OPTIONS -> onMoreOptionsClicked()
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showCustomizeButtonSheet = true
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(customIconRes),
                        contentDescription = "${customAction.displayName} (Long press to customize)",
                        tint = customIconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    if (showCustomizeButtonSheet) {
        val currentAction by playerViewModel.playerCustomAction.collectAsStateWithLifecycle()
        CustomizePlayerButtonBottomSheet(
            currentAction = currentAction,
            onActionSelected = { playerViewModel.setPlayerCustomAction(it) },
            onDismiss = { showCustomizeButtonSheet = false }
        )
    }
}

/**
 * Isolated progress composable so 200ms playback updates do not recompose the entire player screen.
 */
@Composable
private fun PlaybackProgressSection(
    songId: String?,
    currentPositionProvider: () -> Long,
    totalDurationValue: Long,
    isPlayingProvider: () -> Boolean,
    onSeek: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val curPos = currentPositionProvider()
    val totalDur = totalDurationValue.coerceAtLeast(1L)
    val currentProgressFraction = (curPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f)

    var isSeeking by remember(songId) { mutableStateOf(false) }
    var userSeekFraction by remember(songId) { mutableFloatStateOf(0f) }
    var targetSeekFraction by remember(songId) { mutableFloatStateOf(-1f) }
    var lastSeekFinishedTime by remember(songId) { mutableLongStateOf(0L) }

    LaunchedEffect(songId, currentProgressFraction, isSeeking, targetSeekFraction) {
        if (!isSeeking && targetSeekFraction >= 0f) {
            val elapsed = System.currentTimeMillis() - lastSeekFinishedTime
            if (elapsed > 3000L || abs(currentProgressFraction - targetSeekFraction) < 0.04f) {
                targetSeekFraction = -1f
            } else {
                kotlinx.coroutines.delay(3000L - elapsed)
                targetSeekFraction = -1f
            }
        }
    }

    val activeFraction = when {
        isSeeking -> userSeekFraction
        targetSeekFraction >= 0f -> targetSeekFraction
        else -> currentProgressFraction
    }
    val displayPosMs = when {
        isSeeking -> (userSeekFraction * totalDur).toLong()
        targetSeekFraction >= 0f -> (targetSeekFraction * totalDur).toLong()
        else -> curPos
    }

    Column(modifier = modifier) {
        WaveformSeeker(
            progressFraction = activeFraction,
            onSeekChange = { frac ->
                isSeeking = true
                userSeekFraction = frac
            },
            onSeekCancel = { isSeeking = false },
            enabled = totalDurationValue > 0L,
            onSeekCommit = { frac ->
                targetSeekFraction = frac
                lastSeekFinishedTime = System.currentTimeMillis()
                isSeeking = false
                val targetMs = (frac * totalDur).toLong()
                onSeek(targetMs)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            isPlaying = isPlayingProvider(),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )

        // Timestamps and Lyrics Pill below seeker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(displayPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.65f)
            )

            // Centered Lyrics Pill Button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.35f),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLyrics)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "lyrics",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }

            Text(
                text = formatDuration(totalDur),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

private fun waveformHeightScale(index: Int): Float {
    val angle = index * 0.45f
    val base = sin(angle) * 0.35f + sin(angle * 2.3f) * 0.25f + sin(angle * 0.7f) * 0.2f
    return 0.25f + abs(base) * 0.75f
}

/**
 * Custom audio waveform seeker with smooth canvas drawing and zero allocation on frame.
 */
@Composable
internal fun WaveformSeeker(
    progressFraction: Float,
    onSeekChange: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onSeekCancel: () -> Unit,
    enabled: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val thumbRadiusPx = remember(density) { with(density) { 6.dp.toPx() } }
    val thumbGlowExtraPx = remember(density) { with(density) { 4.dp.toPx() } }
    val barWidthPx = remember(density) { with(density) { 2.5.dp.toPx() } }
    val barGapPx = remember(density) { with(density) { 2.2.dp.toPx() } }
    val minBarHeightPx = remember(density) { with(density) { 4.dp.toPx() } }
    val trackStrokeWidthPx = remember(density) { with(density) { 3.dp.toPx() } }

    val latestOnSeekChange by rememberUpdatedState(onSeekChange)
    val latestOnSeekCommit by rememberUpdatedState(onSeekCommit)
    val latestOnSeekCancel by rememberUpdatedState(onSeekCancel)

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Playback position"
                progressBarRangeInfo = ProgressBarRangeInfo(progressFraction, 0f..1f)
                if (enabled) {
                    setProgress { fraction ->
                        latestOnSeekCommit(fraction.coerceIn(0f, 1f))
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput

                fun fractionAt(x: Float) = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)

                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var committed = false
                    try {
                        latestOnSeekChange(fractionAt(down.position.x))
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            change.consume()
                            val fraction = fractionAt(change.position.x)
                            if (!change.pressed) {
                                latestOnSeekCommit(fraction)
                                committed = true
                                break
                            }
                            if (change.position.x != change.previousPosition.x) {
                                latestOnSeekChange(fraction)
                            }
                        }
                    } finally {
                        if (!committed) latestOnSeekCancel()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas

            val clampedProgress = progressFraction.coerceIn(0f, 1f)
            val minThumbX = thumbRadiusPx.coerceAtMost(size.width / 2f)
            val maxThumbX = (size.width - thumbRadiusPx).coerceAtLeast(minThumbX)
            val thumbXPx = (clampedProgress * size.width).coerceIn(minThumbX, maxThumbX)

            // Draw unplayed background horizontal track line to the right of the thumb
            val unplayedStartX = (thumbXPx + thumbRadiusPx).coerceAtMost(size.width)
            if (unplayedStartX < size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(x = unplayedStartX, y = size.height / 2f),
                    end = Offset(x = size.width, y = size.height / 2f),
                    strokeWidth = trackStrokeWidthPx,
                    cap = StrokeCap.Round
                )
            }

            // Draw audio soundwave bars across the full played width up to the thumb
            val nominalStepPx = barWidthPx + barGapPx
            val totalBars = ((size.width + barGapPx) / nominalStepPx).toInt().coerceAtLeast(1)
            val barStepPx = if (totalBars > 1) (size.width - barWidthPx) / (totalBars - 1) else 0f
            val playedEndX = (thumbXPx - thumbRadiusPx).coerceAtLeast(0f)

            for (barIndex in 0 until totalBars) {
                val barX = barIndex * barStepPx
                if (barX + barWidthPx > playedEndX) break

                val heightScale = waveformHeightScale(barIndex)
                val barHeight = (size.height * 0.85f * heightScale).coerceAtLeast(minBarHeightPx)
                val barTop = (size.height - barHeight) / 2f

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = Offset(barX, barTop),
                    size = Size(barWidthPx, barHeight),
                    cornerRadius = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)
                )
            }

            // Draw glowing halo around thumb
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = thumbRadiusPx + thumbGlowExtraPx,
                center = Offset(thumbXPx, size.height / 2f)
            )

            // Draw solid circular thumb knob
            drawCircle(
                color = Color.White,
                radius = thumbRadiusPx,
                center = Offset(thumbXPx, size.height / 2f)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 120)
@Composable
private fun AmbientWaveformSliderPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF7B5C43), Color(0xFF5D4230))
                )
            )
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        PlaybackProgressSection(
            songId = "preview",
            currentPositionProvider = { 183_000L },
            totalDurationValue = 199_000L,
            isPlayingProvider = { false },
            onSeek = {},
            onToggleLyrics = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
