package com.theveloper.pixelplay.data.network.ytmusic

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class YouTubeAuthPreferencesTest {

    private lateinit var mockContext: Context
    private lateinit var mockAppContext: Context
    private lateinit var mockPrefs: SharedPreferences

    @BeforeEach
    fun setUp() {
        YouTubeAuthPreferences.clearCacheForTesting()
        mockContext = mockk(relaxed = true)
        mockAppContext = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)

        every { mockContext.applicationContext } returns mockAppContext
        // In unit test environment, EncryptedSharedPreferences.create falls back to getSharedPreferences
        every { mockAppContext.getSharedPreferences(any(), any()) } returns mockPrefs
    }

    @AfterEach
    fun tearDown() {
        YouTubeAuthPreferences.clearCacheForTesting()
    }

    @Test
    fun `get returns same cached instance across repeated calls`() {
        val first = YouTubeAuthPreferences.get(mockContext)
        val second = YouTubeAuthPreferences.get(mockContext)

        assertSame(first, second, "Subsequent calls to get() must return the same cached instance")
    }

    @Test
    fun `create delegates to cached instance avoiding duplicate keystore work`() {
        val first = YouTubeAuthPreferences.create(mockContext)
        val second = YouTubeAuthPreferences.create(mockContext)

        assertSame(first, second, "create() must delegate to cached instance to prevent Keystore lock contention")
    }

    @Test
    fun `concurrent access from multiple threads returns identical instance without deadlock`() {
        val threadCount = 10
        val executor = Executors.newFixedThreadPool(threadCount)
        val latch = CountDownLatch(threadCount)
        val instances = java.util.concurrent.ConcurrentHashMap.newKeySet<SharedPreferences>()

        for (i in 0 until threadCount) {
            executor.submit {
                try {
                    val prefs = YouTubeAuthPreferences.get(mockContext)
                    instances.add(prefs)
                } finally {
                    latch.countDown()
                }
            }
        }

        val completed = latch.await(5, TimeUnit.SECONDS)
        executor.shutdown()

        assertEquals(true, completed, "All concurrent threads should complete without deadlock")
        assertEquals(1, instances.size, "Exactly one singleton instance must be shared across all threads")
    }
}
