package dev.phoneserver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePrefsCoreTest {
    @Test fun recommendedDefaultsAreTheSafeExpertChoice() {
        val p = UpdatePrefsCore.RECOMMENDED
        assertEquals(UpdatePrefs.CHANNEL_STABLE, p.channel)
        assertEquals(6, p.checkEveryHours)
        assertTrue(p.notify)
        assertFalse(p.autoDownload)
        assertFalse(p.autoInstall)
        assertTrue(p.checkOnStart)
        assertTrue(p.checkOnWifi)
        assertTrue(p.wifiOnly)
        assertTrue(p.keepApk)
        assertTrue(p.sound)
    }

    @Test fun normalizeClampsChannelAndInterval() {
        val fixed = UpdatePrefsCore.normalize(UpdatePrefs(channel = "nightly", checkEveryHours = 7))
        assertEquals(UpdatePrefs.CHANNEL_STABLE, fixed.channel)
        assertEquals(6, fixed.checkEveryHours)
        assertEquals(UpdatePrefs.CHANNEL_BETA, UpdatePrefsCore.normalize(UpdatePrefs(channel = "beta")).channel)
        assertEquals(0, UpdatePrefsCore.normalize(UpdatePrefs(checkEveryHours = 0)).checkEveryHours)
    }

    @Test fun stableSkipsPreReleasesAndBetaTakesThem() {
        assertTrue(UpdatePrefsCore.accepts(UpdatePrefs(), prerelease = false))
        assertFalse(UpdatePrefsCore.accepts(UpdatePrefs(), prerelease = true))
        assertTrue(UpdatePrefsCore.accepts(UpdatePrefs(channel = "beta"), prerelease = true))
    }

    @Test fun automaticDownloadsRespectTheWifiRule() {
        assertFalse(UpdatePrefsCore.mayDownload(UpdatePrefs(autoDownload = true, wifiOnly = true), onWifi = false))
        assertTrue(UpdatePrefsCore.mayDownload(UpdatePrefs(autoDownload = true, wifiOnly = true), onWifi = true))
        assertTrue(UpdatePrefsCore.mayDownload(UpdatePrefs(autoDownload = true, wifiOnly = false), onWifi = false))
        assertFalse(UpdatePrefsCore.mayDownload(UpdatePrefs(autoDownload = false), onWifi = true))
    }

    @Test fun dueForCheckHonoursTheIntervalAndManualMode() {
        val hour = 3600_000L
        assertFalse(UpdatePrefsCore.dueForCheck(UpdatePrefs(), last = 0, now = 5 * hour))
        assertTrue(UpdatePrefsCore.dueForCheck(UpdatePrefs(), last = 0, now = 6 * hour))
        assertFalse(UpdatePrefsCore.dueForCheck(UpdatePrefs(checkEveryHours = 0), last = 0, now = 100 * hour))
    }
}

