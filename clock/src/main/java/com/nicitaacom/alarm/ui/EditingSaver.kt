package com.nicitaacom.alarm.ui

import androidx.compose.runtime.saveable.Saver
import com.nicitaacom.alarm.data.Alarm
import org.json.JSONObject

/** Which alarm the editor is open on; an empty string means the editor is closed. */
val EditingSaver = Saver<Alarm?, String>(
    save = { it?.toJson()?.toString() ?: "" },
    restore = { if (it.isEmpty()) null else Alarm.fromJson(JSONObject(it)) },
)
