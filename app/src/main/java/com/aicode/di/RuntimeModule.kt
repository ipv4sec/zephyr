package com.aicode.di

import android.content.Context
import androidx.room.Room
import com.aicode.core.db.AppDatabase
import com.aicode.core.db.MigrationLoader
import com.aicode.core.container.CommandEngine
import com.aicode.core.container.DelegatingCommandEngine
import com.aicode.core.container.RemoteSshConnection
import com.aicode.core.container.RemoteSshEngine
import com.aicode.core.container.SharedPrefsSshHostKeyStore
import com.aicode.core.container.SharedPrefsSshLoginKeyStore
import com.aicode.core.container.SshHostKeyStore
import com.aicode.core.container.SshLoginKeyStore
import com.aicode.feature.settings.data.repository.ExecutionModeHolder
import com.aicode.feature.terminal.domain.DelegatingTerminalSessionProvider
import com.aicode.feature.terminal.domain.RemoteTerminalSessionManager
import com.aicode.feature.terminal.domain.TerminalSessionManager
import com.aicode.feature.terminal.domain.TerminalSessionProvider
import com.aicode.feature.workspace.data.local.dao.RemoteConnectionDao
import com.aicode.feature.workspace.data.repository.WorkspaceRepository
import com.aicode.feature.workspace.domain.DelegatingFileAccess
import com.aicode.feature.workspace.domain.FileAccessProvider
import com.aicode.feature.workspace.domain.RemoteSftpFileAccess
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * 运行时核心绑定：数据库、OkHttp、容器执行 / 文件访问 / 终端会话的委托链路与 SSH 密钥存储。
 * （原 `AgentModule`，agent 引擎退役后仅保留与引擎无关的部分并改名。）
 */
@Module
@InstallIn(SingletonComponent::class)
object RuntimeModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        // 文件名保持 aicode_agent_db：沿用既有库文件，53 号迁移 DROP 已退役的 agent 表。
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "aicode_agent_db"
        ).addMigrations(*MigrationLoader.loadMigrations(context))
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()
    }

    @Provides
    @Singleton
    fun provideRemoteConnectionDao(database: AppDatabase): RemoteConnectionDao {
        return database.remoteConnectionDao()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        // 读超时 0（无限制）：镜像下载等大文件流不因块间隔被掐断。
        return OkHttpClient.Builder()
            .connectTimeout(120, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideCommandEngine(delegate: DelegatingCommandEngine): CommandEngine = delegate

    @Provides
    @Singleton
    fun provideFileAccess(delegate: DelegatingFileAccess): FileAccessProvider = delegate

    @Provides
    @Singleton
    fun provideTerminalSessionProvider(delegate: DelegatingTerminalSessionProvider): TerminalSessionProvider = delegate

    @Provides
    @Singleton
    fun provideDelegatingTerminalSessionProvider(
        modeHolder: ExecutionModeHolder,
        local: TerminalSessionManager,
        remote: RemoteTerminalSessionManager
    ): DelegatingTerminalSessionProvider = DelegatingTerminalSessionProvider(modeHolder, local, remote)

    @Provides
    @Singleton
    fun provideRemoteSftpFileAccess(
        connection: RemoteSshConnection,
        workspaceRepository: WorkspaceRepository
    ): RemoteSftpFileAccess = RemoteSftpFileAccess(connection, workspaceRepository)

    @Provides
    @Singleton
    fun provideSshHostKeyStore(impl: SharedPrefsSshHostKeyStore): SshHostKeyStore = impl

    @Provides
    @Singleton
    fun provideSshLoginKeyStore(impl: SharedPrefsSshLoginKeyStore): SshLoginKeyStore = impl
}
