package de.wikaar.wikarradio.data

import androidx.annotation.StringRes
import de.wikaar.wikarradio.R
import java.util.Locale

enum class Continent(val key: String, val emoji: String, @StringRes val label: Int) {
    EUROPE("EU", "🌍", R.string.continent_europe),
    ASIA("AS", "🌏", R.string.continent_asia),
    NORTH_AMERICA("NA", "🌎", R.string.continent_north_america),
    SOUTH_AMERICA("SA", "🌎", R.string.continent_south_america),
    AFRICA("AF", "🌍", R.string.continent_africa),
    OCEANIA("OC", "🌏", R.string.continent_oceania),
    OTHER("XX", "🌐", R.string.continent_other);

    companion object {
        fun fromKey(key: String): Continent = entries.firstOrNull { it.key.equals(key, true) } ?: OTHER
    }
}

data class ContinentInfo(val continent: Continent, val stationCount: Int, val countryCount: Int)

object Geography {
    private val CODES: Map<Continent, String> = mapOf(
        Continent.EUROPE to "AD AL AT AX BA BE BG BY CH CY CZ DE DK EE ES FI FO FR GB GG GI GR HR HU IE IM IS IT JE LI LT LU LV MC MD ME MK MT NL NO PL PT RO RS RU SE SI SJ SK SM UA VA XK",
        Continent.ASIA to "AE AF AM AZ BD BH BN BT CN GE HK ID IL IN IQ IR JO JP KG KH KP KR KW KZ LA LB LK MM MN MO MV MY NP OM PH PK PS QA SA SG SY TH TJ TL TM TR TW UZ VN YE",
        Continent.NORTH_AMERICA to "AG AI AW BB BL BM BQ BS BZ CA CR CU CW DM DO GD GL GP GT HN HT JM KN KY LC MF MQ MS MX NI PA PM PR SV SX TC TT UM US VC VG VI",
        Continent.SOUTH_AMERICA to "AR BO BR CL CO EC FK GF GY PE PY SR UY VE",
        Continent.AFRICA to "AO BF BI BJ BW CD CF CG CI CM CV DJ DZ EG EH ER ET GA GH GM GN GQ GW KE KM LR LS LY MA MG ML MR MU MW MZ NA NE NG RE RW SC SD SH SL SN SO SS ST SZ TD TG TN TZ UG YT ZA ZM ZW",
        Continent.OCEANIA to "AS AU CK FJ FM GU KI MH MP NC NF NR NU NZ PF PG PN PW SB TK TO TV VU WF WS"
    )

    private val BY_CODE: Map<String, Continent> = buildMap {
        CODES.forEach { (continent, codes) -> codes.split(' ').forEach { put(it, continent) } }
    }

    /** Fallback for old favorites saved without an ISO code. */
    private val NAME_HINTS: List<Pair<Continent, List<String>>> = listOf(
        Continent.EUROPE to listOf("germany", "deutschland", "france", "united kingdom", "england", "italy", "spain", "poland", "netherlands", "belgium", "switzerland", "austria", "ukraine", "russia", "sweden", "norway", "finland", "denmark", "portugal", "greece", "czech", "romania", "hungary", "ireland", "bulgaria", "croatia", "serbia", "slovakia", "slovenia", "latvia", "lithuania", "estonia", "iceland", "luxembourg", "cyprus", "moldova", "belarus", "albania", "montenegro", "malta", "bosnia", "macedonia"),
        Continent.ASIA to listOf("china", "japan", "india", "korea", "indonesia", "thailand", "vietnam", "viet nam", "malaysia", "singapore", "philippines", "pakistan", "bangladesh", "israel", "turkey", "türkiye", "iran", "iraq", "saudi arabia", "united arab emirates", "qatar", "kazakhstan", "georgia", "armenia", "azerbaijan", "taiwan", "hong kong"),
        Continent.NORTH_AMERICA to listOf("united states", "usa", "canada", "mexico", "cuba", "jamaica", "dominican", "panama", "costa rica", "guatemala", "puerto rico"),
        Continent.SOUTH_AMERICA to listOf("brazil", "argentina", "chile", "peru", "colombia", "venezuela", "ecuador", "bolivia", "paraguay", "uruguay"),
        Continent.AFRICA to listOf("south africa", "nigeria", "egypt", "kenya", "ghana", "morocco", "algeria", "tunisia", "ethiopia", "senegal"),
        Continent.OCEANIA to listOf("australia", "new zealand", "fiji", "papua")
    )

    fun continentOf(countryCode: String, countryName: String = ""): Continent {
        BY_CODE[countryCode.trim().uppercase()]?.let { return it }
        val name = countryName.trim().lowercase()
        if (name.isEmpty()) return Continent.OTHER
        return NAME_HINTS.firstOrNull { (_, hints) -> hints.any { name == it || name.contains(it) } }?.first
            ?: Continent.OTHER
    }

    fun summarize(countries: List<CountryInfo>): List<ContinentInfo> =
        countries.groupBy { continentOf(it.code, it.name) }
            .map { (continent, list) -> ContinentInfo(continent, list.sumOf { it.stationCount }, list.size) }
            .filter { it.continent != Continent.OTHER || it.stationCount > 0 }
            .sortedWith(compareBy { it.continent.ordinal })

    fun flagEmoji(countryCode: String): String {
        val code = countryCode.trim().uppercase()
        if (code.length != 2 || !code.all { it in 'A'..'Z' }) return "🌐"
        return String(Character.toChars(0x1F1E6 + (code[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (code[1] - 'A')))
    }

    /** Country name in the UI language (from the platform), falling back to the API name. */
    fun countryName(countryCode: String, fallback: String, locale: Locale = Locale.getDefault()): String {
        val code = countryCode.trim().uppercase()
        if (code.length == 2) {
            val localized = Locale("", code).getDisplayCountry(locale)
            if (localized.isNotBlank() && !localized.equals(code, true)) return localized
        }
        return fallback
    }
}
