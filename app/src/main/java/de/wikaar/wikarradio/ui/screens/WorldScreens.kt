package de.wikaar.wikarradio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.Continent
import de.wikaar.wikarradio.data.ContinentInfo
import de.wikaar.wikarradio.data.CountryInfo
import de.wikaar.wikarradio.data.Genre
import de.wikaar.wikarradio.data.Geography
import de.wikaar.wikarradio.data.RegionInfo
import de.wikaar.wikarradio.data.StationQuery
import de.wikaar.wikarradio.data.StationRepository
import de.wikaar.wikarradio.ui.Loadable
import de.wikaar.wikarradio.ui.LoadMoreEffect
import de.wikaar.wikarradio.ui.StationPager
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.components.ContextStationRow
import de.wikaar.wikarradio.ui.components.ErrorState
import de.wikaar.wikarradio.ui.components.ItemSpacing
import de.wikaar.wikarradio.ui.components.LoadingState
import de.wikaar.wikarradio.ui.components.MessageState
import de.wikaar.wikarradio.ui.components.NavigationRow
import de.wikaar.wikarradio.ui.GlowChip
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SearchField
import de.wikaar.wikarradio.ui.components.SearchLauncher
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.WikarChip
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ---------- World: continents ----------

class WorldViewModel(private val container: AppContainer) : ViewModel() {
    private val _continents = MutableStateFlow<Loadable<List<ContinentInfo>>>(Loadable.Loading)
    val continents: StateFlow<Loadable<List<ContinentInfo>>> = _continents.asStateFlow()

    init { load() }

    fun load(force: Boolean = false) {
        _continents.value = Loadable.Loading
        viewModelScope.launch {
            _continents.value = runCatching { container.stations.continents(force) }.fold({ Loadable.Ready(it) }, { Loadable.Error })
        }
    }
}

@Composable
fun WorldScreen(onOpenSearch: () -> Unit, onOpenContinent: (Continent) -> Unit, contentPadding: PaddingValues) {
    val vm = appViewModel { c, _ -> WorldViewModel(c) }
    val state by vm.continents.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item {
            ScreenHeader(stringResource(R.string.world_title), stringResource(R.string.world_subtitle)) {
                IconButton(onClick = onOpenSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.nav_search), tint = WikarTheme.colors.text) }
            }
        }
        item { SearchLauncher(stringResource(R.string.world_search_hint), onOpenSearch) }
        item { Spacer(Modifier.height(8.dp)) }
        when (val s = state) {
            Loadable.Loading -> item { LoadingState() }
            Loadable.Error -> item { ErrorState(onRetry = { vm.load(force = true) }) }
            is Loadable.Ready -> items(s.data, key = { it.continent.key }) { info ->
                NavigationRow(
                    leading = info.continent.emoji,
                    title = stringResource(info.continent.label),
                    subtitle = pluralStringResource(R.plurals.station_count, info.stationCount, info.stationCount) +
                        " · " + pluralStringResource(R.plurals.country_count, info.countryCount, info.countryCount),
                    onClick = { onOpenContinent(info.continent) }
                )
            }
        }
    }
}

// ---------- Continent: countries ----------

class ContinentViewModel(private val container: AppContainer, handle: SavedStateHandle) : ViewModel() {
    val continent = Continent.fromKey(handle.get<String>("key").orEmpty())
    private val _countries = MutableStateFlow<Loadable<List<CountryInfo>>>(Loadable.Loading)
    val countries: StateFlow<Loadable<List<CountryInfo>>> = _countries.asStateFlow()

    init { load() }

    fun load() {
        _countries.value = Loadable.Loading
        viewModelScope.launch {
            _countries.value = runCatching { container.stations.countriesOf(continent) }.fold({ Loadable.Ready(it) }, { Loadable.Error })
        }
    }
}

@Composable
fun ContinentScreen(onBack: () -> Unit, onOpenCountry: (CountryInfo) -> Unit, contentPadding: PaddingValues) {
    val vm = appViewModel { c, h -> ContinentViewModel(c, h) }
    val state by vm.countries.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("") }
    val locale = currentLocale()
    LazyColumn(contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item {
            val count = (state as? Loadable.Ready)?.data?.size
            ScreenHeader(
                title = stringResource(vm.continent.label),
                subtitle = count?.let { pluralStringResource(R.plurals.country_count, it, it) },
                onBack = onBack
            )
        }
        item { SearchField(filter, { filter = it }, stringResource(R.string.continent_search_hint)) }
        item { Spacer(Modifier.height(8.dp)) }
        when (val s = state) {
            Loadable.Loading -> item { LoadingState() }
            Loadable.Error -> item { ErrorState(onRetry = vm::load) }
            is Loadable.Ready -> {
                val named = s.data.map { it to Geography.countryName(it.code, it.name, locale) }
                    .filter { (country, name) -> filter.isBlank() || name.contains(filter.trim(), true) || country.name.contains(filter.trim(), true) }
                if (named.isEmpty()) item {
                    MessageState(Icons.Rounded.SearchOff, stringResource(R.string.empty_results_title), stringResource(R.string.empty_results_text))
                }
                items(named, key = { it.first.code }) { (country, name) ->
                    NavigationRow(
                        leading = Geography.flagEmoji(country.code),
                        title = name,
                        subtitle = pluralStringResource(R.plurals.station_count, country.stationCount, country.stationCount),
                        onClick = { onOpenCountry(country) }
                    )
                }
            }
        }
    }
}

// ---------- Country: regions + stations ----------

/**
 * Station list order (design chips "Все / Популярные / Новые"), all real Radio Browser sort fields:
 * all stations by listens, by community votes, or most recently added/updated first.
 */
enum class StationSort(val order: String, val label: Int) {
    ALL("clickcount", R.string.sort_all),
    POPULAR("votes", R.string.sort_popular),
    NEW("changetimestamp", R.string.sort_new)
}

class CountryViewModel(private val repo: StationRepository, handle: SavedStateHandle) : ViewModel() {
    val code: String = handle.get<String>("code").orEmpty().uppercase()
    private val _country = MutableStateFlow<CountryInfo?>(null)
    val country: StateFlow<CountryInfo?> = _country.asStateFlow()
    private val _regions = MutableStateFlow<List<RegionInfo>>(emptyList())
    val regions: StateFlow<List<RegionInfo>> = _regions.asStateFlow()
    private val _region = MutableStateFlow<String?>(handle.get<String>("region"))
    val region: StateFlow<String?> = _region.asStateFlow()
    private val _genre = MutableStateFlow(Genre.fromTag(handle.get<String>("genre")))
    val genre: StateFlow<Genre?> = _genre.asStateFlow()
    private val _sort = MutableStateFlow(StationSort.entries.firstOrNull { it.name == handle.get<String>("sort") } ?: StationSort.ALL)
    val sort: StateFlow<StationSort> = _sort.asStateFlow()
    private val savedState = handle
    private var query = ""
    private var queryJob: Job? = null

    val pager = StationPager(viewModelScope, StationRepository.PAGE_SIZE) { offset ->
        repo.stations(
            StationQuery(name = query.ifBlank { null }, tag = _genre.value?.tag, countryCode = code, state = _region.value, order = _sort.value.order),
            offset
        )
    }

    init {
        pager.reset()
        viewModelScope.launch {
            val info = runCatching { repo.country(code) }.getOrNull()
            _country.value = info
            if (info != null) _regions.value = repo.regions(info.name).take(12)
        }
    }

    fun selectRegion(name: String?) {
        _region.value = if (_region.value == name) null else name
        savedState["region"] = _region.value
        pager.reset()
    }

    /** null = all genres. */
    fun selectGenre(genre: Genre?) {
        if (_genre.value == genre) return
        _genre.value = genre
        savedState["genre"] = genre?.tag
        pager.reset()
    }

    fun selectSort(sort: StationSort) {
        if (_sort.value == sort) return
        _sort.value = sort
        savedState["sort"] = sort.name
        pager.reset()
    }

    fun setQuery(text: String) {
        if (text == query) return
        query = text
        queryJob?.cancel()
        queryJob = viewModelScope.launch {
            delay(400)
            pager.reset()
        }
    }
}

@Composable
fun CountryScreen(onBack: () -> Unit, contentPadding: PaddingValues) {
    val vm = appViewModel { c, h -> CountryViewModel(c.stations, h) }
    val country by vm.country.collectAsStateWithLifecycle()
    val regions by vm.regions.collectAsStateWithLifecycle()
    val selectedRegion by vm.region.collectAsStateWithLifecycle()
    val selectedGenre by vm.genre.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val paged by vm.pager.state.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val locale = currentLocale()
    val listState = rememberLazyListState()
    val continent = Geography.continentOf(vm.code, country?.name.orEmpty())
    val name = Geography.countryName(vm.code, country?.name ?: vm.code, locale)
    val colors = WikarTheme.colors
    val activeFilters = selectedRegion != null || selectedGenre != null
    LoadMoreEffect(listState, paged, vm.pager::loadMore)

    val subtitle = buildList {
        add("${stringResource(continent.label)}  /  $name")
        selectedRegion?.let(::add)
        selectedGenre?.let { add(stringResource(it.label)) }
    }.joinToString("  ·  ")

    LazyColumn(state = listState, contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item {
            ScreenHeader(
                title = stringResource(R.string.country_stations_title),
                subtitle = subtitle,
                onBack = onBack
            ) {
                IconButton(
                    onClick = { showSearch = if (showSearch && filter.isBlank()) false else true }
                ) {
                    Icon(
                        Icons.Rounded.Search, stringResource(R.string.nav_search),
                        tint = if (showSearch || filter.isNotBlank()) colors.accent else colors.text
                    )
                }
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(
                        Icons.Rounded.Tune, stringResource(R.string.country_filters),
                        tint = if (showFilters || activeFilters) colors.accent else colors.text
                    )
                }
            }
        }
        if (showSearch) {
            item {
                SearchField(
                    value = filter,
                    onValueChange = { filter = it; vm.setQuery(it) },
                    hint = stringResource(R.string.country_search_hint)
                )
            }
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StationSort.entries, key = { it.name }) { option ->
                    GlowChip(stringResource(option.label), selected = option == sort, onClick = { vm.selectSort(option) })
                }
            }
        }
        if (showFilters) {
            if (regions.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.country_regions)) }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(regions, key = { it.name }) { region ->
                            RegionTile(region, selected = region.name == selectedRegion) { vm.selectRegion(region.name) }
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.country_genre)) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "all") {
                        WikarChip(
                            stringResource(R.string.genre_all),
                            selected = selectedGenre == null,
                            onClick = { vm.selectGenre(null) }
                        )
                    }
                    items(Genre.entries, key = { it.tag }) { genre ->
                        WikarChip(
                            stringResource(genre.label),
                            selected = genre == selectedGenre,
                            onClick = { vm.selectGenre(genre) }
                        )
                    }
                }
            }
        }
        when {
            paged.isInitialLoading -> item { LoadingState() }
            paged.isInitialError -> item { ErrorState(onRetry = vm.pager::retry) }
            paged.isEmpty -> item {
                MessageState(Icons.Rounded.Radio, stringResource(R.string.empty_results_title), stringResource(R.string.empty_results_text))
            }
            else -> {
                items(paged.items, key = { it.id }) { station ->
                    ContextStationRow(station, paged.items, showCountry = false)
                }
                if (paged.loading) item { LoadingState() }
                if (paged.error) item { ErrorState(onRetry = vm.pager::retry) }
            }
        }
    }
}

@Composable
private fun RegionTile(region: RegionInfo, selected: Boolean, onClick: () -> Unit) {
    val c = WikarTheme.colors
    Surface(onClick = onClick, shape = WikarShapes.card, color = if (selected) c.accent else c.card, modifier = Modifier.width(132.dp).heightIn(min = 66.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(region.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = if (selected) c.onAccent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                pluralStringResource(R.plurals.station_count, region.stationCount, region.stationCount),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = if (selected) c.onAccent.copy(alpha = .85f) else c.textSecondary
            )
        }
    }
}

