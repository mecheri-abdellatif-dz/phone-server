package dev.phoneserver

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkLockCoreTest {
    @Test fun recognisesTheLockErrorsApkPrints() {
        val real = """
            ERROR: Unable to lock database: Resource temporarily unavailable
            ERROR: Failed to open apk database: Resource temporarily unavailable
        """.trimIndent()
        assertTrue(ApkLockCore.isLockError(real))
        assertTrue(ApkLockCore.isLockError("ERROR: Unable to lock database"))
        assertTrue(ApkLockCore.isLockError("ERROR: could not lock database"))
    }

    @Test fun ignoresUnrelatedApkFailures() {
        assertFalse(ApkLockCore.isLockError(""))
        assertFalse(ApkLockCore.isLockError("ERROR: unable to select packages: sonarr (no such package)"))
        assertFalse(ApkLockCore.isLockError("TLS: server certificate not trusted"))
        // An errno alone, without apk in the text, is not a lock error.
        assertFalse(ApkLockCore.isLockError("curl: (28) Resource temporarily unavailable"))
    }

    @Test fun acceptsTheBareErrnoWhenApkIsMentioned() {
        assertTrue(ApkLockCore.isLockError("apk: Resource temporarily unavailable"))
    }
}

