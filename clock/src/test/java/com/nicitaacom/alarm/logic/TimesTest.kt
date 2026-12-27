package com.nicitaacom.alarm.logic

import com.nicitaacom.alarm.data.Stopwatch
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimesTest {
    private val zone = ZoneId.of("Europe/Berlin")

    // Sunday 27.12.2026, 12:00
    private val sundayNoon = ZonedDateTime.of(2026, 12, 27, 12, 0, 0, 0, zone)

    private fun at(month: Int, day: Int, hour: Int, minute: Int, year: Int = 2026) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    @Test
    fun onceAlarmLaterTodayRingsToday() {
        assertEquals(at(12, 27, 12, 1), nextTrigger(12, 1, emptySet(), sundayNoon))
    }

    @Test
    fun onceAlarmAtThisMinuteRingsTomorrow() {
        assertEquals(at(12, 28, 12, 0), nextTrigger(12, 0, emptySet(), sundayNoon))
    }

    @Test
    fun weekdayAlarmSetOnSundayRingsOnMonday() {
        assertEquals(at(12, 28, 5, 30), nextTrigger(5, 30, setOf(1, 2, 3, 4, 5), sundayNoon))
    }

    @Test
    fun sundayOnlyAlarmAlreadyPastRingsInAWeek() {
        assertEquals(at(1, 3, 5, 30, year = 2027), nextTrigger(5, 30, setOf(7), sundayNoon))
    }

    @Test
    fun timeSkippedByDaylightSavingMovesForward() {
        // 28.03.2027 has no 02:30 in Berlin: the clock jumps from 02:00 to 03:00
        val before = at(3, 28, 1, 0, year = 2027)
        assertEquals(at(3, 28, 3, 30, year = 2027), nextTrigger(2, 30, emptySet(), before))
    }

    @Test
    fun texts() {
        assertEquals("00:01", countdownText(1))
        assertEquals("12:00", secondsText(720))
        assertEquals("1:00:05", secondsText(3605))
        assertEquals("01:02.34", stopwatchText(62_345))
        assertEquals("22 min", spokenDuration(22 * 60_000L))
        assertEquals("2 min 30 s", spokenDuration(150_000))
        assertEquals("1 h 5 min", spokenDuration(3_900_000))
        assertEquals("0 s", spokenDuration(400))
        assertEquals("in 1 min", untilText(1))
        assertEquals("in 7 h 12 min", untilText((7 * 60 + 12) * 60_000L))
        assertEquals("Weekdays", daysText(setOf(5, 4, 3, 2, 1)))
        assertEquals("Mon Sun", daysText(setOf(7, 1)))
    }

    @Test
    fun stopwatchKeepsCountingAcrossAReboot() {
        val running = Stopwatch().start(nowElapsed = 50_000, nowWall = 1_000_000, currentBootCount = 1)
        assertEquals(10_000, running.millis(nowElapsed = 60_000, nowWall = 9_999_999, currentBootCount = 1))
        // after a reboot the steady clock starts from 0 again, so the wall clock is used
        assertEquals(30_000, running.millis(nowElapsed = 2_000, nowWall = 1_030_000, currentBootCount = 2))
    }

    @Test
    fun typingOverAFilledBoxNeedsNoDelete() {
        for (old in listOf("", "7", "09", "11", "59")) {
            assertEquals("45", typeDigit(typeDigit(old, '4', 59), '5', 59))
            assertEquals("12", typeDigit(typeDigit(old, '1', 23), '2', 23))
        }
        // 1 digit above the limit keeps only the new one
        assertEquals("7", typeDigit("23", '7', 23))
    }

    @Test
    fun stoppedStopwatchKeepsItsTime() {
        val stopped = Stopwatch()
            .start(nowElapsed = 0, nowWall = 0, currentBootCount = 1)
            .stop(nowElapsed = 4_000, nowWall = 4_000, currentBootCount = 1)
        assertEquals(4_000, stopped.millis(nowElapsed = 90_000, nowWall = 90_000, currentBootCount = 1))
    }
}
