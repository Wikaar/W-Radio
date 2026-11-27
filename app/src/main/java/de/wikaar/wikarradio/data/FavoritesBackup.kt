package de.wikaar.wikarradio.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Favorites as a portable JSON file (export before reinstalling, import on another phone).
 * Pure, unit tested.
 */
object FavoritesBackup {
    private const val FORMAT = "wikar-radio-favorites"
    private const val VERSION = 1
    const val FILE_NAME = "wikar-radio-favorites.json"

    fun toJson(stations: List<RadioStation>, exportedAt: Long = System.currentTimeMillis()): String {
        val list = JSONArray()
        stations.forEach { s ->
            list.put(
                JSONObject()
                    .put("id", s.id).put("name", s.name).put("country", s.country).put("tags", s.tags)
                    .put("streamUrl", s.streamUrl).put("favicon", s.favicon).put("countryCode", s.countryCode)
                    .put("state", s.state).put("bitrate", s.bitrate).put("codec", s.codec)
                    .put("homepage", s.homepage).put("hls", s.hls)
            )
        }
        return JSONObject()
            .put("format", FORMAT).put("version", VERSION).put("exportedAt", exportedAt)
            .put("favorites", list)
            .toString(2)
    }

    /** Stations from a backup file; throws [IllegalArgumentException] if it is not one. */
    fun fromJson(text: String): List<RadioStation> {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: throw IllegalArgumentException("not json")
        val list = root.optJSONArray("favorites") ?: throw IllegalArgumentException("no favorites")
        return (0 until list.length()).mapNotNull { i ->
            val o = list.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val url = o.optString("streamUrl").trim()
            if (id.isEmpty() || !url.startsWith("http", ignoreCase = true)) return@mapNotNull null
            RadioStation(
                id = id, name = o.optString("name").ifBlank { url }, country = o.optString("country"),
                tags = o.optString("tags"), streamUrl = url, favicon = o.optString("favicon"),
                countryCode = o.optString("countryCode"), state = o.optString("state"),
                bitrate = o.optInt("bitrate"), codec = o.optString("codec"),
                homepage = o.optString("homepage"), hls = o.optBoolean("hls")
            )
        }.distinctBy { it.id }
    }
}
