package de.wikaar.wikarradio.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.playback.PlayerStatus
import de.wikaar.wikarradio.ui.theme.WikarTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Orange = Color(0xFFFF7A00)
private val Amber = Color(0xFFFFB02E)

/** The metallic "W" of the W Radio mark, drawn as text so it stays sharp at any size and theme. */
@Composable
fun WBrandMark(modifier: Modifier = Modifier, fontSize: TextUnit = 34.sp, brush: Brush = WikarTheme.colors.metalBrush) {
    Text(
        "W", modifier = modifier,
        style = TextStyle(brush = brush, fontSize = fontSize, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
    )
}

/**
 * Brand equalizer bars (design element, not a spectrum analyser: reading real audio would need the
 * microphone permission). Bars move while [active] and settle into a calm static shape otherwise.
 */
@Composable
fun AudioVisualizer(active: Boolean, modifier: Modifier = Modifier, bars: Int = 24, reflection: Boolean = true) {
    val phase by if (active) {
        rememberInfiniteTransition(label = "eq").animateFloat(
            0f, (2 * PI).toFloat(),
            infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "eqPhase"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.6f) }
    }
    Canvas(modifier) {
        val gap = size.width / (bars * 3f)
        val barWidth = gap * 2f
        val baseline = if (reflection) size.height * 0.78f else size.height
        val maxH = baseline
        val center = (bars - 1) / 2f
        for (i in 0 until bars) {
            // Taller in the middle, like the design's splash equalizer.
            val envelope = 1f - (abs(i - center) / center) * 0.55f
            val wave = if (active) 0.25f + 0.75f * abs(sin(phase + i * 0.62f) * sin(phase * 0.5f + i * 0.27f + 1f))
            else 0.25f + 0.35f * abs(sin(i * 0.9f + phase))
            val h = (maxH * envelope * wave).coerceAtLeast(barWidth)
            val x = gap / 2 + i * (barWidth + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Amber, Orange), startY = baseline - h, endY = baseline),
                topLeft = Offset(x, baseline - h), size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 3)
            )
            if (reflection) {
                val rh = h * 0.28f
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Orange.copy(alpha = .35f), Color.Transparent), startY = baseline + 2, endY = baseline + 2 + rh),
                    topLeft = Offset(x, baseline + 2), size = Size(barWidth, rh),
                    cornerRadius = CornerRadius(barWidth / 3)
                )
            }
        }
    }
}

/**
 * Light-ribbon wave from the design mockups (splash and drawer backgrounds): a tight bundle of thin hot
 * strands sweeping up in one S-curve inside a wide soft glow, over an orange bloom.
 * The glow is layered strokes (no blur), so it looks the same on every Android version.
 */
@Composable
fun BottomGlowWaves(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val hot = Color(0xFFFFE2A8)
        val mid = Color(0xFFFF8A1A)
        // Bloom under the ribbon; fades out before the edges so no box shows.
        drawRect(
            Brush.radialGradient(
                listOf(Orange.copy(alpha = .32f), Orange.copy(alpha = .10f), Color.Transparent),
                center = Offset(w * 0.42f, h * 0.72f), radius = h * 0.7f
            )
        )
        fun strand(t: Float) = Path().apply {
            moveTo(-w * 0.12f, h * (0.80f + 0.03f * t))
            cubicTo(
                w * 0.26f, h * (1.04f + 0.02f * t),
                w * 0.50f, h * (0.30f + 0.12f * t),
                w * 1.12f, h * (0.16f + 0.20f * t)
            )
        }
        // Warm liquid light under the ribbon.
        val under = strand(1f).apply {
            lineTo(w * 1.12f, h * 1.05f)
            lineTo(-w * 0.12f, h * 1.05f)
            close()
        }
        drawPath(under, Brush.verticalGradient(listOf(Orange.copy(alpha = .02f), Orange.copy(alpha = .18f), Amber.copy(alpha = .26f)), startY = 0f, endY = h))
        // Bright across the middle of the screen, fading into both edges.
        fun along(color: Color, alpha: Float) = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.18f to color.copy(alpha = alpha * 0.7f),
            0.42f to color.copy(alpha = alpha),
            0.75f to color.copy(alpha = alpha * 0.8f),
            1f to color.copy(alpha = alpha * 0.15f),
            startX = 0f, endX = w
        )
        val core = strand(0.4f)
        drawPath(core, along(Orange, .10f), style = Stroke(width = 40.dp.toPx(), cap = StrokeCap.Round))
        drawPath(core, along(mid, .16f), style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round))
        val strands = 7
        for (i in 0 until strands) {
            val t = i / (strands - 1f)
            val a = (1f - kotlin.math.abs(t - 0.4f) * 1.3f).coerceIn(0.3f, 1f)
            val path = strand(t)
            drawPath(path, along(mid, .18f * a), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, along(Amber, .50f * a), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, along(hot, .95f * a), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Play/pause as in the design: dark disc with a glowing orange ring; a spinner while connecting. */
@Composable
fun GlowPlayButton(status: PlayerStatus, onClick: () -> Unit, size: Dp) {
    val c = WikarTheme.colors
    val playing = status == PlayerStatus.PLAYING || status == PlayerStatus.BUFFERING ||
        status == PlayerStatus.LOADING || status == PlayerStatus.RECONNECTING
    val busy = status == PlayerStatus.LOADING || status == PlayerStatus.BUFFERING || status == PlayerStatus.RECONNECTING
    val label = stringResource(if (playing) R.string.action_pause else R.string.action_play)
    Surface(
        onClick = onClick, shape = CircleShape,
        color = if (c.isDark) Color(0xFF111317) else c.card,
        modifier = Modifier
            .size(size)
            .shadow(if (c.isDark) 18.dp else 6.dp, CircleShape, ambientColor = Orange, spotColor = Orange)
            .border(size * 0.055f, c.glowBrush, CircleShape)
            .semantics { contentDescription = label }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (busy) CircularProgressIndicator(color = c.accent.copy(alpha = .6f), strokeWidth = 2.dp, modifier = Modifier.size(size * 0.78f))
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                tint = if (c.isDark) Color.White else c.accent, modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
