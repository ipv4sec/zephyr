package com.aicode.feature.workspace.domain.repository

import com.aicode.core.container.SshHostKeyStore
import com.aicode.core.container.SshHostKeyVerifier
import com.aicode.core.container.friendlySshError
import com.aicode.feature.workspace.data.local.dao.RemoteConnectionDao
import com.aicode.feature.workspace.data.local.entity.RemoteConnectionEntity
import com.aicode.feature.workspace.domain.model.RemoteConnection
import com.aicode.feature.workspace.domain.remote.RemoteAuth
import com.aicode.feature.workspace.domain.remote.sftp.SftpSyncClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** 远程 SSH/SFTP 连接仓库：连接的增删改查、连通性测试与主机指纹确认。
 *  连接数据同时供「远程连接」管理页与远程 SSH 执行模式（按 connectionId 解析参数）消费。 */
@Singleton
class RemoteRepository @Inject constructor(
    private val dao: RemoteConnectionDao,
    private val hostKeyStore: SshHostKeyStore,
    private val hostKeyVerifier: SshHostKeyVerifier
) {

    fun getConnections(): Flow<List<RemoteConnection>> = dao.getAllConnections().map { list ->
        list.map { it.toDomainModel() }
    }

    suspend fun addConnection(conn: RemoteConnection, auth: RemoteAuth) {
        val authType = if (auth is RemoteAuth.Password) "PASSWORD" else "PRIVATE_KEY"
        val authData = if (auth is RemoteAuth.Password) auth.password else (auth as RemoteAuth.PrivateKey).privateKeyPath
        val passphrase = if (auth is RemoteAuth.PrivateKey) auth.passphrase else null
        // 编辑（updateConnection 复用本方法）时保留原创建时间，避免刷新排序位置
        val existing = dao.getConnectionById(conn.id)
        val entity = RemoteConnectionEntity(
            id = conn.id,
            name = conn.name,
            host = conn.host,
            port = conn.port,
            username = conn.username,
            authType = authType,
            authData = authData,
            passphrase = passphrase,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        dao.insertConnection(entity)
    }

    suspend fun updateConnection(conn: RemoteConnection, auth: RemoteAuth) {
        // Will overwrite existing connection ID
        addConnection(conn, auth)
    }

    suspend fun deleteConnection(id: String) {
        val entity = dao.getConnectionById(id)
        if (entity != null) {
            dao.deleteConnection(entity)
        }
    }

    /** 保存用户确认过的主机指纹，之后同主机连接直接放行。 */
    fun confirmHostKey(host: String, port: Int, fingerprint: String) {
        hostKeyStore.save(host, port, fingerprint)
    }

    /** 测试连通性：待确认（首次/指纹变化）时抛 [HostKeyConfirmationRequiredException]，供 UI 弹出确认。 */
    suspend fun testConnection(
        host: String,
        port: Int,
        username: String,
        auth: RemoteAuth
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val client = SftpSyncClient(hostKeyVerifier)
            client.connect(host, port, username, auth)
            client.disconnect()
            Result.success(Unit)
        } catch (e: Exception) {
            val pending = hostKeyVerifier.consumePending()
            if (pending != null) {
                throw HostKeyConfirmationRequiredException(
                    pending.host, pending.port, pending.keyType, pending.fingerprint, pending.changed
                )
            }
            Result.failure(Exception(friendlySshError(e), e))
        }
    }

    private fun RemoteConnectionEntity.toDomainModel() = RemoteConnection(
        id = id,
        name = name,
        host = host,
        port = port,
        username = username,
        password = if (authType == "PASSWORD") authData else "",
        authType = if (authType == "PRIVATE_KEY") "key" else "password",
        authData = authData,
        passphrase = passphrase
    )
}

/** 主机密钥待确认（首次连接或指纹变化），由测试连通性抛出供 UI 确认。 */
class HostKeyConfirmationRequiredException(
    val host: String,
    val port: Int,
    val keyType: String,
    val fingerprint: String,
    val changed: Boolean
) : Exception("SSH 主机密钥需要确认: $host:$port")
