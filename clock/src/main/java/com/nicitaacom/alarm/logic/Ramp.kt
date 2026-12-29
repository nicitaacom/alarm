package com.nicitaacom.alarm.logic

/** How far below the chosen volume a gradual ring starts. */
const val RAMP_DB = 30f

/**
 * The volume [elapsedMillis] after a ring began: it rises from [RAMP_DB] below [chosenDb] and reaches
 * [chosenDb] after [rampSeconds]. 0 seconds = the chosen volume from the start.
 */
fun rampDb(chosenDb: Float, elapsedMillis: Long, rampSeconds: Int): Float {
    if (rampSeconds <= 0) return chosenDb
    val part = (elapsedMillis / (rampSeconds * 1000f)).coerceIn(0f, 1f)
    val from = (chosenDb - RAMP_DB).coerceAtLeast(MIN_DB)
    return from + (chosenDb - from) * part
}
