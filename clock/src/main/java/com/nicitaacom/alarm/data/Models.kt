package com.nicitaacom.alarm.data

import com.nicitaacom.alarm.logic.percentToDb
import org.json.JSONArray
import org.json.JSONObject

/** How one alarm or timer rings. [songPath] null = the phone's default alarm sound. */
data class RingSettings(
    /** 0 = the loudest this phone can ring, -60 = almost silent */
    val volumeDb: Float = -10f,
    val songPath: String? = null,
    val songName: String? = null,
    val vibrate: Boolean = true,
    val sound: Boolean = true,
) {
    /** Without an own song, the given one plays. */
    fun withDefaultSong(path: String?, name: String?): RingSettings =
        if (songPath == null) copy(songPath = path, songName = name) else this

    fun toJson(): JSONObject = JSONObject()
        .put("volumeDb", volumeDb.toDouble())
        .put("songPath", songPath)
        .put("songName", songName)
        .put("vibrate", vibrate)
        .put("sound", sound)

    companion object {
        fun fromJson(json: JSONObject) = RingSettings(
            volumeDb = if (json.has("volumeDb")) {
                json.getDouble("volumeDb").toFloat()
            } else {
                percentToDb(json.getInt("volume"))
            },
            songPath = json.stringOrNull("songPath"),
            songName = json.stringOrNull("songName"),
            vibrate = json.getBoolean("vibrate"),
            sound = json.getBoolean("sound"),
        )
    }
}

/** How a ringing alarm is stopped. A timer is always stopped by [TAP]. */
enum class StopMethod { TAP, SWIPE, TYPE }

/** What the settings screen holds. */
data class ClockSettings(
    val stopMethod: StopMethod = StopMethod.TAP,
    /** the text to type when [stopMethod] is [StopMethod.TYPE] */
    val stopText: String = "",
    val silenceMinutes: Int = 1,
    val snoozeMinutes: Int = 10,
    /** 0 = an alarm starts at its full volume */
    val alarmRampSeconds: Int = 0,
    /** for a timer without its own song, null = the phone's default alarm sound */
    val timerSongPath: String? = null,
    val timerSongName: String? = null,
    val timerRampSeconds: Int = 10,
    val timerVibrate: Boolean = false,
) {
    /** With no text to type there is nothing to ask for, so 1 tap stops. */
    val usedStopMethod: StopMethod
        get() = if (stopMethod == StopMethod.TYPE && stopText.isBlank()) StopMethod.TAP else stopMethod

    fun toJson(): JSONObject = JSONObject()
        .put("stopMethod", stopMethod.name)
        .put("stopText", stopText)
        .put("silenceMinutes", silenceMinutes)
        .put("snoozeMinutes", snoozeMinutes)
        .put("alarmRampSeconds", alarmRampSeconds)
        .put("timerSongPath", timerSongPath)
        .put("timerSongName", timerSongName)
        .put("timerRampSeconds", timerRampSeconds)
        .put("timerVibrate", timerVibrate)

    companion object {
        fun fromJson(json: JSONObject) = ClockSettings(
            stopMethod = StopMethod.valueOf(json.getString("stopMethod")),
            stopText = json.getString("stopText"),
            silenceMinutes = json.getInt("silenceMinutes"),
            snoozeMinutes = json.getInt("snoozeMinutes"),
            alarmRampSeconds = json.getInt("alarmRampSeconds"),
            timerSongPath = json.stringOrNull("timerSongPath"),
            timerSongName = json.stringOrNull("timerSongName"),
            timerRampSeconds = json.getInt("timerRampSeconds"),
            timerVibrate = json.getBoolean("timerVibrate"),
        )
    }
}

data class Alarm(
    /** 0 = not saved yet */
    val id: Long = 0,
    val hour: Int = 7,
    val minute: Int = 0,
    /** 1 = Monday .. 7 = Sunday, empty = rings once */
    val days: Set<Int> = emptySet(),
    val name: String = "",
    val imagePath: String? = null,
    val ring: RingSettings = RingSettings(),
    val enabled: Boolean = true,
    val snoozeAt: Long? = null,
) {
    val isOn: Boolean get() = enabled || snoozeAt != null

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("hour", hour)
        .put("minute", minute)
        .put("days", JSONArray(days.sorted()))
        .put("name", name)
        .put("imagePath", imagePath)
        .put("ring", ring.toJson())
        .put("enabled", enabled)
        .put("snoozeAt", snoozeAt)

    companion object {
        fun fromJson(json: JSONObject): Alarm {
            val days = json.getJSONArray("days")
            return Alarm(
                id = json.getLong("id"),
                hour = json.getInt("hour"),
                minute = json.getInt("minute"),
                days = (0 until days.length()).map { days.getInt(it) }.toSet(),
                name = json.getString("name"),
                imagePath = json.stringOrNull("imagePath"),
                ring = RingSettings.fromJson(json.getJSONObject("ring")),
                enabled = json.getBoolean("enabled"),
                snoozeAt = json.longOrNull("snoozeAt"),
            )
        }
    }
}

/** A saved timer such as "eggs, 12 min". */
data class TimerPreset(
    val id: Long,
    val name: String,
    val seconds: Int,
    val ring: RingSettings,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("seconds", seconds)
        .put("ring", ring.toJson())

    companion object {
        fun fromJson(json: JSONObject) = TimerPreset(
            id = json.getLong("id"),
            name = json.getString("name"),
            seconds = json.getInt("seconds"),
            ring = RingSettings.fromJson(json.getJSONObject("ring")),
        )
    }
}

data class RunningTimer(
    val id: Long,
    val name: String,
    val seconds: Int,
    /** wall clock millis, meaningless while paused */
    val endAt: Long,
    val pausedRemaining: Long? = null,
    val ring: RingSettings,
) {
    fun remaining(now: Long): Long = pausedRemaining ?: (endAt - now).coerceAtLeast(0)

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("seconds", seconds)
        .put("endAt", endAt)
        .put("pausedRemaining", pausedRemaining)
        .put("ring", ring.toJson())

    companion object {
        fun fromJson(json: JSONObject) = RunningTimer(
            id = json.getLong("id"),
            name = json.getString("name"),
            seconds = json.getInt("seconds"),
            endAt = json.getLong("endAt"),
            pausedRemaining = json.longOrNull("pausedRemaining"),
            ring = RingSettings.fromJson(json.getJSONObject("ring")),
        )
    }
}

/** A stopped stopwatch time kept under a name, such as "plank record". */
data class SavedTime(
    val id: Long,
    val name: String,
    val millis: Long,
    val savedAt: Long,
    val laps: List<Long> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("millis", millis)
        .put("savedAt", savedAt)
        .put("laps", JSONArray(laps))

    companion object {
        fun fromJson(json: JSONObject): SavedTime {
            val laps = json.getJSONArray("laps")
            return SavedTime(
                id = json.getLong("id"),
                name = json.getString("name"),
                millis = json.getLong("millis"),
                savedAt = json.getLong("savedAt"),
                laps = (0 until laps.length()).map { laps.getLong(it) },
            )
        }
    }
}

fun JSONObject.stringOrNull(key: String): String? = if (isNull(key)) null else getString(key)

fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)
