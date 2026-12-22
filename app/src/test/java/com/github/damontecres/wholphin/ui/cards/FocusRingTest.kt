package com.github.damontecres.wholphin.ui.cards

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusRingTest {
    @Test
    fun `gradient fades in, stays, and is gone when the ring stops`() {
        assertEquals(0f, ringGradientAlpha(0f), 0f)
        assertEquals(.5f, ringGradientAlpha(.2f), .001f)
        assertEquals(1f, ringGradientAlpha(SPIN_SECONDS / 2), 0f)
        assertEquals(0f, ringGradientAlpha(SPIN_SECONDS), 0f)
    }

    @Test
    fun `gradient starts from the top and makes a turn every three seconds`() {
        assertEquals(-90f, ringGradientDegrees(0f), .01f)
        assertEquals(90f, ringGradientDegrees(1.5f), .01f)
        assertEquals(-90f, ringGradientDegrees(3f), .01f)
    }
}
