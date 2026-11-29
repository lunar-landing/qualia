export const version = '0.2.0'

/* 项目仓库地址：部署前填入实际 URL，页面上的「源码」入口会自动显示 */
export const repoUrl = ''

/* 顶部窗口标签导航（tmux win 风格） */
export const navWindows = [
  { id: 'top', label: '0:home' },
  { id: 'features', label: '1:features' },
  { id: 'forms', label: '2:forms' },
  { id: 'preview', label: '3:preview' },
  { id: 'quickstart', label: '4:quickstart' },
  { id: 'privacy', label: '5:local-first' },
]

export interface Feature {
  icon: string
  no: string
  title: string
  desc: string
  tag: string
}

export const features: Feature[] = [
  {
    icon: 'flow',
    no: '01',
    title: '对话式 Agent 工作流',
    desc: '自然语言需求自动拆解为工具调用，执行步骤以可展开卡片呈现，全程可追溯。',
    tag: 'TRACEABLE',
  },
  {
    icon: 'diff',
    no: '02',
    title: '沙箱工作区',
    desc: '文件树浏览、变更 Diff 审查与一键还原、内置浏览器即时预览，改了什么、影响在哪，一目了然。',
    tag: 'REVIEWABLE',
  },
  {
    icon: 'book',
    no: '03',
    title: '长期协作伙伴',
    desc: '资料中心（可检索、可引用的知识库）、技能管理与技能市场、cron 定时任务——越用越懂你。',
    tag: 'PERSISTENT',
  },
  {
    icon: 'layers',
    no: '04',
    title: '多形态一体',
    desc: '一份构建产出 Web、CLI、桌面三种用法，共享同一后端，配置与会话全部落在本地。',
    tag: 'UNIFIED',
  },
]

export interface Form {
  id: string
  win: string
  tab: string
  icon: string
  title: string
  desc: string
  cmd: string
  points: string[]
}

export const forms: Form[] = [
  {
    id: 'desktop',
    win: '0:desktop',
    tab: '桌面',
    icon: 'package',
    title: '免安装的桌面应用',
    desc: 'SWT 原生外壳 + 系统 WebView，jpackage 打出免安装 app-image，解压即用，整个目录可 zip 分发。',
    cmd: '.\\qualia-code-desktop\\packaging\\package-win.ps1\n# 产物: qualia-code-desktop/target/dist/Qualia Code.exe',
    points: ['Windows / macOS 双平台', '无安装器，双击启动', '与 Web / CLI 共享本地配置'],
  },
  {
    id: 'web',
    win: '1:web',
    tab: 'Web',
    icon: 'monitor',
    title: '浏览器中的三栏工作台',
    desc: '侧栏会话、对话区与沙箱面板并排，预览与审查不用切换窗口，日间 / 夜间主题随你切换。',
    cmd: 'java -jar qualia-code/target/qualia-code-0.2.0.jar -p 9090\n# 打开 http://localhost:9090',
    points: ['文件树 + Diff 审查 + 内置浏览器', '完整功能面板与主题切换', '局域网内多人可用'],
  },
  {
    id: 'cli',
    win: '2:cli',
    tab: 'CLI',
    icon: 'terminal',
    title: '终端里的完整 Agent',
    desc: '交互式对话跑在命令行，适合脚本化流程与远程 SSH 场景，能力与图形界面完全一致。',
    cmd: 'java -jar qualia-code/target/qualia-code-0.2.0.jar --cli -w ./my-project',
    points: ['交互式对话与工具调用', '脚本化、SSH 友好', '同一会话可切换 Web 继续'],
  },
]

export interface Preview {
  id: string
  tab: string
  caption: string
  light: string
  dark: string
}

export const previews: Preview[] = [
  {
    id: 'workspace',
    tab: '沙箱工作区',
    caption: '文件树、变更 Diff 审查与内置浏览器，改了什么一目了然',
    light: 'screenshots/workspace-light.png',
    dark: 'screenshots/workspace-dark.png',
  },
  {
    id: 'schedules',
    tab: '定时任务',
    caption: '按 cron 周期自动执行的任务中心',
    light: 'screenshots/schedules-light.png',
    dark: 'screenshots/schedules-dark.png',
  },
  {
    id: 'materials',
    tab: '资料中心',
    caption: '会话可检索、可引用的知识库',
    light: 'screenshots/materials-light.png',
    dark: 'screenshots/materials-dark.png',
  },
  {
    id: 'skills',
    tab: '技能管理',
    caption: '已安装技能与技能市场，按需扩展专业能力',
    light: 'screenshots/skills-light.png',
    dark: 'screenshots/skills-dark.png',
  },
]

export interface Step {
  title: string
  note: string
  code: string
}

export const steps: Step[] = [
  {
    title: '准备环境',
    note: '需要 JDK 17+ 与 Maven 3.8+',
    code: 'java -version\nmvn -v',
  },
  {
    title: '构建',
    note: '全量构建（含前端）；只改后端时可加 -Dskip.npm=true 跳过前端提速',
    code: 'mvn clean package -DskipTests\n# 产物: qualia-code/target/qualia-code-0.2.0.jar',
  },
  {
    title: '初始化配置',
    note: '写入模型 API Key 等配置，保存在 ~/.qualia/code/config.json',
    code: 'java -jar qualia-code/target/qualia-code-0.2.0.jar init',
  },
  {
    title: '选择形态启动',
    note: 'Web 默认监听 9090；--cli 进入终端交互；桌面版执行打包脚本',
    code: '# Web\njava -jar qualia-code/target/qualia-code-0.2.0.jar\n\n# CLI\njava -jar qualia-code/target/qualia-code-0.2.0.jar --cli -w /path/to/project\n\n# 桌面\n./qualia-code-desktop/packaging/package-win.ps1',
  },
]
