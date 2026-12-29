package com.nicitaacom.alarm.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import com.nicitaacom.alarm.data.RingSettings
import com.nicitaacom.alarm.logic.playerGain
import com.nicitaacom.alarm.logic.rampDb
import java.io.File

/**
 * Plays 1 song on Android's alarm channel at the chosen volume, and vibrates. The phone's own alarm
 * volume is put back on [stop], see [AlarmStream].
 */
class RingOutput(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private var player: MediaPlayer? = null
    private var raised = false
    private var gain = 1f
    private val handler = Handler(Looper.getMainLooper())
    private var rampStep: Runnable? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** [rampSeconds] 0 = the song starts at its full volume, see [rampDb]. */
    fun start(settings: RingSettings, rampSeconds: Int = 0) {
        stop()
        if (settings.sound) play(settings, rampSeconds)
        if (settings.vibrate) vibrate()
    }

    /** Also moves a song that is already playing, see [RingSettings.volumeDb]. */
    fun setVolume(db: Float) {
        gain = playerGain(db, AlarmStream.belowTop(audio))
        player?.setVolume(gain, gain)
    }

    fun setVibration(on: Boolean) {
        if (on) vibrate() else stopVibrating()
    }

    fun stop() {
        rampStep?.let(handler::removeCallbacks)
        rampStep = null
        player?.release()
        player = null
        stopVibrating()
        if (raised) AlarmStream.putBack(audio)
        raised = false
    }

    private fun play(settings: RingSettings, rampSeconds: Int) {
        AlarmStream.raise(audio)
        raised = true
        setVolume(rampDb(settings.volumeDb, 0, rampSeconds))
        val own = settings.songPath?.let { File(it) }?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
        // the picked song, or else the phone's alarm sound, or else its ringtone
        val sources = listOfNotNull(
            own,
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        )
        player = sources.firstNotNullOfOrNull { open(it) }
        if (rampSeconds > 0) ramp(settings.volumeDb, rampSeconds)
    }

    private fun ramp(chosenDb: Float, seconds: Int) {
        val startedAt = SystemClock.elapsedRealtime()
        val step = object : Runnable {
            override fun run() {
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                setVolume(rampDb(chosenDb, elapsed, seconds))
                if (elapsed < seconds * 1000L) handler.postDelayed(this, 100)
            }
        }
        rampStep = step
        handler.post(step)
    }

    private fun open(source: Uri): MediaPlayer? {
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(attributes)
            player.setDataSource(context, source)
            player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            player.isLooping = true
            // before the 1st sound, so it never starts loud
            player.setVolume(gain, gain)
            player.prepare()
            player.start()
            player
        } catch (error: Exception) {
            player.release()
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        // the alarm usage in the attributes lets the phone vibrate while the screen is off
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0), attributes)
        vibrating = this
    }

    /** `cancel()` ends every vibration of Alarm, so only the output that vibrates calls it. */
    private fun stopVibrating() {
        if (vibrating !== this) return
        vibrator.cancel()
        vibrating = null
    }

    private companion object {
        /** whose vibration is on: a preview that ends must not silence an alarm that started meanwhile */
        var vibrating: RingOutput? = null
    }
}
