package com.theveloper.pixelplay.data.language

import java.text.Normalizer

/**
 * Transliteration-aware and typo-tolerant text matcher for Tanglish, Hinglish,
 * regional Latin transliterations, and minor spelling mistakes in music search.
 */
object SearchFuzzyMatcher {

    private val NON_ALNUM = Regex("[^\\p{L}\\p{N}]+")
    private val DERIVATIVE_KEYWORDS = listOf(
        "remix", "cover", "karaoke", "8d", "slowed", "reverb",
        "mashup", "nightcore", "sped up", "instrumental", "lofi", "lo-fi"
    )

    fun normalizePhonetic(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch.lowercaseChar())
            }
        }
        var text = sb.toString()
            .replace("aa", "a")
            .replace("ee", "i")
            .replace("oo", "u")
            .replace("zh", "l")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("bh", "b")
            .replace("gh", "g")
            .replace("kh", "k")
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("ck", "k")
            .replace('y', 'i')
        // Collapse consecutive identical characters (e.g. "kanna" -> "kana", "vaathi" -> "vati").
        val collapsed = StringBuilder(text.length)
        var prev = '\u0000'
        for (c in text) {
            if (c != prev || c.isDigit()) {
                collapsed.append(c)
                prev = c
            }
        }
        return collapsed.toString()
    }

    fun tokensMatchFuzzy(queryToken: String, candidateTokens: List<String>, candidateJoined: String): Boolean {
        if (queryToken.isBlank()) return true
        if (candidateJoined.contains(queryToken)) return true
        val pq = normalizePhonetic(queryToken)
        if (pq.length >= 3 && normalizePhonetic(candidateJoined).contains(pq)) return true
        val maxDist = when {
            queryToken.length >= 7 -> 2
            queryToken.length >= 4 -> 1
            else -> 0
        }
        if (maxDist == 0) return false
        for (cand in candidateTokens) {
            if (cand.length < 3) continue
            if (kotlin.math.abs(cand.length - queryToken.length) <= maxDist &&
                levenshtein(queryToken, cand, maxDist) <= maxDist
            ) {
                return true
            }
            val pc = normalizePhonetic(cand)
            if (pq.length >= 4 && pc.length >= 3 &&
                kotlin.math.abs(pc.length - pq.length) <= maxDist &&
                levenshtein(pq, pc, maxDist) <= maxDist
            ) {
                return true
            }
        }
        return false
    }

    fun isUnrequestedDerivative(title: String, query: String): Boolean {
        val lowerTitle = title.lowercase()
        val lowerQuery = query.lowercase()
        if (DERIVATIVE_KEYWORDS.any { lowerQuery.contains(it) }) return false
        return DERIVATIVE_KEYWORDS.any { lowerTitle.contains(it) }
    }

    fun tokenizeNormalized(text: String): List<String> =
        text.lowercase().split(NON_ALNUM).filter { it.length > 1 }

    internal fun levenshtein(a: String, b: String, maxDistance: Int): Int {
        val m = a.length
        val n = b.length
        if (kotlin.math.abs(m - n) > maxDistance) return maxDistance + 1
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val ca = a[i - 1]
            for (j in 1..n) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }
}
