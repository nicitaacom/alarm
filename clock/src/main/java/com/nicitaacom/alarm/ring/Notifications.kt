package com.nicitaacom.alarm.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.RunningTimer
import com.nicitaacom.alarm.data.StopMethod
import com.nicitaacom.alarm.logic.countdownText
import com.nicitaacom.alarm.ui.MainActivity
import com.nicitaacom.alarm.ui.RingActivity

object Notifications {
    const val RING_ID = 1
    private const val RING_CHANNEL = "ring"
    private const val TIMER_CHANNEL = "timer"
    private const val MISSED_CHANNEL = "missed"

    fun createChannels(context: Context) {
        // the ring channel stays silent: the sound and vibration come from RingService, at the chosen volume
        val ring = NotificationChannel(RING_CHANNEL, "Ringing", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val timer = NotificationChannel(TIMER_CHANNEL, "Running timers", NotificationManager.IMPORTANCE_LOW)
        val missed = NotificationChannel(MISSED_CHANNEL, "Missed", NotificationManager.IMPORTANCE_DEFAULT)
        manager(context).createNotificationChannels(listOf(ring, timer, missed))
    }

    fun ringing(context: Context, item: RingItem?): Notification {
        val full = PendingIntent.getActivity(
            context,
            0,
            Intent(context, RingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(context, RING_CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(item?.title ?: "Alarm")
            .setContentText(item?.subtitle.orEmpty())
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(full)
            .setFullScreenIntent(full, true)
            .setForegroundServiceBehavior31()
        // while the phone is in use only this notification shows, not RingActivity, so the image is in it too
        item?.imagePath?.let { MediaFiles.loadImage(it, 800) }?.let { image ->
            builder.setLargeIcon(image)
                .setStyle(Notification.BigPictureStyle().bigPicture(image).bigLargeIcon(null as Bitmap?))
        }
        if (item?.canSnooze == true) builder.addAction(action(context, "Snooze", RingService.ACTION_SNOOZE))
        // a Stop button here would skip the swipe or the typing
        if (item == null || item.stopMethod == StopMethod.TAP) {
            builder.addAction(action(context, "Stop", RingService.ACTION_STOP))
        }
        return builder.build()
    }

    fun showMissed(context: Context, item: RingItem) {
        val notification = Notification.Builder(context, MISSED_CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Missed: ${item.title}")
            .setContentText(item.subtitle)
            .setAutoCancel(true)
            .build()
        manager(context).notify("missed", item.id.toInt(), notification)
    }

    fun showTimer(context: Context, timer: RunningTimer) {
        val open = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_TIMER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = Notification.Builder(context, TIMER_CHANNEL)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(timer.name)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        val paused = timer.pausedRemaining
        if (paused == null) {
            builder.setWhen(timer.endAt).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
        } else {
            builder.setContentText("Paused at ${countdownText(paused)}").setShowWhen(false)
        }
        manager(context).notify("timer", timer.id.toInt(), builder.build())
    }

    fun cancelTimer(context: Context, id: Long) {
        manager(context).cancel("timer", id.toInt())
    }

    private fun Notification.Builder.setForegroundServiceBehavior31(): Notification.Builder {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return this
    }

    private fun action(context: Context, title: String, action: String): Notification.Action {
        val intent = PendingIntent.getService(
            context,
            0,
            Intent(context, RingService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(null, title, intent).build()
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)
}
