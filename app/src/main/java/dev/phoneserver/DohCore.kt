package dev.phoneserver

import java.util.Base64

/**
 * Shared pieces of the DNS-over-HTTPS endpoint that Tailscale Serve publishes on the tailnet
 * name. DoH requests arrive either as `POST /dns-query` with an `application/dns-message`
 * body, or as `GET /dns-query?dns=<base64url>`.
 */
object DohCore {
    const val PATH = "/dns-query"
    const val CONTENT_TYPE = "application/dns-message"

    /** Decodes the GET form's base64url value (padding optional). Null when it isn't valid. */
    fun decodeQuery(value: String?): ByteArray? {
        val v = value?.takeIf { it.isNotBlank() } ?: return null
        return try {
            Base64.getUrlDecoder().decode(v)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** DNS messages are at least a 12-byte header; cap the size so a bad body can't be huge. */
    fun isQuery(bytes: ByteArray?): Boolean = bytes != null && bytes.size >= 12 && bytes.size <= 4096

    /** A minimal recursive A query (RD=1) for [name], used by the dashboard's DoH self-test. */
    fun query(name: String, id: Int = 0x1234): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        out.write(byteArrayOf((id ushr 8).toByte(), id.toByte(), 0x01, 0x00, 0, 1, 0, 0, 0, 0, 0, 0))
        for (label in name.trim('.').split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            require(bytes.size in 1..63) { "invalid label" }
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        out.write(byteArrayOf(0, 1, 0, 1)) // QTYPE A, QCLASS IN
        return out.toByteArray()
    }

    /** The RCODE of a DNS answer (0 = NOERROR), or -1 when the message is too short. */
    fun rcode(answer: ByteArray): Int = if (answer.size < 4) -1 else answer[3].toInt() and 0x0F
}

