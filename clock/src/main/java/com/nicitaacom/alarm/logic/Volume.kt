package com.nicitaacom.alarm.logic

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Volume in dB below the loudest this phone can ring: 0 is the loudest, [MIN_DB] is almost silent. */
const val MIN_DB = -60f
const val MAX_DB = 0f

/** 1 tap on minus or plus, and the grid the slider moves on. */
const val DB_STEP = 0.5f

fun snapDb(db: Float): Float = ((db / DB_STEP).roundToInt() * DB_STEP).coerceIn(MIN_DB, MAX_DB)

/**
 * The multiplier for `MediaPlayer.setVolume` that makes a song ring at [db], when Android's own alarm
 * volume already lowers it by [streamDb]. A player can only make a song quieter, so the most is 1.
 */
fun playerGain(db: Float, streamDb: Float): Float = 10f.pow((db - streamDb) / 20f).coerceIn(0f, 1f)

/** Alarms saved before dB existed hold 5..100 percent. */
fun percentToDb(percent: Int): Float = snapDb(40f * log10(percent.coerceIn(1, 100) / 100f))

/** "−42 dB", "−42.5 dB", "0 dB" */
fun dbText(db: Float): String {
    val size = abs(db)
    val number = if (size % 1f == 0f) size.toInt().toString() else String.format(Locale.US, "%.1f", size)
    return if (size == 0f) "0 dB" else "\u2212$number dB"
}
