package dev.phoneserver

import java.io.File

/**
 * Whole-server backup and restore.
 *
 * One archive holds every installed app's data, the Homedroid Tailscale state and the app
 * preferences. It reuses the same [AppArchive] format as the per-app export/import, so a
 * backup taken here can be restored after a reinstall or onto another phone, without the
 * helper scripts keeping module state in sync by hand.
 *
 * Restoring overwrites the current module data: stop the affected modules first.
 */
object Backup {
    /** The roots to archive, in a stable order so a restore reads them back into the same spots. */
    fun roots(apps: Apps, cfg: Config, alpine: Alpine, paths: Paths): List<AppArchive.Root> {
        val out = ArrayList<AppArchive.Root>()
        // Every catalog app, not just the installed ones: a backup taken before a reinstall must
        // find its roots again after it. Names are unique per app, or two apps' "data0" collide.
        for (app in apps.catalog) {
            for (r in apps.archiveRoots(app, cfg, alpine, library = false)) {
                out += AppArchive.Root("${app.id}~${r.name}", r.dir, r.skip)
            }
        }
        // The Tailscale node key: restoring it keeps the same node identity and login.
        out += AppArchive.Root("tailscale", File(paths.root, "tailscale"))
        // App preferences live beside filesDir, in shared_prefs.
        paths.root.parentFile?.let { out += AppArchive.Root("prefs", File(it, "shared_prefs")) }
        return out
    }

    /** Total uncompressed size of [roots], for a pre-flight check in the UI. */
    fun size(roots: List<AppArchive.Root>): Long = AppArchive.size(roots)

    /**
     * The manifest of the current install: every installed module and whether it is running.
     * A restore reads it back to reinstall the modules and start the ones that were on.
     */
    fun manifest(apps: Apps, cfg: Config): ByteArray =
        BackupCore.manifest(apps.installed().map { BackupCore.Entry(it.id, !cfg.isDisabled(it.id)) }, System.currentTimeMillis())

    /** Where automatic pre-update snapshots and safe-mode state live. */
    fun dir(paths: Paths) = File(paths.root, "backups").also { it.mkdirs() }

    /** The last settings snapshot, taken just before an update; see [snapshotSettings]. */
    fun snapshotFile(paths: Paths) = File(dir(paths), "pre-update.psbackup")

    /**
     * The small, high-value settings a broken release most often corrupts: the dashboard layout
     * and the tailnet identity. Module data is not included, so this stays tiny and fast.
     */
    fun settingsRoots(paths: Paths): List<AppArchive.Root> = listOf(
        AppArchive.Root("uiprefs", File(paths.root, "ui-prefs.json")),
        AppArchive.Root("tailscale", File(paths.root, "tailscale")),
    )

    /** Best-effort snapshot taken before an update, so the emergency restore has something to put back. */
    fun snapshotSettings(paths: Paths): Boolean = try {
        snapshotFile(paths).outputStream().use { AppArchive.write(settingsRoots(paths), it) }
        true
    } catch (_: Exception) {
        false
    }

    /** Restores the last pre-update settings snapshot; false if there is none. */
    fun restoreSettings(paths: Paths): Boolean {
        val f = snapshotFile(paths)
        if (!f.isFile) return false
        f.inputStream().use { AppArchive.read(settingsRoots(paths), it) }
        return true
    }
}

