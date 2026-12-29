package com.nicitaacom.alarm.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopTest {
    @Test
    fun typedTextStopsWhateverItsCapitalsAre() {
        assertTrue(typedMatches(" I am UP ", "i am up"))
        assertFalse(typedMatches("i am u", "i am up"))
    }

    @Test
    fun swipeRightStopsAndSwipeLeftSnoozes() {
        assertEquals(SwipeResult.STOP, swipeResult(80f, 100f))
        assertEquals(SwipeResult.SNOOZE, swipeResult(-80f, 100f))
    }

    @Test
    fun shortSwipeDoesNothing() {
        assertEquals(SwipeResult.NONE, swipeResult(60f, 100f))
        assertEquals(SwipeResult.NONE, swipeResult(-60f, 100f))
        assertEquals(SwipeResult.NONE, swipeResult(0f, 0f))
    }
}
