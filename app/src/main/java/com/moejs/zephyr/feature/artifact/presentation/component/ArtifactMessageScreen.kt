package com.moejs.zephyr.feature.artifact.presentation.component

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moejs.zephyr.R
import com.moejs.zephyr.core.theme.Spacing
import com.moejs.zephyr.core.theme.semanticColors
import com.moejs.zephyr.core.ui.SwipeToDeleteRow
import com.moejs.zephyr.core.ui.AppTextField
import com.moejs.zephyr.feature.artifact.data.ArtifactWatchSettings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import com.moejs.zephyr.feature.artifact.domain.ApkArtifact
import com.moejs.zephyr.feature.artifact.presentation.ArtifactViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Package
import compose.icons.feathericons.Settings

/**
 * 产物消息列表页：终端顶栏铃铛进入，一项一个 APK 构建产物。
 * 点击消息走安装链（unknown-sources 权限检查 → 引导弹窗 → FileProvider 调起系统安装器），
 * 左滑删除单条、顶栏「清空」全清。进入页面即清铃铛红点；页面存活期间新入列的消息也自动置已读。
 * 状态所有权在 [com.moejs.zephyr.feature.artifact.domain.ArtifactMessageManager]（Singleton，
 * 经 [ArtifactViewModel] 薄转发），离开页面消息不丢。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtifactMessageScreen(
    viewModel: ArtifactViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val watchSettings by viewModel.watchSettings.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }

    // 进页面清红点；列表再更新（页面存活期间新产物入列）也自动置已读——消息就在眼前，无需红点再提醒
    LaunchedEffect(messages) {
        viewModel.markMessagesRead()
    }

    // 权限未授、等用户去设置开启后再装的产物；从设置回来（LifecycleResumeEffect）直接续装。
    var pendingPermission by remember { mutableStateOf<ApkArtifact?>(null) }

    Scaffold(
        containerColor = MaterialTheme.semanticColors.pageBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.artifact_message_page_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.semanticColors.pageBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            FeatherIcons.ArrowLeft,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(FeatherIcons.Settings, contentDescription = stringResource(R.string.artifact_watch_settings))
                    }
                    if (messages.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearAllMessages() }) {
                            Text(stringResource(R.string.artifact_message_clear_all))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (messages.isEmpty()) {
                ArtifactMessageEmptyView()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    items(messages, key = { it.id }) { artifact ->
                        SwipeToDeleteRow(
                            onDelete = { viewModel.dismissMessage(artifact.id) },
                            onClick = {
                                viewModel.refreshInstalledState(artifact.id)
                                if (!artifact.fileName.endsWith(".apk", ignoreCase = true) || viewModel.isInstallPermissionGranted()) {
                                    launchInstall(context, artifact) { viewModel.buildInstallIntent(it) }
                                } else {
                                    pendingPermission = artifact
                                }
                            }
                        ) {
                            ArtifactMessageItem(artifact)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showSettings) {
        ArtifactWatchSettingsDialog(
            settings = watchSettings,
            onSave = viewModel::saveWatchSettings,
            onDismiss = { showSettings = false }
        )
    }

    pendingPermission?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingPermission = null },
            title = { Text(stringResource(R.string.artifact_message_permission_title)) },
            text = { Text(stringResource(R.string.artifact_message_permission_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    // 不清 pendingPermission：从设置回来授权后 LifecycleResumeEffect 自动续装
                    context.startActivity(
                        Intent(
                            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }) {
                    Text(stringResource(R.string.common_go_to_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermission = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // 用户从系统设置授完权回到应用：若正挂着待安装产物，免再点一次直接续装。
    LifecycleResumeEffect(pendingPermission) {
        val pendingNow = pendingPermission
        if (pendingNow != null && viewModel.isInstallPermissionGranted()) {
            pendingPermission = null
            launchInstall(context, pendingNow) { viewModel.buildInstallIntent(it) }
        }
        onPauseOrDispose { }
    }
}

/** 空态：居中图标 + 主副文案（进程重启消息不持久化，启动后列表从此开始）。 */
@Composable
private fun ArtifactMessageEmptyView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = FeatherIcons.Package,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.size(Spacing.md))
        Text(
            text = stringResource(R.string.artifact_message_empty),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.size(Spacing.xs))
        Text(
            text = stringResource(R.string.artifact_message_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 单条产物消息：包图标 + 文件名 +「版本 · 大小 · 安装状态」+ 落盘时间（内容自带内边距，背景由 SwipeToDeleteRow 提供）。 */
@Composable
private fun ArtifactMessageItem(artifact: ApkArtifact) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = FeatherIcons.Package,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artifact.fileName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = versionLine(artifact),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Text(
            text = remember(artifact.mtimeMs) {
                SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(artifact.mtimeMs))
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 调起系统安装器：Intent 构建失败（文件已删）/ 无安装器（极端 ROM）时 Toast 提示。 */
private fun launchInstall(
    context: android.content.Context,
    artifact: ApkArtifact,
    buildInstallIntent: (ApkArtifact) -> Intent?
) {
    val intent = buildInstallIntent(artifact)
    if (intent == null) {
        Toast.makeText(context, R.string.artifact_message_file_gone, Toast.LENGTH_SHORT).show()
        return
    }
    val ok = runCatching { context.startActivity(intent) }.isSuccess
    if (!ok) {
        Toast.makeText(context, if (artifact.fileName.endsWith(".apk", true)) R.string.artifact_message_install_failed else R.string.artifact_message_open_failed, Toast.LENGTH_SHORT).show()
    }
}

/** 第二行信息：版本 · 大小 · 安装状态（可升级时绿色高亮，其余灰）。 */
@Composable
private fun versionLine(artifact: ApkArtifact): String {
    val context = LocalContext.current
    val size = Formatter.formatFileSize(context, artifact.sizeBytes)
    if (!artifact.fileName.endsWith(".apk", ignoreCase = true)) return size
    val version = artifact.versionName ?: "#${artifact.versionCode}"
    val state = when {
        // 设备未装同包名（installedInfo 查询为 null 时两字段为 null/0）
        artifact.installedVersionName == null && artifact.installedVersionCode == 0L ->
            stringResource(R.string.artifact_message_not_installed)
        artifact.isNewer == true ->
            stringResource(
                R.string.artifact_message_installed_to_new,
                artifact.installedVersionName ?: version, version
            )
        // isNewer == false / null：按同版本覆盖安装处理
        else ->
            stringResource(
                R.string.artifact_message_same_version,
                artifact.installedVersionName ?: version
            )
    }
    return "$version · $size · $state"
}

@Composable
private fun ArtifactWatchSettingsDialog(
    settings: ArtifactWatchSettings,
    onSave: suspend (String, String) -> Int?,
    onDismiss: () -> Unit
) {
    var path by remember { mutableStateOf(settings.path) }
    var suffixes by remember { mutableStateOf(settings.suffixes.joinToString(", ")) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.artifact_watch_settings)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(stringResource(R.string.artifact_watch_hint), style = MaterialTheme.typography.bodySmall)
                AppTextField(
                    value = path, onValueChange = { path = it; error = null },
                    label = stringResource(R.string.artifact_watch_path), enabled = !saving
                )
                AppTextField(
                    value = suffixes, onValueChange = { suffixes = it; error = null },
                    label = stringResource(R.string.artifact_watch_suffixes),
                    placeholder = ".apk, .aab, .zip", enabled = !saving
                )
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    try {
                        error = onSave(path, suffixes)
                        if (error == null) onDismiss()
                    } finally {
                        saving = false
                    }
                }
            }) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
