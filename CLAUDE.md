# CLAUDE.md

本仓库的 AI 协作规则（Claude Code 等 AI 编程助手均读取本文件），优先级高于默认通用规则。

## 项目定位（轻语 · Zephyr）

轻语（Zephyr）是从 AiCode `v1.11.0` 整仓复制而来的**轻量化改造项目**，目标形态：

- **终端 + 容器**：手机上跑 PRoot Linux 容器，终端里使用任意 CLI AI agent（claude / codex / opencode……引擎在容器内，app 自身不内置 agent 引擎）。
- **产物卡片**：监听工作区内的 APK 构建产物目录，产物落盘后在界面出卡片提醒，点击调起系统安装器安装（含版本对比、覆盖安装提示）。

- **应用身份**：显示名「轻语」（英文环境 Zephyr）、包名 `com.moejs.zephyr`、applicationId `com.moejs.zephyr`（debug 加 `.debug` 后缀）、GitHub 仓库 `ipv4sec/zephyr`。包名迁移前为 `com.aicode` / `com.sivir`（身份统一刀完成，见下）。

> 删除式改造已收官（八刀，基线 efd4207），进入新功能阶段：第一项产物提醒已落地（悬浮卡片 → 消息中心范式，`feat/artifact-card` / `feat/artifact-message` 分支）。

### 改造边界（重要）

- **核心资产，只许维护不许破坏**：PRoot 容器链路（`core/container/` 的 `LinuxContainerEngine`、`ContainerInstaller`、`CommandEngine` 及 `_armJniLibs` / `_x86JniLibs` 的 proot 全套、`container-images.json` + `ContainerImageDownloader` 镜像下载）、`:terminal-emulator` / `:terminal-view` 模块、`credentials` 凭据 CRUD、`core/` 基础设施（theme / ui / util）、workspace 的**保留层**（`WorkspaceRepository` 工作区扫描选中 / `FileAccessProvider` 文件访问族（实现只剩 `LocalFileAccess`）/ `WorkspaceDocumentsProvider`——终端 cwd、凭据注入、容器挂载都依赖这层）。
- ~~待退役~~（删除式改造已收官，每刀一个 commit 作回退锚点）：~~backup~~、~~git / editor~~、~~agent presentation~~、~~settings 的 agent 管理页~~、~~`feature/agent` 引擎整体 + settings agent 依赖族~~、~~workspace 的挂载同步 / FTP / 工作区管理 UI~~（已删，v1.11.0 中无 onboarding / browser）。
  - git/editor 删除时保留：`credentials` 凭据 CRUD（远程自动注入已于第八刀随远程模式整体退役，署名页更早已随删，终端 `git config` 直配）、`highlights-jvm` 依赖（Markdown 渲染在用）、核心库脱糖（FileLogger 等用 java.time）。
  - 聊天 UI 删除时保留（编译断点拆解）：Markdown 渲染族挪至 `core/ui/markdown/`（settings 复用）、`ChatFileLink` 的防崩拦截（无 scheme 路径链接 Toast 提示，能力并入凭据页）。
  - settings 管理页删除时保留（当时 agent 引擎仍依赖）：`SourceSelectionSheet`（至今仍在用，保留）；`ProxyType` 已随第八刀代理退役删除；其余依赖族（ModelMetadataService / 各模型设置 repository / ProviderKeyRotator / ProviderProxyRegistry / AIProviderRepository 族）已随引擎退役刀删除。
  - agent 引擎退役（第六刀）要点：`AgentDatabase` 迁 `core/db/` 改名 `AppDatabase`，53 号迁移 DROP agent 七张表（agent_messages / chat_sessions / todo_items / session_checkpoints / checkpoint_file_snapshots / llm_call_records / ai_providers）；`AgentModule` 改名 `RuntimeModule`（留 OkHttp / 容器执行 / 文件访问 / 终端会话 / SSH 密钥 / 数据库绑定）；`AppProxy` 删 provider 级代理分派（只剩全局代理）；assets 的 prompts / agents / api.official.json / aicode/scripts 删除，git-credential-aicode 与 provision.sh 保留。
  - workspace 挂载同步退役（第七刀）要点：删 `SyncEngine` / `RemoteSyncClient` / SFTP-FTP-Local 三个 SyncClient / `FtpServerManager` / `RemoteFtpSection` / `WorkspacePicker` / `WorkspaceViewModel` / `WorkspaceDirWatcher` / `ProjectAicodeRoot` / `UriPathResolver` / `SyncSettingsRepository`，`org.apache.ftpserver` + `commons-net` + `slf4j-simple` 依赖移除；`RemoteRepository` 收缩为连接 CRUD + SFTP 探活（`SftpSyncClient` 只留 connect/disconnect）+ 主机指纹确认；`RemoteServerScreen` 三 tab pager 变单页连接列表；`WorkspaceRepository` 删工作区管理 API 与外部工作区机制，只留启动扫描选中；`AIEditorApp` 删 `remoteRepository` 注入（挂载跟随逻辑不再存在）。
  - 远程模式与设置页裁剪退役（第八刀，远程链路整体退役）要点：**远程 SSH 模式 + AppProxy 全局代理整体退役**，Sivir 变纯本地终端 + PRoot 容器。删 `RemoteSshConnection` / `RemoteSshEngine` / `SshHostKeyStore` / `SshLoginKeyStore` / 三个 Delegating* 委托层 / workspace 的 remote 全族（`RemoteRepository`、`RemoteModels`、`RemoteSftpFileAccess`、SFTP 探活、远程连接管理页、DAO/Entity）/ `RemoteTerminalSessionManager` / `SshShellBackend` / `CredentialInjectSettingsRepository`（远程自动注入）/ `AppProxy` / `core/db/` 整目录（`AppDatabase` + `MigrationLoader` + 1-54 号迁移资产，Room 与文件式迁移系统不再存在）/ `ExecutionMode` 机制 / sshj + BouncyCastle 依赖；`ContainerProfile` 删 `mode` 字段与 `RootfsSource.RemoteSsh` 变体；DI 收直连（`RuntimeModule` 直接提供 LinuxContainerEngine / LocalFileAccess / TerminalSessionManager）；设置页只剩**容器与镜像、软件权限、使用手册、关于**四项——主题（当时改为跟随系统深浅色，后由 Now UI 改造改为纯浅色）、语言（跟随系统 locale）、背景图、终端设置（`TerminalSettings` 固定默认值，repository 删）、日志查看器与等级（`FileLogger` 本体保留）连带底层 repository 一起删；`LegacyCredentialMigrator` 改裸 SQLite 迁旧库凭据后连库文件一起删除；双语 strings.xml 清理 126 条孤儿。
  - Now UI 风格重肤（第八刀后）要点：`AIEditorTheme` 重写为 Now UI Kit（参照 /Users/loli/Documents/github/ipv4sec/now-ui，Creative Tim Now UI Kit Flutter）**纯浅色**主题——新增 `NowUI` 色板对象（primary #F96332 橙、info #2CA8FF、success #18CE0F、error #FF3636、warning #FFB236、text #2C2C2C、muted #8898AA、time #9A9A9A、border #E7E7E7、input #DCDCDC、switchOFF #898989）；删 `AppThemePreset.kt` 整文件（多预设 / 深色 / 莫奈动态取色退役），应用**不跟随系统深色模式**，`MainActivity` 状态栏恒浅色；孤儿色板对象（GitLanePalette / GitStatusColors / LogLevelColors / TokenStatsPalette / Brand）一并删除；`SettingsGroupHeader` 改 Now UI 居中大标题 + 灰色副标题、设置菜单去卡片去图标变扁平列表、`SettingsGroup` 变白色软阴影卡片（radius 8）、`AppSwitch` ON 主色橙 OFF #898989、`AppTextField` 胶囊化（全圆角 + #DCDCDC 边框）；`Radius` 收敛为 xs4/sm6/md8/lg12/pill；终端内容区同步改 `TerminalThemePreset.NOW_LIGHT` 白底主题（纯白底 + 橙光标 + Now UI 调和 ANSI 色板），暗色预置保留在 `ALL_PRESETS`；终端底部辅助按键栏（ESC/TAB/CTRL/方向键/符号键）整体删除，连带 `TerminalViewModel.write/writeBytes` 与 `TerminalSessionManager` 的 `writeToTab/writeBytesToTab/writeToActive/writeBytesToActive` 写入族退役（`TerminalKeyModifiers` 保留——Termux `TerminalView` 键盘输入的 Ctrl/Alt 修饰仍走 `AppTerminalViewClient`）。
  - 身份统一刀（Now UI 后）要点：项目目录 `Sivir/` → `Zephyr/`；包名 `com.aicode` → `com.moejs.zephyr`（92 个 kt 源/测试文件目录重排，namespace 与 proguard 同步）、applicationId `com.sivir` → `com.moejs.zephyr`（keepalive action 常量 `com.moejs.zephyr.action.*`）；显示名「轻语」（英文 Zephyr），品牌残留清换（AiCode 崩溃报告 / 过期 about_description / 孤儿 theme_preset_* strings）；`Theme.AICode` → `Theme.Zephyr`（values-night 整目录随纯浅色退役）、`aicode-math-*` scheme → `zephyr-math-*`；**容器链路品牌同步**：`assets/aicode/` → `assets/zephyr/`、`git-credential-aicode` → `git-credential-zephyr`、宿主 `filesDir/aicode` 与容器 `/root/.aicode` → `zephyr` 版（`LegacyCredentialMigrator` 的 `aicode_agent_db` 旧库文件名**故意保留**——那是历史设备的迁移入口）；GitHub 指向全换 `ipv4sec/zephyr`（Releases API / 仓库 / License / 文档站下载），README 双语重写、AiCode 旧截图目录删除；`TerminalSessionProvider` 死接口退役（第六刀遗留：`RuntimeModule` 的 DI 绑定是唯一引用），`TerminalSessionManager` 去 override，死方法 `sendInput`/`writeToSession`/`listTabs` 与 `TabInfo` 删除，**`startBackgroundCommand` 后台命令机制保留**（与 keepalive 自动启停、后台标签深耦合，产物卡片可复用）；文档站（docs-site 与内置 docs）品牌与下载链接同步。
- ~~删除顺序硬规则~~（已完成）：容器执行链路原住在 `feature/agent/domain/container/`，已于剥离刀 `refactor(core)` 中整体迁至 `core/container/`，此后删 `feature/agent` 不再牵连容器。
- **每删一刀同步更新本文档对应小节**：文档描述不存在的模块会误导 AI；模块没删时提前删文档同样有害。

## 终端启动与显示名

Debug 与正式版保持 applicationId 隔离，但显示名一致（轻语 / Zephyr）。新建交互终端直接进入 shell；基础工具初始化脚本只在用户手动运行 `sh /root/.zephyr/provision.sh` 时执行，rootfs 自动解压机制不变。

## 2026-12-03 编辑式重肤

当前 UI 使用 Design Skill Lab 参考的冷纸色 #F5F7F8、墨色 #14171A、金属灰分隔线和左对齐排版，取代下文历史 Now UI 橙色方案。终端保留固定浅色 ANSI 配色及既有交互，设置、消息及公共组件采用同一主题。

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

feature-based 分层 + DDD。入口 `AIEditorApp` 初始化 `FileLogger`、`TerminalKeepaliveService`、旧凭据迁移（agent 引擎、MCP、远程模式、数据库层均已退役）。

- **`core/`**：跨 feature 基础设施 —— `container/`（PRoot 容器引擎 `LinuxContainerEngine`、`ContainerInstaller`、`CommandEngine` 执行抽象）、`theme/`（`AIEditorTheme`：Now UI Kit 纯浅色，不跟随系统深色）、`ui/`、`util/`（含 `FileLogger`）。
- **`feature/`**（`app/src/main/java/com/moejs/zephyr/feature/`）：
  - `terminal`：终端与会话，**应用首页**（`MainActivity` 的 NavHost 以 `terminal` 为 startDestination，顶栏滑杆进全局设置；终端外观 `TerminalSettings` 固定默认值，无设置入口）。Termux 组件 + PRoot（引擎在 `core/container/`）。
  - `artifact`：产物消息。`ArtifactMessageManager`（@Singleton）三触发监听工作区 `build/outputs/apk/` 产物落盘（`TerminalSessionManager.tabFinishedEvents` + FileObserver + 15s 兜底轮询，范式同 `CredentialRequestBridge`；半截 apk 清单解析失败不进 seen、下轮重试），新产物置 `messages` StateFlow 并置 `unread` 红点（前台另发 Toast，后台发 `artifact_build` 渠道通知）；终端顶栏铃铛 icon（BadgedBox 红点，`TerminalViewModel` 转发 unread）经 NavHost `artifact_messages` 路由进 `ArtifactMessageScreen` 消息列表页——一项一个 APK 产物，点击经 FileProvider URI 调起系统安装器（版本对比复用 `core/util/VersionUtils`，unknown-sources 权限引导 + 回来自动续装），左滑删单条（`core/ui/SwipeToDeleteRow`）/ 顶栏清空，进页自动 markRead。依赖方向 `artifact → workspace/terminal`，无反向依赖。
  - `workspace`：工作区与文件访问的 domain / data 层。`WorkspaceRepository` 启动扫描选中工作区（终端 cwd / 容器 symlink 数据源），文件访问只剩 `LocalFileAccess`，对外可见走 `WorkspaceDocumentsProvider`。
  - `settings`：设置页只剩**容器与镜像**（profile CRUD / 镜像下载 / 公告）、**软件权限**（保活 / 屏幕常亮）、**关于**（检查更新；内容平铺在设置首页尾部「关于」分组，无二级页，`SettingsSection` 无 About 项）。
  - `credentials`：凭据 CRUD（远程自动注入已随第八刀退役）。
- **Markdown 渲染**：`core/ui/markdown/`（通用渲染组件，容器公告弹窗复用）。
- **DI**：Hilt。全局绑定在 `di/RuntimeModule.kt`（OkHttp / 容器执行 / 文件访问 / 终端会话）与 `di/RepositoryModule.kt`（凭据仓库），各 feature 自带 DI 模块。

### 旧数据迁移（无数据库）

App 不再用 Room / SQL 迁移系统（`core/db/` 与 1-54 号迁移文件已随第八刀删除）。存量设备升级时由 `LegacyCredentialMigrator` 用裸 SQLite 只读打开旧 `aicode_agent_db`，把 `git_credentials` 表迁入 `FileCredentialRepository`（DataStore），迁移完成后把旧库文件（含 `-journal` / `-wal`）整体删除，幂等可重入。旧版 DataStore 键（主题 / 语言 / 终端设置等）无人读取、无需清理。

## 资产同步（硬规则）

`docs-site/docs/`（用户文档）与双语 strings.xml 是长期规则（`prompts/` 等 agent 资产已随引擎退役删除）：

- **功能或工具变化 → 检查 `docs-site/docs/`** 是否有使用文档要更新。
- **UI 变化（新增页面、改交互、调布局、改文案）→ 必须更新 `docs-site/docs/`**；新增文档页同步加进 `docs-site/.vitepress/config.ts` 侧栏与 `docs-site/docs/guide/overview.md` 索引。
- **用户可见中文文案 → 必须进双语 strings.xml**：写入 `values/strings.xml`（中文）与 `values-en/strings.xml`（英文），代码用 `stringResource(R.string.xxx)` 引用。**禁止在 `.kt` 中硬编码中文 UI 文案。** 命名用语义化英文小写下划线，跨页面复用的加 `common_` 前缀。

## Git 提交规范

Conventional Commits（`.githooks/commit-msg` 可选本地校验），格式 `<type>(<scope>): <subject>`，正文空行隔开。

- **type** ∈ `feat | fix | refactor | docs | style | chore | ci | build | perf | test`
- **scope** 可选，用功能模块：`agent | artifact | settings | terminal | workspace | ui | mcp | db | core | docs | build | deps`
- **subject** 一行简述，中英文均可，句末不加句号。例：`fix(terminal): 修复会话保活失效`

## 分支工作流

- **删除式改造 / 新功能 / 复杂多文件改动** → 开 `refactor/xxx` 或 `feat/xxx`，动手前先定好分支名，验证通过后合回 `main`。
- **日常 bug 修复 / 补单测 / 纯文档 / 资源文案** → 直接提交 `main`。
- **合并后清理分支**：`git branch --merged main` 确认后 `git branch -d <branch>`。
