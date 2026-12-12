package com.theveloper.pixelplay.data.language

/**
 * Supported song languages for detection, preference matching, search, recommendations, and autoplay.
 * Kept independent from [com.theveloper.pixelplay.data.preferences.AppLanguage] (UI language).
 */
enum class SongLanguage(
    val displayName: String,
    val isoCode: String,
    val isSelectablePreference: Boolean = true,
) {
    TAMIL("Tamil", "ta"),
    ENGLISH("English", "en"),
    HINDI("Hindi", "hi"),
    TELUGU("Telugu", "te"),
    MALAYALAM("Malayalam", "ml"),
    KANNADA("Kannada", "kn"),
    PUNJABI("Punjabi", "pa"),
    BENGALI("Bengali", "bn"),
    MARATHI("Marathi", "mr"),
    GUJARATI("Gujarati", "gu"),
    URDU("Urdu", "ur"),
    KOREAN("Korean", "ko"),
    JAPANESE("Japanese", "ja"),
    OTHER("Other", "und", isSelectablePreference = false),
    INSTRUMENTAL("Instrumental", "zxx", isSelectablePreference = false),
    UNKNOWN("Unknown", "und", isSelectablePreference = false);

    companion object {
        val selectableLanguages: List<SongLanguage> = entries.filter { it.isSelectablePreference }

        /**
         * Maps a stored preference string (including legacy names like "Spanish", "French",
         * "German", "Arabic") to [SongLanguage].
         */
        fun fromPreferenceName(name: String?): SongLanguage? {
            val normalized = name?.trim()?.lowercase() ?: return null
            if (normalized.isBlank()) return null
            return entries.firstOrNull {
                it.displayName.lowercase() == normalized || it.isoCode == normalized
            } ?: when (normalized) {
                "spanish", "french", "german", "arabic", "chinese", "russian", "portuguese", "italian" -> OTHER
                else -> null
            }
        }

        fun fromPreferenceSet(names: Set<String>): Set<SongLanguage> =
            names.mapNotNullTo(linkedSetOf(), ::fromPreferenceName)
    }
}

/**
 * Result of automatic song language classification.
 */
data class DetectedSongLanguage(
    val primary: SongLanguage,
    val secondary: SongLanguage? = null,
    val confidence: Float = 0f,
    val isMultilingual: Boolean = false,
    val isInstrumental: Boolean = false,
    val otherLanguageName: String? = null,
) {
    fun matches(language: SongLanguage): Boolean =
        primary == language || (isMultilingual && secondary == language)

    fun matchesAny(preferred: Set<SongLanguage>): Boolean {
        if (preferred.isEmpty()) return true
        return primary in preferred || (isMultilingual && secondary != null && secondary in preferred)
    }

    fun matchWeight(preferred: Set<SongLanguage>): Float {
        if (preferred.isEmpty()) return 0f
        return when {
            primary in preferred -> confidence.coerceIn(0.4f, 1.0f)
            isMultilingual && secondary != null && secondary in preferred -> (confidence * 0.65f).coerceIn(0.25f, 0.7f)
            else -> 0f
        }
    }
}
