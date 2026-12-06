package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class HaCoreTest {
    @Test fun theSmallestOnlineIdLeads() {
        assertEquals("a", HaCore.leader(listOf("b", "c", "a")))
        assertEquals("node-1", HaCore.leader(listOf("node-2", "node-1")))
    }

    @Test fun onlyTheLeaderRunsTheApp() {
        val online = listOf("a", "b", "c")
        assertTrue(HaCore.isLeader(online, "a"))
        assertFalse(HaCore.isLeader(online, "b"))
        // When the leader drops offline, the next one takes over.
        assertTrue(HaCore.isLeader(listOf("b", "c"), "b"))
    }

    @Test fun blanksAreIgnoredAndNoNodeMeansNoLeader() {
        assertNull(HaCore.leader(listOf("", " ")))
        assertNull(HaCore.leader(emptyList()))
        assertFalse(HaCore.isLeader(emptyList(), "a"))
        assertFalse(HaCore.isLeader(listOf("a"), ""))
    }
}
