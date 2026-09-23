package com.moejs.zephyr.feature.artifact.domain

import com.moejs.zephyr.core.util.compareVersions

/**
 * 一个 APK 构建产物（gradle 标准产物位：各模块 `build/outputs/apk/` 子树下落盘的 .apk）。
 *
 * [id] 是去重与 dismiss 的主键：路径 + mtime + size 组合（见 [artifactKey]），
 * 同一文件被 gradle 重建（mtime/size 变化）即视为新产物重新弹卡。
 */
data class ApkArtifact(
    val id: String,
    val path: String,
    val fileName: String,
    /** 来自 getPackageArchiveInfo；坏/半截 apk 解析失败为 null（不会成为卡片）。 */
    val packageName: String?,
    val versionName: String?,
    val versionCode: Long,
    val sizeBytes: Long,
    val mtimeMs: Long,
    /** 设备上已装的同包名应用版本；null = 未安装。 */
    val installedVersionName: String?,
    val installedVersionCode: Long,
    /** 产物是否比已装版本新；null = 无法判定（按同版本覆盖处理）。 */
    val isNewer: Boolean?
)

/** 去重 key：路径 + mtime + size。重建产物 key 变化，天然触发重新弹卡。 */
fun artifactKey(path: String, mtimeMs: Long, sizeBytes: Long): String = "$path|$mtimeMs|$sizeBytes"

/**
 * 覆盖安装判定（纯函数，供单测）：
 * versionName 双方可用且不等时走 SemVer 比较结果；否则退回 versionCode 数字比较；
 * 两者都无法区分时返回 null（调用方按「同版本覆盖安装」文案处理）。
 */
fun computeIsNewer(newName: String?, newCode: Long, oldName: String?, oldCode: Long): Boolean? {
    if (!newName.isNullOrBlank() && !oldName.isNullOrBlank()) {
        val cmp = compareVersions(newName.trim(), oldName.trim())
        if (cmp != 0) return cmp > 0
    }
    return if (newCode != oldCode) newCode > oldCode else null
}
