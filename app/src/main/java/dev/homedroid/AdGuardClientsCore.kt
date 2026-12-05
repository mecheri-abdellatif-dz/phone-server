package dev.homedroid

/** Pure helpers for showing each Tailscale device as its own client in AdGuard Home. */
object AdGuardClientsCore {
    /**
     * Maps a device's Tailscale IPv4 to the stable loopback address AdGuard Home sees.
     *
     * Homedroid's patched tailscaled dials local services from a per-client loopback address
     * (see native/patches/tailscale-local-port-map.patch), so a device at 100.a.b.c reaches
     * AdGuard as 127.a.b.c. Tailnet IPv4s live in 100.64.0.0/10, so the last three octets are
     * unique per device. Returns null when [ip] isn't a plain IPv4 address.
     */
    fun synthetic(ip: String): String? {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return null
        val n = parts.map { it.toIntOrNull() ?: return null }
        if (n.any { it !in 0..255 }) return null
        return "127.${n[1]}.${n[2]}.${n[3]}"
    }
}
