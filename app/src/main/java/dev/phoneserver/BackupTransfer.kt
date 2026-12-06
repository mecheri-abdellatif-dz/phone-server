package dev.phoneserver

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** Copies a finished archive into a user-visible folder, without asking for storage permission. */
object BackupTransfer {
    private const val MIME = "application/octet-stream"

    /**
     * Saves [source] into Downloads/PhoneServer on Android 10+, or the public Downloads folder
     * before that. Returns the visible path, or null when the system refused the write.
     */
    fun toDownloads(ctx: Context, source: File, name: String): String? {
        if (!source.isFile) return null
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, MIME)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/PhoneServer")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: return null
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Download/PhoneServer/$name"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PhoneServer").also { it.mkdirs() }
                val dest = File(dir, name)
                source.inputStream().use { input -> dest.outputStream().use { input.copyTo(it) } }
                MediaScannerConnection.scanFile(ctx, arrayOf(dest.path), arrayOf(MIME), null)
                dest.path
            }
        } catch (_: Exception) {
            null
        }
    }
}

