package dev.phoneserver

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Highly-available apps across the cluster.
 *
 * Each app has a chosen primary phone. While the primary answers and the cluster has a majority,
 * the primary owns the app. When it stops answering, [HaLeaseCore] promotes the smallest healthy
 * phone and moves the app's term forward, so the old owner cannot keep acting after it comes back.
 * A returning primary takes the app back only once it reports the current term, which is what the
 * heartbeat exchange below establishes before any decision is taken.
 *
 * Two phones never form a majority, so `auto` mode falls back to manual there: the UI says so
 * instead of promising a failover it cannot guarantee.
 */
class Ha(private val ctx: Context, private val cfg: Config, private val apps: Apps) {
    private fun cluster() = Cluster.instance

    /** How long a member may stay silent before it counts as down. */
    private val failAfterMs: Long get() = cfg.haFailAfter * 1000L

    private fun memberList(probe: Boolean): Pair<String, List<HaLeaseCore.Member>>? {
        val c = cluster() ?: return null
        if (probe) runCatching { c.membersJson() }
        val now = System.currentTimeMillis()
        val out = ArrayList<HaLeaseCore.Member>()
        out.add(HaLeaseCore.Member(c.state.id, true))
        for (p in c.state.peers()) {
            out.add(HaLeaseCore.Member(p.id, p.lastSeen > 0 && now - p.lastSeen <= failAfterMs))
        }
        return c.state.id to out
    }

    private fun mode(members: Int): HaLeaseCore.Mode = when {
        cfg.haFailover == "manual" -> HaLeaseCore.Mode.MANUAL
        cfg.haFailover == "witness" -> HaLeaseCore.Mode.WITNESS
        members >= 3 -> HaLeaseCore.Mode.AUTOMATIC
        else -> HaLeaseCore.Mode.MANUAL
    }

    private fun modeName(mode: HaLeaseCore.Mode): String = when (mode) {
        HaLeaseCore.Mode.MANUAL -> "manual"
        HaLeaseCore.Mode.WITNESS -> "witness"
        HaLeaseCore.Mode.AUTOMATIC -> "auto"
    }

    /**
     * Exchanges lease terms with every member before deciding anything. A phone that was down
     * learns the newest term here, and every member records what the others hold so a promotion
     * is never based on a stale view.
     */
    private fun exchangeTerms(c: Cluster) {
        val mine = JSONObject().apply { for (id in cfg.haApps) put(id, cfg.haTerm(id)) }
        val body = JSONObject().put("id", c.state.id).put("terms", mine)
        for (p in c.state.peers()) {
            runCatching {
                val (status, reply) = c.peerJson(p, "POST", "/cluster/heartbeat", body, readTimeoutMs = 4000)
                if (status != 200) return@runCatching
                val theirs = reply.optJSONObject("terms") ?: return@runCatching
                for (id in cfg.haApps) {
                    val term = theirs.optLong(id, 0)
                    cfg.setHaPeerTerm(id, p.id, term)
                    // Fencing: adopt the newest term anybody reports, never go backwards.
                    if (term > cfg.haTerm(id)) cfg.setHaTerm(id, term)
                }
            }
        }
    }

    /** Whether a returning primary already has the current term for [id]. */
    private fun primaryReady(id: String): Boolean {
        val primary = cfg.haPrimary[id] ?: return true
        return cfg.haPeerTerm(id, primary) >= cfg.haTerm(id)
    }

    private fun decision(
        id: String,
        members: List<HaLeaseCore.Member>,
        mode: HaLeaseCore.Mode,
        single: Boolean,
        selfId: String
    ): HaLeaseCore.Decision {
        if (single) return HaLeaseCore.Decision(selfId.ifEmpty { null }, cfg.haTerm(id), "primary", "single phone", 1, 1)
        return HaLeaseCore.decide(
            HaLeaseCore.Input(
                selfId = selfId,
                primary = cfg.haPrimary[id],
                members = members,
                heldTerm = cfg.haTerm(id),
                mode = mode,
                currentOwner = cfg.haOwner(id),
                primaryReady = primaryReady(id),
            )
        )
    }

    fun status(): JSONObject {
        val c = cluster()
        val snap = memberList(probe = false)
        val selfId = snap?.first ?: ""
        val members = snap?.second.orEmpty()
        val single = c == null || c.state.peers().isEmpty()
        val mode = mode(members.size)
        val healthy = members.filter { it.healthy }.map { it.id }
        val now = System.currentTimeMillis()
        val memberHealth = JSONArray()
        // Self
        val selfPeer = c?.state?.peers()?.firstOrNull { it.id == selfId }
        val selfLastSeen = if (selfPeer != null) selfPeer.lastSeen else now
        memberHealth.put(JSONObject().put("id", selfId).put("name", c?.state?.name ?: "this phone")
            .put("online", true).put("lastSeen", selfLastSeen).put("rttMs", 0))
        // Peers
        for (p in c?.state?.peers().orEmpty()) {
            val age = if (p.lastSeen > 0) now - p.lastSeen else -1L
            // RTT is not stored on Peer; estimate from lastSeen age or use a small placeholder for online peers
            val rtt = if (p.lastSeen > 0 && now - p.lastSeen <= failAfterMs) 50 else 0
            memberHealth.put(JSONObject().put("id", p.id).put("name", p.name).put("online", p.lastSeen > 0 && now - p.lastSeen <= failAfterMs)
                .put("lastSeen", p.lastSeen).put("rttMs", rtt))
        }
        return JSONObject()
            .put("inCluster", !single)
            .put("members", healthy.size)
            .put("known", members.size)
            .put("quorum", HaLeaseCore.quorum(members.size))
            .put("mode", modeName(mode))
            .put("failAfter", cfg.haFailAfter)
            .put("selfId", selfId)
            .put("leader", HaCore.leader(healthy) ?: JSONObject.NULL)
            .put("isLeader", HaCore.isLeader(healthy, selfId))
            .put("singleActive", cfg.haSingleActive)
            .put("memberHealth", memberHealth)
            .put("apps", JSONArray().apply {
                for (id in cfg.haApps.sorted()) {
                    val app = apps.catalog.firstOrNull { it.id == id }
                    val d = decision(id, members, mode, single, selfId)
                    put(JSONObject().put("id", id).put("name", app?.name ?: id)
                        .put("installed", app != null && apps.isInstalled(app))
                        .put("enabled", !cfg.isDisabled(id))
                        .put("primary", cfg.haPrimary[id] ?: JSONObject.NULL)
                        .put("owner", d.owner ?: JSONObject.NULL)
                        .put("ownerOnline", d.owner != null && d.owner in healthy)
                        .put("role", d.role)
                        .put("term", d.term)
                        .put("quorum", d.quorum)
                        .put("reason", d.reason)
                        .put("healthy", d.healthy)
                        .put("needed", d.needed))
                }
            })
    }

    /** Runs on the server's scheduler: heartbeats, then promotes or stops this phone's copies. */
    fun watch() {
        val ha = cfg.haApps
        if (ha.isEmpty()) return
        val c = cluster() ?: return restoreStopped(ha)
        // No other phone has ever been paired: a single phone keeps running everything.
        if (c.state.peers().isEmpty()) return restoreStopped(ha)

        exchangeTerms(c)
        val (selfId, members) = memberList(probe = true) ?: return
        val mode = mode(members.size)
        val stopped = cfg.haStopped.toMutableSet()
        var changed = false

        for (id in ha) {
            val app = apps.catalog.firstOrNull { it.id == id } ?: continue
            val d = decision(id, members, mode, single = false, selfId = selfId)
            if (d.term > cfg.haTerm(id)) cfg.setHaTerm(id, d.term)
            if (cfg.haOwner(id) != d.owner) cfg.setHaOwner(id, d.owner)

            val isOwner = d.owner == selfId
            val installed = apps.isInstalled(app)
            val enabled = !cfg.isDisabled(id)
            when (HaCore.action(isOwner, cfg.haSingleActive, installed, enabled, id in stopped)) {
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
