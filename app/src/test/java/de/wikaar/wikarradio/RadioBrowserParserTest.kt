package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.RadioBrowserParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserParserTest {
    @Test fun `prefers https direct stream`() {
        assertEquals("https://a/stream", RadioBrowserParser.chooseStream("http://a/stream", "https://a/stream"))
    }

    @Test fun `prefers direct stream over playlist`() {
        assertEquals("http://a/live.mp3", RadioBrowserParser.chooseStream("http://a/live.mp3", "https://a/list.pls"))
    }

    @Test fun `falls back to playlist when nothing else`() {
        assertEquals("http://a/list.m3u", RadioBrowserParser.chooseStream("", "http://a/list.m3u"))
    }

    @Test fun `hls is not treated as a playlist`() {
        assertEquals(false, RadioBrowserParser.isPlaylist("https://a/live.m3u8?token=1"))
    }

    @Test fun `rejects non-http urls`() {
        assertNull(RadioBrowserParser.chooseStream("rtsp://a", "ftp://b"))
    }

    @Test fun `parses stations, skips broken and duplicates`() {
        val json = """
            [
              {"stationuuid":"1","name":" Radio One ","url":"http://x/1.pls","url_resolved":"https://x/1",
               "country":"Germany","countrycode":"de","state":"Bayern","tags":"pop,rock","bitrate":128,"codec":"MP3","favicon":""},
              {"stationuuid":"1","name":"Dup","url_resolved":"https://x/dup"},
              {"stationuuid":"","name":"No id","url_resolved":"https://x/2"},
              {"stationuuid":"3","name":"No url","url_resolved":""},
              {"stationuuid":"4","name":"","url_resolved":"http://x/4","codec":"UNKNOWN"}
            ]
        """.trimIndent()
        val list = RadioBrowserParser.parseStations(json)
        assertEquals(listOf("1", "4"), list.map { it.id })
        val first = list[0]
        assertEquals("Radio One", first.name)
        assertEquals("https://x/1", first.streamUrl)
        assertEquals("DE", first.countryCode)
        assertEquals("Bayern", first.state)
        assertEquals(128, first.bitrate)
        assertEquals(listOf("pop", "rock"), first.tagList)
        assertEquals("", list[1].codec)
        assertTrue(list[1].name.isNotBlank())
    }

    @Test fun `parses countries, merges codes, drops empty`() {
        val json = """[{"name":"Germany","iso_3166_1":"DE","stationcount":10},
            {"name":"Deutschland","iso_3166_1":"de","stationcount":5},
            {"name":"Nowhere","iso_3166_1":"","stationcount":3},
            {"name":"France","iso_3166_1":"FR","stationcount":20}]"""
        val list = RadioBrowserParser.parseCountries(json)
        assertEquals(listOf("FR" to 20, "DE" to 15), list.map { it.code to it.stationCount })
    }

    @Test fun `parses regions of one country only`() {
        val json = """[{"name":"Bayern","country":"Germany","stationcount":40},
            {"name":"Berlin","country":"Germany","stationcount":60},
            {"name":"Texas","country":"The United States Of America","stationcount":90},
            {"name":"","country":"Germany","stationcount":7}]"""
        val list = RadioBrowserParser.parseRegions(json, "Germany")
        assertEquals(listOf("Berlin", "Bayern"), list.map { it.name })
    }
}
