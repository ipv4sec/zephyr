package com.moejs.zephyr

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moejs.zephyr.core.theme.AIEditorTheme
import com.moejs.zephyr.core.ui.PAGE_MOTION_MS
import com.moejs.zephyr.core.ui.pageEnter
import com.moejs.zephyr.core.ui.pageExit
import com.moejs.zephyr.feature.credentials.presentation.component.CredentialScreen
import com.moejs.zephyr.feature.settings.data.repository.KeepaliveSettingsRepository
import com.moejs.zephyr.feature.settings.data.repository.ScreenOnSettingsRepository
import com.moejs.zephyr.feature.settings.presentation.SettingsViewModel
import com.moejs.zephyr.feature.settings.presentation.UpdateCheckUiState
import com.moejs.zephyr.feature.settings.presentation.component.githubReleaseUrl
import com.moejs.zephyr.feature.settings.presentation.component.SettingsScreen
import com.moejs.zephyr.feature.settings.presentation.component.UpdateCheckDialog
import com.moejs.zephyr.feature.settings.presentation.component.openUrl
import com.moejs.zephyr.feature.terminal.domain.TerminalKeepaliveService
import com.moejs.zephyr.feature.terminal.presentation.TerminalViewModel
import com.moejs.zephyr.feature.terminal.presentation.component.TerminalScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.moejs.zephyr.R

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** 用于冷启动时在前台恢复常驻保活通知（App.onCreate 的启动可能被后台 FGS 限制挡掉）。 */
    @Inject
    lateinit var keepaliveSettings: KeepaliveSettingsRepository

    /** 屏幕常亮开关：只在 App 前台约束屏幕，切后台由系统自动失效。 */
    @Inject
    lateinit var screenOnSettings: ScreenOnSettingsRepository

    /** 终端跑 git 等命令缺凭据时的统一弹窗桥：在 ZephyrApp 启动后监听 helper 的文件 IPC 请求。 */
    @Inject
    lateinit var credentialRequestBridge: com.moejs.zephyr.feature.credentials.data.CredentialRequestBridge

    /** 产物消息管理器：前台判定供「前台 Toast、后台通知」；onStart 清掉已发的产物通知。 */
    @Inject
    lateinit var artifactMessageManager: com.moejs.zephyr.feature.artifact.domain.ArtifactMessageManager

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        // 从冷启动闪屏主题恢复为应用主主题
        setTheme(R.style.Theme_Zephyr)
        // 绘制到系统状态栏/导航栏之下，让应用背景与系统栏融为一体（消除割裂的色块）。
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // 屏幕常亮：窗口标志只在 Activity 可见时约束屏幕，退到后台系统自动放开，无需手动释放。
        lifecycleScope.launch {
            screenOnSettings.enabledFlow.collect { enabled ->
                if (enabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
        // API 30+：全局切到 ADJUST_NOTHING，由 rememberImeBottomInset() 接管键盘内边距。
        // 必须在 Activity 级别统一设置，不能在每个 composable 里各自 save/restore——
        // NavHost 过渡动画期间新旧页面共存，旧页面 dispose 恢复 softInputMode 会触发窗口重布局导致白屏。
        if (Build.VERSION.SDK_INT >= 30) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        setContent {
            // Now UI Kit 风格纯浅色主题：不跟随系统深色模式。
            val view = LocalView.current
            androidx.compose.runtime.SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }

            AIEditorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavigation()
                        // 全局凭据弹窗：覆盖所有页面，命令行 git 缺凭据在任意页面都能弹。
                        com.moejs.zephyr.feature.credentials.presentation.component.GlobalCredentialDialogHost(
                            bridge = credentialRequestBridge
                        )
                    }
                }
            }
        }

        // 此时处于前台，启动前台服务一定被允许：若用户曾开启常驻保活，补上通知。
        lifecycleScope.launch {
            if (keepaliveSettings.isEnabled()) {
                TerminalKeepaliveService.enablePersistent(this@MainActivity)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 回前台：消息列表红点自己可见，产物通知可撤；同时标记前台态（前台 Toast、后台通知）。
        artifactMessageManager.setForeground(true)
    }

    override fun onStop() {
        super.onStop()
        artifactMessageManager.setForeground(false)
    }

}

/**
 * 根导航容器：终端为首页（Sivir 轻壳形态——AI agent 引擎在容器内跑 CLI，
 * app 只提供终端 + 设置）。全局设置与凭据为二级页面。
 *
 * 页面过渡统一走 [pageEnter] / [pageExit]。
 *
 * **注意**：终端页承载的是原生 TerminalView，历史上启用过渡曾导致页面共存期的窗口重布局白屏，
 * 该路径已由 onCreate 统一设置 softInputMode 与 `rememberImeBottomInset` 的空 onDispose 兜住；
 * 若白屏复现，先把终端路由的过渡降级为 None 排除嫌疑。
 *
 * ViewModel 提升到这一层创建，设置页与更新检查弹窗共享同一实例，
 * 避免进设置页时重建 NavBackStackEntry 级实例、重复跑 init 与多路 flow 订阅。
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // 记录当前路由到全局，崩溃报告用它定位崩溃页面。
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    LaunchedEffect(currentRoute) {
        ZephyrApp.currentRoute = currentRoute
    }

    // Activity 级 ViewModel：设置页与更新检查弹窗共用。
    val settingsViewModel: SettingsViewModel = hiltViewModel()

    // 自动检查更新：进入主页时异步检测（开关开启且每天最多一次，失败静默）
    LaunchedEffect(Unit) {
        settingsViewModel.checkUpdate(manual = false)
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    NavHost(
        navController = navController,
        startDestination = "terminal",
        enterTransition = { pageEnter(forward = true) },
        exitTransition = { pageExit(forward = true) },
        popEnterTransition = { pageEnter(forward = false) },
        popExitTransition = { pageExit(forward = false) }
    ) {
        composable("terminal") {
            val terminalViewModel: TerminalViewModel = hiltViewModel()
            TerminalScreen(
                viewModel = terminalViewModel,
                onNavigateBack = {}, // 首页无返回目标，系统返回键走默认行为（退出应用）
                showBackButton = false,
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToMessages = { navController.navigate("artifact_messages") }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("credentials") {
            val credentialViewModel: com.moejs.zephyr.feature.credentials.presentation.CredentialViewModel = hiltViewModel()
            CredentialScreen(
                viewModel = credentialViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("artifact_messages") {
            val artifactViewModel: com.moejs.zephyr.feature.artifact.presentation.ArtifactViewModel = hiltViewModel()
            com.moejs.zephyr.feature.artifact.presentation.component.ArtifactMessageScreen(
                viewModel = artifactViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }

    // 检查更新弹窗（全局宿主：自动检测与关于页手动检查共用，覆盖所有页面）
    val updateCheckState by settingsViewModel.updateCheckState.collectAsStateWithLifecycle()
    if (updateCheckState != UpdateCheckUiState.Idle) {
        val version = remember {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
            }.getOrDefault("unknown")
        }
        UpdateCheckDialog(
            state = updateCheckState,
            currentVersion = version,
            onDismiss = { settingsViewModel.dismissUpdateCheck() },
            onOpenRelease = { tag ->
                openUrl(context, githubReleaseUrl(tag))
                settingsViewModel.dismissUpdateCheck()
            }
        )
    }
}
