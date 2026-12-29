package com.nicitaacom.alarm.ui

import androidx.compose.runtime.saveable.Saver
import org.json.JSONObject

/**
 * Keeps a saved model while the file picker is open, even if Android drops the screen. A null is not saved, so it
 * comes back as the starting value.
 */
fun <T> jsonSaver(toJson: (T & Any) -> JSONObject, fromJson: (JSONObject) -> T & Any): Saver<T, String> = Saver(
    save = { value -> value?.let { toJson(it).toString() } },
    restore = { fromJson(JSONObject(it)) },
)
