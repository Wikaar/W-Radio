package de.wikaar.wikarradio

import android.app.SearchManager
import android.content.Intent
import android.graphics.Color
import android.provider.MediaStore
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.wikaar.wikarradio.ui.MainViewModel
import de.wikaar.wikarradio.ui.WikarRadioRoot
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.theme.WikarRadioTheme
import de.wikaar.wikarradio.ui.theme.isDarkTheme
import kotlinx.coroutines.launch

/** AppCompatActivity so the in-app language (AppCompat per-app locales) also works on Android 8–12. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        migrateLegacyLanguage()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val vm = appViewModel { c, _ -> MainViewModel(c) }
            val settings by vm.settings.collectAsStateWithLifecycle()
            val current = settings ?: return@setContent
            val dark = isDarkTheme(current.theme)
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            WikarRadioTheme(dark = dark) {
                WikarRadioRoot(vm, current)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Voice search: plays the best match for the spoken query (or popular stations for "play some radio"). */
    private fun handleIntent(intent: Intent?) {
        if (intent?.action != MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) return
        val query = intent.getStringExtra(SearchManager.QUERY).orEmpty().trim()
        val container = appContainer
        container.appScope.launch {
            val results = runCatching {
                if (query.isEmpty()) container.stations.popular() else container.stations.search(query, 0, 20)
            }.getOrDefault(emptyList())
            results.firstOrNull()?.let { container.playback.play(it, results) }
        }
    }

    /** Version 1.0 stored the language in its own preferences; hand it over to AppCompat once. */
    private fun migrateLegacyLanguage() {
        val legacy = getSharedPreferences("wikar-radio-settings", MODE_PRIVATE)
        val lang = legacy.getString("language", null) ?: return
        if (currentLanguageTag().isEmpty() && lang in SUPPORTED_LANGUAGES) setAppLanguage(lang)
        legacy.edit().remove("language").apply()
    }
}
