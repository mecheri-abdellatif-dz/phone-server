package dev.phoneserver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The app's fallback DoH listener and AdGuard's DoT listener both used 8853. On the phone the
 * app won the race, so AdGuard exited with "bind: address already in use" and encrypted DNS stayed
 * down even though its certificate was valid. Keep the ports distinct.
 */
class EncryptedDnsPortsTest {
    @Test fun theFallbackDohAndAdguardDotDoNotShareAPort() {
        assertEquals(8853, Doh.PORT)
        assertEquals(8854, AdGuardTls.DOT_PORT)
        assertNotEquals(Doh.PORT, AdGuardTls.DOT_PORT)
        assertNotEquals(AdGuardTls.HTTPS_PORT, AdGuardTls.DOT_PORT)
    }
}

