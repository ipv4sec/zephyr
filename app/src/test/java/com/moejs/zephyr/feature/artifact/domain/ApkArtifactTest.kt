package com.moejs.zephyr.feature.artifact.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkArtifactTest {

    // ---- artifactKey ----

    @Test
    fun artifactKey_sameFileSameIdentity() {
        assertEquals(
            artifactKey("/p/app.apk", 1000L, 2000L),
            artifactKey("/p/app.apk", 1000L, 2000L)
        )
    }

    @Test
    fun artifactKey_rebuildChangesIdentity() {
        val base = artifactKey("/p/app.apk", 1000L, 2000L)
        // gradle 重建：mtime 或 size 变化 → 视为新产物
        assertNotEquals(base, artifactKey("/p/app.apk", 1001L, 2000L))
        assertNotEquals(base, artifactKey("/p/app.apk", 1000L, 2001L))
    }

    @Test
    fun artifactKey_differentPathDifferentIdentity() {
        assertNotEquals(
            artifactKey("/p/a.apk", 1000L, 2000L),
            artifactKey("/q/a.apk", 1000L, 2000L)
        )
    }

    // ---- computeIsNewer ----

    @Test
    fun computeIsNewer_higherVersionName() {
        assertTrue(computeIsNewer("1.3.0", 3L, "1.2.3", 2L)!!)
    }

    @Test
    fun computeIsNewer_lowerVersionName() {
        assertFalse(computeIsNewer("1.2.0", 30L, "1.3.0", 2L)!!)
    }

    @Test
    fun computeIsNewer_sameNameDifferentCode() {
        // versionName 相同：比 versionCode
        assertTrue(computeIsNewer("1.3.0", 31L, "1.3.0", 30L)!!)
        assertFalse(computeIsNewer("1.3.0", 29L, "1.3.0", 30L)!!)
    }

    @Test
    fun computeIsNewer_sameNameSameCodeUndecidable() {
        assertNull(computeIsNewer("1.3.0", 30L, "1.3.0", 30L))
    }

    @Test
    fun computeIsNewer_missingNamesFallsBackToCode() {
        assertTrue(computeIsNewer(null, 2L, null, 1L)!!)
        assertFalse(computeIsNewer(null, 1L, null, 2L)!!)
        assertNull(computeIsNewer(null, 1L, null, 1L))
    }

    @Test
    fun computeIsNewer_blankNameTreatedAsMissing() {
        // 空白 versionName 视为缺失，走 versionCode
        assertTrue(computeIsNewer("  ", 5L, null, 1L)!!)
    }

    @Test
    fun computeIsNewer_preReleaseVsRelease() {
        // 1.3.0 正式 > 1.3.0-rc1
        assertTrue(computeIsNewer("1.3.0", 1L, "1.3.0-rc1", 2L)!!)
        assertFalse(computeIsNewer("1.3.0-rc1", 2L, "1.3.0", 1L)!!)
    }
}
