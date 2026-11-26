package de.wikaar.wikarradio.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Catalog access for the UI and Android Auto. Small in-memory caches keep navigation snappy. */
class StationRepository(private val api: RadioBrowserApi) {
    private val mutex = Mutex()
    private var countriesCache: Pair<Long, List<CountryInfo>>? = null
    private var popularCache: Pair<Long, List<RadioStation>>? = null
    private val regionCache = HashMap<String, List<RegionInfo>>()

    suspend fun countries(force: Boolean = false): List<CountryInfo> = mutex.withLock {
        countriesCache?.takeIf { !force && fresh(it.first) }?.second
    } ?: api.countries().also { list -> mutex.withLock { countriesCache = now() to list } }

    suspend fun continents(force: Boolean = false): List<ContinentInfo> = Geography.summarize(countries(force))

    suspend fun countriesOf(continent: Continent, force: Boolean = false): List<CountryInfo> =
        countries(force).filter { Geography.continentOf(it.code, it.name) == continent }

    suspend fun country(code: String): CountryInfo? = countries().firstOrNull { it.code.equals(code, true) }

    suspend fun regions(countryName: String): List<RegionInfo> {
        mutex.withLock { regionCache[countryName] }?.let { return it }
        val list = runCatching { api.regions(countryName) }.getOrDefault(emptyList())
        mutex.withLock { regionCache[countryName] = list }
        return list
    }

    suspend fun popular(force: Boolean = false): List<RadioStation> = mutex.withLock {
        popularCache?.takeIf { !force && fresh(it.first) }?.second
    } ?: api.stations(StationQuery(), 0, 60).also { list -> mutex.withLock { popularCache = now() to list } }

    suspend fun stations(query: StationQuery, offset: Int, limit: Int = PAGE_SIZE): List<RadioStation> =
        api.stations(query, offset, limit)

    /** Name and genre search merged, most-listened first. */
    suspend fun search(text: String, offset: Int, limit: Int = PAGE_SIZE): List<RadioStation> {
        val byName = api.stations(StationQuery(name = text), offset, limit)
        val byTag = runCatching { api.stations(StationQuery(tag = text), offset, limit / 2) }.getOrDefault(emptyList())
        return (byName + byTag).distinctBy { it.id }
    }

    suspend fun reportClick(stationId: String) = api.click(stationId)

    private fun now() = System.currentTimeMillis()
    private fun fresh(time: Long) = now() - time < CACHE_MS

    companion object {
        const val PAGE_SIZE = 40
        private const val CACHE_MS = 30 * 60 * 1000L
    }
}
