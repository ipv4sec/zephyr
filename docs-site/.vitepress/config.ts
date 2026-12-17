import { defineConfig } from 'vitepress'

export default defineConfig({
  srcDir: './docs',
  lang: 'zh-Hans',
  title: '轻语',
  titleTemplate: ':title | 轻语 Zephyr - 手机端 Linux 终端与容器',
  description: '轻语（Zephyr）是一款轻量化的 Android 端移动工作站。内置 Linux 容器与终端环境，CLI AI agent（claude / codex / opencode 等）在容器内运行，随时随地开启移动开发。',
  cleanUrls: true,
  lastUpdated: true,
  head: [
    ['link', { rel: 'icon', href: '/logo.png', type: 'image/png' }],
    ['meta', { name: 'theme-color', content: '#F96332' }],
    ['meta', { name: 'keywords', content: '轻语, Zephyr, Android 终端, 手机编程, 移动端开发, Linux 终端, PRoot, Termux, 手机跑终端, 移动工作站' }],
    ['meta', { property: 'og:type', content: 'website' }],
    ['meta', { property: 'og:site_name', content: '轻语' }],
    ['meta', { property: 'og:title', content: '轻语 Zephyr - 手机端 Linux 终端与容器' }],
    ['meta', { property: 'og:description', content: 'Android 端本地终端与 Linux 容器，CLI AI agent 在容器内运行。' }],
    ['meta', { name: 'twitter:card', content: 'summary' }],
    ['meta', { name: 'twitter:title', content: '轻语 Zephyr - 手机端 Linux 终端与容器' }],
    ['meta', { name: 'twitter:description', content: 'Android 端本地终端与 Linux 容器，CLI AI agent 在容器内运行。' }]
  ],
  themeConfig: {
    nav: [
      { text: '使用手册', link: '/guide/quick-start', activeMatch: '/guide/' },
      { text: '进阶教程', link: '/advanced/build-android-app', activeMatch: '/advanced/' },
      { text: '下载', link: 'https://github.com/ipv4sec/zephyr/releases/latest' }
    ],
    sidebar: {
      '/guide/': [
        {
          text: '入门',
          items: [
            { text: '快速上手', link: '/guide/quick-start' },
            { text: '功能总览', link: '/guide/overview' }
          ]
        },
        {
          text: '核心工作流',
          items: [
            { text: '平板与大屏适配', link: '/guide/tablet' },
            { text: '构建产物消息', link: '/guide/artifact-message' }
          ]
        },
        {
          text: '执行环境',
          items: [
            { text: '容器与镜像', link: '/guide/container' },
            { text: '终端', link: '/guide/terminal' }
          ]
        },
        {
          text: '设置与维护',
          items: [
            { text: '后台行为与系统权限', link: '/guide/app-permissions' },
            { text: '下载与更新', link: '/guide/about' }
          ]
        }
      ],
      '/advanced/': [
        {
          text: '环境搭建',
          items: [
            { text: '在容器中编译 Android 应用', link: '/advanced/build-android-app' }
          ]
        }
      ]
    },
    socialLinks: [
      { icon: 'github', link: 'https://github.com/ipv4sec/zephyr' }
    ],
    search: {
      provider: 'local'
    },
    outline: { label: '页面导航', level: [2, 3] },
    docFooter: { prev: '上一页', next: '下一页' },
    lastUpdatedText: '最后更新于',
    darkModeSwitchLabel: '主题',
    lightModeSwitchTitle: '切换到浅色模式',
    darkModeSwitchTitle: '切换到深色模式',
    sidebarMenuLabel: '菜单',
    returnToTopLabel: '回到顶部',
    editLink: {
      pattern: 'https://github.com/ipv4sec/zephyr/edit/main/docs-site/docs/:path',
      text: '在 GitHub 上编辑此页'
    },
    footer: {
      message: '基于 GPL-3.0 协议开源',
      copyright: 'Copyright © 2025-至今 轻语'
    }
  }
})
