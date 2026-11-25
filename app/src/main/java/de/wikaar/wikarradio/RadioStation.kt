package de.wikaar.wikarradio

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class RadioStation(
    val id: String, val name: String, val country: String,
    val tags: String, val streamUrl: String, val favicon: String
)

private const val EXTRA_TAGS = "de.wikaar.wikarradio.tags"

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
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(name)
                .setArtist(country)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setArtworkUri(favicon.takeIf { it.startsWith("http", true) }?.let(Uri::parse))
                .setExtras(Bundle().apply { putString(EXTRA_TAGS, tags) })
                .build()
        )
        .build()
}

fun MediaItem.toRadioStation(): RadioStation? {
    val uri = (localConfiguration?.uri ?: requestMetadata.mediaUri)?.toString() ?: return null
    if (mediaId.isBlank()) return null
    val md = mediaMetadata
    return RadioStation(
        mediaId,
        md.title?.toString().orEmpty(),
        md.artist?.toString().orEmpty(),
        md.extras?.getString(EXTRA_TAGS).orEmpty(),
        uri,
        md.artworkUri?.toString().orEmpty()
    )
}

/** Last played station, used by the widget when the player has nothing loaded. */
object LastStation {
    private const val PREFS = "wikar-radio-last-station"

    fun save(context: Context, s: RadioStation) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("id", s.id).putString("name", s.name).putString("country", s.country)
            .putString("tags", s.tags).putString("url", s.streamUrl).putString("favicon", s.favicon)
            .apply()
    }

    fun load(context: Context): RadioStation? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = p.getString("id", null) ?: return null
        val url = p.getString("url", null) ?: return null
        return RadioStation(
            id, p.getString("name", "").orEmpty(), p.getString("country", "").orEmpty(),
            p.getString("tags", "").orEmpty(), url, p.getString("favicon", "").orEmpty()
        )
    }
}
