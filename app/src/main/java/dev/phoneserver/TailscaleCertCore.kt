package dev.phoneserver

import java.io.File
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.Date

/**
 * Reuses the TLS certificate tailscaled fetched for Serve.
 *
 * tailscaled stores each certificate it obtains in `<state>/certs/<name>.crt` and `.key`. The
 * LocalAPI route that hands the pair out is compiled out of Android builds (`!android` in
 * `ipn/localapi/cert.go`), which is why `tailscale cert` answers "404 page not found" on the
 * phone. Serve still fetches the certificate, so encrypted DNS reads that cache instead.
 *
 * Pure file and JVM-crypto code, unit-tested without Android.
 */
object TailscaleCertCore {
    /** The cache file tailscaled writes for [domain]; wildcards use its `wildcard_.` spelling. */
    fun cacheFile(stateDir: File, domain: String, key: Boolean): File {
        val name = domain.trim().trimEnd('.').replace("*.", "wildcard_.")
        return File(File(stateDir, "certs"), name + if (key) ".key" else ".crt")
    }

    /**
     * The cached pair for [domain], when both files exist, the certificate parses and is valid at
     * [now], and the private key signs for the certificate. Null otherwise.
     */
    fun read(stateDir: File, domain: String, now: Date = Date()): Pair<ByteArray, ByteArray>? {
        if (domain.isBlank()) return null
        val certFile = cacheFile(stateDir, domain, key = false)
        val keyFile = cacheFile(stateDir, domain, key = true)
        if (!certFile.isFile || !keyFile.isFile) return null
        val certBytes = runCatching { certFile.readBytes() }.getOrNull() ?: return null
        val keyBytes = runCatching { keyFile.readBytes() }.getOrNull() ?: return null
        return pair(certBytes, keyBytes, now)
    }

    /** Validates raw PEM bytes; separate from [read] so tests can supply a fixture. */
    fun pair(certPem: ByteArray, keyPem: ByteArray, now: Date = Date()): Pair<ByteArray, ByteArray>? {
        if (certPem.isEmpty() || keyPem.isEmpty()) return null
        val cert = parse(certPem) ?: return null
        if (cert.notAfter.before(now) || cert.notBefore.after(now)) return null
        if (!matches(cert, keyPem)) return null
        return certPem to keyPem
    }

    /** Copies the cached pair onto AdGuard's certificate paths. False when no usable pair exists. */
    fun install(stateDir: File, domain: String, certFile: File, keyFile: File, now: Date = Date()): Boolean {
        val (cert, key) = read(stateDir, domain, now) ?: return false
        certFile.parentFile?.mkdirs()
        certFile.writeBytes(cert)
        keyFile.writeBytes(key)
        return true
    }

    private fun parse(pem: ByteArray): X509Certificate? = runCatching {
        CertificateFactory.getInstance("X.509").generateCertificate(pem.inputStream()) as X509Certificate
    }.getOrNull()

    /**
     * Checks that the private key belongs to the certificate by signing a probe. A key we cannot
     * parse (for example a legacy SEC1 `EC PRIVATE KEY` block) is accepted only when it at least
     * looks like a key, because tailscaled writes both files together.
     */
    private fun matches(cert: X509Certificate, keyPem: ByteArray): Boolean {
        val der = der(keyPem) ?: return String(keyPem, Charsets.US_ASCII).contains("PRIVATE KEY")
        val key = privateKey(der) ?: return false
        val algorithm = when (key.algorithm) {
            "RSA" -> "SHA256withRSA"
            "EC" -> "SHA256withECDSA"
            else -> return true
        }
        return runCatching {
            val probe = "phone-server-certificate".toByteArray()
            val signer = Signature.getInstance(algorithm)
            signer.initSign(key)
            signer.update(probe)
            val signed = signer.sign()
            val verifier = Signature.getInstance(algorithm)
            verifier.initVerify(cert.publicKey)
            verifier.update(probe)
            verifier.verify(signed)
        }.getOrDefault(false)
    }

    private fun der(pem: ByteArray): ByteArray? {
        val text = String(pem, Charsets.US_ASCII)
        val body = text.substringAfter("-----BEGIN PRIVATE KEY-----", "")
            .substringBefore("-----END PRIVATE KEY-----", "")
        if (body.isBlank()) return null
        return runCatching { Base64.getMimeDecoder().decode(body) }.getOrNull()
    }

    private fun privateKey(der: ByteArray): PrivateKey? {
        val spec = PKCS8EncodedKeySpec(der)
        for (algorithm in listOf("RSA", "EC")) {
            runCatching { KeyFactory.getInstance(algorithm).generatePrivate(spec) }.getOrNull()?.let { return it }
        }
        return null
    }
}

