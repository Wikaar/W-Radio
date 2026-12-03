package de.wikaar.wikarradio.ui

import androidx.activity.compose.BackHandler
import de.wikaar.wikarradio.ui.components.UpdateDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import de.wikaar.wikarradio.ui.components.ArtShape
import de.wikaar.wikarradio.ui.components.AudioVisualizer
import de.wikaar.wikarradio.ui.components.BottomGlowWaves
import de.wikaar.wikarradio.ui.components.GlowPlayButton
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.NowPlayingArt
import de.wikaar.wikarradio.ui.components.StationContext
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.components.stationSubtitle
import de.wikaar.wikarradio.ui.screens.AboutScreen
import de.wikaar.wikarradio.ui.screens.AppBackground
import de.wikaar.wikarradio.ui.screens.ContinentScreen
import de.wikaar.wikarradio.ui.screens.CountryScreen
import de.wikaar.wikarradio.ui.screens.EqualizerScreen
import de.wikaar.wikarradio.ui.screens.FavoritesScreen
import de.wikaar.wikarradio.ui.screens.HomeScreen
import de.wikaar.wikarradio.ui.screens.SearchScreen
import de.wikaar.wikarradio.ui.screens.SettingsScreen
import de.wikaar.wikarradio.ui.screens.SleepTimerDialog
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
    const val RECENT = "recent"
    const val SETTINGS_GRAPH = "settings-graph"
    const val SETTINGS = "settings"
    const val WALLPAPERS = "wallpapers"
    const val ABOUT = "about"
    const val EQUALIZER = "equalizer"
}

/** Chip tabs under the W Radio bar (design screen "Главная"). */
private data class Tab(val route: String, val label: Int)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.nav_home),
    Tab(Routes.WORLD_GRAPH, R.string.nav_regions),
    Tab(Routes.FAVORITES, R.string.nav_favorites)
)

private val TAB_ROUTES = setOf(Routes.HOME, Routes.WORLD_GRAPH, Routes.FAVORITES, Routes.SETTINGS_GRAPH)

/** Screens that show the global bar (menu · W · search) and the chip tabs. */
private val TOP_LEVEL = setOf(Routes.HOME, Routes.WORLD, Routes.FAVORITES, Routes.RECENT, Routes.SETTINGS)

private enum class DrawerAction(val icon: ImageVector, val label: Int, val route: String?) {
    HOME(Icons.Rounded.Home, R.string.nav_home, Routes.HOME),
    REGIONS(Icons.Rounded.Public, R.string.nav_regions, Routes.WORLD_GRAPH),
    GENRES(Icons.Rounded.MusicNote, R.string.nav_genres, Routes.SEARCH),
    FAVORITES(Icons.Rounded.FavoriteBorder, R.string.nav_favorites, Routes.FAVORITES),
    RECENT(Icons.Rounded.Schedule, R.string.nav_recent, Routes.RECENT),
    SLEEP(Icons.Rounded.Bedtime, R.string.settings_sleep_timer, null),
    EQUALIZER(Icons.Rounded.Tune, R.string.settings_equalizer, Routes.EQUALIZER),
    SETTINGS(Icons.Rounded.Settings, R.string.nav_settings, Routes.SETTINGS_GRAPH),
    ABOUT(Icons.Rounded.Info, R.string.settings_about, Routes.ABOUT)
}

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
    var sleepDialog by remember { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val routes = backStack?.destination?.hierarchy?.map { it.route }?.toList().orEmpty()
    val imeVisible = WindowInsets.isImeVisible
    val update by vm.update.collectAsStateWithLifecycle()
    val updatePrompt by vm.updatePrompt.collectAsStateWithLifecycle()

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

    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }

    if (updatePrompt) {
        UpdateDialog(
            state = update,
            onInstall = vm::installUpdate,
            onOpenPermission = { vm.openInstallPermission(context) },
            onDismiss = vm::dismissUpdate
        )
    }

    CompositionLocalProvider(LocalStationContext provides stationContext) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = drawer.isOpen || route in TOP_LEVEL,
            drawerContent = {
                WDrawer(
                    routes = routes,
                    sleepActive = playback.sleepTimerEndsAt != null,
                    onAction = { action ->
                        scope.launch { drawer.close() }
                        val target = action.route
                        if (target == null) {
                            sleepDialog = true
                        } else if (target in TAB_ROUTES) {
                            nav.navigateTab(target)
                        } else if (target != routes.firstOrNull()) {
                            nav.navigate(target) { launchSingleTop = true }
                        }
                    }
                )
            }
        ) {
            Box(Modifier.fillMaxSize()) {
                AppBackground(settings.wallpaper, vm.customWallpaperFile)
                Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                    if (route in TOP_LEVEL) {
                        TopBar(
                            onMenu = { scope.launch { drawer.open() } },
                            onSearch = { nav.navigate(Routes.SEARCH) { launchSingleTop = true } }
                        )
                        TabChips(routes) { nav.navigateTab(it) }
                    }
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
                    if (!imeVisible) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
        details?.let { StationDetailsSheet(it) { details = null } }
        if (sleepDialog) SleepTimerDialog(playback.sleepTimerEndsAt, vm::setSleepTimer, onDismiss = { sleepDialog = false })
    }
}

/** Design bar: menu · metallic W · search. */
@Composable
private fun TopBar(onMenu: () -> Unit, onSearch: () -> Unit) {
    val c = WikarTheme.colors
    Column {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenu) { Icon(Icons.Rounded.Menu, stringResource(R.string.action_menu), tint = c.text) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val appName = stringResource(R.string.app_name)
                // App logo (headphones, microphone, W); its dark box fades softly into the bar.
                Image(
                    painterResource(R.drawable.w_radio_logo), contentDescription = appName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(52.dp).aspectRatio(720f / 572f)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.radialGradient(
                                    0.62f to Color.Black, 1f to Color.Transparent,
                                    center = center, radius = size.maxDimension * 0.6f
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.nav_search), tint = c.text) }
        }
        HorizontalDivider(color = c.divider.copy(alpha = .5f), thickness = 0.5.dp)
    }
}

@Composable
private fun TabChips(currentRoutes: List<String?>, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TABS.forEach { tab ->
            val selected = tab.route in currentRoutes
            GlowChip(stringResource(tab.label), selected, onClick = { onSelect(tab.route) }, role = Role.Tab)
        }
    }
}

/** Deep orange so the white label keeps 4.5:1 contrast; the glow comes from the shadow and amber border. */
private val SelectedChipBrush = Brush.horizontalGradient(listOf(Color(0xFFB04A00), Color(0xFFC25600)))

/** Pill from the design: glowing orange gradient when selected, graphite with a thin border otherwise. */
@Composable
fun GlowChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, role: Role = Role.Button) {
    val c = WikarTheme.colors
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick, shape = shape, color = Color.Transparent,
        modifier = modifier
            .heightIn(min = 40.dp)
            .then(if (selected) Modifier.shadow(10.dp, shape, ambientColor = c.accent, spotColor = c.accent) else Modifier)
            .semantics { this.selected = selected; this.role = role }
    ) {
        Box(
            Modifier
                .background(if (selected) SelectedChipBrush else Brush.linearGradient(listOf(c.field, c.field)), shape)
                .border(1.dp, if (selected) Color(0xFFFFB02E) else c.divider, shape)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text, maxLines = 1,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) Color.White else c.text
            )
        }
    }
}

/** Side menu from the design: round logo, "W Radio / Internet radio", glowing selected item, orange waves. */
@Composable
private fun WDrawer(routes: List<String?>, sleepActive: Boolean, onAction: (DrawerAction) -> Unit) {
    val c = WikarTheme.colors
    ModalDrawerSheet(drawerContainerColor = c.background, drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp), modifier = Modifier.width(304.dp)) {
        Box(Modifier.fillMaxSize()) {
            // Faint mirrored ribbon top-right and the main one along the bottom, as in the mockup.
            BottomGlowWaves(Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(0.24f).graphicsLayer { rotationZ = 180f; alpha = .5f })
            BottomGlowWaves(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.40f))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 8.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(88.dp)
                            .shadow(24.dp, CircleShape, ambientColor = Color(0xFFFF7A00), spotColor = Color(0xFFFF9D22))
                            .clip(CircleShape).background(Color(0xFF08090B))
                    ) {
                        Image(painterResource(R.drawable.ic_launcher_art), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.app_name), color = c.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.drawer_subtitle), color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(20.dp))
                val current = routes.firstOrNull()
                DrawerAction.entries.forEach { action ->
                    val selected = when (action) {
                        DrawerAction.REGIONS -> Routes.WORLD_GRAPH in routes && current != Routes.SEARCH
                        DrawerAction.SETTINGS -> current == Routes.SETTINGS || current == Routes.WALLPAPERS
                        else -> action.route != null && action.route == current
                    }
                    DrawerItem(action, selected, badge = action == DrawerAction.SLEEP && sleepActive) { onAction(action) }
                }
                Spacer(Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun DrawerItem(action: DrawerAction, selected: Boolean, badge: Boolean, onClick: () -> Unit) {
    val c = WikarTheme.colors
    val shape = WikarShapes.field
    Surface(
        onClick = onClick, color = Color.Transparent, shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)
            .then(if (selected) Modifier.shadow(20.dp, shape, ambientColor = Color(0xFFFF7900), spotColor = Color(0xFFFFA52A)) else Modifier)
            .semantics { this.selected = selected }
    ) {
        Row(
            Modifier
                .then(
                    if (selected) Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xFFE07000), Color(0xFFB85000), Color(0xFF8A3500))), shape)
                        .border(1.dp, Brush.verticalGradient(listOf(Color(0xFFFFE0A0), Color(0xFFFFB02E), Color(0xFF8D3900))), shape)
                    else Modifier
                )
                .heightIn(min = 52.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(action.icon, null, tint = if (selected) Color.White else c.text, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(20.dp))
            Text(
                stringResource(action.label), color = if (selected) Color.White else c.text,
                fontSize = 18.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            if (badge) Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
        }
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
                onOpenEqualizer = { nav.navigate(Routes.EQUALIZER) { launchSingleTop = true } },
                onSleepTimer = vm::setSleepTimer,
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
        composable(Routes.RECENT) { FavoritesScreen(contentPadding = padding, initialTab = 1) }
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
                    update = vm.update.collectAsStateWithLifecycle().value,
                    onAutoUpdate = { vm.setAutoUpdate(it) },
                    onCheckUpdate = vm::checkForUpdate,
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
private fun MiniPlayer(station: RadioStation, playback: PlaybackUiState, onOpen: () -> Unit, onToggle: () -> Unit) {
    val c = WikarTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onOpen, color = c.card, shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
            .shadow(14.dp, shape, ambientColor = c.accent, spotColor = c.accent)
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFFFF7A00), c.divider.copy(alpha = .4f))), shape)
    ) {
        Row(Modifier.padding(start = 9.dp, end = 3.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp)
                    .shadow(13.dp, ArtShape, ambientColor = c.accent.copy(alpha = .65f), spotColor = c.amber.copy(alpha = .7f))
                    .clip(ArtShape)
                    .background(Color(0xFF101216))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color(0xFFFFB02E), Color(0xFFFF6500), Color(0xFFFFE2A8))),
                        ArtShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                NowPlayingArt(station, playback.cover, 48.dp, shape = ArtShape)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(station.name, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (playback.status) {
                        PlayerStatus.ERROR -> stringResource(R.string.status_error_long)
                        PlayerStatus.LOADING, PlayerStatus.BUFFERING -> stringResource(R.string.status_buffering_long)
                        PlayerStatus.RECONNECTING -> stringResource(R.string.status_reconnecting_long)
                        else -> playback.track ?: stationSubtitle(station, currentLocale())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (playback.status == PlayerStatus.ERROR) c.error else c.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                AudioVisualizer(
                    active = playback.status == PlayerStatus.PLAYING,
                    bars = 24,
                    modifier = Modifier.fillMaxWidth().height(12.dp)
                )
            }
            GlowPlayButton(playback.status, onToggle, 42.dp)
            IconButton(onClick = onOpen) {
                Icon(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.action_open_player), tint = c.text)
            }
        }
    }
}
