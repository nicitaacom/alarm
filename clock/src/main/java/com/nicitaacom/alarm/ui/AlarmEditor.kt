package com.nicitaacom.alarm.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.data.Alarm
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.logic.DAY_NAMES
import com.nicitaacom.alarm.logic.daysText
import com.nicitaacom.alarm.ring.Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Keeps a half-filled alarm while the file picker is open, even if Android drops the screen. */
val AlarmSaver = Saver<Alarm, String>(
    save = { it.toJson().toString() },
    restore = { Alarm.fromJson(JSONObject(it)) },
)

@Composable
fun AlarmEditor(start: Alarm, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(stateSaver = AlarmSaver) { mutableStateOf(start) }
    val latest by rememberUpdatedState(draft)
    var hour by rememberSaveable { mutableStateOf(twoDigits(start.hour)) }
    var minute by rememberSaveable { mutableStateOf(twoDigits(start.minute)) }
    val focus = LocalFocusManager.current
    val hourFocus = remember { FocusRequester() }
    val minuteFocus = remember { FocusRequester() }
    val isNew = start.id == 0L
    // a new alarm opens with the number keyboard up: 4 digits set the time
    LaunchedEffect(Unit) { if (isNew) hourFocus.requestFocus() }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val picked = withContext(Dispatchers.IO) { MediaFiles.copy(context, uri) }
            if (picked == null) {
                Toast.makeText(context, "Could not read that file", Toast.LENGTH_SHORT).show()
            } else {
                draft = latest.copy(imagePath = picked.path)
            }
        }
    }
    val image = remember(draft.imagePath) {
        draft.imagePath?.let { MediaFiles.loadImage(it, 800) }?.asImageBitmap()
    }

    fun save() {
        val saved = draft.copy(
            id = if (isNew) Store.nextId() else draft.id,
            hour = hour.toIntOrNull() ?: start.hour,
            minute = minute.toIntOrNull() ?: start.minute,
            name = draft.name.trim(),
            enabled = true,
            snoozeAt = null,
        )
        Store.putAlarm(saved)
        Scheduler.schedule(context, saved)
        showRingsIn(context, saved)
        onClose()
    }

    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text("Cancel") }
                Text(
                    if (isNew) "New alarm" else "Edit alarm",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = ::save) { Text("Save") }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DigitsField(
                        "Hour",
                        hour,
                        23,
                        { hour = it },
                        Modifier.width(130.dp).focusRequester(hourFocus),
                        textSize = 48.sp,
                        onFull = { minuteFocus.requestFocus() },
                    )
                    Text(":", fontSize = 48.sp, modifier = Modifier.padding(horizontal = 12.dp))
                    DigitsField(
                        "Minute",
                        minute,
                        59,
                        { minute = it },
                        Modifier.width(130.dp).focusRequester(minuteFocus),
                        textSize = 48.sp,
                        onFull = { focus.clearFocus() },
                    )
                }

                DayPicker(draft.days) { draft = draft.copy(days = it) }
                Text(daysText(draft.days), style = MaterialTheme.typography.bodySmall)

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = { Text("Name, shown while it rings") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )

                RingSettingsSection(draft.ring) { draft = draft.copy(ring = it) }

                Column(Modifier.fillMaxWidth()) {
                    if (image != null) {
                        Image(
                            image,
                            contentDescription = "Picture shown while it rings",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Row {
                        TextButton(onClick = { pickImage.launch(arrayOf("image/*")) }) {
                            Text(if (draft.imagePath == null) "Set image" else "Change image")
                        }
                        if (draft.imagePath != null) {
                            TextButton(onClick = { draft = draft.copy(imagePath = null) }) { Text("Remove image") }
                        }
                    }
                }

                if (!isNew) {
                    TextButton(onClick = {
                        Scheduler.cancel(context, draft.id)
                        Store.removeAlarm(draft.id)
                        onClose()
                    }) { Text("Delete alarm", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

@Composable
private fun DayPicker(days: Set<Int>, onChange: (Set<Int>) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DAY_NAMES.forEachIndexed { index, name ->
            val day = index + 1
            val selected = day in days
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable { onChange(if (selected) days - day else days + day) },
            ) {
                Text(
                    name.take(2),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
