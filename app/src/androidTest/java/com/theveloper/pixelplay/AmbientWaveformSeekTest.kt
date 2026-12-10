package com.theveloper.pixelplay

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.presentation.components.player.WaveformSeeker
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AmbientWaveformSeekTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun diagonalDragCommitsReleasePositionWithoutDraggingPlayerSheet() {
        val preview = mutableFloatStateOf(0f)
        val commits = mutableListOf<Float>()
        var sheetDragCount = 0

        compose.setContent {
            Box(
                Modifier.fillMaxWidth().pointerInput(Unit) {
                    detectVerticalDragGestures(onDragStart = { sheetDragCount++ }) { _, _ -> }
                }
            ) {
                WaveformSeeker(
                    progressFraction = preview.floatValue,
                    onSeekChange = { preview.floatValue = it },
                    onSeekCommit = { commits += it },
                    onSeekCancel = {},
                    enabled = true,
                    isPlaying = false,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }
        }

        compose.onNodeWithContentDescription("Playback position").performTouchInput {
            swipe(Offset(width * 0.15f, height * 0.8f), Offset(width * 0.75f, height * 0.2f))
        }

        compose.runOnIdle {
            assertEquals(0, sheetDragCount)
            assertEquals(1, commits.size)
            assertEquals(0.75f, commits.single(), 0.02f)
        }
    }
}
