package de.wikaar.wikarradio.playback

/**
 * "Now playing" text sent by a station inside its stream (ICY StreamTitle, HLS ID3 frames).
 * Many stations send nothing, an empty "-", their own name or a URL instead of a song;
 * all of that is dropped so the UI falls back to the station. Pure Kotlin, unit tested.
 */
object TrackInfo {
    /** MediaMetadata extra with the current song's cover URL (AMG stations), set by the service. */
    const val EXTRA_COVER = "de.wikaar.wikarradio.cover"

    private val junk = setOf(
        "unknown", "unknown - unknown", "unknown artist", "untitled", "no title", "none", "null", "n/a", "na",
        "live", "on air", "onair", "stream", "radio", "advert", "advertisement", "werbung", "реклама",
        "adbreak", "ad break", "commercial", "-", "--"
    )
    private val separators = charArrayOf(' ', '-', '–', '—', '|', '·', '/', '*', '_', '~', ':')
    private val whitespace = Regex("\\s+")

    /** Cleaned track line, or null when [raw] is not worth showing. */
    fun clean(raw: CharSequence?, stationName: String?): String? {
        val s = raw?.toString()?.replace(whitespace, " ")?.trim(*separators) ?: return null
        if (s.length < 2 || s.none { it.isLetter() }) return null
        val lower = s.lowercase()
        if (lower in junk) return null
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) return null
        val station = stationName?.replace(whitespace, " ")?.trim().orEmpty()
        if (station.isNotEmpty() && lower == station.lowercase()) return null
        return s.replace(" - ", " – ")
    }

    /**
     * Track from the player's live metadata. Media3 writes the ICY StreamTitle into the title
     * (replacing the station name) and HLS ID3 artist/title into artist/title; values equal to the
     * station's own item metadata are not live and are ignored.
     */
    fun fromPlayer(liveTitle: CharSequence?, liveArtist: CharSequence?, stationName: String?, itemArtist: CharSequence?): String? {
        val title = liveTitle?.toString()?.takeUnless { it.trim().equals(stationName?.trim(), ignoreCase = true) }
        val artist = liveArtist?.toString()?.takeUnless { it == itemArtist?.toString() }
        val cleanTitle = clean(title, stationName) ?: return null
        val cleanArtist = clean(artist, stationName)
        return if (cleanArtist != null && !cleanTitle.contains(cleanArtist, ignoreCase = true)) "$cleanArtist – $cleanTitle" else cleanTitle
    }
}
