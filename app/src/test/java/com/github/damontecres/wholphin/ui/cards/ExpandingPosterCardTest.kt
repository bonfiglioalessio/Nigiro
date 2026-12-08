package com.github.damontecres.wholphin.ui.cards

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpandingPosterCardTest {
    @Test
    fun `overlay aligned to poster left when it fits cleanly within viewport`() {
        val offset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = 0f,
                wideWidthPx = 672f,
                viewportWidthPx = 1600f,
            )

        assertEquals(0, offset)

        val middleOffset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = 500f,
                wideWidthPx = 672f,
                viewportWidthPx = 1600f,
            )

        assertEquals(0, middleOffset)
    }

    @Test
    fun `overlay shifts left when near right edge of viewport`() {
        val posterLeftPx = 1300f
        val wideWidthPx = 672f
        val viewportWidthPx = 1600f
        val endMarginPx = 32f

        val offset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = posterLeftPx,
                wideWidthPx = wideWidthPx,
                viewportWidthPx = viewportWidthPx,
                endMarginPx = endMarginPx,
            )

        val expectedLeft = viewportWidthPx - endMarginPx - wideWidthPx
        assertEquals((expectedLeft - posterLeftPx).toInt(), offset)
        assertEquals(viewportWidthPx - endMarginPx, posterLeftPx + offset + wideWidthPx, 1f)
    }

    @Test
    fun `overlay shifts right when poster is partially off-screen left`() {
        val offset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = -90f,
                wideWidthPx = 672f,
                viewportWidthPx = 1600f,
            )

        assertEquals(90, offset)
    }

    @Test
    fun `overlay clamps left edge to zero when viewport is narrower than wide card`() {
        val offset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = 120f,
                wideWidthPx = 672f,
                viewportWidthPx = 500f,
            )

        assertEquals(-120, offset)
    }

    @Test
    fun `returns zero offset for degenerate dimensions`() {
        assertEquals(
            0,
            computeExpandedOverlayOffsetPx(posterLeftPx = 200f, wideWidthPx = 672f, viewportWidthPx = 0f),
        )
        assertEquals(
            0,
            computeExpandedOverlayOffsetPx(posterLeftPx = 200f, wideWidthPx = 0f, viewportWidthPx = 1600f),
        )
    }

    @Test
    fun `top 10 ranked poster uses poster left after rank offset and clamps near right edge`() {
        val slotLeft = 100f
        val rankOffset = 80f
        val wideWidth = 672f
        val viewportWidth = 1600f

        val fitsRightOffset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = slotLeft + rankOffset,
                wideWidthPx = wideWidth,
                viewportWidthPx = viewportWidth,
            )
        assertEquals(0, fitsRightOffset)

        val nearRightSlotLeft = 1150f
        val clampedOffset =
            computeExpandedOverlayOffsetPx(
                posterLeftPx = nearRightSlotLeft + rankOffset,
                wideWidthPx = wideWidth,
                viewportWidthPx = viewportWidth,
            )
        assertEquals((viewportWidth - wideWidth - (nearRightSlotLeft + rankOffset)).toInt(), clampedOffset)
    }
}
