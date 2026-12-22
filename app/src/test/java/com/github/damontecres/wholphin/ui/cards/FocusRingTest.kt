package com.github.damontecres.wholphin.ui.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRingTest {
    @Test
    fun `light is there from the first frame and gone when the ring stops`() {
        assertEquals(1f, ringLightAlpha(0f), 0f)
        assertEquals(1f, ringLightAlpha(SPIN_SECONDS / 2), 0f)
        assertEquals(.5f, ringLightAlpha(SPIN_SECONDS - .2f), .001f)
        assertEquals(0f, ringLightAlpha(SPIN_SECONDS), 0f)
    }

    @Test
    fun `light starts from the top and makes a turn in 2,2 seconds`() {
        assertEquals(-90f, ringLightDegrees(0f), .01f)
        assertEquals(90f, ringLightDegrees(1.1f), .01f)
        assertEquals(-90f, ringLightDegrees(2.2f), .01f)
    }

    @Test
    fun `reflection crosses the card only once, slowing down`() {
        assertNull(shineProgress(0f))
        assertEquals(.75f, shineProgress(SHINE_SECONDS / 2)!!, .001f)
        assertTrue(shineProgress(SHINE_SECONDS * .99f)!! > .99f)
        assertNull(shineProgress(SHINE_SECONDS))
        assertNull(shineProgress(SPIN_SECONDS))
    }
}
