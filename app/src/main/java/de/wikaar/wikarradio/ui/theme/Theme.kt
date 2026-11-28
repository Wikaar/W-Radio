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

/** W Radio palette — "Premium Black & Orange" from the W Radio design package (DESIGN_SPEC.md). */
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
    /** Content drawn on top of [accent] (icons/text on orange buttons and selected chips). */
    val onAccent: Color,
    val avatar: Color,
    val info: Color,
    val onInfo: Color,
    // The hero card stays graphite in both themes: silver text, amber "live" line, orange glow.
    val heroStart: Color = Color(0xFF20242B),
    val heroEnd: Color = Color(0xFF08090B),
    val heroRingOuter: Color = Color(0xFF2A1A0B),
    val heroRingInner: Color = Color(0xFF171A20),
    val onHero: Color = Color(0xFFF5F6F7),
    val onHeroSecondary: Color = Color(0xFFD8DDE5),
    val heroLive: Color = Color(0xFFFFB02E),
    val heroWaves: Color = Color(0xFFFF7A00),
    val favorite: Color,
    val error: Color,
    val divider: Color = if (isDark) Color(0xFF303640) else Color(0xFFE2DED8),
    val amber: Color = Color(0xFFFFB02E),
    val silver: Color = Color(0xFFD8DDE5)
) {
    val heroBrush: Brush get() = Brush.linearGradient(listOf(heroStart, heroEnd))
    /** Orange → amber, for glowing rings, the selected drawer item and the visualizer. */
    val glowBrush: Brush get() = Brush.horizontalGradient(listOf(Color(0xFFFF7A00), Color(0xFFFFB02E)))
    /** Metallic text (the W mark): bright silver in the dark theme, graphite steel in the light one. */
    val metalBrush: Brush get() = if (isDark) {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFAEB7C4), Color(0xFFEEF2F8)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF5A616E), Color(0xFF20242B), Color(0xFF5A616E)))
    }
}

val DarkWikarColors = WikarColors(
    isDark = true,
    background = Color(0xFF08090B),
    card = Color(0xFF171A20),
    field = Color(0xFF20242B),
    navBar = Color(0xFF0E1013),
    text = Color(0xFFF5F6F7),
    textSecondary = Color(0xFFAEB4BE),
    navInactive = Color(0xFF8E96A3),
    accent = Color(0xFFFF7A00),
    onAccent = Color(0xFF08090B),
    avatar = Color(0xFF20242B),
    info = Color(0xFF20242B),
    onInfo = Color(0xFFFFC46B),
    favorite = Color(0xFFFF7A00),
    error = Color(0xFFFF8A80)
)

val LightWikarColors = WikarColors(
    isDark = false,
    background = Color(0xFFF5F4F1),
    card = Color(0xFFFFFFFF),
    field = Color(0xFFECEAE6),
    navBar = Color(0xFFFFFFFF),
    text = Color(0xFF121418),
    textSecondary = Color(0xFF5A616E),
    navInactive = Color(0xFF6B7280),
    // Deeper orange so text/icons keep 4.5:1 contrast on light surfaces.
    accent = Color(0xFFC25600),
    onAccent = Color.White,
    avatar = Color(0xFF303640),
    info = Color(0xFFFFF1E2),
    onInfo = Color(0xFF8A3D00),
    favorite = Color(0xFFC25600),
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
            primary = colors.accent, onPrimary = colors.onAccent,
            background = colors.background, onBackground = colors.text,
            surface = colors.card, onSurface = colors.text,
            surfaceVariant = colors.field, onSurfaceVariant = colors.textSecondary,
            surfaceContainerHigh = colors.card, surfaceContainer = colors.card,
            secondaryContainer = colors.info, onSecondaryContainer = colors.onInfo,
            error = colors.error
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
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
