package com.nicitaacom.alarm.ring

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.data.StopMethod
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.logic.clockText
import com.nicitaacom.alarm.logic.secondsText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class RingItem(
    val id: Long,
    val isTimer: Boolean,
    val title: String,
    val subtitle: String,
    val imagePath: String?,
    val ring: RingSettings,
    val rampSeconds: Int,
    /** unanswered for this many millis, the ring ends and is shown as missed */
    val silenceAfter: Long,
    val stopMethod: StopMethod = StopMethod.TAP,
    val stopText: String = "",
    val snoozeMinutes: Int = 0,
) {
    val canSnooze: Boolean get() = !isTimer
}

/** What is ringing right now, for RingActivity to show. */
object Ringing {
    private val mutableCurrent = MutableStateFlow<RingItem?>(null)
    val current: StateFlow<RingItem?> get() = mutableCurrent

    fun show(item: RingItem?) {
        mutableCurrent.value = item
    }
}

/**
 * Rings until Stop, Snooze or the silence time. A 2nd ring that arrives while 1 is ringing goes on top, and the 1st
 * comes back after it.
 */
class RingService : Service() {
    private val queue = ArrayDeque<RingItem>()
    private val handler = Handler(Looper.getMainLooper())
    private val giveUp = Runnable { finishCurrent(missed = true) }
    private lateinit var output: RingOutput
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        output = RingOutput(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alarm:ring")
        // each ring acquires it again, and 1 release at the end has to be enough
        wakeLock.setReferenceCounted(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_RING -> ring(intent)
            ACTION_STOP -> finishCurrent(missed = false)
            ACTION_SNOOZE -> snooze()
            else -> if (queue.isEmpty()) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun ring(intent: Intent) {
        val kind = Kind.valueOf(intent.getStringExtra(EXTRA_KIND)!!)
        val id = intent.getLongExtra(EXTRA_ID, 0)
        val item = take(kind, id)
        // Android demands the notification within seconds of the start, also when there is nothing to ring
        goForeground(item ?: queue.lastOrNull())
        if (item == null) {
            if (queue.isEmpty()) stopSelf()
            return
        }
        queue.removeAll { it.id == item.id && it.isTimer == item.isTimer }
        queue.addLast(item)
        present(item)
    }

    /** Reads what has to ring and moves the saved data on: next weekday, off, or timer finished. */
    private fun take(kind: Kind, id: Long): RingItem? {
        val settings = Store.state.value.settings
        if (kind == Kind.TIMER) {
            val timer = Store.timer(id) ?: return null
            Store.removeTimer(id)
            Notifications.cancelTimer(this, id)
            return RingItem(
                id = id,
                isTimer = true,
                title = timer.name,
                subtitle = "${secondsText(timer.seconds.toLong())} is over",
                imagePath = null,
                ring = timer.ring.withDefaultSong(settings.timerSongPath, settings.timerSongName),
                rampSeconds = settings.timerRampSeconds,
                silenceAfter = TIMER_SILENCE_AFTER,
            )
        }
        val saved = Store.alarm(id) ?: return null
        if (kind == Kind.ALARM && !saved.enabled) return null
        val alarm = if (kind == Kind.SNOOZE) {
            saved.copy(snoozeAt = null)
        } else {
            saved.copy(enabled = saved.days.isNotEmpty())
        }
        Store.putAlarm(alarm)
        Scheduler.schedule(this, alarm)
        val time = clockText(alarm.hour, alarm.minute)
        return RingItem(
            id = id,
            isTimer = false,
            title = alarm.name.ifBlank { "Alarm" },
            subtitle = time,
            imagePath = alarm.imagePath,
            ring = alarm.ring,
            rampSeconds = settings.alarmRampSeconds,
            silenceAfter = settings.silenceMinutes * 60_000L,
            stopMethod = settings.usedStopMethod,
            stopText = settings.stopText,
            snoozeMinutes = settings.snoozeMinutes,
        )
    }

    private fun goForeground(item: RingItem?) {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0
        ServiceCompat.startForeground(this, Notifications.RING_ID, Notifications.ringing(this, item), type)
    }

    private fun present(item: RingItem) {
        wakeLock.acquire(item.silenceAfter + 60_000)
        Ringing.show(item)
        getSystemService(NotificationManager::class.java)
            .notify(Notifications.RING_ID, Notifications.ringing(this, item))
        output.start(item.ring, item.rampSeconds)
        handler.removeCallbacks(giveUp)
        handler.postDelayed(giveUp, item.silenceAfter)
    }

    private fun snooze() {
        // a timer that came on top just before the tap on Snooze keeps ringing
        val item = queue.lastOrNull()?.takeIf { it.canSnooze }
        if (item == null) {
            if (queue.isEmpty()) stopSelf()
            return
        }
        Store.alarm(item.id)?.let { alarm ->
            val snoozed = alarm.copy(snoozeAt = System.currentTimeMillis() + item.snoozeMinutes * 60_000L)
            Store.putAlarm(snoozed)
            Scheduler.schedule(this, snoozed)
        }
        finishCurrent(missed = false)
    }

    private fun finishCurrent(missed: Boolean) {
        val done = queue.removeLastOrNull()
        if (missed && done != null) Notifications.showMissed(this, done)
        val next = queue.lastOrNull()
        if (next != null) {
            present(next)
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(giveUp)
        output.stop()
        Ringing.show(null)
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_RING = "ring"
        const val ACTION_STOP = "stop"
        const val ACTION_SNOOZE = "snooze"
        const val EXTRA_KIND = "kind"
        const val EXTRA_ID = "id"
        private const val TIMER_SILENCE_AFTER = 10 * 60_000L

        fun send(context: Context, action: String) {
            context.startService(Intent(context, RingService::class.java).setAction(action))
        }
    }
}
