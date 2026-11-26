package de.wikaar.wikarradio.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Filter for /json/stations/search. Null fields are not sent. */
data class StationQuery(
    val name: String? = null,
    val tag: String? = null,
    val countryCode: String? = null,
    val state: String? = null,
    val order: String = "clickcount"
)

/** Thin HTTP client for Radio Browser with mirror fallback. */
class RadioBrowserApi(private val userAgent: String) {
    @Volatile private var preferredHost = 0

    suspend fun stations(query: StationQuery, offset: Int, limit: Int): List<RadioStation> {
        val params = buildList {
            query.name?.takeIf { it.isNotBlank() }?.let { add("name" to it.trim()) }
            query.tag?.takeIf { it.isNotBlank() }?.let { add("tag" to it.trim()) }
            query.countryCode?.takeIf { it.isNotBlank() }?.let { add("countrycode" to it.trim()) }
            query.state?.takeIf { it.isNotBlank() }?.let { add("state" to it.trim()); add("stateExact" to "true") }
            add("order" to query.order)
            add("reverse" to "true")
            add("hidebroken" to "true")
            add("offset" to offset.coerceAtLeast(0).toString())
            add("limit" to limit.coerceIn(1, 200).toString())
        }
        return RadioBrowserParser.parseStations(get("/json/stations/search", params))
    }

    /** Play report (Radio Browser API etiquette); the answer is not needed. */
    suspend fun click(stationId: String) {
        if (stationId.isNotBlank()) get("/json/url/${encodePath(stationId)}", emptyList())
    }

    suspend fun countries(): List<CountryInfo> =
        RadioBrowserParser.parseCountries(get("/json/countries", listOf("hidebroken" to "true")))

    suspend fun regions(countryName: String): List<RegionInfo> =
        RadioBrowserParser.parseRegions(
            get("/json/states/${encodePath(countryName)}/", listOf("hidebroken" to "true", "order" to "stationcount", "reverse" to "true")),
            countryName
        )

    private suspend fun get(path: String, params: List<Pair<String, String>>): String = withContext(Dispatchers.IO) {
        val query = params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
        val suffix = if (query.isEmpty()) "" else "?$query"
        var lastError: Exception? = null
        val start = preferredHost
        for (step in HOSTS.indices) {
            val index = (start + step) % HOSTS.size
            try {
                val body = download("https://${HOSTS[index]}$path$suffix")
                preferredHost = index
                return@withContext body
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
            connection.connectTimeout = 8000
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun encodePath(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    companion object {
        private val HOSTS = listOf(
            "de1.api.radio-browser.info",
            "de2.api.radio-browser.info",
            "fi1.api.radio-browser.info",
            "all.api.radio-browser.info"
        )
    }
}
