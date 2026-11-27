package de.wikaar.wikarradio.data

import android.os.Build
import de.wikaar.wikarradio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Logo from a station's own website, for stations without a logo in the catalog.
 * Reads the icons the page declares (apple-touch-icon, icon, og:image) instead of guessing
 * /favicon.ico, which many sites redirect to an HTML page.
 */
object SiteIcon {
    private val cache = ConcurrentHashMap<String, String>()
    private const val NONE = ""
    private const val MAX_HTML = 512 * 1024

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /** Best icon URL for [homepage], or null. Results (also misses) are cached for the session. */
    suspend fun find(homepage: String): String? {
        val page = homepage.trim()
        if (!page.startsWith("http", ignoreCase = true)) return null
        cache[page]?.let { return it.ifEmpty { null } }
        val found = withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(page)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}) WikarRadio/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body ?: return@use null
                    // Icons live in <head>: the first 512 KB are plenty.
                    val source = body.source()
                    source.request(MAX_HTML.toLong())
                    val html = source.buffer.readByteArray(minOf(source.buffer.size, MAX_HTML.toLong())).toString(Charsets.UTF_8)
                    candidates(html, response.request.url.toString()).firstOrNull()
                }
            }.getOrNull()
        }
        cache[page] = found ?: NONE
        return found
    }

    private val linkTag = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val metaTag = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
    private fun attr(tag: String, name: String): String? =
        Regex("\\b$name\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", RegexOption.IGNORE_CASE).find(tag)
            ?.let { m -> m.groupValues.drop(2).firstOrNull { it.isNotEmpty() } }
            ?.replace("&amp;", "&")?.trim()

    /** Icon URLs declared by [html], best first; resolved against [baseUrl]. Pure, unit tested. */
    fun candidates(html: String, baseUrl: String): List<String> {
        val head = html.substringBefore("</head>", html)
        val scored = mutableListOf<Pair<Int, String>>()
        for (match in linkTag.findAll(head)) {
            val tag = match.value
            val rel = attr(tag, "rel")?.lowercase() ?: continue
            val href = attr(tag, "href")?.takeIf { it.isNotEmpty() && !it.startsWith("data:", true) } ?: continue
            val size = attr(tag, "sizes")?.lowercase()?.substringBefore('x')?.toIntOrNull() ?: 0
            val svg = href.substringBefore('?').endsWith(".svg", true) || attr(tag, "type")?.contains("svg", true) == true
            val score = when {
                "apple-touch-icon" in rel -> 3000 + size.coerceAtLeast(180)
                rel.split(' ').contains("icon") && svg -> 2500
                rel.split(' ').contains("icon") -> if (size >= 64) 2000 + size else 500 + size
                else -> continue
            }
            scored += score to href
        }
        for (match in metaTag.findAll(head)) {
            val tag = match.value
            val key = (attr(tag, "property") ?: attr(tag, "name") ?: attr(tag, "itemprop"))?.lowercase() ?: continue
            val content = attr(tag, "content")?.takeIf { it.isNotEmpty() } ?: continue
            // og:image is often an article/track picture, so only a fallback.
            if (key == "og:image" || key == "image" || key == "msapplication-tileimage") scored += 100 to content
        }
        val base = runCatching { URI(baseUrl) }.getOrNull()
        return scored.sortedByDescending { it.first }.mapNotNull { (_, href) ->
            val absolute = when {
                href.startsWith("//") -> "${base?.scheme ?: "https"}:$href"
                href.startsWith("http", true) -> href
                base != null -> runCatching { base.resolve(href.replace(" ", "%20")).toString() }.getOrNull()
                else -> null
            }
            absolute?.takeIf { it.startsWith("http", true) }
        }.distinct()
    }
}
