package com.moejs.zephyr.feature.artifact.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moejs.zephyr.feature.artifact.data.ArtifactWatchSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import com.moejs.zephyr.feature.artifact.domain.ApkArtifact
import com.moejs.zephyr.feature.artifact.domain.ArtifactMessageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * 产物消息列表页的薄观察层。
 *
 * 状态所有权在 [ArtifactMessageManager]（Singleton），本 ViewModel 只转发 UI 操作并暴露其状态流
 * ——离开消息页导致本 VM onCleared 时，消息列表仍由管理器持有，回到页面照常复用。
 */
@HiltViewModel
class ArtifactViewModel @Inject constructor(
    private val artifactMessageManager: ArtifactMessageManager
) : ViewModel() {

    val messages get() = artifactMessageManager.messages
    val watchSettings = artifactMessageManager.watchSettings.stateIn(
        viewModelScope, SharingStarted.Eagerly, ArtifactWatchSettings()
    )

    suspend fun saveWatchSettings(path: String, suffixes: String): Int? = withContext(Dispatchers.IO) {
        artifactMessageManager.saveWatchSettings(path, suffixes)
    }

    fun markMessagesRead() = artifactMessageManager.markMessagesRead()

    fun dismissMessage(id: String) = artifactMessageManager.dismiss(id)

    fun clearAllMessages() = artifactMessageManager.clearAll()

    fun refreshInstalledState(id: String) = artifactMessageManager.refreshInstalledState(id)

    fun isInstallPermissionGranted() = artifactMessageManager.isInstallPermissionGranted()

    fun buildInstallIntent(artifact: ApkArtifact) = artifactMessageManager.buildInstallIntent(artifact)
}
