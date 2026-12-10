package dev.phoneserver

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

/**
 * Registers every Tailscale device as a named client in AdGuard Home, so its query log and
 * statistics show device names instead of the derived loopback address.
 *
 * Phone Server's patched tailscaled dials AdGuard from a per-device loopback address
 * (100.a.b.c -> 127.a.b.c), so AdGuard can already tell devices apart; this adds the names.
 * Runs on the server's scheduler; every step is best-effort and never throws.
 */
object AdGuardClients {
    private const val WEB_PORT = 3000

    fun sync(paths: Paths, cfg: Config, lanNames: Map<String, String> = emptyMap()) {
        val password = File(paths.root, "alpine/var/lib/adguardhome/.initial-password")
            .takeIf { it.isFile }?.readText()?.trim().orEmpty()
        if (password.isEmpty()) return
        val peers = if (cfg.tailscaleEnabled) runCatching { Tailscale(paths, cfg).peerAddresses() }.getOrDefault(emptyList())
            else emptyList()
        if (peers.isEmpty() && lanNames.isEmpty()) return
        val auth = "Basic " + Base64.getEncoder().encodeToString("admin:$password".toByteArray())
        val known = existingIds(auth)
        val knownDomains = existingRewrites(auth)
        for ((name, ip) in peers) {
            val synthetic = AdGuardClientsCore.synthetic(ip) ?: continue
            if (synthetic !in known) {
                val body = JSONObject().put("name", name).put("ids", listOf(synthetic)).toString()
                runCatching { post("/control/clients/add", auth, body) }
            }
        }
        // Tailnet and LAN devices both get <name>.home.arpa when that name is still free.
        for ((name, ip) in peers + lanNames.toList()) {
            val domain = AdGuardClientsCore.domain(name) ?: continue
            if (domain in knownDomains) continue
            val body = JSONObject().put("domain", domain).put("answer", ip).put("enabled", true).toString()
            runCatching { post("/control/rewrite/add", auth, body) }
        }
    }

    /**
     * Publishes service hostnames as DNS rewrites. Each name points at every address this phone
     * has, so `jellyfin.home.arpa` works on the LAN and over Tailscale alike. Existing rewrites are
     * left alone: a name the user set up by hand is never overwritten.
     */
    fun publish(paths: Paths, services: Map<String, List<String>>): Int {
        if (services.isEmpty()) return 0
        val password = File(paths.root, "alpine/var/lib/adguardhome/.initial-password")
            .takeIf { it.isFile }?.readText()?.trim().orEmpty()
        if (password.isEmpty()) return 0
        val auth = "Basic " + Base64.getEncoder().encodeToString("admin:$password".toByteArray())
        val known = existingRewrites(auth)
        var added = 0
        for ((domain, answers) in services) {
            for (ip in answers.map { it.trim() }.filter { it.isNotEmpty() }.distinct()) {
                if (known[domain] == ip) continue
                val body = JSONObject().put("domain", domain).put("answer", ip).put("enabled", true).toString()
                runCatching { post("/control/rewrite/add", auth, body) }.onSuccess { added++ }
            }
        }
        return added
    }

    /** Domains already in AdGuard's DNS rewrites, with their answers, so we don't re-add or hijack one. */
    private fun existingRewrites(auth: String): Map<String, String> = runCatching {
        val text = get("/control/rewrite/list", auth) ?: return emptyMap()
        val arr = JSONArray(text)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            o.optString("domain").takeIf { it.isNotEmpty() }?.let { it to o.optString("answer") }
        }.toMap()
    }.getOrDefault(emptyMap())

    /** All client ids already configured in AdGuard, so we don't re-add them each run. */
    private fun existingIds(auth: String): Set<String> = runCatching {
        val text = get("/control/clients", auth) ?: return emptySet()
        val clients = JSONObject(text).optJSONArray("clients") ?: return emptySet()
        val out = HashSet<String>()
        for (i in 0 until clients.length()) {
            val ids = clients.getJSONObject(i).optJSONArray("ids") ?: continue
            for (j in 0 until ids.length()) out += ids.optString(j)
        }
        out
    }.getOrDefault(emptySet())

    private fun open(path: String, auth: String): HttpURLConnection =
        (URL("http://127.0.0.1:$WEB_PORT$path").openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", auth)
            connectTimeout = 4000
            readTimeout = 4000
        }

    private fun get(path: String, auth: String): String? {
        val c = open(path, auth)
        return try {
            if (c.responseCode == 200) c.inputStream.readBytes().toString(Charsets.UTF_8) else null
        } finally {
            c.disconnect()
        }
    }

    private fun post(path: String, auth: String, body: String) {
        val c = open(path, auth)
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
            c.responseCode // drain
        } finally {
            c.disconnect()
        }
    }
}

