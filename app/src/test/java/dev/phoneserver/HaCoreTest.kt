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

    @Test fun onlyTheLeaderStartsAndFollowersStopOnlyInSingleActiveMode() {
        assertEquals(HaCore.Action.START, HaCore.action(true, true, true, false))
        assertEquals(HaCore.Action.NONE, HaCore.action(true, true, true, true))
        assertEquals(HaCore.Action.STOP, HaCore.action(false, true, true, true))
        assertEquals(HaCore.Action.NONE, HaCore.action(false, false, true, true))
        assertEquals(HaCore.Action.NONE, HaCore.action(false, true, true, false))
        // An app that is not installed anywhere is never started or stopped.
        assertEquals(HaCore.Action.NONE, HaCore.action(true, true, false, false))
        assertEquals(HaCore.Action.NONE, HaCore.action(false, true, false, true))
    }

    @Test fun aFollowerStartsAgainWhatItStoppedWhenSingleActiveGoesAway() {
        assertEquals(HaCore.Action.START, HaCore.action(false, false, true, false, stoppedByHa = true))
        assertEquals(HaCore.Action.START, HaCore.action(false, false, true, true, stoppedByHa = true))
        // The leader also clears the flag by starting the app.
        assertEquals(HaCore.Action.START, HaCore.action(true, true, true, false, stoppedByHa = true))
        // An app the user stopped, and that HA never touched, stays stopped.
        assertEquals(HaCore.Action.NONE, HaCore.action(false, false, true, false, stoppedByHa = false))
        assertEquals(HaCore.Action.NONE, HaCore.action(false, true, true, false, stoppedByHa = true))
    }
}
