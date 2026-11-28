package de.wikaar.wikarradio.ui.screens

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.wikaar.wikarradio.AppContainer
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.PlayerStyle
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.playback.ErrorReason
import de.wikaar.wikarradio.playback.PlaybackUiState
import de.wikaar.wikarradio.playback.PlayerStatus
import de.wikaar.wikarradio.playback.PlayerStatusResolver
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.components.ArtShape
import de.wikaar.wikarradio.ui.components.AudioVisualizer
import de.wikaar.wikarradio.ui.components.FavoriteButton
import de.wikaar.wikarradio.ui.components.GlowPlayButton
import de.wikaar.wikarradio.ui.components.ItemSpacing
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.NowPlayingArt
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.StationArt
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.components.stationSubtitle
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

class HomeViewModel(container: AppContainer) : ViewModel() {
    val recent: StateFlow<List<RadioStation>> = container.database.stations().observeRecent()
        .map { list -> list.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

/** Design screen 02 — Главная / Now Playing. The W Radio bar and chip tabs come from the root. */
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
    onOpenEqualizer: () -> Unit,
    onSleepTimer: (Int?) -> Unit,
    contentPadding: PaddingValues
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c) }
    val recent by vm.recent.collectAsStateWithLifecycle()
    val station = playback.station
    var sleepDialog by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = contentPadding, verticalArrangement = ItemSpacing) {
        item {
            if (station == null) {
                WelcomeHero(onOpenWorld, onOpenSearch)
            } else {
                PlayerHero(
                    station = station,
                    playback = playback,
                    compact = playerStyle == PlayerStyle.COMPACT,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenSleepTimer = { sleepDialog = true }
                )
            }
        }
        if (station != null) item { StatusLine(playback, onRetry) }
        if (recent.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.favorites_tab_recent)) }
            item { RecentRow(recent) }
        }
    }
    if (sleepDialog) SleepTimerDialog(playback.sleepTimerEndsAt, onSleepTimer, onDismiss = { sleepDialog = false })
}

@Composable
private fun WelcomeHero(onOpenWorld: () -> Unit, onOpenSearch: () -> Unit) {
    val c = WikarTheme.colors
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(WikarShapes.hero).background(c.heroBrush)
            .border(1.dp, c.divider, WikarShapes.hero).padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.size(180.dp).clip(CircleShape).background(Color(0xFF0E0E11)).border(2.dp, c.glowBrush, CircleShape)) {
                Image(painterResource(R.drawable.ic_launcher_art), null, modifier = Modifier.size(180.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.home_welcome_title), color = c.onHero, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.home_welcome_text), color = c.onHeroSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledIconButton(onClick = onOpenWorld, modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = c.accent)) {
                    Icon(Icons.Rounded.Public, stringResource(R.string.nav_world), tint = c.onAccent)
                }
                FilledIconButton(onClick = onOpenSearch, modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = .18f))) {
                    Icon(Icons.Rounded.Search, stringResource(R.string.nav_search), tint = Color.White)
                }
            }
        }
    }
}

/** Neon-framed artwork with ‹ › station switching, actions, transport, volume and the visualizer. */
@Composable
private fun PlayerHero(
    station: RadioStation,
    playback: PlaybackUiState,
    compact: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    val c = WikarTheme.colors
    val ctx = LocalStationContext.current
    val context = LocalContext.current
    val locale = currentLocale()
    val artSize: Dp = if (compact) 184.dp else 224.dp
    val track = playback.track
    val subtitle = stationSubtitle(station, locale)
    val shareTitle = stringResource(R.string.action_share)
    val shareText = stringResource(R.string.share_text, station.name, station.homepage.ifBlank { station.streamUrl })
    val playing = playback.status == PlayerStatus.PLAYING

    Surface(
        shape = WikarShapes.hero, color = c.card,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .shadow(20.dp, WikarShapes.hero, ambientColor = c.accent, spotColor = c.accent)
            .border(1.dp, NeonBrush, WikarShapes.hero)
    ) {
        Column(Modifier.padding(top = 22.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevious, enabled = playback.hasPrevious) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.action_previous),
                        tint = if (playback.hasPrevious) c.accent else c.textSecondary.copy(alpha = .35f), modifier = Modifier.size(36.dp)
                    )
                }
                val frame = RoundedCornerShape(30.dp)
                Box(
                    Modifier.padding(horizontal = 6.dp)
                        .shadow(if (c.isDark) 28.dp else 10.dp, frame, ambientColor = Color(0xFFFF7A00), spotColor = Color(0xFFFFB02E))
                        .border(3.dp, NeonBrush, frame)
                        .padding(6.dp)
                ) {
                    NowPlayingArt(station, playback.cover, artSize, shape = RoundedCornerShape(24.dp))
                    AudioVisualizer(active = playing, bars = 22, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 18.dp).height(24.dp))
                }
                IconButton(onClick = onNext, enabled = playback.hasNext) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.action_next),
                        tint = if (playback.hasNext) c.accent else c.textSecondary.copy(alpha = .35f), modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                station.name, color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            val second = track ?: subtitle
            if (second.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    second, color = if (track != null) c.text else c.textSecondary, style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (track != null && subtitle.isNotBlank()) {
                Text(subtitle, color = c.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Text(liveLine(station, playback.status), color = c.amber, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp))

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                FavoriteButton(station.id in ctx.favoriteIds, { ctx.toggleFavorite(station) }, size = 26.dp)
                IconButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                    context.startActivity(Intent.createChooser(send, shareTitle))
                }) { Icon(Icons.Rounded.Share, shareTitle, tint = c.text) }
                IconButton(onClick = onOpenEqualizer) { Icon(Icons.Rounded.Tune, stringResource(R.string.settings_equalizer), tint = c.text) }
                IconButton(onClick = onOpenSleepTimer) {
                    Icon(
                        Icons.Rounded.Timer, stringResource(R.string.settings_sleep_timer),
                        tint = if (playback.sleepTimerEndsAt != null) c.accent else c.text
                    )
                }
                IconButton(onClick = { ctx.showDetails(station) }) { Icon(Icons.Rounded.Info, stringResource(R.string.action_details), tint = c.text) }
            }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevious, enabled = playback.hasPrevious, modifier = Modifier.size(56.dp)) {
                    Icon(
                        Icons.Rounded.SkipPrevious, stringResource(R.string.action_previous),
                        tint = if (playback.hasPrevious) c.text else c.textSecondary.copy(alpha = .35f), modifier = Modifier.size(40.dp)
                    )
                }
                GlowPlayButton(playback.status, onTogglePlay, 80.dp)
                IconButton(onClick = onNext, enabled = playback.hasNext, modifier = Modifier.size(56.dp)) {
                    Icon(
                        Icons.Rounded.SkipNext, stringResource(R.string.action_next),
                        tint = if (playback.hasNext) c.text else c.textSecondary.copy(alpha = .35f), modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            VolumeRow()
            AudioVisualizer(active = playing, bars = 36, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp))
        }
    }
}

/** Pink → orange → amber frame around the artwork, as on the design's "Rock Radio" card. */
private val NeonBrush = Brush.linearGradient(
    listOf(Color(0xFFFFC46B), Color(0xFFFF7A00), Color(0xFFB94700), Color(0xFFFFB02E))
)

/** Media volume of the device (the same as the hardware buttons), kept in sync with outside changes. */
@Composable
private fun VolumeRow() {
    val c = WikarTheme.colors
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    DisposableEffect(audio) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    fun set(value: Int) {
        val v = value.coerceIn(0, max)
        // Can be refused (e.g. Do Not Disturb on some devices): keep showing the real level then.
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) }
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
    }
    val label = stringResource(R.string.volume)
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { set(volume - 1) }) { Icon(Icons.AutoMirrored.Rounded.VolumeDown, stringResource(R.string.volume_down), tint = c.text) }
        Slider(
            value = volume.toFloat(),
            onValueChange = { set(it.roundToInt()) },
            valueRange = 0f..max.toFloat(),
            colors = SliderDefaults.colors(thumbColor = c.amber, activeTrackColor = c.accent, inactiveTrackColor = c.divider),
            modifier = Modifier.weight(1f).semantics { contentDescription = label }
        )
        IconButton(onClick = { set(volume + 1) }) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, stringResource(R.string.volume_up), tint = c.text) }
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
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(recent.take(12), key = { it.id }) { s ->
            Surface(
                onClick = { ctx.play(s, recent) }, shape = WikarShapes.tile, color = c.card,
                modifier = Modifier.width(120.dp).border(1.dp, c.divider.copy(alpha = .6f), WikarShapes.tile)
            ) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StationArt(s, 64.dp, shape = ArtShape)
                    Spacer(Modifier.height(8.dp))
                    Text(s.name, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
