package de.wikaar.wikarradio

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class RadioPlaybackService : MediaLibraryService() {
    private var librarySession: MediaLibrarySession? = null
    private val libraryExecutor = Executors.newSingleThreadExecutor()
    private val favoritesDatabase by lazy { FavoritesDatabase.get(this) }
    private val repository = RadioRepository()

    // Only touched from libraryExecutor (single thread), so no extra locking is needed.
    private var popularCache: List<RadioStation>? = null
    private var popularCacheTime = 0L

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true
            )
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val station = mediaItem?.toRadioStation() ?: return
                    LastStation.save(this@RadioPlaybackService, station)
                    RadioWidgetProvider.updateAll(this@RadioPlaybackService)
                }
            })
        }
        librarySession = MediaLibrarySession.Builder(this, player, LibraryCallback()).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    private fun folder(id: String, title: String): MediaItem =
        MediaItem.Builder().setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder().setTitle(title)
                    .setIsBrowsable(true).setIsPlayable(false).build()
            ).build()

    private fun folderTitle(id: String): String = when (id) {
        FAVORITES -> tr("favorites", appLanguage(this))
        POPULAR -> tr("popular", appLanguage(this))
        else -> "Wikar Radio"
    }

    // --- data access, always called on libraryExecutor ---

    private fun favorites(): List<RadioStation> = runBlocking {
        favoritesDatabase.favoritesDao().observeAll().first().map { it.toRadioStation() }
    }

    private fun popular(): List<RadioStation> {
        val cached = popularCache
        if (cached != null && System.currentTimeMillis() - popularCacheTime < CACHE_MS) return cached
        val fresh = runBlocking { repository.popularStations() }
        popularCache = fresh
        popularCacheTime = System.currentTimeMillis()
        return fresh
    }

    private fun stationsFor(parentId: String): List<RadioStation> = when (parentId) {
        FAVORITES -> favorites()
        POPULAR -> popular()
        else -> emptyList()
    }

    /** Finds a station without hitting the network if it is already known locally. */
    private fun findStation(mediaId: String): RadioStation? =
        favorites().firstOrNull { it.id == mediaId }
            ?: popularCache?.firstOrNull { it.id == mediaId }
            ?: LastStation.load(this)?.takeIf { it.id == mediaId }
            ?: runCatching { popular() }.getOrNull()?.firstOrNull { it.id == mediaId }

    /** Controllers from other processes (Android Auto) send only mediaId/RequestMetadata, not the URI. */
    private fun resolve(item: MediaItem): MediaItem {
        if (item.localConfiguration != null) return item
        item.requestMetadata.mediaUri?.let { uri -> return item.buildUpon().setUri(uri).build() }
        return findStation(item.mediaId)?.toMediaItem() ?: item
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT, folderTitle(ROOT)), params))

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
                        ROOT -> listOf(folder(FAVORITES, folderTitle(FAVORITES)), folder(POPULAR, folderTitle(POPULAR)))
                        else -> stationsFor(parentId).map { it.toMediaItem() }
                    }
                    // Long arithmetic: page * pageSize can overflow Int (e.g. pageSize = Int.MAX_VALUE).
                    val from = page.toLong() * pageSize.toLong()
                    val start = from.coerceIn(0L, items.size.toLong()).toInt()
                    val end = (from + pageSize.toLong()).coerceIn(start.toLong(), items.size.toLong()).toInt()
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
                        ROOT, FAVORITES, POPULAR -> folder(mediaId, folderTitle(mediaId))
                        else -> findStation(mediaId)?.toMediaItem()
                    }
                    if (item == null) future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                    else future.set(LibraryResult.ofItem(item, null))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_UNKNOWN))
                }
            }
            return future
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val future = SettableFuture.create<MutableList<MediaItem>>()
            libraryExecutor.execute {
                try {
                    future.set(mediaItems.map { resolve(it) }.toMutableList())
                } catch (e: Exception) {
                    future.setException(e)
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

    private companion object {
        const val ROOT = "root"
        const val FAVORITES = "favorites"
        const val POPULAR = "popular"
        const val CACHE_MS = 10 * 60 * 1000L
    }
}
