package com.moejs.zephyr.feature.artifact.domain

import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.moejs.zephyr.MainActivity
import com.moejs.zephyr.R
import com.moejs.zephyr.core.util.FileLogger
import com.moejs.zephyr.feature.artifact.data.ArtifactFileScanner
import com.moejs.zephyr.feature.artifact.data.ArtifactWatchSettingsRepository
import com.moejs.zephyr.feature.artifact.data.ArtifactWatchSettings
import com.moejs.zephyr.feature.artifact.data.parseArtifactSuffixes
import com.moejs.zephyr.feature.workspace.domain.WorkspacePathMapper
import com.moejs.zephyr.feature.settings.data.repository.ContainerSettingsRepository
import android.webkit.MimeTypeMap
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import com.moejs.zephyr.feature.artifact.data.ApkMetadataReader
import com.moejs.zephyr.feature.terminal.domain.TerminalSessionManager
import com.moejs.zephyr.feature.workspace.data.repository.WorkspaceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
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
 * 配置目录下按后缀监听文件：目录事件、后台命令结束与 15 秒轮询共同触发。
 * 首次启动建立基线，配置变更后已有匹配文件也可入列；大小/时间稳定后按路径去重。
 * 消息仅在进程内保留；APK 解析版本并支持安装，其他文件可交给系统应用打开。
 */
@Singleton
class ArtifactMessageManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val workspaceRepository: WorkspaceRepository,
    private val terminalSessionManager: TerminalSessionManager,
    private val metadataReader: ApkMetadataReader,
    private val watchRepository: ArtifactWatchSettingsRepository,
    private val pathMapper: WorkspacePathMapper,
    private val containerSettings: ContainerSettingsRepository
) {
    companion object {
        const val TAG = "ArtifactMessageManager"
        /** 兜底轮询间隔：凭据桥要秒回所以 1s；apk 场景 15s 足够低频。 */
        const val POLL_MS = 15_000L
        /** 后台命令结束到扫描的延迟：给 gradle 收尾 flush 留时间。 */
        const val BUILD_EVENT_DELAY_MS = 3_000L
        /** FileObserver 事件后的扫描防抖：apk 写入/改名可能连发多个事件。 */
        const val EVENT_DEBOUNCE_MS = 2_000L
        /** 消息列表容量上限（未清空的消息不至于无限堆积）。 */
        const val MESSAGES_CAP = 32
        /** 通知渠道（ZephyrApp.createNotificationChannels 注册）。 */
        const val CHANNEL_ID = "artifact_build"
        /** 固定通知 id：多批新产物合并为一条汇总，回前台时撤销。 */
        const val NOTIFICATION_ID = 2000
        const val OBSERVER_MASK = FileObserver.CREATE or FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO or FileObserver.DELETE_SELF or FileObserver.MOVE_SELF
    }

    private val _messages = MutableStateFlow<List<ApkArtifact>>(emptyList())
    val messages: StateFlow<List<ApkArtifact>> = _messages.asStateFlow()

    /** 有未读产物消息（顶栏铃铛红点）；进消息列表页由 [markMessagesRead] 清除。 */
    private val _unread = MutableStateFlow(false)
    val unread: StateFlow<Boolean> = _unread.asStateFlow()

    /** 已入列（含已删除）的产物 key 去重集，防三触发源重复入列。仅 scanMutex 内访问。 */
    private val seen = mutableMapOf<String, String>()
    private val pending = mutableMapOf<String, Pair<String, Long>>()
    private var initialized = false
    private var watchRoot = ""
    private var eventScanJob: Job? = null

    val watchSettings get() = watchRepository.settings

    private val scanMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var started = false

    /** 应用是否在前台（MainActivity onStart/onStop 维护）；前台发 Toast、后台发通知。 */
    @Volatile private var foreground = false

    /** 已挂的 apk 目录 FileObserver（key = 目录绝对路径）。仅主线程访问。 */
    private val observers = mutableMapOf<String, FileObserver>()

    /** 上次派发到主线程的监听目录集合，避免轮询扫描无变化时重复 post。仅 scanMutex 内访问。 */
    private var lastObserverTargets: Set<String>? = null

    /**
     * 主线程启动（幂等）：基线扫描 + 三触发源协程。由 ZephyrApp.onCreate 调用。
     */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            combine(watchRepository.settings, containerSettings.activeProfileIdFlow) { settings, profile ->
                settings to profile
            }.collect {
                triggerScan(baseline = !initialized)
                delay(EVENT_DEBOUNCE_MS)
                triggerScan(baseline = false)
            }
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

    /** MainActivity onStart/onStop 调：控制「前台 Toast、后台通知」；回前台撤掉已发的产物通知。 */
    fun setForeground(value: Boolean) {
        foreground = value
        if (value) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    /** 进消息列表页时清红点（消息本身保留在列表里，直到单条删或清空）。 */
    fun markMessagesRead() {
        _unread.value = false
    }

    /** 左滑删除单条消息；同 key 产物已在 seen，不会重弹（gradle 重建产物 key 变化会重新入列）。 */
    fun dismiss(id: String) {
        _messages.value = _messages.value.filterNot { it.id == id }
    }

    /** 清空消息列表（顶栏「清空」）；产物已在 seen，不会重新入列。 */
    fun clearAll() {
        _messages.value = emptyList()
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
            val mime = if (file.extension.equals("apk", true)) "application/vnd.android.package-archive"
                else MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    /** 点击消息时刷新已装版本（用户装完回到列表，状态要新）。 */
    fun refreshInstalledState(id: String) {
        scope.launch {
            scanMutex.withLock {
                val idx = _messages.value.indexOfFirst { it.id == id }
                if (idx < 0) return@withLock
                val old = _messages.value[idx]
                val installed = old.packageName?.let { metadataReader.installedInfo(it) }
                val updated = old.copy(
                    installedVersionName = installed?.first,
                    installedVersionCode = installed?.second ?: 0L,
                    isNewer = installed?.let { computeIsNewer(old.versionName, old.versionCode, it.first, it.second) }
                )
                _messages.value = _messages.value.toMutableList().apply { set(idx, updated) }
            }
        }
    }

    /** 容器路径使用已有映射；手机共享存储路径按宿主目录读取。 */
    private suspend fun resolveWatchRoot(path: String): File = when {
        path == "/sdcard" || path.startsWith("/sdcard/") ||
            path == "/storage" || path.startsWith("/storage/") -> File(path)
        else -> pathMapper.toHostFileForCurrentProfile(path)
    }

    suspend fun saveWatchSettings(path: String, suffixText: String): Int? {
        val cleanPath = path.trim()
        val suffixes = parseArtifactSuffixes(suffixText)
        if (cleanPath.isEmpty() || cleanPath.contains('\u0000')) return R.string.artifact_watch_invalid_path
        if (suffixes.isEmpty()) return R.string.artifact_watch_invalid_suffix
        val directory = runCatching { resolveWatchRoot(cleanPath) }.getOrNull()
        if (directory == null || !directory.isDirectory) return R.string.artifact_watch_invalid_path
        val listable = runCatching {
            java.nio.file.Files.newDirectoryStream(directory.toPath()).use { it.iterator().hasNext() }
            true
        }.getOrDefault(false)
        if (!listable) return R.string.artifact_watch_invalid_path
        return runCatching {
            scanMutex.withLock {
                seen.clear()
                pending.clear()
            }
            watchRepository.save(ArtifactWatchSettings(cleanPath, suffixes))
            scope.launch {
                triggerScan(baseline = false)
                delay(EVENT_DEBOUNCE_MS)
                triggerScan(baseline = false)
            }
            null
        }.getOrElse { R.string.artifact_watch_save_failed }
    }

    /** 所有触发源串行扫描，配置更改后即时刷新目录监听。 */
    private suspend fun triggerScan(baseline: Boolean) = scanMutex.withLock {
        runCatching {
            val settings = watchRepository.settings.first()
            val root = resolveWatchRoot(settings.path)
            val rootKey = root.absolutePath + settings.suffixes.joinToString()
            if (watchRoot != rootKey) {
                pending.clear()
                watchRoot = rootKey
            }
            val result = ArtifactFileScanner.scan(root, settings.suffixes)
            reconcileObservers(result.directories)
            handleCandidates(result.files, baseline && !initialized)
            initialized = true
        }.onFailure { FileLogger.w(TAG, "产物扫描失败", it) }
    }

    /** 文件连续两次扫描大小和时间不变才入列；APK 另需通过清单解析。 */
    private fun handleCandidates(files: List<File>, baseline: Boolean) {
        val fresh = ArrayList<ApkArtifact>()
        val paths = files.map { it.absolutePath }.toSet()
        seen.keys.retainAll(paths)
        pending.keys.retainAll(paths)
        for (file in files) {
            if (!file.isFile) continue
            val path = file.absolutePath
            val mtime = file.lastModified()
            val size = file.length()
            val key = artifactKey(path, mtime, size)
            if (seen[path] == key) continue
            if (baseline) {
                seen[path] = key
                continue
            }
            val now = android.os.SystemClock.elapsedRealtime()
            val previous = pending[path]
            if (previous == null || previous.first != key) {
                pending[path] = key to now
                continue
            }
            if (now - previous.second < EVENT_DEBOUNCE_MS) continue
            val apk = file.extension.equals("apk", ignoreCase = true)
            val meta = if (apk) metadataReader.readArchiveInfo(file) ?: continue else null
            val installed = meta?.let { metadataReader.installedInfo(it.packageName) }
            // 解析期间文件仍可能变化，下一轮重新确认。
            if (artifactKey(path, file.lastModified(), file.length()) != key) continue
            seen[path] = key
            pending.remove(path)
            fresh += ApkArtifact(
                id = key, path = path, fileName = file.name,
                packageName = meta?.packageName, versionName = meta?.versionName,
                versionCode = meta?.versionCode ?: 0L,
                sizeBytes = size, mtimeMs = mtime,
                installedVersionName = installed?.first,
                installedVersionCode = installed?.second ?: 0L,
                isNewer = installed?.let { computeIsNewer(meta?.versionName, meta?.versionCode ?: 0L, it.first, it.second) }
            )
        }
        if (fresh.isEmpty()) return
        FileLogger.i(TAG, "发现 ${fresh.size} 个新产物")
        _messages.value = (fresh.sortedByDescending { it.mtimeMs } + _messages.value)
            .distinctBy { it.id }.take(MESSAGES_CAP)
        _unread.value = true
        if (foreground) showToast(fresh) else notifyNewArtifacts(fresh)
    }

    private fun reconcileObservers(directories: List<File>) {
        val targets = directories.take(2048).mapTo(HashSet()) { it.absolutePath }
        if (targets == lastObserverTargets) return
        lastObserverTargets = targets
        mainHandler.post {
            observers.keys.filter { it !in targets }.forEach { stale ->
                observers.remove(stale)?.stopWatching()
            }
            targets.filter { it !in observers.keys }.forEach { attachObserver(it) }
        }
    }

    private fun attachObserver(dirPath: String) {
        if (observers.containsKey(dirPath)) return
        @Suppress("DEPRECATION")
        val obs = object : FileObserver(dirPath, OBSERVER_MASK) {
            override fun onEvent(event: Int, path: String?) {
                synchronized(this@ArtifactMessageManager) {
                    eventScanJob?.cancel()
                    eventScanJob = scope.launch {
                        delay(EVENT_DEBOUNCE_MS)
                        triggerScan(baseline = false)
                        delay(EVENT_DEBOUNCE_MS)
                        triggerScan(baseline = false)
                    }
                }
            }
        }
        obs.startWatching()
        observers[dirPath] = obs
    }

    /**
     * 前台新产物 Toast 提醒（[handleCandidates] 在 IO 线程，Toast 必须主线程，经 [mainHandler] 发）。
     * 红点已置位，Toast 只负责「此刻抬头能看见」。
     */
    private fun showToast(fresh: List<ApkArtifact>) {
        if (!foreground) return
        mainHandler.post {
            val text = when (fresh.size) {
                1 -> context.getString(R.string.artifact_message_toast_single, fresh.first().fileName)
                else -> context.getString(R.string.artifact_message_toast_multi, fresh.size)
            }
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 后台时发系统通知（前台走 Toast，不发通知）。固定 id 合并多批产物为一条汇总，
     * 点按回 MainActivity，回前台时由 [setForeground] 撤销。通知权限被用户关闭则静默丢弃。
     */
    private fun notifyNewArtifacts(fresh: List<ApkArtifact>) {
        if (foreground) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val text = when (fresh.size) {
            1 -> context.getString(R.string.artifact_message_notification_text_single, fresh.first().fileName)
            else -> context.getString(R.string.artifact_message_notification_text_multi, fresh.size)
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
            .setContentTitle(context.getString(R.string.artifact_message_notification_title))
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
            .onFailure { FileLogger.w(TAG, "产物通知发送失败", it) }
    }
}
