package de.wikaar.wikarradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Station logos of the AMG Radio holding (Ретро Хит, Русский Рок, Русская Волна, Remix FM, …),
 * many of which have no logo in Radio Browser. amgradio.ru serves all its stations as one JSON
 * (`/?live=1`) with name, logo, current track and cover.
 */
object AmgRadio {
    data class Station(val key: String, val name: String, val logo: String, val track: String, val cover: String)

    private const val LIVE_URL = "https://amgradio.ru/?live=1"
    private const val LIST_TTL_MS = 6 * 60 * 60 * 1000L
    private val mutex = Mutex()
    private var cached: List<Station> = emptyList()
    private var cachedAt = 0L

    /** Cheap check before any network: stream, website or tags point to AMG. */
    fun looksLikeAmg(station: RadioStation): Boolean {
        val text = "${station.streamUrl} ${station.homepage}".lowercase()
        return "volna.top" in text || "amgradio" in text || "amg-radio" in text ||
            station.tagList.any { it.equals("amg", true) || it.contains("amg radio", true) }
    }

    /** Logo for an AMG station, or null when it is not one (or amgradio.ru is unreachable). */
    suspend fun logo(station: RadioStation): String? {
        if (!looksLikeAmg(station)) return null
        return match(station, stations(LIST_TTL_MS))?.logo?.takeIf { it.startsWith("http", true) }
    }

    /** Fresh entry (current track and cover) for an AMG station; data at most [LIVE_TTL_MS] old. */
    suspend fun live(station: RadioStation): Station? {
        if (!looksLikeAmg(station)) return null
        return match(station, stations(LIVE_TTL_MS))
    }

    /** True when two "Artist - Title" texts name the same song, ignoring case and punctuation. Pure. */
    fun sameTrack(a: String?, b: String?): Boolean {
        val x = norm(a.orEmpty())
        val y = norm(b.orEmpty())
        if (x.length < 4 || y.length < 4) return false
        return x == y || x in y || y in x
    }

    private const val LIVE_TTL_MS = 10_000L

    private suspend fun stations(maxAgeMs: Long): List<Station> = mutex.withLock {
        val now = System.currentTimeMillis()
        if (cached.isNotEmpty() && now - cachedAt < maxAgeMs) return cached
        val fresh = withContext(Dispatchers.IO) { runCatching { parse(download()) }.getOrDefault(emptyList()) }
        if (fresh.isNotEmpty()) { cached = fresh; cachedAt = now }
        cached
    }

    private fun download(): String {
        val conn = URL(LIVE_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 10000
        conn.setRequestProperty("Accept", "application/json")
        return try { conn.inputStream.bufferedReader().use { it.readText() } } finally { conn.disconnect() }
    }

    /** Parses the `/?live=1` JSON. Pure, unit tested. */
    fun parse(json: String): List<Station> {
        val stations = JSONObject(json).optJSONObject("stations") ?: return emptyList()
        return stations.keys().asSequence().mapNotNull { key ->
            val o = stations.optJSONObject(key) ?: return@mapNotNull null
            Station(key, o.optString("name"), o.optString("logo"), o.optString("track"), o.optString("cover"))
        }.toList()
    }

    private fun norm(s: String) = s.lowercase().replace('ё', 'е').filter { it.isLetterOrDigit() }

    /**
     * Finds [station] in the AMG list: first by the stream address (retro.volna.top/Retro → "retro"),
     * then by the longest AMG name contained in the catalog name ("RUSSIAN ROCK - РУССКИЙ РОК - AMG RADIO"
     * → "Русский Рок"; "Remix FM Белорецк" beats "Remix FM"). Pure, unit tested.
     */
    fun match(station: RadioStation, list: List<Station>): Station? {
        if (list.isEmpty()) return null
        val uri = runCatching { URI(station.streamUrl.trim()) }.getOrNull()
        val streamWords = buildList {
            uri?.host?.lowercase()?.split('.')?.firstOrNull()?.let(::add)
            uri?.path?.split('/')?.lastOrNull { it.isNotBlank() }?.lowercase()?.substringBefore('.')?.let(::add)
        }
        list.firstOrNull { it.key.lowercase() in streamWords }?.let { return it }
        val name = norm(station.name)
        return list.filter { norm(it.name).length >= 3 && norm(it.name) in name }.maxByOrNull { norm(it.name).length }
    }
}
