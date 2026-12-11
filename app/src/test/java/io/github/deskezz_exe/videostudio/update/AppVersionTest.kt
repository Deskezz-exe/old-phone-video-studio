package io.github.deskezz_exe.videostudio.update

import io.github.deskezz_exe.videostudio.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun parsesTagsAndVersionNames() {
        assertEquals(AppVersion(0, 1, 0, AppVersion.Stage.Alpha, 1), AppVersion.parse("v0.1.0-alpha.1"))
        assertEquals(AppVersion(1, 2, 3), AppVersion.parse("1.2.3"))
        assertEquals(AppVersion(2, 0, 0, AppVersion.Stage.Rc, 4), AppVersion.parse("2.0.0-rc.4"))
    }

    @Test
    fun rejectsUnsupportedVersions() {
        listOf("", "1.2", "v1.2.3.4", "1.2.3-alpha", "1.2.3-alpha.0", "1.2.3-dev.1", "1.100.0", "1.2.3-debug", "env-1")
            .forEach { assertNull(it, AppVersion.parse(it)) }
    }

    @Test
    fun ordersPreReleasesBeforeTheStableRelease() {
        val ordered = listOf(
            "0.1.0-alpha.1", "0.1.0-alpha.2", "0.1.0-alpha.10", "0.1.0-beta.1", "0.1.0-rc.1", "0.1.0",
            "0.1.1-alpha.1", "0.1.1", "0.2.0", "1.0.0",
        ).map { AppVersion.parse(it)!! }
        assertEquals(ordered, ordered.shuffled().sorted())
        assertEquals(ordered.map { it.versionCode }.sorted(), ordered.map { it.versionCode })
    }

    @Test
    fun computesVersionCodes() {
        assertEquals(100_001, AppVersion.parse("0.1.0-alpha.1")!!.versionCode)
        assertEquals(100_999, AppVersion.parse("0.1.0")!!.versionCode)
        assertEquals(12_345_601, AppVersion.parse("1.23.45-rc.1")!!.versionCode)
    }

    @Test
    fun roundTripsThroughToString() {
        listOf("0.1.0-alpha.1", "1.2.3", "3.0.0-beta.12").forEach {
            assertEquals(it, AppVersion.parse(it).toString())
        }
    }

    @Test
    fun knowsPreReleases() {
        assertTrue(AppVersion.parse("0.1.0-alpha.1")!!.isPreRelease)
        assertFalse(AppVersion.parse("0.1.0")!!.isPreRelease)
    }

    @Test
    fun buildVersionCodeMatchesTheVersionName() {
        // The Gradle build script derives versionCode with its own copy of the formula.
        val version = requireNotNull(AppVersion.parse(BuildConfig.APP_VERSION)) { BuildConfig.APP_VERSION }
        assertEquals(BuildConfig.VERSION_CODE, version.versionCode)
    }
}
