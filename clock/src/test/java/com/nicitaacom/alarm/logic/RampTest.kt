package com.nicitaacom.alarm.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class RampTest {
    @Test
    fun gradualRingRisesToTheChosenVolume() {
        assertEquals(-40f, rampDb(-10f, 0, 10), 0f)
        assertEquals(-25f, rampDb(-10f, 5_000, 10), 0f)
        assertEquals(-10f, rampDb(-10f, 10_000, 10), 0f)
        assertEquals(-10f, rampDb(-10f, 60_000, 10), 0f)
    }

    @Test
    fun zeroSecondsStartsAtTheChosenVolume() {
        assertEquals(-10f, rampDb(-10f, 0, 0), 0f)
    }

    @Test
    fun quietRingNeverStartsBelowTheQuietestVolume() {
        assertEquals(MIN_DB, rampDb(-50f, 0, 10), 0f)
    }
}
