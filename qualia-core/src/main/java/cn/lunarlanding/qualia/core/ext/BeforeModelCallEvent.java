package cn.lunarlanding.qualia.core.ext;

import cn.lunarlanding.qualia.core.model.chat.ChatMessage;
import cn.lunarlanding.qualia.core.model.chat.ToolSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * 模型调用前事件（拦截）：每次调用 model.chatStream 前触发，ReAct 每轮迭代各一次。
 *
 * <p>监听器可替换 messages / 裁剪 tools（责任链按订阅顺序传递）。
 * 注意：改写 messages 会破坏前缀缓存命中，替换时建议整体替换而非就地修改。
 * 本事件不做否决——模型调用总会发生，只允许改写请求内容。</p>
 */
public class BeforeModelCallEvent extends AgentEvent {

    private final int iteration;
    private List<ChatMessage> messages;
    private List<ToolSpec> tools;

    public BeforeModelCallEvent(String sessionId, int iteration, List<ChatMessage> messages, List<ToolSpec> tools) {
        super(sessionId);
        this.iteration = iteration;
        // 派发时快照：外层列表就地增长不影响已派发事件的可见内容（改写走 setMessages 整体替换）
        this.messages = messages == null ? null : new ArrayList<>(messages);
        this.tools = tools == null ? null : new ArrayList<>(tools);
    }

    public int getIteration() {
        return iteration;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }

    public List<ToolSpec> getTools() {
        return tools;
    }

    public void setTools(List<ToolSpec> tools) {
        this.tools = tools;
    }
}
