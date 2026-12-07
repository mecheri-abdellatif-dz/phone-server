package dev.phoneserver

import org.json.JSONArray
import org.json.JSONObject

/**
 * The manifest a whole-server backup carries: which modules were installed and whether they
 * were running. It lets a restore bring the modules back and start them, so the restored phone
 * works as it did without the user installing anything by hand.
 *
 * Pure and Android-free so it is unit-tested directly.
 */
object BackupCore {
    const val FORMAT = 2 // Bumped for the comprehensive backup; 1 is still read
    private const val MIN_FORMAT = 1

    /** One module in the backup: its id, and whether it was running (not turned off). */
    class Entry(val id: String, val enabled: Boolean)

    fun manifest(installed: List<Entry>, created: Long): ByteArray {
        val apps = JSONArray()
        for (e in installed) apps.put(JSONObject().put("id", e.id).put("enabled", e.enabled))
        return JSONObject()
            .put("format", FORMAT)
            .put("created", created)
            .put("apps", apps)
            .put("version", "1.0.13")
            .toString()
            .toByteArray(Charsets.UTF_8)
    }

    /** The modules in a manifest, or an empty list if it is missing, not ours, or malformed. */
    fun parse(bytes: ByteArray?): List<Entry> {
        if (bytes == null || bytes.isEmpty()) return emptyList()
        val o = try {
            JSONObject(String(bytes, Charsets.UTF_8))
        } catch (_: Exception) {
            return emptyList()
        }
        if (o.optInt("format", 0) !in MIN_FORMAT..FORMAT) return emptyList()
        val arr = o.optJSONArray("apps") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val e = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = e.optString("id")
            if (id.isEmpty()) null else Entry(id, e.optBoolean("enabled", true))
        }
    }
}

