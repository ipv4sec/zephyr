---
layout: home
title: Sivir - 手机端 Linux 终端与移动工作站
titleTemplate: false
description: Sivir 是一款轻量化的 Android 端移动工作站。内置 Linux 容器与终端环境，CLI AI agent（claude / codex / opencode 等）在容器内运行，支持远程 SSH 模式与全局代理，随时随地开启移动开发。
head:
  - - meta
    - name: keywords
      content: Sivir, Android 终端, 手机编程, 移动端开发, Linux 终端, PRoot, Termux, 手机跑终端, 远程 SSH 开发
---

hero:
  name: Sivir
  text: 手机上的 Linux 终端与移动工作站
  tagline: 内置 PRoot Linux 容器与完整终端环境，CLI AI agent 在容器里跑；远程 SSH 模式把服务器当执行后端，全局代理随时可达。
  image:
    src: /logo.png
    alt: Sivir
  actions:
    - theme: brand
      text: 快速上手
      link: /guide/quick-start

features:
  - title: 内置终端与 Linux 容器
    details: 基于 Termux 组件与 PRoot 的本地容器，内置 Alpine 镜像，可导入自定义 rootfs、挂载宿主目录，终端支持后台常驻。
  - title: 容器内 AI agent
    details: claude / codex / opencode 等 CLI 工具装进容器直接用，App 不内置引擎，保持轻量；凭据自动注入 git 与容器环境。
  - title: 远程 SSH 模式
    details: 以远程服务器作为执行后端，命令走 exec channel、文件走 SFTP、终端走 shell channel，在手机上直接操作远程项目。
  - title: 远程连接管理
    details: SSH/SFTP 连接、登录私钥与主机指纹统一管理，测试连通性后即可被远程模式复用。
