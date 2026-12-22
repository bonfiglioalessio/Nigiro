package com.github.damontecres.wholphin.ui.cards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.theme.AioTokens
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TOP_10_GLYPH_HEIGHT_FRACTION = 0.80f
private const val TOP_10_OVERLAP_ONE_FRACTION = 0.04f
private const val TOP_10_OVERLAP_FRACTION = 0.075f
private const val TOP_10_MIN_OFFSET_FRACTION = 0.22f
private const val REFERENCE_TEXT_SIZE_PX = 200f

private val UNFOCUSED_STROKE_WIDTH = 4.dp
private val FOCUSED_STROKE_WIDTH = 5.5.dp

private val UnfocusedFillColor = Color(0xFF0C0C0C)
private val UnfocusedStrokeColor = Color(0xFF6B6B6B)
private val FocusedFillColor = AioTokens.OnBrand
private val FocusedStrokeColor = AioTokens.Ring

@Volatile
private var cachedInterBold: Typeface? = null

private fun loadInterBoldTypeface(context: Context): Typeface =
    cachedInterBold
        ?: runCatching { ResourcesCompat.getFont(context.applicationContext, R.font.inter_bold) }
            .getOrNull()
            ?.also { cachedInterBold = it }
        ?: Typeface.DEFAULT_BOLD

internal data class Top10RankLayout(
    val scale: Float,
    val canvasWidthPx: Float,
    val posterOffsetPx: Float,
    val baselineBottomPx: Float,
)

/**
 * Computes geometry for a Netflix-style rank numeral tucked behind the left edge of a poster.
 */
internal fun computeTop10RankLayout(
    rank: Int,
    rawWidth: Float,
    rawHeight: Float,
    cardHeightPx: Float,
    strokePadPx: Float,
): Top10RankLayout? {
    if (rawWidth <= 0f || rawHeight <= 0f || cardHeightPx <= 0f) return null
    val scale = (cardHeightPx * TOP_10_GLYPH_HEIGHT_FRACTION) / rawHeight
    val canvasWidthPx = rawWidth * scale + strokePadPx * 2f
    val overlapPx = cardHeightPx * (if (rank == 1) TOP_10_OVERLAP_ONE_FRACTION else TOP_10_OVERLAP_FRACTION)
    val posterOffsetPx = (canvasWidthPx - overlapPx).coerceAtLeast(cardHeightPx * TOP_10_MIN_OFFSET_FRACTION)
    val baselineBottomPx = cardHeightPx - strokePadPx
    return Top10RankLayout(
        scale = scale,
        canvasWidthPx = canvasWidthPx,
        posterOffsetPx = posterOffsetPx,
        baselineBottomPx = baselineBottomPx,
    )
}

@Immutable
internal data class Top10RankGlyph(
    val rank: Int,
    val rawPath: android.graphics.Path,
    val canvasWidthPx: Int,
    val cardHeightPx: Int,
    val canvasWidth: Dp,
    val posterOffset: Dp,
)

/**
 * Caches rasterized Top 10 rank numerals as bitmaps so the Realtek GPU avoids per-frame SW path mask tessellation.
 */
internal object Top10RankBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(24)

    fun getOrRender(
        rank: Int,
        focused: Boolean,
        widthPx: Int,
        heightPx: Int,
        strokeWidthPx: Float,
        strokeColorArgb: Int,
        fillColorArgb: Int,
        path: android.graphics.Path,
    ): ImageBitmap {
        val key = "${rank}_${focused}_${widthPx}x$heightPx"
        synchronized(cache) {
            cache.get(key)?.let { return it }
        }
        val safeW = widthPx.coerceAtLeast(1)
        val safeH = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeWidthPx
                strokeJoin = Paint.Join.ROUND
                color = strokeColorArgb
            }
        val fillPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColorArgb
            }
        canvas.drawPath(path, strokePaint)
        canvas.drawPath(path, fillPaint)
        return bitmap.asImageBitmap().also { rendered ->
            synchronized(cache) {
                cache.put(key, rendered)
            }
        }
    }

    fun clear() {
        synchronized(cache) {
            cache.evictAll()
        }
    }
}

@Composable
internal fun rememberTop10RankGlyph(
    rank: Int,
    cardHeight: Dp,
): Top10RankGlyph? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cardHeightPx = with(density) { cardHeight.toPx() }
    // Fixed max padding from focused stroke keeps layout identical across focus changes
    val strokePadPx = ceil(with(density) { (FOCUSED_STROKE_WIDTH / 2f).toPx() }) + 1f
    val typeface = remember(context) { loadInterBoldTypeface(context) }

    return remember(rank, cardHeightPx, strokePadPx, typeface) {
        val text = rank.toString()
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = REFERENCE_TEXT_SIZE_PX
                textScaleX = if (rank >= 10) 0.74f else 0.88f
                letterSpacing = if (rank >= 10) -0.06f else 0f
            }
        val rawPath = android.graphics.Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, rawPath)
        val bounds = RectF()
        rawPath.computeBounds(bounds, true)
        val layout =
            computeTop10RankLayout(
                rank = rank,
                rawWidth = bounds.width(),
                rawHeight = bounds.height(),
                cardHeightPx = cardHeightPx,
                strokePadPx = strokePadPx,
            ) ?: return@remember null
        val matrix =
            Matrix().apply {
                postTranslate(-bounds.left, -bounds.bottom)
                postScale(layout.scale, layout.scale)
                postTranslate(strokePadPx, layout.baselineBottomPx)
            }
        rawPath.transform(matrix)
        Top10RankGlyph(
            rank = rank,
            rawPath = rawPath,
            canvasWidthPx = layout.canvasWidthPx.roundToInt().coerceAtLeast(1),
            cardHeightPx = cardHeightPx.roundToInt().coerceAtLeast(1),
            canvasWidth = with(density) { layout.canvasWidthPx.toDp() },
            posterOffset = with(density) { layout.posterOffsetPx.toDp() },
        )
    }
}

/**
 * Pre-rasterized rank numeral drawn from [Top10RankBitmapCache] with zero per-frame path rasterization.
 */
@Composable
internal fun Top10RankNumber(
    glyph: Top10RankGlyph,
    focused: Boolean,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { (if (focused) FOCUSED_STROKE_WIDTH else UNFOCUSED_STROKE_WIDTH).toPx() }
    val strokeColorArgb = (if (focused) FocusedStrokeColor else UnfocusedStrokeColor).toArgb()
    val fillColorArgb = (if (focused) FocusedFillColor else UnfocusedFillColor).toArgb()
    val bitmap =
        remember(glyph, focused, strokeWidthPx, strokeColorArgb, fillColorArgb) {
            Top10RankBitmapCache.getOrRender(
                rank = glyph.rank,
                focused = focused,
                widthPx = glyph.canvasWidthPx,
                heightPx = glyph.cardHeightPx,
                strokeWidthPx = strokeWidthPx,
                strokeColorArgb = strokeColorArgb,
                fillColorArgb = fillColorArgb,
                path = glyph.rawPath,
            )
        }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = modifier.size(glyph.canvasWidth, cardHeight),
    )
}
