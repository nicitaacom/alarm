package com.nicitaacom.alarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.ClockSettings
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.data.StopMethod
import com.nicitaacom.alarm.data.Store

/** Behind the gear. Every change is kept right away, so there is no Save button. */
@Composable
fun SettingsScreen(settings: ClockSettings, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton("Back", onClose)
                Text(
                    "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AlarmSettings(settings)
                TimerSettings(settings)
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private fun change(to: (ClockSettings) -> ClockSettings) = Store.update { it.copy(settings = to(it.settings)) }

@Composable
private fun AlarmSettings(settings: ClockSettings) {
    Section("Alarms") {
        Text("Stop by", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(StopMethod.TAP to "Tap", StopMethod.SWIPE to "Swipe", StopMethod.TYPE to "Type")
                .forEach { (method, label) ->
                    val choose = { change { it.copy(stopMethod = method) } }
                    if (settings.stopMethod == method) {
                        PrimaryButton(label, choose, Modifier.weight(1f))
                    } else {
                        SecondaryButton(label, choose, Modifier.weight(1f))
                    }
                }
        }
        if (settings.stopMethod == StopMethod.SWIPE) {
            Text("Right stops, left snoozes", style = MaterialTheme.typography.bodySmall)
        }
        if (settings.stopMethod == StopMethod.TYPE) {
            OutlinedTextField(
                value = settings.stopText,
                onValueChange = { text -> change { it.copy(stopText = text) } },
                label = { Text("Text to type") },
                supportingText = { Text("While empty, 1 tap stops") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        NumberRow("Silence after", "${settings.silenceMinutes} min", settings.silenceMinutes, 1..60) { minutes ->
            change { it.copy(silenceMinutes = minutes) }
        }
        NumberRow("Snooze length", "${settings.snoozeMinutes} min", settings.snoozeMinutes, 1..60) { minutes ->
            change { it.copy(snoozeMinutes = minutes) }
        }
        RampRow(settings.alarmRampSeconds) { seconds -> change { it.copy(alarmRampSeconds = seconds) } }
    }
}

@Composable
private fun TimerSettings(settings: ClockSettings) {
    val preview = rememberPreview()
    val pickSong = rememberSongPicker { picked ->
        change { it.copy(timerSongPath = picked.path, timerSongName = picked.name) }
    }
    Section("Timers") {
        Text("Timer sound", style = MaterialTheme.typography.titleMedium)
        Text(
            settings.timerSongName ?: "Phone's default alarm sound",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(
                "Own song",
                onClick = {
                    preview.stop()
                    pickSong()
                },
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_music,
            )
            if (settings.timerSongPath != null) {
                SecondaryButton(
                    "Default sound",
                    onClick = {
                        preview.stop()
                        change { it.copy(timerSongPath = null, timerSongName = null) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SecondaryButton(
            if (preview.playing) "Stop" else "Preview",
            onClick = {
                if (preview.playing) {
                    preview.stop()
                } else {
                    preview.start(
                        RingSettings(vibrate = false)
                            .withDefaultSong(settings.timerSongPath, settings.timerSongName),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = if (preview.playing) R.drawable.ic_stop else R.drawable.ic_play,
        )
        RampRow(settings.timerRampSeconds) { seconds -> change { it.copy(timerRampSeconds = seconds) } }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(settings.timerVibrate, role = Role.Checkbox) { on ->
                change { it.copy(timerVibrate = on) }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Vibrate", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Checkbox(checked = settings.timerVibrate, onCheckedChange = null)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

@Composable
private fun RampRow(seconds: Int, onChange: (Int) -> Unit) {
    val shown = if (seconds == 0) "Off" else "$seconds s"
    NumberRow("Gradually increase volume", shown, seconds, 0..60, step = 5, onChange = onChange)
}

/** A number between minus and plus. */
@Composable
private fun NumberRow(
    label: String,
    shown: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    onChange: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(R.drawable.ic_minus, "Less: $label", { onChange((value - step).coerceIn(range)) })
            Text(
                shown,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            StepButton(R.drawable.ic_plus, "More: $label", { onChange((value + step).coerceIn(range)) })
        }
    }
}
