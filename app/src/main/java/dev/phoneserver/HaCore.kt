package dev.phoneserver

/**
 * Decides which cluster node should run a highly-available app. Every node sees the same set of
 * online node ids, so the online node with the smallest id is the leader without any coordination;
 * if it drops offline the next smallest takes over. Pure and unit-tested.
 */
object HaCore {
    /** The leader among [onlineIds], or null when none are online. */
    fun leader(onlineIds: List<String>): String? =
        onlineIds.map { it.trim() }.filter { it.isNotEmpty() }.minOrNull()

    fun isLeader(onlineIds: List<String>, selfId: String): Boolean =
        selfId.isNotEmpty() && leader(onlineIds) == selfId

    enum class Action { NONE, START, STOP }

    /**
     * What one node should do with one HA app. The leader starts it when it is stopped.
     * With [singleActive] on, a follower stops its copy so only one phone serves the app; with it
     * off, a follower keeps running its copy and only the leader is promoted on failover.
     * [stoppedByHa] marks an app this phone stopped as a follower, so it can be started again when
     * the node becomes the leader, single-active is turned off, or the cluster goes away.
     */
    fun action(isLeader: Boolean, singleActive: Boolean, installed: Boolean, enabled: Boolean,
               stoppedByHa: Boolean = false): Action = when {
        !installed -> Action.NONE
        isLeader && !enabled -> Action.START
        !isLeader && singleActive && enabled -> Action.STOP
        !isLeader && !singleActive && stoppedByHa -> Action.START
        else -> Action.NONE
    }
}
