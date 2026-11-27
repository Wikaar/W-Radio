package de.wikaar.wikarradio.ui.screens

import android.media.audiofx.AudioEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.EqModel
import de.wikaar.wikarradio.data.EqualizerSettings
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SectionLabel
import de.wikaar.wikarradio.ui.components.SettingsRow
import de.wikaar.wikarradio.ui.components.WikarCard
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlin.math.roundToInt

/** True when the device offers an equalizer audio effect. */
fun equalizerSupported(): Boolean =
    runCatching { AudioEffect.queryEffects()?.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER } == true }.getOrDefault(false)

private fun bandLabel(hz: Int) = if (hz >= 1000) "${(hz / 100) / 10.0} kHz".replace(".0 ", " ") else "$hz Hz"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(onBack: () -> Unit, contentPadding: PaddingValues) {
    val c = WikarTheme.colors
    val context = LocalContext.current
    val store = remember { EqualizerSettings(context) }
    var state by remember { mutableStateOf(store.load()) }
    val supported = remember { equalizerSupported() }

    LazyColumn(contentPadding = contentPadding) {
        item { ScreenHeader(stringResource(R.string.settings_equalizer), onBack = onBack) }
        if (!supported) {
            item {
                Text(
                    stringResource(R.string.eq_unsupported), color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 12.dp)
                )
            }
            return@LazyColumn
        }
        item {
            SettingsRow(stringResource(R.string.eq_enabled), onClick = {
                store.setEnabled(!state.enabled); state = store.load()
            }) {
                Switch(
                    checked = state.enabled,
                    onCheckedChange = { store.setEnabled(it); state = store.load() },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent)
                )
            }
        }
        item { SectionLabel(stringResource(R.string.eq_presets)) }
        item {
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqModel.Preset.entries.filter { it != EqModel.Preset.CUSTOM || state.preset == EqModel.Preset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = state.preset == preset,
                        onClick = {
                            if (preset != EqModel.Preset.CUSTOM) store.setPreset(preset)
                            if (!state.enabled) store.setEnabled(true)
                            state = store.load()
                        },
                        label = { Text(stringResource(preset.label)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accent.copy(alpha = 0.25f))
                    )
                }
            }
        }
        item { SectionLabel(stringResource(R.string.eq_bands)) }
        item {
            WikarCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    EqModel.BAND_HZ.forEachIndexed { index, hz ->
                        val db = state.gains[index]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(bandLabel(hz), style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.width(64.dp))
                            Slider(
                                value = db,
                                onValueChange = { v ->
                                    store.setBand(index, (v * 2).roundToInt() / 2f)
                                    if (!state.enabled) store.setEnabled(true)
                                    state = store.load()
                                },
                                valueRange = -EqModel.MAX_DB..EqModel.MAX_DB,
                                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                (if (db > 0) "+" else "") + ((db * 10).roundToInt() / 10f) + " dB",
                                style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                                textAlign = TextAlign.End, modifier = Modifier.width(64.dp)
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
