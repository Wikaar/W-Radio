package de.wikaar.wikarradio.playback

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import de.wikaar.wikarradio.data.RadioStation

enum class PlayerStatus { IDLE, LOADING, BUFFERING, PLAYING, PAUSED, ERROR, RECONNECTING }

data class PlaybackUiState(
    val station: RadioStation? = null,
    val status: PlayerStatus = PlayerStatus.IDLE,
    val errorCode: Int? = null,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val sleepTimerEndsAt: Long? = null
) {
    val isActive get() = status in setOf(PlayerStatus.PLAYING, PlayerStatus.LOADING, PlayerStatus.BUFFERING, PlayerStatus.RECONNECTING)
}

/** Pure mapping of player facts to a UI status (unit tested). */
object PlayerStatusResolver {
    fun resolve(
        hasItem: Boolean,
        playbackState: Int,
        playWhenReady: Boolean,
        isPlaying: Boolean,
        hasError: Boolean,
        reconnecting: Boolean,
        everReady: Boolean
    ): PlayerStatus = when {
        !hasItem -> PlayerStatus.IDLE
        reconnecting -> PlayerStatus.RECONNECTING
        hasError -> PlayerStatus.ERROR
        isPlaying -> PlayerStatus.PLAYING
        playWhenReady && playbackState == Player.STATE_BUFFERING -> if (everReady) PlayerStatus.BUFFERING else PlayerStatus.LOADING
        playWhenReady && playbackState == Player.STATE_IDLE -> PlayerStatus.LOADING
        playbackState == Player.STATE_IDLE && !playWhenReady && !everReady -> PlayerStatus.IDLE
        else -> PlayerStatus.PAUSED
    }

    /** Errors worth an automatic reconnect (network trouble), as opposed to broken streams. */
    fun isTransient(errorCode: Int): Boolean = errorCode in setOf(
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
        PlaybackException.ERROR_CODE_TIMEOUT
    )

    /** 2 s, 4 s, 8 s … capped. */
    fun backoffMs(attempt: Int): Long = (2000L shl attempt.coerceIn(0, 4)).coerceAtMost(30_000L)
}
