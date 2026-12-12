package com.theveloper.pixelplay.data.language

import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.recommendation.RecommendationProfile
import com.theveloper.pixelplay.data.recommendation.RecommendationSurface
import com.theveloper.pixelplay.data.recommendation.UnifiedRecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongLanguagePersonalizationTest {

    private val detector = SongLanguageDetector()
    private val engine = UnifiedRecommendationEngine(detector, languageCache = null)

    private fun makeSong(
        id: String,
        title: String,
        artist: String = "Unknown",
        album: String = "",
        genre: String? = null,
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        artistId = 0L,
        album = album,
        albumId = 0L,
        path = "yt://$id",
        contentUriString = "yt://$id",
        albumArtUriString = null,
        duration = 210_000L,
        mimeType = "audio/mp4",
        bitrate = 256,
        sampleRate = 44100,
        genre = genre,
    )

    @Test
    fun `detects all supported languages accurately across script and metadata`() {
        val samples = listOf(
            makeSong("1", "முன்பே வா", "A.R. Rahman") to SongLanguage.TAMIL,
            makeSong("2", "Blinding Lights", "The Weeknd", "After Hours") to SongLanguage.ENGLISH,
            makeSong("3", "केसरिया", "Arijit Singh", "Brahmastra") to SongLanguage.HINDI,
            makeSong("4", "బుట్ట బొమ్మ", "Armaan Malik", "Ala Vaikunthapurramuloo") to SongLanguage.TELUGU,
            makeSong("5", "ജിമിക്കി കമ്മൽ", "Vineeth Sreenivasan") to SongLanguage.MALAYALAM,
            makeSong("6", "ಬೆಳಗೆದ್ದು", "Vijay Prakash", "Kirik Party") to SongLanguage.KANNADA,
            makeSong("7", "ਸੋਹਣਿਆ", "Diljit Dosanjh") to SongLanguage.PUNJABI,
            makeSong("8", "তুমি আমার", "Anupam Roy") to SongLanguage.BENGALI,
            makeSong("9", "झिंगाट", "Ajay-Atul", "Sairat Marathi") to SongLanguage.MARATHI,
            makeSong("10", "ખલાસી", "Aditya Gadhvi") to SongLanguage.GUJARATI,
            makeSong("11", "پسوڑی", "Ali Sethi", "Coke Studio Pakistan") to SongLanguage.URDU,
            makeSong("12", "다이너마이트", "BTS") to SongLanguage.KOREAN,
            makeSong("13", "アイドル", "YOASOBI") to SongLanguage.JAPANESE,
            makeSong("14", "Despacito", "Luis Fonsi", "Latin Pop Spanish") to SongLanguage.OTHER,
        )

        var correct = 0
        for ((song, expected) in samples) {
            val detected = detector.detect(song)
            if (detected.primary == expected) correct++
            assertEquals("Failed for ${song.title}", expected, detected.primary)
        }
        assertEquals(samples.size, correct)
    }

    @Test
    fun `detects transliterated Tamil songs with English titles`() {
        val rowdy = makeSong("t1", "Rowdy Baby", "Dhanush, Dhee", "Maari 2")
        val vaathi = makeSong("t2", "Vaathi Coming", "Anirudh Ravichander", "Master")
        val kolaveri = makeSong("t3", "Why This Kolaveri Di", "Dhanush, Anirudh", "3")

        assertEquals(SongLanguage.TAMIL, detector.detect(rowdy).primary)
        assertEquals(SongLanguage.TAMIL, detector.detect(vaathi).primary)
        val kolaveriDetected = detector.detect(kolaveri)
        assertEquals(SongLanguage.TAMIL, kolaveriDetected.primary)
        assertTrue(kolaveriDetected.isMultilingual)
        assertEquals(SongLanguage.ENGLISH, kolaveriDetected.secondary)
    }

    @Test
    fun `detects mixed-language lyrics`() {
        val song = makeSong("m1", "Arabic Kuthu", "Anirudh Ravichander")
        val lyrics = "Halamithi habibo\nஎன் உயிரே வா\nBaby come dance with me tonight"
        val detected = detector.detect(song, lyricsText = lyrics)
        assertEquals(SongLanguage.TAMIL, detected.primary)
        assertTrue(detected.isMultilingual)
        assertEquals(SongLanguage.ENGLISH, detected.secondary)
    }

    @Test
    fun `classifies instrumental and unknown tracks properly`() {
        val bgm = makeSong("i1", "Vikram Title Track (BGM Instrumental)", "Anirudh Ravichander")
        val lofi = makeSong("i2", "Midnight Rain Lofi Beats", "Chillhop", genre = "Instrumental")
        val unknown = makeSong("u1", "Track 04", "XYZ123")

        val bgmDetected = detector.detect(bgm)
        assertEquals(SongLanguage.INSTRUMENTAL, bgmDetected.primary)
        assertTrue(bgmDetected.isInstrumental)

        assertEquals(SongLanguage.INSTRUMENTAL, detector.detect(lofi).primary)
        assertEquals(SongLanguage.UNKNOWN, detector.detect(unknown).primary)
    }

    @Test
    fun `tamil-only and multi-language recommendations prioritize and balance properly`() {
        val tamil1 = makeSong("ta1", "Vaathi Coming", "Anirudh Ravichander")
        val tamil2 = makeSong("ta2", "Munbe Vaa", "A.R. Rahman")
        val tamil3 = makeSong("ta3", "Rowdy Baby", "Dhanush")
        val eng1 = makeSong("en1", "Blinding Lights", "The Weeknd")
        val eng2 = makeSong("en2", "Shape of You", "Ed Sheeran")
        val hindi1 = makeSong("hi1", "Kesariya", "Arijit Singh")

        val candidates = listOf(hindi1, eng1, tamil1, eng2, tamil2, tamil3)

        // Tamil-only preference
        val tamilOnlyProfile = RecommendationProfile(preferredLanguages = setOf(SongLanguage.TAMIL))
        val tamilRanked = engine.rank(candidates, tamilOnlyProfile, RecommendationSurface.HOME)
        assertEquals(SongLanguage.TAMIL, detector.detect(tamilRanked.first()).primary)
        assertTrue(tamilRanked.take(3).all { detector.detect(it).primary == SongLanguage.TAMIL })

        // Tamil + English balanced preference
        val multiProfile = RecommendationProfile(
            preferredLanguages = setOf(SongLanguage.TAMIL, SongLanguage.ENGLISH)
        )
        val multiRanked = engine.rank(candidates, multiProfile, RecommendationSurface.HOME, limit = 5)
        val topLangs = multiRanked.map { detector.detect(it).primary }.toSet()
        assertTrue(SongLanguage.TAMIL in topLangs)
        assertTrue(SongLanguage.ENGLISH in topLangs)
    }

    @Test
    fun `autoplay prioritizes seed language and penalizes recently skipped songs`() {
        val seed = makeSong("s0", "Kanmani Anbodu", "Ilaiyaraaja")
        val tamilNext = makeSong("s1", "Thendral Vanthu", "Ilaiyaraaja")
        val tamilSkipped = makeSong("s2", "Ennai Konjam", "Harris Jayaraj")
        val hindiOther = makeSong("s3", "Tum Hi Ho", "Arijit Singh")

        val profile = RecommendationProfile(
            preferredLanguages = setOf(SongLanguage.TAMIL, SongLanguage.HINDI),
            seedLanguage = SongLanguage.TAMIL,
            recentlySkippedIds = setOf("s2"),
        )
        val ranked = engine.rank(
            listOf(hindiOther, tamilSkipped, tamilNext),
            profile,
            RecommendationSurface.AUTOPLAY,
        )
        assertEquals("s1", ranked.first().id)
        assertEquals("s2", ranked.last().id)
    }

    @Test
    fun `fuzzy search matches Tanglish typos and flags unrequested derivatives`() {
        val candTokens = SearchFuzzyMatcher.tokenizeNormalized("nadaaniyan akshath")
        assertTrue(SearchFuzzyMatcher.tokensMatchFuzzy("nadaaneyan", candTokens, "nadaaniyan akshath"))
        assertTrue(SearchFuzzyMatcher.tokensMatchFuzzy("kolavary", listOf("kolaveri"), "why this kolaveri di"))
        assertTrue(SearchFuzzyMatcher.isUnrequestedDerivative("Vaathi Coming (Slowed + Reverb)", "vaathi coming"))
        assertFalse(SearchFuzzyMatcher.isUnrequestedDerivative("Vaathi Coming (Slowed + Reverb)", "vaathi coming slowed"))
    }

    @Test
    fun `benchmark language detection throughput on 2000 songs`() {
        val corpus = (1..2000).map { i ->
            when (i % 5) {
                0 -> makeSong("b$i", "Vaathi Coming $i", "Anirudh Ravichander", "Master")
                1 -> makeSong("b$i", "Blinding Lights $i", "The Weeknd", "After Hours")
                2 -> makeSong("b$i", "Kesariya $i", "Arijit Singh", "Brahmastra")
                3 -> makeSong("b$i", "முன்பே வா $i", "A.R. Rahman")
                else -> makeSong("b$i", "BGM Theme Instrumental $i", "Composer $i")
            }
        }
        val startNs = System.nanoTime()
        var tamilCount = 0
        for (song in corpus) {
            if (detector.detect(song).primary == SongLanguage.TAMIL) tamilCount++
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        println("BENCHMARK: 2000 songs detected in ${elapsedMs}ms (${(elapsedMs * 1000.0 / 2000.0)} us/song), tamil=$tamilCount")
        assertEquals(800, tamilCount)
        assertTrue("Expected < 2000ms for 2000 songs, got ${elapsedMs}ms", elapsedMs < 2000.0)
    }
}
