<h1 align="center">轻语 · Zephyr</h1>

<p align="center">
  Android 端本地终端 · Linux 容器 · 运行任意 CLI AI Agent
</p>

<p align="center">
  <a href="README.md">中文</a> · <a href="README.en.md">English</a>
</p>

## 这是什么

**轻语（Zephyr）** 是一款 Android 端轻量化移动工作站：

- **终端即首页**：打开 app 直接进入真实 shell（多标签、常驻后台）。
- **Linux 容器**：PRoot 容器（内置 Alpine，可导入自定义镜像），可装包、编译、跑服务。
- **AI Agent 由你选**：claude / codex / opencode 等 CLI agent 全部在容器内安装使用，app 本身不内置 AI 引擎。
- **凭据管理**：git 凭据存宿主、挂载进容器，CLI 直接可用。

## 系统要求

- Android 8.0（API 26）及以上，arm64-v8a 或 x86_64 设备
- 约 500MB 可用空间（容器解压与包安装）

## 下载

[GitHub Releases](https://github.com/ipv4sec/zephyr/releases)：真机选 `armsolo`、模拟器选 `x86solo`、通用选 `universal` 包。

## 使用文档

完整手册见 [使用文档](docs-site/docs/guide/overview.md)。

## 技术栈

Kotlin · Jetpack Compose (Material 3) · Hilt · Coroutines/Flow · Termux terminal-emulator/view · PRoot

## 许可证

[GPL-3.0](LICENSE)。本项目衍生自 [AiCode](https://github.com/jieapi/aicode) v1.11.0。
