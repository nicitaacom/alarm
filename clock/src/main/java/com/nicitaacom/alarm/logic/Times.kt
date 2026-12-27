package com.nicitaacom.alarm.logic

import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.Locale

/** The next moment an alarm set to [hour]:[minute] on [days] (1 = Monday, empty = once) rings. */
fun nextTrigger(hour: Int, minute: Int, days: Set<Int>, now: ZonedDateTime): ZonedDateTime {
    val time = LocalTime.of(hour, minute)
    return (0L..7L).asSequence()
        .map { now.toLocalDate().plusDays(it) }
        .filter { days.isEmpty() || it.dayOfWeek.value in days }
        .map { ZonedDateTime.of(it, time, now.zone) }
        .first { it.isAfter(now) }
}

fun clockText(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

/** A countdown: rounded up, so it shows 00:01 until the very end. */
fun countdownText(millis: Long): String = secondsText((millis + 999) / 1000)

fun secondsText(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    val rest = seconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, rest)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, rest)
    }
}

/** A stopwatch time with hundredths. */
fun stopwatchText(millis: Long): String =
    secondsText(millis / 1000) + String.format(Locale.US, ".%02d", millis % 1000 / 10)

/** "22 min", "1 h 5 min", "2 min 30 s" */
fun spokenDuration(millis: Long): String {
    val seconds = millis / 1000
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    val rest = seconds % 60
    return listOfNotNull(
        "$hours h".takeIf { hours > 0 },
        "$minutes min".takeIf { minutes > 0 },
        "$rest s".takeIf { (rest > 0 && hours == 0L) || seconds == 0L },
    ).joinToString(" ")
}

/** How far away a ring is, rounded up to whole minutes: "in 7 h 12 min". */
fun untilText(millis: Long): String {
    val minutes = (millis + 59_999) / 60_000
    val days = minutes / 1440
    val hours = minutes / 60 % 24
    val rest = minutes % 60
    return "in " + listOfNotNull(
        "$days d".takeIf { days > 0 },
        "$hours h".takeIf { hours > 0 },
        "$rest min".takeIf { rest > 0 || minutes == 0L },
    ).joinToString(" ")
}

val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun daysText(days: Set<Int>): String = when {
    days.isEmpty() -> "Once"
    days.size == 7 -> "Every day"
    days == setOf(1, 2, 3, 4, 5) -> "Weekdays"
    days == setOf(6, 7) -> "Weekends"
    else -> days.sorted().joinToString(" ") { DAY_NAMES[it - 1] }
}
