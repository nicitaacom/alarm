package com.nicitaacom.alarm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.ring.RingOutput

const val DEFAULT_SOUND_NAME = "Phone's default alarm sound"

/** The sound and vibration of a ring, played on request while its settings are open. */
class Preview(private val output: RingOutput) {
    var playing by mutableStateOf(false)
        private set

    fun start(settings: RingSettings) {
        output.start(settings)
        playing = true
    }

    fun stop() {
        output.stop()
        playing = false
    }

    /** Both move a preview that is playing, a stopped one stays silent. */
    fun setVolume(db: Float) {
        if (playing) output.setVolume(db)
    }

    fun setVibration(on: Boolean) {
        if (playing) output.setVibration(on)
    }
}

@Composable
fun rememberPreview(): Preview {
    val context = LocalContext.current
    val preview = remember { Preview(RingOutput(context)) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    // leaving the screen, or an alarm that covers it, ends the preview
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { preview.stop() }
    return preview
}

/** The same sound and vibration as the real ring of [settings]. */
@Composable
fun PreviewButton(preview: Preview, settings: RingSettings, modifier: Modifier = Modifier) {
    SecondaryButton(
        if (preview.playing) "Stop" else "Preview",
        onClick = { if (preview.playing) preview.stop() else preview.start(settings) },
        modifier = modifier.fillMaxWidth(),
        icon = if (preview.playing) R.drawable.ic_stop else R.drawable.ic_play,
    )
}

/** The name of the song, "Own song", and "Default sound" once a song is picked. */
@Composable
fun SongPicker(
    preview: Preview,
    name: String,
    hasOwnSong: Boolean,
    onPicked: (MediaFiles.Picked) -> Unit,
    onDefault: () -> Unit,
) {
    val pick = rememberFilePicker("audio/*", onPicked)
    Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton(
            "Own song",
            onClick = {
                preview.stop()
                pick()
            },
            modifier = Modifier.weight(1f),
            icon = R.drawable.ic_music,
        )
        if (hasOwnSong) {
            SecondaryButton(
                "Default sound",
                onClick = {
                    preview.stop()
                    onDefault()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
