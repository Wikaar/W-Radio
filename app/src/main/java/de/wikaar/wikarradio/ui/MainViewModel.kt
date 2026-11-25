package de.wikaar.wikarradio.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.WikarRadioApp
import de.wikaar.wikarradio.data.AppSettings
import de.wikaar.wikarradio.data.FavoriteStation
import de.wikaar.wikarradio.data.PlayerStyle
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.ThemeMode
import de.wikaar.wikarradio.data.WallpaperRef
import de.wikaar.wikarradio.playback.PlaybackUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Creates a view model with access to the [AppContainer] and its SavedStateHandle (navigation arguments). */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer, SavedStateHandle) -> VM
): VM = viewModel(
    key = key,
    factory = viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WikarRadioApp
            create(app.container, createSavedStateHandle())
        }
    }
)

/** Activity-wide state: settings, playback and favourites. */
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val dao = container.database.stations()

    val settings: StateFlow<AppSettings?> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val playback: StateFlow<PlaybackUiState> = container.playback.state

    val favoriteIds: StateFlow<Set<String>> = dao.observeFavorites()
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    init {
        container.playback.connect()
        viewModelScope.launch { container.settings.migrateLegacy() }
    }

    fun play(station: RadioStation, queue: List<RadioStation>) = container.playback.play(station, queue)
    fun togglePlayPause() = container.playback.togglePlayPause()
    fun next() = container.playback.next()
    fun previous() = container.playback.previous()
    fun retry() = container.playback.retry()
    fun setSleepTimer(minutes: Int?) = container.playback.setSleepTimer(minutes)

    /** Adds or removes; on removal [onRemoved] gets the saved row so the UI can offer undo. */
    fun toggleFavorite(station: RadioStation, onRemoved: (FavoriteStation) -> Unit) {
        viewModelScope.launch {
            val existing = dao.favorites().firstOrNull { it.id == station.id }
            if (existing != null) {
                dao.removeFavorite(station.id)
                onRemoved(existing)
            } else {
                dao.addFavorite(station)
            }
        }
    }

    fun restoreFavorite(row: FavoriteStation) = viewModelScope.launch { dao.restoreFavorite(row) }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.settings.setTheme(mode) }
    fun setPlayerStyle(style: PlayerStyle) = viewModelScope.launch { container.settings.setPlayerStyle(style) }
    fun setAutoplay(enabled: Boolean) = viewModelScope.launch { container.settings.setAutoplay(enabled) }
    fun setWallpaper(ref: WallpaperRef) = viewModelScope.launch { container.settings.setWallpaper(ref) }

    fun importWallpaper(uri: Uri, onResult: (WallpaperRef?) -> Unit) = viewModelScope.launch {
        onResult(container.settings.importWallpaper(uri))
    }

    val customWallpaperFile get() = container.settings.customWallpaperFile
}
