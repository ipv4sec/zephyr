package com.aicode.core.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aicode.feature.workspace.data.local.dao.RemoteConnectionDao
import com.aicode.feature.workspace.data.local.entity.RemoteConnectionEntity
import com.aicode.feature.workspace.data.local.entity.RemoteMountEntity

/**
 * App 全局 Room 数据库（原 `AgentDatabase`，agent 引擎退役后仅存远程连接与挂载两张表，
 * 类随迁移改名并搬至 `core/db`，数据库文件名保持 `aicode_agent_db` 不变以沿用既有数据）。
 *
 * agent 引擎的表（会话 / 消息 / todo / 检查点 / 调用记录 / provider）已在 53 号迁移 DROP；
 * 旧 `git_credentials` 表由 [com.aicode.feature.credentials.data.LegacyCredentialMigrator] 幂等清理。
 */
@Database(
    entities = [RemoteConnectionEntity::class, RemoteMountEntity::class],
    version = AppDatabase.SCHEMA_VERSION,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun remoteConnectionDao(): RemoteConnectionDao

    companion object {
        const val SCHEMA_VERSION = 53
    }
}
