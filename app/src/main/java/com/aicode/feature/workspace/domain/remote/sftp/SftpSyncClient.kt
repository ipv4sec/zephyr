package com.aicode.feature.workspace.domain.remote.sftp

import com.aicode.core.container.SshHostKeyVerifier
import com.aicode.feature.workspace.domain.remote.RemoteAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient

/** SFTP 连接探针：建立一次完整的 SSH + SFTP 会话验证连通性与认证，
 *  供「远程连接」页的测试连通性使用。 */
class SftpSyncClient(
    private val hostKeyVerifier: SshHostKeyVerifier
) {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000L
    }

    private var sshClient: SSHClient? = null

    suspend fun connect(host: String, port: Int, username: String, auth: RemoteAuth) = withContext(Dispatchers.IO) {
        sshClient = SSHClient().apply {
            setConnectTimeout(CONNECT_TIMEOUT_MS.toInt())
            addHostKeyVerifier(hostKeyVerifier)
            connect(host, port)

            when (auth) {
                is RemoteAuth.Password -> authPassword(username, auth.password)
                is RemoteAuth.PrivateKey -> {
                    val keyProvider = if (auth.passphrase != null) {
                        loadKeys(auth.privateKeyPath, auth.passphrase)
                    } else {
                        loadKeys(auth.privateKeyPath)
                    }
                    authPublickey(username, keyProvider)
                }
            }
        }
        // SFTP 子系统握手成功才算连通（auth 通过但 SFTP 不可用的服务器会在此暴露）
        sshClient?.newSFTPClient()?.close()
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        sshClient?.disconnect()
        sshClient = null
    }
}
