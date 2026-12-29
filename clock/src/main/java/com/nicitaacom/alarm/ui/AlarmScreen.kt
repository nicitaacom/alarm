package com.nicitaacom.alarm.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.Alarm
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.logic.clockText
import com.nicitaacom.alarm.logic.daysText
import com.nicitaacom.alarm.logic.dbText
import com.nicitaacom.alarm.logic.nextTrigger
import com.nicitaacom.alarm.logic.untilText
import com.nicitaacom.alarm.ring.Scheduler
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

/** When [alarm] rings next, in millis, or null when it is off. */
fun nextRingAt(alarm: Alarm): Long? {
    val regular = if (alarm.enabled) {
        nextTrigger(alarm.hour, alarm.minute, alarm.days, ZonedDateTime.now()).toInstant().toEpochMilli()
    } else {
        null
    }
    return listOfNotNull(regular, alarm.snoozeAt).minOrNull()
}

fun showRingsIn(context: Context, alarm: Alarm) {
    val at = nextRingAt(alarm) ?: return
    val text = "Rings ${untilText(at - System.currentTimeMillis())}"
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}

@Composable
fun AlarmScreen(alarms: List<Alarm>, onOpen: (Alarm) -> Unit) {
    val context = LocalContext.current
    // read again when an alarm changes: with an older time a 10 min snooze shows "in 11 min"
    val now by produceState(System.currentTimeMillis(), alarms) {
        while (true) {
            value = System.currentTimeMillis()
            delay(5_000)
        }
    }
    val soonest = alarms.mapNotNull { nextRingAt(it) }.minOrNull()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    when {
                        alarms.isEmpty() -> "No alarms yet"
                        soonest == null -> "All alarms are off"
                        else -> "Next alarm ${untilText(soonest - now)}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(4.dp),
                )
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmRow(
                    alarm,
                    now,
                    onOpen = { onOpen(alarm) },
                    onToggle = { on ->
                        val changed = alarm.copy(enabled = on, snoozeAt = null)
                        Store.putAlarm(changed)
                        Scheduler.schedule(context, changed)
                        if (on) showRingsIn(context, changed)
                    },
                )
            }
        }
        PrimaryButton(
            "New alarm",
            onClick = {
                val time = ZonedDateTime.now().plusMinutes(1)
                onOpen(Alarm(hour = time.hour, minute = time.minute))
            },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp).height(56.dp),
            icon = R.drawable.ic_plus,
            textSize = 17.sp,
        )
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, now: Long, onOpen: () -> Unit, onToggle: (Boolean) -> Unit) {
    val image = remember(alarm.imagePath) {
        alarm.imagePath?.let { MediaFiles.loadImage(it, 160) }?.asImageBitmap()
    }
    val details = listOfNotNull(
        daysText(alarm.days),
        alarm.name.ifBlank { null },
    ).joinToString(" · ")
    val modes = listOfNotNull(
        "no sound".takeIf { !alarm.ring.sound },
        "no vibration".takeIf { !alarm.ring.vibrate },
        dbText(alarm.ring.volumeDb).takeIf { alarm.ring.sound },
        alarm.snoozeAt?.let { "snoozed, rings ${untilText(it - now)}" },
    ).joinToString(" · ")

    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).alpha(if (alarm.isOn) 1f else 0.45f)) {
                Text(clockText(alarm.hour, alarm.minute), fontSize = 34.sp)
                Text(details, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(modes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            if (image != null) {
                Image(
                    image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Switch(checked = alarm.isOn, onCheckedChange = onToggle)
        }
    }
}
