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
}
