package dev.phoneserver

import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class JobsTest {
    @After fun resetJobState() {
        if (Jobs.running) Jobs.finish(null)
    }

    @Test fun lifecycleTracksBeginStepLineAndFinish() {
        Jobs.begin("Updating 2 apps")
        assertTrue(Jobs.running)
        assertEquals("Updating 2 apps", Jobs.title)
        assertNull(Jobs.error)

        Jobs.step("Updating (1/2): Jellyfin")
        assertTrue(Jobs.running)
        assertEquals("Updating (1/2): Jellyfin", Jobs.title)
        Jobs.line("upgraded jellyfin")

        Jobs.finish(null)
        assertFalse(Jobs.running)
        assertNull(Jobs.error)
        val tail = Jobs.log.tail(4)
        assertEquals(
            listOf("â”€â”€ Updating 2 apps", "â”€â”€ Updating (1/2): Jellyfin", "upgraded jellyfin", "â”€â”€ done"),
            tail,
        )

        Jobs.begin("Updating (2/2): Home Assistant")
        Jobs.finish("Updated 1 of 2 apps; failed: Home Assistant (timeout)")
        assertFalse(Jobs.running)
        assertEquals("Updated 1 of 2 apps; failed: Home Assistant (timeout)", Jobs.error)
        assertEquals("â”€â”€ failed: Updated 1 of 2 apps; failed: Home Assistant (timeout)", Jobs.log.tail(1).single())
    }
}

