package de.wikaar.wikarradio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class RadioRepository {
    suspend fun popularStations(): List<RadioStation> =
        fetch("limit=60&order=clickcount&reverse=true&hidebroken=true")

    suspend fun search(query: String): List<RadioStation> =
        fetch("name=${URLEncoder.encode(query, "UTF-8")}&limit=60&hidebroken=true")

    /** Tries several Radio Browser mirrors so the catalog still loads when one server is down. */
    private suspend fun fetch(params: String): List<RadioStation> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (host in HOSTS) {
            try {
                return@withContext parse(JSONArray(download("https://$host/json/stations/search?$params")))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Radio Browser is not reachable")
    }

    private fun download(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(array: JSONArray): List<RadioStation> = buildList {
        val seen = HashSet<String>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("stationuuid")
            if (id.isBlank() || !seen.add(id)) continue
            // url_resolved is the direct audio stream; url is often a .pls/.m3u playlist ExoPlayer can't open.
            val candidates = listOf(item.optString("url_resolved"), item.optString("url"))
                .map { it.trim() }
                .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            val stream = candidates.firstOrNull() ?: continue
            add(
                RadioStation(
                    id,
                    item.optString("name").trim().ifBlank { "Unknown station" },
                    item.optString("country"), item.optString("tags"), stream, item.optString("favicon")
                )
            )
        }
    }

    companion object {
        private const val USER_AGENT = "WikarRadio/0.4.1"
        private val HOSTS = listOf(
            "de1.api.radio-browser.info",
            "de2.api.radio-browser.info",
            "fi1.api.radio-browser.info",
            "all.api.radio-browser.info"
        )
    }
}
