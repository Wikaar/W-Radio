package de.wikaar.wikarradio

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import de.wikaar.wikarradio.playback.PlayerStatus
import de.wikaar.wikarradio.playback.PlayerStatusResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerStatusResolverTest {
    private fun resolve(
        hasItem: Boolean = true, state: Int = Player.STATE_READY, playWhenReady: Boolean = true,
        isPlaying: Boolean = false, error: Boolean = false, reconnecting: Boolean = false, everReady: Boolean = false
    ) = PlayerStatusResolver.resolve(hasItem, state, playWhenReady, isPlaying, error, reconnecting, everReady)

    @Test fun `idle without station`() = assertEquals(PlayerStatus.IDLE, resolve(hasItem = false))
    @Test fun `playing`() = assertEquals(PlayerStatus.PLAYING, resolve(isPlaying = true))
    @Test fun `first buffering is loading`() = assertEquals(PlayerStatus.LOADING, resolve(state = Player.STATE_BUFFERING))
    @Test fun `later buffering`() = assertEquals(PlayerStatus.BUFFERING, resolve(state = Player.STATE_BUFFERING, everReady = true))
    @Test fun `paused`() = assertEquals(PlayerStatus.PAUSED, resolve(playWhenReady = false, everReady = true))
    @Test fun `restored station is idle`() = assertEquals(PlayerStatus.IDLE, resolve(state = Player.STATE_IDLE, playWhenReady = false))
    @Test fun `error wins over buffering`() = assertEquals(PlayerStatus.ERROR, resolve(state = Player.STATE_BUFFERING, error = true))
    @Test fun `reconnecting wins over error`() = assertEquals(PlayerStatus.RECONNECTING, resolve(error = true, reconnecting = true))

    @Test fun `network errors are transient`() {
        assertTrue(PlayerStatusResolver.isTransient(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
        assertFalse(PlayerStatusResolver.isTransient(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED))
    }

    @Test fun `backoff grows and is capped`() {
        assertEquals(2000L, PlayerStatusResolver.backoffMs(0))
        assertEquals(4000L, PlayerStatusResolver.backoffMs(1))
        assertEquals(30_000L, PlayerStatusResolver.backoffMs(10))
    }
}
