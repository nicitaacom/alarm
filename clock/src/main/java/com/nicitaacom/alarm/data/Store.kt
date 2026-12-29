package com.nicitaacom.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

data class State(
    val alarms: List<Alarm> = emptyList(),
    val presets: List<TimerPreset> = emptyList(),
    val timers: List<RunningTimer> = emptyList(),
    val stopwatch: Stopwatch = Stopwatch(),
    val savedTimes: List<SavedTime> = emptyList(),
    val settings: ClockSettings = ClockSettings(),
)

/**
 * Everything saved, as 1 JSON string. It lives in device protected storage so that an alarm can
 * ring after a reboot, before the phone is unlocked for the 1st time.
 * Read and written on the main thread only.
 */
object Store {
    private const val FILE = "clock"
    private const val KEY = "state"
    private const val KEY_LAST_ID = "lastId"

    private lateinit var preferences: SharedPreferences
    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> get() = mutableState

    fun init(context: Context) {
        preferences = context.createDeviceProtectedStorageContext()
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        preferences.getString(KEY, null)?.let { mutableState.value = parse(JSONObject(it)) }
    }

    fun update(change: (State) -> State) {
        val next = change(mutableState.value)
        mutableState.value = next
        preferences.edit().putString(KEY, serialize(next).toString()).commit()
    }

    fun nextId(): Long {
        val id = preferences.getLong(KEY_LAST_ID, 0) + 1
        preferences.edit().putLong(KEY_LAST_ID, id).commit()
        return id
    }

    fun alarm(id: Long): Alarm? = state.value.alarms.firstOrNull { it.id == id }

    fun timer(id: Long): RunningTimer? = state.value.timers.firstOrNull { it.id == id }

    fun putAlarm(alarm: Alarm) = update { current ->
        val others = current.alarms.filterNot { it.id == alarm.id }
        current.copy(alarms = (others + alarm).sortedWith(compareBy({ it.hour }, { it.minute })))
    }

    fun removeAlarm(id: Long) = update { current ->
        current.copy(alarms = current.alarms.filterNot { it.id == id })
    }

    fun putTimer(timer: RunningTimer) = update { current ->
        val exists = current.timers.any { it.id == timer.id }
        current.copy(
            timers = if (exists) {
                current.timers.map { if (it.id == timer.id) timer else it }
            } else {
                current.timers + timer
            },
        )
    }

    fun removeTimer(id: Long) = update { current ->
        current.copy(timers = current.timers.filterNot { it.id == id })
    }

    private fun serialize(state: State): JSONObject = JSONObject()
        .put("alarms", JSONArray(state.alarms.map { it.toJson() }))
        .put("presets", JSONArray(state.presets.map { it.toJson() }))
        .put("timers", JSONArray(state.timers.map { it.toJson() }))
        .put("stopwatch", state.stopwatch.toJson())
        .put("savedTimes", JSONArray(state.savedTimes.map { it.toJson() }))
        .put("settings", state.settings.toJson())

    private fun parse(json: JSONObject): State = State(
        alarms = json.getJSONArray("alarms").objects(Alarm::fromJson),
        presets = json.getJSONArray("presets").objects(TimerPreset::fromJson),
        timers = json.getJSONArray("timers").objects(RunningTimer::fromJson),
        stopwatch = Stopwatch.fromJson(json.getJSONObject("stopwatch")),
        savedTimes = json.getJSONArray("savedTimes").objects(SavedTime::fromJson),
        // state saved before the settings screen existed has no settings
        settings = json.optJSONObject("settings")?.let(ClockSettings::fromJson) ?: ClockSettings(),
    )

    private fun <T> JSONArray.objects(read: (JSONObject) -> T): List<T> =
        (0 until length()).map { read(getJSONObject(it)) }
}
