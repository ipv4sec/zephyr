package com.moejs.zephyr.feature.artifact.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** APK 产物的包信息（getPackageArchiveInfo 解析结果）。 */
data class ApkMeta(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long
)

/**
 * PackageManager 薄包装：解析产物 apk 的包信息 + 查设备已装同包名应用版本。
 * 全仓库此前无 getPackageArchiveInfo 用例，本类即产物卡片的数据源。
 */
@Singleton
class ApkMetadataReader @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /**
     * 解析 apk 文件清单。文件半截（gradle 还在写）/坏包返回 null——调用方据此
     * 延后重试（不进 seen 去重集，等下一轮扫描）。
     */
    fun readArchiveInfo(file: File): ApkMeta? {
        val info = runCatching {
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }.getOrNull() ?: return null
        val pkg = info?.packageName ?: return null
        if (info.applicationInfo == null) return null
        return ApkMeta(pkg, info.versionName, longVersionCode(info))
    }

    /** 设备上已装同包名应用的 versionName + versionCode（versionName 理论可空）；未安装返回 null。 */
    fun installedInfo(packageName: String): Pair<String?, Long>? = try {
        val info = context.packageManager.getPackageInfo(packageName, 0)
        info.versionName to longVersionCode(info)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** API 28 起用 longVersionCode（支持超 Int 范围），低版本回退 Int 字段。 */
    private fun longVersionCode(info: android.content.pm.PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
}
