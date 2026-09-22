package com.moejs.zephyr.feature.workspace.domain

import javax.inject.Inject
import javax.inject.Singleton

/**
 * 容器内家目录的统一来源，供各工具展开 `~`。
 *
 * 本地容器就绪后查 `$HOME` 缓存（[containerHome]，由
 * [com.moejs.zephyr.core.container.LinuxContainerEngine] 写入）；未知时回退 /root。
 * 避免各工具各自硬编码（如 `/root`）。
 */
@Singleton
class PathHomeResolver @Inject constructor() {

    /** 本地容器内真实 home（容器就绪后查 $HOME 缓存），未就绪为 null。 */
    @Volatile
    var containerHome: String? = null

    /** 当前环境的 home；未知时回退 /root。 */
    fun home(): String = containerHome ?: "/root"

    /** 展开 `~` 或 `~/` 前缀为容器 home 路径；其它路径原样返回。 */
    fun expandHome(path: String): String {
        val h = home()
        return when {
            path == "~" -> h
            path.startsWith("~/") -> h.trimEnd('/') + path.removePrefix("~")
            else -> path
        }
    }
}
