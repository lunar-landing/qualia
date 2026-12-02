<script setup lang="ts">
import { ref, onMounted, watch, nextTick, computed } from 'vue'
import { useRoute } from 'vue-router'
import { useMarkdown } from '../composables/useMarkdown'

const route = useRoute()
const { parseMarkdown, extractHeadings } = useMarkdown()

const content = ref('')
const title = ref('')
const description = ref('')
const loading = ref(true)
const error = ref('')
const headings = ref<Array<{ level: number; text: string; id: string }>>([])
const activeHeading = ref('')
const isSidebarOpen = ref(false)
const isVisible = ref(false)

// Document navigation groups
interface DocItem {
  title: string
  description: string
  path: string
  file: string
  icon: string
  badge?: string
}

interface DocGroup {
  title: string
  zone?: string
  items: DocItem[]
}

const ZONE_CORE = 'QUALIA CORE · 框架教程'
const ZONE_PRODUCT = 'QUALIA CODE · 产品文档'

const docGroups: DocGroup[] = [
  {
    title: '入门指南',
    zone: ZONE_CORE,
    items: [
      { 
        title: '快速入门', 
        description: 'Qualia 框架架构与技术文档',
        path: '/docs/qualia-docs', 
        file: 'DOCS.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10.75 2.75a.75.75 0 00-1.5 0v8.614L6.295 8.235a.75.75 0 10-1.09 1.03l4.25 4.5a.75.75 0 001.09 0l4.25-4.5a.75.75 0 00-1.09-1.03l-2.955 3.129V2.75z"/><path d="M3.5 12.75a.75.75 0 00-1.5 0v2.5A2.75 2.75 0 004.75 18h10.5A2.75 2.75 0 0018 15.25v-2.5a.75.75 0 00-1.5 0v2.5c0 .69-.56 1.25-1.25 1.25H4.75c-.69 0-1.25-.56-1.25-1.25v-2.5z"/></svg>`,
        badge: '入门'
      },
      { 
        title: '更新日志', 
        description: '版本变更与更新记录',
        path: '/docs/changelog', 
        file: 'CHANGELOG.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10 2a6 6 0 00-6 6v3.586l-.707.707A1 1 0 004 14h12a1 1 0 00.707-1.707L16 11.586V8a6 6 0 00-6-6zM10 18a3 3 0 01-3-3h6a3 3 0 01-3 3z"/></svg>`
      }
    ]
  },
  {
    title: '核心功能',
    zone: ZONE_CORE,
    items: [
      { 
        title: '智能代理', 
        description: 'ReAct 模式与 Agent 执行引擎',
        path: '/docs/react-agent', 
        file: 'react-agent.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4.25 2A2.25 2.25 0 002 4.25v11.5A2.25 2.25 0 004.25 18h11.5A2.25 2.25 0 0018 15.75V4.25A2.25 2.25 0 0015.75 2H4.25zm4.03 6.28a.75.75 0 00-1.06-1.06L4.97 9.47a.75.75 0 000 1.06l2.25 2.25a.75.75 0 001.06-1.06L6.56 10l1.72-1.72zm4.5-1.06a.75.75 0 10-1.06 1.06L13.44 10l-1.72 1.72a.75.75 0 101.06 1.06l2.25-2.25a.75.75 0 000-1.06l-2.25-2.25z" clip-rule="evenodd"/></svg>`
      },
      { 
        title: '模型服务', 
        description: '多模型适配与统一接口',
        path: '/docs/multi-model', 
        file: 'multi-model.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M2 10a8 8 0 1116 0 8 8 0 01-16 0zm8-6a.75.75 0 01.75.75v4.5h4.5a.75.75 0 010 1.5h-4.5v4.5a.75.75 0 01-1.5 0v-4.5h-4.5a.75.75 0 010-1.5h4.5v-4.5A.75.75 0 0110 4z" clip-rule="evenodd"/></svg>`
      },
      { 
        title: '对话记忆', 
        description: '会话历史与上下文管理',
        path: '/docs/memory-management', 
        file: 'memory-management.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M5.5 3A2.5 2.5 0 003 5.5v2.879a2.5 2.5 0 00.732 1.767l7.5 7.5a2.5 2.5 0 003.536 0l2.878-2.878a2.5 2.5 0 000-3.536l-7.5-7.5A2.5 2.5 0 007.88 3H5.5zM6 7a1 1 0 100-2 1 1 0 000 2z"/></svg>`
      },
      { 
        title: '记忆压缩', 
        description: '上下文摘要压缩与优化',
        path: '/docs/context-compression', 
        file: 'context-compression.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 2a2 2 0 00-2 2v11a3 3 0 106 0V4a2 2 0 00-2-2H4zm1 14a1 1 0 100-2 1 1 0 000 2zm5-1.757l4.9-4.9a2 2 0 000-2.828L13.485 5.1a2 2 0 00-2.828 0L10 5.757v8.486zM16 18H9.071l6-6H16a2 2 0 012 2v2a2 2 0 01-2 2z" clip-rule="evenodd"/></svg>`
      },
      { 
        title: '工具系统', 
        description: 'FunctionTool 与参数声明',
        path: '/docs/function-tool', 
        file: 'function-tool.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M7.84 1.804A1 1 0 018.82 1h2.36a1 1 0 01.98.804l.331 1.652a6.993 6.993 0 011.929 1.115l1.598-.54a1 1 0 011.186.447l1.18 2.044a1 1 0 01-.205 1.251l-1.267 1.113a7.047 7.047 0 010 2.228l1.267 1.113a1 1 0 01.206 1.25l-1.18 2.045a1 1 0 01-1.187.447l-1.598-.54a6.993 6.993 0 01-1.929 1.115l-.33 1.652a1 1 0 01-.98.804H8.82a1 1 0 01-.98-.804l-.331-1.652a6.993 6.993 0 01-1.929-1.115l-1.598.54a1 1 0 01-1.186-.447l-1.18-2.044a1 1 0 01.205-1.251l1.267-1.114a7.05 7.05 0 010-2.227L1.821 7.773a1 1 0 01-.206-1.25l1.18-2.045a1 1 0 011.187-.447l1.598.54A6.993 6.993 0 017.51 3.456l.33-1.652zM10 13a3 3 0 100-6 3 3 0 000 6z" clip-rule="evenodd"/></svg>`
      },
      {
        title: '技能管理',
        description: 'Skill 编排与配置加载',
        path: '/docs/skill',
        file: 'skill.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M11.986 3H12a2 2 0 00-1.732 1l-.866.5A2 2 0 017.87 5.5l-.866.5A2 2 0 006 7.5V8a2 2 0 002 2h.5a2 2 0 002-2v-.5a.5.5 0 01.5-.5H12a2 2 0 002-2V4a2 2 0 00-2.014-1zM3.793 9.293a1 1 0 00-1.414 1.414l1.414-1.414zM5.5 12l-1.414 1.414a1 1 0 001.414 1.414L5.5 12zm3 3l-1.414 1.414a1 1 0 001.414 1.414L8.5 15zm3 3l-1.414 1.414a1 1 0 001.414 1.414L11.5 18zm3-3l1.414 1.414a1 1 0 01-1.414 1.414L14.5 15zm3-3l1.414 1.414a1 1 0 01-1.414 1.414L17.5 12zm-3-3l1.414-1.414a1 1 0 00-1.414-1.414L14.5 9z"/></svg>`
      },
      {
        title: '钩子事件',
        description: '扩展事件总线与拦截钩子',
        path: '/docs/hooks',
        file: 'hooks.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M11.3 1.046A1 1 0 0112 2v5h4a1 1 0 01.82 1.573l-7 10A1 1 0 018 18v-5H4a1 1 0 01-.82-1.573l7-10A1 1 0 0111.3 1.046zM9 3.553V12h3.645L8.22 16.447 13 9h-3.645L13 4.553 9 8V3.553z" clip-rule="evenodd"/></svg>`,
        badge: '扩展'
      },

      {
        title: '多智能体',
        description: '多智能体协作与任务分解',
        path: '/docs/multi-agent',
        file: 'multi-agent.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10 9a3 3 0 100-6 3 3 0 000 6zM6 8a2 2 0 11-4 0 2 2 0 014 0zM1.49 15.326a.78.78 0 01-.358-.442 3 3 0 013.005-4.39 3 3 0 014.39-3.005.78.78 0 01.826.47 1.96 1.96 0 002.456.884 1.96 1.96 0 012.214.974 1.96 1.96 0 00.884 2.456.78.78 0 01.47.826 3 3 0 01-4.39 3.005 3 3 0 01-3.005-4.39.78.78 0 01.442-.358z"/></svg>` 
      }
    ]
  },
  {
    title: 'MCP',
    zone: ZONE_CORE,
    items: [
      {
        title: 'MCP 客户端',
        description: '连接远程 MCP 服务器与工具调用',
        path: '/docs/mcp-client',
        file: 'mcp-client.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M2 10a8 8 0 1116 0 8 8 0 01-16 0zm8-6a.75.75 0 01.75.75v4.5h4.5a.75.75 0 010 1.5h-4.5v4.5a.75.75 0 01-1.5 0v-4.5h-4.5a.75.75 0 010-1.5h4.5v-4.5A.75.75 0 0110 4z" clip-rule="evenodd"/></svg>`
      },
      {
        title: 'MCP 服务端',
        description: '暴露本地工具为 MCP 服务',
        path: '/docs/mcp-server',
        file: 'mcp-server.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M2 4.25A2.25 2.25 0 014.25 2h11.5A2.25 2.25 0 0118 4.25v8.5A2.25 2.25 0 0115.75 15h-3.105a3.001 3.001 0 001.663-.996l.544-.544a.75.75 0 00-1.06-1.06l-.545.544A1.5 1.5 0 0110.645 13.5H9.354a1.5 1.5 0 01-1.473-1.118l-.545-.544a.75.75 0 10-1.06 1.06l.544.544A3.001 3.001 0 008.479 15H4.25A2.25 2.25 0 012 12.75v-8.5zm1.5 0a.75.75 0 01.75-.75h11.5a.75.75 0 01.75.75v8.5a.75.75 0 01-.75.75H4.25a.75.75 0 01-.75-.75v-8.5z" clip-rule="evenodd"/></svg>`
      }
    ]
  },
  {
    title: '文件工具',
    zone: ZONE_CORE,
    items: [
      { 
        title: 'Read', 
        description: '读取文件内容，支持指定行范围', 
        path: '/docs/read-tool', 
        file: 'read-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Write', 
        description: '写入文件内容，支持覆盖、追加和插入', 
        path: '/docs/write-tool', 
        file: 'write-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Edit', 
        description: '基于文本匹配替换文件内容', 
        path: '/docs/edit-tool', 
        file: 'edit-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Delete', 
        description: '删除工作区内的文件，变更可追溯', 
        path: '/docs/delete-tool', 
        file: 'delete-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Bash', 
        description: '执行系统命令，包括 git、npm 等', 
        path: '/docs/bash-tool', 
        file: 'bash-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Grep', 
        description: '搜索文件内容，支持正则表达式', 
        path: '/docs/grep-tool', 
        file: 'grep-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      },
      { 
        title: 'Glob', 
        description: '搜索文件路径，支持 glob 模式', 
        path: '/docs/glob-tool', 
        file: 'glob-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clip-rule="evenodd"/></svg>`, 
        badge: '文件' 
      }
    ]
  },
  {
    title: '网络工具',
    zone: ZONE_CORE,
    items: [
      { 
        title: 'WebFetch', 
        description: '网页内容抓取工具，获取在线文档和网页内容', 
        path: '/docs/web-fetch', 
        file: 'web-fetch.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4.25 2A2.25 2.25 0 002 4.25v11.5A2.25 2.25 0 004.25 18h11.5A2.25 2.25 0 0018 15.75V4.25A2.25 2.25 0 0015.75 2H4.25zm4.03 6.28a.75.75 0 00-1.06-1.06L4.97 9.47a.75.75 0 000 1.06l2.25 2.25a.75.75 0 001.06-1.06L6.56 10l1.72-1.72zm4.5-1.06a.75.75 0 10-1.06 1.06L13.44 10l-1.72 1.72a.75.75 0 101.06 1.06l2.25-2.25a.75.75 0 000-1.06l-2.25-2.25z" clip-rule="evenodd"/></svg>`, 
        badge: '网络' 
      },
      { 
        title: 'Http', 
        description: '通用 HTTP 请求工具', 
        path: '/docs/http-tool', 
        file: 'http-tool.md', 
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M4.25 2A2.25 2.25 0 002 4.25v2.5A2.25 2.25 0 004.25 9h2.5A2.25 2.25 0 009 6.75v-2.5A2.25 2.25 0 006.75 2h-2.5zm0 9A2.25 2.25 0 002 13.25v2.5A2.25 2.25 0 004.25 18h2.5A2.25 2.25 0 009 15.75v-2.5A2.25 2.25 0 006.75 11h-2.5zm9-9A2.25 2.25 0 0011 4.25v2.5A2.25 2.25 0 0013.25 9h2.5A2.25 2.25 0 0018 6.75v-2.5A2.25 2.25 0 0015.75 2h-2.5zm0 9A2.25 2.25 0 0011 13.25v2.5A2.25 2.25 0 0013.25 18h2.5A2.25 2.25 0 0018 15.75v-2.5A2.25 2.25 0 0015.75 11h-2.5z" clip-rule="evenodd"/></svg>`, 
        badge: '网络' 
      }
    ]
  },
  {
    title: '搜索工具',
    zone: ZONE_CORE,
    items: [
      { 
        title: 'BaiduSearch', 
        description: '基于百度搜索引擎的网络搜索工具',
        path: '/docs/baidu-search', 
        file: 'baidu-search.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/></svg>`,
        badge: '搜索'
      },
      { 
        title: 'BingSearch', 
        description: '基于必应搜索引擎的网络搜索工具',
        path: '/docs/bing-search', 
        file: 'bing-search.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/></svg>`,
        badge: '搜索'
      },
      { 
        title: 'GoogleSearch', 
        description: '基于 Google 搜索引擎的网络搜索工具',
        path: '/docs/google-search', 
        file: 'google-search.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/></svg>`,
        badge: '搜索'
      },
      { 
        title: 'DuckSearch', 
        description: '基于 DuckDuckGo 搜索引擎的网络搜索工具',
        path: '/docs/duckduckgo-search', 
        file: 'duckduckgo-search.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/></svg>`,
        badge: '搜索'
      },
      { 
        title: 'TavilySearch', 
        description: '基于 Tavily API 的网络搜索工具',
        path: '/docs/tavily-search', 
        file: 'tavily-search.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/></svg>`,
        badge: '搜索'
      }
    ]
  },
  {
    title: '资料检索',
    zone: ZONE_CORE,
    items: [
      { 
        title: 'Ragflow', 
        description: '基于 RAGFlow API 的知识库检索工具',
        path: '/docs/ragflow-tool', 
        file: 'ragflow-tool.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10.75 2.75a.75.75 0 00-1.5 0v8.614L6.295 8.235a.75.75 0 10-1.09 1.03l4.25 4.5a.75.75 0 001.09 0l4.25-4.5a.75.75 0 00-1.09-1.03l-2.955 3.129V2.75z"/><path d="M3.5 12.75a.75.75 0 00-1.5 0v2.5A2.75 2.75 0 004.75 18h10.5A2.75 2.75 0 0018 15.25v-2.5a.75.75 0 00-1.5 0v2.5c0 .69-.56 1.25-1.25 1.25H4.75c-.69 0-1.25-.56-1.25-1.25v-2.5z"/></svg>`,
        badge: '知识'
      }
    ]
  },
  {
    title: '更多内容',
    zone: ZONE_CORE,
    items: [
      { 
        title: '常见问题', 
        description: '使用指南与常见疑问',
        path: '/docs/faq', 
        file: 'FAQ.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zM8.94 6.94a.75.75 0 11-1.061-1.061 3 3 0 112.871 5.026v.345a.75.75 0 01-1.5 0v-.5c0-.72.57-1.172 1.081-1.287A1.5 1.5 0 108.94 6.94zM10 15a1 1 0 100-2 1 1 0 000 2z" clip-rule="evenodd"/></svg>`
      },
      { 
        title: '发展规划', 
        description: '项目改进与迭代计划',
        path: '/docs/roadmap', 
        file: 'ROAD_MAP.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm.75-11.25a.75.75 0 00-1.5 0v2.5h-2.5a.75.75 0 000 1.5h2.5v2.5a.75.75 0 001.5 0v-2.5h2.5a.75.75 0 000-1.5h-2.5v-2.5z" clip-rule="evenodd"/></svg>`
      },
    ]
  },
  {
    title: '快速开始',
    zone: ZONE_PRODUCT,
    items: [
      {
        title: '快速开始',
        description: 'Qualia Code 安装配置与四种形态启动',
        path: '/qc/docs/start',
        file: 'qc-start.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10.75 2.75a.75.75 0 00-1.5 0v8.614L6.295 8.235a.75.75 0 10-1.09 1.03l4.25 4.5a.75.75 0 001.09 0l4.25-4.5a.75.75 0 00-1.09-1.03l-2.955 3.129V2.75z"/><path d="M3.5 12.75a.75.75 0 00-1.5 0v2.5A2.75 2.75 0 004.75 18h10.5A2.75 2.75 0 0018 15.25v-2.5a.75.75 0 00-1.5 0v2.5c0 .69-.56 1.25-1.25 1.25H4.75c-.69 0-1.25-.56-1.25-1.25v-2.5z"/></svg>`,
        badge: '产品'
      },
      {
        title: '更新日志',
        description: 'Qualia Code 版本变更与更新记录',
        path: '/qc/docs/changelog',
        file: 'CHANGELOG.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path d="M10 2a6 6 0 00-6 6v3.586l-.707.707A1 1 0 004 14h12a1 1 0 00.707-1.707L16 11.586V8a6 6 0 00-6-6zM10 18a3 3 0 01-3-3h6a3 3 0 01-3 3z"/></svg>`
      }
    ]
  },
  {
    title: '使用指南',
    zone: ZONE_PRODUCT,
    items: [
      {
        title: 'Web界面',
        description: '三栏 Web IDE 与管理界面',
        path: '/qc/docs/web',
        file: 'qc-web.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M2 4.25A2.25 2.25 0 014.25 2h11.5A2.25 2.25 0 0118 4.25v8.5A2.25 2.25 0 0115.75 15h-3.105a3.001 3.001 0 001.663-.996l.544-.544a.75.75 0 00-1.06-1.06l-.545.544A1.5 1.5 0 0110.645 13.5H9.354a1.5 1.5 0 01-1.473-1.118l-.545-.544a.75.75 0 10-1.06 1.06l.544.544A3.001 3.001 0 008.479 15H4.25A2.25 2.25 0 012 12.75v-8.5zm1.5 0a.75.75 0 01.75-.75h11.5a.75.75 0 01.75.75v8.5a.75.75 0 01-.75.75H4.25a.75.75 0 01-.75-.75v-8.5z" clip-rule="evenodd"/></svg>`
      },
      {
        title: 'TUI终端',
        description: 'TUI 形态与斜杠命令',
        path: '/qc/docs/tui',
        file: 'tui.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M3.25 3A2.25 2.25 0 001 5.25v9.5A2.25 2.25 0 003.25 17h13.5A2.25 2.25 0 0019 14.75v-9.5A2.25 2.25 0 0016.75 3H3.25zm.97 3.72a.75.75 0 011.06 0l2.25 2.25a.75.75 0 010 1.06l-2.25 2.25a.75.75 0 11-1.06-1.06L6.94 10 4.22 7.28a.75.75 0 010-1.06zM9 8.25a.75.75 0 000 1.5h4a.75.75 0 000-1.5H9z" clip-rule="evenodd"/></svg>`
      },
      {
        title: 'CLI交互',
        description: '经典命令行 REPL',
        path: '/qc/docs/cli',
        file: 'qc-cli.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M6.28 5.22a.75.75 0 010 1.06L2.56 10l3.72 3.72a.75.75 0 11-1.06 1.06L.97 10.53a.75.75 0 010-1.06l4.25-4.25a.75.75 0 011.06 0zm7.44 0a.75.75 0 011.06 0l4.25 4.25a.75.75 0 010 1.06l-4.25 4.25a.75.75 0 11-1.06-1.06L17.44 10l-3.72-3.72a.75.75 0 010-1.06zM11.377 2.011a.75.75 0 01.612.867l-2 12a.75.75 0 01-1.478-.243l2-12a.75.75 0 01.866-.624z" clip-rule="evenodd"/></svg>`
      },
      {
        title: '桌面应用',
        description: '打包与桌面壳',
        path: '/qc/docs/desktop',
        file: 'qc-desktop.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M2 5.25c0-.966.784-1.75 1.75-1.75h12.5c.966 0 1.75.784 1.75 1.75v6.5a1.75 1.75 0 01-1.75 1.75H3.75A1.75 1.75 0 012 11.75v-6.5zm1.75-.25a.25.25 0 00-.25.25v6.5c0 .138.112.25.25.25h12.5a.25.25 0 00.25-.25v-6.5a.25.25 0 00-.25-.25H3.75zM3 15.25a.75.75 0 01.75-.75h12.5a.75.75 0 010 1.5H3.75a.75.75 0 01-.75-.75z" clip-rule="evenodd"/></svg>`
      }
    ]
  },
  {
    title: '配置参考',
    zone: ZONE_PRODUCT,
    items: [
      {
        title: '配置文件',
        description: 'config.json 与数据目录布局',
        path: '/qc/docs/config',
        file: 'qc-config.md',
        icon: `<svg viewBox="0 0 20 20" fill="currentColor"><path fill-rule="evenodd" d="M8.34 1.632A.75.75 0 018.988 1h2.024a.75.75 0 01.648.682l.18 1.834c.24.092.473.2.698.325l1.438-1.153a.75.75 0 01.99.073l1.43 1.43a.75.75 0 01.073.99l-1.153 1.437c.126.226.233.46.325.699l1.834.179a.75.75 0 01.682.648v2.024a.75.75 0 01-.682.648l-1.834.18a6.84 6.84 0 01-.325.698l1.153 1.438a.75.75 0 01-.073.99l-1.43 1.43a.75.75 0 01-.99.073l-1.437-1.153a6.847 6.847 0 01-.699.325l-.179 1.834a.75.75 0 01-.648.682H8.988a.75.75 0 01-.648-.682l-.18-1.834a6.846 6.846 0 01-.698-.325l-1.438 1.153a.75.75 0 01-.99-.073l-1.43-1.43a.75.75 0 01-.073-.99l1.153-1.437a6.846 6.846 0 01-.325-.698l-1.834-.18a.75.75 0 01-.682-.648V8.988a.75.75 0 01.682-.648l1.834-.18c.092-.24.2-.473.325-.698L3.427 6.025a.75.75 0 01.073-.99l1.43-1.43a.75.75 0 01.99-.073l1.437 1.153c.226-.126.46-.233.699-.325l.179-1.834zM10 12.5a2.5 2.5 0 100-5 2.5 2.5 0 000 5z" clip-rule="evenodd"/></svg>`
      }
    ]
  }
]

// 产品文档模式：/qc/docs/* 只显 QUALIA CODE 产品区；/docs/* 为框架教程区
const isQcDocs = computed(() => route.path.startsWith('/qc/docs'))
const activeGroups = computed(() =>
  isQcDocs.value
    ? docGroups.filter(group => group.zone === ZONE_PRODUCT)
    : docGroups.filter(group => group.zone !== ZONE_PRODUCT)
)

// Flatten all docs for prev/next navigation
const docNav = computed(() => activeGroups.value.flatMap(group => group.items))

// 分区渲染：zone 变化处注入分区标签（QUALIA CORE 框架教程 / QUALIA CODE 产品文档）
const renderGroups = computed(() => activeGroups.value.map((group, i) => ({
  ...group,
  zoneHeader: group.zone && (i === 0 || activeGroups.value[i - 1].zone !== group.zone) ? group.zone : ''
})))

const currentIndex = computed(() => docNav.value.findIndex(d => d.path === route.path || d.path === `/docs/${route.params.docId}`))
const prevDoc = computed(() => currentIndex.value > 0 ? docNav.value[currentIndex.value - 1] : null)
const nextDoc = computed(() => currentIndex.value < docNav.value.length - 1 ? docNav.value[currentIndex.value + 1] : null)

const loadDocument = async (docPath: string) => {
  loading.value = true
  error.value = ''
  headings.value = []
  
  try {
    const docItem = docNav.value.find(d => d.path === docPath)
    const mdFile = docItem?.file || 'DOCS.md'
    
    const base = import.meta.env.BASE_URL || '/'
    const response = await fetch(`${base}docs/${mdFile}`)
    
    if (!response.ok) {
      throw new Error(`无法加载文档: ${response.status}`)
    }
    
    const mdContent = await response.text()
    
    const parsed = parseMarkdown(mdContent)
    content.value = parsed.html
    // 优先使用菜单配置的 title 和 description
    title.value = docItem?.title || parsed.title || ''
    description.value = docItem?.description || ''
    
    headings.value = extractHeadings(mdContent)
    
    // Scroll to top
    window.scrollTo({ top: 0, behavior: 'smooth' })
    
    // Reset visibility for animation
    isVisible.value = false
    setTimeout(() => {
      isVisible.value = true
    }, 50)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载文档失败'
    console.error('加载文档失败:', err)
  } finally {
    loading.value = false
  }
}

const scrollToHeading = (id: string) => {
  const element = document.getElementById(id)
  if (element) {
    const offset = 80 // Account for sticky header
    const elementPosition = element.getBoundingClientRect().top
    const offsetPosition = elementPosition + window.pageYOffset - offset
    
    window.scrollTo({
      top: offsetPosition,
      behavior: 'smooth'
    })
    
    activeHeading.value = id
    isSidebarOpen.value = false
  }
}

// Watch for route changes
watch(
  () => route.path,
  (newPath) => {
    if (newPath.startsWith('/docs/') || newPath.startsWith('/qc/docs/')) {
      loadDocument(newPath)
    }
  },
  { immediate: true }
)

onMounted(() => {
  setTimeout(() => {
    isVisible.value = true
  }, 100)
  
  if (route.path.startsWith('/docs/') || route.path.startsWith('/qc/docs/')) {
    loadDocument(route.path)
  }
})
</script>

<template>
  <div class="doc-layout" :class="{ visible: isVisible }">
    <!-- Mobile Sidebar Toggle -->
    <button class="sidebar-toggle" @click="isSidebarOpen = !isSidebarOpen">
      <svg viewBox="0 0 20 20" fill="currentColor">
        <path fill-rule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zM2 10a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 10zm0 5.25a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75a.75.75 0 01-.75-.75z" clip-rule="evenodd"/>
      </svg>
      <span>目录</span>
    </button>

    <!-- Sidebar Overlay -->
    <Transition name="fade">
      <div 
        v-if="isSidebarOpen" 
        class="sidebar-overlay"
        @click="isSidebarOpen = false"
      ></div>
    </Transition>

    <!-- Sidebar -->
    <aside class="doc-sidebar" :class="{ open: isSidebarOpen }">
      <div class="sidebar-inner">

        
        <!-- Search Box -->
        <div class="sidebar-search">
          <svg viewBox="0 0 20 20" fill="currentColor">
            <path fill-rule="evenodd" d="M9 3.5a5.5 5.5 0 100 11 5.5 5.5 0 000-11zM2 9a7 7 0 1112.452 4.391l3.328 3.329a.75.75 0 11-1.06 1.06l-3.329-3.328A7 7 0 012 9z" clip-rule="evenodd"/>
          </svg>
          <input type="text" placeholder="搜索文档..." disabled>
        </div>

        <!-- Document Navigation -->
        <div class="sidebar-section">
          <h3 class="sidebar-title">
            <svg viewBox="0 0 20 20" fill="currentColor">
              <path d="M3 3.5A1.5 1.5 0 014.5 2h6.879a1.5 1.5 0 011.06.44l4.122 4.12A1.5 1.5 0 0117 7.622V16.5a1.5 1.5 0 01-1.5 1.5h-11A1.5 1.5 0 013 16.5v-13z"/>
            </svg>
            {{ isQcDocs ? 'qualia-code 文档' : '教程导航' }}
          </h3>
          <div v-for="group in renderGroups" :key="group.title" class="sidebar-group">
            <div v-if="group.zoneHeader" class="zone-tag">{{ group.zoneHeader }}</div>
            <div class="group-title">{{ group.title }}</div>
            <nav class="sidebar-nav">
              <router-link 
                v-for="doc in group.items" 
                :key="doc.path"
                :to="doc.path" 
                class="sidebar-link"
                :class="{ active: route.path === doc.path }"
                @click="isSidebarOpen = false"
              >
                <span class="link-icon" v-html="doc.icon"></span>
                <span class="link-text">{{ doc.title }}</span>
                <span v-if="doc.badge" class="link-badge">{{ doc.badge }}</span>
              </router-link>
            </nav>
          </div>
        </div>
      </div>
    </aside>

    <!-- Document Content -->
    <div class="doc-wrapper">
      <div class="doc-main">
        <!-- Loading State -->
        <div v-if="loading" class="doc-state">
        <div class="loading-spinner">
          <div class="spinner"></div>
        </div>
        <p class="state-text">正在加载文档...</p>
      </div>
      
      <!-- Error State -->
      <div v-else-if="error" class="doc-state">
        <div class="error-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M12 9v3.75m-9.303 3.376c-.866 1.5.217 3.374 1.948 3.374h14.71c1.73 0 2.813-1.874 1.948-3.374L13.949 3.378c-.866-1.5-3.032-1.5-3.898 0L2.697 16.126zM12 15.75h.007v.008H12v-.008z"/>
          </svg>
        </div>
        <h3 class="state-title">加载失败</h3>
        <p class="state-text">{{ error }}</p>
        <button @click="loadDocument(route.path)" class="retry-btn">
          <svg viewBox="0 0 20 20" fill="currentColor">
            <path fill-rule="evenodd" d="M15.312 11.424a5.5 5.5 0 01-9.201 2.466l-.312-.311h2.433a.75.75 0 000-1.5H4.598a.75.75 0 00-.75.75v3.634a.75.75 0 001.5 0v-2.033l.312.311a7 7 0 0011.712-3.138.75.75 0 00-1.449-.39zm-11.23-3.047a.75.75 0 01.564-.89 7 7 0 0111.712 3.138.75.75 0 01-1.449.39 5.5 5.5 0 00-9.201-2.466l-.312.311V5.798a.75.75 0 00-1.5 0v3.634a.75.75 0 00.75.75h3.634a.75.75 0 000-1.5H6.534l.312-.311a.75.75 0 00-.326-1.213z" clip-rule="evenodd"/>
          </svg>
          重试
        </button>
      </div>
      
      <!-- Content -->
      <div v-else class="doc-content">
        <!-- Breadcrumb -->
        <nav class="doc-breadcrumb">
          <router-link to="/" class="breadcrumb-link">
            <svg viewBox="0 0 20 20" fill="currentColor">
              <path fill-rule="evenodd" d="M9.293 2.293a1 1 0 011.414 0l7 7A1 1 0 0117 11h-1v6a1 1 0 01-1 1h-2a1 1 0 01-1-1v-3a1 1 0 00-1-1H9a1 1 0 00-1 1v3a1 1 0 01-1 1H5a1 1 0 01-1-1v-6H3a1 1 0 01-.707-1.707l7-7z" clip-rule="evenodd"/>
            </svg>
            首页
          </router-link>
          <span class="breadcrumb-separator">
            <svg viewBox="0 0 20 20" fill="currentColor">
              <path fill-rule="evenodd" d="M7.21 14.77a.75.75 0 01.02-1.06L11.168 10 7.23 6.29a.75.75 0 111.04-1.08l4.5 4.25a.75.75 0 010 1.08l-4.5 4.25a.75.75 0 01-1.06-.02z" clip-rule="evenodd"/>
            </svg>
          </span>
          <span class="breadcrumb-current">{{ isQcDocs ? 'qualia-code 文档' : '教程' }}</span>
        </nav>

        <!-- Document Header -->
        <header class="doc-header">
          <h1>{{ title }}</h1>
          <p v-if="description" class="doc-description">{{ description }}</p>
          <div class="doc-meta">
            <span class="meta-item">
              <svg viewBox="0 0 20 20" fill="currentColor">
                <path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm.75-12.25a.75.75 0 00-1.5 0v4.59L7.3 7.24a.75.75 0 00-1.1 1.02l3.25 3.5a.75.75 0 001.1 0l3.25-3.5a.75.75 0 00-1.1-1.02l-1.95 2.1V5.75z" clip-rule="evenodd"/>
              </svg>
              最后更新: 2026-12
            </span>
          </div>
        </header>
        
        <!-- Markdown Body -->
        <article class="markdown-body" v-html="content"></article>

        <!-- Page Footer -->
        <footer class="doc-footer">
          <div class="footer-feedback">
            <p>这篇文档对您有帮助吗？</p>
            <div class="feedback-buttons">
              <button class="feedback-btn">
                <svg viewBox="0 0 20 20" fill="currentColor">
                  <path d="M1 8.74c0 .983.713 1.825 1.674 1.947.797.103 1.532.244 2.227.425.468.121.843.458.997.92.155.463.076.993-.22 1.372-.295.379-.726.594-1.176.594H3.5a.5.5 0 000 1h1.004c.69 0 1.342-.283 1.797-.783.453-.498.73-1.15.794-1.842A5.995 5.995 0 009 8.74V4a1 1 0 00-1-1H5.5a1 1 0 00-.894.553L3.22 4.22a.5.5 0 00.024.048L5.5 7H4a1 1 0 00-1 1v.74z"/>
                  <path d="M13 8.74c0 .983.713 1.825 1.674 1.947.797.103 1.532.244 2.227.425.468.121.843.458.997.92.155.463.076.993-.22 1.372-.295.379-.726.594-1.176.594h-1.004a.5.5 0 000 1h1.004c.69 0 1.342-.283 1.797-.783.453-.498.73-1.15.794-1.842A5.995 5.995 0 0017 8.74V4a1 1 0 00-1-1h-2.5a1 1 0 00-.894.553L12.22 4.22a.5.5 0 00.024.048L14.5 7H13a1 1 0 00-1 1v.74z"/>
                </svg>
                有帮助
              </button>
              <button class="feedback-btn">
                <svg viewBox="0 0 20 20" fill="currentColor">
                  <path d="M19 11.24c0 .983-.713 1.825-1.674 1.947-.797.103-1.532.244-2.227.425-.468.121-.843.458-.997.92-.155.463-.076.993.22 1.372.295.379.726.594 1.176.594H16.5a.5.5 0 010 1h-1.004c-.69 0-1.342-.283-1.797-.783a2.501 2.501 0 01-.794-1.842A5.995 5.995 0 0111 11.24V16a1 1 0 01-1 1H7.5a1 1 0 01-.894-.553l-.386-.773a.5.5 0 01.024-.048L8.5 13H7a1 1 0 01-1-1v-.74z"/>
                  <path d="M7 11.24c0 .983-.713 1.825-1.674 1.947-.797.103-1.532.244-2.227.425-.468.121-.843.458-.997.92-.155.463-.076.993.22 1.372.295.379.726.594 1.176.594H4.5a.5.5 0 010 1H3.496c-.69 0-1.342-.283-1.797-.783a2.501 2.501 0 01-.794-1.842A5.995 5.995 0 011 11.24V16a1 1 0 01-1 1h-2.5a1 1 0 01-.894-.553l-.386-.773a.5.5 0 01.024-.048L-1.5 13H-3a1 1 0 01-1-1v-.74z"/>
                </svg>
                需要改进
              </button>
            </div>
          </div>
          
          <div class="footer-nav">
            <router-link 
              v-if="prevDoc"
              :to="prevDoc.path"
              class="footer-link prev"
            >
              <svg viewBox="0 0 20 20" fill="currentColor">
                <path fill-rule="evenodd" d="M12.79 5.23a.75.75 0 01-.02 1.06L8.832 10l3.938 3.71a.75.75 0 11-1.04 1.08l-4.5-4.25a.75.75 0 010-1.08l4.5-4.25a.75.75 0 011.06.02z" clip-rule="evenodd"/>
              </svg>
              <div class="footer-link-content">
                <span class="footer-link-label">上一篇</span>
                <span class="footer-link-title">{{ prevDoc.title }}</span>
              </div>
            </router-link>
            <div v-else></div>
            <router-link 
              v-if="nextDoc"
              :to="nextDoc.path"
              class="footer-link next"
            >
              <div class="footer-link-content">
                <span class="footer-link-label">下一篇</span>
                <span class="footer-link-title">{{ nextDoc.title }}</span>
              </div>
              <svg viewBox="0 0 20 20" fill="currentColor">
                <path fill-rule="evenodd" d="M7.21 14.77a.75.75 0 01.02-1.06L11.168 10 7.23 6.29a.75.75 0 111.04-1.08l4.5 4.25a.75.75 0 010 1.08l-4.5 4.25a.75.75 0 01-1.06-.02z" clip-rule="evenodd"/>
              </svg>
            </router-link>
            <div v-else></div>
          </div>
        </footer>
      </div>
      </div>
      </div>

      <!-- Right Sidebar TOC -->
      <aside v-if="headings.length > 0" class="doc-toc">
        <div class="toc-inner">
          <h3 class="toc-title">
            <svg viewBox="0 0 20 20" fill="currentColor">
              <path fill-rule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zm7 10.5a.75.75 0 01.75-.75h7.5a.75.75 0 010 1.5h-7.5a.75.75 0 01-.75-.75zM2 10a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 10z" clip-rule="evenodd"/>
            </svg>
            本页目录
          </h3>
          <nav class="toc-nav">
            <a 
              v-for="heading in headings" 
              :key="heading.id"
              :href="`#${heading.id}`" 
              class="toc-link"
              :class="[`toc-level-${heading.level}`, { active: activeHeading === heading.id }]"
              @click.prevent="scrollToHeading(heading.id)"
            >
              <span class="toc-indicator"></span>
              <span>{{ heading.text }}</span>
            </a>
          </nav>
        </div>
      </aside>
  </div>
</template>

<style scoped>
/* ===== DocView · tmux 三分屏 ===== */
.doc-layout {
  padding: 4px 16px 24px;
  display: grid;
  grid-template-columns: 218px minmax(0, 1fr) 188px;
  gap: 4px;
  align-items: start;
  opacity: 1;
}

@media (max-width: 900px) {
  .doc-layout { grid-template-columns: minmax(0, 1fr); }
}

/* ===== 通用窗格 ===== */
.doc-sidebar,
.doc-wrapper,
.doc-toc {
  position: relative;
  background: var(--bg-pane);
  border: 1px solid var(--line);
}

/* 窗格标签（0:index / 1:doc / 2:toc） */
.doc-sidebar::before,
.doc-wrapper::before,
.doc-toc::before {
  position: absolute;
  top: -1px;
  left: -1px;
  z-index: 2;
  font-family: var(--font-mono);
  font-size: 11px;
  line-height: 1;
  color: var(--pane-label);
  background: var(--line);
  padding: 4px 12px;
  white-space: nowrap;
}

.doc-sidebar::before { content: '0:index'; }
.doc-wrapper::before { content: '1:doc'; }
.doc-toc::before { content: '2:toc'; }

/* ===== 左侧章节窗格 ===== */
.doc-sidebar {
  position: sticky;
  top: calc(var(--topbar-h) + 4px);
  max-height: calc(100vh - var(--topbar-h) - var(--statusbar-h) - 16px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.sidebar-inner { padding: 40px 0 20px; }

.sidebar-search {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 14px 20px;
  padding: 7px 12px;
  border: 1px solid var(--line-soft);
  background: var(--bg-deep);
  color: var(--ink-dim);
  font-family: var(--font-mono);
  font-size: 12px;
}

.sidebar-search svg { width: 13px; height: 13px; flex-shrink: 0; }

.sidebar-search input {
  border: 0;
  background: transparent;
  color: var(--ink);
  font-family: var(--font-mono);
  font-size: 12px;
  outline: none;
  width: 100%;
}

.sidebar-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-dim);
  letter-spacing: 0.16em;
  padding: 12px 16px 8px;
}

.sidebar-title svg { width: 12px; height: 12px; }

.sidebar-group { margin-bottom: 4px; }

.zone-tag {
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--green);
  padding: 16px 16px 0;
  white-space: nowrap;
}
.sidebar-group:first-child .zone-tag {
  padding-top: 4px;
}
.group-title {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--ink-dim);
  letter-spacing: 0.16em;
  padding: 10px 16px 6px;
}

.sidebar-nav { display: block; }

.sidebar-link {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--ink-dim);
  padding: 6px 16px;
  transition: color 0.15s ease, background-color 0.15s ease;
}

.sidebar-link:hover { color: var(--ink-hi); }

.sidebar-link.active {
  color: var(--green);
  background: var(--win-active-bg);
}

.link-icon { display: inline-flex; }
.link-icon :deep(svg) { width: 12px; height: 12px; }

.link-text { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; }

.link-badge {
  font-family: var(--font-mono);
  font-size: 10px;
  color: var(--green);
  border: 1px solid var(--line-soft);
  padding: 0 5px;
}

/* ===== 中央正文窗格 ===== */
.doc-wrapper { min-width: 0; }

.doc-main { padding: 42px 46px 40px; }

.doc-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-dim);
  letter-spacing: 0.1em;
  margin-bottom: 18px;
}

.breadcrumb-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-dim);
}

.breadcrumb-link:hover { color: var(--green); }
.breadcrumb-link svg { width: 12px; height: 12px; }
.breadcrumb-separator { display: inline-flex; }
.breadcrumb-separator svg { width: 11px; height: 11px; }
.breadcrumb-current { color: var(--ink); }

.doc-header h1 {
  font-family: var(--font-mono);
  font-size: 30px;
  font-weight: 700;
  color: var(--ink-hi);
  letter-spacing: -0.01em;
  margin: 0 0 8px;
}

.doc-description {
  color: var(--ink-dim);
  font-size: 13.5px;
  margin-bottom: 6px;
}

.doc-meta {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-dim);
  margin-bottom: 10px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.meta-item svg { width: 12px; height: 12px; }

/* ===== markdown 正文（tmux 风格排版） ===== */
.markdown-body { color: var(--ink-body); font-size: 14px; }

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  font-family: var(--font-mono);
  color: var(--ink-hi);
  font-weight: 700;
}

.markdown-body :deep(h2) {
  font-size: 17px;
  margin: 38px 0 14px;
  padding-top: 20px;
  border-top: 1px solid var(--line-soft);
}

.markdown-body :deep(h2)::before {
  content: '## ';
  color: var(--ink-dim);
  font-weight: 400;
}

.markdown-body :deep(h3) { font-size: 15px; margin: 26px 0 10px; }

.markdown-body :deep(p) { margin-bottom: 12px; }

.markdown-body :deep(a) {
  color: var(--green);
  text-decoration: underline;
  text-decoration-color: rgba(74, 222, 128, 0.35);
  text-underline-offset: 3px;
}

.markdown-body :deep(a:hover) { color: var(--green-soft); }

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 0 0 14px 18px;
  padding: 0;
}

.markdown-body :deep(li) { margin: 4px 0; }

.markdown-body :deep(code) {
  font-family: var(--font-mono);
  font-size: 12.5px;
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 1px 6px;
  color: var(--green-soft);
}

.markdown-body :deep(pre) {
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 14px 18px;
  overflow-x: auto;
  margin: 0 0 16px;
  line-height: 1.85;
}

.markdown-body :deep(pre code) {
  background: transparent;
  border: 0;
  padding: 0;
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--ink-body);
  white-space: pre;
}

.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  margin-bottom: 16px;
}

.markdown-body :deep(th) {
  font-family: var(--font-mono);
  font-size: 11.5px;
  font-weight: 500;
  color: var(--ink-dim);
  text-align: left;
  padding: 8px 12px;
  border-bottom: 1px solid var(--line);
  letter-spacing: 0.1em;
}

.markdown-body :deep(td) {
  padding: 9px 12px;
  border-bottom: 1px solid var(--line-soft);
  color: var(--ink-body);
  word-break: keep-all;
}

.markdown-body :deep(tr:hover td) { background: #0c110d; }

.markdown-body :deep(blockquote) {
  margin: 0 0 14px;
  padding: 10px 16px;
  border-left: 2px solid var(--green);
  background: var(--bg-deep);
  color: var(--ink);
}

.markdown-body :deep(img) {
  max-width: 100%;
  border: 1px solid var(--line-soft);
  margin: 6px 0 16px;
}

.markdown-body :deep(hr) {
  border: 0;
  border-top: 1px solid var(--line-soft);
  margin: 26px 0;
}

/* ===== 文档页脚（反馈 + 上一篇/下一篇） ===== */
.doc-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
  border-top: 1px solid var(--line-soft);
  margin-top: 42px;
  padding-top: 18px;
}

.footer-feedback {
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
}

.feedback-buttons { display: flex; gap: 8px; }

.feedback-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--ink-dim);
  border: 1px solid var(--line-soft);
  padding: 5px 12px;
  transition: color 0.15s ease, border-color 0.15s ease;
}

.feedback-btn:hover { color: var(--green); border-color: #2e4636; }
.feedback-btn svg { width: 13px; height: 13px; }

.footer-nav {
  display: flex;
  justify-content: space-between;
  flex: 1;
  gap: 12px;
}

.footer-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
  transition: color 0.15s ease;
}

.footer-link:hover { color: var(--green); }
.footer-link svg { width: 13px; height: 13px; }

.footer-link-content { display: flex; flex-direction: column; }
.footer-link-label { color: var(--ink-dim); font-size: 10.5px; letter-spacing: 0.1em; }
.footer-link.next .footer-link-content { align-items: flex-end; }
.footer-link-title { color: var(--ink); }

/* ===== 右侧 TOC 窗格 ===== */
.doc-toc {
  position: sticky;
  top: calc(var(--topbar-h) + 4px);
  max-height: calc(100vh - var(--topbar-h) - var(--statusbar-h) - 16px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.toc-inner { padding: 40px 0 20px; }

.toc-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-dim);
  letter-spacing: 0.16em;
  padding: 0 16px 12px;
}

.toc-title svg { width: 12px; height: 12px; }

.toc-nav { display: block; }

.toc-link {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
  padding: 4px 16px;
  transition: color 0.15s ease;
}

.toc-link:hover { color: var(--ink-hi); }

.toc-link.active { color: var(--green); }

.toc-indicator { width: 0; height: 0; }

.toc-link.active .toc-indicator {
  width: 4px;
  height: 4px;
  border-radius: 0;
  background: var(--green);
}

.toc-level-3 { padding-left: 28px; }
.toc-level-4 { padding-left: 40px; }

/* ===== 加载/错误态 ===== */
.doc-state { padding: 60px 30px; text-align: center; }

.loading-spinner { display: flex; justify-content: center; margin-bottom: 14px; }

.spinner {
  width: 26px;
  height: 26px;
  border: 2px solid var(--line-soft);
  border-top-color: var(--green);
  border-radius: 50%;
  animation: doc-spin 0.8s linear infinite;
}

@keyframes doc-spin { to { transform: rotate(360deg); } }

.state-text { color: var(--ink-dim); font-size: 13px; font-family: var(--font-mono); }
.state-title { font-family: var(--font-mono); color: var(--ink-hi); margin-bottom: 8px; }

.error-icon { color: var(--ink-dim); margin-bottom: 10px; }
.error-icon svg { width: 30px; height: 30px; }

.retry-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding: 8px 18px;
  font-size: 12.5px;
  color: var(--bar-ink);
  border: 1px solid var(--line-soft);
  transition: color 0.15s ease, border-color 0.15s ease;
}

.retry-btn:hover { color: var(--ink-hi); border-color: #2e4636; }
.retry-btn svg { width: 13px; height: 13px; }

/* ===== 移动端 ===== */
.sidebar-toggle {
  display: none;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--bar-ink);
  background: var(--bar-bg);
  padding: 8px 14px;
  margin: 4px 16px 0;
}

.sidebar-toggle svg { width: 14px; height: 14px; }

.sidebar-overlay {
  display: none;
}

@media (max-width: 900px) {
  .doc-layout { grid-template-columns: minmax(0, 1fr); padding-top: 4px; }

  .sidebar-toggle { display: inline-flex; }

  .doc-sidebar {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    z-index: 60;
    width: 250px;
    max-height: none;
    transform: translateX(-100%);
    transition: transform 0.2s ease;
  }

  .doc-sidebar.open { transform: translateX(0); }

  .sidebar-overlay {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 55;
    background: rgba(0, 0, 0, 0.5);
  }

  .doc-toc { display: none; }

  .doc-main { padding: 34px 24px 30px; }
}
</style>
