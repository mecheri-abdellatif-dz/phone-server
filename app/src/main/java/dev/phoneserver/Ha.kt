package dev.phoneserver

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Highly-available apps across the cluster: for every app the user marks HA, the online node with
 * the smallest id runs it, and when that node drops offline the next one starts it. Opt-in per app,
 * and it only acts when the cluster has more than one online node, so a single phone is untouched.
 *
 * This is active-passive keep-alive: it promotes the app on the new leader after a failover. It
 * never stops a running app, so a misconfigured cluster can't leave an app with nowhere to run.
 */
class Ha(private val ctx: Context, private val cfg: Config, private val apps: Apps) {
    private fun cluster() = Cluster.instance

    private fun onlineIds(): List<String> {
        val c = cluster() ?: return emptyList()
        val ids = ArrayList<String>()
        ids.add(c.state.id)
        runCatching {
            val members = c.membersJson()
            for (i in 0 until members.length()) {
                val m = members.getJSONObject(i)
                if (m.optBoolean("online")) ids.add(m.optString("id"))
            }
        }
        return ids
    }

    fun status(): JSONObject {
        val c = cluster()
        val ids = onlineIds()
        val leader = HaCore.leader(ids)
        val selfId = c?.state?.id.orEmpty()
        return JSONObject()
            .put("inCluster", c != null && ids.size > 1)
            .put("members", ids.size)
            .put("selfId", selfId)
            .put("leader", leader ?: JSONObject.NULL)
            .put("isLeader", leader != null && leader == selfId)
            .put("apps", JSONArray().apply {
                for (id in cfg.haApps.sorted()) {
                    val app = apps.catalog.firstOrNull { it.id == id }
                    put(JSONObject().put("id", id).put("name", app?.name ?: id)
                        .put("installed", app != null && apps.isInstalled(app)).put("enabled", !cfg.isDisabled(id)))
                }
            })
    }

    /** Runs on the server's scheduler: promotes HA apps on the leader after a failover. */
    fun watch() {
        val ha = cfg.haApps
        if (ha.isEmpty()) return
        val c = cluster() ?: return
        val ids = onlineIds()
        if (ids.size < 2 || !HaCore.isLeader(ids, c.state.id)) return
        var changed = false
        for (id in ha) {
            val app = apps.catalog.firstOrNull { it.id == id } ?: continue
            if (apps.isInstalled(app) && cfg.isDisabled(id)) {
                cfg.setDisabled(id, false)
                changed = true
            }
        }
        if (changed) ServerService.restart(ctx)
    }
}
