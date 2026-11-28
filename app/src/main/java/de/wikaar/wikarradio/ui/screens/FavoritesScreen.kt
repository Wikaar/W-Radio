package de.wikaar.wikarradio.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.FavoriteOrder
import de.wikaar.wikarradio.data.Geography
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.components.ContextStationRow
import de.wikaar.wikarradio.ui.components.InfoCard
import de.wikaar.wikarradio.ui.components.ItemSpacing
import de.wikaar.wikarradio.ui.components.MessageState
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

class FavoritesViewModel(private val container: AppContainer) : ViewModel() {
    private val dao = container.database.stations()

    val favorites: StateFlow<List<RadioStation>?> = dao.observeFavorites()
        .map { list -> list.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recent: StateFlow<List<RadioStation>> = dao.observeRecent()
        .map { list -> list.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveOrder(ids: List<String>) = viewModelScope.launch { dao.reorderFavorites(ids) }
    fun clearRecent() = viewModelScope.launch { dao.clearRecent() }
}

@Composable
fun FavoritesScreen(contentPadding: PaddingValues, initialTab: Int = 0) {
    val vm = appViewModel { c, _ -> FavoritesViewModel(c) }
    val stored by vm.favorites.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var sortMenu by remember { mutableStateOf(false) }
    val locale = currentLocale()
    val c = WikarTheme.colors
    val haptics = LocalHapticFeedback.current

    // Local copy while dragging; synced from the database otherwise.
    var items by remember { mutableStateOf(emptyList<RadioStation>()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(stored) { if (!dragging) stored?.let { items = it } }

    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = items.indexOfFirst { it.id == from.key }
        val toIndex = items.indexOfFirst { it.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) {
            items = items.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun move(index: Int, by: Int) {
        val ids = FavoriteOrder.move(items.map { it.id }, index, index + by)
        items = ids.mapNotNull { id -> items.firstOrNull { it.id == id } }
        vm.saveOrder(ids)
    }

    LazyColumn(state = listState, contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item(key = "header") {
            ScreenHeader(stringResource(R.string.favorites_title), stringResource(R.string.favorites_subtitle)) {
                if (tab == 0 && items.size > 1) {
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.SwapVert, stringResource(R.string.favorites_sort), tint = c.text) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.favorites_sort_name)) }, onClick = {
                                sortMenu = false
                                val sorted = items.sortedBy { it.name.lowercase(locale) }
                                items = sorted; vm.saveOrder(sorted.map { it.id })
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.favorites_sort_country)) }, onClick = {
                                sortMenu = false
                                val sorted = items.sortedWith(compareBy({ Geography.countryName(it.countryCode, it.country, locale).lowercase(locale) }, { it.name.lowercase(locale) }))
                                items = sorted; vm.saveOrder(sorted.map { it.id })
                            })
                        }
                    }
                }
            }
        }
        item(key = "tabs") {
            SegmentedTabs(
                labels = listOf(stringResource(R.string.favorites_tab_all), stringResource(R.string.favorites_tab_recent)),
                selected = tab, onSelect = { tab = it }
            )
        }
        if (tab == 0) {
            if (stored != null && items.isEmpty()) {
                item(key = "empty") {
                    MessageState(Icons.Rounded.FavoriteBorder, stringResource(R.string.favorites_empty_title), stringResource(R.string.favorites_empty_text))
                }
            }
            items(items, key = { it.id }) { station ->
                val index = items.indexOf(station)
                val moveUp = stringResource(R.string.action_move_up)
                val moveDown = stringResource(R.string.action_move_down)
                ReorderableItem(reorderState, key = station.id) { isDragging ->
                    Box(Modifier.semantics {
                        customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction(moveUp) { move(index, -1); true })
                            if (index < items.lastIndex) add(CustomAccessibilityAction(moveDown) { move(index, 1); true })
                        }
                    }) {
                        Surface(color = androidx.compose.ui.graphics.Color.Transparent, shadowElevation = if (isDragging) 8.dp else 0.dp, shape = WikarShapes.card) {
                            ContextStationRow(station, items, leading = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.size(36.dp).draggableHandle(
                                        onDragStarted = { dragging = true; haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                        onDragStopped = { dragging = false; vm.saveOrder(items.map { it.id }) }
                                    )
                                ) {
                                    Icon(Icons.Rounded.DragIndicator, stringResource(R.string.action_reorder), tint = c.textSecondary)
                                }
                            })
                        }
                    }
                }
            }
            if (items.size > 1) {
                item(key = "hint") { InfoCard(stringResource(R.string.favorites_reorder_hint), Modifier.padding(top = 8.dp), Icons.Rounded.TouchApp) }
            }
        } else {
            if (recent.isEmpty()) {
                item(key = "recent-empty") {
                    MessageState(Icons.Rounded.History, stringResource(R.string.recent_empty_title), stringResource(R.string.recent_empty_text))
                }
            } else {
                item(key = "recent-title") {
                    SectionTitle(stringResource(R.string.favorites_tab_recent)) {
                        TextButton(onClick = vm::clearRecent) { Text(stringResource(R.string.action_clear), color = c.accent) }
                    }
                }
                items(recent, key = { "r-" + it.id }) { s -> ContextStationRow(s, recent) }
            }
        }
    }
}

@Composable
fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = WikarTheme.colors
    val shape = WikarShapes.field
    Surface(
        shape = shape, color = c.field,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(46.dp)
            .border(1.dp, c.divider, shape)
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                val tabShape = WikarShapes.field
                Surface(
                    onClick = { onSelect(index) }, shape = tabShape, color = androidx.compose.ui.graphics.Color.Transparent,
                    modifier = Modifier.weight(1f).fillMaxWidth().height(38.dp)
                        .then(if (active) Modifier.shadow(8.dp, tabShape, ambientColor = c.accent, spotColor = c.accent) else Modifier)
                ) {
                    Box(
                        Modifier.background(
                            if (active) androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(androidx.compose.ui.graphics.Color(0xFFFF9A16), androidx.compose.ui.graphics.Color(0xFFFF6500), androidx.compose.ui.graphics.Color(0xFFB94700))
                            ) else androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.field, c.card)),
                            tabShape
                        ).border(1.dp, if (active) androidx.compose.ui.graphics.Color(0xFFFFC46B) else c.divider, tabShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge,
                            color = if (active) androidx.compose.ui.graphics.Color.White else c.textSecondary)
                    }
                }
            }
        }
    }
}
