package de.wikaar.wikarradio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.StreamCheck
import de.wikaar.wikarradio.ui.components.FavoriteButton
import de.wikaar.wikarradio.ui.components.LocalStationContext
import de.wikaar.wikarradio.ui.components.StationArt
import de.wikaar.wikarradio.ui.components.WikarChip
import de.wikaar.wikarradio.ui.components.currentLocale
import de.wikaar.wikarradio.ui.components.stationLocation
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlinx.coroutines.launch

private enum class CheckState { IDLE, RUNNING, OK, FAILED }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StationDetailsSheet(station: RadioStation, onDismiss: () -> Unit) {
    val c = WikarTheme.colors
    val ctx = LocalStationContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var check by remember(station.id) { mutableStateOf(CheckState.IDLE) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.card) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StationArt(station, 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(station.name, style = MaterialTheme.typography.titleLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val location = stationLocation(station, currentLocale())
                    if (location.isNotBlank()) Text(location, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
                FavoriteButton(station.id in ctx.favoriteIds, { ctx.toggleFavorite(station) }, 28.dp)
            }
            if (station.tagList.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    station.tagList.take(8).forEach { WikarChip(it, onClick = {}) }
                }
            }
            Spacer(Modifier.height(16.dp))
            DetailLine(stringResource(R.string.details_quality), listOfNotNull(
                station.bitrate.takeIf { it > 0 }?.let { stringResource(R.string.bitrate_kbps, it) },
                station.codec.takeIf { it.isNotBlank() }
            ).joinToString(" · ").ifBlank { stringResource(R.string.details_unknown) })
            DetailLine(
                stringResource(R.string.details_connection),
                stringResource(if (station.isHttps) R.string.details_https else R.string.details_http)
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { ctx.play(station, listOf(station)); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_play))
                }
                OutlinedButton(
                    enabled = check != CheckState.RUNNING,
                    onClick = {
                        check = CheckState.RUNNING
                        scope.launch { check = if (StreamCheck.responds(station.streamUrl)) CheckState.OK else CheckState.FAILED }
                    }
                ) {
                    Icon(Icons.Rounded.NetworkCheck, null, tint = c.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_check_stream), color = c.accent)
                }
            }
            if (check != CheckState.IDLE) {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(
                        when (check) {
                            CheckState.RUNNING -> R.string.check_running
                            CheckState.OK -> R.string.check_ok
                            else -> R.string.check_failed
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (check == CheckState.FAILED) c.error else c.textSecondary
                )
            }
            if (station.homepage.startsWith("http", true)) {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.TextButton(onClick = { runCatching { uri.openUri(station.homepage) } }) {
                    Icon(Icons.Rounded.Language, null, tint = c.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_homepage), color = c.accent)
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val c = WikarTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = c.text)
    }
}
