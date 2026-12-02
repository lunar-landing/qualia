<div align="center">

# Qualia

**Enterprise-grade Java AI Agent Framework**

*Build LLM-driven intelligent applications quickly with the ReAct pattern and MCP toolchain integration*

[![Maven Central](https://img.shields.io/maven-central/v/cn.lunarlanding/qualia-core)](https://central.sonatype.com/artifact/cn.lunarlanding/qualia-core)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-C71A36.svg)](https://maven.apache.org/)
[![MCP](https://img.shields.io/badge/MCP-Protocol-purple.svg)](https://modelcontextprotocol.io/)

[Quick Start](#-quick-start) · [Showcase](#showcase) · [Release](#-release)

**English** | [简体中文](README.zh-CN.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

</div>

---

## Overview

Qualia is a lightweight, modular Java framework for building LLM-powered agent applications. It provides a complete agent development framework with multi-model access, tool invocation, knowledge base retrieval, and skill extension capabilities, suitable for building enterprise AI assistants, intelligent customer service, code assistants, and more.

Based on the ReAct (Reasoning + Acting) paradigm, it supports complex task decomposition through think-act-observe loops; a unified interface adapts to mainstream LLMs such as DashScope, OpenAI, and Claude; an annotation-driven tool system with MCP protocol integration makes tool capabilities easy to extend; JSON/MySQL-based conversation memory management supports sliding windows and summary compression; and a skill system with reusable prompt templates and script execution supports progressive loading.

## Modules

```
qualia/
├── qualia-core/          # Core module
├── qualia-code/          # Qualia Code coding assistant (backend + web UI + TUI + desktop shell)
└── qualia-docs/          # Project documentation
```

**Qualia-core** The framework core module, providing the agent core architecture (ReActAgent, HarnessAgent), the model protocol abstraction layer (ChatModel, EmbeddingModel, RerankModel), the tool system and MCP integration, conversation memory management, the RAG retrieval pipeline, and the skill system.

**Qualia-code** An AI coding assistant product built on the Qualia framework, delivering a complete Web IDE experience: multi-session management and workspace switching, code generation and analysis, file read/write and search, terminal command execution, tool-call visualization, MCP server management, multi-model configuration with dynamic switching, streaming responses and real-time interaction, available in desktop, web, TUI and CLI deployment modes. It now lives in this repository as a multi-module build together with its Vue front end (`qualia-code-ui`), terminal client (`qualia-code-tui`) and SWT desktop shell (`qualia-code-desktop`), consuming `qualia-core` as a Maven dependency (published to Maven Central).

## 🚀 Quick Start

### Installation

qualia-core is available on Maven Central. Add the following dependency to your project `pom.xml`:

```xml
<dependency>
    <groupId>cn.lunarlanding</groupId>
    <artifactId>qualia-core</artifactId>
    <version>${latest}</version>
</dependency>
```

### 5-Minute Tutorial

```java
// 1. Initialize the model and memory
ChatModel model = new DashscopeChatModel("your-api-key", "qwen-turbo");
Memory memory = new InMemoryMemory();

// 2. Create an agent and register tools
ReActAgent agent = new ReActAgent(model, memory);
agent.setSystemPrompt("You are a professional intelligent assistant.");

// Register tools (annotation-driven)
agent.registerToolsFrom(new MyTools());

// 3. Run a conversation
AgentResponse response = agent.call("session-1", "Search for the latest AI breakthroughs");
System.out.println(response.getAnswer());

// 4. Streaming invocation
Flux<AgentResponse> stream = agent.callStream("session-1", "Explain quantum computing");
stream.subscribe(step -> System.out.println(step.getAnswer()));

// Tool class definition
public class MyTools {
    @AsFunctionTool(name = "search", description = "Search the internet for information")
    public String search(@Param("query") String query) {
        // Search logic
        return "search results";
    }
}
```

### Showcase

**Qualia Code** is an AI coding assistant product built on the Qualia Core framework, delivering a complete Web IDE experience. It supports multi-session management and workspace switching, code generation and analysis, file read/write and search, and terminal command execution, with tool-call progress visualized. It also provides MCP server management, multi-model configuration with dynamic switching, and global and workspace-level skill extensions, available in desktop, web, TUI and CLI deployment modes.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/welcome-dark.png">
  <img src="qualia-code/docs/images/welcome-light.png" alt="Welcome page and three-pane layout: sidebar, chat area and workspace panel" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/workspace-dark.png">
  <img src="qualia-code/docs/images/workspace-light.png" alt="Sandbox workspace: file tree, diff review and built-in browser" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/materials-dark.png">
  <img src="qualia-code/docs/images/materials-light.png" alt="Materials center: knowledge base retrievable and referencable in sessions" width="960">
</picture>

## 📦 Release

### Maven Central

qualia-core is published to Maven Central.

```bash
# Publish qualia-core to Maven Central
# Publish the parent POM first (downstream resolution of qualia-core needs it), then the module; -P release also GPG-signs the parent POM
mvn clean deploy -N -P release
mvn clean deploy -pl qualia-core -P release -DskipTests
```

### Build Desktop Apps

Desktop apps are built in this repository: `qualia-code/qualia-code-desktop` provides the desktop shell module (SWT + system WebView), with packaging scripts at `qualia-code/qualia-code-desktop/packaging/` (`package-win.ps1` for Windows, `package-mac.sh` for macOS).

### Build the TUI

`qualia-code/qualia-code-tui` builds a shaded terminal client jar — a Claude Code-style terminal interface with streaming responses, markdown rendering, slash commands, multi-session management and read-only mode:

```bash
mvn -pl qualia-code-tui -am package -DskipTests
java -jar qualia-code/qualia-code-tui/target/qualia-code-tui-0.2.0.jar
```

Run it inside the project directory you want it to work on; `-w <path>` sets the workspace explicitly. See the "TUI终端" page in the qualia-docs tutorial site for the full slash-command list.

## 📄 License

This project is licensed under the [Apache License 2.0](LICENSE).
