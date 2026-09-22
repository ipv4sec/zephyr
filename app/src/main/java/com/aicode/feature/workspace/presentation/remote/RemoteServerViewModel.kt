package com.aicode.feature.workspace.presentation.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicode.feature.workspace.domain.model.RemoteConnection
import com.aicode.feature.workspace.domain.remote.RemoteAuth
import com.aicode.core.container.RemoteSshConnection
import com.aicode.core.container.SshLoginKey
import com.aicode.core.container.SshLoginKeyStore
import com.aicode.core.container.sshLoginKeyFingerprint
import com.aicode.feature.workspace.domain.repository.RemoteRepository
import com.aicode.feature.workspace.domain.repository.HostKeyConfirmationRequiredException
import dagger.hilt.android.lifecycle.HiltViewModel
import com.aicode.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class RemoteServerViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: RemoteRepository,
    private val remoteSshConnection: RemoteSshConnection,
    private val loginKeyStore: SshLoginKeyStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RemoteServerUiState(
            hostKeys = remoteSshConnection.savedHostKeys(),
            loginKeys = loginKeyStore.entries()
        )
    )
    val uiState: StateFlow<RemoteServerUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            repository.getConnections()
                .catch { e -> _uiState.value = _uiState.value.copy(error = e.message) }
                .collect { connections ->
                    _uiState.value = _uiState.value.copy(connections = connections)
                }
        }
    }

    fun deleteConnection(id: String) {
        viewModelScope.launch {
            repository.deleteConnection(id)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun removeHostKey(host: String, port: Int) {
        remoteSshConnection.removeHostKey(host, port)
        _uiState.value = _uiState.value.copy(hostKeys = remoteSshConnection.savedHostKeys())
    }

    /** 添加登录密钥：读取所选私钥文件复制到应用私有目录，解析公钥指纹后入库。 */
    fun addLoginKey(uri: Uri) {
        viewModelScope.launch {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: return@launch
            if (bytes.isEmpty()) return@launch
            val displayName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) c.getString(idx) else null
                    } else null
                }
            }.getOrNull() ?: "ssh_key"
            val dir = File(context.filesDir, "ssh_keys").apply { mkdirs() }
            var target = File(dir, displayName)
            var n = 1
            while (target.exists()) {
                val dot = displayName.lastIndexOf('.')
                val base = if (dot > 0) displayName.substring(0, dot) else displayName
                val ext = if (dot > 0) displayName.substring(dot) else ""
                target = File(dir, "${base}_$n$ext")
                n++
            }
            runCatching { target.writeBytes(bytes) }.getOrElse { return@launch }
            val fingerprint = withContext(Dispatchers.IO) { sshLoginKeyFingerprint(target.absolutePath) }
            loginKeyStore.add(
                SshLoginKey(
                    id = UUID.randomUUID().toString(),
                    name = target.name,
                    path = target.absolutePath,
                    fingerprint = fingerprint
                )
            )
            _uiState.value = _uiState.value.copy(loginKeys = loginKeyStore.entries())
        }
    }

    fun removeLoginKey(id: String) {
        loginKeyStore.remove(id)
        _uiState.value = _uiState.value.copy(loginKeys = loginKeyStore.entries())
    }

    fun addConnection(
        name: String,
        host: String,
        port: String,
        username: String,
        auth: RemoteAuth
    ) {
        viewModelScope.launch {
            val conn = RemoteConnection(
                id = UUID.randomUUID().toString(),
                name = name,
                host = host,
                port = port.toIntOrNull() ?: 22,
                username = username
            )
            repository.addConnection(conn, auth)
        }
    }

    fun updateConnection(
        id: String,
        name: String,
        host: String,
        port: String,
        username: String,
        auth: RemoteAuth
    ) {
        viewModelScope.launch {
            val conn = RemoteConnection(
                id = id,
                name = name,
                host = host,
                port = port.toIntOrNull() ?: 22,
                username = username
            )
            repository.updateConnection(conn, auth)
        }
    }

    fun testConnection(
        host: String,
        port: String,
        username: String,
        auth: RemoteAuth,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val p = port.toIntOrNull() ?: 22
            try {
                val result = repository.testConnection(host, p, username, auth)
                if (result.isSuccess) {
                    onResult(true, context.getString(R.string.remote_connect_success))
                } else {
                    onResult(false, context.getString(R.string.remote_connect_failed, result.exceptionOrNull()?.message))
                }
            } catch (e: HostKeyConfirmationRequiredException) {
                // 首次连接/指纹变化：进入确认状态，由连接配置弹窗展示指纹确认区
                _uiState.value = _uiState.value.copy(
                    pendingHostKey = PendingHostKeyConfirmation(
                        host = e.host, port = e.port, keyType = e.keyType,
                        fingerprint = e.fingerprint, changed = e.changed
                    )
                )
            }
        }
    }

    /** 确认主机密钥：保存指纹并清除确认状态；调用方随后重测即可直接连通。 */
    fun confirmHostKey() {
        val pending = _uiState.value.pendingHostKey ?: return
        repository.confirmHostKey(pending.host, pending.port, pending.fingerprint)
        _uiState.value = _uiState.value.copy(
            pendingHostKey = null,
            hostKeys = remoteSshConnection.savedHostKeys()
        )
    }

    /** 拒绝主机密钥：清除确认状态，不保存指纹。 */
    fun rejectHostKey() {
        _uiState.value = _uiState.value.copy(pendingHostKey = null)
    }
}

data class RemoteServerUiState(
    val connections: List<RemoteConnection> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hostKeys: Map<String, String> = emptyMap(),
    val loginKeys: List<SshLoginKey> = emptyList(),
    val pendingHostKey: PendingHostKeyConfirmation? = null
)

/** 待确认的主机密钥（首次连接或指纹变化），由连接配置弹窗展示。 */
data class PendingHostKeyConfirmation(
    val host: String,
    val port: Int,
    val keyType: String,
    val fingerprint: String,
    val changed: Boolean
)
