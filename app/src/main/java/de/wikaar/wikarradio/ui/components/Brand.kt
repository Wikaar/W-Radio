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

/** Soft orange light waves along the bottom edge (splash and drawer backgrounds). */
@Composable
fun BottomGlowWaves(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val waves = listOf(
            Triple(0.52f, 0.22f, 0.75f),
            Triple(0.66f, 0.30f, 0.58f),
            Triple(0.78f, 0.15f, 0.42f)
        )
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, Orange.copy(alpha = .12f), Amber.copy(alpha = .20f)),
                startY = h * 0.28f,
                endY = h
            )
        )
        waves.forEachIndexed { index, (y, amp, alpha) ->
            val curve = Path().apply {
                moveTo(-w * 0.1f, h * y)
                cubicTo(w * 0.25f, h * (y - amp), w * 0.55f, h * (y + amp), w * 1.1f, h * (y - amp * 0.6f))
            }
            val fill = Path().apply {
                moveTo(-w * 0.1f, h * y)
                cubicTo(w * 0.25f, h * (y - amp), w * 0.55f, h * (y + amp), w * 1.1f, h * (y - amp * 0.6f))
                lineTo(w * 1.1f, h * 1.08f)
                lineTo(-w * 0.1f, h * 1.08f)
                close()
            }
            val fillTop = (y - amp).coerceAtLeast(0f)
            drawPath(
                fill,
                Brush.verticalGradient(
                    listOf(
                        Orange.copy(alpha = .015f * alpha),
                        Orange.copy(alpha = .10f * alpha),
                        Amber.copy(alpha = .18f * alpha)
                    ),
                    startY = h * fillTop,
                    endY = h
                )
            )
            val glow = Brush.horizontalGradient(
                listOf(Color(0xFFFF6A00).copy(alpha = .12f * alpha), Color(0xFFFFC044).copy(alpha = .12f * alpha), Color(0xFFFF7A00).copy(alpha = .12f * alpha))
            )
            val halo = Brush.horizontalGradient(
                listOf(Color(0xFFFF6A00).copy(alpha = .36f * alpha), Color(0xFFFFC044).copy(alpha = .36f * alpha), Color(0xFFFF7A00).copy(alpha = .36f * alpha))
            )
            val edge = Brush.horizontalGradient(
                listOf(Color(0xFFFF6A00).copy(alpha = alpha), Color(0xFFFFC044).copy(alpha = alpha), Color(0xFFFF7A00).copy(alpha = alpha))
            )
            drawPath(curve, glow, style = Stroke(width = 26.dp.toPx()))
            drawPath(curve, halo, style = Stroke(width = 10.dp.toPx()))
            drawPath(curve, edge, style = Stroke(width = 2.5.dp.toPx()))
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
