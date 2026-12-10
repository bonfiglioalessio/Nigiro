package com.github.damontecres.wholphin.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fades the content under the top edge into [color] once the list is scrolled, so the row cut by the edge doesn't
 * end in a hard line. Drawn over the content (no offscreen layer) and the scroll is read while drawing, so scrolling
 * never recomposes
 */
fun Modifier.topScrollFade(
    state: LazyListState,
    color: Color,
    height: Dp = 48.dp,
): Modifier =
    drawWithContent {
        drawContent()
        if (state.canScrollBackward) {
            val h = height.toPx()
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0f to color,
                        .4f to color.copy(alpha = .75f),
                        1f to Color.Transparent,
                        endY = h,
                    ),
                size = Size(size.width, h),
            )
        }
    }
