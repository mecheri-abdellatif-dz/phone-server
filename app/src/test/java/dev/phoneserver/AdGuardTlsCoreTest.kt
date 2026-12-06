package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class AdGuardTlsCoreTest {
    private val sample = """
        http:
          address: 0.0.0.0:3000
        users: []
        tls:
          enabled: false
          server_name: old.example
        dns:
          bind_hosts:
            - 0.0.0.0
          port: 1053
        filters: []
    """.trimIndent() + "\n"

    @Test fun enablingReplacesTheTlsBlockAndKeepsTheRest() {
        val out = AdGuardTlsCore.withTls(sample, "phone.tail.ts.net", "/certs/fullchain.pem", "/certs/privkey.pem", 8443, 8853)
        assertTrue(AdGuardTlsCore.enabled(out))
        assertTrue(out.contains("server_name: phone.tail.ts.net"))
        assertTrue(out.contains("port_https: 8443"))
        assertTrue(out.contains("port_dns_over_tls: 8853"))
        assertTrue(out.contains("certificate_path: /certs/fullchain.pem"))
        assertTrue("the DNS section is untouched", out.contains("port: 1053"))
        assertTrue(out.contains("address: 0.0.0.0:3000"))
        assertFalse("the old server_name is gone", out.contains("old.example"))
    }

    @Test fun aFileWithoutATlsBlockGetsOneAppended() {
        val out = AdGuardTlsCore.withTls("dns:\n  port: 1053\n", "host", "/c", "/k", 8443, 8853)
        assertTrue(AdGuardTlsCore.enabled(out))
        assertTrue(out.contains("port: 1053"))
    }

    @Test fun disablingKeepsPathsButTurnsItOff() {
        val on = AdGuardTlsCore.withTls(sample, "host", "/c", "/k", 8443, 8853)
        val off = AdGuardTlsCore.withTlsDisabled(on)
        assertFalse(AdGuardTlsCore.enabled(off))
        assertTrue("paths stay so re-enabling is cheap", off.contains("certificate_path: /c"))
    }

    @Test fun plainYamlReportsDisabled() {
        assertFalse(AdGuardTlsCore.enabled(sample))
        assertFalse(AdGuardTlsCore.enabled("dns:\n  port: 1053\n"))
    }
}
