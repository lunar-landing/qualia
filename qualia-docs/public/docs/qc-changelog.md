# 更新日志

本文档记录 Qualia Code 产品应用（jar 发行物）的更改。Qualia Core 框架库与文档站的变更见教程区的「更新日志」。

---

## [0.3.1] - 2026-12-02

### 新增

- **serve 常驻服务模型（对齐 OpenCode client/server 架构）**：serve 成为常驻服务本体（REST/SSE API + 页面 + 定时任务调度），Web / TUI / CLI 统一为其客户端入口。TUI / CLI 启动时探测本地 serve（默认 `localhost:9090`），未运行自动以分离进程拉起并等待就绪；退出终端入口不停服务，定时任务 7×24 可用。新增 `GET /api/chat/tools` 运行时工具清单端点（含技能/MCP 注册结果）；启动子命令以 `serve` 为正名（`web` 为兼容别名），无参数默认即 serve 模式。
- **终端交互形态（TUI）**：为 Qualia Code 新增终端交互形态（`--tui` 参数启动），与 Web/Desktop/CLI 共享同一 ChatService、模型配置（`~/.qualia/code/config.json`）、全局会话桶与记忆存储，同一工作区四端互通。特性：Claude Code 风格交互（`❯` 提示符、JLine 行编辑与 ↑/↓ 输入历史）；打字机流式回答与 markdown 渲染（标题加粗、行内代码主题绿、围栏代码块缩进）；无叙述分隔的连续工具调用同行追加（`a → b → c`），工具结果只显完成字数不回显原文，错误以红色原文显示；多会话管理（`/new` · `/sessions` · `/switch`，切换后历史完整恢复）；智能体/只读模式切换（`/mode`，只读仅开放查询类工具）；累计用量统计（`/usage`，含缓存命中率）；模型热切换（`/model`，无效名称明确报错）。主色调为终端薄荷绿 `#4ade80`，与文档站同源。构建：`mvn -pl qualia-code -am package -DskipTests`，主 jar 加 `--tui` 参数运行；教程见「TUI终端」页。

### 修复

- **TUI / CLI 工作空间绑定**：新建会话即绑定启动目录为工作空间根（此前会话一律未绑定，工具落在 `~/.qualia/code/workspaces/{sessionId}` 空沙箱，与欢迎头带显示的目录不一致，「阅读项目代码」会落空）；头带改显会话生效的工作空间地址（`workspace:`），不再显示无意义的 `cwd`。
- **中文 Windows 乱码**：CLI / TUI 强制 UTF-8 输入输出——输出走 UTF-8 PrintStream，CLI 输入 Scanner 显式 UTF-8（TUI 经 JLine 已强制），修复中文 Windows 默认 GBK 导致的输出乱码与 CLI 中文输入 / 会话标题乱码。
- **CLI 欢迎信息工具数**：改用运行时工具清单端点（与 TUI / Web 同源，25 项），此前用旧端点只显示 10 项造成误导。
- **serve 日志**：补 slf4j-simple 日志后端（此前 starter-logging 被排除后 SLF4J 落 NOP 空实现，框架日志全丢），框架日志随 stderr 一并落入 `~/.qualia/code/serve.log`。

## [0.3.0] - 2026-12-01

### 变更

- **CLI 修正**：`--version` 输出由 1.0.0 修正为 0.2.0（新增 `VERSION` 常量，升版时与根 POM `<revision>` 同步）；`web` 子命令默认端口由 8080 修正为 9090，与主入口一致。
