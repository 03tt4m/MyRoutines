package it.matteopinna.myroutines.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun parsesPreRelease() {
        val version = AppVersion.parse("0.1.0-alpha.1")
        assertEquals(AppVersion.Stage.ALPHA, version.stage)
        assertEquals("0.1.0-alpha.1", version.name)
        assertEquals(100_101, version.androidVersionCode)
        assertEquals("0.1.101", version.desktopPackageVersion)
    }

    @Test
    fun parsesStable() {
        val version = AppVersion.parse("1.2.3")
        assertEquals(AppVersion.Stage.STABLE, version.stage)
        assertEquals("1.2.3", version.name)
    }

    @Test
    fun ordersStagesMonotonically() {
        val ordered =
            listOf(
                "0.1.0-alpha.1",
                "0.1.0-alpha.2",
                "0.1.0-beta.1",
                "0.1.0-rc.1",
                "0.1.0",
                "0.1.1-alpha.1",
                "0.2.0",
                "1.0.0",
            ).map(AppVersion::parse)
        ordered.zipWithNext().forEach { (older, newer) ->
            assertTrue(older.androidVersionCode < newer.androidVersionCode, "${older.name} < ${newer.name}")
            assertTrue(older.desktopOrdinal() < newer.desktopOrdinal(), "${older.name} < ${newer.name} (desktop)")
        }
    }

    @Test
    fun rejectsInvalid() {
        assertFailsWith<IllegalArgumentException> { AppVersion.parse("1.0") }
        assertFailsWith<IllegalArgumentException> { AppVersion.parse("1.0.0-dev.1") }
    }

    private fun AppVersion.desktopOrdinal(): Long {
        val (a, b, c) = desktopPackageVersion.split('.').map(String::toLong)
        return a * 1_000_000_000 + b * 100_000 + c
    }
}
