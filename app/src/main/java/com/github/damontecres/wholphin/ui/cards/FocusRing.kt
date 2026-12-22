package com.github.damontecres.wholphin.ui.cards

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

/** The ring is still at first: right after a focus change the row scrolls and the card widens */
private const val SPIN_DELAY_MS = 350L
private const val SECONDS_PER_TURN = 3f

/** Then the ring is still again, so a TV left on Home doesn't redraw forever */
internal const val SPIN_SECONDS = 15f
private const val SPIN_FADE_SECONDS = .4f

/** The plain ring under the gradient while it turns */
private const val SPINNING_RING_ALPHA = .25f

/** Conic gradient of the ring: colour and position in the turn, clockwise */
private val RingGradient =
    listOf(
        0f to Color(0x00F472B6),
        .05f to Color(0x00F472B6),
        .10f to Color(0xFFF472B6),
        .18f to Color(0xFFC084FC),
        .26f to Color(0xFF818CF8),
        .34f to Color(0xFF38BDF8),
        .42f to Color(0xFF2DD4BF),
        .46f to Color(0xFFFBBF24),
        .52f to Color(0x00FBBF24),
        1f to Color(0x00F472B6),
    )
private val RingGradientColors = RingGradient.map { it.second.toArgb() }.toIntArray()
private val RingGradientStops = RingGradient.map { it.first }.toFloatArray()

/** Inner glow: wider and fainter strokes of the same gradient (a blur is too slow on the TV), as width to alpha */
private val RingGlow = listOf(5f to .12f, 2.5f to .22f)

/** How visible the turning gradient is [seconds] after it started: fades in, stays, fades out */
internal fun ringGradientAlpha(seconds: Float): Float =
    minOf(seconds / SPIN_FADE_SECONDS, (SPIN_SECONDS - seconds) / SPIN_FADE_SECONDS).coerceIn(0f, 1f)

/** Clockwise rotation of the gradient. It starts from the top, while a sweep gradient starts from the right */
internal fun ringGradientDegrees(seconds: Float): Float = (seconds / SECONDS_PER_TURN % 1f) * 360f - 90f

/**
 * Border of the focused card: a plain ring, then a coloured gradient that runs around it for [SPIN_SECONDS].
 *
 * Only the draw phase of its own layer runs while it turns: the card under it isn't recomposed or recorded again.
 * Frame times are used instead of an Animatable because the TV's animator scale is not 1.
 */
@Composable
internal fun BoxScope.FocusRing(
    shape: Shape,
    color: Color,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        delay(SPIN_DELAY_MS)
        val start = withFrameNanos { it }
        while (seconds < SPIN_SECONDS) {
            withFrameNanos { seconds = ((it - start) / 1e9f).coerceAtMost(SPIN_SECONDS) }
        }
    }
    Box(
        modifier
            .matchParentSize()
            .graphicsLayer()
            .drawWithCache {
                val radius =
                    when (val outline = shape.createOutline(size, layoutDirection, this)) {
                        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
                        else -> 0f
                    }
                val ring = RingStroke(size, radius, width.toPx())
                val glow = RingGlow.map { (scale, alpha) -> RingStroke(size, radius, width.toPx() * scale) to alpha }
                val center = Offset(size.width / 2f, size.height / 2f)
                val matrix = Matrix()
                val sweep = SweepGradient(center.x, center.y, RingGradientColors, RingGradientStops)
                val brush =
                    object : ShaderBrush() {
                        override fun createShader(size: Size) = sweep
                    }
                onDrawBehind {
                    val gradientAlpha = ringGradientAlpha(seconds)
                    drawRoundRect(
                        color = color,
                        topLeft = ring.topLeft,
                        size = ring.size,
                        cornerRadius = ring.cornerRadius,
                        style = ring.stroke,
                        alpha = 1f - (1f - SPINNING_RING_ALPHA) * gradientAlpha,
                    )
                    if (gradientAlpha > 0f) {
                        matrix.setRotate(ringGradientDegrees(seconds), center.x, center.y)
                        sweep.setLocalMatrix(matrix)
                        glow.forEach { (glowRing, alpha) ->
                            drawRoundRect(
                                brush = brush,
                                topLeft = glowRing.topLeft,
                                size = glowRing.size,
                                cornerRadius = glowRing.cornerRadius,
                                style = glowRing.stroke,
                                alpha = alpha * gradientAlpha,
                            )
                        }
                        drawRoundRect(
                            brush = brush,
                            topLeft = ring.topLeft,
                            size = ring.size,
                            cornerRadius = ring.cornerRadius,
                            style = ring.stroke,
                            alpha = gradientAlpha,
                        )
                    }
                }
            },
    )
}

/** A stroke of [strokeWidth] px drawn fully inside a card of [cardSize] */
private class RingStroke(
    cardSize: Size,
    cardRadius: Float,
    strokeWidth: Float,
) {
    val stroke = Stroke(strokeWidth)
    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
    val size =
        Size(
            (cardSize.width - strokeWidth).coerceAtLeast(0f),
            (cardSize.height - strokeWidth).coerceAtLeast(0f),
        )
    val cornerRadius = CornerRadius((cardRadius - strokeWidth / 2f).coerceAtLeast(0f))
}
