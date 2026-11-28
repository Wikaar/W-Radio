package de.wikaar.wikarradio

import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.FlagSet
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import de.wikaar.wikarradio.data.Genre
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import de.wikaar.wikarradio.data.Geography
import de.wikaar.wikarradio.data.LastStation
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.StationQuery
import de.wikaar.wikarradio.data.toMediaItem
import de.wikaar.wikarradio.data.toRadioStation
import de.wikaar.wikarradio.data.AmgRadio
import de.wikaar.wikarradio.data.EqModel
import de.wikaar.wikarradio.data.EqualizerSettings
import de.wikaar.wikarradio.playback.TrackInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Background playback (Media3) and the Android Auto browse tree:
 * root → Favorites, Recently played, Popular, Countries → country → stations.
 */
@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaLibraryService() {
    private var librarySession: MediaLibrarySession? = null
    private val libraryExecutor = Executors.newSingleThreadExecutor()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var nowPlaying: NowPlayingPlayer? = null

    // --- equalizer (android.media.audiofx on the player's audio session) ---
    private val eqSettings by lazy { EqualizerSettings(this) }
    private var equalizer: Equalizer? = null
    private val eqListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> applyEqualizer() }

    private fun attachEqualizer(sessionId: Int) {
        equalizer?.release()
        equalizer = if (sessionId == C.AUDIO_SESSION_ID_UNSET) null else runCatching { Equalizer(0, sessionId) }.getOrNull()
        applyEqualizer()
    }

    private fun applyEqualizer() {
        val eq = equalizer ?: return
        val state = eqSettings.load()
        runCatching {
            if (state.enabled) {
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val centers = IntArray(bands) { eq.getCenterFreq(it.toShort()) }
                EqModel.deviceLevels(centers, state.gains, range[0].toInt(), range[1].toInt())
                    .forEachIndexed { i, level -> eq.setBandLevel(i.toShort(), level.toShort()) }
            }
            eq.enabled = state.enabled
        }
    }
    private val container get() = (application as WikarRadioApp).container

    // Only touched from libraryExecutor.
    private val knownStations = LinkedHashMap<String, RadioStation>()
    private val folders = HashMap<String, List<RadioStation>>()
    /** Station folder the car opened most recently: previous/next walk through that list. */
    private var lastFolder: String? = null

    override fun onCreate() {
        super.onCreate()
        // Many stations redirect http → https (or back); ExoPlayer refuses that unless allowed.
        // Some Icecast/SHOUTcast servers also reject unknown clients, so send a browser-like user agent.
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(STREAM_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(20_000)
        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(DefaultDataSource.Factory(this, httpFactory))
        val exoPlayer = ExoPlayer.Builder(this).setMediaSourceFactory(mediaSourceFactory).build()
        val player = NowPlayingPlayer(exoPlayer)
        nowPlaying = player
        exoPlayer.apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) = attachEqualizer(audioSessionId)

                override fun onMetadata(metadata: Metadata) {
                    val before = player.currentTrack()
                    player.onStreamMetadata(metadata)
                    val track = player.currentTrack()
                    updateWidgetTrack(track.takeIf { exoPlayer.playWhenReady })
                    if (track != null && track != before) loadCover(track)
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    updateWidgetTrack(player.currentTrack().takeIf { playWhenReady })
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    player.clearLive()
                    refreshFavoriteButton()
                    val station = mediaItem?.toRadioStation() ?: return
                    LastStation.save(this@RadioPlaybackService, station)
                    if (station.favicon.isBlank() && AmgRadio.looksLikeAmg(station)) {
                        serviceScope.launch {
                            val logo = AmgRadio.logo(station) ?: return@launch
                            withContext(Dispatchers.Main) { player.setArtwork(station.id, Uri.parse(logo)) }
                        }
                    }
                    RadioWidgetProvider.updateAll(this@RadioPlaybackService)
                    serviceScope.launch {
                        runCatching { container.database.stations().addRecent(station, System.currentTimeMillis()) }
                        // Radio Browser asks clients to report plays; it keeps popularity and stream checks current.
                        runCatching { container.stations.reportClick(station.id) }
                    }
                }
            })
        }
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        serviceScope.launch {
            container.database.stations().observeFavorites().collect { list ->
                favoriteIds = list.map { it.id }.toSet()
                withContext(Dispatchers.Main) { refreshFavoriteButton() }
            }
        }
        eqSettings.prefs.registerOnSharedPreferenceChangeListener(eqListener)
        attachEqualizer(exoPlayer.audioSessionId)
        librarySession = MediaLibrarySession.Builder(this, player, LibraryCallback())
            .setSessionActivity(openApp)
            .build()
    }

    private var coverJob: Job? = null

    /**
     * AMG stations publish the cover of the current song on amgradio.ru. Their list can lag the
     * stream by a few seconds, so it is re-checked until it names the same song.
     */
    private fun loadCover(track: String) {
        val item = nowPlaying?.currentMediaItem ?: return
        val station = item.toRadioStation() ?: return
        if (!AmgRadio.looksLikeAmg(station)) return
        coverJob?.cancel()
        coverJob = serviceScope.launch {
            repeat(5) { attempt ->
                if (attempt > 0) delay(8_000)
                val live = AmgRadio.live(station)
                if (live != null && live.cover.startsWith("http", true) && AmgRadio.sameTrack(live.track, track)) {
                    withContext(Dispatchers.Main) { nowPlaying?.setCover(station.id, track, Uri.parse(live.cover)) }
                    return@launch
                }
            }
        }
    }

    private fun updateWidgetTrack(track: String?) {
        if (LastStation.saveTrack(this, track)) RadioWidgetProvider.updateAll(this)
    }

    /**
     * Shows the song a station reports (ICY / ID3) wherever the session is displayed: notification,
     * lock screen, Android Auto, the app itself. Title = track, artist/subtitle = station; without a
     * usable track the station's own metadata is shown unchanged.
     *
     * ExoPlayer merges stream metadata into its MediaMetadata but lets the MediaItem's own title (the
     * station name) win, so the live values are taken from onMetadata and announced here ourselves.
     */
    private class NowPlayingPlayer(player: Player) : ForwardingPlayer(player) {
        private val listeners = LinkedHashSet<Player.Listener>()
        private var liveTitle: String? = null
        private var liveArtist: String? = null

        override fun addListener(listener: Player.Listener) {
            super.addListener(listener)
            listeners += listener
        }

        override fun removeListener(listener: Player.Listener) {
            super.removeListener(listener)
            listeners -= listener
        }

        /** Reads ICY StreamTitle (Shoutcast/Icecast) or ID3 TIT2/TPE1 (HLS). */
        fun onStreamMetadata(metadata: Metadata) {
            var found = false
            var title: String? = null
            var artist: String? = null
            for (i in 0 until metadata.length()) {
                when (val entry = metadata.get(i)) {
                    is IcyInfo -> if (entry.title != null) { found = true; title = entry.title; artist = null }
                    is TextInformationFrame -> when (entry.id) {
                        "TIT2" -> { found = true; title = entry.values.firstOrNull() }
                        "TPE1" -> { found = true; artist = entry.values.firstOrNull() }
                    }
                }
            }
            if (found) setLive(title, artist)
        }

        fun clearLive() {
            artwork = null
            cover = null
            setLive(null, null)
        }

        /** Cover of the song [track] on station [mediaId]; dropped as soon as the song changes. */
        private var cover: Triple<String, String, Uri>? = null

        fun setCover(mediaId: String, track: String, uri: Uri) {
            if (currentMediaItem?.mediaId != mediaId || currentTrack() != track || cover?.third == uri) return
            cover = Triple(mediaId, track, uri)
            announce()
        }

        /** Logo found outside the catalog (AMG Radio) for the station [mediaId]. */
        private var artwork: Pair<String, Uri>? = null

        fun setArtwork(mediaId: String, uri: Uri) {
            if (currentMediaItem?.mediaId != mediaId || artwork?.second == uri) return
            artwork = mediaId to uri
            announce()
        }

        private fun setLive(title: String?, artist: String?) {
            if (title == liveTitle && artist == liveArtist) return
            val before = currentTrack()
            liveTitle = title
            liveArtist = artist
            if (currentTrack() == before) return
            announce()
        }

        private fun announce() {
            val md = mediaMetadata
            val events = Player.Events(FlagSet.Builder().add(Player.EVENT_MEDIA_METADATA_CHANGED).build())
            listeners.toList().forEach {
                it.onMediaMetadataChanged(md)
                it.onEvents(this, events)
            }
        }

        fun currentTrack(): String? {
            val item = currentMediaItem?.mediaMetadata ?: return null
            return TrackInfo.fromPlayer(liveTitle, liveArtist, item.title?.toString(), item.artist)
        }

        override fun getMediaMetadata(): MediaMetadata {
            val current = currentMediaItem ?: return super.getMediaMetadata()
            val item = current.mediaMetadata
            val track = currentTrack()
            val coverUri = cover?.takeIf { it.first == current.mediaId && it.second == track }?.third
            val art = coverUri ?: artwork?.takeIf { it.first == current.mediaId && item.artworkUri == null }?.second
            if (track == null && art == null) return item
            val builder = item.buildUpon()
            if (art != null) builder.setArtworkUri(art)
            if (coverUri != null) {
                builder.setExtras(Bundle(item.extras ?: Bundle()).apply { putString(TrackInfo.EXTRA_COVER, coverUri.toString()) })
            }
            if (track != null) {
                builder.setTitle(track).setDisplayTitle(track).setArtist(item.title).setSubtitle(item.title)
            }
            return builder.build()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    /** Swiping the app away stops the service unless something is actually playing. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = librarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    private fun text(id: Int) = localizedContext(this).getString(id)

    private fun folder(id: String, title: String, subtitle: String? = null): MediaItem =
        MediaItem.Builder().setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder().setTitle(title).setSubtitle(subtitle)
                    .setIsBrowsable(true).setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                    .build()
            ).build()

    private fun rootFolders() = listOf(
        folder(FAVORITES, text(R.string.nav_favorites)),
        folder(RECENT, text(R.string.favorites_tab_recent)),
        folder(POPULAR, text(R.string.home_popular)),
        folder(GENRES, text(R.string.auto_genres)),
        folder(COUNTRIES, text(R.string.auto_countries))
    )

    private fun genreFolders(): List<MediaItem> =
        Genre.entries.map { folder(GENRE_PREFIX + it.tag, text(it.label)) }

    // --- data, always on libraryExecutor ---

    private fun remember(parentId: String, list: List<RadioStation>): List<RadioStation> {
        folders[parentId] = list
        lastFolder = parentId
        list.forEach { knownStations[it.id] = it }
        while (knownStations.size > 1000) knownStations.remove(knownStations.keys.first())
        return list
    }

    private fun stationsFor(parentId: String): List<RadioStation> = runBlocking {
        val dao = container.database.stations()
        val list = when {
            parentId == FAVORITES -> dao.favorites().map { it.toRadioStation() }
            parentId == RECENT -> dao.recent().map { it.toRadioStation() }
            parentId == POPULAR -> container.stations.popular()
            parentId.startsWith(GENRE_PREFIX) ->
                container.stations.stations(StationQuery(tag = parentId.removePrefix(GENRE_PREFIX)), 0, 60)
            parentId.startsWith(COUNTRY_PREFIX) ->
                container.stations.stations(StationQuery(countryCode = parentId.removePrefix(COUNTRY_PREFIX)), 0, 60)
            else -> emptyList()
        }
        remember(parentId, list)
    }

    private fun countryFolders(): List<MediaItem> = runBlocking {
        // The country of the last station first, then the biggest catalogs.
        val home = LastStation.load(this@RadioPlaybackService)?.countryCode.orEmpty()
        val all = container.stations.countries()
        val ordered = all.filter { it.code.equals(home, true) } + all.filterNot { it.code.equals(home, true) }.take(40)
        ordered.map {
            folder(
                COUNTRY_PREFIX + it.code,
                "${Geography.flagEmoji(it.code)} ${Geography.countryName(it.code, it.name, appLocale(this@RadioPlaybackService))}",
                localizedContext(this@RadioPlaybackService).resources.getQuantityString(R.plurals.station_count, it.stationCount, it.stationCount)
            )
        }
    }

    /** A country folder by id, also for countries outside the top of the list. */
    private fun countryFolder(mediaId: String): MediaItem {
        val code = mediaId.removePrefix(COUNTRY_PREFIX)
        countryFolders().firstOrNull { it.mediaId == mediaId }?.let { return it }
        return folder(mediaId, "${Geography.flagEmoji(code)} ${Geography.countryName(code, code, appLocale(this))}")
    }

    private fun findStation(mediaId: String): RadioStation? =
        knownStations[mediaId]
            ?: runBlocking { container.database.stations().favorites() }.firstOrNull { it.id == mediaId }?.toRadioStation()
            ?: runBlocking { container.database.stations().recent() }.firstOrNull { it.id == mediaId }?.toRadioStation()
            ?: LastStation.load(this)?.takeIf { it.id == mediaId }

    /** Controllers from other processes (Android Auto) send only mediaId/RequestMetadata, not the URI. */
    private fun resolve(item: MediaItem): MediaItem {
        if (item.localConfiguration != null) return item
        // Voice search ("play jazz on W Radio") arrives as a query instead of a media id.
        item.requestMetadata.searchQuery?.let { query ->
            val found = runCatching {
                runBlocking { if (query.isBlank()) container.stations.popular() else container.stations.search(query, 0, 20) }
            }.getOrDefault(emptyList())
            remember(SEARCH, found)
            return found.firstOrNull()?.toMediaItem() ?: item
        }
        item.requestMetadata.mediaUri?.let { uri -> return item.buildUpon().setUri(uri).build() }
        return findStation(item.mediaId)?.toMediaItem() ?: item
    }

    // --- favorite button (Android Auto, notification) ---
    @Volatile private var favoriteIds: Set<String> = emptySet()

    private fun favoriteButton(isFavorite: Boolean): CommandButton =
        CommandButton.Builder()
            .setDisplayName(text(if (isFavorite) R.string.auto_favorite_remove else R.string.auto_favorite_add))
            .setIconResId(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_outline)
            .setSessionCommand(FAVORITE_COMMAND)
            .build()

    private fun currentFavoriteButton(): CommandButton =
        favoriteButton(nowPlaying?.currentMediaItem?.mediaId?.let { it in favoriteIds } == true)

    /** Must run on the main thread (session looper). */
    private fun refreshFavoriteButton() {
        librarySession?.setCustomLayout(ImmutableList.of(currentFavoriteButton()))
    }

    private fun toggleCurrentFavorite() {
        val station = nowPlaying?.currentMediaItem?.toRadioStation() ?: return
        serviceScope.launch {
            val dao = container.database.stations()
            if (station.id in favoriteIds) dao.removeFavorite(station.id) else dao.addFavorite(station)
        }
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val base = super.onConnect(session, controller)
            if (!base.isAccepted) return base
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(base.availableSessionCommands.buildUpon().add(FAVORITE_COMMAND).build())
                .setAvailablePlayerCommands(base.availablePlayerCommands)
                .setCustomLayout(ImmutableList.of(currentFavoriteButton()))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_FAVORITE) {
                toggleCurrentFavorite()
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT, getString(R.string.app_name)), params))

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
                        ROOT -> rootFolders()
                        COUNTRIES -> countryFolders()
                        GENRES -> genreFolders()
                        else -> stationsFor(parentId).map { it.toMediaItem() }
                    }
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
                        ROOT -> folder(ROOT, getString(R.string.app_name))
                        FAVORITES, RECENT, POPULAR, COUNTRIES, GENRES -> rootFolders().first { it.mediaId == mediaId }
                        in genreIds -> genreFolders().first { it.mediaId == mediaId }
                        else -> if (mediaId.startsWith(COUNTRY_PREFIX)) countryFolder(mediaId) else findStation(mediaId)?.toMediaItem()
                    }
                    if (item == null) future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                    else future.set(LibraryResult.ofItem(item, null))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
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

        /**
         * Android Auto starts a single station; expand it to its folder so previous/next work in the car.
         * The app's own controller already sends a full queue.
         */
        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            libraryExecutor.execute {
                try {
                    val single = mediaItems.singleOrNull()
                    val folder = single?.takeIf { controller.packageName != packageName }
                        ?.let { item ->
                            val inLast = lastFolder?.let { folders[it] }?.takeIf { list -> list.any { it.id == item.mediaId } }
                            inLast ?: folders.values.firstOrNull { list -> list.any { it.id == item.mediaId } }
                        }
                    val result = if (single != null && folder != null && folder.size > 1) {
                        MediaSession.MediaItemsWithStartPosition(
                            folder.map { it.toMediaItem() },
                            folder.indexOfFirst { it.id == single.mediaId }.coerceAtLeast(0),
                            C.TIME_UNSET
                        )
                    } else {
                        MediaSession.MediaItemsWithStartPosition(mediaItems.map { resolve(it) }, startIndex, startPositionMs)
                    }
                    future.set(result)
                } catch (e: Exception) {
                    future.setException(e)
                }
            }
            return future
        }
    }

    override fun onDestroy() {
        eqSettings.prefs.unregisterOnSharedPreferenceChangeListener(eqListener)
        equalizer?.release()
        equalizer = null
        LastStation.saveTrack(this, null)
        RadioWidgetProvider.updateAll(this)
        librarySession?.run { player.release(); release() }
        librarySession = null
        libraryExecutor.shutdown()
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val ROOT = "root"
        const val FAVORITES = "favorites"
        const val RECENT = "recent"
        const val POPULAR = "popular"
        const val COUNTRIES = "countries"
        const val COUNTRY_PREFIX = "country:"
        const val GENRES = "genres"
        const val GENRE_PREFIX = "genre:"
        const val ACTION_FAVORITE = "de.wikaar.wikarradio.FAVORITE"
        val FAVORITE_COMMAND = SessionCommand(ACTION_FAVORITE, Bundle.EMPTY)
        val genreIds = Genre.entries.map { GENRE_PREFIX + it.tag }.toSet()
        const val SEARCH = "search"
        val STREAM_USER_AGENT = "Mozilla/5.0 (Linux; Android ${android.os.Build.VERSION.RELEASE}) WikarRadio/${BuildConfig.VERSION_NAME}"
    }
}
