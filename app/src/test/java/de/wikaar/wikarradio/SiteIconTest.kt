package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.SiteIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteIconTest {
    @Test fun `apple touch icon wins and relative urls are resolved`() {
        val html = """
            <html><head>
            <link rel="icon" href="/favicon-16.png" sizes="16x16">
            <meta property="og:image" content="https://cdn.example.com/track.jpg">
            <link rel='apple-touch-icon' sizes='180x180' href='img/logo-180.png?v=2&amp;x=1'>
            <link rel="icon" type="image/png" sizes="192x192" href="//static.example.com/logo-192.png">
            </head><body><link rel="icon" href="/ignored.png"></body></html>
        """.trimIndent()
        val list = SiteIcon.candidates(html, "https://ru.example.com/radio-retro-hit")
        assertEquals("https://ru.example.com/img/logo-180.png?v=2&x=1", list[0])
        assertEquals("https://static.example.com/logo-192.png", list[1])
        assertEquals("https://cdn.example.com/track.jpg", list.last())
        assertTrue(list.none { it.contains("ignored") })
    }

    @Test fun `page without icons gives nothing`() {
        assertTrue(SiteIcon.candidates("<html><head><title>x</title></head></html>", "https://a.b/").isEmpty())
    }
}
