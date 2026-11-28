package de.wikaar.wikarradio.playback

import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import de.wikaar.wikarradio.RadioPlaybackService
import de.wikaar.wikarradio.data.LastStation
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.toMediaItem
import de.wikaar.wikarradio.data.toRadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * App-wide connection to [RadioPlaybackService]. Exposes an honest [PlaybackUiState],
 * reconnects on network errors and owns the sleep timer. All calls must come from the main thread.
 */
class PlaybackConnection(
    private val context: Context,
    private val scope: CoroutineScope,
    private val autoplayLast: suspend () -> Boolean
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()

    private var hasError = false
    private var errorCode: Int? = null
    private var reconnecting = false
    private var reconnectAttempts = 0
    private var reconnectJob: Job? = null
    private var everReady = false
    private var wantsPlayback = false
    private var sleepJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish()

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            everReady = false
            clearError()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                everReady = true
                reconnectAttempts = 0
                reconnecting = false
                clearError()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val c = controller ?: return
            if (wantsPlayback && PlayerStatusResolver.isTransient(error.errorCode) && reconnectAttempts < MAX_RECONNECTS) {
                reconnecting = true
                reconnectJob?.cancel()
                reconnectJob = scope.launch {
                    delay(PlayerStatusResolver.backoffMs(reconnectAttempts))
                    reconnectAttempts++
                    c.seekToDefaultPosition()
                    c.prepare()
                    c.play()
                }
            } else {
                reconnecting = false
                hasError = true
                errorCode = error.errorCode
            }
            publish()
        }
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, RadioPlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            val c = runCatching { f.get() }.getOrNull()
            if (c == null) { future = null; return@addListener }
            controller = c
            c.addListener(listener)
            onConnected(c)
            pending.toList().forEach { it(c) }
            pending.clear()
        }, ContextCompat.getMainExecutor(context))
        registerNetworkCallback()
    }

    private fun onConnected(c: MediaController) {
        if (c.mediaItemCount > 0) {
            wantsPlayback = c.playWhenReady
            everReady = c.playbackState == Player.STATE_READY
            publish()
            return
        }
        val last = LastStation.load(context) ?: return publish()
        _state.update { it.copy(station = last) }
        scope.launch { if (autoplayLast()) play(last) }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val c = controller
        if (c != null) action(c) else { pending += action; connect() }
    }

    /** Plays [station]; [queue] enables previous/next (notification, Android Auto, player buttons). */
    fun play(station: RadioStation, queue: List<RadioStation> = listOf(station)) = withController { c ->
        val list = (if (queue.any { it.id == station.id }) queue else listOf(station) + queue).distinctBy { it.id }.take(MAX_QUEUE)
        val start = list.indexOfFirst { it.id == station.id }.coerceAtLeast(0)
        resetErrors()
        wantsPlayback = true
        _state.update { it.copy(station = station) }
        c.setMediaItems(list.map { it.toMediaItem() }, start, C.TIME_UNSET)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() = withController { c ->
        if (c.mediaItemCount == 0) {
            _state.value.station?.let { play(it) }
            return@withController
        }
        if (c.playWhenReady && !hasError) {
            wantsPlayback = false
            reconnectJob?.cancel(); reconnecting = false
            c.pause()
        } else {
            resume(c)
        }
        publish()
    }

    /** Live radio: resuming jumps back to the live edge instead of replaying a stale buffer. */
    private fun resume(c: MediaController) {
        resetErrors()
        wantsPlayback = true
        c.seekToDefaultPosition()
        c.prepare()
        c.play()
    }

    fun retry() = withController { c ->
        if (c.mediaItemCount == 0) _state.value.station?.let { play(it) } else resume(c)
        publish()
    }

    fun next() = withController { if (it.hasNextMediaItem()) { resetErrors(); it.seekToNextMediaItem(); it.play() } }
    fun previous() = withController { if (it.hasPreviousMediaItem()) { resetErrors(); it.seekToPreviousMediaItem(); it.play() } }

    fun stop() = withController { c ->
        wantsPlayback = false
        reconnectJob?.cancel()
        c.stop()
        publish()
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerEndsAt = null) }
            return
        }
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndsAt = endsAt) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            wantsPlayback = false
            reconnectJob?.cancel()
            reconnecting = false
            controller?.pause()
            _state.update { it.copy(sleepTimerEndsAt = null) }
            publish()
        }
    }

    private fun resetErrors() {
        reconnectJob?.cancel()
        reconnecting = false
        reconnectAttempts = 0
        clearError()
    }

    private fun clearError() {
        hasError = false
        errorCode = null
    }

    private fun publish() {
        val c = controller
        if (c == null) return
        val station = c.currentMediaItem?.toRadioStation() ?: _state.value.station
        val status = PlayerStatusResolver.resolve(
            hasItem = c.mediaItemCount > 0 || station != null,
            playbackState = c.playbackState,
            playWhenReady = c.playWhenReady,
            isPlaying = c.isPlaying,
            hasError = hasError,
            reconnecting = reconnecting,
            everReady = everReady
        )
        // The service puts the live track into the session title (see RadioPlaybackService.NowPlayingPlayer).
        val track = TrackInfo.clean(c.mediaMetadata.title, station?.name)
            ?.takeIf { status != PlayerStatus.ERROR && status != PlayerStatus.IDLE && c.mediaItemCount > 0 }
        _state.update {
            it.copy(
                station = station,
                track = track,
                cover = c.mediaMetadata.extras?.getString(TrackInfo.EXTRA_COVER)?.takeIf { track != null },
                status = status,
                errorCode = errorCode,
                hasNext = c.hasNextMediaItem(),
                hasPrevious = c.hasPreviousMediaItem()
            )
        }
    }

    /** When the network comes back, retry a stream that failed because of it. */
    private fun registerNetworkCallback() {
        val cm = ContextCompat.getSystemService(context, ConnectivityManager::class.java) ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    ContextCompat.getMainExecutor(context).execute {
                        val s = _state.value.status
                        if (wantsPlayback && (s == PlayerStatus.ERROR || s == PlayerStatus.RECONNECTING)) retry()
                    }
                }
            })
        }
    }

    private companion object {
        const val MAX_RECONNECTS = 4
        const val MAX_QUEUE = 100
    }
}
