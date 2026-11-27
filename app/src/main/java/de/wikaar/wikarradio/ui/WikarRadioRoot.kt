package de.wikaar.wikarradio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.AppSettings
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.playback.PlaybackUiState
import de.wikaar.wikarradio.playback.PlayerStatus
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.NowPlayingArt
import de.wikaar.wikarradio.ui.components.StationContext
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.components.stationLocation
import de.wikaar.wikarradio.ui.screens.AboutScreen
import de.wikaar.wikarradio.ui.screens.EqualizerScreen
import de.wikaar.wikarradio.ui.screens.AppBackground
import de.wikaar.wikarradio.ui.screens.ContinentScreen
import de.wikaar.wikarradio.ui.screens.CountryScreen
import de.wikaar.wikarradio.ui.screens.FavoritesScreen
import de.wikaar.wikarradio.ui.screens.HomeScreen
import de.wikaar.wikarradio.ui.screens.PlayPauseButton
import de.wikaar.wikarradio.ui.screens.SearchScreen
import de.wikaar.wikarradio.ui.screens.SettingsScreen
import de.wikaar.wikarradio.ui.screens.StationDetailsSheet
import de.wikaar.wikarradio.ui.screens.WallpapersScreen
import de.wikaar.wikarradio.ui.screens.WorldScreen
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val WORLD_GRAPH = "world-graph"
    const val WORLD = "world"
    const val CONTINENT = "continent/{key}"
    const val COUNTRY = "country/{code}"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val SETTINGS_GRAPH = "settings-graph"
    const val SETTINGS = "settings"
    const val WALLPAPERS = "wallpapers"
    const val ABOUT = "about"
    const val EQUALIZER = "equalizer"
}

private data class Tab(val route: String, val icon: ImageVector, val label: Int)

private val TABS = listOf(
    Tab(Routes.HOME, Icons.Rounded.Home, R.string.nav_home),
    Tab(Routes.WORLD_GRAPH, Icons.Rounded.Public, R.string.nav_world),
    Tab(Routes.FAVORITES, Icons.Rounded.Favorite, R.string.nav_favorites),
    Tab(Routes.SETTINGS_GRAPH, Icons.Rounded.Settings, R.string.nav_settings)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WikarRadioRoot(vm: MainViewModel, settings: AppSettings) {
    val nav = rememberNavController()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var details by remember { mutableStateOf<RadioStation?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val imeVisible = WindowInsets.isImeVisible

    val stationContext = StationContext(
        favoriteIds = favoriteIds,
        currentId = playback.station?.id,
        play = { s, queue -> vm.play(s, queue) },
        toggleFavorite = { s ->
            vm.toggleFavorite(s) { removed ->
                scope.launch {
                    val result = snackbar.showSnackbar(
                        message = context.getString(R.string.favorite_removed, removed.name),
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.restoreFavorite(removed)
                }
            }
        },
        showDetails = { details = it }
    )

    CompositionLocalProvider(LocalStationContext provides stationContext) {
        Box(Modifier.fillMaxSize()) {
            AppBackground(settings.wallpaper, vm.customWallpaperFile)
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                Box(Modifier.weight(1f)) {
                    WikarNavHost(nav, vm, settings, playback, PaddingValues(bottom = 16.dp))
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
                }
                AnimatedVisibility(
                    visible = playback.station != null && route != Routes.HOME && !imeVisible,
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()
                ) {
                    playback.station?.let { station ->
                        MiniPlayer(station, playback, onOpen = { nav.navigateTab(Routes.HOME) }, onToggle = vm::togglePlayPause)
                    }
                }
                if (!imeVisible) BottomBar(nav, backStack?.destination?.hierarchy?.map { it.route }?.toList().orEmpty())
            }
        }
        details?.let { StationDetailsSheet(it) { details = null } }
    }
}

@Composable
private fun WikarNavHost(
    nav: NavHostController,
    vm: MainViewModel,
    settings: AppSettings,
    playback: PlaybackUiState,
    padding: PaddingValues
) {
    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                playback = playback,
                playerStyle = settings.playerStyle,
                onTogglePlay = vm::togglePlayPause,
                onNext = vm::next,
                onPrevious = vm::previous,
                onRetry = vm::retry,
                onOpenSearch = { nav.navigate(Routes.SEARCH) },
                onOpenWorld = { nav.navigateTab(Routes.WORLD_GRAPH) },
                contentPadding = padding
            )
        }
        navigation(startDestination = Routes.WORLD, route = Routes.WORLD_GRAPH) {
            composable(Routes.WORLD) {
                WorldScreen(
                    onOpenSearch = { nav.navigate(Routes.SEARCH) },
                    onOpenContinent = { nav.navigate("continent/${it.key}") },
                    contentPadding = padding
                )
            }
            composable(Routes.CONTINENT) {
                ContinentScreen(onBack = { nav.popBackStack() }, onOpenCountry = { nav.navigate("country/${it.code}") }, contentPadding = padding)
            }
            composable(Routes.COUNTRY) { CountryScreen(onBack = { nav.popBackStack() }, contentPadding = padding) }
            composable(Routes.SEARCH) {
                SearchScreen(onBack = { nav.popBackStack() }, onOpenCountry = { nav.navigate("country/$it") }, contentPadding = padding)
            }
        }
        composable(Routes.FAVORITES) { FavoritesScreen(contentPadding = padding) }
        navigation(startDestination = Routes.SETTINGS, route = Routes.SETTINGS_GRAPH) {
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    sleepTimerEndsAt = playback.sleepTimerEndsAt,
                    onTheme = { vm.setTheme(it) },
                    onPlayerStyle = { vm.setPlayerStyle(it) },
                    onAutoplay = { vm.setAutoplay(it) },
                    onSleepTimer = vm::setSleepTimer,
                    onOpenWallpapers = { nav.navigate(Routes.WALLPAPERS) },
                    onOpenAbout = { nav.navigate(Routes.ABOUT) },
                    onOpenEqualizer = { nav.navigate(Routes.EQUALIZER) },
                    onExportFavorites = { uri, done -> vm.exportFavorites(uri, done) },
                    onImportFavorites = { uri, done -> vm.importFavorites(uri, done) },
                    contentPadding = padding
                )
            }
            composable(Routes.WALLPAPERS) {
                WallpapersScreen(
                    current = settings.wallpaper,
                    customFile = vm.customWallpaperFile,
                    onApply = { vm.setWallpaper(it) },
                    onImport = { uri, done -> vm.importWallpaper(uri, done) },
                    onBack = { nav.popBackStack() },
                    contentPadding = padding
                )
            }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }, contentPadding = padding) }
            composable(Routes.EQUALIZER) { EqualizerScreen(onBack = { nav.popBackStack() }, contentPadding = padding) }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(nav: NavHostController, currentRoutes: List<String?>) {
    val c = WikarTheme.colors
    Surface(
        color = c.navBar, shape = WikarShapes.card, shadowElevation = if (c.isDark) 0.dp else 6.dp,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 8.dp, top = 4.dp)
    ) {
        Row(Modifier.height(72.dp), verticalAlignment = Alignment.CenterVertically) {
            TABS.forEach { tab ->
                val selected = tab.route in currentRoutes
                val color = if (selected) c.accent else c.navInactive
                Surface(
                    onClick = { if (selected) nav.popBackStack(tab.route.substringBefore("-graph"), inclusive = false) else nav.navigateTab(tab.route) },
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    shape = WikarShapes.field,
                    modifier = Modifier.weight(1f).heightIn(min = 60.dp).semantics { this.selected = selected; role = Role.Tab }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp)) {
                        Icon(tab.icon, null, tint = color)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(tab.label), color = color, fontSize = 10.sp, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(station: RadioStation, playback: PlaybackUiState, onOpen: () -> Unit, onToggle: () -> Unit) {
    val c = WikarTheme.colors
    Surface(
        onClick = onOpen, color = c.card, shape = WikarShapes.card, shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(Modifier.padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NowPlayingArt(station, playback.cover, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(station.name, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (playback.status) {
                        PlayerStatus.ERROR -> stringResource(R.string.status_error_long)
                        PlayerStatus.LOADING, PlayerStatus.BUFFERING -> stringResource(R.string.status_buffering_long)
                        PlayerStatus.RECONNECTING -> stringResource(R.string.status_reconnecting_long)
                        else -> playback.track ?: stationLocation(station, currentLocale())
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (playback.status == PlayerStatus.ERROR) c.error else c.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            PlayPauseButton(playback.status, onToggle, 44)
        }
    }
}
