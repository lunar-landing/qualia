# 更新日志

本文档记录 Qualia 项目的重要更改。每个版本内的条目按模块归组：**qualia-code** 为产品应用（jar 发行物），**qualia-core** 为框架库（Maven 依赖），**qualia-docs** 为文档站。

---

## [0.3.1] - 2026-12-02

### qualia-code

#### 新增

- **serve 常驻服务模型（对齐 OpenCode client/server 架构）**：serve 成为常驻服务本体（REST/SSE API + 页面 + 定时任务调度），Web / TUI / CLI 统一为其客户端入口。TUI / CLI 启动时探测本地 serve（默认 `localhost:9090`），未运行自动以分离进程拉起并等待就绪；退出终端入口不停服务，定时任务 7×24 可用。新增 `GET /api/chat/tools` 运行时工具清单端点（含技能/MCP 注册结果）；启动子命令以 `serve` 为正名（`web` 为兼容别名），无参数默认即 serve 模式。
- **终端交互形态（TUI）**：为 Qualia Code 新增终端交互形态（`--tui` 参数启动），与 Web/Desktop/CLI 共享同一 ChatService、模型配置（`~/.qualia/code/config.json`）、全局会话桶与记忆存储，同一工作区四端互通。特性：Claude Code 风格交互（`❯` 提示符、JLine 行编辑与 ↑/↓ 输入历史）；打字机流式回答与 markdown 渲染（标题加粗、行内代码主题绿、围栏代码块缩进）；无叙述分隔的连续工具调用同行追加（`a → b → c`），工具结果只显完成字数不回显原文，错误以红色原文显示；多会话管理（`/new` · `/sessions` · `/switch`，切换后历史完整恢复）；智能体/只读模式切换（`/mode`，只读仅开放查询类工具）；累计用量统计（`/usage`，含缓存命中率）；模型热切换（`/model`，无效名称明确报错）。主色调为终端薄荷绿 `#4ade80`，与文档站同源。构建：`mvn -pl qualia-code -am package -DskipTests`，主 jar 加 `--tui` 参数运行；教程见「TUI终端」页。

#### 修复

- **TUI / CLI 工作空间绑定**：新建会话即绑定启动目录为工作空间根（此前会话一律未绑定，工具落在 `~/.qualia/code/workspaces/{sessionId}` 空沙箱，与欢迎头带显示的目录不一致，「阅读项目代码」会落空）；头带改显会话生效的工作空间地址（`workspace:`），不再显示无意义的 `cwd`。
- **中文 Windows 乱码**：CLI / TUI 强制 UTF-8 输入输出——输出走 UTF-8 PrintStream，CLI 输入 Scanner 显式 UTF-8（TUI 经 JLine 已强制），修复中文 Windows 默认 GBK 导致的输出乱码与 CLI 中文输入 / 会话标题乱码。
- **CLI 欢迎信息工具数**：改用运行时工具清单端点（与 TUI / Web 同源，25 项），此前用旧端点只显示 10 项造成误导。
- **serve 日志**：补 slf4j-simple 日志后端（此前 starter-logging 被排除后 SLF4J 落 NOP 空实现，框架日志全丢），框架日志随 stderr 一并落入 `~/.qualia/code/serve.log`。

### qualia-docs

#### 修复

- **仓库 README 对齐真实能力**：修正「Claude 协议适配」的不实表述（实际为 DashScope / OpenAI / DeepSeek / 智谱 / MiMo 等 OpenAI 兼容适配），形态表述更新为 serve / TUI / CLI / 桌面四种形态——此前模型阅读项目 README 介绍项目时会复述失实信息（四形态全流程测试实测复现）。

## [0.3.0] - 2026-12-01

### qualia-code

#### 变更

- **CLI 修正**：`--version` 输出由 1.0.0 修正为 0.2.0（新增 `VERSION` 常量，升版时与根 POM `<revision>` 同步）；`web` 子命令默认端口由 8080 修正为 9090，与主入口一致。

### qualia-core

#### 新增

- **扩展事件系统**：新增 `core.ext` 包与 `AgentEventBus` 事件总线，支持在 Agent 循环的关键决策点订阅事件，无需修改框架源码。首批开放四个事件：`BeforeModelCallEvent`（模型调用前，可整体替换 messages / 裁剪 tools）、`AfterModelCallEvent`（调用后，观测 prompt / completion / cached tokens 与耗时）、`BeforeToolCallEvent`（工具执行前，可改写参数或设置 `vetoReason` 否决执行，否决理由作为观察结果回传模型）、`AfterToolCallEvent`（执行后，可改写观察结果）。语义约定：订阅顺序即拦截链顺序；监听器异常逐个隔离，不传染 Agent 主循环；事件派发即快照，改写走整体替换；被否决的工具调用不触发 `AfterToolCallEvent`。通过 `agent.getEventBus().subscribe(...)` 编程式订阅。
- **缓存命中观测**：`ChatUsage` 新增 `cachedTokens` 字段，模型适配层解析智谱 / OpenAI 的 `prompt_tokens_details.cached_tokens` 与 DeepSeek 的 `prompt_cache_hit_tokens`；`ReActAgent` 按轮累计并在用量日志中输出命中率。

#### 变更

- **上下文消息组装（前缀缓存优化）**：消息组装按「永不变 → 低频变 → 每轮变」重排——系统提示词（角色设定 / 指引 / 记忆块）静态化并固定为消息首项；历史改为原生 user / assistant 消息顺序追加，不再每轮滑窗改写；分钟级时间戳与回复语言提示移至当轮用户消息尾部。上下文压缩改为滞回触发：粗估 token 超预算 70% 才将最老批次摘要化至 40%，取代原先每轮 5 轮硬滑窗；新增 `maxContextTokens` 配置与压缩失败轮数兜底。实测智谱 GLM 连续对话前缀缓存命中率约 93%。注意：本变更改变了请求 prompt 的结构，模型行为可能与旧版本存在差异。
- **语言检测**：输入语言检测由每轮一次的 LLM 调用改为本地 CJK / 拉丁字符占比启发式判断，检测结果随「回复语言」提示附于当轮用户消息尾部。每轮节省一次模型调用。

### qualia-docs

#### 新增

- **教程站整站重构**：文档站切换为与 qualia-code 官网同源的 tmux 终端设计语言（分屏窗格、窗口标签、底部状态栏与实时时钟）；首页以 ANSI 块字 QUALIA 为视觉主元素；产品栏目移除（生态聚焦 Qualia Code）；「文档」更名为「教程」；新增「钩子事件」教程页；同步更新 README 四语言版本的项目介绍与产品截图。

#### 变更

- **教程示例对齐真实 API**：快速入门与 FAQ 的示例代码修正为可编译的真实 API——`DashscopeChatModel` 改单参构造并经 `modelName()` 指定模型；记忆示例改用 `MemMemory`（移除不存在的 `SessionMemory`）；工具注册改用 `@AsFunctionTool` / `@AsParameter` 注解加 `addTools()`（移除不存在的 `FunctionTool.builder()` 链式构建）；README 的 `registerToolsFrom` 修正为 `addTools()`；记忆持久化表述由「SQLite」修正为「JSON / MySQL」；Maven 版本要求由 3.6+ 提升至 3.8+。

## [0.2.0] - 2026-10-29

### qualia-core

#### 新增

- **多模态消息**：消息模型支持图片等多模态内容块直传视觉模型。新增 `ContentPart`（`text` / `image_url` 两类内容块，符合 OpenAI Chat Completions 规范）与 `ChatImage`（文件名 + data URL 的图片入参载体）；`ChatMessage` 新增 `contentParts` 字段，非空时序列化为 content 数组、为空时保持纯文本字符串，旧消息格式完全兼容；`Agent`/`ReActAgent` 新增 `callStream(sessionId, input, List<ChatImage>)` 重载，图片以 `image_url` 内容块（data URL）仅当轮直传模型，会话记忆中只保留 `[图片: 文件名]` 文本占位符，避免 base64 进入上下文导致膨胀；`detectLanguage` 对空文本短路返回。需选用具备视觉能力的模型。

#### 变更

- **文件解析器**：文档解析能力从 `retrieval.parser` 迁移为顶级包 `core.parser`，并破坏性重设计。解析器定位为纯文件转换组件：输入支持字节（`parse(byte[])`）与磁盘路径（`parse(Path)`）两种形态，类型判断只依据文件名后缀（`supports(fileName)`），产出统一的 `List<Document>`（分段型解析器附带页码等元数据），不再耦合 RAG 检索或附件上传概念。包含三类实现：文本解析器覆盖纯文本与常见代码/配置后缀，UTF-8 严格解码失败自动回退 GBK 并去除 BOM；Markdown 解析器改为保留原文（含代码块、链接、表格）不做标记清洗，仅提取首个一级/二级标题写入元数据；新增 PDF 解析器（基于 Apache PDFBox）按页提取文字层并附页码元数据，加密 PDF 与全页无文字层的扫描版 PDF 抛出明确的解析异常。解析失败统一抛出新增的 `DocumentParseException`。同步更新 `VectorStore` 体系的 `Document` 引用路径。

## [0.1.1] - 2026-09-09

### qualia-core

#### 变更

- **BashTool**：Windows 下执行器由 cmd 迁移为 PowerShell。cmd 对模型的 Unix 命令习惯兼容度低（无 `ls`/`cat`/`pwd` 等命令），模型需多轮试错；PowerShell 内置系统级别名兼容大部分 Unix 命令名。实现上以 UTF-16LE Base64 编码传递命令规避引号转义，显式 UTF-8 编解码，输出渲染为固定宽度纯文本，并正确透传原生命令的退出码。macOS/Linux 分支不受影响，仍走原生 `sh -c`。已知限制：`&&` 链接符在 Windows PowerShell 5.1 不支持（模型可自愈改用 `;`）；`curl`/`wget` 别名指向 `Invoke-WebRequest`，需用 `curl.exe`；每次调用有 PowerShell 进程启动开销（数秒）；极少数 GBK 编码输出的原生工具在 UTF-8 设置下可能乱码。

#### 修复

- **ReActAgent**：修复并发会话下语言提示互相污染的问题。`detectedLanguage` 原为 Agent 实例字段，在单实例服务多会话的场景下，并发请求的语言检测结果会互相覆盖，导致系统提示词与最终回答阶段注入错误的语言提示；现改为每次请求内局部检测并通过参数传递，会话之间完全隔离。
- **ReActAgent**：工具调用找不到对应工具时不再终止会话，改为将“工具不存在或已被移除 + 当前可用工具列表”作为观察结果（OBSERVATION）反馈给模型继续推理，由模型自行纠正；同时批量调用中不再因单个工具缺失而跳过其余合法调用。
- **BashTool**：修复 Windows 下执行交互式命令（如不带参数的 `date`）一直挂起直至超时的问题。原实现未关闭子进程 stdin，`cmd` 的 `date`、等待确认的 `del` 等命令会阻塞等待键盘输入直到被强制结束；现启动后立即关闭 stdin，交互式提示读到 EOF 后按默认行为正常结束。同时超时错误信息会附上超时前已捕获的输出，便于判断命令卡在何处。

## [0.1.0] - 首发

我们非常高兴地宣布 Qualia 框架的正式发布！这是一个企业级 Java AI 智能体框架，基于 ReAct（Reasoning + Acting）模式构建，旨在帮助开发者快速构建 LLM 驱动的智能应用。

Qualia 提供了完整的智能体开发生态：核心的 ReActAgent 和开箱即用的 HarnessAgent 实现，支持多智能体协作；统一的模型服务抽象层，兼容 DashScope、OpenAI、DeepSeek 等主流厂商；强大的工具系统，通过注解驱动零侵入地暴露自定义工具，并内置了文件操作、网络请求、搜索引擎、知识检索等丰富的工具集；基于数据库的会话记忆持久化，配合两层记忆压缩机制，有效管理上下文长度；技能系统支持将复杂任务封装为可复用的执行单元；原生 MCP 协议集成，支持远程工具发现与调用；完整的 RAG 检索管道，支持多种文档格式的解析与语义检索。

此外，我们还提供了完整的文档站点、示例应用和退休规划领域示例，帮助开发者快速上手。感谢所有贡献者的努力，我们期待 Qualia 能够赋能更多的 AI 应用场景！
