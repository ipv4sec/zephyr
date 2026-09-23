package com.moejs.zephyr.feature.artifact.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApkFileScannerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun scanner() = ApkFileScanner

    /** 造出假 apk 文件（内容无关，只看存在性与后缀）。 */
    private fun fakeApk(parent: java.io.File, name: String = "app-debug.apk"): java.io.File =
        java.io.File(parent, name).apply { parent.mkdirs(); writeText("fake apk") }

    @Test
    fun scan_findsStandardGradleOutput() {
        val apk = fakeApk(java.io.File(tmp.root, "myproj/app/build/outputs/apk/debug"))
        val result = scanner().scanApkFiles(tmp.root)
        assertEquals(listOf(apk), result)
    }

    @Test
    fun scan_findsMultiFlavorVariants() {
        val debug = fakeApk(java.io.File(tmp.root, "app/build/outputs/apk/debug"), "app-debug.apk")
        val release = fakeApk(java.io.File(tmp.root, "app/build/outputs/apk/release"), "app-release.apk")
        val universal = fakeApk(java.io.File(tmp.root, "app/build/outputs/apk/universal/release"), "app-universal.apk")
        val result = scanner().scanApkFiles(tmp.root)
        assertEquals(3, result.size)
        assertTrue(debug in result && release in result && universal in result)
    }

    @Test
    fun scan_findsNestedMultiModuleBuild() {
        // 多模块嵌套：proj/libs/core/build/outputs/apk/...
        val apk = fakeApk(java.io.File(tmp.root, "proj/libs/core/build/outputs/apk/release"))
        val result = scanner().scanApkFiles(tmp.root)
        assertEquals(listOf(apk), result)
    }

    @Test
    fun scan_skipsNodeModulesTree() {
        fakeApk(java.io.File(tmp.root, "web/node_modules/pkg/build/outputs/apk"))
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_skipsGitAndGradleDirs() {
        fakeApk(java.io.File(tmp.root, ".git/build/outputs/apk"))
        fakeApk(java.io.File(tmp.root, ".gradle/build/outputs/apk"))
        fakeApk(java.io.File(tmp.root, "proj/.idea/build/outputs/apk"))
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_doesNotDescendIntoBuildIntermediate() {
        // build 目录下非 outputs/apk 的分支（intermediate 等几万文件的构建中间物）不进
        fakeApk(java.io.File(tmp.root, "app/build/intermediates/apk/debug"))
        fakeApk(java.io.File(tmp.root, "app/build/outputs/bundle/release"), "app-release.aab")
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_ignoresApkOutsideOutputsPath() {
        // 工作区里随手放的 apk（非标准产物位）不触发卡片
        fakeApk(java.io.File(tmp.root, "downloads"))
        fakeApk(tmp.root, "loose.apk")
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_respectsDepthLimit() {
        // 9 层深（超 MAX_DEPTH=8）：a/b/c/d/e/f/g/h/i/build/... 不会被走到
        fakeApk(java.io.File(tmp.root, "a/b/c/d/e/f/g/h/i/build/outputs/apk"))
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_apkSuffixCaseInsensitive() {
        val apk = fakeApk(java.io.File(tmp.root, "app/build/outputs/apk/debug"), "APP.APK")
        assertEquals(listOf(apk), scanner().scanApkFiles(tmp.root))
    }

    @Test
    fun scan_emptyRootReturnsEmpty() {
        assertTrue(scanner().scanApkFiles(tmp.root).isEmpty())
    }

    @Test
    fun scan_missingRootReturnsEmpty() {
        val missing = java.io.File(tmp.root, "no-such-dir")
        assertTrue(scanner().scanApkFiles(missing).isEmpty())
    }

    @Test
    fun watchTargets_dedupesParentDirs() {
        val dirA = java.io.File(tmp.root, "app/build/outputs/apk/debug")
        val a1 = fakeApk(dirA, "a1.apk")
        val a2 = fakeApk(dirA, "a2.apk")
        val b = fakeApk(java.io.File(tmp.root, "app/build/outputs/apk/release"), "b.apk")
        val targets = scanner().watchTargets(listOf(a1, a2, b))
        assertEquals(listOf(dirA, b.parentFile), targets)
    }
}
