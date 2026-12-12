package com.theveloper.pixelplay.data.language

import com.theveloper.pixelplay.data.model.Song
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fast, deterministic, offline song language detector.
 *
 * Combines:
 * 1. Single-pass Unicode script analysis across title, artist, album, genre, and available lyrics.
 * 2. Instrumental / BGM / Karaoke detection (preventing vocal language misclassification).
 * 3. Explicit provider/cinema/regional tags (Tamil/Kollywood, Telugu/Tollywood, etc.).
 * 4. Transliterated lexicon (Tanglish, Hinglish, etc.) and supporting artist/composer priors.
 * 5. Multilingual / mixed-language detection and Unknown fallback on low confidence.
 */
@Singleton
class SongLanguageDetector @Inject constructor() {

    fun detect(song: Song, lyricsText: String? = null): DetectedSongLanguage {
        val artistNames = buildString {
            append(song.artist)
            if (song.artists.isNotEmpty()) {
                append(' ')
                song.artists.joinTo(this, " ") { it.name }
            }
        }
        return detectFromText(
            title = song.title,
            artist = artistNames,
            album = song.album,
            genre = song.genre,
            lyricsText = lyricsText,
        )
    }

    fun detectFromText(
        title: String,
        artist: String = "",
        album: String = "",
        genre: String? = null,
        description: String? = null,
        lyricsText: String? = null,
    ): DetectedSongLanguage {
        val combinedRaw = buildString {
            append(title).append(' ')
            append(artist).append(' ')
            append(album).append(' ')
            if (!genre.isNullOrBlank()) append(genre).append(' ')
            if (!description.isNullOrBlank()) append(description).append(' ')
            if (!lyricsText.isNullOrBlank()) append(lyricsText.take(1500))
        }
        if (combinedRaw.isBlank()) {
            return DetectedSongLanguage(primary = SongLanguage.UNKNOWN, confidence = 0f)
        }

        // 1. Unicode script count across metadata + lyrics (single O(n) pass).
        val scriptCounts = countScripts(combinedRaw)
        val lyricsScriptCounts = if (!lyricsText.isNullOrBlank()) countScripts(lyricsText.take(1500)) else null

        val normTitle = normalizeAscii(title)
        val normArtist = normalizeAscii(artist)
        val normAlbum = normalizeAscii(album)
        val normGenre = normalizeAscii(genre.orEmpty())
        val normDesc = normalizeAscii(description.orEmpty())
        val normLyrics = normalizeAscii(lyricsText?.take(1500).orEmpty())
        val normAll = "$normTitle $normArtist $normAlbum $normGenre $normDesc $normLyrics".trim()

        // 2. Instrumental check: classify as Instrumental when instrumental cues are present
        // and no strong vocal script or vocal lyrics contradict it.
        val hasVocalLyrics = !lyricsText.isNullOrBlank() &&
            lyricsText.length > 40 &&
            !INSTRUMENTAL_REGEX.containsMatchIn(normLyrics)
        if (!hasVocalLyrics && isLikelyInstrumental(normTitle, normAlbum, normGenre, normDesc)) {
            return DetectedSongLanguage(
                primary = SongLanguage.INSTRUMENTAL,
                confidence = 0.92f,
                isInstrumental = true,
            )
        }

        val scores = HashMap<SongLanguage, Float>(16)
        var detectedOtherName: String? = null

        fun addScore(lang: SongLanguage, weight: Float) {
            if (weight <= 0f) return
            scores[lang] = (scores[lang] ?: 0f) + weight
        }

        // 3. Apply Unicode script evidence (strongest signal).
        val scriptSource = lyricsScriptCounts?.takeIf { it.totalNonLatin > 4 } ?: scriptCounts
        applyScriptScores(scriptSource, normAll, ::addScore) { other ->
            if (detectedOtherName == null) detectedOtherName = other
        }
        // Also add smaller weight from title/metadata script if lyrics didn't cover it.
        if (lyricsScriptCounts != null && scriptCounts.totalNonLatin > 0) {
            applyScriptScores(scriptCounts, normAll, { lang, w -> addScore(lang, w * 0.6f) }) { other ->
                if (detectedOtherName == null) detectedOtherName = other
            }
        }

        // 4. Explicit language/cinema/genre tags in title, album, genre, description.
        for ((lang, regex) in EXPLICIT_TAG_PATTERNS) {
            if (regex.containsMatchIn(normTitle) || regex.containsMatchIn(normAlbum) || regex.containsMatchIn(normGenre)) {
                addScore(lang, 3.2f)
            } else if (regex.containsMatchIn(normDesc)) {
                addScore(lang, 2.2f)
            }
        }
        for ((otherName, regex) in OTHER_LANGUAGE_TAG_PATTERNS) {
            if (regex.containsMatchIn(normAll)) {
                addScore(SongLanguage.OTHER, 1.8f)
                if (detectedOtherName == null) detectedOtherName = otherName
            }
        }

        // 5. Tokenize normalized text for transliterated lexicon + English word evidence + artist priors.
        val titleTokens = tokenize(normTitle)
        val albumTokens = tokenize(normAlbum)
        val lyricsTokens = if (normLyrics.isNotBlank()) tokenize(normLyrics) else emptyList()
        val allTextTokens = titleTokens + albumTokens + lyricsTokens

        for ((lang, words) in TRANSLITERATED_LEXICON) {
            var hits = 0
            for (token in titleTokens) {
                if (token in words) hits += 2
            }
            for (token in albumTokens) {
                if (token in words) hits += 1
            }
            for (token in lyricsTokens) {
                if (token in words) hits += 1
            }
            if (hits > 0) {
                addScore(lang, (hits * 1.15f).coerceAtMost(4.5f))
            }
        }

        // 6. Artist / composer supporting evidence (never enough alone unless strongly regional + title cue,
        // or multiple regional signals; enough to disambiguate English-titled Tamil/Telugu/Hindi tracks).
        for ((lang, artistPatterns) in ARTIST_PRIORS) {
            if (artistPatterns.any { normArtist.contains(it) }) {
                addScore(lang, 2.1f)
            }
        }

        // 7. English lexical evidence (for Latin-script titles & lyrics).
        if (scriptCounts.latin > 2) {
            var englishHits = 0
            for (token in titleTokens) {
                if (token in ENGLISH_COMMON_WORDS) englishHits += 2
            }
            for (token in lyricsTokens) {
                if (token in ENGLISH_COMMON_WORDS) englishHits += 1
            }
            if (englishHits > 0) {
                addScore(SongLanguage.ENGLISH, (englishHits * 0.7f).coerceAtMost(3.6f))
            } else if (allTextTokens.count { it.length >= 3 && it.all(Char::isLetter) } >= 2 &&
                scores.isEmpty() &&
                scriptCounts.totalNonLatin == 0
            ) {
                // Weak Latin fallback when no other regional signal exists, but keep confidence modest.
                addScore(SongLanguage.ENGLISH, 0.9f)
            }
        }

        if (scores.isEmpty()) {
            return DetectedSongLanguage(primary = SongLanguage.UNKNOWN, confidence = 0f)
        }

        // Disambiguate Devanagari between Hindi and Marathi.
        if ((scores[SongLanguage.MARATHI] ?: 0f) > 0f && (scores[SongLanguage.HINDI] ?: 0f) > 0f) {
            val marathiExplicit = EXPLICIT_TAG_PATTERNS[SongLanguage.MARATHI]?.containsMatchIn(normAll) == true ||
                ARTIST_PRIORS[SongLanguage.MARATHI]?.any { normArtist.contains(it) } == true
            if (marathiExplicit) {
                scores[SongLanguage.MARATHI] = (scores[SongLanguage.MARATHI] ?: 0f) + 2.0f
            }
        }

        val sorted = scores.entries.sortedByDescending { it.value }
        val top = sorted[0]
        val second = sorted.getOrNull(1)

        // Require minimum evidence threshold so ambiguous/numeric titles become Unknown.
        if (top.value < 1.2f) {
            return DetectedSongLanguage(primary = SongLanguage.UNKNOWN, confidence = (top.value / 3.0f).coerceIn(0f, 0.34f))
        }

        // Check for multilingual / mixed-language tracks (e.g. Tamil + English in "Why This Kolaveri Di").
        val isMultilingual = second != null &&
            second.key != top.key &&
            second.value >= 1.8f &&
            (second.value >= top.value * 0.25f || second.value >= 2.6f)

        val confidence = (top.value / (top.value + 1.8f)).coerceIn(0.35f, 0.99f)
        return DetectedSongLanguage(
            primary = top.key,
            secondary = if (isMultilingual) second.key else null,
            confidence = confidence,
            isMultilingual = isMultilingual,
            isInstrumental = false,
            otherLanguageName = if (top.key == SongLanguage.OTHER) detectedOtherName else null,
        )
    }

    private fun isLikelyInstrumental(
        normTitle: String,
        normAlbum: String,
        normGenre: String,
        normDesc: String,
    ): Boolean {
        if (INSTRUMENTAL_REGEX.containsMatchIn(normTitle) || INSTRUMENTAL_REGEX.containsMatchIn(normGenre)) {
            return true
        }
        return INSTRUMENTAL_REGEX.containsMatchIn(normAlbum) && !normTitle.contains("vocal")
    }

    private data class ScriptCounts(
        var latin: Int = 0,
        var tamil: Int = 0,
        var devanagari: Int = 0,
        var telugu: Int = 0,
        var malayalam: Int = 0,
        var kannada: Int = 0,
        var gurmukhi: Int = 0,
        var bengali: Int = 0,
        var gujarati: Int = 0,
        var arabic: Int = 0,
        var urduSpecific: Int = 0,
        var hangul: Int = 0,
        var kana: Int = 0,
        var cjk: Int = 0,
        var cyrillic: Int = 0,
        var thai: Int = 0,
    ) {
        val totalNonLatin: Int
            get() = tamil + devanagari + telugu + malayalam + kannada +
                gurmukhi + bengali + gujarati + arabic + hangul + kana + cjk + cyrillic + thai
    }

    private fun countScripts(text: String): ScriptCounts {
        val counts = ScriptCounts()
        var i = 0
        val len = text.length
        while (i < len) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            when (cp) {
                in 0x0041..0x007A, in 0x00C0..0x024F -> counts.latin++
                in 0x0B80..0x0BFF -> counts.tamil++
                in 0x0900..0x097F -> counts.devanagari++
                in 0x0C00..0x0C7F -> counts.telugu++
                in 0x0D00..0x0D7F -> counts.malayalam++
                in 0x0C80..0x0CFF -> counts.kannada++
                in 0x0A00..0x0A7F -> counts.gurmukhi++
                in 0x0980..0x09FF -> counts.bengali++
                in 0x0A80..0x0AFF -> counts.gujarati++
                in 0x0600..0x06FF -> {
                    counts.arabic++
                    if (cp in URDU_SPECIFIC_CODEPOINTS) counts.urduSpecific++
                }
                in 0xAC00..0xD7AF, in 0x1100..0x11FF, in 0x3130..0x318F -> counts.hangul++
                in 0x3040..0x30FF, in 0x31F0..0x31FF -> counts.kana++
                in 0x4E00..0x9FFF -> counts.cjk++
                in 0x0400..0x04FF -> counts.cyrillic++
                in 0x0E00..0x0E7F -> counts.thai++
            }
        }
        return counts
    }

    private inline fun applyScriptScores(
        counts: ScriptCounts,
        normAll: String,
        addScore: (SongLanguage, Float) -> Unit,
        setOther: (String) -> Unit,
    ) {
        if (counts.tamil >= 2) addScore(SongLanguage.TAMIL, 5.0f)
        if (counts.telugu >= 2) addScore(SongLanguage.TELUGU, 5.0f)
        if (counts.malayalam >= 2) addScore(SongLanguage.MALAYALAM, 5.0f)
        if (counts.kannada >= 2) addScore(SongLanguage.KANNADA, 5.0f)
        if (counts.gurmukhi >= 2) addScore(SongLanguage.PUNJABI, 5.0f)
        if (counts.bengali >= 2) addScore(SongLanguage.BENGALI, 5.0f)
        if (counts.gujarati >= 2) addScore(SongLanguage.GUJARATI, 5.0f)
        if (counts.hangul >= 2) addScore(SongLanguage.KOREAN, 5.0f)
        if (counts.kana >= 2) addScore(SongLanguage.JAPANESE, 5.0f)
        else if (counts.cjk >= 2) {
            // Kanji without Kana: Japanese if anime/jpop/japanese cue exists, otherwise Chinese (Other).
            if (EXPLICIT_TAG_PATTERNS[SongLanguage.JAPANESE]?.containsMatchIn(normAll) == true) {
                addScore(SongLanguage.JAPANESE, 4.0f)
            } else {
                addScore(SongLanguage.OTHER, 4.0f)
                setOther("Chinese")
            }
        }
        if (counts.devanagari >= 2) {
            if (EXPLICIT_TAG_PATTERNS[SongLanguage.MARATHI]?.containsMatchIn(normAll) == true) {
                addScore(SongLanguage.MARATHI, 5.0f)
            } else {
                addScore(SongLanguage.HINDI, 4.6f)
            }
        }
        if (counts.arabic >= 2) {
            if (counts.urduSpecific >= 1 || EXPLICIT_TAG_PATTERNS[SongLanguage.URDU]?.containsMatchIn(normAll) == true) {
                addScore(SongLanguage.URDU, 5.0f)
            } else {
                addScore(SongLanguage.OTHER, 4.5f)
                setOther("Arabic")
            }
        }
        if (counts.cyrillic >= 3) {
            addScore(SongLanguage.OTHER, 4.5f)
            setOther("Russian")
        }
        if (counts.thai >= 3) {
            addScore(SongLanguage.OTHER, 4.5f)
            setOther("Thai")
        }
    }

    private fun normalizeAscii(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    private fun tokenize(normalized: String): List<String> =
        normalized.split(NON_WORD_REGEX).filter { it.length >= 2 }

    companion object {
        private val NON_WORD_REGEX = Regex("[^a-z0-9]+")
        private val URDU_SPECIFIC_CODEPOINTS = setOf(
            0x0679, 0x0688, 0x0691, 0x06BA, 0x06BE, 0x06C1, 0x06CC, 0x06D2, // ٹ ڈ ڑ ں ھ ہ ی ے
            0x067E, 0x0686, 0x0698, 0x06AF, // پ چ ژ گ
        )

        private val INSTRUMENTAL_REGEX = Regex(
            """\b(instrumental|bgm|background score|theme music|karaoke|type beat|lofi beats|lo-fi beats|piano version|guitar version|flute version|violin cover|orchestral|symphony|no vocals|minus one)\b"""
        )

        private val EXPLICIT_TAG_PATTERNS: Map<SongLanguage, Regex> = mapOf(
            SongLanguage.TAMIL to Regex("""\b(tamil|tamizh|kollywood|chennai)\b"""),
            SongLanguage.ENGLISH to Regex("""\b(english|pop hits|billboard)\b"""),
            SongLanguage.HINDI to Regex("""\b(hindi|bollywood|hindustani)\b"""),
            SongLanguage.TELUGU to Regex("""\b(telugu|tollywood)\b"""),
            SongLanguage.MALAYALAM to Regex("""\b(malayalam|mollywood|kerala)\b"""),
            SongLanguage.KANNADA to Regex("""\b(kannada|sandalwood)\b"""),
            SongLanguage.PUNJABI to Regex("""\b(punjabi|pollywood|bhangra)\b"""),
            SongLanguage.BENGALI to Regex("""\b(bengali|bangla|rabindra sangeet)\b"""),
            SongLanguage.MARATHI to Regex("""\b(marathi|lavani|natyasangeet|maharashtra)\b"""),
            SongLanguage.GUJARATI to Regex("""\b(gujarati|garba|dandiya)\b"""),
            SongLanguage.URDU to Regex("""\b(urdu|ghazal|qawwali|coke studio pakistan)\b"""),
            SongLanguage.KOREAN to Regex("""\b(korean|k-pop|kpop|k-drama|kdrama)\b"""),
            SongLanguage.JAPANESE to Regex("""\b(japanese|j-pop|jpop|anime ost|j-rock)\b"""),
        )

        private val OTHER_LANGUAGE_TAG_PATTERNS: List<Pair<String, Regex>> = listOf(
            "Spanish" to Regex("""\b(spanish|espanol|reggaeton|latino|latin pop|bachata)\b"""),
            "French" to Regex("""\b(french|francais|chanson)\b"""),
            "German" to Regex("""\b(german|deutsch)\b"""),
            "Arabic" to Regex("""\b(arabic|habibi|khaleeji)\b"""),
            "Portuguese" to Regex("""\b(portuguese|bossa nova|sertanejo|funk brasileiro)\b"""),
            "Indonesian" to Regex("""\b(indonesian|dangdut|indo pop)\b"""),
            "Turkish" to Regex("""\b(turkish|turkce)\b"""),
        )

        private val TRANSLITERATED_LEXICON: Map<SongLanguage, Set<String>> = mapOf(
            SongLanguage.TAMIL to setOf(
                "ennai", "unna", "unnai", "kaadhal", "kadhal", "kanmani", "uyire", "anbe", "nenje",
                "mazhai", "poove", "vaathi", "kolaveri", "machan", "thalaiva", "kannamma", "azhagi",
                "nanba", "thendral", "vannakkam", "munbe", "vaa", "kuthu", "rowdy", "enjaami",
                "ponni", "ninaivo", "kavithai", "venmathi", "vaseegara", "snehithane", "ohmana",
                "marakkavillai", "poongatrile", "idhayam", "kanave", "thalapathy", "kaavaalaa",
                "hukum", "manasilaayo", "arabic", "leo", "vikram", "jailer", "amaran", "konjam",
            ),
            SongLanguage.HINDI to setOf(
                "pyar", "pyaar", "ishq", "dil", "mohabbat", "zindagi", "sanam", "tujhe", "mujhe",
                "tere", "mera", "meri", "khuda", "duniya", "chand", "baarishein", "tum", "hum",
                "aankhon", "kesariya", "khairiyat", "raabta", "shayad", "kabira", "channa", "mereya",
                "ae", "watan", "kalank", "apna", "bana", "le", "ve", "kamleya", "sajni", "heer",
                "ranjha", "nadaniyaan", "nadaaniyan", "satranga", "chaleya", "jawan", "pathaan",
            ),
            SongLanguage.TELUGU to setOf(
                "prema", "manasu", "neeli", "butta", "bomma", "samajavaragamana", "srivalli",
                "antava", "naatu", "inkem", "kaavaale", "ramuloo", "ramulaa", "ala", "vaikunthapurramuloo",
                "pushpa", "devara", "chuttamalle", "kurchi", "madathapetti", "undiporaadhey",
            ),
            SongLanguage.MALAYALAM to setOf(
                "mazha", "pranayam", "hridayam", "jimikki", "kammal", "entammede", "nilave",
                "malare", "aavesham", "illuminati", "armadham", "manjummel", "kuthanthram",
                "darshana", "onakka", "munthiri", "karikku", "premam", "pookkalam",
            ),
            SongLanguage.KANNADA to setOf(
                "belageddu", "ninna", "preethi", "nanage", "kantara", "varaha", "roopam",
                "kgf", "salaam", "rocky", "singara", "siriye", "dwapara", "sapta", "sagaradaache",
            ),
            SongLanguage.PUNJABI to setOf(
                "jatt", "gabru", "sohneya", "patiala", "yaar", "sohnio", "kudi", "munda", "munde",
                "brown", "excuses", "insane", "hass", "tauba", "softly", "admiring", "wavy",
                "daku", "moose", "wala", "295", "levels", "cheques", "still", "rollin",
            ),
            SongLanguage.BENGALI to setOf(
                "tumi", "bhalobasha", "amar", "mon", "chena", "shomoy", "bondhu", "akash",
                "tomake", "bhabna", "bohudin", "ekla", "cholo", "obostha", "preme",
            ),
            SongLanguage.MARATHI to setOf(
                "zingaat", "sairat", "yad", "lagla", "apsara", "aali", "chandramukhi", "wajle",
                "bara", "man", "udhan", "varyache", "malhari", "deva", "shree", "ganesha",
            ),
            SongLanguage.GUJARATI to setOf(
                "khalasi", "chogada", "dholida", "nagada", "sang", "dhol", "garba", "kesariyo",
                "mor", "bani", "thanghat", "vhalam", "aavo", "ne", "saybo",
            ),
            SongLanguage.URDU to setOf(
                "jhol", "pasoori", "afreen", "tajdar", "haram", "shikwa", "tu", "jhoom",
                "chan", "kithan", "kahani", "suno", "aitebar", "husn", "khabar",
            ),
        )

        private val ARTIST_PRIORS: Map<SongLanguage, List<String>> = mapOf(
            SongLanguage.TAMIL to listOf(
                "anirudh", "ilaiyaraaja", "yuvan shankar", "harris jayaraj", "g.v. prakash", "gv prakash",
                "santhosh narayanan", "dhanush", "vijay antony", "imman", "hiphop tamizha", "sai abhyankkar",
                "pradeep kumar", "karthik", "chinmayi", "s.p. balasubrahmanyam", "spb", "k.s. chithra",
            ),
            SongLanguage.HINDI to listOf(
                "arijit singh", "pritam", "amit trivedi", "vishal-shekhar", "vishal mishra", "sachin-jigar",
                "shreya ghoshal", "sunidhi chauhan", "kk", "atif aslam", "sonu nigam", "jubin nautiyal",
                "neha kakkar", "badshah", "tanishk bagchi", "sachet-parampara", "akshath", "anuv jain",
            ),
            SongLanguage.TELUGU to listOf(
                "devi sri prasad", "thaman", "m.m. keeravani", "keeravani", "sidsriram", "mangli",
                "anurag kulkarni", "ram miriyala", "bheems ceciroleo", "mickey j meyer",
            ),
            SongLanguage.MALAYALAM to listOf(
                "sushin shyam", "vineeth sreenivasan", "jakes bejoy", "shaan rahman", "gopi sundar",
                "rex vijayan", "dabzee", "hanumankind", "job kurian", "ks harisankar", "hesam abdul wahab",
            ),
            SongLanguage.KANNADA to listOf(
                "vijay prakash", "sanjith hegde", "ravi basrur", "charan raj", "arjun janya",
                "b. ajaneesh loknath", "ajaneesh loknath", "raghu dixit", "chandan shetty",
            ),
            SongLanguage.PUNJABI to listOf(
                "sidhu moose wala", "diljit dosanjh", "karan aujla", "ap dhillon", "shubh",
                "gurinder gill", "talwiinder", "amrinder gill", "satinder sartaaj", "b praak", "jaani",
            ),
            SongLanguage.BENGALI to listOf(
                "anupam roy", "rupam islam", "fossils", "nachiketa", "kabir suman", "iman chakraborty",
                "lagnajita", "somlata",
            ),
            SongLanguage.MARATHI to listOf(
                "ajay-atul", "ajay atul", "avadhoot gupte", "belashetye", "bela shende", "swapnil bandodkar",
            ),
            SongLanguage.GUJARATI to listOf(
                "aditya gadhvi", "kirtidan gadhvi", "kinjal dave", "geeta rabari", "jignesh kaviraj",
            ),
            SongLanguage.URDU to listOf(
                "nusrat fateh ali", "rahat fateh ali", "kaifi khalil", "ali sethi", "shae gill",
                "asim azhar", "abida parveen", "mehdi hassan", "ghulam ali", "maanu", "annural khalid",
            ),
            SongLanguage.KOREAN to listOf(
                "bts", "blackpink", "stray kids", "newjeans", "twice", "seventeen", "jung kook",
                "jimin", "aespa", "ive", "le sserafim", "exo", "enhypen", "txt", "iu",
            ),
            SongLanguage.JAPANESE to listOf(
                "yoasobi", "kenshi yonezu", "lisa", "ado", "radwimps", "aimyon", "king gnu",
                "fujii kaze", "official hige dandism", "vaundy", "eve", "creepy nuts", "yuki kajiura",
            ),
            SongLanguage.ENGLISH to listOf(
                "the weeknd", "taylor swift", "ed sheeran", "billie eilish", "drake", "dua lipa",
                "ariana grande", "bruno mars", "coldplay", "imagine dragons", "justin bieber",
                "post malone", "sabrina carpenter", "charlie puth", "kendrick lamar", "eminem",
            ),
        )

        private val ENGLISH_COMMON_WORDS = setOf(
            "the", "and", "you", "for", "with", "that", "this", "from", "love", "night",
            "heart", "baby", "time", "life", "back", "down", "away", "feel", "know", "never",
            "always", "world", "light", "lights", "blinding", "shape", "stay", "eyes", "dream",
            "dreams", "mind", "song", "music", "dance", "fire", "home", "stars", "rain", "summer",
            "alone", "without", "forever", "broken", "waiting", "falling", "running", "holding",
            "nothing", "everything", "someone", "something", "tonight", "yesterday", "tomorrow",
            "why", "what", "when", "where", "who", "how", "will", "just", "like", "your", "our",
        )
    }
}
