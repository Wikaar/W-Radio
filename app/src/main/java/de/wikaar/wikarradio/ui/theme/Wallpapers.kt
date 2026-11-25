package de.wikaar.wikarradio.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Built-in wallpapers from the design package (07_wallpapers). */
data class BuiltinWallpaper(val id: String, val title: String, val start: Color, val end: Color) {
    val brush: Brush get() = Brush.linearGradient(listOf(start, end))
}

val BuiltinWallpapers = listOf(
    BuiltinWallpaper("ocean", "Ocean Blue", Color(0xFF0C3155), Color(0xFF1479A8)),
    BuiltinWallpaper("midnight", "Midnight", Color(0xFF101827), Color(0xFF263C58)),
    BuiltinWallpaper("aurora", "Aurora", Color(0xFF123A52), Color(0xFF327B80)),
    BuiltinWallpaper("skyline", "Skyline", Color(0xFF263B58), Color(0xFF6E9DC2))
)

fun builtinWallpaper(id: String?): BuiltinWallpaper? = BuiltinWallpapers.firstOrNull { it.id == id }
