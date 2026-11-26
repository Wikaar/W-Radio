package de.wikaar.wikarradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Quick reachability check of a stream (ranged GET, follows redirects incl. http→https). */
object StreamCheck {
    suspend fun responds(start: String): Boolean = withContext(Dispatchers.IO) {
        var address = start
        repeat(5) {
            val connection = try {
                URL(address).openConnection() as HttpURLConnection
            } catch (_: Exception) {
                return@withContext false
            }
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.requestMethod = "GET"
                connection.setRequestProperty("Range", "bytes=0-0")
                connection.setRequestProperty("Icy-MetaData", "0")
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) WikarRadio")
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: return@withContext false
                    address = URL(URL(address), location).toString()
                } else {
                    return@withContext code in 200..299 || code == 416
                }
            } catch (e: IOException) {
                // SHOUTcast v1 may answer with a non-standard "ICY 200 OK" status line.
                return@withContext e.message?.contains("ICY", true) == true
            } finally {
                connection.disconnect()
            }
        }
        false
    }
}
