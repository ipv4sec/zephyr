package com.moejs.zephyr.feature.terminal.presentation.component

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moejs.zephyr.R
import com.moejs.zephyr.core.theme.Spacing
import com.moejs.zephyr.core.theme.semanticColors
import com.moejs.zephyr.core.ui.rememberImeBottomInset
import com.moejs.zephyr.core.container.ContainerInitState
import com.moejs.zephyr.feature.terminal.data.repository.TerminalSettings
import com.moejs.zephyr.feature.terminal.domain.RunState
import com.moejs.zephyr.feature.terminal.domain.TerminalTab
import com.moejs.zephyr.feature.terminal.domain.font.TerminalFontManager
import com.moejs.zephyr.feature.terminal.presentation.TerminalViewModel
import com.termux.terminal.TerminalColors
import com.termux.terminal.TextStyle
import com.termux.view.TerminalView
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Bell
import compose.icons.feathericons.Plus
import compose.icons.feathericons.Sliders
import compose.icons.feathericons.Tool
import compose.icons.feathericons.X
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    viewModel: TerminalViewModel,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    /** 首页模式：顶栏不渲染返回键（没有可返回的页面）。 */
    showBackButton: Boolean = true,
    /** 跳全局设置页（provider / 容器 / 外观等）。顶栏「滑杆」图标。 */
    onNavigateToSettings: () -> Unit = {},
    /** 跳产物消息列表页。顶栏「铃铛」图标，新构建产物未读时带红点。 */
    onNavigateToMessages: () -> Unit = {}
) {
    val prepareState by viewModel.prepareState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val containerInit by viewModel.containerInit.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val revision by viewModel.revision.collectAsStateWithLifecycle()
    val artifactUnread by viewModel.artifactUnread.collectAsStateWithLifecycle()
    val terminalSettings = viewModel.terminalSettings
    var showQuickTools by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.terminal_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                if (embedded) FeatherIcons.X else FeatherIcons.ArrowLeft,
                                contentDescription = stringResource(
                                    if (embedded) R.string.common_close else R.string.common_back
                                )
                            )
                        }
                    }
                },
                actions = {
                    // 铃铛：跳产物消息列表页；新构建产物未读时红点提醒（进列表自动清除）。
                    IconButton(onClick = onNavigateToMessages) {
                        BadgedBox(
                            badge = {
                                if (artifactUnread) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error)
                                }
                            }
                        ) {
                            Icon(
                                FeatherIcons.Bell,
                                contentDescription = stringResource(R.string.artifact_message_page_title)
                            )
                        }
                    }
                    // 滑杆：跳全局设置页（容器与镜像 / 软件权限 / 关于等）。
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(FeatherIcons.Sliders, contentDescription = stringResource(R.string.settings_title))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(bottom = rememberImeBottomInset())
        ) {
            HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = Spacing.lg))
            when (val state = prepareState) {
                is TerminalViewModel.PrepareState.Loading -> StatusView(
                    loading = true,
                    message = containerInitMessage(context, containerInit)
                )

                is TerminalViewModel.PrepareState.Error -> StatusView(
                    loading = false,
                    message = stringResource(R.string.terminal_start_failed, state.message),
                    actionLabel = stringResource(R.string.terminal_retry),
                    onAction = { viewModel.prepare() }
                )

                is TerminalViewModel.PrepareState.Ready -> {
                    @Suppress("UNUSED_EXPRESSION") revision

                    TabBar(
                        tabs = tabs,
                        activeTabId = activeTabId,
                        onSelect = { viewModel.activate(it) },
                        onClose = { viewModel.closeTab(it) },
                        onNew = { viewModel.newTab() }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = Spacing.lg))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()
                        .padding(horizontal = Spacing.sm, vertical = Spacing.sm)) {
                        val active = tabs.firstOrNull { it.id == activeTabId }
                        if (active == null) {
                            StatusView(
                                loading = false,
                                message = stringResource(R.string.terminal_no_open_tabs),
                                actionLabel = stringResource(R.string.common_new_tab),
                                onAction = { viewModel.newTab() }
                            )
                        } else {
                            key(active.id) {
                                TerminalSurface(
                                    tab = active,
                                    viewModel = viewModel,
                                    settings = terminalSettings
                                )
                            }
                        }
                        if (!embedded && !showBackButton) {
                            FloatingActionButton(
                                onClick = { showQuickTools = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(Spacing.sm),
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Icon(
                                    FeatherIcons.Tool,
                                    contentDescription = stringResource(R.string.terminal_quick_tools),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickTools) {
        QuickToolsSheet(onDismiss = { showQuickTools = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickToolsSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xxl)
        ) {
            Text(
                text = stringResource(R.string.terminal_quick_tools),
                style = MaterialTheme.typography.titleLarge
            )
            HorizontalDivider(
                modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.lg),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                text = stringResource(R.string.terminal_quick_tools_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.lg)
            )
        }
    }
}

/** 可横滑的标签栏：每个标签显示状态点 + 标题 + 关闭；末尾「+」新建。激活标签变化时自动滚动，让当前标签可见。 */
@Composable
private fun TabBar(
    tabs: List<TerminalTab>,
    activeTabId: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNew: () -> Unit
) {
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<String, Rect>() }
    var barWidth by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeTabId, barWidth) {
        val id = activeTabId ?: return@LaunchedEffect
        if (barWidth <= 0) return@LaunchedEffect
        val bounds = snapshotFlow { tabBounds[id] }.filterNotNull().first()
        val left = bounds.left.toInt()
        val right = bounds.right.toInt()
        val visibleStart = scrollState.value
        val visibleEnd = visibleStart + barWidth
        val target = when {
            left < visibleStart -> left
            right > visibleEnd -> right - barWidth
            else -> return@LaunchedEffect
        }
        scrollState.animateScrollTo(target.coerceAtLeast(0))
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { barWidth = it.width }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                TabChip(
                    tab = tab,
                    selected = tab.id == activeTabId,
                    onClick = { onSelect(tab.id) },
                    onClose = { onClose(tab.id) },
                    modifier = Modifier.onGloballyPositioned { tabBounds[tab.id] = it.boundsInParent() }
                )
            }
            IconButton(onClick = onNew, modifier = Modifier.size(48.dp)) {
                Icon(
                    FeatherIcons.Plus,
                    contentDescription = stringResource(R.string.common_new_tab),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TabChip(
    tab: TerminalTab,
    selected: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dot = when {
        tab.runState is RunState.Running -> MaterialTheme.semanticColors.success
        tab.isBackground -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outline
    }
    val bg = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    Column(
        modifier = modifier.width(IntrinsicSize.Max).background(bg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(start = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Box(Modifier.size(7.dp).background(dot))
            Text(
                text = tab.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                modifier = Modifier.widthIn(max = 180.dp)
            )
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(
                    FeatherIcons.X,
                    contentDescription = stringResource(R.string.terminal_close_tab),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(
            thickness = 3.dp,
            color = if (selected) MaterialTheme.colorScheme.outline else Color.Transparent
        )
    }
}

/** Termux TerminalView 的 Compose 包装：渲染与输入全部由该开源组件负责。 */
@Composable
private fun TerminalSurface(
    tab: TerminalTab,
    viewModel: TerminalViewModel,
    settings: TerminalSettings
) {
    val preset = settings.theme
    val bgColor = Color(preset.background)

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        factory = { ctx ->
            val view = TerminalView(ctx, null)
            view.setBackgroundColor(preset.background)
            val density = ctx.resources.displayMetrics.density
            view.setTextSize((settings.fontSizeSp * density).toInt())
            view.setTypeface(TerminalFontManager.loadTypeface(ctx, settings.fontPath) ?: Typeface.MONOSPACE)
            view.tag = (settings.fontSizeSp * density).toInt() to settings.fontPath
            view.setTerminalViewClient(
                AppTerminalViewClient(
                    context = ctx,
                    viewProvider = { view },
                    modifiers = viewModel.modifiers
                )
            )
            view.isFocusable = true
            view.isFocusableInTouchMode = true
            tab.view = view
            view.attachSession(tab.session)

            // 同步更新全局默认色彩表与当前会话色彩
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND] = preset.background
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND] = preset.foreground
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR] = preset.cursor
            for (i in 0 until minOf(16, preset.ansiColors.size)) {
                TerminalColors.COLOR_SCHEME.mDefaultColors[i] = preset.ansiColors[i]
            }

            tab.session.emulator?.mColors?.let { colors ->
                colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = preset.background
                colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = preset.foreground
                colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = preset.cursor
                for (i in 0 until minOf(16, preset.ansiColors.size)) {
                    colors.mCurrentColors[i] = preset.ansiColors[i]
                }
            }

            // 同步更新光标样式
            (tab.client as? AppTerminalSessionClient)?.cursorStyle = settings.cursorStyle
            tab.session.emulator?.setCursorStyle()

            view.onScreenUpdated()
            view.invalidate()
            view.requestFocus()
            view
        },
        update = { view ->
            view.setBackgroundColor(preset.background)
            val density = view.context.resources.displayMetrics.density
            val targetTextSize = (settings.fontSizeSp * density).toInt()
            val targetFontKey = targetTextSize to settings.fontPath
            if (view.tag != targetFontKey) {
                view.setTextSize(targetTextSize)
                view.setTypeface(TerminalFontManager.loadTypeface(view.context, settings.fontPath) ?: Typeface.MONOSPACE)
                view.tag = targetFontKey
            }

            // 同步更新全局默认色彩表与当前会话色彩
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND] = preset.background
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND] = preset.foreground
            TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR] = preset.cursor
            for (i in 0 until minOf(16, preset.ansiColors.size)) {
                TerminalColors.COLOR_SCHEME.mDefaultColors[i] = preset.ansiColors[i]
            }

            tab.session.emulator?.mColors?.let { colors ->
                colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = preset.background
                colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = preset.foreground
                colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = preset.cursor
                for (i in 0 until minOf(16, preset.ansiColors.size)) {
                    colors.mCurrentColors[i] = preset.ansiColors[i]
                }
            }
            // 同步更新光标样式
            (tab.client as? AppTerminalSessionClient)?.cursorStyle = settings.cursorStyle
            tab.session.emulator?.setCursorStyle()

            view.onScreenUpdated()
            view.invalidate()
        },
        onRelease = { view ->
            if (tab.view === view) tab.view = null
        }
    )
}

@Composable
private fun StatusView(
    loading: Boolean,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(Spacing.md))
        }
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.lg))
            Button(onClick = onAction, shape = MaterialTheme.shapes.small) { Text(actionLabel) }
        }
    }
}

/** 把容器初始化进度状态映射为 Loading 阶段展示给用户的文案。 */
private fun containerInitMessage(context: Context, state: ContainerInitState): String = when (state) {
    is ContainerInitState.CleaningOldRootfs ->
        context.getString(R.string.terminal_cleaning_old_container, state.processed)
    is ContainerInitState.ExtractingRootfs ->
        context.getString(R.string.terminal_extracting_env, state.processed)
    is ContainerInitState.InstallingPackages ->
        context.getString(R.string.terminal_installing_packages, state.line ?: "")
    is ContainerInitState.Failed ->
        context.getString(R.string.terminal_preparing_env_failed, state.reason)
    ContainerInitState.Idle, ContainerInitState.Ready ->
        context.getString(R.string.terminal_preparing_env_first_run)
}
