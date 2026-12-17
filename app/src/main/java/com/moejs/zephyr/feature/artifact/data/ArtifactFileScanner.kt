package com.moejs.zephyr.feature.artifact.data

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes

data class ArtifactScan(val files: List<File>, val directories: List<File>)

/** 递归扫描配置目录，跳过依赖/缓存目录与目录符号链接，避免循环和越出监听范围。 */
object ArtifactFileScanner {
    private val skip = setOf(".git", "node_modules", ".gradle", ".idea")

    fun scan(root: File, suffixes: List<String>): ArtifactScan {
        if (suffixes.isEmpty()) return ArtifactScan(emptyList(), emptyList())
        val files = mutableListOf<File>()
        val directories = mutableListOf<File>()
        val rootFile = root.canonicalFile
        val rootPath: Path = rootFile.toPath()

        fun walk(dir: File, depth: Int) {
            if (depth > 32 || directories.size >= 20_000 || !dir.isDirectory) return
            directories += dir
            val entries = dir.listFiles() ?: return
            for (file in entries) {
                // 只做一次 lstat 取属性；轮询频繁，避免对每个条目做 canonicalPath 解析。
                val attrs = try {
                    Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
                } catch (_: IOException) {
                    continue
                }
                when {
                    attrs.isDirectory -> if (file.name !in skip) walk(file, depth + 1)
                    attrs.isSymbolicLink -> if (matchesSuffix(file.name, suffixes)) {
                        // 目录符号链接一律跳过；文件符号链接只有真实路径仍在根目录内才纳入。
                        val target = try {
                            Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
                        } catch (_: IOException) {
                            continue
                        }
                        if (!target.isRegularFile) continue
                        val canonical = try {
                            file.canonicalFile.toPath()
                        } catch (_: IOException) {
                            continue
                        }
                        if (canonical.startsWith(rootPath)) files += file
                    }
                    attrs.isRegularFile && matchesSuffix(file.name, suffixes) -> files += file
                }
            }
        }
        walk(rootFile, 0)
        return ArtifactScan(files.sortedBy { it.absolutePath }, directories)
    }

    private fun matchesSuffix(name: String, suffixes: List<String>): Boolean =
        suffixes.any { name.endsWith(it, ignoreCase = true) }
}
