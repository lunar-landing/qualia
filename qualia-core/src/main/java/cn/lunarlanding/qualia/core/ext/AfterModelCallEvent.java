package cn.lunarlanding.qualia.core.ext;

/**
 * 模型调用后事件（观测）：单次流结束、usage 累计后触发。
 * 纯观测，不可改写；高频聚合数据请订阅本事件而非流式分片。
 */
public class AfterModelCallEvent extends AgentEvent {

    private final int iteration;
    private final Integer promptTokens;
    private final Integer completionTokens;
    private final Integer cachedTokens;
    private final boolean toolCallsRequested;
    private final long durationMs;

    public AfterModelCallEvent(String sessionId, int iteration, Integer promptTokens, Integer completionTokens,
                               Integer cachedTokens, boolean toolCallsRequested, long durationMs) {
        super(sessionId);
        this.iteration = iteration;
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.cachedTokens = cachedTokens;
        this.toolCallsRequested = toolCallsRequested;
        this.durationMs = durationMs;
    }

    public int getIteration() {
        return iteration;
    }

    public Integer getPromptTokens() {
        return promptTokens;
    }

    public Integer getCompletionTokens() {
        return completionTokens;
    }

    public Integer getCachedTokens() {
        return cachedTokens;
    }

    /** 本次调用模型是否发起了工具调用（true = 进入工具执行轮） */
    public boolean isToolCallsRequested() {
        return toolCallsRequested;
    }

    public long getDurationMs() {
        return durationMs;
    }
}
