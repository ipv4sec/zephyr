package com.moejs.zephyr.feature.workspace.domain.model

/**
 * 一个工作区 = 终端与容器工具的操作根目录（App 私有项目根目录下的一个子文件夹，
 * 物理上在私有 ext4）。终端 cwd 与文件访问都以 [path] 为根；启动自动选中（默认 default 工作区）。
 */
data class Workspace(
    /** 文件夹名，作为唯一标识。 */
    val name: String,
    /** 绝对路径，可直接用于 java.io.File 与容器挂载。 */
    val path: String,
    /** 工作区当前是否可用（目录被移动/删除时为 false），默认可用。 */
    val available: Boolean = true
)
