package dev.phoneserver

import org.junit.Assert.*
import org.junit.Test

class PowerCoreTest {
    @Test fun unknownOrMissingProfilesFallBackToBalanced() {
        assertEquals(PowerCore.BALANCED, PowerCore.normalize(null))
        assertEquals(PowerCore.BALANCED, PowerCore.normalize(""))
        assertEquals(PowerCore.BALANCED, PowerCore.normalize("performance"))
        assertEquals(PowerCore.MAX, PowerCore.normalize("max"))
        assertEquals(PowerCore.BALANCED, PowerCore.profile("nope").id)
    }

    @Test fun everyProfileHasADistinctIdAndSaneStandby() {
        val ids = PowerCore.PROFILES.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(listOf("extreme", "balanced", "saver", "max"), ids)
        val minutes = PowerCore.PROFILES.map { it.standbyMinutes }
        assertEquals(minutes.sortedDescending(), minutes)
        assertTrue(PowerCore.PROFILES.all { it.standbyMinutes in 1..120 })
    }

    @Test fun privilegedPartsMatchTheProfilesNonNullToggles() {
        for (p in PowerCore.PROFILES) {
            val expected = buildList {
                if (p.lowPower != null) add("Android battery saver")
                if (p.brightness != null) add("screen brightness")
                if (p.fixedPerformance != null) add("fixed performance mode")
            }
            assertEquals("${p.id}: $expected", expected, PowerCore.privilegedParts(p))
        }
        assertEquals(listOf("Android battery saver", "screen brightness", "fixed performance mode"),
            PowerCore.privilegedParts(PowerCore.profile("extreme")))
        assertEquals(listOf("Android battery saver", "fixed performance mode"),
            PowerCore.privilegedParts(PowerCore.profile("balanced")))
        assertTrue("screen brightness" !in PowerCore.privilegedParts(PowerCore.profile("balanced")))
    }

    @Test fun packageNamesAreCheckedBeforeTheyReachAShell() {
        assertTrue(PowerCore.validPackage("com.android.chrome"))
        assertTrue(PowerCore.validPackage("dev.phoneserver"))
        assertTrue(PowerCore.validPackage("a.b_c.d1"))
        assertFalse(PowerCore.validPackage(null))
        assertFalse(PowerCore.validPackage(""))
        assertFalse(PowerCore.validPackage("com"))
        assertFalse(PowerCore.validPackage("com..android"))
        assertFalse(PowerCore.validPackage("com.android chrome"))
        assertFalse(PowerCore.validPackage("com.android;rm -rf /"))
        assertFalse(PowerCore.validPackage("1com.android"))
        assertFalse(PowerCore.validPackage("a." + "b".repeat(254)))
    }

    @Test fun durationsReadLikeHumanText() {
        assertEquals("0 min", PowerCore.duration(0))
        assertEquals("0 min", PowerCore.duration(-5000))
        assertEquals("1 min", PowerCore.duration(60_000))
        assertEquals("59 min", PowerCore.duration(59 * 60_000L))
        assertEquals("1 h", PowerCore.duration(60 * 60_000L))
        assertEquals("1 h 20 min", PowerCore.duration(80 * 60_000L))
        assertEquals("26 h 40 min", PowerCore.duration(1600 * 60_000L))
    }

    @Test fun jsonCarriesEveryProfileAndAllowsNullSettings() {
        val arr = PowerCore.json()
        assertEquals(4, arr.length())
        val balanced = (0 until arr.length()).map(arr::getJSONObject).first { it.getString("id") == "balanced" }
        assertEquals("Balanced (recommended)", balanced.getString("title"))
        assertEquals(10, balanced.getInt("standbyMinutes"))
        assertEquals(false, balanced.getBoolean("lowPower"))
        assertTrue(balanced.isNull("brightness"))
        assertEquals(false, balanced.getBoolean("fixedPerformance"))
        val max = (0 until arr.length()).map(arr::getJSONObject).first { it.getString("id") == "max" }
        assertEquals(35, max.getInt("brightness"))
        assertEquals(true, max.getBoolean("lowPower"))
    }
}

