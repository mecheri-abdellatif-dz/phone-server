package dev.phoneserver

/**
 * Recognises apk's database-lock contention.
 *
 * apk keeps one database per Alpine rootfs. When two apk processes run at once (an install
 * script and a background `apk update`, for example) one fails with "Unable to lock database:
 * Resource temporarily unavailable" and the whole install aborts. [Alpine.run] serialises apk
 * scripts and uses this to decide whether to retry instead of failing the install.
 */
object ApkLockCore {
    private val MESSAGES = listOf(
        "unable to lock database",
        "failed to open apk database",
        "could not lock database",
    )

    /** True when [output] is apk reporting that another process holds its database lock. */
    fun isLockError(output: String): Boolean {
        val text = output.lowercase()
        if (MESSAGES.any { it in text }) return true
        // Some apk builds only say the errno; keep it tied to apk so unrelated timeouts don't match.
        return "resource temporarily unavailable" in text && "apk" in text
    }
}

