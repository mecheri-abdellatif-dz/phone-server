package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class ProjectsCoreTest {
    @Test fun relativePathsAreNormalized() {
        assertEquals("", ProjectsCore.safeRelative(""))
        assertEquals("", ProjectsCore.safeRelative(" / "))
        assertEquals("a/b", ProjectsCore.safeRelative(" /a/b/ "))
        assertEquals("src/main/App.kt", ProjectsCore.safeRelative("src\\main\\App.kt"))
    }

    @Test fun traversalAndEmptySegmentsAreRejected() {
        for (bad in listOf("..", "../x", "a/../../b", "a//b", "a/./b", "a/\u0000b")) {
            assertNull(bad, ProjectsCore.safeRelative(bad))
        }
    }

    @Test fun projectNamesAreRestricted() {
        assertTrue(ProjectsCore.safeProject("my-app_1"))
        assertTrue(ProjectsCore.safeProject("app.v2"))
        for (bad in listOf("", ".", "..", "a/b", "a b", "a\\b", "x".repeat(65))) {
            assertFalse(bad, ProjectsCore.safeProject(bad))
        }
    }

    @Test fun shellArgumentsAreQuoted() {
        assertEquals("'plain'", ProjectsCore.shellQuote("plain"))
        assertEquals("'a b'", ProjectsCore.shellQuote("a b"))
        assertEquals("'it'\\''s'", ProjectsCore.shellQuote("it's"))
    }
}
