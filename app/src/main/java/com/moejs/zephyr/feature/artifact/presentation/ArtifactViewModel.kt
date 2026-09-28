package com.moejs.zephyr.feature.artifact.presentation

import androidx.lifecycle.ViewModel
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

    fun markMessagesRead() = artifactMessageManager.markMessagesRead()

    fun dismissMessage(id: String) = artifactMessageManager.dismiss(id)

    fun clearAllMessages() = artifactMessageManager.clearAll()

    fun refreshInstalledState(id: String) = artifactMessageManager.refreshInstalledState(id)

    fun isInstallPermissionGranted() = artifactMessageManager.isInstallPermissionGranted()

    fun buildInstallIntent(artifact: ApkArtifact) = artifactMessageManager.buildInstallIntent(artifact)
}
