package de.wikaar.wikarradio

import android.content.Context

const val SETTINGS_PREFS = "wikar-radio-settings"

fun appLanguage(context: Context): String =
    context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).getString("language", "en") ?: "en"

private val STRINGS: Map<String, List<String>> = mapOf(
    "now" to listOf("NOW PLAYING", "СЕЙЧАС ИГРАЕТ", "JETZT LÄUFT"),
    "choose" to listOf("Choose your radio", "Выберите радиостанцию", "Wähle einen Sender"),
    "world" to listOf("Stations from around the world", "Радиостанции со всего мира", "Sender aus aller Welt"),
    "search" to listOf("Search stations worldwide", "Поиск радиостанций", "Sender weltweit suchen"),
    "allCountries" to listOf("All countries", "Все страны", "Alle Länder"),
    "allContinents" to listOf("All continents", "Все континенты", "Alle Kontinente"),
    "all" to listOf("all", "все", "alle"),
    "favorites" to listOf("Favorites", "Избранное", "Favoriten"),
    "popular" to listOf("Popular stations", "Популярные станции", "Beliebte Sender"),
    "results" to listOf("Search results", "Результаты поиска", "Suchergebnisse"),
    "saved" to listOf("saved", "сохранено", "gespeichert"),
    "emptyFav" to listOf("No favorites yet. Tap ♥ on a station to save it.", "Пока нет избранного. Нажмите ♥ у станции.", "Noch keine Favoriten. Tippe auf ♥ zum Speichern."),
    "empty" to listOf("No stations found.", "Станции не найдены.", "Keine Sender gefunden."),
    "settings" to listOf("Settings", "Настройки", "Einstellungen"),
    "language" to listOf("Language", "Язык", "Sprache"),
    "wallpaper" to listOf("Choose wallpaper", "Выбрать обои", "Hintergrundbild wählen"),
    "clearWallpaper" to listOf("Remove wallpaper", "Убрать обои", "Hintergrund entfernen"),
    "diagnose" to listOf("Check stream", "Проверить поток", "Stream prüfen"),
    "checking" to listOf("Checking…", "Проверка…", "Prüfe…"),
    "online" to listOf("Stream responds", "Поток отвечает", "Stream antwortet"),
    "offline" to listOf("Stream unavailable", "Поток недоступен", "Stream nicht erreichbar"),
    "playError" to listOf("Playback error", "Ошибка воспроизведения", "Wiedergabefehler"),
    "networkError" to listOf("Network error", "Ошибка сети", "Netzwerkfehler"),
    "theme" to listOf("Theme", "Тема", "Design"),
    "dark" to listOf("Dark", "Тёмная", "Dunkel"),
    "light" to listOf("Light", "Светлая", "Hell"),
    "ready" to listOf("Ready", "Готово", "Bereit"),
    "httpFallback" to listOf("HTTP fallback", "HTTP (без шифрования)", "HTTP-Fallback"),
    "country" to listOf("Country", "Страна", "Land"),
    "continent" to listOf("Continent", "Континент", "Kontinent"),
    "worldwide" to listOf("Worldwide", "Весь мир", "Weltweit"),
    "widgetHint" to listOf("Open app to choose a station", "Откройте приложение и выберите станцию", "App öffnen und Sender wählen"),
    "Europe" to listOf("Europe", "Европа", "Europa"),
    "Asia" to listOf("Asia", "Азия", "Asien"),
    "North America" to listOf("North America", "Северная Америка", "Nordamerika"),
    "South America" to listOf("South America", "Южная Америка", "Südamerika"),
    "Africa" to listOf("Africa", "Африка", "Afrika"),
    "Oceania" to listOf("Oceania", "Океания", "Ozeanien"),
    "Other" to listOf("Other", "Другое", "Andere")
)

fun tr(key: String, lang: String): String =
    STRINGS[key]?.get(when (lang) { "ru" -> 1; "de" -> 2; else -> 0 }) ?: key

/** Order matters: the first group whose name matches wins (e.g. "romania" before "oman"). */
private val CONTINENTS: List<Pair<String, List<String>>> = listOf(
    "Europe" to listOf("germany", "deutschland", "france", "united kingdom", "england", "scotland", "wales", "italy", "spain", "poland", "netherlands", "belgium", "switzerland", "austria", "ukraine", "russia", "sweden", "norway", "finland", "denmark", "portugal", "greece", "czech", "romania", "hungary", "ireland", "bulgaria", "croatia", "serbia", "slovakia", "slovenia", "latvia", "lithuania", "estonia", "iceland", "luxembourg", "cyprus", "moldova", "belarus", "albania", "montenegro", "malta", "bosnia", "macedonia", "kosovo", "andorra", "monaco", "san marino", "liechtenstein", "faroe", "gibraltar", "vatican", "holy see"),
    "Asia" to listOf("china", "japan", "india", "korea", "indonesia", "thailand", "vietnam", "viet nam", "malaysia", "singapore", "philippines", "pakistan", "bangladesh", "sri lanka", "nepal", "taiwan", "israel", "palestine", "turkey", "türkiye", "turkiye", "iran", "iraq", "syria", "saudi arabia", "uae", "united arab emirates", "qatar", "kuwait", "bahrain", "oman", "yemen", "jordan", "lebanon", "armenia", "azerbaijan", "georgia", "kazakhstan", "uzbekistan", "kyrgyzstan", "tajikistan", "turkmenistan", "afghanistan", "mongolia", "cambodia", "myanmar", "lao", "brunei", "bhutan", "maldives", "hong kong", "macao", "macau", "timor"),
    "North America" to listOf("united states", "usa", "canada", "mexico", "cuba", "jamaica", "haiti", "dominica", "panama", "costa rica", "guatemala", "honduras", "el salvador", "nicaragua", "belize", "bahamas", "barbados", "puerto rico", "trinidad", "grenada", "saint lucia", "saint vincent", "saint kitts", "antigua", "aruba", "curaçao", "curacao", "bermuda", "greenland", "cayman", "virgin islands", "martinique", "guadeloupe"),
    "South America" to listOf("brazil", "argentina", "chile", "peru", "colombia", "venezuela", "ecuador", "bolivia", "paraguay", "uruguay", "guyana", "suriname", "french guiana"),
    "Africa" to listOf("south africa", "nigeria", "niger", "egypt", "kenya", "ghana", "morocco", "algeria", "tunisia", "ethiopia", "uganda", "tanzania", "senegal", "cameroon", "angola", "zambia", "zimbabwe", "mozambique", "madagascar", "rwanda", "sudan", "libya", "côte d", "cote d", "ivory coast", "congo", "mali", "burkina", "benin", "togo", "guinea", "sierra leone", "liberia", "gambia", "mauritania", "mauritius", "namibia", "botswana", "malawi", "gabon", "somalia", "eritrea", "djibouti", "chad", "cabo verde", "cape verde", "burundi", "lesotho", "eswatini", "swaziland", "réunion", "reunion", "seychelles", "comoros"),
    "Oceania" to listOf("australia", "new zealand", "fiji", "papua", "samoa", "tonga", "vanuatu", "solomon", "kiribati", "micronesia", "palau", "nauru", "tuvalu", "new caledonia", "polynesia", "guam")
)

/** Returns a continent key ("Europe", …, "Other"); translate it with [tr]. */
fun continent(country: String): String {
    val c = country.trim().lowercase()
    if (c.isEmpty()) return "Other"
    // "papua new guinea" must not be classified by the African "guinea" entry
    if (c.contains("papua")) return "Oceania"
    return CONTINENTS.firstOrNull { (_, names) -> names.any { c == it || c.contains(it) } }?.first ?: "Other"
}
