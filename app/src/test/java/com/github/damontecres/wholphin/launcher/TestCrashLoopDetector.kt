package com.github.damontecres.wholphin.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestCrashLoopDetector {
    @Test
    fun twoStartsWithinWindow_doNotTriggerSafeMode() {
        val detector = CrashLoopDetector(windowMs = 15_000L, threshold = 3)

        val (t1, list1) = detector.recordStart(emptyList(), nowMs = 1_000L)
        assertFalse(t1)
        assertEquals(listOf(1_000L), list1)

        val (t2, list2) = detector.recordStart(list1, nowMs = 5_000L)
        assertFalse(t2)
        assertEquals(listOf(1_000L, 5_000L), list2)
    }

    @Test
    fun thirdStartWithinWindow_triggersSafeModeAndClearsHistory() {
        val detector = CrashLoopDetector(windowMs = 15_000L, threshold = 3)

        val (_, list1) = detector.recordStart(emptyList(), nowMs = 1_000L)
        val (_, list2) = detector.recordStart(list1, nowMs = 6_000L)
        val (triggered, list3) = detector.recordStart(list2, nowMs = 10_000L)

        assertTrue(triggered)
        assertEquals(emptyList<Long>(), list3)
    }

    @Test
    fun startsOutsideWindow_doNotTriggerSafeMode() {
        val detector = CrashLoopDetector(windowMs = 15_000L, threshold = 3)

        val (_, list1) = detector.recordStart(emptyList(), nowMs = 1_000L)
        val (_, list2) = detector.recordStart(list1, nowMs = 10_000L)
        val (triggered, list3) = detector.recordStart(list2, nowMs = 20_000L)

        assertFalse(triggered)
        assertEquals(listOf(10_000L, 20_000L), list3)
    }

    @Test
    fun parseAndFormatTimestamps_roundTripAndIgnoreInvalid() {
        val detector = CrashLoopDetector()
        assertEquals(listOf(100L, 200L), detector.parseTimestamps("100, bad, 200"))
        assertEquals("100,200", detector.formatTimestamps(listOf(100L, 200L)))
        assertEquals(emptyList<Long>(), detector.parseTimestamps(null))
    }
}
