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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.wikaar.wikarradio.ui.MainViewModel
import de.wikaar.wikarradio.ui.WikarRadioRoot
import de.wikaar.wikarradio.ui.appViewModel
import de.wikaar.wikarradio.ui.screens.WSplashScreen
import de.wikaar.wikarradio.ui.theme.WikarRadioTheme
import de.wikaar.wikarradio.ui.theme.isDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** AppCompatActivity so the in-app language (AppCompat per-app locales) also works on Android 8–12. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        migrateLegacyLanguage()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        // Splash (design screen 01) only on a real cold start, not after rotation or process restore.
        val coldStart = savedInstanceState == null
        setContent {
            val vm = appViewModel { c, _ -> MainViewModel(c) }
            val settings by vm.settings.collectAsStateWithLifecycle()
            var splashDone by rememberSaveable { mutableStateOf(!coldStart) }
            LaunchedEffect(Unit) {
                if (!splashDone) {
                    delay(SPLASH_MILLIS)
                    splashDone = true
                }
            }
            val current = settings
            val dark = current != null && isDarkTheme(current.theme)
            val showSplash = !splashDone || current == null
            DisposableEffect(dark, showSplash) {
                val style = if (dark || showSplash) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            WikarRadioTheme(dark = dark || current == null) {
                Box {
                    if (current != null) WikarRadioRoot(vm, current)
                    AnimatedVisibility(visible = showSplash, enter = EnterTransition.None, exit = fadeOut(tween(350))) {
                        WSplashScreen()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private companion object {
        const val SPLASH_MILLIS = 1300L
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
