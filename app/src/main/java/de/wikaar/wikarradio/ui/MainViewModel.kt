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
import de.wikaar.wikarradio.data.FavoritesBackup
import de.wikaar.wikarradio.data.PlayerStyle
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.ThemeMode
import de.wikaar.wikarradio.data.WallpaperRef
import de.wikaar.wikarradio.playback.PlaybackUiState
import de.wikaar.wikarradio.update.UpdateState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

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
        viewModelScope.launch { autoCheckUpdate() }
    }

    val update: StateFlow<UpdateState> = container.updater.state
    val updatePrompt: StateFlow<Boolean> = container.updater.prompt

    /** On start, at most every few hours: look for a new release; on Wi-Fi download it in the background. */
    private suspend fun autoCheckUpdate() {
        val repo = container.settings
        if (!repo.settings.first().autoUpdate) return
        val now = System.currentTimeMillis()
        if (now - repo.lastUpdateCheck.first() < de.wikaar.wikarradio.update.AppUpdater.CHECK_INTERVAL_MS) return
        repo.setLastUpdateCheck(now)
        container.updater.check(manual = false, autoDownload = !container.updater.isMetered())
    }

    fun checkForUpdate() = container.updater.check(manual = true, autoDownload = false)
    fun installUpdate() = container.updater.downloadAndInstall()
    fun dismissUpdate() = container.updater.dismiss()
    fun openInstallPermission(context: android.content.Context) = container.updater.openInstallPermissionSettings(context)
    fun setAutoUpdate(enabled: Boolean) = viewModelScope.launch { container.settings.setAutoUpdate(enabled) }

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

    /** Writes all favorites to [uri]; [onDone] gets the number saved or null on failure. */
    fun exportFavorites(uri: Uri, onDone: (Int?) -> Unit) = viewModelScope.launch {
        val list = dao.favorites().map { it.toRadioStation() }
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                container.appContext.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(FavoritesBackup.toJson(list).toByteArray(Charsets.UTF_8))
                } ?: error("no stream")
            }.isSuccess
        }
        onDone(if (ok) list.size else null)
    }

    /** Adds stations from a backup file to the end of the favorites; [onDone] gets (added, alreadyThere) or null. */
    fun importFavorites(uri: Uri, onDone: (Pair<Int, Int>?) -> Unit) = viewModelScope.launch {
        val stations = withContext(Dispatchers.IO) {
            runCatching {
                val text = container.appContext.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: error("no stream")
                FavoritesBackup.fromJson(text)
            }.getOrNull()
        }
        if (stations == null) { onDone(null); return@launch }
        val existing = dao.favorites().map { it.id }.toSet()
        val fresh = stations.filter { it.id !in existing }
        fresh.forEach { dao.addFavorite(it) }
        onDone(fresh.size to stations.size - fresh.size)
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.settings.setTheme(mode) }
    fun setPlayerStyle(style: PlayerStyle) = viewModelScope.launch { container.settings.setPlayerStyle(style) }
    fun setAutoplay(enabled: Boolean) = viewModelScope.launch { container.settings.setAutoplay(enabled) }
    fun setWallpaper(ref: WallpaperRef) = viewModelScope.launch { container.settings.setWallpaper(ref) }

    fun importWallpaper(uri: Uri, onResult: (WallpaperRef?) -> Unit) = viewModelScope.launch {
        onResult(container.settings.importWallpaper(uri))
    }

    val customWallpaperFile get() = container.settings.customWallpaperFile
}
