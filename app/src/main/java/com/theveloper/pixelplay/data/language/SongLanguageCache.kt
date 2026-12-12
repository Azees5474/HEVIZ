package com.theveloper.pixelplay.data.language

import android.content.Context
import android.util.LruCache
import com.theveloper.pixelplay.data.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bounded in-memory + persistent cache for detected song languages.
 *
 * - In-memory [LruCache] (2,000 entries) provides O(1) lookup without blocking UI or playback.
 * - Debounced JSON persistence in SharedPreferences avoids re-detecting the same songs across restarts.
 */
@Singleton
class SongLanguageCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val detector: SongLanguageDetector,
) {
    private val memoryCache = LruCache<String, CachedEntry>(MAX_CACHE_ENTRIES)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val diskLoaded = AtomicBoolean(false)
    private var persistJob: Job? = null

    val cacheHits = AtomicLong(0L)
    val cacheMisses = AtomicLong(0L)

    private data class CachedEntry(
        val fingerprint: Int,
        val result: DetectedSongLanguage,
    )

    init {
        // Hydrate from disk asynchronously so startup is never blocked.
        scope.launch { ensureLoadedFromDisk() }
    }

    fun getCachedOrDetectSync(song: Song, lyricsText: String? = null): DetectedSongLanguage {
        val key = songKey(song)
        val fp = metadataFingerprint(song, lyricsText)
        memoryCache.get(key)?.takeIf { it.fingerprint == fp }?.let {
            cacheHits.incrementAndGet()
            return it.result
        }
        cacheMisses.incrementAndGet()
        val detected = detector.detect(song, lyricsText)
        memoryCache.put(key, CachedEntry(fp, detected))
        schedulePersist()
        return detected
    }

    fun peekCached(song: Song): DetectedSongLanguage? {
        val entry = memoryCache.get(songKey(song)) ?: return null
        cacheHits.incrementAndGet()
        return entry.result
    }

    suspend fun detectAsync(song: Song, lyricsText: String? = null): DetectedSongLanguage =
        withContext(Dispatchers.Default) {
            getCachedOrDetectSync(song, lyricsText)
        }

    suspend fun warmBatchAsync(songs: List<Song>) {
        if (songs.isEmpty()) return
        withContext(Dispatchers.Default) {
            ensureLoadedFromDisk()
            for (song in songs) {
                val key = songKey(song)
                val fp = metadataFingerprint(song, null)
                val existing = memoryCache.get(key)
                if (existing == null || existing.fingerprint != fp) {
                    val detected = detector.detect(song)
                    memoryCache.put(key, CachedEntry(fp, detected))
                }
            }
        }
        schedulePersist()
    }

    private fun ensureLoadedFromDisk() {
        if (!diskLoaded.compareAndSet(false, true)) return
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_CACHE_JSON, null) ?: return
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val primary = runCatching { SongLanguage.valueOf(obj.optString("p", "UNKNOWN")) }
                    .getOrDefault(SongLanguage.UNKNOWN)
                val secondaryName = obj.optString("s", "").takeIf(String::isNotBlank)
                val secondary = secondaryName?.let { runCatching { SongLanguage.valueOf(it) }.getOrNull() }
                val entry = CachedEntry(
                    fingerprint = obj.optInt("f", 0),
                    result = DetectedSongLanguage(
                        primary = primary,
                        secondary = secondary,
                        confidence = obj.optDouble("c", 0.0).toFloat(),
                        isMultilingual = obj.optBoolean("m", false),
                        isInstrumental = obj.optBoolean("i", false),
                        otherLanguageName = obj.optString("o", "").takeIf(String::isNotBlank),
                    ),
                )
                if (memoryCache.get(key) == null) {
                    memoryCache.put(key, entry)
                }
            }
        }
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = scope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            persistNow()
        }
    }

    private fun persistNow() {
        runCatching {
            val snapshot = memoryCache.snapshot()
            val root = JSONObject()
            for ((key, entry) in snapshot) {
                root.put(
                    key,
                    JSONObject().apply {
                        put("f", entry.fingerprint)
                        put("p", entry.result.primary.name)
                        entry.result.secondary?.let { put("s", it.name) }
                        put("c", entry.result.confidence.toDouble())
                        if (entry.result.isMultilingual) put("m", true)
                        if (entry.result.isInstrumental) put("i", true)
                        entry.result.otherLanguageName?.let { put("o", it) }
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHE_JSON, root.toString())
                .apply()
        }
    }

    private fun songKey(song: Song): String =
        song.id.takeIf(String::isNotBlank) ?: "${song.title}|${song.displayArtist}"

    private fun metadataFingerprint(song: Song, lyricsText: String?): Int {
        var h = song.title.hashCode()
        h = 31 * h + song.artist.hashCode()
        h = 31 * h + song.album.hashCode()
        h = 31 * h + (song.genre?.hashCode() ?: 0)
        h = 31 * h + (lyricsText?.take(200)?.hashCode() ?: 0)
        return h
    }

    companion object {
        const val MAX_CACHE_ENTRIES = 2_000
        private const val PREFS_NAME = "vybe_song_language_cache"
        private const val KEY_CACHE_JSON = "cache_v1"
        private const val PERSIST_DEBOUNCE_MS = 2_500L
    }
}
