package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class LocaleCoreTest {
    @Test fun preferencesNormalize() {
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize(null))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize(""))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize("auto"))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize("fr-FR"))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.normalize("EN"))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.normalize("pt_br"))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.normalize("pt-PT"))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.normalize("en-US"))
        assertEquals(LocaleCore.ARABIC, LocaleCore.normalize("ar"))
        assertEquals(LocaleCore.ARABIC, LocaleCore.normalize("AR-EG"))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.normalize("pt-BR"))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.normalize(" Português "))
    }

    @Test fun systemFollowsThePhone() {
        assertNull(LocaleCore.tag(LocaleCore.SYSTEM))
        assertFalse(LocaleCore.pinned(LocaleCore.SYSTEM))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.ENGLISH))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.GERMAN))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("pt-PT")))
        assertEquals(LocaleCore.ARABIC, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("ar")))
    }

    @Test fun pinnedLanguagesWin() {
        assertEquals("en", LocaleCore.tag(LocaleCore.ENGLISH))
        assertEquals("pt-BR", LocaleCore.tag(LocaleCore.PORTUGUESE_BRAZIL))
        assertEquals("ar", LocaleCore.tag(LocaleCore.ARABIC)!!.substringBefore("-u-"))
        val ar = java.util.Locale.forLanguageTag(LocaleCore.tag(LocaleCore.ARABIC)!!)
        assertEquals("ar", ar.language)
        assertEquals("latn", ar.getUnicodeLocaleType("nu"))
        assertTrue(LocaleCore.pinned(LocaleCore.PORTUGUESE_BRAZIL))
        assertEquals(LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.effective(LocaleCore.PORTUGUESE_BRAZIL, Locale.ENGLISH))
        val pt = LocaleCore.locale(LocaleCore.tag(LocaleCore.PORTUGUESE_BRAZIL))!!
        assertEquals("pt", pt.language)
        assertEquals("BR", pt.country)
        assertNull(LocaleCore.locale(null))
    }

    @Test fun onlyShippedCataloguesAreSupported() {
        assertTrue(LocaleCore.supported("en"))
        assertTrue(LocaleCore.supported("en-GB"))
        assertTrue(LocaleCore.supported("pt"))
        assertTrue(LocaleCore.supported("pt-BR"))
        assertTrue(LocaleCore.supported("ar"))
        assertTrue(LocaleCore.supported("ar-EG"))
        assertFalse(LocaleCore.supported("fr"))
        assertFalse(LocaleCore.supported(null))
    }

    @Test fun offeredKeepsAStableOrder() {
        assertEquals(listOf(LocaleCore.SYSTEM, LocaleCore.ENGLISH, LocaleCore.PORTUGUESE_BRAZIL, LocaleCore.ARABIC), LocaleCore.offered)
    }

    @Test fun englishIsTheDefaultAndPortugueseBrazilRemainsSelectable() {
        assertEquals(LocaleCore.ENGLISH, LocaleCore.DEFAULT)
        assertEquals("en", LocaleCore.tag(LocaleCore.DEFAULT))
        assertTrue(LocaleCore.offered.contains(LocaleCore.PORTUGUESE_BRAZIL))
        assertTrue(LocaleCore.offered.contains(LocaleCore.ARABIC))
        assertTrue(LocaleCore.offered.contains(LocaleCore.SYSTEM))
    }
}

