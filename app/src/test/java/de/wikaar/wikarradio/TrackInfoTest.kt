package de.wikaar.wikarradio

import de.wikaar.wikarradio.playback.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackInfoTest {
    @Test fun `normal icy title is kept with a nice dash`() {
        assertEquals("Coldplay – Yellow", TrackInfo.clean("Coldplay - Yellow", "NDR 2"))
        assertEquals("Кино – Группа крови", TrackInfo.clean("  Кино   -  Группа крови ", "Радио"))
    }

    @Test fun `junk and station name are dropped`() {
        assertNull(TrackInfo.clean(null, "NDR 2"))
        assertNull(TrackInfo.clean("", "NDR 2"))
        assertNull(TrackInfo.clean(" - ", "NDR 2"))
        assertNull(TrackInfo.clean("Unknown", "NDR 2"))
        assertNull(TrackInfo.clean("12345", "NDR 2"))
        assertNull(TrackInfo.clean("ndr 2", "NDR 2"))
        assertNull(TrackInfo.clean("https://example.com", "NDR 2"))
    }

    @Test fun `title equal to station is not a track`() {
        assertNull(TrackInfo.fromPlayer("NDR 2", "Hamburg · Germany", "NDR 2", "Hamburg · Germany"))
    }

    @Test fun `icy title replaces station title`() {
        assertEquals("Adele – Hello", TrackInfo.fromPlayer("Adele - Hello", "Hamburg · Germany", "NDR 2", "Hamburg · Germany"))
    }

    @Test fun `hls artist and title are combined`() {
        assertEquals("Adele – Hello", TrackInfo.fromPlayer("Hello", "Adele", "NDR 2", "Hamburg · Germany"))
        assertEquals("Adele – Hello", TrackInfo.fromPlayer("Adele - Hello", "Adele", "NDR 2", "Germany"))
    }
}
