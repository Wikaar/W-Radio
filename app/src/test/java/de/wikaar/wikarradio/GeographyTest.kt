package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.Continent
import de.wikaar.wikarradio.data.CountryInfo
import de.wikaar.wikarradio.data.Geography
import org.junit.Assert.assertEquals
import org.junit.Test

class GeographyTest {
    @Test fun `iso codes map to continents`() {
        assertEquals(Continent.EUROPE, Geography.continentOf("DE"))
        assertEquals(Continent.ASIA, Geography.continentOf("vn"))
        assertEquals(Continent.NORTH_AMERICA, Geography.continentOf("US"))
        assertEquals(Continent.SOUTH_AMERICA, Geography.continentOf("BR"))
        assertEquals(Continent.AFRICA, Geography.continentOf("NG"))
        assertEquals(Continent.OCEANIA, Geography.continentOf("NZ"))
    }

    @Test fun `name fallback for favorites without code`() {
        assertEquals(Continent.ASIA, Geography.continentOf("", "Viet Nam"))
        assertEquals(Continent.EUROPE, Geography.continentOf("", "Romania"))
        assertEquals(Continent.OTHER, Geography.continentOf("", "Atlantis"))
    }

    @Test fun `summary adds stations and countries per continent`() {
        val summary = Geography.summarize(listOf(CountryInfo("DE", "Germany", 10), CountryInfo("FR", "France", 5), CountryInfo("JP", "Japan", 7)))
        assertEquals(Continent.EUROPE, summary[0].continent)
        assertEquals(15, summary[0].stationCount)
        assertEquals(2, summary[0].countryCount)
        assertEquals(7, summary.first { it.continent == Continent.ASIA }.stationCount)
    }

    @Test fun `flag emoji`() {
        assertEquals("🇩🇪", Geography.flagEmoji("de"))
        assertEquals("🌐", Geography.flagEmoji("X"))
    }
}
