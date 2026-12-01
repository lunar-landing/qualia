package cn.lunarlanding.qualia.core.ext;

import cn.lunarlanding.qualia.core.agent.ReActAgent;
import cn.lunarlanding.qualia.core.memory.Memory;
import cn.lunarlanding.qualia.core.memory.impl.MemMemory;
import cn.lunarlanding.qualia.core.model.chat.ChatChoice;
import cn.lunarlanding.qualia.core.model.chat.ChatMessage;
import cn.lunarlanding.qualia.core.model.chat.ChatResponse;
import cn.lunarlanding.qualia.core.model.chat.ChatUsage;
import cn.lunarlanding.qualia.core.model.chat.ChatModel;
import cn.lunarlanding.qualia.core.model.chat.ToolSpec;
import cn.lunarlanding.qualia.core.model.chat.impl.ChatCompletions;
import cn.lunarlanding.qualia.core.tool.FunctionTool;
import cn.lunarlanding.qualia.core.tool.Parameter;
import cn.lunarlanding.qualia.core.agent.spec.AgentResponse;
import com.alibaba.fastjson2.JSON;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 事件总线集成测试：脚本化 ChatModel 驱动 ReAct 循环，验证四事件触发顺序与载荷。
 */
class AgentEventsIntegrationTest {

    /** 脚本化模型：第一轮回 tool_call，之后回最终回答，并记录每轮见到的消息 */
    static class ScriptedChatModel extends ChatCompletions {
        final List<List<ChatMessage>> seen = new ArrayList<>();
        final AtomicInteger rounds = new AtomicInteger();

        ScriptedChatModel() {
            super("test-key");
        }

        @Override
        public Flux<ChatResponse> chatStream(List<ChatMessage> messages, List<ToolSpec> tools) {
            seen.add(new ArrayList<>(messages));
            if (rounds.incrementAndGet() == 1) {
                ChatResponse chunk = new ChatResponse();
                ChatMessage msg = new ChatMessage("assistant", null, null);
                cn.lunarlanding.qualia.core.model.chat.ToolCallPayload call =
                        new cn.lunarlanding.qualia.core.model.chat.ToolCallPayload();
                call.setId("call_1");
                call.setIndex(0);
                call.setName("echo");
                call.setArguments(JSON.toJSONString(Map.of("text", "hi")));
                msg.setToolCalls(List.of(call));
                chunk.setChoices(List.of(new ChatChoice(0, msg, null)));

                ChatResponse usageChunk = new ChatResponse();
                ChatUsage usage = new ChatUsage();
                usage.setPromptTokens(100);
                usage.setCompletionTokens(10);
                usage.setTotalTokens(110);
                usage.setCachedTokens(40);
                usageChunk.setUsage(usage);
                return Flux.just(chunk, usageChunk);
            }
            ChatResponse chunk = new ChatResponse();
            ChatMessage msg = new ChatMessage("assistant", "done", null);
            chunk.setChoices(List.of(new ChatChoice(0, msg, "stop")));

            ChatResponse usageChunk = new ChatResponse();
            ChatUsage usage = new ChatUsage();
            usage.setPromptTokens(200);
            usage.setCompletionTokens(5);
            usage.setTotalTokens(205);
            usageChunk.setUsage(usage);
            return Flux.just(chunk, usageChunk);
        }
    }

    private ReActAgent newAgentWithEchoTool(ScriptedChatModel model) {
        ReActAgent agent = new ReActAgent(model, new MemMemory());
        agent.setSystemPrompt("test");
        FunctionTool echo = new FunctionTool("echo", "回显输入",
                new Parameter[]{ new Parameter("text", "文本", "string", true) }) {
            @Override
            public boolean isReadOnly() {
                return true;
            }

            @Override
            public String execute(Map<String, Object> arguments) {
                return "echo:" + arguments.get("text");
            }
        };
        agent.addTool(echo);
        return agent;
    }

    @Test
    void 四事件按顺序触发且载荷正确() {
        ScriptedChatModel model = new ScriptedChatModel();
        ReActAgent agent = newAgentWithEchoTool(model);

        List<BeforeModelCallEvent> beforeModel = new ArrayList<>();
        List<AfterModelCallEvent> afterModel = new ArrayList<>();
        List<BeforeToolCallEvent> beforeTool = new ArrayList<>();
        List<AfterToolCallEvent> afterTool = new ArrayList<>();
        agent.getEventBus().subscribe(BeforeModelCallEvent.class, beforeModel::add);
        agent.getEventBus().subscribe(AfterModelCallEvent.class, afterModel::add);
        agent.getEventBus().subscribe(BeforeToolCallEvent.class, beforeTool::add);
        agent.getEventBus().subscribe(AfterToolCallEvent.class, afterTool::add);

        AgentResponse response = agent.call("s1", "hi");
        assertEquals("done", response.getAnswer());

        // BeforeModelCall：两轮各一次，iteration 递增，消息含系统提示与用户输入
        assertEquals(2, beforeModel.size());
        assertEquals(0, beforeModel.get(0).getIteration());
        assertEquals(1, beforeModel.get(1).getIteration());
        assertEquals("test", beforeModel.get(0).getMessages().get(0).getContent().trim().split("\n")[0]);
        assertTrue(beforeModel.get(0).getMessages().get(0).getContent().startsWith("test"));
        assertTrue(beforeModel.get(1).getMessages().size() > beforeModel.get(0).getMessages().size());

        // AfterModelCall：观测载荷（含缓存命中）
        assertEquals(2, afterModel.size());
        assertEquals(100, afterModel.get(0).getPromptTokens());
        assertEquals(40, afterModel.get(0).getCachedTokens());
        assertTrue(afterModel.get(0).isToolCallsRequested());
        assertFalse(afterModel.get(1).isToolCallsRequested());
        assertTrue(afterModel.get(1).getDurationMs() >= 0);

        // BeforeToolCall：参数表
        assertEquals(1, beforeTool.size());
        assertEquals("echo", beforeTool.get(0).getToolName());
        assertEquals("hi", beforeTool.get(0).getArgs().get("text"));

        // AfterToolCall：结果与耗时
        assertEquals(1, afterTool.size());
        assertEquals("echo", afterTool.get(0).getToolName());
        assertEquals("echo:hi", afterTool.get(0).getResult());
        assertTrue(afterTool.get(0).getDurationMs() >= 0);

        // 第二轮模型看到的 tool 消息 = 工具真实结果
        List<ChatMessage> round2 = model.seen.get(1);
        assertEquals("tool", round2.get(round2.size() - 1).getRole());
        assertEquals("echo:hi", round2.get(round2.size() - 1).getContent());
    }

    @Test
    void veto后工具不执行且否决理由回传模型() {
        ScriptedChatModel model = new ScriptedChatModel();
        ReActAgent agent = newAgentWithEchoTool(model);

        AtomicReference<String> seenByModel = new AtomicReference<>();
        agent.getEventBus().subscribe(BeforeToolCallEvent.class, e -> e.setVetoReason("演示环境禁止执行"));
        agent.getEventBus().subscribe(AfterToolCallEvent.class,
                e -> { throw new AssertionError("被否决的工具调用不应触发 AfterToolCallEvent"); });

        // 捕获第二轮模型见到的 tool 消息
        agent.getEventBus().subscribe(AfterModelCallEvent.class, e -> {
            if (e.getIteration() >= 1) {
                List<ChatMessage> msgs = model.seen.get(model.seen.size() - 1);
                for (ChatMessage m : msgs) {
                    if ("tool".equals(m.getRole())) {
                        seenByModel.set(m.getContent());
                    }
                }
            }
        });

        AgentResponse response = agent.call("s1", "hi");
        assertEquals("done", response.getAnswer());
        assertTrue(seenByModel.get() != null && seenByModel.get().contains("扩展拦截了工具调用"),
                "模型应看到否决理由，实际: " + seenByModel.get());
    }

    @Test
    void 监听器异常被隔离不传染主循环() {
        ScriptedChatModel model = new ScriptedChatModel();
        ReActAgent agent = newAgentWithEchoTool(model);

        agent.getEventBus().subscribe(BeforeModelCallEvent.class, e -> { throw new RuntimeException("boom"); });
        agent.getEventBus().subscribe(BeforeToolCallEvent.class, e -> { throw new RuntimeException("boom"); });

        AgentResponse response = agent.call("s1", "hi");
        assertEquals("done", response.getAnswer());
    }
}
