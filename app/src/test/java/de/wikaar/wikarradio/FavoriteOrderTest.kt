package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.FavoriteOrder
import de.wikaar.wikarradio.data.FavoriteStation
import de.wikaar.wikarradio.data.SearchHistory
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteOrderTest {
    private fun fav(id: String, pos: Int) = FavoriteStation(id, id, "", "", "https://$id", "", position = pos)

    @Test fun `move reorders ids`() {
        assertEquals(listOf("b", "c", "a"), FavoriteOrder.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("a", "b", "c"), FavoriteOrder.move(listOf("a", "b", "c"), 0, 5))
    }

    @Test fun `apply assigns positions and keeps unknown at the end`() {
        val result = FavoriteOrder.apply(listOf(fav("a", 0), fav("b", 1), fav("c", 2)), listOf("c", "a"))
        assertEquals(listOf("c" to 0, "a" to 1, "b" to 2), result.map { it.id to it.position })
    }

    @Test fun `search history is most recent first, unique and capped`() {
        var h = emptyList<String>()
        (1..12).forEach { h = SearchHistory.add(h, "q$it") }
        h = SearchHistory.add(h, "Q5")
        assertEquals(SearchHistory.MAX, h.size)
        assertEquals("Q5", h.first())
        assertEquals(1, h.count { it.equals("q5", true) })
        assertEquals(h, SearchHistory.add(h, "   "))
    }
}
