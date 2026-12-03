package de.wikaar.wikarradio.ui.screens

import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import de.wikaar.wikarradio.BuildConfig
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.SUPPORTED_LANGUAGES
import de.wikaar.wikarradio.currentLanguageTag
import de.wikaar.wikarradio.data.AppSettings
import de.wikaar.wikarradio.data.EqualizerSettings
import de.wikaar.wikarradio.data.FavoritesBackup
import de.wikaar.wikarradio.data.PlayerStyle
import de.wikaar.wikarradio.data.ThemeMode
import de.wikaar.wikarradio.data.WallpaperRef
import de.wikaar.wikarradio.setAppLanguage
import de.wikaar.wikarradio.ui.components.ScreenHeader
import de.wikaar.wikarradio.ui.components.SectionLabel
import de.wikaar.wikarradio.ui.components.SectionTitle
import de.wikaar.wikarradio.ui.components.SettingsRow
import de.wikaar.wikarradio.ui.components.WikarCard
import de.wikaar.wikarradio.ui.components.updateStatusLabel
import de.wikaar.wikarradio.update.UpdateState
import de.wikaar.wikarradio.ui.theme.BuiltinWallpapers
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme
import de.wikaar.wikarradio.ui.theme.builtinWallpaper
import java.io.File
import java.util.Date

private enum class SettingsDialog { THEME, PLAYER, LANGUAGE, SLEEP, AUTO }

@Composable
fun SettingsScreen(
    settings: AppSettings,
    sleepTimerEndsAt: Long?,
    onTheme: (ThemeMode) -> Unit,
    onPlayerStyle: (PlayerStyle) -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onSleepTimer: (Int?) -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onExportFavorites: (Uri, (Int?) -> Unit) -> Unit,
    onImportFavorites: (Uri, (Pair<Int, Int>?) -> Unit) -> Unit,
    update: UpdateState,
    onAutoUpdate: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    contentPadding: PaddingValues
) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val context = LocalContext.current
    val language = currentLanguageTag()
    val res = context.resources
    val eqEnabled = remember { EqualizerSettings(context).load() }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportFavorites(uri) { count ->
            val msg = if (count == null) res.getString(R.string.favorites_backup_error) else res.getString(R.string.favorites_export_done, count)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportFavorites(uri) { result ->
            val msg = if (result == null) res.getString(R.string.favorites_backup_error)
            else res.getString(R.string.favorites_import_done, result.first, result.second)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(contentPadding = contentPadding) {
        item { ScreenHeader(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle)) }

        item { SectionLabel(stringResource(R.string.settings_section_appearance)) }
        item { SettingsRow(stringResource(R.string.settings_theme), themeLabel(settings.theme), { dialog = SettingsDialog.THEME }) }
        item { SettingsRow(stringResource(R.string.settings_wallpaper), wallpaperLabel(settings.wallpaper), onOpenWallpapers) }
        item { SettingsRow(stringResource(R.string.settings_player_style), playerStyleLabel(settings.playerStyle), { dialog = SettingsDialog.PLAYER }) }

        item { SectionLabel(stringResource(R.string.settings_section_app)) }
        item { SettingsRow(stringResource(R.string.settings_language), languageLabel(language), { dialog = SettingsDialog.LANGUAGE }) }
        item {
            SettingsRow(stringResource(R.string.settings_autoplay), onClick = { onAutoplay(!settings.autoplayLast) }) {
                Switch(
                    checked = settings.autoplayLast, onCheckedChange = onAutoplay,
                    colors = SwitchDefaults.colors(checkedTrackColor = WikarTheme.colors.accent)
                )
            }
        }

        item {
            SettingsRow(stringResource(R.string.settings_auto_update), onClick = { onAutoUpdate(!settings.autoUpdate) }) {
                Switch(
                    checked = settings.autoUpdate, onCheckedChange = onAutoUpdate,
                    colors = SwitchDefaults.colors(checkedTrackColor = WikarTheme.colors.accent)
                )
            }
        }

        item { SectionLabel(stringResource(R.string.settings_section_playback)) }
        item {
            val value = sleepTimerEndsAt?.let { stringResource(R.string.sleep_timer_until, DateFormat.getTimeFormat(context).format(Date(it))) }
                ?: stringResource(R.string.sleep_timer_off)
            SettingsRow(stringResource(R.string.settings_sleep_timer), value, { dialog = SettingsDialog.SLEEP })
        }

        item {
            SettingsRow(
                stringResource(R.string.settings_equalizer),
                if (eqEnabled.enabled) stringResource(eqEnabled.preset.label) else stringResource(R.string.eq_off),
                onOpenEqualizer
            )
        }

        item { SectionLabel(stringResource(R.string.settings_section_favorites)) }
        item {
            SettingsRow(stringResource(R.string.favorites_export), stringResource(R.string.favorites_export_value), {
                exportLauncher.launch(FavoritesBackup.FILE_NAME)
            })
        }
        item {
            SettingsRow(stringResource(R.string.favorites_import), stringResource(R.string.favorites_import_value), {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
            })
        }

        item { SectionLabel(stringResource(R.string.settings_section_info)) }
        item { SettingsRow(stringResource(R.string.settings_android_auto), stringResource(R.string.settings_android_auto_value), { dialog = SettingsDialog.AUTO }) }
        item { SettingsRow(stringResource(R.string.settings_updates), updateStatusLabel(update), onCheckUpdate) }
        item { SettingsRow(stringResource(R.string.settings_about), "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}", onOpenAbout) }
        item { Spacer(Modifier.height(16.dp)) }
    }

    when (dialog) {
        SettingsDialog.THEME -> ChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.map { it to themeLabel(it) },
            selected = settings.theme,
            onSelect = { onTheme(it); dialog = null },
            onDismiss = { dialog = null }
        )
        SettingsDialog.PLAYER -> ChoiceDialog(
            title = stringResource(R.string.settings_player_style),
            options = PlayerStyle.entries.map { it to playerStyleLabel(it) },
            selected = settings.playerStyle,
            onSelect = { onPlayerStyle(it); dialog = null },
            onDismiss = { dialog = null }
        )
        SettingsDialog.LANGUAGE -> ChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = SUPPORTED_LANGUAGES.map { it to languageLabel(it) },
            selected = language,
            onSelect = { dialog = null; setAppLanguage(context, it) },
            onDismiss = { dialog = null }
        )
        SettingsDialog.SLEEP -> SleepTimerDialog(sleepTimerEndsAt, onSleepTimer, onDismiss = { dialog = null })
        SettingsDialog.AUTO -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.settings_android_auto)) },
            text = { Text(stringResource(R.string.android_auto_info)) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_ok)) } }
        )
        null -> Unit
    }
}

@Composable
private fun themeLabel(mode: ThemeMode) = stringResource(
    when (mode) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }
)

@Composable
private fun playerStyleLabel(style: PlayerStyle) = stringResource(
    when (style) { PlayerStyle.STANDARD -> R.string.player_standard; PlayerStyle.COMPACT -> R.string.player_compact }
)

@Composable
private fun languageLabel(tag: String) = when (tag) {
    "ru" -> "Русский"
    "de" -> "Deutsch"
    "en" -> "English"
    else -> stringResource(R.string.language_system)
}

@Composable
private fun wallpaperLabel(ref: WallpaperRef) = when {
    ref.isNone -> stringResource(R.string.wallpaper_none)
    ref.isCustom -> stringResource(R.string.wallpaper_custom)
    else -> builtinWallpaper(ref.builtinId)?.title ?: stringResource(R.string.wallpaper_none)
}

/** Sleep timer choice: off / 15 / 30 / 45 / 60 / 90 minutes. Used by settings, the drawer and the player. */
@Composable
fun SleepTimerDialog(sleepTimerEndsAt: Long?, onSleepTimer: (Int?) -> Unit, onDismiss: () -> Unit) = ChoiceDialog(
    title = stringResource(R.string.settings_sleep_timer),
    options = listOf(0, 15, 30, 45, 60, 90).map { m ->
        m to if (m == 0) stringResource(R.string.sleep_timer_off) else stringResource(R.string.sleep_timer_minutes, m)
    },
    selected = if (sleepTimerEndsAt == null) 0 else -1,
    onSelect = { onSleepTimer(it.takeIf { m -> m > 0 }); onDismiss() },
    onDismiss = onDismiss
)

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().clip(WikarShapes.field)
                            .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value) })
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = WikarTheme.colors.accent))
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

// ---------- Wallpapers ----------

@Composable
fun WallpapersScreen(
    current: WallpaperRef,
    customFile: File,
    onApply: (WallpaperRef) -> Unit,
    onImport: (Uri, (WallpaperRef?) -> Unit) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues
) {
    var pending by rememberSaveable { mutableStateOf(current.value) }
    var importFailed by remember { mutableStateOf(false) }
    val c = WikarTheme.colors
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImport(uri) { ref -> if (ref != null) pending = ref.value else importFailed = true }
    }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    LazyColumn(contentPadding = contentPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ScreenHeader(stringResource(R.string.wallpapers_title), stringResource(R.string.wallpapers_subtitle), onBack = onBack) {
                IconButton(onClick = pick) { Icon(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.wallpaper_pick), tint = c.text) }
            }
        }
        item { SectionTitle(stringResource(R.string.wallpapers_builtin)) }
        val tiles = listOf(WallpaperRef.NONE) + BuiltinWallpapers.map { WallpaperRef.builtin(it.id) }
        tiles.chunked(2).forEach { row ->
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { ref ->
                        WallpaperTile(ref, customFile, selected = pending == ref.value, modifier = Modifier.weight(1f)) { pending = ref.value }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        item {
            WikarCard(onClick = pick, color = c.field, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
                    Text("＋  " + stringResource(R.string.wallpaper_pick), style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(if (importFailed) R.string.wallpaper_pick_failed else R.string.wallpaper_pick_hint),
                        style = MaterialTheme.typography.bodySmall, color = if (importFailed) c.error else c.textSecondary
                    )
                }
            }
        }
        if (WallpaperRef(pending).isCustom) {
            item {
                WallpaperTile(WallpaperRef(pending), customFile, selected = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {}
            }
        }
        item {
            Surface(shape = WikarShapes.tile, color = c.info, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    WallpaperPreview(WallpaperRef(pending), customFile)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.wallpaper_preview), style = MaterialTheme.typography.titleSmall, color = c.onInfo)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.wallpaper_preview_hint), style = MaterialTheme.typography.bodySmall, color = c.onInfo)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onApply(WallpaperRef(pending)); onBack() },
                            enabled = pending != current.value,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent)
                        ) { Text(stringResource(R.string.action_apply)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperTile(ref: WallpaperRef, customFile: File, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WikarTheme.colors
    val builtin = builtinWallpaper(ref.builtinId)
    Surface(
        onClick = onClick, shape = WikarShapes.tile, color = c.field,
        modifier = modifier.height(132.dp).then(if (selected) Modifier.border(3.dp, c.accent, WikarShapes.tile) else Modifier)
    ) {
        Box {
            WallpaperFill(ref, customFile)
            Text(
                when { builtin != null -> builtin.title; ref.isCustom -> stringResource(R.string.wallpaper_custom); else -> stringResource(R.string.wallpaper_none) },
                color = if (builtin != null || ref.isCustom) Color.White else c.text,
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)
            )
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).size(24.dp).clip(CircleShape).background(c.accent),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Check, stringResource(R.string.cd_selected), tint = c.onAccent, modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun WallpaperFill(ref: WallpaperRef, customFile: File) {
    val builtin = builtinWallpaper(ref.builtinId)
    when {
        builtin != null -> Box(Modifier.fillMaxSize().background(builtin.brush))
        ref.isCustom -> AsyncImage(
            model = coil.request.ImageRequest.Builder(LocalContext.current).data(customFile).memoryCacheKey(ref.value).diskCacheKey(ref.value).build(),
            contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
        )
        else -> Box(Modifier.fillMaxSize().background(WikarTheme.colors.background))
    }
}

/** Tiny phone mock-up: wallpaper + scrim + hero card, so the contrast can be judged before applying. */
@Composable
private fun WallpaperPreview(ref: WallpaperRef, customFile: File) {
    val c = WikarTheme.colors
    Box(Modifier.width(78.dp).height(140.dp).clip(WikarShapes.field).background(c.background)) {
        WallpaperFill(ref, customFile)
        if (!ref.isNone) Box(Modifier.fillMaxSize().background(c.background.copy(alpha = WALLPAPER_SCRIM)))
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.text.copy(alpha = .7f)))
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(56.dp).clip(WikarShapes.field).background(c.heroBrush))
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(22.dp).clip(WikarShapes.field).background(c.card))
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(14.dp).clip(WikarShapes.field).background(c.card))
        }
    }
}

const val WALLPAPER_SCRIM = 0.72f

/** App-wide background: wallpaper (if any) under a scrim that keeps text readable. */
@Composable
fun AppBackground(ref: WallpaperRef, customFile: File) {
    val c = WikarTheme.colors
    Box(Modifier.fillMaxSize().background(c.background)) {
        if (!ref.isNone) {
            WallpaperFill(ref, customFile)
            Box(Modifier.fillMaxSize().background(c.background.copy(alpha = WALLPAPER_SCRIM)))
        }
    }
}

// ---------- About ----------

@Composable
fun AboutScreen(onBack: () -> Unit, contentPadding: PaddingValues) {
    val c = WikarTheme.colors
    val uri = LocalUriHandler.current
    LazyColumn(contentPadding = contentPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader(stringResource(R.string.settings_about), onBack = onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clip(WikarShapes.hero).background(androidx.compose.ui.graphics.Color(0xFF08090B))) {
                    Image(painterResource(R.drawable.w_radio_logo), null, modifier = Modifier.size(width = 220.dp, height = 173.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = c.text)
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
            }
        }
        item { SectionLabel(stringResource(R.string.about_section_info)) }
        item { SettingsRow(stringResource(R.string.about_license), "MIT · © Wikaar", { uri.openUri("https://github.com/Wikaar/Online-radio-1.0/blob/main/LICENSE") }) }
        item { SettingsRow(stringResource(R.string.about_source), "GitHub", { uri.openUri("https://github.com/Wikaar/Online-radio-1.0") }) }
        item { SettingsRow(stringResource(R.string.about_catalog), "radio-browser.info", { uri.openUri("https://www.radio-browser.info/") }) }
        item { SectionLabel(stringResource(R.string.about_open_source)) }
        item {
            WikarCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(
                    OPEN_SOURCE.joinToString("\n"), style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                    modifier = Modifier.padding(18.dp), lineHeight = 20.sp
                )
            }
        }
    }
}

private val OPEN_SOURCE = listOf(
    "AndroidX, Jetpack Compose, Material 3 — Apache 2.0",
    "AndroidX Media3 (ExoPlayer) — Apache 2.0",
    "Room, DataStore, Navigation — Apache 2.0",
    "Kotlin Coroutines — Apache 2.0",
    "Coil — Apache 2.0",
    "Reorderable (Calvin Liang) — Apache 2.0",
    "Radio Browser API — community station directory"
)
