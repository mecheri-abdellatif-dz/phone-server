package dev.phoneserver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdGuardClientsCoreTest {
    @Test fun mapsTailnetIpv4ToLoopback() {
        assertEquals("127.78.145.66", AdGuardClientsCore.synthetic("100.78.145.66"))
        assertEquals("127.72.53.126", AdGuardClientsCore.synthetic("100.72.53.126"))
    }

    @Test fun trimsWhitespace() {
        assertEquals("127.1.2.3", AdGuardClientsCore.synthetic(" 100.1.2.3 "))
    }

    @Test fun rejectsNonIpv4() {
        assertNull(AdGuardClientsCore.synthetic("fd7a:115c:a1e0::1"))
        assertNull(AdGuardClientsCore.synthetic("100.64.0"))
        assertNull(AdGuardClientsCore.synthetic("100.64.0.999"))
        assertNull(AdGuardClientsCore.synthetic("not-an-ip"))
        assertNull(AdGuardClientsCore.synthetic(""))
    }

    /** Two tailnet clients must map to two distinct AdGuard clients (no shared loopback). */
    @Test fun distinguishesTwoTailnetClients() {
        val a = AdGuardClientsCore.synthetic("100.78.145.66")
        val b = AdGuardClientsCore.synthetic("100.72.53.126")
        assertEquals("127.78.145.66", a)
        assertEquals("127.72.53.126", b)
        org.junit.Assert.assertNotEquals(a, b)
    }

    @Test fun makesDnsSafeHomeArpaNames() {
        assertEquals("thinkpad-l16.home.arpa", AdGuardClientsCore.domain("ThinkPad-L16"))
        assertEquals("phone-server.home.arpa", AdGuardClientsCore.domain("  Phone Server  "))
        assertEquals("a-b.home.arpa", AdGuardClientsCore.domain("a--b"))
        assertEquals("x.home.arpa", AdGuardClientsCore.domain("-x-"))
        assertEquals("node-1.home.arpa", AdGuardClientsCore.domain("node_1"))
    }

    @Test fun aNameWithNothingUsableHasNoDomain() {
        assertNull(AdGuardClientsCore.domain(""))
        assertNull(AdGuardClientsCore.domain("   "))
        assertNull(AdGuardClientsCore.domain("🤖"))
        assertNull(AdGuardClientsCore.domain("---"))
    }

    /** AdGuard's add-client default exempts a device from filtering; every client must use globals. */
    @Test fun clientsNeedGlobalSettingsUnlessBothFlagsAreOn() {
        assertTrue(AdGuardClientsCore.needsGlobalSettings(false, false))
        assertTrue(AdGuardClientsCore.needsGlobalSettings(true, false))
        assertTrue(AdGuardClientsCore.needsGlobalSettings(false, true))
        assertFalse(AdGuardClientsCore.needsGlobalSettings(true, true))
    }
}

