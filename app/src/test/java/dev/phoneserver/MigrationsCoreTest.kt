package dev.phoneserver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationsCoreTest {
    @Test
    fun everyOldModuleDataFolderMovesToTheNewName() {
        val moves = MigrationsCore.renames().toMap()
        for (app in listOf("mosquitto", "minio", "gitea", "forgejo", "grafana", "ntfy", "radicale")) {
            assertEquals("var/lib/phoneserver-$app", moves["var/lib/homedroid-$app"])
        }
        assertEquals("usr/local/lib/phoneserver", moves["usr/local/lib/homedroid"])
        assertTrue(MigrationsCore.renames().none { (from, to) -> from == to })
    }
}
