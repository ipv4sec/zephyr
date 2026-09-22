package com.aicode

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.aicode.feature.terminal.presentation.TerminalViewModel
import com.aicode.feature.terminal.presentation.component.TerminalScreen

/** 大屏右栏（工作台）当前承载的内容。 */
internal enum class WorkbenchPaneKind { NONE, TERMINAL }

/**
 * 大屏下与聊天并排的右栏内容。
 *
 * 终端页面本身是「参数 + 回调」的独立组件，这里只是把它的返回动作接成「关闭右栏」；
 * 窄窗下终端仍走 NavHost 全屏路由，两条路径共用同一份 UI 代码。
 *
 * ViewModel 挂在聊天页的 NavBackStackEntry 上，右栏在几种内容间切换不会销毁它们——
 * 终端会话本身归单例 TerminalSessionManager 所有，与这里的作用域无关。
 */
@Composable
internal fun WorkbenchPaneContent(
    kind: WorkbenchPaneKind,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (kind) {
            WorkbenchPaneKind.NONE -> Unit

            WorkbenchPaneKind.TERMINAL -> {
                val terminalViewModel: TerminalViewModel = hiltViewModel()
                TerminalScreen(
                    viewModel = terminalViewModel,
                    onNavigateBack = onClose,
                    embedded = true
                )
            }
        }
    }
}
