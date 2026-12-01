package cn.lunarlanding.qualia.core.ext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Agent 事件总线：扩展点的事件分发与订阅注册。
 *
 * <p>语义约定：</p>
 * <ul>
 *   <li>订阅按注册顺序构成责任链，前一个拦截器的改写是后一个的输入</li>
 *   <li>分发同步执行在 Agent 主循环线程内——监听器必须快速返回，重活自行异步</li>
 *   <li>异常隔离：单个监听器抛异常只记日志并跳过，绝不传染 Agent 主循环</li>
 *   <li>按事件精确类型分发（不做层级向上匹配），见各事件类 javadoc</li>
 * </ul>
 */
public class AgentEventBus {

    private static final Logger logger = LoggerFactory.getLogger(AgentEventBus.class);

    private final Map<Class<?>, CopyOnWriteArrayList<Consumer<Object>>> listeners = new ConcurrentHashMap<>();

    /**
     * 订阅事件（后注册的监听器在拦截链中靠后执行）
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void subscribe(Class<T> eventType, Consumer<T> listener) {
        listeners.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add((Consumer) listener);
    }

    /**
     * 同步分发事件到对应类型的全部监听器（异常逐个隔离）
     */
    public void dispatch(Object event) {
        if (event == null) {
            return;
        }
        CopyOnWriteArrayList<Consumer<Object>> ls = listeners.get(event.getClass());
        if (ls == null || ls.isEmpty()) {
            return;
        }
        for (Consumer<Object> listener : ls) {
            try {
                listener.accept(event);
            } catch (Exception e) {
                logger.warn("[AgentEventBus] 扩展监听器处理 {} 异常（已隔离）: {}",
                        event.getClass().getSimpleName(), e.getMessage(), e);
            }
        }
    }
}
