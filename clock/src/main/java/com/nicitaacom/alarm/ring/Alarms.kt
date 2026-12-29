package com.nicitaacom.alarm.ring

import android.content.Context
import com.nicitaacom.alarm.data.Alarm
import com.nicitaacom.alarm.data.Store

/** A change to an alarm is always both: saved, and handed to Android's clock. */
object Alarms {
    fun save(context: Context, alarm: Alarm) {
        Store.putAlarm(alarm)
        Scheduler.schedule(context, alarm)
    }

    fun delete(context: Context, id: Long) {
        Scheduler.cancel(context, id)
        Store.removeAlarm(id)
    }
}
