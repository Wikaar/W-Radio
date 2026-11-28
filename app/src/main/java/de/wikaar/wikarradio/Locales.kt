package de.wikaar.wikarradio

import android.content.Context
import android.content.res.Configuration
import android.os.Build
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

private const val LANGUAGE_PREFS = "app-language"

fun setAppLanguage(context: Context, tag: String) {
    context.applicationContext.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE).edit().putString("tag", tag).apply()
    AppCompatDelegate.setApplicationLocales(
        if (tag.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
    )
}

/** Keeps our own copy of the in-app language (read by [restoreAppLanguage]). Call once an AppCompat activity exists. */
fun rememberAppLanguage(context: Context) {
    context.applicationContext.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE).edit().putString("tag", currentLanguageTag()).apply()
}

/**
 * On Android 8–12 AppCompat loads the saved language only when an activity starts, so a process started
 * by Android Auto or the widget would use the system language. Re-apply our copy at app start.
 */
fun restoreAppLanguage(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
    if (!AppCompatDelegate.getApplicationLocales().isEmpty) return
    val tag = context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE).getString("tag", null)
    if (!tag.isNullOrBlank()) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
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
