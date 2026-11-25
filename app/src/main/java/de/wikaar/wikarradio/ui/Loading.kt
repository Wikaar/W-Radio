package de.wikaar.wikarradio.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import de.wikaar.wikarradio.data.RadioStation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data object Error : Loadable<Nothing>
    data class Ready<T>(val data: T) : Loadable<T>
}

data class PagedStations(
    val items: List<RadioStation> = emptyList(),
    val loading: Boolean = false,
    val error: Boolean = false,
    val endReached: Boolean = false
) {
    val isInitialLoading get() = loading && items.isEmpty()
    val isInitialError get() = error && items.isEmpty()
    val isEmpty get() = !loading && !error && endReached && items.isEmpty()
}

/** Loads stations page by page; [reset] cancels the running request (e.g. a new search). */
class StationPager(
    private val scope: CoroutineScope,
    private val pageSize: Int,
    private var source: suspend (offset: Int) -> List<RadioStation>
) {
    private val _state = MutableStateFlow(PagedStations())
    val state: StateFlow<PagedStations> = _state.asStateFlow()
    private var job: Job? = null

    fun reset(newSource: (suspend (offset: Int) -> List<RadioStation>)? = null) {
        job?.cancel()
        newSource?.let { source = it }
        _state.value = PagedStations()
        loadMore()
    }

    fun clear() {
        job?.cancel()
        _state.value = PagedStations()
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.endReached) return
        _state.update { it.copy(loading = true, error = false) }
        job = scope.launch {
            try {
                val page = source(current.items.size)
                _state.update { s ->
                    val merged = (s.items + page).distinctBy { it.id }
                    s.copy(items = merged, loading = false, endReached = page.size < pageSize / 2 || merged.size == s.items.size)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(loading = false, error = true) }
            }
        }
    }

    fun retry() {
        _state.update { it.copy(error = false) }
        loadMore()
    }
}

/** Calls [onLoadMore] when the user scrolls near the end of the list. */
@Composable
fun LoadMoreEffect(listState: LazyListState, paged: PagedStations, onLoadMore: () -> Unit) {
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearEnd, paged.items.size, paged.loading, paged.endReached, paged.error) {
        if (nearEnd && !paged.loading && !paged.endReached && !paged.error && paged.items.isNotEmpty()) onLoadMore()
    }
}
