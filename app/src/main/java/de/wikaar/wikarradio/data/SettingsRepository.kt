package de.wikaar.wikarradio.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class PlayerStyle { STANDARD, COMPACT }

/** "" = no wallpaper, "builtin:<id>" or "custom:<version>" (image copied into app storage). */
@JvmInline
value class WallpaperRef(val value: String) {
    val isNone get() = value.isBlank()
    val builtinId get() = value.removePrefix("builtin:").takeIf { value.startsWith("builtin:") }
    val isCustom get() = value.startsWith("custom:")

    companion object {
        val NONE = WallpaperRef("")
        fun builtin(id: String) = WallpaperRef("builtin:$id")
    }
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val wallpaper: WallpaperRef = WallpaperRef.NONE,
    val playerStyle: PlayerStyle = PlayerStyle.STANDARD,
    val autoplayLast: Boolean = false,
    val autoUpdate: Boolean = true,
    val searchHistory: List<String> = emptyList()
)

object SearchHistory {
    const val MAX = 10

    /** Most recent first, case-insensitive de-duplication, capped at [MAX]. */
    fun add(history: List<String>, query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return history
        return (listOf(q) + history.filterNot { it.equals(q, ignoreCase = true) }).take(MAX)
    }
}

private val Context.settingsStore by preferencesDataStore(name = "wikar_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val PLAYER_STYLE = stringPreferencesKey("player_style")
        val AUTOPLAY = booleanPreferencesKey("autoplay_last")
        val HISTORY = stringPreferencesKey("search_history")
        val MIGRATED = booleanPreferencesKey("legacy_migrated")
        val AUTO_UPDATE = booleanPreferencesKey("auto_update")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
    }

    val settings: Flow<AppSettings> = context.settingsStore.data.map { it.toSettings() }

    private fun Preferences.toSettings() = AppSettings(
        theme = runCatching { ThemeMode.valueOf(this[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
        wallpaper = WallpaperRef(this[Keys.WALLPAPER].orEmpty()),
        playerStyle = runCatching { PlayerStyle.valueOf(this[Keys.PLAYER_STYLE] ?: "STANDARD") }.getOrDefault(PlayerStyle.STANDARD),
        autoplayLast = this[Keys.AUTOPLAY] ?: false,
        autoUpdate = this[Keys.AUTO_UPDATE] ?: true,
        searchHistory = this[Keys.HISTORY].orEmpty().split('\n').filter { it.isNotBlank() }
    )

    suspend fun setTheme(mode: ThemeMode) = context.settingsStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setPlayerStyle(style: PlayerStyle) = context.settingsStore.edit { it[Keys.PLAYER_STYLE] = style.name }
    suspend fun setAutoplay(enabled: Boolean) = context.settingsStore.edit { it[Keys.AUTOPLAY] = enabled }
    suspend fun setAutoUpdate(enabled: Boolean) = context.settingsStore.edit { it[Keys.AUTO_UPDATE] = enabled }

    val lastUpdateCheck: Flow<Long> = context.settingsStore.data.map { it[Keys.LAST_UPDATE_CHECK] ?: 0L }
    suspend fun setLastUpdateCheck(time: Long) = context.settingsStore.edit { it[Keys.LAST_UPDATE_CHECK] = time }

    suspend fun setWallpaper(ref: WallpaperRef) = context.settingsStore.edit { it[Keys.WALLPAPER] = ref.value }

    suspend fun addSearch(query: String) = context.settingsStore.edit { prefs ->
        val current = prefs[Keys.HISTORY].orEmpty().split('\n').filter { it.isNotBlank() }
        prefs[Keys.HISTORY] = SearchHistory.add(current, query.replace('\n', ' ')).joinToString("\n")
    }

    suspend fun clearSearchHistory() = context.settingsStore.edit { it.remove(Keys.HISTORY) }

    val customWallpaperFile: File get() = File(context.filesDir, "wallpaper_custom")

    /** Copies the picked image into app storage, so access survives restarts without URI permissions. */
    suspend fun importWallpaper(uri: Uri): WallpaperRef? = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(context.filesDir, "wallpaper_custom.tmp")
            context.contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                ?: return@runCatching null
            if (tmp.length() == 0L) { tmp.delete(); return@runCatching null }
            customWallpaperFile.delete()
            if (!tmp.renameTo(customWallpaperFile)) {
                tmp.copyTo(customWallpaperFile, overwrite = true)
                tmp.delete()
            }
            WallpaperRef("custom:${System.currentTimeMillis()}")
        }.getOrElse {
            File(context.filesDir, "wallpaper_custom.tmp").delete()
            null
        }
    }

    /** One-time move of settings from version 1.0 (SharedPreferences) into DataStore. */
    suspend fun migrateLegacy() {
        val legacy = context.getSharedPreferences("wikar-radio-settings", Context.MODE_PRIVATE)
        var migrated = false
        context.settingsStore.edit { prefs ->
            if (prefs[Keys.MIGRATED] == true) { migrated = true; return@edit }
            if (legacy.contains("dark_theme")) {
                prefs[Keys.THEME] = if (legacy.getBoolean("dark_theme", true)) ThemeMode.DARK.name else ThemeMode.LIGHT.name
            }
            prefs[Keys.MIGRATED] = true
        }
        if (migrated) return
        legacy.getString("wallpaper_uri", null)?.let { old ->
            importWallpaper(Uri.parse(old))?.let { setWallpaper(it) }
        }
    }
}
