package dev.phoneserver

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * DNS-over-HTTPS for the Tailscale name.
 *
 * The listener is bound to loopback only, so nothing on the LAN can reach it directly: only
 * `tailscale serve --set-path=/dns-query`, which proxies over loopback, publishes it (with a
 * valid `.ts.net` certificate) to the tailnet. Queries are forwarded to AdGuard Home's plain
 * DNS on [UPSTREAM_PORT] and the raw answer is returned.
 */
object Doh {
    /**
     * Local port the app's fallback DoH listener uses; `Doh.PORT` in the serve rule must match.
     * AdGuard's DoT deliberately uses a different port ([AdGuardTls.DOT_PORT]) so the two
     * listeners can run at the same time.
     */
    const val PORT = 8853
    const val UPSTREAM_PORT = 1053
    private const val MAX_ANSWER = 4096

    fun route(r: Request): Response {
        if (r.path != DohCore.PATH) return Response.error(404, "no such endpoint")
        val query = when (r.method) {
            "GET" -> DohCore.decodeQuery(r.query["dns"])
            "POST" -> r.body
            else -> null
        }
        if (!DohCore.isQuery(query)) return Response.error(400, "Expected a DNS query")
        val answer = forward(query!!, UPSTREAM_PORT) ?: return Response.error(502, "No answer from AdGuard Home")
        return Response(200, answer, DohCore.CONTENT_TYPE, mapOf("Cache-Control" to "no-store"))
    }

    /** Sends [query] to a plain DNS server and returns its answer, or null on timeout/error. */
    fun forward(query: ByteArray, port: Int): ByteArray? = try {
        DatagramSocket().use { socket ->
            socket.soTimeout = 5000
            socket.connect(InetAddress.getLoopbackAddress(), port)
            socket.send(DatagramPacket(query, query.size))
            val buf = ByteArray(MAX_ANSWER)
            val packet = DatagramPacket(buf, buf.size)
            socket.receive(packet)
            buf.copyOf(packet.length)
        }
    } catch (_: Exception) {
        null
    }
}

