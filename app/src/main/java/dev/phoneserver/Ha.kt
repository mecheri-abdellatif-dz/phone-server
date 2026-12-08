package dev.phoneserver

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Highly-available apps across the cluster. Each app has a chosen primary phone; while it is
 * online it runs the app. When it stops answering for [GRACE_MS] the smallest online node takes
 * over, and the primary takes the app back when it returns. With single-active on, followers stop
 * their copy so only one phone serves it.
 *
 * The decision is deterministic on every phone because they all see the same online ids and the
 * same saved primary. The timestamp is refreshed by the cluster's own status probes, so a phone
 * that is merely slow is not replaced immediately.
 */
class Ha(private val ctx: Context, private val cfg: Config, private val apps: Apps) {
    private fun cluster() = Cluster.instance

    /** How long a primary may be unreachable before another phone takes over. */
    private val graceMs = 90_000L

    /**
     * This phone plus every member heard from recently. [probe] asks each member for its status,
     * which also refreshes [Peer.lastSeen]; the HA watch does that, while status reads stay cheap.
     */
    private fun onlineIds(probe: Boolean = false): List<String> {
        val c = cluster() ?: return emptyList()
        if (probe) runCatching { c.membersJson() }
        val now = System.currentTimeMillis()
        val ids = ArrayList<String>()
        ids.add(c.state.id)
        for (p in c.state.peers()) {
            if (p.lastSeen > 0 && now - p.lastSeen <= graceMs) ids.add(p.id)
        }
        return ids
    }

    fun status(): JSONObject {
        val c = cluster()
        val ids = onlineIds()
        val selfId = c?.state?.id.orEmpty()
        val ownerIds = ids.toSet()
        return JSONObject()
            .put("inCluster", c != null && c.state.peers().isNotEmpty())
            .put("members", ids.size)
            .put("selfId", selfId)
            .put("leader", HaCore.leader(ids) ?: JSONObject.NULL)
            .put("isLeader", HaCore.isLeader(ids, selfId))
            .put("singleActive", cfg.haSingleActive)
            .put("apps", JSONArray().apply {
                for (id in cfg.haApps.sorted()) {
                    val app = apps.catalog.firstOrNull { it.id == id }
                    val primary = cfg.haPrimary[id]
                    val owner = HaCore.owner(ids, primary)
                    put(JSONObject().put("id", id).put("name", app?.name ?: id)
                        .put("installed", app != null && apps.isInstalled(app))
                        .put("enabled", !cfg.isDisabled(id))
                        .put("primary", primary ?: JSONObject.NULL)
                        .put("owner", owner ?: JSONObject.NULL)
                        .put("ownerOnline", owner != null && owner in ownerIds)
                        .put("role", when {
                            owner == null -> "off"
                            owner == selfId -> "primary"
                            else -> "follower"
                        }))
                }
            })
    }

    /** Runs on the server's scheduler: promotes HA apps on the owner and, when asked, stops followers. */
    fun watch() {
        val ha = cfg.haApps
        if (ha.isEmpty()) return
        val c = cluster() ?: return restoreStopped(ha)
        // No other phone has ever been paired: a single phone keeps running everything.
        if (c.state.peers().isEmpty()) return restoreStopped(ha)
        val ids = onlineIds(probe = true)
        if (ids.isEmpty()) return restoreStopped(ha)
        val stopped = cfg.haStopped.toMutableSet()
        var changed = false
        for (id in ha) {
            val app = apps.catalog.firstOrNull { it.id == id } ?: continue
            val installed = apps.isInstalled(app)
            val enabled = !cfg.isDisabled(id)
            val owner = HaCore.isOwner(ids, cfg.haPrimary[id], c.state.id)
            when (HaCore.action(owner, cfg.haSingleActive, installed, enabled, id in stopped)) {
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
