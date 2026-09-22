# 快速上手

从安装到在终端里用上容器内的 AI CLI 工具。

::: info Sivir 改造说明
Sivir 是 AiCode 的轻量化改造版：**应用本体只保留终端 + Linux 容器**，AI agent 引擎不再内置于 app，而是由容器内的 CLI 工具（claude / codex / opencode 等）承担。快速上手流程与 AiCode 原版有差异。
:::

## 系统要求

- Android 8.0（API 26）及以上
- arm64-v8a 或 x86_64 设备

## 下载安装

去 [GitHub Releases](https://github.com/jieapi/aicode/releases/latest) 下载，三个包按设备选：

| 包名 | 适用场景 |
| --- | --- |
| `armsolo` | 真机（arm64 设备），体积最小 |
| `x86solo` | 模拟器、Chromebook（x86_64） |
| `universal` | 通用包，同时含两种架构，体积较大 |

::: warning 架构要选对
架构不匹配会导致内置容器无法运行。不确定的话用 `universal`。
:::

## 1. 首次启动

打开 Sivir 直接进入**终端首页**。首次使用请允许存储权限，否则容器无法访问手机文件。

首次进入终端时，内置 Alpine 容器会自动完成准备工作（解压系统、装基础工具），按提示完成初始化菜单即可。

## 2. 在终端里使用 AI CLI

容器就绪后，终端里就是一个标准 Linux 环境，可以像在电脑上一样安装并使用 AI CLI 工具：

```sh
# 例：安装 Node 版 CLI（npm 换国内镜像更快）
npm config set registry https://registry.npmmirror.com
npm install -g @anthropic-ai/claude-code

# 登录并启动
claude
```

API Key 与登录凭据都在容器内管理（CLI 自带的登录流程或环境变量），不再经过 app 的提供商设置。

::: tip 容器里的持久化目录
`~/.aicode` 等家目录内容随容器持久保存，CLI 的配置与凭据不会因退出 app 而丢失。
:::

## 3. 执行环境（可选）

「终端顶栏滑杆图标 → 设置 → 容器与镜像」：

- **本地容器**（默认）：内置 Alpine，也可以换 Ubuntu / Debian 等发行版镜像。
- **远程 SSH**：把远程服务器当执行后端，见[远程 SSH 模式](/guide/remote-ssh)。

## 实用贴士

- 终端支持多标签会话，长跑任务建议开启[软件权限](/guide/app-permissions)中的后台运行保活，防止切后台时被系统终止。
- 终端配色与字体在「设置 → 外观与语言 → 终端设置」里调整（顶栏滑杆图标进设置）。
- 远程模式下 git 凭据可以自动注入到服务器，见[远程 SSH 模式](/guide/remote-ssh)。
