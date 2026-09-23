package com.moejs.zephyr.feature.artifact.domain

import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.moejs.zephyr.MainActivity
import com.moejs.zephyr.R
import com.moejs.zephyr.core.util.FileLogger
import com.moejs.zephyr.feature.artifact.data.ApkFileScanner
import com.moejs.zephyr.feature.artifact.data.ApkMetadataReader
import com.moejs.zephyr.feature.terminal.domain.TerminalSessionManager
import com.moejs.zephyr.feature.workspace.data.repository.WorkspaceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 产物卡片管理器：监听工作区内 APK 构建产物落盘（gradle 标准产物位：各模块 `build/outputs/apk/` 子树），
 * 新产物出现时置入 [cards] 供终端首页卡片 UI 渲染；应用后台时另行发系统通知。
 *
 * 三触发源（与 [com.moejs.zephyr.feature.credentials.data.CredentialRequestBridge] 同款三件套）：
 * 1. [TerminalSessionManager.tabFinishedEvents]——后台构建命令结束，延迟 3s 等 gradle 收尾 flush 后扫描；
 * 2. [FileObserver]——对已发现的 apk 目录即时监听（FileObserver 跨 PRoot -b 对 filesDir 基本可靠）；
 * 3. 15s 低频兜底轮询——个别机型 inotify 在绑定目录失效时兜底，也负责发现新出现的 apk 目录并补挂 observer。
 *
 * 去重：[seen] 按 `path|mtime|size` key（[artifactKey]）——同文件不重弹；gradle 重建（mtime/size 变）
 * key 变化即重新弹卡，符合「重新构建了」语义。apk 半截（清单解析失败）不进 seen，留给下一轮重试。
 *
 * 生命周期：@Singleton = App 级，由 [com.moejs.zephyr.ZephyrApp] 主线程调 [start]
 * （FileObserver 必须主线程创建与 startWatching，IO 协程发现的新目录经 [mainHandler] 回主线程补挂）。
 * 卡片状态进程重启不持久化：启动首个动作全量基线扫描，现存 apk 只进 seen 不弹卡（避免老产物轰炸）。
 */
@Singleton
class ArtifactCardManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val workspaceRepository: WorkspaceRepository,
    private val terminalSessionManager: TerminalSessionManager,
    private val metadataReader: ApkMetadataReader
) {
    companion object {
        const val TAG = "ArtifactCardManager"
        /** 兜底轮询间隔：凭据桥要秒回所以 1s；apk 场景 15s 足够低频。 */
        const val POLL_MS = 15_000L
        /** 后台命令结束到扫描的延迟：给 gradle 收尾 flush 留时间。 */
        const val BUILD_EVENT_DELAY_MS = 3_000L
        /** FileObserver 事件后的扫描防抖：apk 写入/改名可能连发多个事件。 */
        const val EVENT_DEBOUNCE_MS = 2_000L
        /** seen 去重集容量上限，超过淘汰最旧。 */
        const val SEEN_CAP = 128
        /** 卡片列表容量上限（未 dismiss 的卡片不至于无限堆积）。 */
        const val CARDS_CAP = 8
        /** 通知渠道（ZephyrApp.createNotificationChannels 注册）。 */
        const val CHANNEL_ID = "artifact_build"
        /** 固定通知 id：多批新产物合并为一条汇总，回前台时撤销。 */
        const val NOTIFICATION_ID = 2000
        const val OBSERVER_MASK = FileObserver.CREATE or FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO
    }

    private val _cards = MutableStateFlow<List<ApkArtifact>>(emptyList())
    val cards: StateFlow<List<ApkArtifact>> = _cards.asStateFlow()

    /** 已弹卡（含已 dismiss）的产物 key 去重集，防三触发源重复弹卡。仅 scanMutex 内访问。 */
    private val seen = LinkedHashSetWithCap(SEEN_CAP)

    private val scanMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var started = false

    /** 应用是否在前台（MainActivity onStart/onStop 维护）；后台时新产物才发通知。 */
    @Volatile private var foreground = false

    /** 已挂的 apk 目录 FileObserver（key = 目录绝对路径）。仅主线程访问。 */
    private val observers = mutableMapOf<String, FileObserver>()

    /**
     * 主线程启动（幂等）：基线扫描 + 三触发源协程。由 ZephyrApp.onCreate 调用。
     */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            // 基线：进程启动时已存在的产物只进 seen 不弹卡
            triggerScan(baseline = true)
        }
        scope.launch {
            terminalSessionManager.tabFinishedEvents.collect {
                delay(BUILD_EVENT_DELAY_MS)
                triggerScan(baseline = false)
            }
        }
        scope.launch {
            while (true) {
                delay(POLL_MS)
                triggerScan(baseline = false)
            }
        }
        FileLogger.i(TAG, "产物监听已启动，根目录: ${workspaceRepository.currentPath()}")
    }

    /** MainActivity onStart/onStop 调：控制「后台才发通知」；回前台撤掉已发的产物通知（卡片自己可见）。 */
    fun setForeground(value: Boolean) {
        foreground = value
        if (value) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    /** 滑掉卡片；同 key 产物已在 seen，不会重弹（gradle 重建产物 key 变化会重新弹）。 */
    fun dismiss(id: String) {
        _cards.value = _cards.value.filterNot { it.id == id }
    }

    /** unknown-sources 安装权限是否已授予（targetSdk 28，Android 8+ 机制）。 */
    fun isInstallPermissionGranted(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /**
     * 构建调起系统安装器的 Intent（FileProvider content URI + ACTION_VIEW）。
     * 产物文件已被删（如 gradle clean）返回 null。authority 必须用 context.packageName
     * 拼接——debug 变体 applicationId 带 `.debug` 后缀，与 manifest placeholder 一致。
     */
    fun buildInstallIntent(artifact: ApkArtifact): Intent? {
        val file = File(artifact.path)
        if (!file.isFile) return null
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    /** 点击卡片时刷新已装版本（用户装完回到卡片，状态要新）。 */
    fun refreshInstalledState(id: String) {
        scope.launch {
            scanMutex.withLock {
                val idx = _cards.value.indexOfFirst { it.id == id }
                if (idx < 0) return@withLock
                val old = _cards.value[idx]
                val installed = old.packageName?.let { metadataReader.installedInfo(it) }
                val updated = old.copy(
                    installedVersionName = installed?.first,
                    installedVersionCode = installed?.second ?: 0L,
                    isNewer = installed?.let { computeIsNewer(old.versionName, old.versionCode, it.first, it.second) }
                )
                _cards.value = _cards.value.toMutableList().apply { set(idx, updated) }
            }
        }
    }

    /** 全量扫描 + reconcile observer 集 + 产物入卡。三触发源共用入口，Mutex 串行。 */
    private suspend fun triggerScan(baseline: Boolean) = scanMutex.withLock {
        runCatching {
            val files = ApkFileScanner.scanApkFiles(File(workspaceRepository.currentPath()))
            reconcileObservers(files)
            handleCandidates(files, baseline)
        }.onFailure { FileLogger.w(TAG, "产物扫描失败", it) }
    }

    /** 逐个产物判定：去重、解析清单、入卡。必须在 scanMutex 内调用。 */
    private fun handleCandidates(files: List<File>, baseline: Boolean) {
        val fresh = ArrayList<ApkArtifact>(files.size)
        for (file in files) {
            if (!file.isFile) continue
            val key = artifactKey(file.absolutePath, file.lastModified(), file.length())
            if (seen.contains(key)) continue
            // 半截/坏 apk：清单解析失败则不进 seen，下轮扫描重试（此时 mtime/size 已变，key 不同也天然重试）
            val meta = metadataReader.readArchiveInfo(file) ?: continue
            // 解析成功才落 seen（扫描全程持 scanMutex，无并发竞争）
            if (!seen.addCapped(key)) continue
            val installed = metadataReader.installedInfo(meta.packageName)
            fresh += ApkArtifact(
                id = key,
                path = file.absolutePath,
                fileName = file.name,
                packageName = meta.packageName,
                versionName = meta.versionName,
                versionCode = meta.versionCode,
                sizeBytes = file.length(),
                mtimeMs = file.lastModified(),
                installedVersionName = installed?.first,
                installedVersionCode = installed?.second ?: 0L,
                isNewer = installed?.let { computeIsNewer(meta.versionName, meta.versionCode, it.first, it.second) }
            )
        }
        if (baseline || fresh.isEmpty()) return
        FileLogger.i(TAG, "发现 ${fresh.size} 个新构建产物: ${fresh.joinToString { it.fileName }}")
        _cards.value = (fresh.sortedByDescending { it.mtimeMs } + _cards.value)
            .distinctBy { it.id }
            .take(CARDS_CAP)
        if (!foreground) notifyNewArtifacts(fresh)
    }

    /**
     * reconcile FileObserver 集：新 apk 目录补挂（IO 协程回主线程）、已消失目录摘除
     * （覆盖 gradle clean 删 build 重建——重建后下一轮扫描重新补挂）。
     */
    private fun reconcileObservers(files: List<File>) {
        val targets = ApkFileScanner.watchTargets(files).map { it.absolutePath }.toSet()
        mainHandler.post {
            observers.keys.filter { it !in targets }.forEach { stale ->
                observers.remove(stale)?.stopWatching()
            }
            targets.filter { it !in observers.keys }.forEach { attachObserver(it) }
        }
    }

    /** 主线程挂单个目录的 FileObserver；事件命中 .apk 后防抖扫描。 */
    private fun attachObserver(dirPath: String) {
        if (observers.containsKey(dirPath)) return
        // 用 String 构造：File 版本要 API 29，本项目 minSdk 26，低版本设备会 NoSuchMethodError。
        @Suppress("DEPRECATION")
        val obs = object : FileObserver(dirPath, OBSERVER_MASK) {
            override fun onEvent(event: Int, path: String?) {
                val name = path ?: return
                if (!name.endsWith(".apk", ignoreCase = true)) return
                scope.launch {
                    delay(EVENT_DEBOUNCE_MS)
                    triggerScan(baseline = false)
                }
            }
        }
        obs.startWatching()
        observers[dirPath] = obs
        FileLogger.d(TAG, "FileObserver 挂载: $dirPath")
    }

    /**
     * 后台时发系统通知（前台直接返回，卡片 UI 已可见）。固定 id 合并多批产物为一条汇总，
     * 点按回 MainActivity，回前台时由 [setForeground] 撤销。通知权限被用户关闭则静默丢弃。
     */
    private fun notifyNewArtifacts(fresh: List<ApkArtifact>) {
        if (foreground) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val text = when (fresh.size) {
            1 -> context.getString(R.string.artifact_card_notification_text_single, fresh.first().fileName)
            else -> context.getString(R.string.artifact_card_notification_text_multi, fresh.size)
        }
        val openAppIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle(context.getString(R.string.artifact_card_notification_title))
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
            .onFailure { FileLogger.w(TAG, "产物通知发送失败", it) }
    }
}

/** 带容量上限的 [LinkedHashSet]，超过 [cap] 自动淘汰最旧条目。供 [ArtifactCardManager.seen] 去重。 */
private class LinkedHashSetWithCap(private val cap: Int) : LinkedHashSet<String>() {
    fun addCapped(id: String): Boolean {
        if (contains(id)) return false
        add(id)
        if (size > cap) {
            iterator().next().let { remove(it) }
        }
        return true
    }
}
