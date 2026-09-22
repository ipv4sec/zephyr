package com.moejs.zephyr.feature.credentials.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.moejs.zephyr.core.util.FileLogger
import com.moejs.zephyr.feature.credentials.data.repository.FileCredentialRepository
import com.moejs.zephyr.feature.credentials.domain.model.GitCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 一次性把旧 Room `git_credentials` 表迁移到凭据文件，然后删掉整个旧库文件。
 *
 * 背景：凭证真源从 Room 迁到 `git-credentials` 文件（每主机一条）；数据库其余表
 * （agent 七张表、remote_connections）已随 agent 引擎与远程 SSH 模式整体退役，
 * Room 本身亦已移除——旧库文件无保留价值，迁移完直接删除。
 * 文件不存在（新装/已迁移）时直接跳过（幂等）。
 */
@Singleton
class LegacyCredentialMigrator @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fileCredentialRepository: FileCredentialRepository
) {
    private companion object {
        const val TAG = "LegacyCredentialMigrator"
        const val TABLE = "git_credentials"
        const val DB_NAME = "aicode_agent_db"
    }

    /** 读旧表（每 host 取默认/首条）写入凭据文件后删库文件。可重复调用，文件不存在时幂等跳过。 */
    suspend fun migrateIfNeeded() = withContext(Dispatchers.IO) {
        try {
            val dbFile = context.getDatabasePath(DB_NAME)
            if (!dbFile.isFile) return@withContext
            // 只读打开：迁移失败时不改动库文件，下次启动重试。
            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            try {
                val hasTable = db.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='$TABLE'", emptyArray()
                ).use { it.moveToFirst() }
                if (hasTable) {
                    val rows = mutableListOf<GitCredential>()
                    db.rawQuery(
                        "SELECT host, username, token, isDefault FROM $TABLE ORDER BY isDefault DESC",
                        emptyArray()
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val host = cursor.getString(0)?.lowercase() ?: continue
                            val username = cursor.getString(1) ?: continue
                            val token = cursor.getString(2) ?: continue
                            if (host.isBlank() || username.isBlank()) continue
                            // 每 host 只取第一条（默认优先，因 ORDER BY isDefault DESC）
                            if (rows.any { it.host == host }) continue
                            rows.add(GitCredential(id = host, host = host, username = username, token = token))
                        }
                    }
                    if (rows.isNotEmpty()) {
                        rows.forEach { fileCredentialRepository.save(it) }
                        FileLogger.i(TAG, "已从旧表迁移 ${rows.size} 条 git 凭据到文件")
                    }
                }
            } finally {
                db.close()
            }
            // 库内已无任何存续数据（其余表均已退役），连同 -journal/-wal 一起删除。
            dbFile.parentFile?.listFiles { f -> f.name.startsWith("$DB_NAME") }?.forEach { it.delete() }
            FileLogger.i(TAG, "已删除旧数据库文件 $DB_NAME")
        } catch (e: Exception) {
            FileLogger.w(TAG, "迁移旧 git 凭据失败（可忽略，文件为空时用户重录）: ${e.message}")
        }
    }
}
