package com.moejs.zephyr.feature.settings.presentation.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * parseVersionTag / isUpToDate（留在 AboutSection 的 tag 语义层）测试；
 * 比较器本体（compareVersions / splitVersion）已随实现迁 core/util/VersionUtilsTest。
 */
class AboutSectionVersionTest {

    // ---- parseVersionTag ----

    @Test
    fun parseVersionTag_stripsVPrefix() {
        assertEquals("1.7.0", parseVersionTag("v1.7.0"))
        assertEquals("1.7.0-rc1", parseVersionTag("v1.7.0-rc1"))
    }

    @Test
    fun parseVersionTag_withoutVPrefix() {
        assertEquals("1.7.0", parseVersionTag("1.7.0"))
        assertEquals("1.7.0-dev.2", parseVersionTag("1.7.0-dev.2"))
    }

    @Test
    fun parseVersionTag_trimsWhitespace() {
        assertEquals("1.7.0", parseVersionTag("  v1.7.0  "))
    }

    @Test
    fun parseVersionTag_returnsNullForBlank() {
        assertNull(parseVersionTag(""))
        assertNull(parseVersionTag("   "))
    }

    @Test
    fun parseVersionTag_takesSegmentBeforeSpace() {
        assertEquals("1.7.0", parseVersionTag("1.7.0 extra metadata"))
    }

    // ---- isUpToDate ----

    @Test
    fun sameVersion_isUpToDate() {
        assertTrue(isUpToDate("1.7.0", "1.7.0"))
        assertTrue(isUpToDate("1.7.0-rc1", "1.7.0-rc1"))
    }

    @Test
    fun currentIsRc_latestIsRelease_needsUpdate() {
        assertFalse(isUpToDate("1.7.0", "1.7.0-rc1"))
    }

    @Test
    fun currentIsDevBuild_latestIsRc_needsUpdate() {
        assertFalse(isUpToDate("1.7.0-rc1", "1.7.0-dev.2+g04bc2fa"))
    }

    @Test
    fun currentIsOlder_needsUpdate() {
        assertFalse(isUpToDate("1.7.0", "1.6.0"))
    }

    @Test
    fun currentIsNewer_isUpToDate() {
        assertTrue(isUpToDate("1.7.0", "1.8.0-dev"))
    }

    @Test
    fun latestEqualsCurrentWithBuildHash_isUpToDate() {
        // 1.7.0 == 1.7.0+g04bc2fa (build hash stripped)
        assertTrue(isUpToDate("1.7.0", "1.7.0+g04bc2fa"))
    }
}
