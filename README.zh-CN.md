<div align="center">

# Qualia

**企业级 Java AI 智能体框架**

*基于 ReAct 模式，集成 MCP 工具链，快速构建 LLM 驱动的智能应用*

[![Maven Central](https://img.shields.io/maven-central/v/cn.lunarlanding/qualia-core)](https://central.sonatype.com/artifact/cn.lunarlanding/qualia-core)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-C71A36.svg)](https://maven.apache.org/)
[![MCP](https://img.shields.io/badge/MCP-Protocol-purple.svg)](https://modelcontextprotocol.io/)

[快速开始](#-快速开始) · [产品展示](#产品展示) · [发布](#-发布)

[English](README.md) | **简体中文** | [日本語](README.ja.md) | [한국어](README.ko.md)

</div>

---

## 概述

Qualia 是一个轻量级、模块化的 Java 框架，用于构建基于大语言模型的智能体应用。它提供完整的智能体开发框架，支持多模型接入、工具调用、知识库检索、技能扩展等能力，适用于构建企业级 AI 助手、智能客服、代码助手等场景。

基于 ReAct（Reasoning + Acting）推理模式，通过思考-行动-观察循环支持复杂任务分解；统一接口适配 DashScope、OpenAI、Claude 等主流 LLM；采用注解驱动 + MCP 协议集成的工具系统，轻松扩展工具能力；基于 JSON/MySQL 的会话记忆管理，支持滑动窗口和摘要压缩; 以及可复用的提示词模板与脚本执行的技能系统，支持渐进式加载。

## 项目

```
qualia/
├── qualia-core/          # 核心模块
├── qualia-code/          # Qualia Code 编码助手（后端 + 前端 + TUI + 桌面壳）
└── qualia-docs/          # 项目文档
```

**Qualia-core** 框架核心模块，提供智能体核心架构（ReActAgent、HarnessAgent）、模型协议抽象层（ChatModel、EmbeddingModel、RerankModel）、工具系统和 MCP 集成、会话记忆管理、RAG 检索管道以及技能系统。

**Qualia-code** AI 编码助手产品，基于 Qualia 框架构建，提供完整的 Web IDE 体验，支持多会话管理与工作区切换、代码生成与分析、文件读写与搜索、终端命令执行、工具调用可视化展示、MCP 服务器管理、多模型配置与动态切换，以及流式响应和实时交互，支持桌面应用、Web、TUI 与 CLI 四种部署模式。已并入本仓库，与前端（`qualia-code-ui`）、终端客户端（`qualia-code-tui`）、桌面壳（`qualia-code-desktop`）以多模块方式同仓维护，`qualia-core` 作为 Maven 依赖引用（发布于 Maven Central）。

## 🚀 快速开始

### 安装

qualia-core 已发布到 Maven Central，在项目 `pom.xml` 中添加依赖即可：

```xml
<dependency>
    <groupId>cn.lunarlanding</groupId>
    <artifactId>qualia-core</artifactId>
    <version>${latest}</version>
</dependency>
```

### 5 分钟上手

```java
// 1. 初始化模型和记忆
ChatModel model = new DashscopeChatModel("your-api-key", "qwen-turbo");
Memory memory = new InMemoryMemory();

// 2. 创建智能体并注册工具
ReActAgent agent = new ReActAgent(model, memory);
agent.setSystemPrompt("你是一个专业的智能助手。");

// 注册工具（注解驱动）
agent.registerToolsFrom(new MyTools());

// 3. 执行对话
AgentResponse response = agent.call("session-1", "帮我搜索AI最新进展");
System.out.println(response.getAnswer());

// 4. 流式调用
Flux<AgentResponse> stream = agent.callStream("session-1", "解释量子计算");
stream.subscribe(step -> System.out.println(step.getAnswer()));

// 工具类定义
public class MyTools {
    @AsFunctionTool(name = "search", description = "搜索互联网信息")
    public String search(@Param("query") String query) {
        // 搜索逻辑
        return "搜索结果";
    }
}
```

### 产品展示

**Qualia Code** 是基于 Qualia Core 框架构建的 AI 编码助手产品，提供完整的 Web IDE 体验。支持多会话管理与工作区切换、代码生成与分析、文件读写与搜索、终端命令执行，工具调用过程可视化展示。同时提供 MCP 服务器管理、多模型配置与动态切换、全局与工作区级技能扩展，支持桌面应用、Web、TUI 与 CLI 四种部署模式。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/welcome-dark.png">
  <img src="qualia-code/docs/images/welcome-light.png" alt="欢迎页与三栏布局：侧栏、对话区与沙箱面板" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/workspace-dark.png">
  <img src="qualia-code/docs/images/workspace-light.png" alt="沙箱工作区：文件树、变更审查与内置浏览器" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/materials-dark.png">
  <img src="qualia-code/docs/images/materials-light.png" alt="资料中心：会话可检索、可引用的知识库" width="960">
</picture>

## 📦 发布

### Maven Central

qualia-core 已发布到 Maven Central。

```bash
# 发布 qualia-core 到 Maven Central
# 先发父 POM（下游解析 qualia-core 需要它），再发模块；-P release 使父 POM 也走 GPG 签名
mvn clean deploy -N -P release
mvn clean deploy -pl qualia-core -P release -DskipTests
```

### 构建桌面应用

桌面应用在本仓库构建：`qualia-code/qualia-code-desktop` 提供桌面壳模块（SWT + 系统 WebView），配套打包脚本位于 `qualia-code/qualia-code-desktop/packaging/`（Windows `package-win.ps1`、macOS `package-mac.sh`）。

### 构建 TUI

`qualia-code/qualia-code-tui` 构建出终端客户端 fat jar——Claude Code 风格的终端界面，支持流式响应、markdown 渲染、斜杠命令、多会话管理与只读模式：

```bash
mvn -pl qualia-code-tui -am package -DskipTests
java -jar qualia-code/qualia-code-tui/target/qualia-code-tui-0.2.0.jar
```

在想让 TUI 工作的项目目录下启动（工作区默认取当前目录，`-w <path>` 可显式指定）。完整斜杠命令见教程站「TUI终端」页。

## 📄 许可证

本项目采用 [Apache License 2.0](LICENSE) 许可证。
