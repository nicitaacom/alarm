package com.nicitaacom.alarm.ring

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.nicitaacom.alarm.data.Alarm
import com.nicitaacom.alarm.data.RunningTimer
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.logic.nextTrigger
import com.nicitaacom.alarm.ui.MainActivity
import java.time.ZonedDateTime

enum class Kind { ALARM, SNOOZE, TIMER }

/**
 * Hands ring times to Android's AlarmManager. `setAlarmClock` is used because Android fires it on
 * time even while the phone sleeps, and shows the alarm icon in the status bar.
 */
object Scheduler {
    fun schedule(context: Context, alarm: Alarm) {
        cancel(context, alarm.id)
        if (alarm.enabled) {
            val next = nextTrigger(alarm.hour, alarm.minute, alarm.days, ZonedDateTime.now())
            setAt(context, Kind.ALARM, alarm.id, next.toInstant().toEpochMilli())
        }
        alarm.snoozeAt?.let { setAt(context, Kind.SNOOZE, alarm.id, it) }
    }

    fun cancel(context: Context, alarmId: Long) {
        manager(context).cancel(ringIntent(context, Kind.ALARM, alarmId))
        manager(context).cancel(ringIntent(context, Kind.SNOOZE, alarmId))
    }

    fun schedule(context: Context, timer: RunningTimer) {
        cancelTimer(context, timer.id)
        if (timer.pausedRemaining == null) setAt(context, Kind.TIMER, timer.id, timer.endAt)
    }

    fun cancelTimer(context: Context, timerId: Long) {
        manager(context).cancel(ringIntent(context, Kind.TIMER, timerId))
    }

    /** Android forgets every scheduled ring on reboot and on a force stop, so this puts them back. */
    fun scheduleAll(context: Context) {
        val state = Store.state.value
        state.alarms.forEach { schedule(context, it) }
        state.timers.forEach {
            schedule(context, it)
            Notifications.showTimer(context, it)
        }
    }

    private fun setAt(context: Context, kind: Kind, id: Long, time: Long) {
        val manager = manager(context)
        val ring = ringIntent(context, kind, id)
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, ring)
            return
        }
        val show = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(time, show), ring)
    }

    private fun ringIntent(context: Context, kind: Kind, id: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, AlarmReceiver::class.java)
                .setData(Uri.parse("clock://${kind.name}/$id"))
                .putExtra(RingService.EXTRA_KIND, kind.name)
                .putExtra(RingService.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun manager(context: Context) = context.getSystemService(AlarmManager::class.java)
}
