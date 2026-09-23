package com.moejs.zephyr.feature.artifact.presentation.component

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.moejs.zephyr.R
import com.moejs.zephyr.core.ui.SwipeToDeleteRow
import com.moejs.zephyr.feature.artifact.domain.ApkArtifact
import compose.icons.FeatherIcons
import compose.icons.feathericons.Download
import compose.icons.feathericons.Package

/**
 * 产物卡片列表（终端首页顶栏下方、TabBar 之上）：每个新 APK 构建产物一张卡，
 * 点击走安装链（unknown-sources 权限检查 → 引导弹窗 → FileProvider 调起系统安装器），
 * 左滑清除。权限弹窗与安装意图发起都在本组件内完成（拿 Activity context 即可），
 * 状态所有权在 [com.moejs.zephyr.feature.artifact.domain.ArtifactCardManager]（Singleton，
 * 经 TerminalViewModel 薄转发），离开终端页卡片不丢。
 */
@Composable
fun ArtifactCardList(
    cards: List<ApkArtifact>,
    onDismiss: (String) -> Unit,
    onRefreshInstalled: (String) -> Unit,
    isInstallPermissionGranted: () -> Boolean,
    buildInstallIntent: (ApkArtifact) -> Intent?
) {
    if (cards.isEmpty()) return
    val context = LocalContext.current

    // 权限未授、等用户去设置开启后再装的产物；从设置回来（LifecycleResumeEffect）直接续装。
    var pendingPermission by remember { mutableStateOf<ApkArtifact?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        cards.forEach { artifact ->
            SwipeToDeleteRow(
                onDelete = { onDismiss(artifact.id) },
                onClick = {
                    onRefreshInstalled(artifact.id)
                    if (isInstallPermissionGranted()) {
                        launchInstall(context, artifact, buildInstallIntent)
                    } else {
                        pendingPermission = artifact
                    }
                }
            ) {
                ArtifactCard(artifact = artifact)
            }
        }
    }

    pendingPermission?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingPermission = null },
            title = { Text(stringResource(R.string.artifact_card_permission_title)) },
            text = { Text(stringResource(R.string.artifact_card_permission_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingPermission = null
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
        if (pendingNow != null && isInstallPermissionGranted()) {
            pendingPermission = null
            launchInstall(context, pendingNow, buildInstallIntent)
        }
        onPauseOrDispose { }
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
        Toast.makeText(context, R.string.artifact_card_file_gone, Toast.LENGTH_SHORT).show()
        return
    }
    val ok = runCatching { context.startActivity(intent) }.isSuccess
    if (!ok) {
        Toast.makeText(context, R.string.artifact_card_install_failed, Toast.LENGTH_SHORT).show()
    }
}

/** 单张产物卡片：文件名 + 版本对比三态文案 + 大小/时间，Now UI 白底软阴影小卡。 */
@Composable
private fun ArtifactCard(artifact: ApkArtifact) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = FeatherIcons.Package,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artifact.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.size(2.dp))
                Text(
                    text = versionLine(artifact),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = FeatherIcons.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** 版本对比三态副标题：未安装 / 已装旧版可升级 / 同版本覆盖安装。 */
@Composable
private fun versionLine(artifact: ApkArtifact): String {
    val context = LocalContext.current
    val version = artifact.versionName ?: "#${artifact.versionCode}"
    val size = Formatter.formatFileSize(context, artifact.sizeBytes)
    val time = DateUtils.getRelativeTimeSpanString(
        artifact.mtimeMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
    ).toString()
    val state = when {
        // 设备未装同包名（installedInfo 查询为 null 时两字段为 null/0）
        artifact.installedVersionName == null && artifact.installedVersionCode == 0L ->
            stringResource(R.string.artifact_card_not_installed)
        artifact.isNewer == true ->
            stringResource(
                R.string.artifact_card_installed_to_new,
                artifact.installedVersionName ?: version, version
            )
        // isNewer == false / null：按同版本覆盖安装处理
        else ->
            stringResource(
                R.string.artifact_card_same_version,
                artifact.installedVersionName ?: version
            )
    }
    return "$version · $size · $time · $state"
}
