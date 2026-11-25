package de.wikaar.wikarradio

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class RadioPlaybackService : MediaLibraryService() {
    private var librarySession: MediaLibrarySession? = null
    private val libraryExecutor = Executors.newSingleThreadExecutor()
    private val favoritesDatabase by lazy { FavoritesDatabase.get(this) }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true
            )
            setHandleAudioBecomingNoisy(true)
        }
        librarySession = MediaLibrarySession.Builder(this, player, LibraryCallback()).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    private fun folder(id: String, title: String): MediaItem =
        MediaItem.Builder().setMediaId(id)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title)
                .setIsBrowsable(true).setIsPlayable(false).build()).build()

    private fun stationItem(station: RadioStation): MediaItem =
        MediaItem.Builder().setMediaId(station.id).setUri(station.streamUrl)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(station.name)
                .setArtist(station.country).setIsBrowsable(false).setIsPlayable(true)
                .setArtworkUri(station.favicon.takeIf { it.startsWith("http") }?.let(android.net.Uri::parse))
                .build()).build()

    private fun stationsFor(parentId: String): List<RadioStation> = runBlocking {
        withContext(Dispatchers.IO) {
            when (parentId) {
                "favorites" -> favoritesDatabase.favoritesDao().observeAll().first().map { it.toRadioStation() }
                "popular" -> RadioRepository().popularStations()
                else -> emptyList()
            }
        }
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = folder("root", "Wikar Radio")
            return SettableFuture.create<LibraryResult<MediaItem>>().also { it.set(LibraryResult.ofItem(root, params)) }
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            libraryExecutor.execute {
                try {
                    val items = when (parentId) {
                        "root" -> listOf(folder("favorites", "Favorites"), folder("popular", "Popular stations"))
                        else -> stationsFor(parentId).map(::stationItem)
                    }
                    val start = (page * pageSize).coerceAtMost(items.size)
                    val end = (start + pageSize).coerceAtMost(items.size)
                    future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items.subList(start, end)), params))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofItemList(ImmutableList.of(), params))
                }
            }
            return future
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val future = SettableFuture.create<LibraryResult<MediaItem>>()
            libraryExecutor.execute {
                try {
                    val item = when (mediaId) {
                        "root" -> folder("root", "Wikar Radio")
                        "favorites" -> folder("favorites", "Favorites")
                        "popular" -> folder("popular", "Popular stations")
                        else -> (stationsFor("favorites") + stationsFor("popular"))
                            .firstOrNull { it.id == mediaId }?.let(::stationItem)
                    }
                    if (item == null) future.set(LibraryResult.ofError(RESULT_ERROR_BAD_VALUE))
                    else future.set(LibraryResult.ofItem(item, null))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(RESULT_ERROR_UNKNOWN))
                }
            }
            return future
        }
    }

    override fun onDestroy() {
        librarySession?.run { player.release(); release() }
        librarySession = null
        libraryExecutor.shutdown()
        super.onDestroy()
    }
}
