package com.moejs.zephyr.feature.terminal.presentation

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moejs.zephyr.R
import com.moejs.zephyr.core.util.FileLogger
import com.moejs.zephyr.core.container.ContainerInitState
import com.moejs.zephyr.core.container.LinuxContainerEngine
import com.moejs.zephyr.feature.artifact.domain.ArtifactMessageManager
import com.moejs.zephyr.feature.terminal.domain.TerminalSessionManager
import com.moejs.zephyr.feature.terminal.domain.QuickCli
import com.moejs.zephyr.feature.terminal.domain.QuickCliLaunchResult
import com.moejs.zephyr.feature.terminal.presentation.component.TerminalKeyModifiers
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.moejs.zephyr.feature.terminal.data.repository.TerminalSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 终端页的薄观察层。
 *
 * 会话的所有权在 [TerminalSessionManager]（Singleton），本 ViewModel 只转发 UI 操作并暴露其状态流，
 * **不持有也不销毁任何会话**——这正是「常驻后台」的关键：离开终端页导致本 VM onCleared 时，
 * 会话仍由管理器持有、继续在后台运行，下次回到终端页直接复用。
 */
@HiltViewModel
class TerminalViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val localManager: TerminalSessionManager,
    private val containerEngine: LinuxContainerEngine,
    private val artifactMessageManager: ArtifactMessageManager
) : ViewModel() {

    private companion object { const val TAG = "TerminalViewModel" }

    /** 容器准备阶段的整体状态：仅用于首个标签创建前的 Loading/Error 提示。 */
    sealed interface PrepareState {
        data object Loading : PrepareState
        data object Ready : PrepareState
        data class Error(val message: String) : PrepareState
    }

    private val _prepareState = MutableStateFlow<PrepareState>(PrepareState.Loading)
    val prepareState: StateFlow<PrepareState> = _prepareState.asStateFlow()

    /** 容器初始化实时进度（解压/部署/装包），Loading 阶段用它展示细粒度文案。 */
    val containerInit: StateFlow<ContainerInitState> = containerEngine.initProgress

    val tabs get() = localManager.tabs
    val activeTabId get() = localManager.activeTabId
    val revision get() = localManager.revision

    // ---- 产物消息（状态所有权在 ArtifactMessageManager，本 VM 只转发顶栏红点；消息列表页有自己的 ArtifactViewModel） ----

    val artifactUnread get() = artifactMessageManager.unread

    /** 额外按键行驱动的虚拟修饰键，供 TerminalView 读取。 */
    val modifiers = TerminalKeyModifiers()

    /** 终端渲染配置（配色/字号/光标/字体）：设置项已随轻量化退役，固定用默认值。 */
    val terminalSettings: TerminalSettings = TerminalSettings()

    init {
        prepare()
    }

    /** 进入终端页：确保至少有一个标签（首次会解压容器）。 */
    fun prepare() {
        viewModelScope.launch {
            _prepareState.value = PrepareState.Loading
            try {
                localManager.ensureInitialTab()
                _prepareState.value = PrepareState.Ready
            } catch (e: Exception) {
                FileLogger.e(TAG, "终端准备失败", e)
                _prepareState.value = PrepareState.Error(e.message ?: context.getString(R.string.terminal_prepare_error_unknown))
            }
        }
    }

    fun newTab() {
        viewModelScope.launch {
            try {
                localManager.createInteractiveTab()
            } catch (e: Exception) {
                FileLogger.e(TAG, "新建标签失败", e)
            }
        }
    }

    fun launchQuickCli(cli: QuickCli) {
        val message = when (localManager.launchQuickCli(cli)) {
            QuickCliLaunchResult.Sent -> return
            QuickCliLaunchResult.Busy -> R.string.terminal_cli_busy
            QuickCliLaunchResult.Failed -> R.string.terminal_cli_launch_failed
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun activate(id: String) = localManager.activate(id)

    fun closeTab(id: String) = localManager.closeTab(id)

    /** 关闭所有终端标签（切换工作区前调用）。 */
    fun closeAllTabs() {
        localManager.tabs.value.map { it.id }.forEach { closeTab(it) }
    }

    // 注意：故意不在 onCleared 里销毁会话——会话归 Singleton 管理器所有，需常驻后台。
}
