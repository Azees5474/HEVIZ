package com.theveloper.pixelplay.data.recommendation

import com.theveloper.pixelplay.data.language.DetectedSongLanguage
import com.theveloper.pixelplay.data.language.SongLanguage
import com.theveloper.pixelplay.data.language.SongLanguageCache
import com.theveloper.pixelplay.data.language.SongLanguageDetector
import com.theveloper.pixelplay.data.model.Song
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class RecommendationSurface { HOME, SEARCH, LIBRARY, AUTOPLAY }

data class RecommendationProfile(
    val artistAffinity: Map<String, Int> = emptyMap(),
    val genreAffinity: Map<String, Int> = emptyMap(),
    val preferredArtists: Set<String> = emptySet(),
    val preferredGenres: Set<String> = emptySet(),
    val blockedArtists: Set<String> = emptySet(),
    val preferredLanguages: Set<SongLanguage> = emptySet(),
    val languageAffinity: Map<SongLanguage, Int> = emptyMap(),
    val seedLanguage: SongLanguage? = null,
    val recentlySkippedIds: Set<String> = emptySet(),
) {
    companion object {
        fun fromTaste(
            songs: List<Song>,
            preferredArtists: Set<String> = emptySet(),
            preferredGenres: Set<String> = emptySet(),
            blockedArtists: Set<String> = emptySet(),
            preferredLanguages: Set<SongLanguage> = emptySet(),
            languageDetector: SongLanguageDetector? = null,
            seedLanguage: SongLanguage? = null,
            recentlySkippedIds: Set<String> = emptySet(),
        ): RecommendationProfile {
            val langAffinity = if (languageDetector != null) {
                songs.asSequence()
                    .map { languageDetector.detect(it).primary }
                    .filter { it != SongLanguage.UNKNOWN && it != SongLanguage.INSTRUMENTAL }
                    .groupingBy { it }
                    .eachCount()
            } else emptyMap()
            return RecommendationProfile(
                artistAffinity = songs.flatMap { song ->
                    song.artists.map { it.name }.ifEmpty { listOf(song.displayArtist) }
                }.map(::normalize).filter(String::isNotBlank).groupingBy { it }.eachCount(),
                genreAffinity = songs.mapNotNull { it.genre?.let(::normalize)?.takeIf(String::isNotBlank) }
                    .groupingBy { it }.eachCount(),
                preferredArtists = preferredArtists.mapTo(mutableSetOf(), ::normalize),
                preferredGenres = preferredGenres.mapTo(mutableSetOf(), ::normalize),
                blockedArtists = blockedArtists.mapTo(mutableSetOf(), ::normalize),
                preferredLanguages = preferredLanguages,
                languageAffinity = langAffinity,
                seedLanguage = seedLanguage,
                recentlySkippedIds = recentlySkippedIds,
            )
        }
    }
}

/** One deterministic taste & language ranker shared by Home, Search, Library and autoplay. */
@Singleton
class UnifiedRecommendationEngine @Inject constructor(
    private val languageDetector: SongLanguageDetector,
    private val languageCache: SongLanguageCache?,
) {
    constructor() : this(SongLanguageDetector(), null)
    fun rank(
        candidates: List<Song>,
        profile: RecommendationProfile,
        surface: RecommendationSurface,
        limit: Int = candidates.size,
        query: String? = null,
    ): List<Song> {
        val queryKey = normalize(query.orEmpty())
        val providerOrder = candidates.withIndex().associate { it.value.id to it.index }
        val scored = candidates
            .filter { it.title.isNotBlank() && it.displayArtist.isNotBlank() }
            .filterNot { song -> song.artistKeys().any(profile.blockedArtists::contains) }
            .distinctBy { song -> song.identityKey() }
            .map { song ->
                val artists = song.artistKeys()
                val genre = normalize(song.genre.orEmpty())
                val metadata = normalize("${song.title} ${song.displayArtist} ${song.album} ${song.genre.orEmpty()}")
                val affinity = artists.maxOfOrNull { profile.artistAffinity[it] ?: 0 } ?: 0
                val preferredArtist = artists.any(profile.preferredArtists::contains)
                val genreAffinity = profile.genreAffinity[genre] ?: 0
                val preferredGenre = genre.isNotBlank() && genre in profile.preferredGenres
                val detectedLang = languageCache?.getCachedOrDetectSync(song) ?: languageDetector.detect(song)
                val languageScore = scoreLanguage(detectedLang, profile, surface, queryKey)
                val skippedPenalty = if (song.id in profile.recentlySkippedIds) -120 else 0
                val queryScore = when {
                    queryKey.isBlank() -> 0
                    normalize(song.title) == queryKey -> 120
                    normalize(song.title).startsWith(queryKey) -> 70
                    metadata.contains(queryKey) -> 35
                    else -> 0
                }
                val surfaceBoost = when (surface) {
                    RecommendationSurface.HOME -> affinity * 9 + genreAffinity * 4
                    RecommendationSurface.SEARCH -> affinity * 5 + genreAffinity * 2 + queryScore
                    RecommendationSurface.LIBRARY -> affinity * 12 + genreAffinity * 3
                    RecommendationSurface.AUTOPLAY -> affinity * 10 + genreAffinity * 6
                }
                Triple(
                    song,
                    detectedLang.primary,
                    surfaceBoost +
                        languageScore +
                        skippedPenalty +
                        (if (preferredArtist) 35 else 0) +
                        (if (preferredGenre) 18 else 0)
                )
            }
            .sortedWith(compareByDescending<Triple<Song, SongLanguage, Int>> { it.third }
                .thenBy { providerOrder[it.first.id] ?: Int.MAX_VALUE })

        // Keep shelves varied and balance multiple preferred languages when >1 language is selected.
        val artistCounts = mutableMapOf<String, Int>()
        val languageCounts = mutableMapOf<SongLanguage, Int>()
        val balanceMultipleLanguages =
            (surface == RecommendationSurface.HOME || surface == RecommendationSurface.LIBRARY) &&
                profile.preferredLanguages.size > 1
        val maxPerLanguage = if (balanceMultipleLanguages) {
            ((limit.coerceAtLeast(6) * 0.65f).roundToInt()).coerceAtLeast(3)
        } else Int.MAX_VALUE

        val result = ArrayList<Song>(limit.coerceAtMost(scored.size))
        val overflow = ArrayList<Song>()
        scored.forEach { (song, lang, _) ->
            val primary = song.artistKeys().firstOrNull().orEmpty()
            val artistCap = if (surface == RecommendationSurface.SEARCH && queryKey.isNotBlank()) 4 else 2
            val artistOk = (artistCounts[primary] ?: 0) < artistCap || result.size < 3
            val langOk = !balanceMultipleLanguages ||
                lang !in profile.preferredLanguages ||
                (languageCounts[lang] ?: 0) < maxPerLanguage
            if (artistOk && langOk) {
                result += song
                artistCounts[primary] = (artistCounts[primary] ?: 0) + 1
                languageCounts[lang] = (languageCounts[lang] ?: 0) + 1
            } else if (artistOk) {
                overflow += song
            }
            if (result.size >= limit) return@forEach
        }
        if (result.size < limit && overflow.isNotEmpty()) {
            for (song in overflow) {
                if (result.size >= limit) break
                result += song
            }
        }
        return result.take(limit)
    }

    private fun scoreLanguage(
        detected: DetectedSongLanguage,
        profile: RecommendationProfile,
        surface: RecommendationSurface,
        queryKey: String,
    ): Int {
        val preferred = profile.preferredLanguages
        val isKnownVocal = detected.primary != SongLanguage.UNKNOWN && detected.primary != SongLanguage.INSTRUMENTAL

        if (surface == RecommendationSurface.SEARCH && queryKey.isNotBlank()) {
            // Never restrict or penalize manual searches; provide only a light preference tie-breaker.
            return if (preferred.isNotEmpty() && detected.matchesAny(preferred)) 8 else 0
        }

        if (surface == RecommendationSurface.AUTOPLAY) {
            val seedLang = profile.seedLanguage
            if (seedLang != null && seedLang != SongLanguage.UNKNOWN && seedLang != SongLanguage.INSTRUMENTAL) {
                return when {
                    detected.primary == seedLang -> 75
                    detected.isMultilingual && detected.secondary == seedLang -> 48
                    preferred.isNotEmpty() && detected.matchesAny(preferred) -> 18
                    isKnownVocal -> -55
                    else -> 0
                }
            }
        }

        if (preferred.isEmpty()) return 0
        val matchWeight = detected.matchWeight(preferred)
        return when {
            matchWeight > 0f -> {
                val historyBonus = (profile.languageAffinity[detected.primary] ?: 0).coerceAtMost(8) * 2
                (45f * matchWeight).roundToInt() + historyBonus
            }
            isKnownVocal -> -45
            else -> 0
        }
    }
}

private fun Song.artistKeys(): List<String> =
    artists.map { normalize(it.name) }.ifEmpty { listOf(normalize(displayArtist)) }.filter(String::isNotBlank)

private fun Song.identityKey(): String = id.takeIf(String::isNotBlank)
    ?: "${normalize(title)}|${normalize(displayArtist)}|${duration / 2_000L}"

private fun normalize(value: String): String = value.trim().lowercase()
    .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
