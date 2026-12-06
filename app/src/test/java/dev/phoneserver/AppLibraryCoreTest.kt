package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class AppLibraryCoreTest {
    @Test fun searchByNameOrIdWithinActiveGroup() {
        fun matches(query: String, installed: Boolean, filter: Int) =
            AppLibraryCore.matches("Home Assistant", "homeassistant", query, installed, filter)

        assertTrue(matches("", false, 0))
        assertTrue(matches("ME ASS", true, 1))
        assertTrue(matches("HOMEASS", false, 2))
        assertFalse(matches("home", false, 1))
        assertFalse(matches("home", true, 2))
        assertFalse(matches("server", true, 0))
    }

    @Test fun categoriesKeepTheLibraryOrderAndUnknownAppsLast() {
        assertTrue(AppLibraryCore.categoryRank("media") < AppLibraryCore.categoryRank("dev"))
        assertEquals(AppLibraryCore.categoryRank("other"), AppLibraryCore.categoryRank("made-up"))
        assertEquals("other", AppLibraryCore.categoryKey("made-up"))
    }
}

