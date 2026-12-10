package com.theveloper.pixelplay.data.diagnostics

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Diagnostics monitor that detects when the Android main UI thread is stalled or blocked.
 *
 * Runs on a background daemon thread and sends periodic heartbeats to the main looper.
 * If the main thread fails to respond within [timeoutMs] (default 3000ms), it captures
 * timestamp and sanitized thread stack traces without logging any private user data.
 */
class AnrWatchdog(
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    private val checkIntervalMs: Long = DEFAULT_CHECK_INTERVAL_MS,
    private val onAnrDetected: ((durationMs: Long, stackTrace: String) -> Unit)? = null
) : Thread("vybe-anr-watchdog") {

    companion object {
        const val DEFAULT_TIMEOUT_MS = 3000L
        const val DEFAULT_CHECK_INTERVAL_MS = 1500L

        @Volatile
        private var instance: AnrWatchdog? = null

        fun install(
            timeoutMs: Long = DEFAULT_TIMEOUT_MS,
            checkIntervalMs: Long = DEFAULT_CHECK_INTERVAL_MS
        ): AnrWatchdog {
            return instance ?: synchronized(this) {
                instance ?: AnrWatchdog(timeoutMs, checkIntervalMs).also {
                    it.isDaemon = true
                    it.start()
                    instance = it
                }
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isRunning = AtomicBoolean(true)
    private val tick = AtomicLong(0L)
    private val reported = AtomicBoolean(false)

    private val ticker = Runnable {
        tick.incrementAndGet()
        reported.set(false)
    }

    fun stopMonitoring() {
        isRunning.set(false)
        interrupt()
    }

    override fun run() {
        Timber.tag("ANRWatchdog").d("ANR Watchdog started (timeout: %dms, interval: %dms)", timeoutMs, checkIntervalMs)

        while (isRunning.get()) {
            val lastTick = tick.get()
            val postedAt = SystemClock.uptimeMillis()

            mainHandler.post(ticker)

            try {
                sleep(checkIntervalMs)
            } catch (e: InterruptedException) {
                if (!isRunning.get()) break
            }

            // Check if the main thread executed our ticker
            if (tick.get() == lastTick) {
                // Main thread has not processed the runnable yet
                val elapsed = SystemClock.uptimeMillis() - postedAt
                if (elapsed >= timeoutMs && !reported.getAndSet(true)) {
                    val mainThread = Looper.getMainLooper().thread
                    val stackTrace = mainThread.stackTrace
                    val sanitized = sanitizeStackTrace(stackTrace)

                    val timestamp = System.currentTimeMillis()
                    Timber.tag("ANRWatchdog").w(
                        "MAIN THREAD STALL DETECTED: blocked for %d ms at epoch %d.\nStack:\n%s",
                        elapsed,
                        timestamp,
                        sanitized
                    )

                    AdvancedPerformanceDiagnostics.recordEvent(
                        type = AdvancedPerformanceDiagnostics.EventTypes.FRAME_STALL,
                        name = "main_thread_anr_stall",
                        details = mapOf(
                            "stallDurationMs" to elapsed.toString(),
                            "timestamp" to timestamp.toString(),
                            "topFrame" to (stackTrace.firstOrNull()?.toString() ?: "unknown")
                        ),
                        elapsedRealtimeMs = SystemClock.elapsedRealtime()
                    )

                    onAnrDetected?.invoke(elapsed, sanitized)
                }
            }
        }

        Timber.tag("ANRWatchdog").d("ANR Watchdog stopped")
    }

    /**
     * Formats stack traces keeping strictly class, method, and line references.
     * Guaranteed not to include user strings, parameters, or private data.
     */
    private fun sanitizeStackTrace(frames: Array<StackTraceElement>): String {
        if (frames.isEmpty()) return "  [empty stack trace]"
        val sb = StringBuilder()
        for (i in 0 until minOf(frames.size, 25)) {
            val f = frames[i]
            sb.append("  at ")
                .append(f.className)
                .append(".")
                .append(f.methodName)
                .append("(")
                .append(f.fileName ?: "Unknown")
                .append(":")
                .append(f.lineNumber)
                .append(")\n")
        }
        return sb.toString().trimEnd()
    }
}
