package dev.phoneserver

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * Encrypted DNS for AdGuard Home: the admin UI over HTTPS, DNS-over-HTTPS and DNS-over-TLS, using
 * the phone's Tailscale certificate (`tailscale cert`). Android apps can't bind 443/853, so the
 * admin UI and DoH listen on [HTTPS_PORT] and AdGuard's DoT on [DOT_PORT]; Tailscale Serve maps the
 * well-known ports to them on the tailnet. [DOT_PORT] must stay different from [Doh.PORT], the
 * loopback listener used by the app's own DoH fallback.
 */
object AdGuardTls {
    const val HTTPS_PORT = 8443
    const val DOT_PORT = 8854
    /** Guest (proot) path of the certificate folder; AdGuard can't see Android's real paths. */
    private const val GUEST_HOME = "/var/lib/adguardhome"

    @Volatile private var lastError: String? = null

    private fun home(ctx: Context): File = File(Paths(ctx).root, "alpine$GUEST_HOME")
    private fun yaml(ctx: Context) = File(home(ctx), "AdGuardHome.yaml")
    private fun cert(ctx: Context, name: String) = File(home(ctx), "certs/$name")

    /**
     * True when AdGuard accepts both the HTTPS admin/DoH listener and the DoT listener. Checking
     * only 8443 used to report success while DoT was unable to bind its port.
     */
    /** Ports AdGuard must answer on for DNS filtering to actually work: HTTPS admin/DoH, DoT, and plain DNS. */
    private fun listening(): Boolean = listOf(HTTPS_PORT, DOT_PORT, Doh.UPSTREAM_PORT).all { port ->
        try {
            java.net.Socket().use { it.connect(java.net.InetSocketAddress("127.0.0.1", port), 700); true }
        } catch (_: Exception) { false }
    }

    fun status(ctx: Context): JSONObject {
        val cfg = Config(ctx)
        val y = runCatching { yaml(ctx).readText() }.getOrDefault("")
        val ts = runCatching { Tailscale(Paths(ctx), cfg).status() }.getOrNull() ?: JSONObject()
        return JSONObject()
            .put("enabled", AdGuardTlsCore.enabled(y))
            .put("httpsPort", HTTPS_PORT)
            .put("dotPort", DOT_PORT)
            .put("certs", cert(ctx, "fullchain.pem").isFile && cert(ctx, "privkey.pem").isFile)
            .put("listening", listening())
            .put("dnsName", ts.optString("dnsName"))
            .put("certDomains", ts.optJSONArray("certDomains") ?: org.json.JSONArray())
            .put("error", lastError ?: JSONObject.NULL)
    }

    /** Fetches the certificate and turns encryption on. Returns an error, or null. */
    fun enable(ctx: Context): String? {
        val paths = Paths(ctx)
        val cfg = Config(ctx)
        if (!home(ctx).isDirectory) return "AdGuard Home isn't installed".also { lastError = it }
        val ts = runCatching { Tailscale(paths, cfg).status() }.getOrNull() ?: JSONObject()
        val dns = ts.optString("dnsName")
        if (dns.isEmpty()) {
            return "Tailscale must be running with an HTTPS name. Turn on MagicDNS in Tailscale, then try again.".also { lastError = it }
        }
        val domains = ts.optJSONArray("certDomains")
        if (domains != null && domains.length() > 0 && (0 until domains.length()).none { domains.optString(it).trimEnd('.') == dns.trimEnd('.') }) {
            return "Tailscale hasn't issued an HTTPS certificate for $dns. In the Tailscale admin console open DNS and turn on HTTPS Certificates, then try again.".also { lastError = it }
        }
        val certFile = cert(ctx, "fullchain.pem").also { it.parentFile?.mkdirs() }
        val keyFile = cert(ctx, "privkey.pem")
        Tailscale(paths, cfg).cert(dns, certFile, keyFile)?.let { return it.also { e -> lastError = e } }
        val y = runCatching { yaml(ctx).readText() }.getOrElse { return "Couldn't read AdGuardHome.yaml: ${it.message}".also { e -> lastError = e } }
        // AdGuard runs inside proot, where the Alpine root is "/". The host path is not visible
        // there, so the YAML must point at the guest path of the same files.
        val guestCert = "$GUEST_HOME/certs/${certFile.name}"
        val guestKey = "$GUEST_HOME/certs/${keyFile.name}"
        yaml(ctx).writeText(AdGuardTlsCore.withTls(y, dns, guestCert, guestKey, HTTPS_PORT, DOT_PORT))
        cfg.adguardTls = true
        lastError = null
        ServerService.restart(ctx)
        return null
    }

    fun disable(ctx: Context): String? {
        val cfg = Config(ctx)
        val f = yaml(ctx)
        if (!f.isFile) return "AdGuard Home isn't installed".also { lastError = it }
        val y = f.readText()
        if (AdGuardTlsCore.enabled(y)) f.writeText(AdGuardTlsCore.withTlsDisabled(y))
        cfg.adguardTls = false
        lastError = null
        ServerService.restart(ctx)
        return null
    }
}
