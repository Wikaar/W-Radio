package de.wikaar.wikarradio.data

import org.json.JSONArray

data class CountryInfo(val code: String, val name: String, val stationCount: Int)

data class RegionInfo(val name: String, val stationCount: Int)

/** Pure JSON → model mapping for Radio Browser responses (unit tested). */
object RadioBrowserParser {
    private val PLAYLIST_EXTENSIONS = listOf(".pls", ".m3u", ".asx", ".xspf", ".ram")

    fun isPlaylist(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return PLAYLIST_EXTENSIONS.any { path.endsWith(it) }
    }

    /**
     * Picks the stream address: HTTPS first, direct streams before playlists,
     * url_resolved before url when everything else is equal. Returns null if nothing is usable.
     */
    fun chooseStream(urlResolved: String, url: String): String? {
        val candidates = listOf(urlResolved, url).map { it.trim() }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .distinct()
        if (candidates.isEmpty()) return null
        val direct = candidates.filterNot(::isPlaylist)
        return direct.firstOrNull { it.startsWith("https://", true) }
            ?: direct.firstOrNull()
            ?: candidates.first()
    }

    /** Makes logo URLs usable: "//host/logo.png" → https, blanks and non-web schemes dropped. */
    fun normalizeImageUrl(raw: String): String {
        val url = raw.trim()
        return when {
            url.startsWith("//") -> "https:$url"
            url.startsWith("http://", true) || url.startsWith("https://", true) -> url
            else -> ""
        }
    }

    fun parseStations(json: String): List<RadioStation> {
        val array = JSONArray(json)
        val seen = HashSet<String>()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("stationuuid").trim()
                if (id.isEmpty() || !seen.add(id)) continue
                val stream = chooseStream(item.optString("url_resolved"), item.optString("url")) ?: continue
                add(
                    RadioStation(
                        id = id,
                        name = item.optString("name").trim().ifEmpty { "Radio" },
                        country = item.optString("country").trim(),
                        tags = item.optString("tags").trim(),
                        streamUrl = stream,
                        favicon = normalizeImageUrl(item.optString("favicon")),
                        countryCode = item.optString("countrycode").trim().uppercase(),
                        state = item.optString("state").trim(),
                        bitrate = item.optInt("bitrate", 0).coerceAtLeast(0),
                        codec = item.optString("codec").trim().takeUnless { it.equals("UNKNOWN", true) }.orEmpty(),
                        homepage = item.optString("homepage").trim(),
                        hls = item.optInt("hls", 0) == 1 || item.optBoolean("hls", false)
                    )
                )
            }
        }
    }

    fun parseCountries(json: String): List<CountryInfo> {
        val array = JSONArray(json)
        val byCode = LinkedHashMap<String, CountryInfo>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val code = item.optString("iso_3166_1").trim().uppercase()
            val count = item.optInt("stationcount", 0)
            if (code.length != 2 || count <= 0) continue
            val existing = byCode[code]
            byCode[code] = CountryInfo(code, item.optString("name").trim(), count + (existing?.stationCount ?: 0))
        }
        return byCode.values.sortedByDescending { it.stationCount }
    }

    /** Regions of one country; the endpoint may return other countries' entries, so filter them. */
    fun parseRegions(json: String, countryName: String): List<RegionInfo> {
        val array = JSONArray(json)
        val byName = LinkedHashMap<String, Int>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (!item.optString("country").trim().equals(countryName.trim(), true)) continue
            val name = item.optString("name").trim()
            val count = item.optInt("stationcount", 0)
            if (name.isEmpty() || count <= 0) continue
            byName[name] = (byName[name] ?: 0) + count
        }
        return byName.map { RegionInfo(it.key, it.value) }.sortedByDescending { it.stationCount }
    }
}
