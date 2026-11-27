package de.wikaar.wikarradio.data

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes

data class RadioStation(
    val id: String,
    val name: String,
    val country: String,
    val tags: String,
    val streamUrl: String,
    val favicon: String,
    val countryCode: String = "",
    val state: String = "",
    val bitrate: Int = 0,
    val codec: String = "",
    val homepage: String = "",
    val hls: Boolean = false
) {
    /** HLS is flagged by the catalog; for saved stations fall back to the URL. */
    val isHls: Boolean get() = hls || streamUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

    /** Logo candidates: catalog favicon, then icons from the station's own website. */
    val logoCandidates: List<String>
        get() {
            val list = mutableListOf<String>()
            favicon.takeIf { it.startsWith("http", true) }?.let(list::add)
            val host = runCatching { java.net.URI(homepage.trim()).host }.getOrNull()
            if (homepage.startsWith("http", true) && !host.isNullOrBlank()) {
                list += "https://$host/apple-touch-icon.png"
                list += "https://$host/favicon.ico"
            }
            return list.distinct()
        }

    val tagList: List<String>
        get() = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    val isHttps: Boolean get() = streamUrl.startsWith("https://", ignoreCase = true)

    /** "Berlin · Germany" style line; only real values, nothing invented. */
    fun locationLine(countryName: String = country): String =
        listOf(state, countryName).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" · ")
}

private const val EXTRA_TAGS = "de.wikaar.wikarradio.tags"
private const val EXTRA_CODE = "de.wikaar.wikarradio.countryCode"
private const val EXTRA_STATE = "de.wikaar.wikarradio.state"
private const val EXTRA_BITRATE = "de.wikaar.wikarradio.bitrate"
private const val EXTRA_CODEC = "de.wikaar.wikarradio.codec"
private const val EXTRA_HOMEPAGE = "de.wikaar.wikarradio.homepage"
private const val EXTRA_HLS = "de.wikaar.wikarradio.hls"

/**
 * Builds a playable item. The stream address is also stored in RequestMetadata, because
 * MediaItem.localConfiguration (the URI) is not passed to the session from other processes
 * such as Android Auto.
 */
fun RadioStation.toMediaItem(): MediaItem {
    val uri = Uri.parse(streamUrl)
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setMimeType(if (isHls) MimeTypes.APPLICATION_M3U8 else null)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(name)
                .setStation(name)
                .setArtist(locationLine())
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .setArtworkUri(favicon.takeIf { it.startsWith("http", true) }?.let(Uri::parse))
                .setExtras(Bundle().apply {
                    putString(EXTRA_TAGS, tags)
                    putString(EXTRA_CODE, countryCode)
                    putString(EXTRA_STATE, state)
                    putInt(EXTRA_BITRATE, bitrate)
                    putString(EXTRA_CODEC, codec)
                    putString(EXTRA_HOMEPAGE, homepage)
                    putString("country", country)
                    putBoolean(EXTRA_HLS, hls)
                })
                .build()
        )
        .build()
}

fun MediaItem.toRadioStation(): RadioStation? {
    val uri = (localConfiguration?.uri ?: requestMetadata.mediaUri)?.toString() ?: return null
    if (mediaId.isBlank()) return null
    val md = mediaMetadata
    val extras = md.extras
    return RadioStation(
        id = mediaId,
        name = md.title?.toString().orEmpty(),
        country = extras?.getString("country") ?: md.artist?.toString().orEmpty(),
        tags = extras?.getString(EXTRA_TAGS).orEmpty(),
        streamUrl = uri,
        favicon = md.artworkUri?.toString().orEmpty(),
        countryCode = extras?.getString(EXTRA_CODE).orEmpty(),
        state = extras?.getString(EXTRA_STATE).orEmpty(),
        bitrate = extras?.getInt(EXTRA_BITRATE) ?: 0,
        codec = extras?.getString(EXTRA_CODEC).orEmpty(),
        homepage = extras?.getString(EXTRA_HOMEPAGE).orEmpty(),
        hls = extras?.getBoolean(EXTRA_HLS) ?: false
    )
}

/** Last played station, restored after a restart and used by the widget. */
object LastStation {
    private const val PREFS = "wikar-radio-last-station"

    fun save(context: Context, s: RadioStation) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("id", s.id).putString("name", s.name).putString("country", s.country)
            .putString("tags", s.tags).putString("url", s.streamUrl).putString("favicon", s.favicon)
            .putString("countryCode", s.countryCode).putString("state", s.state)
            .putInt("bitrate", s.bitrate).putString("codec", s.codec).putString("homepage", s.homepage).putBoolean("hls", s.hls)
            .remove("track")
            .apply()
    }

    /** Current track of the last station for the widget; null clears it. Returns true if it changed. */
    fun saveTrack(context: Context, track: String?): Boolean {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getString("track", null) == track) return false
        p.edit().putString("track", track).apply()
        return true
    }

    fun track(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("track", null)

    fun load(context: Context): RadioStation? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = p.getString("id", null) ?: return null
        val url = p.getString("url", null) ?: return null
        return RadioStation(
            id, p.getString("name", "").orEmpty(), p.getString("country", "").orEmpty(),
            p.getString("tags", "").orEmpty(), url, p.getString("favicon", "").orEmpty(),
            p.getString("countryCode", "").orEmpty(), p.getString("state", "").orEmpty(),
            p.getInt("bitrate", 0), p.getString("codec", "").orEmpty(), p.getString("homepage", "").orEmpty(),
            p.getBoolean("hls", false)
        )
    }
}
