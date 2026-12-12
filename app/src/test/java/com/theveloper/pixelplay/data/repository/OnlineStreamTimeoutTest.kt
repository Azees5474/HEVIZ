package com.theveloper.pixelplay.data.repository

import com.theveloper.pixelplay.data.database.OnlineSongCacheDao
import com.theveloper.pixelplay.data.network.saavn.JioSaavnEngine
import com.theveloper.pixelplay.data.network.ytmusic.YouTubeMusicEngine
import com.theveloper.pixelplay.data.preferences.UserPreferencesRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.system.measureTimeMillis

class OnlineStreamTimeoutTest {

    private lateinit var mockYouTubeEngine: YouTubeMusicEngine
    private lateinit var mockSaavnEngine: JioSaavnEngine
    private lateinit var mockDao: OnlineSongCacheDao
    private lateinit var mockUserPrefs: UserPreferencesRepository
    private lateinit var repository: OnlineMusicRepository

    @BeforeEach
    fun setUp() {
        mockYouTubeEngine = mockk(relaxed = true)
        mockSaavnEngine = mockk(relaxed = true)
        mockDao = mockk(relaxed = true)
        mockUserPrefs = mockk(relaxed = true)

        repository = OnlineMusicRepository(
            youTubeEngine = mockYouTubeEngine,
            saavnEngine = mockSaavnEngine,
            onlineSongCacheDao = mockDao,
            userPreferencesRepository = mockUserPrefs,
            songLanguageCache = mockk(relaxed = true),
        )
    }

    @Test
    fun `resolvePlaybackUrlSync returns url when Saavn succeeds promptly`() {
        coEvery { mockSaavnEngine.resolveStreamById("saavn_123") } returns "https://example.com/stream.mp4"

        val result = repository.resolvePlaybackUrlSync(
            videoId = "saavn_123",
            isSaavn = true
        )

        assertEquals("https://example.com/stream.mp4", result)
    }

    @Test
    fun `resolvePlaybackUrlSync returns null when Saavn resolution hangs past timeout`() {
        // Simulate a hanging network request that never returns or exceeds timeout
        coEvery { mockSaavnEngine.resolveStreamById("saavn_hang") } coAnswers {
            delay(15_000L)
            "https://example.com/late.mp4"
        }

        val elapsed = measureTimeMillis {
            val result = repository.resolvePlaybackUrlSync(
                videoId = "saavn_hang",
                isSaavn = true
            )
            assertNull(result, "Hanging Saavn resolution must return null on timeout instead of blocking forever")
        }

        // Must complete within bounded timeout (~10s + small delta), not hang indefinitely
        assert(elapsed < 12_500L) { "Resolution took too long: ${elapsed}ms" }
    }

    @Test
    fun `resolvePlaybackUrlSync delegates to YouTube sync resolver for non-Saavn tracks`() {
        every { mockYouTubeEngine.resolveStreamUrlSync("yt_abc") } returns "https://googlevideo.com/videoplayback"

        val result = repository.resolvePlaybackUrlSync(
            videoId = "yt_abc",
            isSaavn = false
        )

        assertEquals("https://googlevideo.com/videoplayback", result)
    }
}
