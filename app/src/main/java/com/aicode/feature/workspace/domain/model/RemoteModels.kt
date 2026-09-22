package com.aicode.feature.workspace.domain.model

/** 远程 SSH/SFTP 连接（远程执行模式与远程连接管理共用）。 */
data class RemoteConnection(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val password: String = "",
    /** 'password' 或 'key'，与 [RemoteConnectionEntity.authType] 对应。 */
    val authType: String = "password",
    /** 密码（authType=password）或私钥文件路径（authType=key）。 */
    val authData: String = "",
    /** 私钥口令（authType=key 且私钥加密时）。 */
    val passphrase: String? = null
)
