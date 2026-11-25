package de.wikaar.wikarradio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL
import java.net.URLEncoder

class RadioRepository {
    suspend fun popularStations(): List<RadioStation> = withContext(Dispatchers.IO) {
        val endpoint = "https://de1.api.radio-browser.info/json/stations/search?limit=60&order=clickcount&reverse=true&hidebroken=true"
        val json = URL(endpoint).openConnection().apply {
            connectTimeout = 10000; readTimeout = 15000
            setRequestProperty("User-Agent", "WikarRadio/0.1")
        }.getInputStream().bufferedReader().use { it.readText() }
        parse(JSONArray(json))
    }

    suspend fun search(query: String): List<RadioStation> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val endpoint = "https://de1.api.radio-browser.info/json/stations/search?name=$encoded&limit=60&hidebroken=true"
        val json = URL(endpoint).openConnection().apply {
            connectTimeout = 10000; readTimeout = 15000
            setRequestProperty("User-Agent", "WikarRadio/0.1")
        }.getInputStream().bufferedReader().use { it.readText() }
        parse(JSONArray(json))
    }

    private fun parse(array: JSONArray): List<RadioStation> = buildList {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val https = item.optString("url").takeIf { it.startsWith("https://", true) }
            val http = item.optString("url").takeIf { it.startsWith("http://", true) }
            val stream = https ?: http ?: continue
            add(RadioStation(item.optString("stationuuid"),
                item.optString("name").ifBlank { "Unknown station" },
                item.optString("country"), item.optString("tags"), stream, item.optString("favicon")))
        }
    }
}
