package de.wikaar.wikarradio.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Built-in wallpapers in the W Radio Black & Orange style. Ids are kept so saved choices stay valid. */
data class BuiltinWallpaper(val id: String, val title: String, val start: Color, val end: Color) {
    val brush: Brush get() = Brush.linearGradient(listOf(start, end))
}

val BuiltinWallpapers = listOf(
    BuiltinWallpaper("ocean", "Ember", Color(0xFF08090B), Color(0xFF5A2600)),
    BuiltinWallpaper("midnight", "Graphite", Color(0xFF08090B), Color(0xFF2A2F37)),
    BuiltinWallpaper("aurora", "Amber Glow", Color(0xFF171A20), Color(0xFF8A4A00)),
    BuiltinWallpaper("skyline", "Silver", Color(0xFF20242B), Color(0xFF6E7684))
)

fun builtinWallpaper(id: String?): BuiltinWallpaper? = BuiltinWallpapers.firstOrNull { it.id == id }
