package dev.phoneserver

/** Pure helpers for showing each Tailscale device as its own client in AdGuard Home. */
object AdGuardClientsCore {
    /**
     * Maps a device's Tailscale IPv4 to the stable loopback address AdGuard Home sees.
     *
     * Phone Server's patched tailscaled dials local services from a per-client loopback address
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

    /**
     * A stable, DNS-safe name for a tailnet device: lowercase letters/digits with single dashes,
     * under [suffix] (home.arpa by default). Null when nothing usable is left.
     */
    fun domain(name: String, suffix: String = "home.arpa"): String? {
        val label = buildString {
            for (c in name.trim().lowercase()) append(if (c in 'a'..'z' || c in '0'..'9') c else '-')
        }.trim('-').replace(Regex("-{2,}"), "-").take(63).trim('-')
        return if (label.isEmpty()) null else "$label.$suffix"
    }

    /**
     * True when a registered client must be switched to AdGuard's global settings. AdGuard's
     * client-add API defaults a new client to `use_global_settings: false` and
     * `filtering_enabled: false`, which would exempt that device from every blocklist.
     */
    fun needsGlobalSettings(useGlobalSettings: Boolean, useGlobalBlockedServices: Boolean): Boolean =
        !useGlobalSettings || !useGlobalBlockedServices
}

