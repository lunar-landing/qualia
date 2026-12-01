package cn.lunarlanding.qualia.core.ext;

import java.util.Map;

/**
 * 工具执行前事件（拦截）：参数解析、只读门禁通过后，execute 前触发。
 *
 * <p>监听器可改写 args（替换整个参数表），也可设置 vetoReason 否决本次执行——
 * 否决后工具不会执行，否决理由作为观察结果回传模型。
 * 否决时不触发 {@link AfterToolCallEvent}（工具未实际执行）。</p>
 */
public class BeforeToolCallEvent extends AgentEvent {

    private final String toolName;
    private Map<String, Object> args;
    private String vetoReason;

    public BeforeToolCallEvent(String sessionId, String toolName, Map<String, Object> args) {
        super(sessionId);
        this.toolName = toolName;
        this.args = args;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArgs() {
        return args;
    }

    public void setArgs(Map<String, Object> args) {
        this.args = args;
    }

    public String getVetoReason() {
        return vetoReason;
    }

    public void setVetoReason(String vetoReason) {
        this.vetoReason = vetoReason;
    }
}
