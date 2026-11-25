package de.wikaar.wikarradio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.wikaar.wikarradio.data.ThemeMode

/** Palette taken from the design package (design/screens, SVG mock-ups). */
@Immutable
data class WikarColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val field: Color,
    val navBar: Color,
    val text: Color,
    val textSecondary: Color,
    val navInactive: Color,
    val accent: Color,
    val avatar: Color,
    val info: Color,
    val onInfo: Color,
    val heroStart: Color = Color(0xFF123A64),
    val heroEnd: Color = Color(0xFF176F9C),
    val heroRingOuter: Color = Color(0xFF0C2947),
    val heroRingInner: Color = Color(0xFF1C5A83),
    val onHero: Color = Color.White,
    val onHeroSecondary: Color = Color(0xFFD3E9F8),
    val heroLive: Color = Color(0xFFBDE7FF),
    val heroWaves: Color = Color(0xFF78D6FF),
    val favorite: Color = Color(0xFFFF6685),
    val error: Color
) {
    val heroBrush: Brush get() = Brush.linearGradient(listOf(heroStart, heroEnd))
}

val DarkWikarColors = WikarColors(
    isDark = true,
    background = Color(0xFF0B1420),
    card = Color(0xFF14283C),
    field = Color(0xFF1B3047),
    navBar = Color(0xFF122235),
    text = Color(0xFFF2F7FC),
    textSecondary = Color(0xFF9DB0C3),
    navInactive = Color(0xFF8DA3B8),
    accent = Color(0xFF4BA5FF),
    avatar = Color(0xFF1F6092),
    info = Color(0xFF123A64),
    onInfo = Color(0xFFDDEEFF),
    error = Color(0xFFFF8A8A)
)

val LightWikarColors = WikarColors(
    isDark = false,
    background = Color(0xFFF2F6FB),
    card = Color(0xFFFFFFFF),
    field = Color(0xFFE5EDF5),
    navBar = Color(0xFFFFFFFF),
    text = Color(0xFF15283B),
    textSecondary = Color(0xFF63778B),
    navInactive = Color(0xFF8293A4),
    accent = Color(0xFF2F8FEF),
    avatar = Color(0xFF1F6092),
    info = Color(0xFFDCEEFF),
    onInfo = Color(0xFF1C5A91),
    error = Color(0xFFC62828)
)

val LocalWikarColors = staticCompositionLocalOf { DarkWikarColors }

object WikarTheme {
    val colors: WikarColors @Composable get() = LocalWikarColors.current
}

object WikarShapes {
    val card = RoundedCornerShape(22.dp)
    val hero = RoundedCornerShape(28.dp)
    val field = RoundedCornerShape(16.dp)
    val tile = RoundedCornerShape(18.dp)
    val pill = RoundedCornerShape(50)
}

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun WikarRadioTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) DarkWikarColors else LightWikarColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent, onPrimary = Color.White,
            background = colors.background, onBackground = colors.text,
            surface = colors.card, onSurface = colors.text,
            surfaceVariant = colors.field, onSurfaceVariant = colors.textSecondary,
            surfaceContainerHigh = colors.card, surfaceContainer = colors.card,
            secondaryContainer = colors.info, onSecondaryContainer = colors.onInfo,
            error = colors.error
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = Color.White,
            background = colors.background, onBackground = colors.text,
            surface = colors.card, onSurface = colors.text,
            surfaceVariant = colors.field, onSurfaceVariant = colors.textSecondary,
            surfaceContainerHigh = colors.card, surfaceContainer = colors.card,
            secondaryContainer = colors.info, onSecondaryContainer = colors.onInfo,
            error = colors.error
        )
    }
    CompositionLocalProvider(LocalWikarColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = Shapes(small = WikarShapes.field, medium = WikarShapes.tile, large = WikarShapes.card),
            content = content
        )
    }
}
