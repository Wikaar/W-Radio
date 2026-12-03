package de.wikaar.wikarradio.data

import org.json.JSONObject

/** A published GitHub release that carries an installable APK. */
data class UpdateInfo(
    val version: String,
    val tag: String,
    val apkUrl: String,
    val apkSize: Long,
    val notes: String,
    val pageUrl: String
)

object AppVersion {
    /** "v1.5.10" → [1, 5, 10]; anything after the numeric part (e.g. "-beta") is ignored. */
    fun parts(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .takeWhile { it.isDigit() || it == '.' }
            .split('.').filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }

    /** True if [remote] is a strictly higher version than [current]. */
    fun isNewer(remote: String, current: String): Boolean {
        val a = parts(remote)
        val b = parts(current)
        if (a.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

object ReleaseParser {
    /** Parses GitHub's `releases/latest` JSON; null if it is a draft/pre-release or has no APK. */
    fun parse(json: String): UpdateInfo? {
        val o = JSONObject(json)
        if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null
        val tag = o.optString("tag_name").trim()
        if (tag.isEmpty()) return null
        val assets = o.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name")
            val url = a.optString("browser_download_url")
            if (!name.endsWith(".apk", ignoreCase = true) || !url.startsWith("https://")) continue
            return UpdateInfo(
                version = tag.removePrefix("v").removePrefix("V"),
                tag = tag,
                apkUrl = url,
                apkSize = a.optLong("size", -1L),
                notes = o.optString("body"),
                pageUrl = o.optString("html_url")
            )
        }
        return null
    }

    /**
     * Release notes are written Russian first, then an "### EN" section. Picks the Russian part for
     * Russian, the English part otherwise, and turns the markdown into plain lines.
     */
    fun notesFor(body: String, language: String): String {
        val text = body.replace("\r\n", "\n")
        val split = Regex("(?m)^#{1,6}\\s*EN\\s*$").find(text)
        val part = when {
            split == null -> text
            language.startsWith("ru") -> text.substring(0, split.range.first)
            else -> text.substring(split.range.last + 1)
        }
        return part.lines()
            .map { it.trim() }
            .filterNot { it.startsWith("#") }
            .map { if (it.startsWith("- ") || it.startsWith("* ")) "• " + it.substring(2) else it }
            .map { it.replace("**", "").replace("`", "") }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
