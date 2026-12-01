package cn.lunarlanding.qualia.core.ext;

import java.util.Map;

/**
 * 工具执行后事件（拦截）：execute 返回、组装 OBSERVATION 前触发。
 *
 * <p>监听器可改写 result（改写后的文本才是模型看到的观察结果）。
 * 被否决未执行的工具调用不触发本事件。</p>
 */
public class AfterToolCallEvent extends AgentEvent {

    private final String toolName;
    private final Map<String, Object> args;
    private String result;
    private final long durationMs;
    private final String error;

    public AfterToolCallEvent(String sessionId, String toolName, Map<String, Object> args,
                              String result, long durationMs, String error) {
        super(sessionId);
        this.toolName = toolName;
        this.args = args;
        this.result = result;
        this.durationMs = durationMs;
        this.error = error;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArgs() {
        return args;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public long getDurationMs() {
        return durationMs;
    }

    /** 执行失败时的错误信息，成功为 null */
    public String getError() {
        return error;
    }
}
