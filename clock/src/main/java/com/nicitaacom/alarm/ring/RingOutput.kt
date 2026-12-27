package com.nicitaacom.alarm.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import com.nicitaacom.alarm.data.RingSettings
import java.io.File
import kotlin.math.roundToInt

/**
 * Plays 1 song on Android's alarm channel at the chosen volume, and vibrates. The phone's own alarm
 * volume is put back on [stop].
 */
class RingOutput(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private var player: MediaPlayer? = null
    private var volumeBefore: Int? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun start(settings: RingSettings) {
        stop()
        if (settings.sound) play(settings)
        if (settings.vibrate) vibrate()
    }

    fun setVolume(percent: Int) {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val level = (max * percent / 100f).roundToInt().coerceIn(1, max)
        try {
            if (volumeBefore == null) volumeBefore = audio.getStreamVolume(AudioManager.STREAM_ALARM)
            audio.setStreamVolume(AudioManager.STREAM_ALARM, level, 0)
        } catch (error: SecurityException) {
            // Do Not Disturb can forbid volume changes: the song then plays at the phone's alarm volume
        }
    }

    fun stop() {
        player?.release()
        player = null
        vibrator.cancel()
        volumeBefore?.let {
            try {
                audio.setStreamVolume(AudioManager.STREAM_ALARM, it, 0)
            } catch (error: SecurityException) {
                // same Do Not Disturb case as in setVolume
            }
        }
        volumeBefore = null
    }

    private fun play(settings: RingSettings) {
        setVolume(settings.volume)
        val own = settings.songPath?.let { File(it) }?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
        // the picked song, or else the phone's alarm sound, or else its ringtone
        val sources = listOfNotNull(
            own,
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        )
        player = sources.firstNotNullOfOrNull { open(it) }
    }

    private fun open(source: Uri): MediaPlayer? {
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(attributes)
            player.setDataSource(context, source)
            player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            player.isLooping = true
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
    }
}
