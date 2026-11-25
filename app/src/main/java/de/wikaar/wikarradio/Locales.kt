package de.wikaar.wikarradio

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** Languages offered in Settings; an empty tag means "follow the system". */
val SUPPORTED_LANGUAGES = listOf("", "ru", "de", "en")

fun currentLanguageTag(): String {
    val locales = AppCompatDelegate.getApplicationLocales()
    return if (locales.isEmpty) "" else locales[0]?.language.orEmpty()
}

fun setAppLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(
        if (tag.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
    )
}

fun appLocale(context: Context): Locale {
    val locales = AppCompatDelegate.getApplicationLocales()
    return if (!locales.isEmpty) locales[0] ?: Locale.getDefault() else context.resources.configuration.locales[0]
}

/** Context with the in-app language, for strings shown outside activities (service, widget, Android Auto). */
fun localizedContext(context: Context): Context {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return context
    val config = Configuration(context.resources.configuration)
    config.setLocales(LocaleList.forLanguageTags(locales.toLanguageTags()))
    return context.createConfigurationContext(config)
}
