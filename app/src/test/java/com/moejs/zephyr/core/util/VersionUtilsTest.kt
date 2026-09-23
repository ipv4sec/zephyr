package com.moejs.zephyr.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 从 settings AboutSection 等价迁移（原 AboutSectionVersionTest 的比较器部分）。 */
class VersionUtilsTest {

    // ---- splitVersion ----

    @Test
    fun splitVersion_plainRelease() {
        val (base, pre) = splitVersion("1.7.0")
        assertEquals("1.7.0", base)
        assertEquals("", pre)
    }

    @Test
    fun splitVersion_preRelease() {
        val (base, pre) = splitVersion("1.7.0-rc1")
        assertEquals("1.7.0", base)
        assertEquals("rc1", pre)
    }

    @Test
    fun splitVersion_stripsBuildHash() {
        val (base, pre) = splitVersion("1.7.0-dev.2+g04bc2fa")
        assertEquals("1.7.0", base)
        assertEquals("dev.2", pre)
    }

    // ---- compareVersions ----

    @Test
    fun compareVersions_equal() {
        assertEquals(0, compareVersions("1.7.0", "1.7.0"))
        assertEquals(0, compareVersions("1.7.0-rc1", "1.7.0-rc1"))
    }

    @Test
    fun compareVersions_higherBaseVersion() {
        assertTrue(compareVersions("1.7.0", "1.6.0") > 0)
        assertTrue(compareVersions("2.0.0", "1.9.9") > 0)
    }

    @Test
    fun compareVersions_lowerBaseVersion() {
        assertTrue(compareVersions("1.6.0", "1.7.0") < 0)
        assertTrue(compareVersions("1.9.9", "2.0.0") < 0)
    }

    @Test
    fun compareVersions_releaseVsPreRelease() {
        // 正式版 > 预发布版
        assertTrue(compareVersions("1.7.0", "1.7.0-rc1") > 0)
        assertTrue(compareVersions("1.7.0-rc1", "1.7.0") < 0)
    }

    @Test
    fun compareVersions_preReleaseOrdering() {
        // rc2 > rc1
        assertTrue(compareVersions("1.7.0-rc2", "1.7.0-rc1") > 0)
        assertTrue(compareVersions("1.7.0-rc1", "1.7.0-rc2") < 0)
    }

    @Test
    fun compareVersions_devVsRc() {
        // "dev" < "rc" (lexicographic)
        assertTrue(compareVersions("1.7.0-rc1", "1.7.0-dev.2+g04bc2fa") > 0)
    }

    @Test
    fun compareVersions_differentSegmentCount() {
        // 1.7 > 1.7.0 because 1.7 maps to [1,7], 1.7.0 maps to [1,7,0]
        // getOrElse fills missing with 0, so they're equal
        assertEquals(0, compareVersions("1.7", "1.7.0"))
    }
}
