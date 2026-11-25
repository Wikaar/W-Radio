package de.wikaar.wikarradio

import android.graphics.Color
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

/** AppCompatActivity so the in-app language (AppCompat per-app locales) also works on Android 8–12. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        migrateLegacyLanguage()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

    /** Version 1.0 stored the language in its own preferences; hand it over to AppCompat once. */
    private fun migrateLegacyLanguage() {
        val legacy = getSharedPreferences("wikar-radio-settings", MODE_PRIVATE)
        val lang = legacy.getString("language", null) ?: return
        if (currentLanguageTag().isEmpty() && lang in SUPPORTED_LANGUAGES) setAppLanguage(lang)
        legacy.edit().remove("language").apply()
    }
}
