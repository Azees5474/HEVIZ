package com.theveloper.pixelplay.baselineprofile

import android.content.Intent
import android.view.KeyEvent
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Captures 120 Hz FrameTimingMetric (p50/p90/p95/p99 CPU frame duration and frameOverrunMs
 * missed-deadline metrics via Perfetto) across Home, Library, Search results, and Now Playing
 * open/close gestures — both idle and during active audio playback.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class ScrollAndSheet120HzBenchmarks {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun homeScrollingIdle() = measureScenario(
        requireSongLoaded = false,
        playing = false,
        prepareScreen = { openHomeTab() }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun homeScrollingPlaying() = measureScenario(
        requireSongLoaded = true,
        playing = true,
        prepareScreen = { openHomeTab() }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun libraryScrollingIdle() = measureScenario(
        requireSongLoaded = false,
        playing = false,
        prepareScreen = {
            openLibraryTab()
            waitForLibraryContent()
        }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun libraryScrollingPlaying() = measureScenario(
        requireSongLoaded = true,
        playing = true,
        prepareScreen = {
            openLibraryTab()
            waitForLibraryContent()
        }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun searchResultsIdle() = measureScenario(
        requireSongLoaded = false,
        playing = false,
        prepareScreen = { openSearchAndQuery("a") }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun searchResultsPlaying() = measureScenario(
        requireSongLoaded = true,
        playing = true,
        prepareScreen = { openSearchAndQuery("a") }
    ) {
        scrollVerticalList(repetitions = 3)
    }

    @Test
    fun nowPlayingOpenCloseIdle() = measureScenario(
        requireSongLoaded = true,
        playing = false,
        prepareScreen = { openHomeTab() }
    ) {
        openAndCloseNowPlaying()
    }

    @Test
    fun nowPlayingOpenClosePlaying() = measureScenario(
        requireSongLoaded = true,
        playing = true,
        prepareScreen = { openHomeTab() }
    ) {
        openAndCloseNowPlaying()
    }

    private fun measureScenario(
        requireSongLoaded: Boolean,
        playing: Boolean,
        prepareScreen: MacrobenchmarkScope.() -> Unit,
        measureBlock: MacrobenchmarkScope.() -> Unit
    ) {
        val packageName = benchmarkTargetPackageName()

        benchmarkRule.measureRepeated(
            packageName = packageName,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(
                baselineProfileMode = BaselineProfileMode.UseIfAvailable
            ),
            iterations = 5,
            startupMode = StartupMode.WARM,
            setupBlock = {
                val shouldRebuildLibrary = !libraryRebuiltForRun
                setupBenchmarkPermissions(packageName)
                pressHome()
                killProcess()
                startActivityAndWait { intent ->
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                    intent.putExtra(BENCHMARK_EXTRA, true)
                    intent.putExtra(BENCHMARK_REBUILD_DATABASE_EXTRA, shouldRebuildLibrary)
                }
                waitForTargetPackageVisible(packageName)
                waitForAppForeground("120Hz benchmark setup", packageName)
                device.waitForIdle(IDLE_WAIT_MS)
                dismissBlockingDialogs()
                if (shouldRebuildLibrary) {
                    Thread.sleep(BENCHMARK_REBUILD_WAIT_MS)
                    dismissBlockingDialogs()
                    libraryRebuiltForRun = true
                }
                if (requireSongLoaded) {
                    ensureSongLoadedAndPlaybackState(shouldPlay = playing)
                } else {
                    ensurePlaybackStoppedIfActive()
                }
                prepareScreen()
                device.waitForIdle(IDLE_WAIT_MS)
            },
            measureBlock = measureBlock
        )
    }

    private fun MacrobenchmarkScope.ensureSongLoadedAndPlaybackState(shouldPlay: Boolean) {
        if (!isCollapsedSheetVisible() && !isExpandedSheetVisible()) {
            openLibraryTab()
            waitForLibraryContent()
            tap(device.displayWidth / 2, (device.displayHeight * 0.32f).toInt())
            waitForAnySheetState()
        }

        if (isExpandedSheetVisible()) {
            collapseExpandedPlayer()
            waitForSheetState(SHEET_COLLAPSED_PATTERN, "collapse sheet during setup")
        }

        if (shouldPlay) {
            if (!isAudioPlaying()) {
                findByTextOrDescription(PLAY_ICON_PATTERN, TINY_WAIT_MS)?.let { click(it) }
                Thread.sleep(600L)
            }
        } else {
            if (isAudioPlaying()) {
                findByTextOrDescription(PAUSE_ICON_PATTERN, TINY_WAIT_MS)?.let { click(it) }
                Thread.sleep(400L)
            }
        }
    }

    private fun MacrobenchmarkScope.ensurePlaybackStoppedIfActive() {
        if (isExpandedSheetVisible()) {
            collapseExpandedPlayer()
            waitForSheetState(SHEET_COLLAPSED_PATTERN, "collapse sheet for idle setup")
        }
        if (isAudioPlaying()) {
            findByTextOrDescription(PAUSE_ICON_PATTERN, TINY_WAIT_MS)?.let { click(it) }
            Thread.sleep(400L)
        }
    }

    private fun MacrobenchmarkScope.isAudioPlaying(): Boolean {
        val audioDump = executeBenchmarkShellCommand("dumpsys media_session | grep -i -E 'state=PlaybackState'")
        return audioDump.contains("state=3") || hasTextOrDescription(PAUSE_ICON_PATTERN)
    }

    private fun MacrobenchmarkScope.openSearchAndQuery(query: String) {
        openSearchTab()
        Thread.sleep(500L)
        tap(device.displayWidth / 2, (device.displayHeight * 0.10f).toInt())
        Thread.sleep(350L)
        executeBenchmarkShellCommand("input text $query")
        Thread.sleep(400L)
        device.pressKeyCode(KeyEvent.KEYCODE_ENTER)
        Thread.sleep(1_200L)
        // Dismiss soft keyboard if visible so the full results list can be scrolled.
        device.pressBack()
        Thread.sleep(500L)
    }

    private fun MacrobenchmarkScope.scrollVerticalList(repetitions: Int) {
        val midX = device.displayWidth / 2
        val bottomY = (device.displayHeight * 0.76f).toInt()
        val topY = (device.displayHeight * 0.24f).toInt()
        repeat(repetitions) {
            swipe(midX, bottomY, midX, topY, steps = 28)
            Thread.sleep(120L)
        }
        repeat(repetitions) {
            swipe(midX, topY, midX, bottomY, steps = 28)
            Thread.sleep(120L)
        }
    }

    private fun MacrobenchmarkScope.openAndCloseNowPlaying() {
        val midX = device.displayWidth / 2
        val collapsedY = (device.displayHeight * 0.85f).toInt()
        val fullTopY = (device.displayHeight * 0.14f).toInt()
        val fullBottomY = (device.displayHeight * 0.88f).toInt()

        // Tap open -> collapse
        openCollapsedPlayerByTap(collapsedY)
        waitForSheetState(SHEET_EXPANDED_PATTERN, "tap open")
        collapseExpandedPlayer()
        waitForSheetState(SHEET_COLLAPSED_PATTERN, "tap close")

        // Swipe open -> swipe close
        swipeOpenFromCollapsed(midX, collapsedY, fullTopY, steps = 18)
        waitForSheetState(SHEET_EXPANDED_PATTERN, "swipe open")
        swipe(midX, fullTopY, midX, fullBottomY, steps = 14)
        waitForSheetState(SHEET_COLLAPSED_PATTERN, "swipe close")

        // Repeat quick open/close cycle
        openCollapsedPlayerByTap(collapsedY)
        waitForSheetState(SHEET_EXPANDED_PATTERN, "second tap open")
        collapseExpandedPlayer()
        waitForSheetState(SHEET_COLLAPSED_PATTERN, "second tap close")
    }

    private fun MacrobenchmarkScope.dismissBlockingDialogs() {
        repeat(3) {
            val button = findByTextOrDescription(DISMISS_DIALOG_PATTERN, TINY_WAIT_MS) ?: return
            click(button)
            Thread.sleep(DEFAULT_WAIT_MS)
        }
    }

    private fun MacrobenchmarkScope.openHomeTab() {
        findByTextOrDescription(HOME_TAB_PATTERN, SHORT_WAIT_MS)?.let {
            click(it)
            Thread.sleep(DEFAULT_WAIT_MS)
            return
        }
        tap((device.displayWidth * 0.18f).toInt(), (device.displayHeight * 0.94f).toInt())
        Thread.sleep(DEFAULT_WAIT_MS)
    }

    private fun MacrobenchmarkScope.openSearchTab() {
        findByTextOrDescription(SEARCH_TAB_PATTERN, SHORT_WAIT_MS)?.let {
            click(it)
            Thread.sleep(DEFAULT_WAIT_MS)
            return
        }
        tap((device.displayWidth * 0.39f).toInt(), (device.displayHeight * 0.94f).toInt())
        Thread.sleep(DEFAULT_WAIT_MS)
    }

    private fun MacrobenchmarkScope.openLibraryTab() {
        findByTextOrDescription(LIBRARY_TAB_PATTERN, SHORT_WAIT_MS)?.let {
            click(it)
            Thread.sleep(DEFAULT_WAIT_MS)
            return
        }
        tap((device.displayWidth * 0.61f).toInt(), (device.displayHeight * 0.94f).toInt())
        Thread.sleep(DEFAULT_WAIT_MS)
    }

    private fun MacrobenchmarkScope.waitForLibraryContent() {
        repeat(30) {
            Thread.sleep(500L)
            if (!hasTextOrDescription(EMPTY_LIBRARY_PATTERN)) return
        }
    }

    private fun MacrobenchmarkScope.openCollapsedPlayerByTap(fallbackY: Int) {
        findByTextOrDescription(SHEET_COLLAPSED_PATTERN, TINY_WAIT_MS)?.let {
            click(it)
            return
        }
        tap(device.displayWidth / 2, fallbackY)
    }

    private fun MacrobenchmarkScope.swipeOpenFromCollapsed(
        fallbackX: Int,
        fallbackY: Int,
        targetY: Int,
        steps: Int
    ) {
        val center = findByTextOrDescription(SHEET_COLLAPSED_PATTERN, TINY_WAIT_MS)
            ?.let { runCatching { it.visibleCenter }.getOrNull() }
        val startX = center?.x ?: fallbackX
        val startY = center?.y ?: fallbackY
        swipe(startX, startY, startX, targetY, steps)
    }

    private fun MacrobenchmarkScope.collapseExpandedPlayer() {
        findByTextOrDescription(COLLAPSE_PLAYER_PATTERN, SHORT_WAIT_MS)?.let {
            click(it)
            return
        }
        device.pressBack()
        Thread.sleep(ANIMATION_WAIT_MS)
    }

    private fun MacrobenchmarkScope.waitForSheetState(pattern: Pattern, context: String) {
        val deadline = System.currentTimeMillis() + SHEET_STATE_WAIT_MS
        while (System.currentTimeMillis() < deadline) {
            val visible = when (pattern) {
                SHEET_EXPANDED_PATTERN -> isExpandedSheetVisible()
                SHEET_COLLAPSED_PATTERN -> isCollapsedSheetVisible()
                else -> hasTextOrDescription(pattern)
            }
            if (visible) return
            Thread.sleep(80L)
        }
        throw IllegalStateException("Timed out waiting for sheet state during $context")
    }

    private fun MacrobenchmarkScope.waitForAnySheetState() {
        val deadline = System.currentTimeMillis() + SHEET_STATE_WAIT_MS
        while (System.currentTimeMillis() < deadline) {
            if (isCollapsedSheetVisible() || isExpandedSheetVisible()) return
            Thread.sleep(80L)
        }
        throw IllegalStateException("Timed out waiting for player sheet to appear")
    }

    private fun MacrobenchmarkScope.isExpandedSheetVisible(): Boolean =
        hasTextOrDescription(SHEET_EXPANDED_PATTERN)

    private fun MacrobenchmarkScope.isCollapsedSheetVisible(): Boolean =
        hasTextOrDescription(SHEET_COLLAPSED_PATTERN) ||
            (!isExpandedSheetVisible() && hasTextOrDescription(COLLAPSED_PLAYER_ANCHOR_PATTERN))

    private fun MacrobenchmarkScope.findByTextOrDescription(
        pattern: Pattern,
        timeoutMs: Long
    ): UiObject2? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val target = device.findObjects(By.desc(pattern))
                .firstOrNull { belongsToTargetPackage(it) }
                ?: device.findObjects(By.text(pattern))
                    .firstOrNull { belongsToTargetPackage(it) }
            if (target != null) return target
            Thread.sleep(100L)
        }
        return null
    }

    private fun MacrobenchmarkScope.hasTextOrDescription(pattern: Pattern): Boolean =
        device.findObjects(By.desc(pattern)).any { belongsToTargetPackage(it) } ||
            device.findObjects(By.text(pattern)).any { belongsToTargetPackage(it) }

    private fun MacrobenchmarkScope.belongsToTargetPackage(node: UiObject2): Boolean =
        runCatching { node.applicationPackage == benchmarkTargetPackageName() }.getOrDefault(false)

    private fun MacrobenchmarkScope.click(target: UiObject2) {
        val center = runCatching { target.visibleCenter }.getOrNull() ?: return
        tap(center.x, center.y)
    }

    private fun MacrobenchmarkScope.tap(x: Int, y: Int) {
        assertAppForeground("Before tap")
        device.click(x, y)
        Thread.sleep(DEFAULT_WAIT_MS)
        assertAppForeground("After tap")
    }

    private fun MacrobenchmarkScope.swipe(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        steps: Int
    ) {
        assertAppForeground("Before swipe")
        device.swipe(startX, startY, endX, endY, steps)
        Thread.sleep(ANIMATION_WAIT_MS)
        assertAppForeground("After swipe")
    }

    private companion object {
        private const val IDLE_WAIT_MS = 1_500L
        private const val DEFAULT_WAIT_MS = 700L
        private const val TINY_WAIT_MS = 450L
        private const val SHORT_WAIT_MS = 1_500L
        private const val BENCHMARK_REBUILD_WAIT_MS = 12_000L
        private const val ANIMATION_WAIT_MS = 320L
        private const val SHEET_STATE_WAIT_MS = 4_000L

        private var libraryRebuiltForRun = false
        private const val BENCHMARK_REBUILD_DATABASE_EXTRA = "benchmark_rebuild_database"

        private val SHEET_COLLAPSED_PATTERN = pattern("VYBE player sheet collapsed|PixelPlay player sheet collapsed")
        private val SHEET_EXPANDED_PATTERN = pattern(
            "VYBE player sheet expanded|PixelPlay player sheet expanded|Collapse player|Collapse Player|Contraer reproductor|Now Playing|Reproduciendo"
        )
        private val COLLAPSED_PLAYER_ANCHOR_PATTERN = pattern(
            "VYBE player sheet collapsed|PixelPlay player sheet collapsed|Album art of|Car[aá]tula de"
        )
        private val HOME_TAB_PATTERN = exactPattern("Home|Inicio")
        private val SEARCH_TAB_PATTERN = exactPattern("Search|Buscar")
        private val LIBRARY_TAB_PATTERN = exactPattern("Library|Biblioteca")
        private val COLLAPSE_PLAYER_PATTERN = exactPattern("Collapse player|Collapse Player|Contraer reproductor")
        private val PLAY_ICON_PATTERN = exactPattern("Play|Reproducir")
        private val PAUSE_ICON_PATTERN = exactPattern("Pause|Pausar")
        private val DISMISS_DIALOG_PATTERN = exactPattern("Got it|Entendido|Aceptar|OK|Not now")
        private val EMPTY_LIBRARY_PATTERN = pattern(
            "No songs|No valid songs|Sin canciones|No se encontraron canciones|Empty"
        )

        private fun pattern(alternatives: String): Pattern =
            Pattern.compile(".*($alternatives).*", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)

        private fun exactPattern(alternatives: String): Pattern =
            Pattern.compile("^($alternatives)$", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
    }
}
