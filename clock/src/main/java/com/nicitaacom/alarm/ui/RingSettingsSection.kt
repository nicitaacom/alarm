package com.nicitaacom.alarm.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nicitaacom.alarm.data.RingSettings

/** Sound, volume, song and vibration: the same controls for an alarm and a timer. */
@Composable
fun RingSettingsSection(
    settings: RingSettings,
    /** plays when [settings] has no own song, null = the phone's default alarm sound */
    defaultSongPath: String? = null,
    defaultSongName: String? = null,
    onChange: (RingSettings) -> Unit,
) {
    val preview = rememberPreview()

    SectionCard(verticalPadding = 8.dp) {
        ToggleRow("Sound", settings.sound) {
            preview.stop()
            onChange(settings.copy(sound = it))
        }
        if (settings.sound) {
            VolumeControl(settings.volumeDb) {
                onChange(settings.copy(volumeDb = it))
                preview.setVolume(it)
            }
            SongPicker(
                preview,
                name = settings.songName ?: defaultSongName?.let { "Timer sound: $it" } ?: DEFAULT_SOUND_NAME,
                hasOwnSong = settings.songPath != null,
                onPicked = { onChange(settings.copy(songPath = it.path, songName = it.name, sound = true)) },
                onDefault = { onChange(settings.copy(songPath = null, songName = null)) },
            )
        }
        ToggleRow("Vibration", settings.vibrate) {
            onChange(settings.copy(vibrate = it))
            if (it || settings.sound) preview.setVibration(it) else preview.stop()
        }
        if (settings.sound || settings.vibrate) {
            PreviewButton(
                preview,
                settings.withDefaultSong(defaultSongPath, defaultSongName),
                Modifier.padding(bottom = 8.dp),
            )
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
