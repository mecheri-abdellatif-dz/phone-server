package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class EmergencyCoreTest {
    @Test fun roundTripsTheModulesThatWereOn() {
        val ids = listOf("adguard", "gitea", "homeassistant")
        assertEquals(ids, EmergencyCore.decode(EmergencyCore.encode(ids)))
    }

    @Test fun dropsBlanksAndDuplicatesAndTrims() {
        assertEquals("a\nb", EmergencyCore.encode(listOf(" a ", "", "a", "b", "  ")))
        assertEquals(listOf("a", "b"), EmergencyCore.decode("a\n\n b \na\n"))
    }

    @Test fun anEmptyOrMissingStateIsEmpty() {
        assertEquals("", EmergencyCore.encode(emptyList()))
        assertTrue(EmergencyCore.decode(null).isEmpty())
        assertTrue(EmergencyCore.decode("").isEmpty())
    }
}
