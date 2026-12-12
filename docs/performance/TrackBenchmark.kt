internal fun original(title: String, artist: String): String {
    fun normalize(value: String): String = value
        .lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace(Regex("\\[[^]]*]"), " ")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    val leadArtist = artist.substringBefore(",").substringBefore("&").trim()
    return normalize(title) + "|" + normalize(leadArtist)
}

private val PARENTHESIZED = Regex("\\([^)]*\\)")
private val BRACKETED = Regex("\\[[^]]*]")
private val TRACK_PUNCTUATION = Regex("[^\\p{L}\\p{N} ]")
private val WHITESPACE = Regex("\\s+")
private val NON_ALPHANUMERIC = Regex("[^\\p{L}\\p{N}]+")

/**
 * Normalized identity of a recording. The same song is routinely published under several video
 * ids (album, single, topic channel, regional re-upload) and YouTube Music treats those as
 * different items. Grouping by this key is what stops "the same song again" from appearing in
 * Quick Picks, Recommended for you and charts.
 */
internal fun trackKeyOf(title: String, artist: String): String {
    fun normalize(value: String): String = value
        .lowercase()
        .replace(PARENTHESIZED, " ")
        .replace(BRACKETED, " ")
        .replace(TRACK_PUNCTUATION, " ")
        .replace(WHITESPACE, " ")
        .trim()

    val leadArtist = artist.substringBefore(",").substringBefore("&").trim()
    return normalize(title) + "|" + normalize(leadArtist)
}


fun main() {
    val songs = List(1000) { "Song $it (Live) [2025] தமிழ்!" to "Artist $it & Another, Guest" }
    val old = mutableListOf<Double>()
    val new = mutableListOf<Double>()
    var sum = 0
    repeat(30) { iteration ->
        for (version in listOf(iteration % 2, 1 - iteration % 2)) {
            val start = System.nanoTime()
            val result = if (version == 0) songs.map { original(it.first, it.second) }
                else songs.map { trackKeyOf(it.first, it.second) }
            val elapsed = (System.nanoTime() - start) / 1e6
            sum += result.hashCode()
            if (iteration >= 10) (if (version == 0) old else new).add(elapsed)
        }
    }
    check(songs.all { original(it.first,it.second)==trackKeyOf(it.first,it.second) })
    for (times in listOf(old,new)) println(times.sorted().slice(9..10).average())
    println(sum)
}
