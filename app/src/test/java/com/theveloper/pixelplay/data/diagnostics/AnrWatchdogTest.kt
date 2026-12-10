package com.theveloper.pixelplay.data.diagnostics

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AnrWatchdogTest {

    @Test
    fun `sanitizeStackTrace preserves class and method names and strips arguments`() {
        val watchdog = AnrWatchdog(timeoutMs = 1000L, checkIntervalMs = 500L)

        val stackFrames = arrayOf(
            StackTraceElement(
                "com.theveloper.pixelplay.presentation.screens.HomeScreenKt",
                "HomeScreen",
                "HomeScreen.kt",
                208
            ),
            StackTraceElement(
                "com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel",
                "cachedMoodMix",
                "PlayerViewModel.kt",
                3457
            ),
            StackTraceElement(
                "androidx.security.crypto.EncryptedSharedPreferences",
                "create",
                "EncryptedSharedPreferences.java",
                169
            )
        )

        // Invoke private sanitizeStackTrace via reflection
        val method = AnrWatchdog::class.java.getDeclaredMethod("sanitizeStackTrace", Array<StackTraceElement>::class.java)
        method.isAccessible = true
        val sanitized = method.invoke(watchdog, stackFrames) as String

        assertTrue(sanitized.contains("HomeScreenKt.HomeScreen(HomeScreen.kt:208)"), "Must contain class and method")
        assertTrue(sanitized.contains("PlayerViewModel.cachedMoodMix(PlayerViewModel.kt:3457)"), "Must contain ViewModel frame")
        assertTrue(sanitized.contains("EncryptedSharedPreferences.create"), "Must contain Keystore frame")
        assertFalse(sanitized.contains("password") || sanitized.contains("token") || sanitized.contains("key="), "Must never contain secret or private parameters")
    }

    @Test
    fun `sanitizeStackTrace handles empty frames gracefully`() {
        val watchdog = AnrWatchdog(timeoutMs = 1000L, checkIntervalMs = 500L)
        val method = AnrWatchdog::class.java.getDeclaredMethod("sanitizeStackTrace", Array<StackTraceElement>::class.java)
        method.isAccessible = true
        val sanitized = method.invoke(watchdog, emptyArray<StackTraceElement>()) as String

        assertTrue(sanitized.contains("empty stack trace"))
    }
}
