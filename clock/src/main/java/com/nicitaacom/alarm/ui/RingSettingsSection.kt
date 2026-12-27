package com.nicitaacom.alarm.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.ring.RingOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Sound, vibration, volume and song: the same controls for an alarm and a timer. */
@Composable
fun RingSettingsSection(settings: RingSettings, onChange: (RingSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(settings)
    val output = remember { RingOutput(context) }
    var playing by remember { mutableStateOf(false) }

    fun stopPreview() {
        output.stop()
        playing = false
    }
    DisposableEffect(Unit) { onDispose { output.stop() } }

    val pickSong = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val picked = withContext(Dispatchers.IO) { MediaFiles.copy(context, uri) }
            if (picked == null) {
                Toast.makeText(context, "Could not read that file", Toast.LENGTH_SHORT).show()
            } else {
                onChange(latest.copy(songPath = picked.path, songName = picked.name, sound = true))
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !settings.sound,
                onClick = {
                    stopPreview()
                    onChange(settings.copy(sound = !settings.sound))
                },
                label = { Text("No sound") },
            )
            FilterChip(
                selected = !settings.vibrate,
                onClick = { onChange(settings.copy(vibrate = !settings.vibrate)) },
                label = { Text("No vibration") },
            )
        }
        if (!settings.sound) return@Column

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Volume")
            Spacer(Modifier.width(12.dp))
            Slider(
                value = settings.volume.toFloat(),
                onValueChange = {
                    val volume = it.roundToInt()
                    onChange(settings.copy(volume = volume))
                    if (playing) output.setVolume(volume)
                },
                valueRange = 5f..100f,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text("${settings.volume}%")
        }
        Text(
            settings.songName ?: "Phone's default alarm sound",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row {
            TextButton(onClick = {
                stopPreview()
                pickSong.launch(arrayOf("audio/*"))
            }) { Text("Own song") }
            if (settings.songPath != null) {
                TextButton(onClick = {
                    stopPreview()
                    onChange(settings.copy(songPath = null, songName = null))
                }) { Text("Default") }
            }
            TextButton(onClick = {
                if (playing) {
                    stopPreview()
                } else {
                    output.start(settings.copy(vibrate = false))
                    playing = true
                }
            }) { Text(if (playing) "Stop preview" else "Preview") }
        }
    }
}
