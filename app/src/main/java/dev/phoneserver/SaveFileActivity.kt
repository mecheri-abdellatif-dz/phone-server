package dev.phoneserver

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Receives `phoneserver://save?kind=backup` (or `kind=export&id=...`) from the dashboard and
 * opens Android's own "save to…" picker, so the user chooses any folder, SD card or cloud drive.
 */
class SaveFileActivity : Activity() {
    private var pending: File? = null
    private var suggested = "phone-server-backup.psbackup"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data
        val kind = uri?.getQueryParameter("kind") ?: "backup"
        val id = uri?.getQueryParameter("id").orEmpty()
        val file = try {
            when (kind) {
                "export" -> if (id.isEmpty()) null else export(id)
                else -> BackupJob.file(this).takeIf { it.isFile }
            }
        } catch (e: Exception) {
            Toast.makeText(this, e.message ?: "Couldn't prepare the file", Toast.LENGTH_LONG).show()
            null
        }
        if (file == null || !file.isFile) {
            Toast.makeText(this, "Nothing to save yet. Make the backup first.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        pending = file
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        suggested = if (kind == "export" && id.isNotEmpty()) "$id-data.psapp" else "phone-server-backup-$stamp.psbackup"
        val pick = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, suggested)
        }
        startActivityForResult(pick, REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST) return
        if (resultCode != RESULT_OK || data?.data == null) { finish(); return }
        val target: Uri = data.data!!
        val source = pending
        if (source == null || !source.isFile) { finish(); return }
        try {
            contentResolver.openOutputStream(target)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                ?: throw java.io.IOException("cannot open the chosen file")
            Toast.makeText(this, "Saved $suggested", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, e.message ?: "Couldn't write the file", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun export(id: String): File {
        val paths = Paths(this)
        val apps = Apps(this, paths)
        val app = apps.catalog.firstOrNull { it.id == id } ?: throw IllegalArgumentException("No module $id")
        val roots = apps.archiveRoots(app, Config(this), Alpine(this, paths), library = false)
        val f = File(cacheDir, "$id-data.psapp")
        f.outputStream().buffered(1 shl 16).use { AppArchive.write(roots, it) }
        return f
    }

    companion object { private const val REQUEST = 41 }
}


