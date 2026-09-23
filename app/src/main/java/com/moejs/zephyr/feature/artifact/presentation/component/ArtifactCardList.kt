package com.moejs.zephyr.feature.artifact.presentation.component

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.moejs.zephyr.R
import com.moejs.zephyr.feature.artifact.domain.ApkArtifact
import compose.icons.FeatherIcons
import compose.icons.feathericons.Package
import compose.icons.feathericons.X

/** 卡片固定宽度：所有卡同宽，长文件名靠省略号截断，堆叠时右缘对齐成一条竖线。 */
private val CARD_WIDTH = 280.dp

/**
 * 悬浮产物卡片堆：叠在终端区右上角，每个新 APK 构建产物一张固定宽度小卡（最新在最上，依次向下堆叠）。
 * 点击卡片走安装链（unknown-sources 权限检查 → 引导弹窗 → FileProvider 调起系统安装器），
 * 右上角 ✕ 角标清除该卡。新卡从右侧滑入，整堆高度变化用 animateContentSize 平滑过渡。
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
    val context = androidx.compose.ui.platform.LocalContext.current

    // 权限未授、等用户去设置开启后再装的产物；从设置回来（LifecycleResumeEffect）直接续装。
    var pendingPermission by remember { mutableStateOf<ApkArtifact?>(null) }

    Column(
        modifier = Modifier
            .widthIn(max = 340.dp)
            .animateContentSize(spring()),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        cards.forEachIndexed { index, artifact ->
            key(artifact.id) {
                EnterAnimated {
                    // 阶梯错位：固定宽度下右缘对齐会互相遮死，下层卡片逐级向左收（最多 3 级）露出左角阶梯
                    val indent = (index.coerceAtMost(3) * 14).dp
                    Box(modifier = Modifier.padding(end = indent)) {
                        FloatingArtifactCard(
                            artifact = artifact,
                            onClick = {
                                onRefreshInstalled(artifact.id)
                                if (isInstallPermissionGranted()) {
                                    launchInstall(context, artifact, buildInstallIntent)
                                } else {
                                    pendingPermission = artifact
                                }
                            },
                            onClose = { onDismiss(artifact.id) }
                        )
                    }
                }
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
        if (pendingNow != null && isInstallPermissionGranted()) {
            pendingPermission = null
            launchInstall(context, pendingNow, buildInstallIntent)
        }
        onPauseOrDispose { }
    }
}

/** 新卡入场动画：从右侧滑入 + 淡入（仅首帧触发；移除出堆由整堆 animateContentSize 平滑收拢）。 */
@Composable
private fun EnterAnimated(content: @Composable () -> Unit) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(200)) + slideInHorizontally(tween(250)) { it / 3 },
        exit = fadeOut()
    ) {
        content()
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

/** 单张悬浮小卡：固定宽度、浅橙底（Now UI primaryContainer）与白色终端区拉开区分，✕ 角标悬挑在右上角。 */
@Composable
private fun FloatingArtifactCard(
    artifact: ApkArtifact,
    onClick: () -> Unit,
    onClose: () -> Unit
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(modifier = Modifier.width(CARD_WIDTH)) {
        Surface(
            modifier = Modifier.clickable(onClick = onClick),
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = contentColor,
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            // 右上角角标要占位，end 留白防文件名被压
            Column(modifier = Modifier.padding(start = 12.dp, top = 9.dp, end = 26.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = FeatherIcons.Package,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = artifact.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = versionLine(artifact),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // 右上角关闭角标：主色圆底白 ✕，半个身位悬挑出卡片角
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 8.dp, y = (-8).dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = FeatherIcons.X,
                contentDescription = stringResource(R.string.common_close),
                tint = Color.White,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

/** 第二行信息：版本 · 大小 · 安装状态（可升级时绿色高亮，其余灰）。 */
@Composable
private fun versionLine(artifact: ApkArtifact): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    val version = artifact.versionName ?: "#${artifact.versionCode}"
    val size = Formatter.formatFileSize(context, artifact.sizeBytes)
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
    return "$version · $size · $state"
}
