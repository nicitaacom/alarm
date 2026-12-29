package com.nicitaacom.alarm.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID

/**
 * A picked song or image is copied into the folder `media`: the original can be moved or deleted
 * later, and the alarm still rings with it.
 */
object MediaFiles {
    data class Picked(val path: String, val name: String)

    private fun folder(context: Context): File =
        File(context.createDeviceProtectedStorageContext().filesDir, "media").apply { mkdirs() }

    fun copy(context: Context, uri: Uri): Picked? {
        val file = File(folder(context), UUID.randomUUID().toString())
        return try {
            // the app that owns the file answers both, and either can throw
            val name = displayName(context, uri)
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
                Picked(file.absolutePath, name)
            }
        } catch (error: Exception) {
            file.delete()
            null
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0)?.let { return it } }
        return uri.lastPathSegment ?: "file"
    }

    /** Decodes at most [maxSize] pixels on the long side, turned the way the camera meant it. */
    fun loadImage(path: String, maxSize: Int): Bitmap? = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, info, _ ->
            val longSide = maxOf(info.size.width, info.size.height)
            if (longSide > maxSize) {
                val scale = maxSize.toFloat() / longSide
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }
    } catch (error: Exception) {
        null
    }

    /** Deletes copies that nothing saved points to any more. */
    fun deleteUnused(context: Context, state: State) {
        val used = buildSet {
            state.alarms.forEach {
                add(it.imagePath)
                add(it.ring.songPath)
            }
            state.presets.forEach { add(it.ring.songPath) }
            state.timers.forEach { add(it.ring.songPath) }
            add(state.settings.timerSongPath)
        }
        folder(context).listFiles()?.forEach { if (it.absolutePath !in used) it.delete() }
    }
}
