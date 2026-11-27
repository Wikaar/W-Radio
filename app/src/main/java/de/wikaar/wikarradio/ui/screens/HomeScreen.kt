package de.wikaar.wikarradio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.PlayerStyle
import de.wikaar.wikarradio.data.AmgRadio
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.playback.PlaybackUiState
import de.wikaar.wikarradio.playback.ErrorReason
import de.wikaar.wikarradio.playback.PlayerStatus
import de.wikaar.wikarradio.playback.PlayerStatusResolver
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.components.FavoriteButton
import de.wikaar.wikarradio.ui.components.ItemSpacing
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.NowPlayingArt
import de.wikaar.wikarradio.ui.components.StationArt
import de.wikaar.wikarradio.ui.components.WikarCard
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.components.stationLocation
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(container: AppContainer) : ViewModel() {
    val recent: StateFlow<List<RadioStation>> = container.database.stations().observeRecent()
        .map { list -> list.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun HomeScreen(
    playback: PlaybackUiState,
    playerStyle: PlayerStyle,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetry: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWorld: () -> Unit,
    contentPadding: PaddingValues
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c) }
    val recent by vm.recent.collectAsStateWithLifecycle()
    val ctx = LocalStationContext.current
    val station = playback.station

    LazyColumn(contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item {
            ScreenHeader(
                title = stringResource(R.string.home_title),
                subtitle = stringResource(R.string.home_subtitle)
            ) {
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, stringResource(R.string.nav_search), tint = WikarTheme.colors.text)
                }
            }
        }
        item {
            if (station == null) {
                WelcomeHero(onOpenWorld, onOpenSearch)
            } else {
                HeroCard(station, playback, compact = playerStyle == PlayerStyle.COMPACT)
            }
        }
        if (station != null) {
            item {
                PlayerCard(
                    station = station,
                    playback = playback,
                    isFavorite = station.id in ctx.favoriteIds,
                    onToggleFavorite = { ctx.toggleFavorite(station) },
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onDetails = { ctx.showDetails(station) }
                )
            }
            item { StatusLine(playback, onRetry) }
        }
        if (recent.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.favorites_tab_recent)) }
            item { RecentRow(recent) }
        }
    }
}

@Composable
private fun WelcomeHero(onOpenWorld: () -> Unit, onOpenSearch: () -> Unit) {
    val c = WikarTheme.colors
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(WikarShapes.hero).background(c.heroBrush)
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            HeroRings(station = null, size = 180)
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.home_welcome_title), color = c.onHero, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.home_welcome_text), color = c.onHeroSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledIconButton(onClick = onOpenWorld, modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = c.accent)) {
                    Icon(Icons.Rounded.Public, stringResource(R.string.nav_world), tint = Color.White)
                }
                FilledIconButton(onClick = onOpenSearch, modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = .18f))) {
                    Icon(Icons.Rounded.Search, stringResource(R.string.nav_search), tint = Color.White)
                }
            }
        }
    }
}

/** Concentric rings from the design with the station logo (or the Wikar logo) in the middle. */
@Composable
private fun HeroRings(station: RadioStation?, size: Int, cover: String? = null) {
    val c = WikarTheme.colors
    Box(Modifier.size(size.dp).clip(CircleShape).background(c.heroRingOuter), contentAlignment = Alignment.Center) {
        Box(Modifier.size((size * 0.84f).dp).clip(CircleShape).background(c.heroRingInner), contentAlignment = Alignment.Center) {
            if (station != null && (cover != null || station.logoCandidates.isNotEmpty() || AmgRadio.looksLikeAmg(station))) {
                NowPlayingArt(station, cover, (size * 0.62f).dp)
            } else {
                Image(
                    painterResource(R.mipmap.ic_launcher_foreground), null,
                    modifier = Modifier.size((size * 0.84f).dp).clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HeroCard(station: RadioStation, playback: PlaybackUiState, compact: Boolean) {
    val c = WikarTheme.colors
    val location = stationLocation(station, currentLocale())
    val live = liveLine(station, playback.status)
    val track = playback.track
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(WikarShapes.hero).background(c.heroBrush)) {
        if (compact) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                HeroRings(station, 96, playback.cover)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    if (track != null) {
                        Text(track, color = c.onHero, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(station.name, color = c.onHeroSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Text(station.name.uppercase(currentLocale()), color = c.onHero, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (location.isNotBlank()) Text(location, color = c.onHeroSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(live, color = c.heroLive, style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                HeroRings(station, 216, playback.cover)
                Spacer(Modifier.height(24.dp))
                if (track != null) {
                    // Song first, station underneath.
                    Text(
                        track, color = c.onHero, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        station.name, color = c.onHeroSecondary, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        station.name.uppercase(currentLocale()), color = c.onHero, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                if (track == null && location.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(location, color = c.onHeroSecondary, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(14.dp))
                Text(live, color = c.heroLive, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, letterSpacing = 1.sp))
            }
        }
    }
}

@Composable
private fun liveLine(station: RadioStation, status: PlayerStatus): String {
    val parts = mutableListOf(
        when (status) {
            PlayerStatus.PLAYING -> stringResource(R.string.status_live)
            PlayerStatus.LOADING -> stringResource(R.string.status_loading)
            PlayerStatus.BUFFERING -> stringResource(R.string.status_buffering)
            PlayerStatus.RECONNECTING -> stringResource(R.string.status_reconnecting)
            PlayerStatus.ERROR -> stringResource(R.string.status_error)
            PlayerStatus.PAUSED -> stringResource(R.string.status_paused)
            PlayerStatus.IDLE -> stringResource(R.string.status_ready)
        }.uppercase(currentLocale())
    )
    if (station.bitrate > 0) parts += stringResource(R.string.bitrate_kbps, station.bitrate)
    if (station.codec.isNotBlank()) parts += station.codec
    return parts.joinToString("  •  ")
}

@Composable
private fun PlayerCard(
    station: RadioStation,
    playback: PlaybackUiState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDetails: () -> Unit
) {
    val c = WikarTheme.colors
    WikarCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Column(Modifier.padding(start = 22.dp, end = 10.dp, top = 18.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_playback), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = c.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Text(station.name, style = MaterialTheme.typography.titleLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val second = playback.track ?: stationLocation(station, currentLocale())
                    if (second.isNotBlank()) Text(second, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onDetails) { Icon(Icons.Rounded.Info, stringResource(R.string.action_details), tint = c.textSecondary) }
                FavoriteButton(isFavorite, onToggleFavorite, size = 28.dp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = onPrevious, enabled = playback.hasPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.action_previous), tint = if (playback.hasPrevious) c.text else c.textSecondary.copy(alpha = .4f), modifier = Modifier.size(32.dp))
                }
                PlayPauseButton(playback.status, onTogglePlay, 68)
                IconButton(onClick = onNext, enabled = playback.hasNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.action_next), tint = if (playback.hasNext) c.text else c.textSecondary.copy(alpha = .4f), modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
fun PlayPauseButton(status: PlayerStatus, onClick: () -> Unit, sizeDp: Int) {
    val c = WikarTheme.colors
    val playing = status == PlayerStatus.PLAYING || status == PlayerStatus.BUFFERING || status == PlayerStatus.LOADING || status == PlayerStatus.RECONNECTING
    val label = stringResource(if (playing) R.string.action_pause else R.string.action_play)
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(sizeDp.dp).semantics { contentDescription = label },
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = c.accent)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (status == PlayerStatus.LOADING || status == PlayerStatus.BUFFERING || status == PlayerStatus.RECONNECTING) {
                CircularProgressIndicator(color = Color.White.copy(alpha = .55f), strokeWidth = 2.dp, modifier = Modifier.size((sizeDp * 0.82f).dp))
            }
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size((sizeDp * 0.5f).dp))
        }
    }
}

@Composable
private fun StatusLine(playback: PlaybackUiState, onRetry: () -> Unit) {
    val c = WikarTheme.colors
    val (text, isError) = when (playback.status) {
        PlayerStatus.PLAYING -> stringResource(R.string.status_stable) to false
        PlayerStatus.LOADING -> stringResource(R.string.status_connecting) to false
        PlayerStatus.BUFFERING -> stringResource(R.string.status_buffering_long) to false
        PlayerStatus.RECONNECTING -> stringResource(R.string.status_reconnecting_long) to false
        PlayerStatus.ERROR -> {
            val reason = when (PlayerStatusResolver.reason(playback.errorCode)) {
                ErrorReason.NETWORK -> stringResource(R.string.error_reason_network)
                ErrorReason.SERVER -> stringResource(R.string.error_reason_server)
                ErrorReason.FORMAT -> stringResource(R.string.error_reason_format)
                ErrorReason.OTHER -> null
            }
            (stringResource(R.string.status_error_long) + (reason?.let { ": $it" } ?: "")) to true
        }
        PlayerStatus.PAUSED -> stringResource(R.string.status_paused_long) to false
        PlayerStatus.IDLE -> stringResource(R.string.status_idle_long) to false
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 26.dp).semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = if (isError) c.error else c.textSecondary, modifier = Modifier.weight(1f))
        AnimatedVisibility(isError) {
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.action_reconnect), color = c.accent) }
        }
        if (playback.sleepTimerEndsAt != null && !isError) {
            Text(stringResource(R.string.sleep_timer_active), style = MaterialTheme.typography.bodySmall, color = c.accent)
        }
    }
}

@Composable
private fun RecentRow(recent: List<RadioStation>) {
    val c = WikarTheme.colors
    val ctx = LocalStationContext.current
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(recent.take(12), key = { it.id }) { s ->
            Surface(onClick = { ctx.play(s, recent) }, shape = WikarShapes.card, color = c.card, modifier = Modifier.width(120.dp)) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StationArt(s, 56.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(s.name, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

