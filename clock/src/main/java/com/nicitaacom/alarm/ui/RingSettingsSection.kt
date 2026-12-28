package com.nicitaacom.alarm.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.ring.RingOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sound, volume, song and vibration: the same controls for an alarm and a timer. */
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
    // leaving the app, or an alarm that covers the screen, ends the preview
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopPreview() }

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

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToggleRow("Sound", settings.sound) {
                stopPreview()
                onChange(settings.copy(sound = it))
            }
            if (settings.sound) {
                VolumeControl(settings.volumeDb) {
                    onChange(settings.copy(volumeDb = it))
                    if (playing) output.setVolume(it)
                }
                Text(
                    settings.songName ?: "Phone's default alarm sound",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        "Own song",
                        onClick = {
                            stopPreview()
                            pickSong.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_music,
                    )
                    if (settings.songPath != null) {
                        SecondaryButton(
                            "Default sound",
                            onClick = {
                                stopPreview()
                                onChange(settings.copy(songPath = null, songName = null))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            ToggleRow("Vibration", settings.vibrate) {
                onChange(settings.copy(vibrate = it))
                if (playing) {
                    if (it || settings.sound) output.setVibration(it) else stopPreview()
                }
            }
            // the same sound and vibration as the real ring
            if (settings.sound || settings.vibrate) {
                SecondaryButton(
                    if (playing) "Stop" else "Preview",
                    onClick = {
                        if (playing) {
                            stopPreview()
                        } else {
                            output.start(settings)
                            playing = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    icon = if (playing) R.drawable.ic_stop else R.drawable.ic_play,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = null)
    }
}
