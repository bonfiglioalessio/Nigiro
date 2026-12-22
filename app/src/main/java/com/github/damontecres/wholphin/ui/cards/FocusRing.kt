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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

/** Nothing moves before this, so the cards crossed while holding an arrow key stay cheap */
private const val SPIN_DELAY_MS = 100L
private const val SECONDS_PER_TURN = 2.2f

/** Then the ring is still and plain, so a TV left on Home doesn't redraw forever */
internal const val SPIN_SECONDS = 15f
private const val SPIN_FADE_SECONDS = .4f

/** The plain ring under the light while it turns */
private const val SPINNING_RING_ALPHA = .28f

/** The light that runs around the ring: white with a long tail behind it, as position in the turn (clockwise) */
private val LightColors =
    listOf(0f, 0f, 1f, 0f).map { Color.White.copy(alpha = it).toArgb() }.toIntArray()
private val LightStops = floatArrayOf(0f, .35f, .97f, 1f)

/** The reflection that crosses the card once */
internal const val SHINE_SECONDS = .7f
private const val SHINE_ALPHA = .35f
private const val SHINE_WIDTH = .22f

/** Horizontal shift of the slanted reflection per px of height (20 degrees from vertical) */
private const val SHINE_SLANT = .364f

/** How visible the light is [seconds] after it started: there from the first frame, fades out at the end */
internal fun ringLightAlpha(seconds: Float): Float = ((SPIN_SECONDS - seconds) / SPIN_FADE_SECONDS).coerceIn(0f, 1f)

/** Clockwise rotation of the light. It starts from the top, while a sweep gradient starts from the right */
internal fun ringLightDegrees(seconds: Float): Float = (seconds / SECONDS_PER_TURN % 1f) * 360f - 90f

/** Position of the reflection, 0 to 1 slowing down towards the end, or null when it isn't on the card */
internal fun shineProgress(seconds: Float): Float? {
    if (seconds <= 0f || seconds >= SHINE_SECONDS) return null
    val left = 1f - seconds / SHINE_SECONDS
    return 1f - left * left
}

/**
 * Border of the focused card: a white light runs around it for [SPIN_SECONDS], and a reflection crosses the card once.
 *
 * Only the draw phase of its own layer runs meanwhile: the card under it isn't recomposed or recorded again.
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
            // After the reflection every other frame is enough (25 fps on the TV): drawing all of them keeps the
            // render pipeline full and half a core busy
            if (seconds >= SHINE_SECONDS) withFrameNanos { }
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
                val center = Offset(size.width / 2f, size.height / 2f)
                val matrix = Matrix()
                val sweep = SweepGradient(center.x, center.y, LightColors, LightStops)
                val light =
                    object : ShaderBrush() {
                        override fun createShader(size: Size) = sweep
                    }
                val shineWidth = size.width * SHINE_WIDTH
                val slant = size.height * SHINE_SLANT
                val clear = Color.White.copy(alpha = 0f)
                val shine =
                    Brush.linearGradient(
                        colors = listOf(clear, Color.White.copy(alpha = SHINE_ALPHA), clear),
                        start = Offset.Zero,
                        end = Offset(shineWidth, shineWidth * SHINE_SLANT),
                    )
                // Wide enough for the whole slanted band, whose lower end is further left
                val shineSize = Size(slant + shineWidth * (1f + SHINE_SLANT * SHINE_SLANT), size.height)
                onDrawBehind {
                    shineProgress(seconds)?.let { progress ->
                        val from = -(shineSize.width - slant)
                        translate(left = from + (size.width + slant - from) * progress) {
                            drawRect(brush = shine, topLeft = Offset(-slant, 0f), size = shineSize)
                        }
                    }
                    val lightAlpha = ringLightAlpha(seconds)
                    drawRoundRect(
                        color = color,
                        topLeft = ring.topLeft,
                        size = ring.size,
                        cornerRadius = ring.cornerRadius,
                        style = ring.stroke,
                        alpha = 1f - (1f - SPINNING_RING_ALPHA) * lightAlpha,
                    )
                    if (lightAlpha > 0f) {
                        matrix.setRotate(ringLightDegrees(seconds), center.x, center.y)
                        sweep.setLocalMatrix(matrix)
                        drawRoundRect(
                            brush = light,
                            topLeft = ring.topLeft,
                            size = ring.size,
                            cornerRadius = ring.cornerRadius,
                            style = ring.stroke,
                            alpha = lightAlpha,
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
