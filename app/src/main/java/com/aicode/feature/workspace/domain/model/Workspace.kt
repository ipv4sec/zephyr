package com.aicode.feature.workspace.domain.model

/** 工作区类型：内部（App 私有 projects 根下）/ 远程。 */
enum class WorkspaceType {
    INTERNAL,
    REMOTE
}

/**
 * 一个工作区 = 终端与容器工具的操作根目录。
 *
 * - [INTERNAL]：App 私有项目根目录（filesDir/projects）下的一个子文件夹，物理上在私有 ext4。
 * - [REMOTE]：远程 SSH 服务器上 remoteWorkspacePath 下的子文件夹。
 *
 * 终端 cwd、凭据注入与文件访问都以 [path] 为根；启动自动选中（默认 default 工作区）。
 */
data class Workspace(
    /** 文件夹名，作为唯一标识。 */
    val name: String,
    /** 绝对路径，可直接用于 java.io.File 与容器挂载。 */
    val path: String,
    /** 工作区类型，默认内部工作区，保持旧构造兼容。 */
    val type: WorkspaceType = WorkspaceType.INTERNAL,
    /** 工作区当前是否可用（远程目录失联时为 false），默认可用。 */
    val available: Boolean = true
)
