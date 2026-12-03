# Qualia Code 快速开始

## 概述

Qualia Code 提供 **Web、桌面、终端（TUI）、CLI** 四种形态，共享同一份模型配置（`~/.qualia/code/config.json`）与全局会话/记忆存储——一次配置，四端互通。

| 形态 | 适用场景 | 入口 |
|------|------|------|
| Web | 完整 Web IDE：对话区 + 沙箱工作区 + 资料中心 | 主 jar（默认） |
| 桌面 | 本地桌面应用（SWT + 系统 WebView） | 打包脚本 |
| TUI | 终端里的完整产品能力，适合远程/SSH 场景 | 主 jar `--tui` 参数 |
| CLI | 经典命令行 REPL，最小依赖 | 主 jar `--cli` 参数 |

## 环境要求

- JDK 17+
- Maven 3.8+（源码构建时）
- 至少配置一个聊天模型（智谱 / OpenAI 兼容端点均可）

## 1. 初始化配置

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar init
```

按提示选择模型预设（provider）、填入 API Key 与模型名，配置写入 `~/.qualia/code/config.json`。可配置多个模型并在运行中动态切换，`defaultModel` 为默认模型；MCP 服务器也在同一文件声明。

## 2. 选择形态启动

**serve（Web 界面）**（默认端口 9090，主 jar 无参数默认即 serve 模式）：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar
```

浏览器打开 `http://localhost:9090`，即得到完整的 Web IDE 体验。

**桌面**：打包脚本位于 `qualia-code/qualia-code-desktop/packaging/`（Windows `package-win.ps1`、macOS `package-mac.sh`），产出系统安装包。

**终端（TUI）**：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar --tui
```

在想让 TUI 工作的项目目录下启动，工作区默认取当前目录。

## serve 常驻服务

serve 是常驻服务本体（REST/SSE API + 页面 + 定时任务调度），Web / TUI / CLI 都是其客户端入口。TUI / CLI 首次启动若 serve 未运行会自动拉起（默认 `localhost:9090`，日志 `~/.qualia/code/serve.log`）；退出终端入口不停服务。需要无头部署时用 `serve` 子命令（别名 `web`）显式启动。
