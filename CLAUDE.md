# CLAUDE.md

本仓库的 AI 协作规则（Claude Code 等 AI 编程助手均读取本文件），优先级高于默认通用规则。

## 项目定位（Sivir）

Sivir 是从 AiCode `v1.11.0` 整仓复制而来的**轻量化改造项目**，目标形态：

- **终端 + 容器**：手机上跑 PRoot Linux 容器，终端里使用任意 CLI AI agent（claude / codex / opencode……引擎在容器内，app 自身不内置 agent 引擎）。
- **产物卡片**：监听工作区内的 APK 构建产物目录，产物落盘后在界面出卡片提醒，点击调起系统安装器安装（含版本对比、覆盖安装提示）。

> 删除式改造已收官（七刀，基线 dc8eaa2），进入新功能阶段：下一项为产物卡片。

### 改造边界（重要）

- **核心资产，只许维护不许破坏**：PRoot 容器链路（`core/container/` 的 `LinuxContainerEngine`、`ContainerInstaller`、`CommandEngine` 及 SSH 执行链路、`_armJniLibs` / `_x86JniLibs` 的 proot 全套、`container-images.json` + `ContainerImageDownloader` 镜像下载）、`:terminal-emulator` / `:terminal-view` 模块、`credentials` 凭据注入、`core/` 基础设施（theme / ui / util / db / net）、workspace 的**保留层**（`WorkspaceRepository` 工作区扫描选中 / `FileAccessProvider` 文件访问族 / `RemoteSftpFileAccess` / `WorkspaceDocumentsProvider` / 远程连接管理页——终端 cwd、凭据注入、容器挂载、远程 SSH 模式都依赖这层）。
- ~~待退役~~（删除式改造已收官，每刀一个 commit 作回退锚点）：~~backup~~、~~git / editor~~、~~agent presentation~~、~~settings 的 agent 管理页~~、~~`feature/agent` 引擎整体 + settings agent 依赖族~~、~~workspace 的挂载同步 / FTP / 工作区管理 UI~~（已删，v1.11.0 中无 onboarding / browser）。
  - git/editor 删除时保留：`credentials` 凭据 CRUD 与远程自动注入（署名页随删，终端 `git config` 直配）、`highlights-jvm` 依赖（Markdown 渲染在用）、核心库脱糖（FileLogger 等用 java.time）。
  - 聊天 UI 删除时保留（编译断点拆解）：Markdown 渲染族挪至 `core/ui/markdown/`（settings 复用）、`ChatFileLink` 的防崩拦截（无 scheme 路径链接 Toast 提示，能力并入凭据页）。
  - settings 管理页删除时保留（当时 agent 引擎仍依赖）：`ProxyType`、`SourceSelectionSheet`（两者至今仍在用，保留）；其余依赖族（ModelMetadataService / 各模型设置 repository / ProviderKeyRotator / ProviderProxyRegistry / AIProviderRepository 族）已随引擎退役刀删除。
  - agent 引擎退役（第六刀）要点：`AgentDatabase` 迁 `core/db/` 改名 `AppDatabase`，53 号迁移 DROP agent 七张表（agent_messages / chat_sessions / todo_items / session_checkpoints / checkpoint_file_snapshots / llm_call_records / ai_providers）；`AgentModule` 改名 `RuntimeModule`（留 OkHttp / 容器执行 / 文件访问 / 终端会话 / SSH 密钥 / 数据库绑定）；`AppProxy` 删 provider 级代理分派（只剩全局代理）；assets 的 prompts / agents / api.official.json / aicode/scripts 删除，git-credential-aicode 与 provision.sh 保留。
  - workspace 挂载同步退役（第七刀，删除式改造收官）要点：删 `SyncEngine` / `RemoteSyncClient` / SFTP-FTP-Local 三个 SyncClient / `FtpServerManager` / `RemoteFtpSection` / `WorkspacePicker` / `WorkspaceViewModel` / `WorkspaceDirWatcher` / `ProjectAicodeRoot` / `UriPathResolver` / `SyncSettingsRepository`，`org.apache.ftpserver` + `commons-net` + `slf4j-simple` 依赖移除；54 号迁移 DROP `remote_mounts` 表并重建 `remote_connections` 去掉 `protocol` 列（FTP/本地连接淘汰，仅存 SFTP）；`RemoteRepository` 收缩为连接 CRUD + SFTP 探活（`SftpSyncClient` 只留 connect/disconnect）+ 主机指纹确认；`RemoteServerScreen` 三 tab pager 变单页连接列表（页名「连接与同步」→「远程连接」）；`WorkspaceRepository` 删工作区管理 API 与外部工作区机制，只留启动扫描选中——终端 cwd、凭据注入、容器 `~/workspace` symlink 的数据源；`AIEditorApp` 删 `remoteRepository` 注入（挂载跟随逻辑不再存在）。
- ~~删除顺序硬规则~~（已完成）：容器执行链路原住在 `feature/agent/domain/container/`，已于剥离刀 `refactor(core)` 中整体迁至 `core/container/`，此后删 `feature/agent` 不再牵连容器。
- **每删一刀同步更新本文档对应小节**：文档描述不存在的模块会误导 AI；模块没删时提前删文档同样有害。

## 基本约定

- **永远使用中文回复。**
- 文件读写用已有的文件工具，不用 `cat` / `sed` / `echo >` 代替。
- Android 应用：Kotlin + Compose + Hilt + Coroutines/Flow，模块 `:app` / `:terminal-emulator` / `:terminal-view`。

## 构建与验证

**改完编译型代码（`.kt` / `.gradle.kts` / `AndroidManifest.xml`）→ 提交前必跑冒烟编译；删除 / 重构一刀完成后跑单元测试。** 只改文档 / 资源文案 / 纯 `.md` 时两者都可跳过。

| 用途 | 命令 |
| --- | --- |
| 冒烟编译（日常默认） | `./gradlew :app:assembleUniversalDebug` |
| 单元测试 | `./gradlew :app:testUniversalDebugUnitTest` |
| 构建 APK / AAB | `./gradlew assembleRelease` / `./gradlew bundleRelease` |

- **别用聚合任务做日常验证**：`assembleDebug` / `assembleRelease` / `test` / `build` 都会跨三个 flavor 全跑，耗时极长。
- 产物：`app/build/outputs/apk/<flavor>/release/app-<flavor>-release.apk`、`.../bundle/<flavor>/release/app-<flavor>-release.aab`。
- flavor 按 ABI 拆分：`universal`（arm64-v8a + x86_64）、`armsolo`（仅 arm64-v8a）、`x86solo`（仅 x86_64）。
- release 签名凭据读 `app/keystore.properties`（`storeFile` / `storePassword` / `keyAlias` / `keyPassword`）；Sword 尚未配置正式签名，本地验证用 debug 变体即可。
- **`targetSdk` 锁定 28**（`minSdk = 26`）：PRoot 需在 App 可写目录执行二进制，Android 10+ 的 W^X / SELinux 禁止该行为，别升。

**mac 本机编译环境**（Windows 开发机不受此影响）：

- 本机默认 JDK 25 超出 Gradle 8.14 支持上限（Java 24），构建会失败且错误信息只有一个裸版本号 `25.0.1`，毫无指向性。须用 JDK 21 跑：`JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./gradlew <task>`。
- `local.properties`（gitignore，勿提交）须含 `sdk.dir=/Users/loli/Library/Android/sdk`；缺失的 SDK 组件（Build-Tools / Platform）Gradle 会按 license 自动补装。

## 架构地图

> 以下为 AiCode v1.11.0 原架构描述，随删除式改造推进逐步改写；与当前代码不一致时，以代码为准。

feature-based 分层 + DDD。入口 `AIEditorApp` 初始化 `FileLogger`、`TerminalKeepaliveService`（agent 引擎与 MCP 已退役，`feature/agent` 整目录删除；workspace 的挂载同步 / FTP 已退役）。

- **`core/`**：跨 feature 基础设施 —— `container/`（PRoot 容器引擎 `LinuxContainerEngine`、`ContainerInstaller`、`CommandEngine` 执行抽象与本地/远程/委托实现、SSH 连接链路）、`db/`（`MigrationLoader.kt` + `AppDatabase.kt`）、`net/`（全局代理 `AppProxy`）、`theme/`、`ui/`、`util/`（含 `FileLogger`）。
- **`feature/`**（`app/src/main/java/com/aicode/feature/`）：
  - `terminal`：终端与会话，**应用首页**（`MainActivity` 的 NavHost 以 `terminal` 为 startDestination，顶栏滑杆进全局设置；终端自身设置（配色/字体）在「设置 → 外观与语言 → 终端设置」打开同一 `TerminalSettingsSheet`，顶栏齿轮已删）。本地模式 Termux 组件 + PRoot（引擎在 `core/container/`）；远程模式 sshj。
  - `workspace`：工作区与文件访问的 domain / data 层 + 「远程连接」管理页（SFTP 连接 CRUD / 探活 / SSH 密钥与主机指纹）。挂载同步与 FTP 已退役；`WorkspaceRepository` 启动扫描选中工作区（终端 cwd / 凭据注入 / 容器 symlink 数据源），远程文件走 `RemoteSftpFileAccess`，对外可见走 `WorkspaceDocumentsProvider`。
  - `settings`：容器与镜像、日志、软件权限、代理、外观语言等设置（agent 管理页已删；`SettingsViewModel` 只保留容器 / 下载 / 日志 / keepalive / 主题 / 背景 / 语言 / 代理 / 终端 / 远程连接相关 flow）。
  - `credentials`：凭据 CRUD 与远程自动注入（git 署名页已随 git 模块删除）。
- **Markdown 渲染**：`core/ui/markdown/`（通用渲染组件，容器公告弹窗复用）。
- **远程 SSH 链路**：`RemoteSshConnection`（共享 sshj client）+ `RemoteSshEngine`（执行命令）+ `RemoteSftpFileAccess`（文件）+ `RemoteTerminalSessionManager`（终端）。
- **DI**：Hilt。全局绑定在 `di/RuntimeModule.kt`（数据库 / OkHttp / 容器执行 / 文件访问 / 终端会话 / SSH 密钥）与 `di/RepositoryModule.kt`（凭据仓库），各 feature 自带 DI 模块。

### 数据库与迁移

Room（`core/db/AppDatabase.kt`，仅 remote_connections 一张表），迁移用自研的文件式方案（`core/db/MigrationLoader.kt`）。改 schema 三步：

1. 递增 `AppDatabase.kt` 的 `SCHEMA_VERSION`（当前 54）。
2. 在 `app/src/main/assets/migrations/` 新建 `{VERSION}_description.sql`（如 `53_xxx.sql`），**编号必须连续**。
3. 写入 DDL/SQL，启动时自动执行并记入 `migration_history` 表。

**注意**：迁移文件按 `;` 切分语句，**SQL 字符串字面量里不得出现 `;`**（别写 `';base64,'`），否则语句被截断、整个迁移失败；需要字面分号用 `char(59)`。

**历史**：agent 七张表已由 53 号迁移 DROP；54 号迁移 DROP `remote_mounts` 并重建 `remote_connections` 去掉 `protocol` 列（FTP/本地连接淘汰）。旧 `git_credentials` 表由 `LegacyCredentialMigrator` 幂等清理。**不能删历史迁移文件**（迁移按序重放）。

## 资产同步（硬规则）

`docs-site/docs/`（用户文档）与双语 strings.xml 是长期规则（`prompts/` 等 agent 资产已随引擎退役删除）：

- **功能或工具变化 → 检查 `docs-site/docs/`** 是否有使用文档要更新。
- **UI 变化（新增页面、改交互、调布局、改文案）→ 必须更新 `docs-site/docs/`**；新增文档页同步加进 `docs-site/.vitepress/config.ts` 侧栏与 `docs-site/docs/guide/overview.md` 索引。
- **用户可见中文文案 → 必须进双语 strings.xml**：写入 `values/strings.xml`（中文）与 `values-en/strings.xml`（英文），代码用 `stringResource(R.string.xxx)` 引用。**禁止在 `.kt` 中硬编码中文 UI 文案。** 命名用语义化英文小写下划线，跨页面复用的加 `common_` 前缀。

## Git 提交规范

Conventional Commits（`.githooks/commit-msg` 可选本地校验），格式 `<type>(<scope>): <subject>`，正文空行隔开。

- **type** ∈ `feat | fix | refactor | docs | style | chore | ci | build | perf | test`
- **scope** 可选，用功能模块：`agent | settings | terminal | workspace | ui | mcp | db | core | docs | build | deps`
- **subject** 一行简述，中英文均可，句末不加句号。例：`fix(terminal): 修复会话保活失效`

## 分支工作流

- **删除式改造 / 新功能 / 复杂多文件改动** → 开 `refactor/xxx` 或 `feat/xxx`，动手前先定好分支名，验证通过后合回 `main`。
- **日常 bug 修复 / 补单测 / 纯文档 / 资源文案** → 直接提交 `main`。
- **合并后清理分支**：`git branch --merged main` 确认后 `git branch -d <branch>`。
