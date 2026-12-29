package com.nicitaacom.alarm.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.data.RunningTimer
import com.nicitaacom.alarm.data.State
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.data.TimerPreset
import com.nicitaacom.alarm.logic.countdownText
import com.nicitaacom.alarm.logic.secondsText
import com.nicitaacom.alarm.ring.Notifications
import com.nicitaacom.alarm.ring.Scheduler
import kotlinx.coroutines.delay
import org.json.JSONObject

private val RingSettingsSaver = Saver<RingSettings, String>(
    save = { it.toJson().toString() },
    restore = { RingSettings.fromJson(JSONObject(it)) },
)

@Composable
fun TimerScreen(state: State) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val minutesFocus = remember { FocusRequester() }
    val secondsFocus = remember { FocusRequester() }
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var ring by rememberSaveable(stateSaver = RingSettingsSaver) { mutableStateOf(RingSettings(vibrate = state.settings.timerVibrate)) }
    val total = (hours.toIntOrNull() ?: 0) * 3600 + (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    val now by produceState(System.currentTimeMillis(), state.timers) {
        while (true) {
            value = System.currentTimeMillis()
            delay(200)
        }
    }

    fun start(timerName: String, length: Int, settings: RingSettings) {
        focus.clearFocus()
        val timer = RunningTimer(
            id = Store.nextId(),
            name = timerName.ifBlank { "Timer" },
            seconds = length,
            endAt = System.currentTimeMillis() + length * 1000L,
            ring = settings,
        )
        change(context, timer)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.timers, key = { "running-${it.id}" }) { timer ->
            RunningCard(
                timer,
                now,
                onPauseResume = {
                    val paused = timer.pausedRemaining
                    val changed = if (paused == null) {
                        timer.copy(pausedRemaining = timer.remaining(System.currentTimeMillis()))
                    } else {
                        timer.copy(endAt = System.currentTimeMillis() + paused, pausedRemaining = null)
                    }
                    change(context, changed)
                },
                onCancel = {
                    Scheduler.cancelTimer(context, timer.id)
                    Notifications.cancelTimer(context, timer.id)
                    Store.removeTimer(timer.id)
                },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DigitsField("hh", hours, 99, { hours = it }, Modifier.weight(1f), onFull = {
                        minutesFocus.requestFocus()
                    })
                    DigitsField("mm", minutes, 59, { minutes = it }, Modifier.weight(1f).focusRequester(minutesFocus), onFull = {
                        secondsFocus.requestFocus()
                    })
                    DigitsField("ss", seconds, 59, { seconds = it }, Modifier.weight(1f).focusRequester(secondsFocus), onFull = {
                        focus.clearFocus()
                    })
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, e.g. eggs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                RingSettingsSection(ring, state.settings.timerSongPath, state.settings.timerSongName) { ring = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        "Start",
                        onClick = { start(name.trim(), total, ring) },
                        enabled = total > 0,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        "Save timer",
                        onClick = {
                            focus.clearFocus()
                            val preset = TimerPreset(
                                Store.nextId(),
                                name.trim().ifBlank { secondsText(total.toLong()) },
                                total,
                                ring,
                            )
                            Store.update { it.copy(presets = it.presets + preset) }
                        },
                        enabled = total > 0,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (state.presets.isNotEmpty()) {
            item {
                Text(
                    "Saved timers",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        items(state.presets, key = { "preset-${it.id}" }) { preset ->
            // tapping the row fills the fields above, so a saved timer can be changed before Start
            Card(
                Modifier.fillMaxWidth().clickable {
                    hours = (preset.seconds / 3600).toString()
                    minutes = (preset.seconds / 60 % 60).toString()
                    seconds = (preset.seconds % 60).toString()
                    name = preset.name
                    ring = preset.ring
                },
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.titleMedium)
                        Text(secondsText(preset.seconds.toLong()), style = MaterialTheme.typography.bodyMedium)
                    }
                    DangerButton("Delete", onClick = {
                        Store.update { current -> current.copy(presets = current.presets.filterNot { it.id == preset.id }) }
                    })
                    Spacer(Modifier.width(8.dp))
                    PrimaryButton("Start", onClick = { start(preset.name, preset.seconds, preset.ring) })
                }
            }
        }
    }
}

private fun change(context: android.content.Context, timer: RunningTimer) {
    Store.putTimer(timer)
    Scheduler.schedule(context, timer)
    Notifications.showTimer(context, timer)
}

@Composable
private fun RunningCard(timer: RunningTimer, now: Long, onPauseResume: () -> Unit, onCancel: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(timer.name, style = MaterialTheme.typography.titleMedium)
            Text(countdownText(timer.remaining(now)), fontSize = 44.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    if (timer.pausedRemaining == null) "Pause" else "Resume",
                    onPauseResume,
                    Modifier.weight(1f),
                )
                SecondaryButton("Cancel", onCancel, Modifier.weight(1f))
            }
        }
    }
}
