<div align="center">

# Qualia Code

**开源、本地运行的 AI 编码助手**

用自然语言描述需求，它会拆解任务、调用工具、审查变更，把整个工作流跑在你自己的机器上。

![version](https://img.shields.io/badge/version-0.2.0-blue) ![JDK](https://img.shields.io/badge/JDK-17%2B-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.8-brightgreen) ![Vue](https://img.shields.io/badge/Vue-3-42b883) ![license](https://img.shields.io/badge/license-MIT-green)

[简介](#-项目简介) | [核心特性](#-核心特性) | [功能预览](#-功能预览) | [快速开始](#-快速开始) | [架构](#-架构) | [Roadmap](#-roadmap) | [参与贡献](#-参与贡献)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/hero-dark.png">
  <img src="docs/images/hero-light.png" alt="Qualia Code 预览" width="960">
</picture>

## 🌟 项目简介

Qualia Code 是一个**不依赖云端账号、不上传数据**的 AI 编码助手。一次构建产出 **serve（Web 界面）/ TUI / CLI / 桌面**四种形态，共享同一 serve 常驻服务与本地配置；对话、会话、记忆、知识库全部落在 `~/.qualia/code/`，纯本地存储。

- 🎈 **数据不出本机** —— 配置、会话、记忆与知识库均在本地文件系统，无云端账号依赖。
- 🎈 **模型自由接入** —— 内置 DashScope / OpenAI / DeepSeek / 智谱 / MiMo 等 OpenAI 兼容协议适配，支持自定义 baseUrl，可对接任意兼容服务。
- 🎈 **能力可扩展** —— 内置工具 + 技能市场 + MCP 服务器接入三层扩展。
- 🎈 **四形态一体** —— serve（Web 界面）、TUI 终端、CLI REPL、桌面应用共用一份构建产物与配置，会话与记忆四端互通。

## 🌈 核心特性

| | |
|---|---|
| 🤖 **对话式 Agent 工作流** | 自然语言需求自动拆解为工具调用，执行步骤以可展开卡片呈现，全程可追溯 |
| 🗂️ **沙箱工作区** | 文件树浏览、变更 Diff 审查与一键还原、内置浏览器即时预览 |
| 📚 **资料中心** | 本地知识库：建库、检索、读取、编辑，会话中可引用 |
| 🧠 **长期记忆** | 跨会话记忆，可保存、更新、列举、遗忘 |
| 🔌 **MCP 扩展** | 接入外部 MCP 服务器，支持 `streamable-http` / `http-sse` / `stdio` 三种传输 |
| 🛠️ **技能系统** | 按需安装专业技能，内置技能市场 |
| ⏰ **定时任务** | 按 cron 周期自动执行的任务中心 |
| 🔒 **本地优先** | 配置与会话全部落在 `~/.qualia/code/`，不上传任何数据 |

## 🎮 功能预览

<table>
  <thead>
    <tr>
      <th align="center">☀️ 日间主题</th>
      <th align="center">🌙 夜间主题</th>
    </tr>
  </thead>
  <tbody>
    <tr><td colspan="2"><b>欢迎页与三栏布局</b> —— 侧栏、对话区与沙箱面板一览</td></tr>
    <tr>
      <td><img src="docs/images/welcome-light.png" alt="欢迎页（日间）" width="520"></td>
      <td><img src="docs/images/welcome-dark.png" alt="欢迎页（夜间）" width="520"></td>
    </tr>
    <tr><td colspan="2"><b>沙箱工作区</b> —— 文件树、变更审查与内置浏览器</td></tr>
    <tr>
      <td><img src="docs/images/workspace-light.png" alt="沙箱工作区（日间）" width="520"></td>
      <td><img src="docs/images/workspace-dark.png" alt="沙箱工作区（夜间）" width="520"></td>
    </tr>
    <tr><td colspan="2"><b>定时任务</b> —— 按 cron 周期自动执行的任务中心</td></tr>
    <tr>
      <td><img src="docs/images/schedules-light.png" alt="定时任务（日间）" width="520"></td>
      <td><img src="docs/images/schedules-dark.png" alt="定时任务（夜间）" width="520"></td>
    </tr>
    <tr><td colspan="2"><b>资料中心</b> —— 会话可检索、可引用的知识库</td></tr>
    <tr>
      <td><img src="docs/images/materials-light.png" alt="资料中心（日间）" width="520"></td>
      <td><img src="docs/images/materials-dark.png" alt="资料中心（夜间）" width="520"></td>
    </tr>
    <tr><td colspan="2"><b>技能管理</b> —— 已安装技能与技能市场</td></tr>
    <tr>
      <td><img src="docs/images/skills-light.png" alt="技能管理（日间）" width="520"></td>
      <td><img src="docs/images/skills-dark.png" alt="技能管理（夜间）" width="520"></td>
    </tr>
  </tbody>
</table>

## 🚀 快速开始

### 环境要求

- JDK 17+（桌面打包需完整 JDK，含 `jpackage`）
- Maven 3.8+
- Node.js **无需安装**：前端由 `frontend-maven-plugin` 自动下载并构建

### 1. 配置模型

首次运行执行初始化，按提示选择模型厂商并填入 API Key：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar init
```

配置生成在 `~/.qualia/code/config.json`，API Key 支持 `${ENV_VAR}` 环境变量注入：

```json
{
  "defaultModel": "dashscope-qwen",
  "models": [
    {
      "name": "dashscope-qwen",
      "provider": "dashscope",
      "apiKey": "${DASHSCOPE_API_KEY}",
      "model": "qwen-max",
      "baseUrl": "https://dashscope.aliyuncs.com/api/v1",
      "enabled": true,
      "type": "chat"
    }
  ],
  "mcpServers": []
}
```

`mcpServers` 可接入外部 MCP 服务器（如 RAGFlow 知识库检索），供 Agent 在会话中调用。

### 2. 构建

```bash
# 全量构建（含前端）
mvn clean package -DskipTests

# 跳过前端构建，只重打 Java（改后端代码时用，快）
mvn clean package -DskipTests -Dskip.npm=true -Dskip.installnodenpm=true
```

产物：

| 文件 | 说明 |
|---|---|
| `qualia-code/target/qualia-code-<version>.jar` | Web + CLI 可执行 uber-jar（含前端静态资源） |
| `qualia-code-desktop/target/qualia-code-desktop-<version>.jar` | 桌面壳可执行 uber-jar |

> 版本由根 POM 的 `<revision>` 统一管理，升版只改一处，桌面安装包版本号也跟随。

### 3. 运行

```bash
# Web 模式（默认，http://localhost:9090）
java -jar qualia-code/target/qualia-code-0.2.0.jar

# 指定工作区与端口
java -jar qualia-code/target/qualia-code-0.2.0.jar -w /path/to/project -p 9090

# CLI 交互模式
java -jar qualia-code/target/qualia-code-0.2.0.jar --cli -w /path/to/project
```

### 桌面应用打包

```powershell
# Windows：产物 qualia-code-desktop\target\dist\<version>\Qualia Code\Qualia Code.exe
.\qualia-code-desktop\packaging\package-win.ps1
```

```bash
# macOS：产物 qualia-code-desktop/target/dist/Qualia Code.app（正式分发需签名 + 公证）
./qualia-code-desktop/packaging/package-mac.sh
```

### 前端开发（热更新）

```bash
cd qualia-code-ui
npm install
npm run dev          # 端口 5273，/api 代理到本机后端，默认 http://localhost:9090，可用 QUALIA_BACKEND 覆盖
```

## 🏗️ 架构

四种形态都是 serve 常驻服务的客户端，共享同一个 Spring Boot 后端：serve（Web 界面）与桌面通过 REST API + SSE 流式对话交互，TUI / CLI 作为终端客户端接入（serve 未运行时自动拉起，退出终端入口不停服务）。

```mermaid
flowchart LR
    subgraph forms["四种形态（serve 客户端）"]
        direction TB
        Web["Web UI<br/>Vue 3"]
        TUI["TUI<br/>JLine"]
        CLI["CLI<br/>picocli"]
        Desktop["桌面<br/>SWT + WebView"]
    end

    subgraph backend["serve 常驻服务（Spring Boot）"]
        API["REST API + SSE"]
        Agent["Agent 编排"]
        Tools["内置工具<br/>文件 / 检索 / 终端 / 网页 / 资料 / 记忆"]
    end

    LLM["大模型服务<br/>DashScope / OpenAI / DeepSeek / 智谱 / MiMo"]
    MCP["外部 MCP 服务器"]

    Web --> API
    Desktop --> API
    TUI --> API
    CLI --> Agent
    API --> Agent
    Agent --> Tools
    Agent --> LLM
    Agent --> MCP
```

模块划分：

```
qualia-code/
├── qualia-code-ui/         Vue 3 + Vite 前端，构建产物打进 jar 的 static/
├── qualia-code-desktop/    SWT + 系统 WebView 桌面壳，jpackage 出免安装 app-image
└── qualia-code/            Spring Boot 后端 + picocli CLI，shade 出可执行 jar
```

- Agent 框架层 qualia-core 从 Maven Central 引入，本项目只做编码场景的编排、工具与界面。
- 前端是后端的 Maven 依赖（`qualia-code` 依赖 `qualia-code-ui` 的 jar），一次 `mvn package` 前后端一起产出，无需手工 `npm` 后再重打。

## 🧭 Roadmap

- [ ] **企业版管理控制台** —— 组织、成员与授权的后台管理
- [ ] **移动端远程入口** —— 手机远程遥控桌面端会话

欢迎通过 [Issues](../../issues) 提出需求与建议。

## 🤝 参与贡献

欢迎任何形式的贡献：

1. 提交 [Issue](../../issues) 反馈 Bug 或功能建议
2. Fork 仓库并创建特性分支：`git checkout -b feature/your-feature`
3. 提交变更并发起 Pull Request

## 📜 License

[MIT](LICENSE)