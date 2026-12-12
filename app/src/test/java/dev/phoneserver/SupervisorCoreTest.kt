package dev.phoneserver

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupervisorCoreTest {
    @Test fun aLongRunResetsTheCrashStreak() {
        assertEquals(0, SupervisorCore.nextStreak(5, SupervisorCore.FAST_CRASH_MS))
        assertEquals(0, SupervisorCore.nextStreak(5, 60_000))
        assertEquals(3, SupervisorCore.nextStreak(2, 4_000))
    }

    @Test fun itGivesUpAfterTooManyQuickExits() {
        assertFalse(SupervisorCore.gaveUp(0))
        assertFalse(SupervisorCore.gaveUp(SupervisorCore.MAX_FAST_CRASHES - 1))
        assertTrue(SupervisorCore.gaveUp(SupervisorCore.MAX_FAST_CRASHES))
        assertTrue(SupervisorCore.gaveUp(SupervisorCore.MAX_FAST_CRASHES + 3))
    }

    @Test fun nextStreakBuildsOnQuickExits() {
        assertEquals(1, SupervisorCore.nextStreak(0, 1_000))
        assertEquals(2, SupervisorCore.nextStreak(1, 2_000))
        assertEquals(6, SupervisorCore.nextStreak(5, 9_999))
    }

    @Test fun nextStreakResetsAtExactlyFastCrashMs() {
        // Exactly FAST_CRASH_MS is not a fast crash: the daemon stayed up long enough.
        assertEquals(0, SupervisorCore.nextStreak(5, SupervisorCore.FAST_CRASH_MS))
        assertEquals(0, SupervisorCore.nextStreak(0, SupervisorCore.FAST_CRASH_MS))
    }

    @Test fun nextStreakResetsOnLongRun() {
        assertEquals(0, SupervisorCore.nextStreak(5, 60_000))
        assertEquals(0, SupervisorCore.nextStreak(SupervisorCore.MAX_FAST_CRASHES, 10_000))
    }

    @Test fun gaveUpBoundary() {
        assertFalse(SupervisorCore.gaveUp(SupervisorCore.MAX_FAST_CRASHES - 1))
        assertTrue(SupervisorCore.gaveUp(SupervisorCore.MAX_FAST_CRASHES))
        assertTrue(SupervisorCore.gaveUp(100))
    }

    @Test fun crashLoopBuildsUpThenResets() {
        // Six quick exits in a row -> gave up
        var streak = 0
        repeat(6) { streak = SupervisorCore.nextStreak(streak, 1_000) }
        assertEquals(6, streak)
        assertTrue(SupervisorCore.gaveUp(streak))

        // One long run resets the streak
        streak = SupervisorCore.nextStreak(streak, 60_000)
        assertEquals(0, streak)
        assertFalse(SupervisorCore.gaveUp(streak))

        // Three more quick exits -> streak 3, not yet giving up
        repeat(3) { streak = SupervisorCore.nextStreak(streak, 1_000) }
        assertEquals(3, streak)
        assertFalse(SupervisorCore.gaveUp(streak))
    }
}
