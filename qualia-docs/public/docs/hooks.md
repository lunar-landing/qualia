# 钩子事件

## 概述

Qualia 内置扩展事件系统：`AgentEventBus` 在 Agent 循环的关键决策点派发事件，扩展代码订阅事件实现观测（用量统计、审计）与拦截（改写请求、否决工具执行），无需修改框架源码。

三条铁律：

- 订阅顺序即拦截链顺序，前一个拦截器的改写是后一个的输入
- 任何监听器抛异常只记日志并跳过，绝不传染 Agent 主循环
- 事件按精确类型分发，派发时快照载荷（改写走整体替换，就地修改不影响已派发事件）

## 事件清单（v1）

| 事件 | 触发时机 | 类型 | 关键载荷 |
|------|------|------|------|
| `BeforeModelCallEvent` | 每次调用模型前（ReAct 每轮迭代各一次） | 拦截 | messages、tools（可整体替换） |
| `AfterModelCallEvent` | 单次模型流结束、usage 累计后 | 观测 | promptTokens、completionTokens、cachedTokens、toolCallsRequested、durationMs |
| `BeforeToolCallEvent` | 工具执行前 | 拦截 | toolName、args（可改写）、vetoReason（设置即否决） |
| `AfterToolCallEvent` | 工具执行返回、组装观察结果前 | 拦截 | toolName、result（可改写）、durationMs |

## 快速上手

在构建 Agent 后通过 `getEventBus()` 订阅事件：

```java
ReActAgent agent = new ReActAgent(model, memory);
agent.setSystemPrompt("你是一个专业的智能助手。");

// 观测：每轮模型调用的 token 用量与缓存命中
agent.getEventBus().subscribe(AfterModelCallEvent.class, event -> {
    System.out.printf("iteration %d prompt=%s cached=%s%n",
        event.getIteration(), event.getPromptTokens(), event.getCachedTokens());
});
```

## 拦截：否决工具执行

在 `BeforeToolCallEvent` 上设置 `vetoReason` 即可否决本次工具调用——工具不会执行，否决理由作为观察结果回传模型，由模型自行调整：

```java
agent.getEventBus().subscribe(BeforeToolCallEvent.class, event -> {
    if (event.getToolName().equals("bash")) {
        event.setVetoReason("演示环境禁止执行终端命令");
    }
});
```

被否决的调用不触发 `AfterToolCallEvent`（工具未实际执行）。

## 拦截：改写观察结果

在 `AfterToolCallEvent` 上改写 `result`，改写后的文本才是模型看到的观察内容——适合做结果脱敏、长度截断、格式增强：

```java
agent.getEventBus().subscribe(AfterToolCallEvent.class, event -> {
    String result = event.getResult();
    if (result != null && result.length() > 2000) {
        event.setResult(result.substring(0, 2000) + "\n[内容过长，已由扩展截断]");
    }
});
```

## 注意事项

- 监听器同步执行在 Agent 主循环线程内，必须快速返回，重活自行异步处理
- `BeforeModelCallEvent` 改写 messages 会破坏前缀缓存命中，改写走 `setMessages` 整体替换
- 事件按精确类型分发：订阅 `AgentEvent` 基类收不到子类事件

## 下一步

- 阅读 [工具系统](/docs/function-tool) 了解工具注册（配合 `BeforeToolCallEvent` 做权限管控）
- 阅读 [对话记忆](/docs/memory-management) 了解观察结果的持久化链路
