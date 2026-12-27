package com.nicitaacom.alarm.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * The stopwatch survives a closed screen because only its start moment is stored, never a ticking
 * value. [startedElapsed] is steady but restarts from 0 on every reboot, so after a reboot
 * (a different [bootCount]) the wall clock start is used.
 */
data class Stopwatch(
    val running: Boolean = false,
    val accumulated: Long = 0,
    val startedElapsed: Long = 0,
    val startedWall: Long = 0,
    val bootCount: Int = 0,
    val laps: List<Long> = emptyList(),
) {
    fun millis(nowElapsed: Long, nowWall: Long, currentBootCount: Int): Long {
        if (!running) return accumulated
        val sinceStart =
            if (currentBootCount == bootCount) nowElapsed - startedElapsed else nowWall - startedWall
        return accumulated + sinceStart.coerceAtLeast(0)
    }

    fun start(nowElapsed: Long, nowWall: Long, currentBootCount: Int): Stopwatch = copy(
        running = true,
        startedElapsed = nowElapsed,
        startedWall = nowWall,
        bootCount = currentBootCount,
    )

    fun stop(nowElapsed: Long, nowWall: Long, currentBootCount: Int): Stopwatch = copy(
        running = false,
        accumulated = millis(nowElapsed, nowWall, currentBootCount),
    )

    fun toJson(): JSONObject = JSONObject()
        .put("running", running)
        .put("accumulated", accumulated)
        .put("startedElapsed", startedElapsed)
        .put("startedWall", startedWall)
        .put("bootCount", bootCount)
        .put("laps", JSONArray(laps))

    companion object {
        fun fromJson(json: JSONObject): Stopwatch {
            val laps = json.getJSONArray("laps")
            return Stopwatch(
                running = json.getBoolean("running"),
                accumulated = json.getLong("accumulated"),
                startedElapsed = json.getLong("startedElapsed"),
                startedWall = json.getLong("startedWall"),
                bootCount = json.getInt("bootCount"),
                laps = (0 until laps.length()).map { laps.getLong(it) },
            )
        }
    }
}
