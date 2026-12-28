package com.nicitaacom.alarm.ring

import android.media.AudioDeviceInfo
import android.media.AudioManager

/**
 * Android's own alarm volume. It has only a few steps (7 on some phones) and the lowest one is still
 * loud, so it stands at the top step while something plays, and the player does the exact dB.
 *
 * Shared by the ringing service and the preview: when an alarm rings during a preview, the end of the
 * preview must not lower the volume under the alarm. Used on the main thread only.
 */
object AlarmStream {
    private const val STREAM = AudioManager.STREAM_ALARM
    private var players = 0
    private var stepBefore: Int? = null

    fun raise(audio: AudioManager) {
        if (players++ > 0) return
        val before = audio.getStreamVolume(STREAM)
        if (set(audio, audio.getStreamMaxVolume(STREAM))) stepBefore = before
    }

    fun putBack(audio: AudioManager) {
        if (--players > 0) return
        stepBefore?.let { set(audio, it) }
        stepBefore = null
    }

    /** How many dB Android's alarm volume is below its top step right now, e.g. -29.7. */
    fun belowTop(audio: AudioManager): Float {
        fun at(step: Int) = audio.getStreamVolumeDb(STREAM, step, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
        val below = at(audio.getStreamVolume(STREAM)) - at(audio.getStreamMaxVolume(STREAM))
        return if (below.isFinite()) below else 0f
    }

    private fun set(audio: AudioManager, step: Int): Boolean = try {
        audio.setStreamVolume(STREAM, step, 0)
        true
    } catch (error: SecurityException) {
        // Do Not Disturb can forbid volume changes: belowTop then tells the player how much is missing
        false
    }
}
