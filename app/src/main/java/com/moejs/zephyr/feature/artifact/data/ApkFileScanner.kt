package com.moejs.zephyr.feature.artifact.data

import java.io.File

/**
 * APK 产物扫描（纯函数，供单测）：在受限遍历规则下扫出工作区内各模块
 * `build/outputs/apk/` 子树下的 .apk（gradle 标准产物位）。
 *
 * 性能关键：不遍历整棵树——
 * 1. 遇名为 `build` 的目录只走 `build/outputs/apk` 子树（该子树只含 flavor/debug/release
 *    变体目录，体量小，直接全递归），不进 intermediate 等构建中间物（几万文件）；
 * 2. `node_modules` / `.git` / `.gradle` / `.idea` 整枝剪掉；
 * 3. 其余目录递归，深度上限 [MAX_DEPTH]（多模块嵌套常见 3-5 层，8 留裕量）。
 */
object ApkFileScanner {

    const val MAX_DEPTH = 8

    private val SKIP_DIRS = setOf(".git", "node_modules", ".gradle", ".idea")
    private const val BUILD_DIR = "build"
    private const val APK_SUFFIX = ".apk"

    /** 扫出 root 下所有命中产物位的 apk 文件（排序稳定，便于测试与卡片顺序）。 */
    fun scanApkFiles(root: File, maxDepth: Int = MAX_DEPTH): List<File> {
        val out = ArrayList<File>()
        walk(root, 0, maxDepth, out)
        return out.sortedBy { it.absolutePath }
    }

    /** 从扫描结果提取应挂 FileObserver 的目录（apk 所在目录去重）。 */
    fun watchTargets(files: List<File>): List<File> =
        files.mapNotNull { it.parentFile }.distinctBy { it.absolutePath }

    private fun walk(dir: File, depth: Int, maxDepth: Int, out: MutableList<File>) {
        if (depth >= maxDepth) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (!child.isDirectory) continue
            when {
                child.name == BUILD_DIR -> collectBuildOutputsApk(child, out)
                child.name in SKIP_DIRS -> Unit // 整枝剪掉
                else -> walk(child, depth + 1, maxDepth, out)
            }
        }
    }

    /** build 目录的特殊分支：只收 `outputs/apk` 子树下的 apk，其余不碰。 */
    private fun collectBuildOutputsApk(buildDir: File, out: MutableList<File>) {
        val apkDir = File(buildDir, "outputs/apk")
        if (!apkDir.isDirectory) return
        collectApkRecursive(apkDir, out)
    }

    private fun collectApkRecursive(dir: File, out: MutableList<File>) {
        dir.listFiles()?.forEach { f ->
            if (f.isDirectory) {
                collectApkRecursive(f, out)
            } else if (f.name.endsWith(APK_SUFFIX, ignoreCase = true)) {
                out.add(f)
            }
        }
    }
}
