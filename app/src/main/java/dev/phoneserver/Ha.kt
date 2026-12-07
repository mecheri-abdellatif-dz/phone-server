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
            .put("singleActive", cfg.haSingleActive)
            .put("apps", JSONArray().apply {
                for (id in cfg.haApps.sorted()) {
                    val app = apps.catalog.firstOrNull { it.id == id }
                    put(JSONObject().put("id", id).put("name", app?.name ?: id)
                        .put("installed", app != null && apps.isInstalled(app)).put("enabled", !cfg.isDisabled(id)))
                }
            })
    }

    /** Runs on the server's scheduler: promotes HA apps on the leader and, when asked, stops them on followers. */
    fun watch() {
        val ha = cfg.haApps
        if (ha.isEmpty()) return
        val c = cluster()
        val ids = if (c != null) onlineIds() else emptyList()
        // A phone that is alone (or left the cluster) must not stay in a follower's stopped state.
        if (c == null || ids.size < 2) { restoreStopped(ha); return }
        val leader = HaCore.isLeader(ids, c.state.id)
        val stopped = cfg.haStopped.toMutableSet()
        var changed = false
        for (id in ha) {
            val app = apps.catalog.firstOrNull { it.id == id } ?: continue
            val installed = apps.isInstalled(app)
            val enabled = !cfg.isDisabled(id)
            when (HaCore.action(leader, cfg.haSingleActive, installed, enabled, id in stopped)) {
                HaCore.Action.START -> {
                    if (!enabled) cfg.setDisabled(id, false)
                    if (stopped.remove(id)) cfg.haStopped = stopped
                    changed = changed || !enabled
                }
                HaCore.Action.STOP -> {
                    cfg.setDisabled(id, true)
                    stopped.add(id); cfg.haStopped = stopped
                    changed = true
                }
                HaCore.Action.NONE -> {}
            }
        }
        if (changed) ServerService.restart(ctx)
    }

    /** Starts again the apps this phone stopped as a follower; [ha] narrows it to the current HA set. */
    private fun restoreStopped(ha: Set<String>) {
        val stopped = cfg.haStopped
        if (stopped.isEmpty()) return
        val targets = stopped.filter { it in ha }
        if (targets.isEmpty()) return
        var changed = false
        for (id in targets) {
            if (cfg.isDisabled(id)) { cfg.setDisabled(id, false); changed = true }
        }
        cfg.haStopped = stopped - targets.toSet()
        if (changed) ServerService.restart(ctx)
    }
}
