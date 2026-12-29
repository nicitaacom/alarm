package com.nicitaacom.alarm.ring

import android.content.Context
import com.nicitaacom.alarm.data.RunningTimer
import com.nicitaacom.alarm.data.Store

/** A change to a running timer is saved, scheduled and shown in its notification together. */
object Timers {
    fun save(context: Context, timer: RunningTimer) {
        Store.putTimer(timer)
        Scheduler.schedule(context, timer)
        Notifications.showTimer(context, timer)
    }

    fun remove(context: Context, id: Long) {
        Scheduler.cancelTimer(context, id)
        Notifications.cancelTimer(context, id)
        Store.removeTimer(id)
    }
}
