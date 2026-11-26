package de.wikaar.wikarradio

import androidx.media3.common.PlaybackException
import de.wikaar.wikarradio.data.RadioBrowserParser
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.playback.ErrorReason
import de.wikaar.wikarradio.playback.PlayerStatusResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamAndLogoTest {
    private fun station(url: String = "https://x/live", favicon: String = "", homepage: String = "", hls: Boolean = false) =
        RadioStation("id", "Name", "", "", url, favicon, homepage = homepage, hls = hls)

    @Test fun `protocol-relative and invalid logo urls are normalized`() {
        assertEquals("https://cdn/logo.png", RadioBrowserParser.normalizeImageUrl(" //cdn/logo.png "))
        assertEquals("http://a/b.ico", RadioBrowserParser.normalizeImageUrl("http://a/b.ico"))
        assertEquals("", RadioBrowserParser.normalizeImageUrl("data:image/png;base64,xx"))
        assertEquals("", RadioBrowserParser.normalizeImageUrl("logo.png"))
    }

    @Test fun `logo candidates fall back to the station website`() {
        assertEquals(
            listOf("https://a/l.svg", "https://comedy-radio.ru/apple-touch-icon.png", "https://comedy-radio.ru/favicon.ico"),
            station(favicon = "https://a/l.svg", homepage = "https://comedy-radio.ru/").logoCandidates
        )
        assertTrue(station().logoCandidates.isEmpty())
    }

    @Test fun `hls from catalog flag or url`() {
        assertTrue(station(hls = true).isHls)
        assertTrue(station(url = "https://h/playlist.m3u8?t=1").isHls)
        assertFalse(station(url = "http://23.105.238.4/gpm-comedyradio495.aacp").isHls)
    }

    @Test fun `hls flag is parsed`() {
        val list = RadioBrowserParser.parseStations(
            """[{"stationuuid":"1","name":"A","url_resolved":"https://h/p.m3u8","hls":1,"favicon":"//cdn/a.png"}]"""
        )
        assertTrue(list[0].hls)
        assertEquals("https://cdn/a.png", list[0].favicon)
    }

    @Test fun `error reasons`() {
        assertEquals(ErrorReason.NETWORK, PlayerStatusResolver.reason(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertEquals(ErrorReason.SERVER, PlayerStatusResolver.reason(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        assertEquals(ErrorReason.FORMAT, PlayerStatusResolver.reason(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED))
        assertEquals(ErrorReason.OTHER, PlayerStatusResolver.reason(null))
    }
}
