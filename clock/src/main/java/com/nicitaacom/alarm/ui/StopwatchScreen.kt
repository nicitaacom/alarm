package com.nicitaacom.alarm.ui

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.data.SavedTime
import com.nicitaacom.alarm.data.State
import com.nicitaacom.alarm.data.Stopwatch
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.logic.spokenDuration
import com.nicitaacom.alarm.logic.stopwatchText
import java.text.DateFormat
import java.util.Date

@Composable
fun StopwatchScreen(state: State) {
    val context = LocalContext.current
    val view = LocalView.current
    val watch = state.stopwatch
    val bootCount = remember { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0) }
    fun millisNow() = watch.millis(SystemClock.elapsedRealtime(), System.currentTimeMillis(), bootCount)
    val millis by produceState(millisNow(), watch) {
        value = millisNow()
        while (watch.running) {
            withFrameMillis { value = millisNow() }
        }
    }
    // the screen stays on while the stopwatch runs and this tab is shown, e.g. during a plank
    DisposableEffect(watch.running) {
        view.keepScreenOn = watch.running
        onDispose { view.keepScreenOn = false }
    }

    var name by rememberSaveable { mutableStateOf("") }
    var renaming by remember { mutableStateOf<SavedTime?>(null) }
    var deleting by remember { mutableStateOf<SavedTime?>(null) }
    val suggestedName = "run ${state.savedTimes.size + 1}"

    fun set(next: Stopwatch) = Store.update { it.copy(stopwatch = next) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stopwatchText(millis),
                    fontSize = 56.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                PrimaryButton(
                    when {
                        watch.running -> "Stop"
                        watch.accumulated > 0 -> "Continue"
                        else -> "Start"
                    },
                    onClick = {
                        val elapsed = SystemClock.elapsedRealtime()
                        val wall = System.currentTimeMillis()
                        set(if (watch.running) watch.stop(elapsed, wall, bootCount) else watch.start(elapsed, wall, bootCount))
                    },
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                    textSize = 22.sp,
                )
                if (watch.running) {
                    SecondaryButton(
                        "Lap",
                        onClick = { set(watch.copy(laps = watch.laps + millisNow())) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp),
                    )
                } else if (watch.accumulated > 0) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Save as") },
                        placeholder = { Text(suggestedName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("Reset", modifier = Modifier.weight(1f), onClick = {
                            name = ""
                            set(Stopwatch())
                        })
                        SecondaryButton("Save time", modifier = Modifier.weight(1f), onClick = {
                            val saved = SavedTime(
                                Store.nextId(),
                                name.trim().ifBlank { suggestedName },
                                watch.accumulated,
                                System.currentTimeMillis(),
                                watch.laps,
                            )
                            name = ""
                            Store.update { it.copy(savedTimes = listOf(saved) + it.savedTimes, stopwatch = Stopwatch()) }
                        })
                    }
                }
            }
        }

        // newest lap first, each as its own length and the total at that moment
        val lapCount = watch.laps.size
        items(lapCount) { row ->
            val index = lapCount - 1 - row
            val previous = if (index == 0) 0 else watch.laps[index - 1]
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Lap ${index + 1}")
                Text(stopwatchText(watch.laps[index] - previous), fontFamily = FontFamily.Monospace)
                Text(stopwatchText(watch.laps[index]), fontFamily = FontFamily.Monospace)
            }
        }

        if (state.savedTimes.isNotEmpty()) {
            item {
                Text(
                    "Saved times (tap to rename)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        items(state.savedTimes, key = { it.id }) { saved ->
            Card(Modifier.fillMaxWidth().clickable { renaming = saved }) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${saved.name} - ${spokenDuration(saved.millis)}", style = MaterialTheme.typography.titleMedium)
                        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(saved.savedAt))
                        val laps = when (saved.laps.size) {
                            0 -> ""
                            1 -> " · 1 lap"
                            else -> " · ${saved.laps.size} laps"
                        }
                        Text("${stopwatchText(saved.millis)} · $date$laps", style = MaterialTheme.typography.bodySmall)
                    }
                    DangerButton("Delete", onClick = { deleting = saved })
                }
            }
        }
    }

    renaming?.let { saved ->
        var newName by remember(saved.id) { mutableStateOf(saved.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                PrimaryButton(
                    "Save",
                    onClick = {
                        Store.update { current ->
                            current.copy(
                                savedTimes = current.savedTimes.map {
                                    if (it.id == saved.id) it.copy(name = newName.trim()) else it
                                },
                            )
                        }
                        renaming = null
                    },
                    enabled = newName.isNotBlank(),
                )
            },
            dismissButton = { SecondaryButton("Cancel", onClick = { renaming = null }) },
        )
    }

    deleting?.let { saved ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${saved.name}\"?") },
            confirmButton = {
                DangerButton("Delete", onClick = {
                    Store.update { current ->
                        current.copy(savedTimes = current.savedTimes.filterNot { it.id == saved.id })
                    }
                    deleting = null
                })
            },
            dismissButton = { SecondaryButton("Cancel", onClick = { deleting = null }) },
        )
    }
}
