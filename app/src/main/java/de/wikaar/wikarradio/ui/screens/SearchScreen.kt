package de.wikaar.wikarradio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.Geography
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.StationRepository
import de.wikaar.wikarradio.ui.LoadMoreEffect
import de.wikaar.wikarradio.ui.StationPager
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.components.ContextStationRow
import de.wikaar.wikarradio.ui.components.ErrorState
import de.wikaar.wikarradio.ui.components.ItemSpacing
import de.wikaar.wikarradio.ui.components.LoadingState
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.MessageState
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SearchField
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.WikarChip
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    private var query = ""
    private var debounceJob: Job? = null

    private var session = container.stations.newSearch("")

    val pager = StationPager(viewModelScope, StationRepository.PAGE_SIZE) { offset ->
        if (offset == 0) session = container.stations.newSearch(query)
        session.next()
    }

    val history: StateFlow<List<String>> = container.settings.settings.map { it.searchHistory }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Debounced: typing quickly only sends the last query; a new query cancels the running one. */
    fun setQuery(text: String, immediate: Boolean = false) {
        val q = text.trim()
        if (q == query && !immediate) return
        query = q
        debounceJob?.cancel()
        if (q.length < 2) { pager.clear(); return }
        debounceJob = viewModelScope.launch {
            if (!immediate) delay(400)
            pager.reset()
        }
    }

    fun remember(text: String) = viewModelScope.launch { container.settings.addSearch(text) }
    fun clearHistory() = viewModelScope.launch { container.settings.clearSearchHistory() }
}

private val QUICK_GENRES = listOf("Jazz", "Rock", "Pop", "News", "Classical", "Electronic", "Chillout", "80s")
private val QUICK_COUNTRIES = listOf("DE", "GB", "US", "FR", "RU", "AT")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(onBack: () -> Unit, onOpenCountry: (String) -> Unit, contentPadding: PaddingValues) {
    val vm = appViewModel { c, _ -> SearchViewModel(c) }
    val paged by vm.pager.state.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val locale = currentLocale()
    val baseCtx = LocalStationContext.current
    LoadMoreEffect(listState, paged, vm.pager::loadMore)
    LaunchedEffect(Unit) { if (text.isEmpty()) runCatching { focus.requestFocus() } }

    fun search(q: String) {
        text = q
        vm.setQuery(q, immediate = true)
        vm.remember(q)
        keyboard?.hide()
    }

    LazyColumn(state = listState, contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item { ScreenHeader(stringResource(R.string.search_title), stringResource(R.string.search_subtitle), onBack = onBack) }
        item {
            SearchField(
                value = text,
                onValueChange = { text = it; vm.setQuery(it) },
                hint = stringResource(R.string.search_hint),
                focusRequester = focus,
                onSearch = { if (text.isNotBlank()) search(text) }
            )
        }
        if (text.trim().length < 2) {
            if (history.isNotEmpty()) {
                item {
                    SectionTitle(stringResource(R.string.search_history)) {
                        TextButton(onClick = vm::clearHistory) { Text(stringResource(R.string.action_clear), color = WikarTheme.colors.accent) }
                    }
                }
                item { ChipFlow { history.forEach { q -> WikarChip(q, onClick = { search(q) }) } } }
            }
            item { SectionTitle(stringResource(R.string.search_genres)) }
            item { ChipFlow { QUICK_GENRES.forEach { g -> WikarChip(g, onClick = { search(g) }) } } }
            item { SectionTitle(stringResource(R.string.search_countries)) }
            item {
                ChipFlow {
                    QUICK_COUNTRIES.forEach { code ->
                        WikarChip("${Geography.flagEmoji(code)} ${Geography.countryName(code, code, locale)}", onClick = { onOpenCountry(code) })
                    }
                }
            }
        } else {
            item { SectionTitle(stringResource(R.string.search_results)) }
            when {
                paged.isInitialLoading -> item { LoadingState() }
                paged.isInitialError -> item { ErrorState(onRetry = vm.pager::retry) }
                paged.isEmpty || (!paged.loading && paged.items.isEmpty() && !paged.error) -> item {
                    MessageState(Icons.Rounded.SearchOff, stringResource(R.string.empty_results_title), stringResource(R.string.empty_search_text))
                }
                else -> {
                    // Remember the query once the user actually picks a result.
                    val play = { s: RadioStation, q: List<RadioStation> -> vm.remember(text); baseCtx.play(s, q) }
                    items(paged.items, key = { it.id }) { s ->
                        androidx.compose.runtime.CompositionLocalProvider(LocalStationContext provides baseCtx.copy(play = play)) {
                            ContextStationRow(s, paged.items)
                        }
                    }
                    if (paged.loading) item { LoadingState() }
                    if (paged.error) item { ErrorState(onRetry = vm.pager::retry) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}
