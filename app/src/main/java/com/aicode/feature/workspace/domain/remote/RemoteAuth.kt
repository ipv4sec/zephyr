package com.aicode.feature.workspace.domain.remote

/** 远程 SSH/SFTP 认证方式：密码或私钥（可带口令）。 */
sealed class RemoteAuth {
    data class Password(val password: String): RemoteAuth()
    data class PrivateKey(val privateKeyPath: String, val passphrase: String? = null): RemoteAuth()
}
