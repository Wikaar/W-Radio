package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.AmgRadio
import de.wikaar.wikarradio.data.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmgRadioTest {
    private val json = """
        {"total":1,"stations":{
          "retro":{"name":"Ретро Хит","logo":"https://volna.top/logoradio/retro.webp","track":"НАТАЛИ - УЛЫБОЧКА","cover":""},
          "rusrock":{"name":"Русский Рок","logo":"https://volna.top/logoradio/rusrock.webp","track":"","cover":""},
          "remixfm":{"name":"Remix FM","logo":"https://volna.top/logoradio/remixfm.webp","track":"","cover":""},
          "remixfm_beloreck":{"name":"Remix FM Белорецк","logo":"https://volna.top/logoradio/remixfm_beloreck.webp","track":"","cover":""}
        }}
    """.trimIndent()
    private val list = AmgRadio.parse(json)

    private fun station(name: String, url: String, homepage: String = "", tags: String = "") = RadioStation(
        id = name, name = name, country = "RU", tags = tags, streamUrl = url, favicon = "",
        countryCode = "RU", state = "", bitrate = 128, codec = "MP3", homepage = homepage, hls = false
    )

    @Test fun `parses all stations`() {
        assertEquals(4, list.size)
        assertEquals("https://volna.top/logoradio/retro.webp", list.first { it.key == "retro" }.logo)
    }

    @Test fun `matches by stream address`() {
        val s = station("РЕТРО ХИТ - RETRO HIT", "http://retro.volna.top/Retro", "https://retrohit.volna.top/")
        assertTrue(AmgRadio.looksLikeAmg(s))
        assertEquals("retro", AmgRadio.match(s, list)?.key)
    }

    @Test fun `matches by longest name`() {
        assertEquals("rusrock", AmgRadio.match(station("RUSSIAN ROCK - РУССКИЙ РОК - AMG RADIO", "https://stream.example.com/x", tags = "amg,rock"), list)?.key)
        assertEquals("remixfm_beloreck", AmgRadio.match(station("Remix FM Белорецк", "https://s.example.com/a"), list)?.key)
    }

    @Test fun `other stations are not amg`() {
        val s = station("NDR 2", "https://icecast.ndr.de/ndr/ndr2/hamburg/mp3/128/stream.mp3", "https://www.ndr.de")
        assertFalse(AmgRadio.looksLikeAmg(s))
        assertNull(AmgRadio.match(s, list))
    }

    @Test fun `same track ignores case and punctuation`() {
        assertTrue(AmgRadio.sameTrack("ЗВОНКИЙ / ЕВА ПОЛЬНА - HASTA LA VISTA", "Звонкий, Ева Польна – Hasta La Vista"))
        assertTrue(AmgRadio.sameTrack("НАТАЛИ - УЛЫБОЧКА", "Натали – Улыбочка (Radio Edit)"))
        assertFalse(AmgRadio.sameTrack("НАТАЛИ - УЛЫБОЧКА", "Кино – Группа крови"))
        assertFalse(AmgRadio.sameTrack("", "Кино – Группа крови"))
    }
}
