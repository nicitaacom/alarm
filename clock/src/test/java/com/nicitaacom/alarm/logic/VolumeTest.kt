package com.nicitaacom.alarm.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeTest {
    @Test
    fun everyStepOfTheSliderChangesTheLoudness() {
        val steps = ((MAX_DB - MIN_DB) / DB_STEP).toInt()
        val gains = (0..steps).map { playerGain(MIN_DB + it * DB_STEP, streamDb = 0f) }
        gains.zipWithNext().forEach { (quieter, louder) -> assertTrue(quieter < louder) }
        assertEquals(0.001f, gains.first(), 0.00001f)
        assertEquals(1f, gains.last(), 0f)
    }

    @Test
    fun playerMakesUpForAPhoneVolumeThatCouldNotBeRaised() {
        assertEquals(0.1f, playerGain(-40f, streamDb = -20f), 0.00001f)
        // the phone allows no more than -20 dB here, so the song plays unlowered
        assertEquals(1f, playerGain(-10f, streamDb = -20f), 0f)
    }

    @Test
    fun oldPercentsBecomeDifferentVolumes() {
        assertEquals(0f, percentToDb(100), 0f)
        assertEquals(-6f, percentToDb(70), 0f)
        assertEquals(-32f, percentToDb(16), 0f)
        assertEquals(-38.5f, percentToDb(11), 0f)
        assertEquals(-40f, percentToDb(10), 0f)
        assertEquals(-42f, percentToDb(9), 0f)
        assertEquals(-52f, percentToDb(5), 0f)
    }

    @Test
    fun sliderPositionsSnapToHalfDb() {
        assertEquals(-41.5f, snapDb(-41.63f), 0f)
        assertEquals(MIN_DB, snapDb(-80f), 0f)
        assertEquals(MAX_DB, snapDb(3f), 0f)
    }

    @Test
    fun texts() {
        assertEquals("0 dB", dbText(0f))
        assertEquals("0 dB", dbText(-0f))
        assertEquals("\u221242 dB", dbText(-42f))
        assertEquals("\u221242.5 dB", dbText(-42.5f))
    }
}
