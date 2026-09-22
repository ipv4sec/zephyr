package com.aicode.di

import com.aicode.core.container.CommandEngine
import com.aicode.core.container.LinuxContainerEngine
import com.aicode.feature.terminal.domain.TerminalSessionManager
import com.aicode.feature.terminal.domain.TerminalSessionProvider
import com.aicode.feature.workspace.domain.FileAccessProvider
import com.aicode.feature.workspace.domain.LocalFileAccess
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * 运行时核心绑定：OkHttp、容器执行与文件访问的本地实现。
 * （原 `AgentModule`，agent 引擎与远程 SSH 模式退役后仅保留本地直连绑定。）
 */
@Module
@InstallIn(SingletonComponent::class)
object RuntimeModule {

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
    fun provideCommandEngine(engine: LinuxContainerEngine): CommandEngine = engine

    @Provides
    @Singleton
    fun provideFileAccess(local: LocalFileAccess): FileAccessProvider = local

    @Provides
    @Singleton
    fun provideTerminalSessionProvider(manager: TerminalSessionManager): TerminalSessionProvider = manager
}
