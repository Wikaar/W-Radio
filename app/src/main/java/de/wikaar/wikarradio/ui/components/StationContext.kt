package de.wikaar.wikarradio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import de.wikaar.wikarradio.data.Geography
import de.wikaar.wikarradio.data.RadioStation
import java.util.Locale

/** What every station list needs: favourite ids, the current station and the shared actions. */
@Immutable
data class StationContext(
    val favoriteIds: Set<String> = emptySet(),
    val currentId: String? = null,
    val play: (RadioStation, List<RadioStation>) -> Unit = { _, _ -> },
    val toggleFavorite: (RadioStation) -> Unit = {},
    val showDetails: (RadioStation) -> Unit = {}
)

val LocalStationContext = staticCompositionLocalOf { StationContext() }

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

/** "Pop • Bavaria • Germany" (as in the design: genre first) — only fields the catalog really has. */
fun stationSubtitle(station: RadioStation, locale: Locale, showCountry: Boolean = true): String {
    val country = if (showCountry) Geography.countryName(station.countryCode, station.country, locale) else ""
    val genre = station.tagList.firstOrNull()?.replaceFirstChar { it.titlecase(locale) }
    return listOfNotNull(genre, station.state, country).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" • ")
}

fun stationLocation(station: RadioStation, locale: Locale): String =
    station.locationLine(Geography.countryName(station.countryCode, station.country, locale))

/** Convenience row bound to [LocalStationContext]; [queue] is what previous/next will walk through. */
@Composable
fun ContextStationRow(
    station: RadioStation,
    queue: List<RadioStation>,
    showCountry: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    val ctx = LocalStationContext.current
    StationRow(
        station = station,
        subtitle = stationSubtitle(station, currentLocale(), showCountry),
        isFavorite = station.id in ctx.favoriteIds,
        isCurrent = station.id == ctx.currentId,
        onClick = { ctx.play(station, queue) },
        onToggleFavorite = { ctx.toggleFavorite(station) },
        leading = leading
    )
}
