package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.FavoritesBackup
import de.wikaar.wikarradio.data.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesBackupTest {
    private val a = RadioStation("1", "NDR 2", "Germany", "pop", "https://ndr.de/s.mp3", "https://ndr.de/logo.png", "DE", "Hamburg", 128, "MP3", "https://ndr.de", false)
    private val b = RadioStation("2", "Ретро Хит", "Russia", "retro", "http://retro.volna.top/Retro", "", "RU", "Moscow", 128, "MP3", "https://retrohit.volna.top/", true)

    @Test fun `round trip keeps every field and order`() {
        assertEquals(listOf(a, b), FavoritesBackup.fromJson(FavoritesBackup.toJson(listOf(a, b))))
    }

    @Test fun `broken entries and duplicates are skipped`() {
        val json = """{"favorites":[{"id":"1","name":"A","streamUrl":"https://x/a"},{"id":"","streamUrl":"https://x/b"},
            {"id":"3","streamUrl":"ftp://x"},{"id":"1","name":"dup","streamUrl":"https://x/a"}]}"""
        val list = FavoritesBackup.fromJson(json)
        assertEquals(1, list.size)
        assertEquals("A", list[0].name)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `not a backup throws`() {
        FavoritesBackup.fromJson("hello")
    }
}
