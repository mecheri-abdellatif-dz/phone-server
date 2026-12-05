package dev.homedroid

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * Encrypted DNS for AdGuard Home: the admin UI over HTTPS, DNS-over-HTTPS and DNS-over-TLS, using
 * the phone's Tailscale certificate (`tailscale cert`). Android apps can't bind 443/853, so the
 * admin UI and DoH listen on [HTTPS_PORT] and AdGuard's DoT on [DOT_PORT]; Tailscale Serve maps the
 * well-known ports to them on the tailnet.
 */
object AdGuardTls {
    const val HTTPS_PORT = 8443
    const val DOT_PORT = 8853

    private fun home(ctx: Context): File = File(Paths(ctx).root, "alpine/var/lib/adguardhome")
    private fun yaml(ctx: Context) = File(home(ctx), "AdGuardHome.yaml")
    private fun cert(ctx: Context, name: String) = File(home(ctx), "certs/$name")

    fun status(ctx: Context): JSONObject {
        val cfg = Config(ctx)
        val y = runCatching { yaml(ctx).readText() }.getOrDefault("")
        return JSONObject()
            .put("enabled", AdGuardTlsCore.enabled(y))
            .put("httpsPort", HTTPS_PORT)
            .put("dotPort", DOT_PORT)
            .put("certs", cert(ctx, "fullchain.pem").isFile && cert(ctx, "privkey.pem").isFile)
            .put("dnsName", runCatching { Tailscale(Paths(ctx), cfg).status().optString("dnsName") }.getOrDefault(""))
    }

    /** Fetches the certificate and turns encryption on. Returns an error, or null. */
    fun enable(ctx: Context): String? {
        val paths = Paths(ctx)
        val cfg = Config(ctx)
        if (!home(ctx).isDirectory) return "AdGuard Home isn't installed"
        val dns = runCatching { Tailscale(paths, cfg).status().optString("dnsName") }.getOrDefault("")
        if (dns.isEmpty()) return "Tailscale must be running with an HTTPS name (turn on MagicDNS and HTTPS Certificates in Tailscale)"
        val certFile = cert(ctx, "fullchain.pem").also { it.parentFile?.mkdirs() }
        val keyFile = cert(ctx, "privkey.pem")
        Tailscale(paths, cfg).cert(dns, certFile, keyFile)?.let { return it }
        val y = runCatching { yaml(ctx).readText() }.getOrElse { return "Couldn't read AdGuardHome.yaml: ${it.message}" }
        yaml(ctx).writeText(AdGuardTlsCore.withTls(y, dns, certFile.path, keyFile.path, HTTPS_PORT, DOT_PORT))
        cfg.adguardTls = true
        ServerService.restart(ctx)
        return null
    }

    fun disable(ctx: Context): String? {
        val cfg = Config(ctx)
        val f = yaml(ctx)
        if (!f.isFile) return "AdGuard Home isn't installed"
        val y = f.readText()
        if (AdGuardTlsCore.enabled(y)) f.writeText(AdGuardTlsCore.withTlsDisabled(y))
        cfg.adguardTls = false
        ServerService.restart(ctx)
        return null
    }
}