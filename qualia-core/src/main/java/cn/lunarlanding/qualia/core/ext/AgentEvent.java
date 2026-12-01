package cn.lunarlanding.qualia.core.ext;

/**
 * 扩展事件基类：携带会话与时间元信息
 */
public abstract class AgentEvent {

    private final String sessionId;
    private final long timestamp;

    protected AgentEvent(String sessionId) {
        this.sessionId = sessionId;
        this.timestamp = System.currentTimeMillis();
    }

    public String getSessionId() {
        return sessionId;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
