package cn.lunarlanding.qualia.core.agent;

import cn.lunarlanding.qualia.core.tool.annotation.AsFunctionTool;
import cn.lunarlanding.qualia.core.agent.spec.AgentResponse;
import cn.lunarlanding.qualia.core.agent.spec.AgentStep;
import cn.lunarlanding.qualia.core.knowledge.KnowledgeSourceUtil;
import cn.lunarlanding.qualia.core.memory.AttachmentRef;
import cn.lunarlanding.qualia.core.memory.MemoryMessage;
import cn.lunarlanding.qualia.core.model.chat.ChatChoice;
import cn.lunarlanding.qualia.core.model.chat.ChatModel;
import cn.lunarlanding.qualia.core.model.chat.ChatMessage;
import cn.lunarlanding.qualia.core.model.chat.Attachment;
import cn.lunarlanding.qualia.core.model.chat.ChatUsage;
import cn.lunarlanding.qualia.core.model.chat.ContentPart;
import cn.lunarlanding.qualia.core.model.chat.ToolCallPayload;
import cn.lunarlanding.qualia.core.model.chat.ToolSpec;
import cn.lunarlanding.qualia.core.mcp.client.McpClient;
import cn.lunarlanding.qualia.core.mcp.client.McpClientParameters;
import io.modelcontextprotocol.spec.McpSchema;
import cn.lunarlanding.qualia.core.tool.FunctionTool;
import cn.lunarlanding.qualia.core.tool.FunctionToolScanner;
import cn.lunarlanding.qualia.core.tool.McpToolAdapter;
import cn.lunarlanding.qualia.core.tool.AgentToolAdapter;
import cn.lunarlanding.qualia.core.knowledge.KnowledgeBase;
import cn.lunarlanding.qualia.core.model.rerank.RerankModel;
import cn.lunarlanding.qualia.core.tool.KnowbaseToolAdapter;
import cn.lunarlanding.qualia.core.memory.Memory;
import cn.lunarlanding.qualia.core.memory.impl.MemMemory;
import cn.lunarlanding.qualia.core.agent.context.ContextManager;
import cn.lunarlanding.qualia.core.ext.AfterModelCallEvent;
import cn.lunarlanding.qualia.core.ext.AfterToolCallEvent;
import cn.lunarlanding.qualia.core.ext.AgentEventBus;
import cn.lunarlanding.qualia.core.ext.BeforeModelCallEvent;
import cn.lunarlanding.qualia.core.ext.BeforeToolCallEvent;
import cn.lunarlanding.qualia.core.constant.Constant;
import cn.lunarlanding.qualia.core.skill.Skill;
import cn.lunarlanding.qualia.core.tool.impl.skill.SkillSelector;
import cn.lunarlanding.qualia.core.tool.impl.skill.SkillLoader;
import cn.lunarlanding.qualia.core.tool.impl.skill.SkillReferenceReader;
import cn.lunarlanding.qualia.core.tool.impl.skill.SkillScriptRunner;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * ReActAgent 是一个基于反应式思维链的智能体实现
 * 使用单个 ChatModel 的原生 function calling 协议（tools/tool_calls）驱动思考-行动-观察循环；
 * 无工具调用的 content 直接作为最终回答（单循环制）
 */
public class ReActAgent implements Agent {

    private static final Logger logger = LoggerFactory.getLogger(ReActAgent.class);
    
    private String name;
    private String description;
    protected List<FunctionTool> tools = new ArrayList<>();
    protected List<Skill> skills = new ArrayList<>();
    protected int maxIterations = 20;
    protected String systemPrompt = "你是一个智能助手。";
    protected ContextManager contextManager;
    protected ChatModel model;
    protected final AgentEventBus eventBus = new AgentEventBus();

    public ReActAgent(ChatModel model) {
        this(model, new MemMemory()); // 默认使用内存记忆，保证会话连续性
    }

    public ReActAgent(ChatModel model, Memory memory) {
        this.model = model;
        this.contextManager = new ContextManager(memory, model);

        addTool(new SkillSelector(this));
        addTool(new SkillScriptRunner(this));
        addTool(new SkillReferenceReader(this));
        addTool(new SkillLoader(this));
    }

    /**
     * 添加技能
     */
    public void addSkill(Skill skill) {
        this.skills.add(skill);
    }

    /**
     * 获取所有技能
     */
    public List<Skill> getSkills() {
        return skills;
    }

    /**
     * 按名称移除技能（技能热重载用）
     */
    public boolean removeSkill(String name) {
        return skills.removeIf(s -> java.util.Objects.equals(s.getName(), name));
    }

    /**
     * 动态替换ChatModel（用于模型切换）
     * 
     * @param model 新的ChatModel实例
     */
    public void setModel(ChatModel model) {
        this.model = model;
        if (this.contextManager != null) {
            this.contextManager.setModel(model);
        }
    }

    /**
     * 获取当前ChatModel
     * 
     * @return 当前ChatModel实例
     */
    public ChatModel getModel() {
        return model;
    }

    /**
     * 扩展事件总线：订阅 Before/After 模型与工具事件（订阅顺序即拦截链顺序）
     */
    public AgentEventBus getEventBus() {
        return eventBus;
    }

    /**
     * 根据名称查找技能
     */
    public Skill findSkill(String name) {
        return skills.stream().filter(s -> s.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    /**
     * 获取当前可用工具
     * 技能脚本通过 SkillScriptRunner 统一调用，不单独暴露
     * 技能列表为空时，过滤掉 skill 相关工具，避免模型猜测加载不存在的技能
     * 只读问答模式（readOnly）下，仅保留 isReadOnly 工具：
     * 注解自定义工具、MCP 工具等默认视为有副作用，一并移除
     */
    private List<FunctionTool> getAvailableTools(boolean readOnly) {
        List<FunctionTool> availableTools = new ArrayList<>(tools);
        if (skills.isEmpty()) {
            availableTools.removeIf(tool ->
                tool instanceof SkillLoader ||
                tool instanceof SkillScriptRunner ||
                tool instanceof SkillReferenceReader
            );
        }
        if (readOnly) {
            availableTools.removeIf(tool -> !tool.isReadOnly());
        }
        return availableTools;
    }

    /**
     * 添加工具到智能体
     */
    public void addTool(FunctionTool tool) {
        this.tools.add(tool);
    }

    /**
     * 添加子智能体作为工具
     *
     * <p>将另一个 Agent 包装为 FunctionTool 注册到当前智能体，
     * 实现多智能体协作。子智能体拥有独立的资源（记忆和工具）。</p>
     *
     * @param agent 子智能体实例
     */
    public void addSubAgent(Agent agent) {
        AgentToolAdapter adapter = new AgentToolAdapter(
            agent, agent.name(), agent.description()
        );
        addTool(adapter);
        logger.info("子智能体 [{}] 已注册为工具", agent.name());
    }

    /**
     * 扫描对象中的注解方法并注册为工具
     *
     * <p>扫描 toolProvider 中标注了 {@code @AsFunctionTool} 的方法，
     * 将其转换为 FunctionTool 并注册。</p>
     *
     * @param toolProvider 包含 @AsFunctionTool 方法的对象
     * @see AsFunctionTool
     */
    public void addTools(Object toolProvider) {
        FunctionToolScanner.register(toolProvider, this.tools);
        logger.info("从 {} 注册了注解工具", toolProvider.getClass().getSimpleName());
    }

    /**
     * 获取当前注册的工具列表（用于测试验证）
     * 注意：返回的是防御性副本，对副本的修改不影响已注册工具；移除请用 {@link #removeTool(String)}
     */
    public List<FunctionTool> getTools() {
        return new ArrayList<>(tools);
    }

    /**
     * 按名称移除已注册的工具（用于配置禁用等场景）
     *
     * @param toolName 工具名称
     * @return 找到并移除返回 true，不存在返回 false
     */
    public boolean removeTool(String toolName) {
        if (toolName == null) {
            return false;
        }
        boolean removed = tools.removeIf(tool -> toolName.equals(tool.getName()));
        if (removed) {
            logger.info("工具 [{}] 已移除", toolName);
        }
        return removed;
    }

    /**
     * 接入 MCP Server，自动发现并注册远端工具。
     * 调用方负责管理返回的 McpClient 生命周期（推荐 try-with-resources）。
     *
     * @param params MCP 服务器连接参数
     * @return McpClient 已建立连接的 MCP 客户端（可用于关闭）
     */
    public McpClient addMcpClient(McpClientParameters params) {
        McpClient client = new McpClient(params);
        client.connect();
        registerMcpTools(client);
        return client;
    }

    /**
     * 接入已建立的 MCP 连接（用于测试注入）
     *
     * @param client 已建立连接的 MCP 客户端
     */
    public void addMcpClient(McpClient client) {
        registerMcpTools(client);
    }

    /**
     * 将 MCP 客户端发现的远程工具注册为 FunctionTool
     */
    private void registerMcpTools(McpClient client) {
        for (McpSchema.Tool mcpTool : client.getTools()) {
            McpToolAdapter adapter = new McpToolAdapter(mcpTool, client);
            addTool(adapter);
        }
    }

    /**
     * 添加知识库，内部自动创建检索工具并注册。
     *
     * <p>与 {@link #addMcpClient(McpClientParameters)} 设计对齐：
     * 调用方只需传入 {@link KnowledgeBase} 配置对象，内部创建
     * {@link KnowbaseToolAdapter} 并注册为工具。</p>
     *
     * @param knowledgeBase 知识库配置
     * @param rerankModel   用于结果重排序的 RerankModel（可为 null）
     */
    public void addKnowbase(KnowledgeBase knowledgeBase, RerankModel rerankModel) {
        KnowbaseToolAdapter tool = new KnowbaseToolAdapter(knowledgeBase, rerankModel);
        addTool(tool);
        logger.info("知识库 [{}] 已注册为工具: {}", knowledgeBase.getName(), tool.getName());
    }

    /**
     * 根据名称在可用工具中查找
     *
     * <p>固定传 {@code readOnly=false}：只查注册表全量（技能空过滤照常），
     * 只读模式的拦截由执行兜底统一完成，保证错误文案准确（"只读模式下不可用"而非"不存在"）。</p>
     */
    private FunctionTool findToolByName(String name) {
        for (FunctionTool tool : getAvailableTools(false)) {
            if (tool.getClass().getSimpleName().equals(name) || tool.getName().equals(name)) {
                return tool;
            }
        }
        return null;
    }

    /**
     * 获取当前可用工具名称列表（用于工具不存在时反馈给模型，供其自行纠正）
     */
    private String availableToolNames(boolean readOnly) {
        List<String> names = new ArrayList<>();
        for (FunctionTool tool : getAvailableTools(readOnly)) {
            names.add(tool.getName());
        }
        return names.isEmpty() ? "无" : String.join(", ", names);
    }

    /**
     * 运行智能体
     *
     * @param sessionId 会话编号
     * @param input 输入
     */
    public AgentResponse call(String sessionId, String input) {
        List<AgentResponse> responses = callStream(sessionId, input).collectList().block();
        return mergeResponses(responses, System.currentTimeMillis());
    }

    /**
     * 流式运行智能体
     *
     * @param sessionId 会话编号
     * @param input 输入
     */
    @Override
    public Flux<AgentResponse> callStream(String sessionId, String input) {
        return callStream(sessionId, input, null);
    }

    /**
     * 流式运行智能体（携带附件：图片直传视觉模型，文档解析正文以文字注入）
     *
     * <p>图片 base64 与附件正文仅在当轮请求中发给模型，不入记忆；
     * 记忆中只保留文本与 {@code [图片: name]}/{@code [附件: name]} 占位符，避免上下文膨胀。</p>
     *
     * @param sessionId   会话编号
     * @param input       输入（可为空字符串，表示纯附件提问）
     * @param attachments 随消息发送的附件列表，可为 null
     */
    @Override
    public Flux<AgentResponse> callStream(String sessionId, String input, List<Attachment> attachments) {
        return callStream(sessionId, input, attachments, null);
    }

    /**
     * 流式运行智能体（携带附件与会话选项）
     *
     * @param sessionId   会话编号
     * @param input       输入（可为空字符串，表示纯附件提问）
     * @param attachments 随消息发送的附件列表，可为 null
     * @param options     会话选项，null = 全部默认值（只读问答等开关见 {@link CallOptions}）
     */
    public Flux<AgentResponse> callStream(String sessionId, String input, List<Attachment> attachments, CallOptions options) {

        if (sessionId == null || sessionId.isEmpty()) {
            throw new IllegalArgumentException("sessionId 不能为空");
        }

        // 只读问答开关在入口立即解析为局部变量，贯穿本次请求；
        // 若作为实例字段，单实例多会话并发时会互相覆盖（对齐 detectedLanguage 先例）
        final boolean readOnly = options != null && Boolean.TRUE.equals(options.getReadOnly());

        boolean hasAttachments = attachments != null && !attachments.isEmpty();
        // 附件以引用元数据（名称+类型）随记忆存储，正文与 base64 不入记忆；
        // 分支各赋值一次保持 effectively final，供下方 Flux.create lambda 引用
        final String memoryText = input == null ? "" : input.trim();
        final List<AttachmentRef> attachmentRefs;
        if (hasAttachments) {
            attachmentRefs = attachments.stream()
                    .map(a -> new AttachmentRef(a.name(), a.type().name()))
                    .collect(Collectors.toList());
        } else {
            attachmentRefs = null;
        }

        return Flux.create(emitter -> {
            int[] usageAccumulator = {0, 0, 0, 0};
            long startTime = System.currentTimeMillis();
            if (contextManager.getMemory() != null) {
                contextManager.getMemory().addUserMessage(sessionId, memoryText, attachmentRefs);
            }
            // 语言检测结果仅存活于本次请求，通过参数传递；
            // 若作为实例字段，单实例多会话并发时会互相覆盖导致提示词语言污染
            String replyLanguage = detectLanguage(memoryText);
            List<AgentStep> allSteps = Collections.synchronizedList(new ArrayList<>());
            List<ChatMessage> messages = initializeMessages(sessionId, input, attachments, replyLanguage, readOnly);
            runIteration(emitter, messages, new AtomicInteger(0), startTime, allSteps, sessionId, usageAccumulator, readOnly);
        });
    }

    /**
     * 初始化消息列表（前缀缓存友好排布）
     *
     * 结构与变化频率严格分层，保证跨轮请求的字节级公共前缀尽可能长：
     *
     * 1. msg[0] 静态系统提示词（角色设定/指引/记忆块），永不变化
     * 2. 历史：摘要 + 未压缩消息按原生 user/assistant 角色逐条追加，只增不改
     *    （滑窗裁剪与摘要压缩是唯一重写点，由 ContextManager 低频滞回触发）
     * 3. 当轮 user 输入，易变信息（当前时间/回复语言）作为小字附在尾部——
     *    该消息本身每轮新增，携带易变内容不破坏前缀
     *
     * @param sessionId     会话编号
     * @param input         输入
     * @param attachments   随消息发送的附件列表，可为 null
     * @param replyLanguage 本地语言检测结果（「请全程使用中文…」等指令文案，可为 null）
     * @param readOnly      只读问答开关（本次请求内有效，传递给系统提示词构建）
     */
    private List<ChatMessage> initializeMessages(String sessionId, String input, List<Attachment> attachments, String replyLanguage, boolean readOnly) {
        logger.info("[ReActAgent] initializeMessages sessionId={}", sessionId);

        List<ChatMessage> chatMessages = new ArrayList<>();
        chatMessages.add(ChatMessage.system(buildSystemPrompt(readOnly)));

        List<MemoryMessage> contextMessages = contextManager.getContextMessages(sessionId);
        logger.info("[ReActAgent] contextMessages size={}", contextMessages.size());
        for (MemoryMessage msg : contextMessages) {
            if (msg.getRole() == MemoryMessage.Role.USER) {
                chatMessages.add(ChatMessage.user(msg.getContent()));
            } else {
                chatMessages.add(ChatMessage.assistant(renderAssistantHistory(msg)));
            }
        }

        String volatileHint = buildVolatileHint(replyLanguage);
        if (attachments != null && !attachments.isEmpty()) {
            // 文档附件的正文边界块（截断到上限）；有图片时作为文本块随多模态消息发送，无图片时拼入纯文本消息
            String docBlock = buildDocumentBlock(attachments);
            boolean hasImages = attachments.stream().anyMatch(a -> a.type() == Attachment.Type.IMAGE);
            if (hasImages) {
                // 多模态消息：文字块 + 图片块 + 文档文本块，图片以 data URL 直传视觉模型
                List<ContentPart> parts = new ArrayList<>();
                if (input != null && !input.isEmpty()) {
                    parts.add(ContentPart.text(input));
                }
                for (Attachment attachment : attachments) {
                    if (attachment.type() == Attachment.Type.IMAGE) {
                        parts.add(ContentPart.imageUrl(attachment.dataUrl()));
                    }
                }
                if (!docBlock.isEmpty()) {
                    parts.add(ContentPart.text(docBlock));
                }
                parts.add(ContentPart.text(volatileHint));
                chatMessages.add(ChatMessage.userWithParts(input == null ? "" : input, parts.toArray(new ContentPart[0])));
            } else {
                chatMessages.add(ChatMessage.user(input == null ? "" : input + docBlock + volatileHint));
            }
        } else {
            chatMessages.add(ChatMessage.user(input == null ? volatileHint : input + volatileHint));
        }
        return chatMessages;
    }

    /** 附件正文注入当轮请求的上限，超出截断并标注 */
    private static final int MAX_ATTACHMENT_CONTENT_LENGTH = 50_000;

    /**
     * 构建文档附件的正文边界块（图片附件忽略），正文前后以“--- 附件: 文件名 ---”与“--- 附件结束 ---”标记包裹
     */
    private String buildDocumentBlock(List<Attachment> attachments) {
        StringBuilder block = new StringBuilder();
        for (Attachment attachment : attachments) {
            if (attachment.type() != Attachment.Type.DOCUMENT) {
                continue;
            }
            String label = attachment.name() == null || attachment.name().isEmpty() ? "未命名" : attachment.name();
            String content = attachment.parsedContent() == null ? "" : attachment.parsedContent();
            if (content.length() > MAX_ATTACHMENT_CONTENT_LENGTH) {
                content = content.substring(0, MAX_ATTACHMENT_CONTENT_LENGTH) + "\n[附件内容过长，已截断]";
            }
            block.append("\n\n--- 附件: ").append(label).append(" ---\n")
                    .append(content)
                    .append("\n--- 附件结束 ---");
        }
        return block.toString();
    }

    /**
     * 渲染历史助手消息为文本：最终回答 + ReAct 步骤详情（思考/行动/观察）。
     * 观察结果走 ragflow JSON 展平，与旧打包文本信息量对齐。
     */
    private String renderAssistantHistory(MemoryMessage msg) {
        StringBuilder sb = new StringBuilder(msg.getContent() == null ? "" : msg.getContent());
        if (msg.getSteps() != null) {
            for (AgentStep step : msg.getSteps()) {
                String stepPrefix = formatStepPrefix(step.getStepType());
                if (stepPrefix != null) {
                    String stepContent = step.getStepType() == AgentStep.StepType.OBSERVATION ? flattenRagflowJson(step.getContent()) : step.getContent();
                    sb.append("\n").append(stepPrefix).append(stepContent);
                }
            }
        }
        return sb.toString();
    }

    /**
     * 构建易变信息小字，附在当轮 user 消息尾部。
     * 该消息每轮新增，携带时间/语言等易变内容不影响前缀缓存。
     */
    private static String buildVolatileHint(String replyLanguage) {
        LocalDateTime now = LocalDateTime.now();
        String formatted = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String dayOfWeek = now.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.CHINA);
        StringBuilder hint = new StringBuilder();
        hint.append("\n\n（系统提示：当前时间 ").append(formatted).append(" ").append(dayOfWeek);
        if (replyLanguage != null) {
            hint.append("；").append(replyLanguage);
        }
        hint.append("）");
        return hint.toString();
    }

    /**
     * 格式化步骤类型前缀
     */
    private String formatStepPrefix(AgentStep.StepType stepType) {
        switch (stepType) {
            case THOUGHT:
                return "[思考] ";
            case ACTION:
                return "[行动] ";
            case OBSERVATION:
                return "[观察] ";
            case ANSWER:
                return "[回答] ";
            case ERROR:
                return "[错误] ";
            default:
                return null;
        }
    }

    /**
     * 递归执行单轮迭代（替代 while 循环）
     */
    private void runIteration(FluxSink<AgentResponse> emitter, List<ChatMessage> messages,
                              AtomicInteger iterationCount, long startTime,
                              List<AgentStep> allSteps,
                              String sessionId,
                              int[] usageAccumulator,
                              boolean readOnly) {


        int current = iterationCount.get();

        // 检查是否超过最大迭代次数
        if (current >= maxIterations) {

            String finalResponse = "达到最大迭代次数，未能得到最终答案";
            AgentStep errorStep = new AgentStep();
            errorStep.setStepType(AgentStep.StepType.ERROR);
            errorStep.setContent(finalResponse);
            allSteps.add(errorStep);

            // 保存到记忆
            if (contextManager.getMemory() != null) {
                contextManager.getMemory().addAssistantMessage(sessionId, finalResponse, new ArrayList<>(allSteps), null, null, null);
            }

            AgentResponse errorResponse = new AgentResponse();
            errorResponse.setResponseType("step");
            errorResponse.addStep(errorStep);
            errorResponse.setErrorMessage(finalResponse);
            errorResponse.setDurationMs(System.currentTimeMillis() - startTime);
            errorResponse.setAnswer(finalResponse);
            errorResponse.setSuccess(false);
            emitter.next(errorResponse);
            emitter.complete();
            return;
        }

        // 本次请求可用的工具签名（与执行侧 readOnly 过滤一致）
        List<ToolSpec> toolSpecs = new ArrayList<>();
        for (FunctionTool tool : getAvailableTools(readOnly)) {
            toolSpecs.add(tool.toToolSpec());
        }
    
        // 扩展拦截点：模型调用前（可改写消息 / 裁剪工具；改写会破坏前缀缓存命中）
        BeforeModelCallEvent beforeModelCall = new BeforeModelCallEvent(sessionId, current, messages, toolSpecs);
        eventBus.dispatch(beforeModelCall);
        List<ChatMessage> callMessages = beforeModelCall.getMessages();
        List<ToolSpec> callTools = beforeModelCall.getTools();
        long iterationStart = System.currentTimeMillis();

        // 原生 function calling：一条流两用——tool_calls 分片按 index 聚合；
        // 未出现工具调用的 content 即最终回答，实时透传（单循环制）
        StringBuilder contentBuffer = new StringBuilder();
        StringBuilder thinkingBuffer = new StringBuilder();
        StringBuilder answerBuffer = new StringBuilder();
        LinkedHashMap<Integer, ToolCallPayload> callAggregator = new LinkedHashMap<>();
        boolean[] sawToolCalls = {false};
        final ChatUsage[] streamUsage = {null};
    
        model.chatStream(callMessages, callTools).doOnNext(token -> {
    
            // 捕获 token 用量（最后一条chunk包含）
            if (token.getUsage() != null) {
                streamUsage[0] = token.getUsage();
            }
    
            if (token.getChoices() == null || token.getChoices().isEmpty()) {
                return;
            }
    
            ChatMessage msg = token.getChoices().get(0).getMessage();
            if (msg == null) {
                return;
            }
    
            // 累积思考内容（thinking 模型）
            String thinking = msg.getReasoningContent();
            if (thinking != null && !thinking.isEmpty()) {
                thinkingBuffer.append(thinking);
            }
    
            // 工具调用分片：按 index 聚合（id/name/arguments 可能分片到达）
            if (msg.getToolCalls() != null && !msg.getToolCalls().isEmpty()) {
                sawToolCalls[0] = true;
                for (ToolCallPayload delta : msg.getToolCalls()) {
                    Integer idx = delta.getIndex() != null ? delta.getIndex() : 0;
                    ToolCallPayload acc = callAggregator.get(idx);
                    if (acc == null) {
                        acc = new ToolCallPayload();
                        acc.setIndex(idx);
                        acc.setId(delta.getId());
                        acc.setName(delta.getName());
                        acc.setArguments(delta.getArguments() == null ? "" : delta.getArguments());
                        callAggregator.put(idx, acc);
                    } else {
                        if (delta.getId() != null && !delta.getId().isEmpty()) {
                            acc.setId(delta.getId());
                        }
                        if (delta.getName() != null && !delta.getName().isEmpty()) {
                            acc.setName(delta.getName());
                        }
                        if (delta.getArguments() != null) {
                            acc.appendArguments(delta.getArguments());
                        }
                    }
                }
                return;
            }
    
            // 未出现工具调用的 content = 最终回答，实时透传
            String content = msg.getContent();
            if (content != null && !content.isEmpty()) {
                contentBuffer.append(content);
                if (!sawToolCalls[0]) {
                    answerBuffer.append(content);
                    AgentResponse partialResponse = new AgentResponse();
                    partialResponse.setResponseType("answer");
                    partialResponse.setReasoningContent(thinkingBuffer.toString());
                    partialResponse.setAnswer(answerBuffer.toString());
                    emitter.next(partialResponse);
                }
            }
        }).blockLast();
    
        // 累加本次流式调用的 token 用量
        if (streamUsage[0] != null) {
            accumulateUsage(usageAccumulator, streamUsage[0]);
        }

        // 扩展观测点：模型调用后（单次调用粒度的用量 / 耗时）
        ChatUsage callUsage = streamUsage[0];
        eventBus.dispatch(new AfterModelCallEvent(sessionId, current,
                callUsage != null ? callUsage.getPromptTokens() : null,
                callUsage != null ? callUsage.getCompletionTokens() : null,
                callUsage != null ? callUsage.getCachedTokens() : null,
                !callAggregator.isEmpty(),
                System.currentTimeMillis() - iterationStart));

        List<ToolCallPayload> toolCalls = new ArrayList<>(callAggregator.values());
    
        // 无工具调用：content 即最终回答，收尾（单循环制，省去二次回答轮）
        if (toolCalls.isEmpty()) {
            finishAnswer(emitter, contentBuffer.toString(), thinkingBuffer.toString(),
                    allSteps, sessionId, usageAccumulator, startTime);
            return;
        }
    
        // 个别端点分片缺失 id 时合成，保证 assistant.tool_calls 与 tool 消息一致
        for (int i = 0; i < toolCalls.size(); i++) {
            ToolCallPayload call = toolCalls.get(i);
            if (call.getId() == null || call.getId().isEmpty()) {
                call.setId("call_" + i);
            }
        }
    
        // ===== 工具轮 =====
        
        // 意图说明在流中先于 tool_calls 到达，已按 answer 增量透传进回答区；
        // 确认是工具轮后发空 answer 增量撤回，改以 THOUGHT 步骤展示
        if (answerBuffer.length() > 0) {
            AgentResponse retract = new AgentResponse();
            retract.setResponseType("answer");
            retract.setAnswer("");
            emitter.next(retract);
        }
        
        // 推送 THOUGHT 步骤（模型发起调用前的意图说明，可能为空）
        if (contentBuffer.length() > 0) {
            AgentStep thoughtStep = new AgentStep();
            thoughtStep.setStepType(AgentStep.StepType.THOUGHT);
            thoughtStep.setContent(contentBuffer.toString());
            allSteps.add(thoughtStep);
    
            AgentResponse thoughtResponse = new AgentResponse();
            thoughtResponse.setResponseType("step");
            thoughtResponse.addStep(thoughtStep);
            emitter.next(thoughtResponse);
        }
    
        // 助手消息（带 tool_calls）入列；协议要求后续紧跟每个调用对应的 tool 消息
        messages.add(ChatMessage.assistantWithToolCalls(toolCalls));
    
        for (ToolCallPayload call : toolCalls) {
            String toolName = call.getName();
            Map<String, Object> args = parseToolArguments(call.getArguments());
            FunctionTool tool = (toolName == null || toolName.isEmpty()) ? null : findToolByName(toolName);
            String resultForModel;
            String observationContent;
    
            if (toolName == null || toolName.isEmpty()) {
                resultForModel = "错误：工具调用缺少名称，请重新调用。";
                observationContent = resultForModel;
            } else if (args == null) {
                // 参数非 JSON（推理端极少见）：作为观察结果反馈给模型自行纠正，不终止会话
                resultForModel = "错误：工具 '" + toolName + "' 的参数不是有效 JSON，请检查参数格式后重新调用。";
                observationContent = resultForModel;
            } else if (tool == null) {
                // 工具可能被动态移除或模型幻觉出工具名：反馈可用工具，模型自行纠正
                resultForModel = "错误：工具 '" + toolName + "' 不存在或已被移除。可用工具：" + availableToolNames(readOnly);
                observationContent = resultForModel;
            } else if (readOnly && !tool.isReadOnly()) {
                // 只读问答模式兜底：非只读工具不进 tools 列表，模型幻觉调用时
                // 以错误观察反馈（对齐「拒绝不是报错」语义），模型自行纠正，会话不中断
                resultForModel = "错误：当前处于只读问答模式，工具 '" + toolName
                        + "' 不可用。请仅使用查询类工具完成任务；如需修改文件或执行命令，"
                        + "请提示用户切换回智能体模式。";
                observationContent = resultForModel;
            } else {
                AgentStep actionStep = new AgentStep();
                actionStep.setStepType(AgentStep.StepType.ACTION);
                actionStep.setContent("调用工具: " + toolName);
                actionStep.setToolName(toolName);
                actionStep.setToolArgs(args);
                allSteps.add(actionStep);
    
                AgentResponse actionResponse = new AgentResponse();
                actionResponse.setResponseType("step");
                actionResponse.addStep(actionStep);
                emitter.next(actionResponse);
    
                // 扩展拦截点：工具执行前（可改写参数 / 设置 vetoReason 否决执行）
                BeforeToolCallEvent beforeTool = new BeforeToolCallEvent(sessionId, toolName, args);
                eventBus.dispatch(beforeTool);
                if (beforeTool.getVetoReason() != null && !beforeTool.getVetoReason().isEmpty()) {
                    String vetoMsg = "错误：扩展拦截了工具调用：" + beforeTool.getVetoReason();
                    observationContent = vetoMsg;
                    resultForModel = vetoMsg;
                } else {
                    if (beforeTool.getArgs() != null) {
                        args = beforeTool.getArgs();
                    }
                    long toolStart = System.currentTimeMillis();
                    // 执行工具；观察步骤保留原始结果（来源提取依赖结构化 JSON），模型侧用展平文本
                    String toolResult = tool.execute(args);
                    // 扩展拦截点：工具执行后（可改写观察结果，改写后才是模型看到的内容）
                    AfterToolCallEvent afterTool = new AfterToolCallEvent(sessionId, toolName, args, toolResult,
                            System.currentTimeMillis() - toolStart, null);
                    eventBus.dispatch(afterTool);
                    observationContent = afterTool.getResult();
                    resultForModel = flattenRagflowJson(afterTool.getResult());
                }
            }
    
            // 真实执行结果或错误反馈均推送 OBSERVATION 步骤
            AgentStep observationStep = new AgentStep();
            observationStep.setStepType(AgentStep.StepType.OBSERVATION);
            observationStep.setContent(observationContent);
            allSteps.add(observationStep);
    
            AgentResponse observationResponse = new AgentResponse();
            observationResponse.setResponseType("step");
            observationResponse.addStep(observationStep);
            emitter.next(observationResponse);
    
            // 每个调用独立以 tool 消息回传（tool_call_id 关联，兼容 DeepSeek 等严格校验）
            messages.add(ChatMessage.tool(resultForModel, call.getId()));
        }
    
        // 递归继续下一轮
        iterationCount.incrementAndGet();
        runIteration(emitter, messages, iterationCount, startTime, allSteps, sessionId, usageAccumulator, readOnly);
    }
    
    /**
     * 收尾：保存记忆并推送最终回答（单循环制下由无工具调用的 content 直出）
     */
    private void finishAnswer(FluxSink<AgentResponse> emitter, String finalAnswer, String reasoningContent,
                              List<AgentStep> allSteps, String sessionId, int[] usageAccumulator, long startTime) {
        // 构建最终累计 usage
        ChatUsage totalUsage = new ChatUsage(usageAccumulator[0], usageAccumulator[1], usageAccumulator[2]);
        totalUsage.setCachedTokens(usageAccumulator[3]);
        if (usageAccumulator[0] > 0) {
            long hitRate = Math.round(usageAccumulator[3] * 100.0 / usageAccumulator[0]);
            logger.info("[ReActAgent] 本轮用量 prompt={} completion={} cached={} 命中率={}%",
                    usageAccumulator[0], usageAccumulator[1], usageAccumulator[3], hitRate);
        }
    
        long durationMs = System.currentTimeMillis() - startTime;
    
        if (contextManager.getMemory() != null) {
            contextManager.getMemory().addAssistantMessage(sessionId, finalAnswer, new ArrayList<>(allSteps), reasoningContent, totalUsage, durationMs);
        }
    
        // 推送最终响应
        AgentResponse finalResponse = new AgentResponse();
        finalResponse.setResponseType("answer");
        finalResponse.setAnswer(finalAnswer);
        finalResponse.setReasoningContent(reasoningContent);
        finalResponse.setDurationMs(durationMs);
        finalResponse.setUsage(totalUsage);
        finalResponse.setSources(KnowledgeSourceUtil.fromSteps(allSteps));
        finalResponse.setSuccess(true);
        emitter.next(finalResponse);
    
        emitter.complete();
    }
    
    /**
     * 解析工具调用参数 JSON 为 Map，失败返回 null（由执行侧以错误观察反馈模型自纠）
     */
    private Map<String, Object> parseToolArguments(String arguments) {
        if (arguments == null || arguments.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            JSONObject json = JSON.parseObject(arguments.trim());
            Map<String, Object> argsMap = new HashMap<>();
            for (String key : json.keySet()) {
                argsMap.put(key, json.get(key));
            }
            return argsMap;
        } catch (Exception e) {
            logger.warn("工具参数 JSON 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 处理工具执行结果：当结果非常长时，按块并发总结，避免直接将超大文本注入后续推理。
     *
     * @param toolName 工具名称
     */
    private String processToolResult(String toolName, String rawResult, String originalQuestion, String currentThought, int[] usageAccumulator) {
        // 直接返回原始结果，不做分块总结
        return rawResult;
    }

    /**
     * 线程安全地累加 token 用量到累加器
     * @param accumulator [promptTokens, completionTokens, totalTokens, cachedTokens]
     * @param usage 本次调用的用量
     */
    private synchronized void accumulateUsage(int[] accumulator, ChatUsage usage) {
        if (usage.getPromptTokens() != null) {
            accumulator[0] += usage.getPromptTokens();
        }
        if (usage.getCompletionTokens() != null) {
            accumulator[1] += usage.getCompletionTokens();
        }
        if (usage.getTotalTokens() != null) {
            accumulator[2] += usage.getTotalTokens();
        }
        if (usage.getCachedTokens() != null) {
            accumulator[3] += usage.getCachedTokens();
        }
    }

    /**
     * 本地启发式语言检测（零 LLM 成本）：按 CJK 与拉丁字母占比判断回复语言指令。
     *
     * @param text 待检测文本
     * @return 「请全程使用中文思考和回答」/「Think and respond in English throughout」，无法判断返回 null
     */
    private String detectLanguage(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        int cjk = 0;
        int latin = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) {
                cjk++;
            } else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                latin++;
            }
        }
        if (cjk == 0 && latin == 0) {
            return null;
        }
        return cjk >= latin ? "请全程使用中文思考和回答" : "Think and respond in English throughout";
    }

    /**
     * 将 RagflowTool 返回的结构化 JSON 转为纯文本段落（供 LLM 上下文使用）。
     * 非 ragflow 格式则原样返回。
     */
    private String flattenRagflowJson(String content) {
        if (content == null || content.isEmpty()) return content;
        try {
            JSONObject json = JSON.parseObject(content);
            if (json != null && "ragflow".equals(json.getString("source"))) {
                JSONArray items = json.getJSONArray("items");
                if (items != null && !items.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("检索到 ").append(items.size()).append(" 条相关内容：\n\n");
                    for (int i = 0; i < items.size(); i++) {
                        JSONObject item = items.getJSONObject(i);
                        String title = item.getString("title");
                        if (title != null && !title.isEmpty()) {
                            sb.append("【").append(title).append("】\n");
                        }
                        sb.append(item.getString("content")).append("\n\n");
                    }
                    return sb.toString().trim();
                }
            }
        } catch (Exception e) {
            // 非 JSON 格式，直接返回原文
        }
        return content;
    }

    /**
     * 合并多个 AgentResponse 为一个
     */
    private AgentResponse mergeResponses(List<AgentResponse> responses, long startTime) {

        if (responses == null || responses.isEmpty()) {
            AgentResponse empty = new AgentResponse();
            empty.setErrorMessage("无响应");
            empty.setDurationMs(System.currentTimeMillis() - startTime);
            empty.setSuccess(false);
            return empty;
        }

        AgentResponse merged = new AgentResponse();

        for (AgentResponse response : responses) {
            for (AgentStep step : response.getSteps()) {
                merged.addStep(step);
            }
        }

        // 找到包含 answer 的 response
        AgentResponse answerResponse = null;
        for (int i = responses.size() - 1; i >= 0; i--) {
            AgentResponse r = responses.get(i);
            if (r.getAnswer() != null) {
                answerResponse = r;
                break;
            }
        }

        if (answerResponse != null) {
            merged.setAnswer(answerResponse.getAnswer());
            merged.setReasoningContent(answerResponse.getReasoningContent());
            merged.setErrorMessage(answerResponse.getErrorMessage());
            merged.setDurationMs(answerResponse.getDurationMs());
            merged.setSources(answerResponse.getSources());
            merged.setSuccess(answerResponse.isSuccess());
        } else {
            // fallback: 使用最后一个 response
            AgentResponse last = responses.get(responses.size() - 1);
            merged.setAnswer(last.getAnswer());
            merged.setReasoningContent(last.getReasoningContent());
            merged.setErrorMessage(last.getErrorMessage());
            merged.setDurationMs(last.getDurationMs());
            merged.setSources(last.getSources());
            merged.setSuccess(last.isSuccess());
        }

        return merged;
    }

    /**
     * 构建系统提示词（行为约定与只读模式约束；工具签名由请求 tools 数组承载）
     *
     * <p>只允许静态内容：易变信息（当前时间/回复语言）由 {@link #buildVolatileHint}
     * 附在当轮 user 消息尾部，本方法产物作为 msg[0]，字节级不变以命中前缀缓存。</p>
     */
    private String buildSystemPrompt(boolean readOnly) {
        StringBuilder prompt = new StringBuilder();
        // 首先注入用户配置的系统提示词（限制、角色定义等），确保 ReAct 推理阶段和最终回答阶段一致生效
        prompt.append(this.systemPrompt).append("\n\n");
        // 使用统一的提示词（技能列表已封装为skill-selector工具）
        prompt.append(Constant.REACT_PROMPT_NO_SKILLS);

        // 只读问答模式声明：引导模型仅检索与回答，不越界尝试写操作
        if (readOnly) {
            prompt.append("\n\n## 只读问答模式\n\n")
                  .append("当前处于只读问答模式：仅检索与回答，不修改任何文件、不执行命令。")
                  .append("如任务需要改动，给出具体建议改法，并提示用户切换回智能体模式执行。\n");
        }

        return prompt.toString();
    }

    public Memory getMemory() {
        return contextManager.getMemory();
    }
    
    public void setMemory(Memory memory) {
        this.contextManager.setMemory(memory);
    }

    public void name(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public void description(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }
    public String getSystemPrompt() {
        return systemPrompt;
    }

    // ===== ContextManager 配置方法 =====
    
    public ContextManager getContextManager() {
        return contextManager;
    }
    
    public void setContextManager(ContextManager contextManager) {
        this.contextManager = contextManager;
    }
    
    public void setKeepRecentRounds(int keepRecentRounds) {
        this.contextManager.setKeepRecentRounds(keepRecentRounds);
    }
    
    public int getKeepRecentRounds() {
        return this.contextManager.getKeepRecentRounds();
    }
    
    public void setKeepRecentToolResults(int keepRecentToolResults) {
        this.contextManager.setKeepRecentToolResults(keepRecentToolResults);
    }
    
    public int getKeepRecentToolResults() {
        return this.contextManager.getKeepRecentToolResults();
    }
    
    public void setEnableToolTrimming(boolean enableToolTrimming) {
        this.contextManager.setEnableToolTrimming(enableToolTrimming);
    }
    
    public boolean isEnableToolTrimming() {
        return this.contextManager.isEnableToolTrimming();
    }
}
