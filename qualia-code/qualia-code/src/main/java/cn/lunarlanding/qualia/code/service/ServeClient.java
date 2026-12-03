package cn.lunarlanding.qualia.code.service;

import cn.lunarlanding.qualia.core.agent.spec.AgentResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * serve 客户端：TUI/CLI 作为瘦客户端经本地 HTTP API 使用 Agent 能力。
 *
 * <p>serve 常驻服务持有全部业务状态（会话/记忆/调度），本类只做 HTTP/SSE 转发与
 * AgentResponse 反序列化，客户端进程自身不含业务逻辑。</p>
 */
public class ServeClient {

    private final HttpClient http;
    private final String base;

    public ServeClient(String base) {
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }

    /** serve 存活探测 */
    public boolean alive() {
        try {
            HttpResponse<String> r = http.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/config/model"))
                            .timeout(Duration.ofSeconds(2)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            return r.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    /** 会话列表：[{id,title,createdAt,workspace,locked}] */
    public JSONArray sessions() {
        return JSON.parseArray(get("/api/chat/sessions"));
    }

    /** 新建会话，返回会话 id */
    public String createSession(String title) {
        JSONObject body = new JSONObject();
        if (title != null && !title.isEmpty()) {
            body.put("title", title);
        }
        JSONObject res = JSON.parseObject(post("/api/chat/sessions", body));
        return res.getString("id");
    }

    /** 绑定会话工作空间（POST /api/chat/sessions/{id}/bind，body {"workspace": path}）；须在首条消息前调用，有对话后锁定 */
    public void bindSession(String sessionId, String workspace) {
        JSONObject body = new JSONObject();
        body.put("workspace", workspace);
        post("/api/chat/sessions/" + sessionId + "/bind", body);
    }

    /** 当前模型名（GET /api/config/model → name） */
    public String currentModelName() {
        JSONObject res = JSON.parseObject(get("/api/config/model"));
        return res != null && res.getBooleanValue("configured") ? res.getString("name") : "";
    }

    /** 已配置模型列表：[{name,provider,model,...}] */
    public JSONArray models() {
        JSONObject res = JSON.parseObject(get("/api/config"));
        return res == null ? new JSONArray() : res.getJSONArray("models");
    }

    /** 内置工具清单：[{name,description,category}] */
    public JSONArray tools() {
        return JSON.parseArray(get("/api/config/tools"));
    }

    /** 运行时 Agent 工具清单（含技能/MCP 注册结果）：[name] */
    public List<String> agentTools() {
        JSONArray arr = JSON.parseArray(get("/api/chat/tools"));
        List<String> names = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            names.add(arr.getString(i));
        }
        return names;
    }

    /**
     * 流式对话：POST /api/chat/stream，逐事件回调 AgentResponse（含 usage）。
     * 阻塞至流结束；model 非空时服务端在该轮切换模型；readOnly 仅开放查询类工具。
     */
    public void streamChat(String sessionId, String message, String model, boolean readOnly,
                           Consumer<AgentResponse> onEvent) {
        JSONObject body = new JSONObject();
        body.put("sessionId", sessionId);
        body.put("message", message);
        if (model != null && !model.isEmpty()) {
            body.put("model", model);
        }
        body.put("readOnly", readOnly);

        HttpRequest req = HttpRequest.newBuilder(URI.create(base + "/api/chat/stream"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofMinutes(30))
                .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString()))
                .build();
        try {
            HttpResponse<java.util.stream.Stream<String>> resp = http.send(req,
                    HttpResponse.BodyHandlers.ofLines());
            if (resp.statusCode() != 200) {
                throw new IllegalStateException("serve 返回 " + resp.statusCode());
            }
            StringBuilder data = new StringBuilder();
            resp.body().forEach(line -> {
                if (line.isEmpty()) {
                    dispatchData(data, onEvent);
                    data.setLength(0);
                } else if (line.startsWith("data:")) {
                    data.append(line.substring(5).trim());
                }
            });
            dispatchData(data, onEvent);
        } catch (java.io.IOException | InterruptedException e) {
            throw new RuntimeException("serve 流式调用失败：" + e.getMessage(), e);
        }
    }

    private void dispatchData(StringBuilder data, Consumer<AgentResponse> onEvent) {
        if (data.length() == 0) {
            return;
        }
        String payload = data.toString();
        if ("[DONE]".equals(payload)) {
            return;
        }
        try {
            onEvent.accept(JSON.parseObject(payload, AgentResponse.class));
        } catch (Exception ignore) {
            // keepalive/非 AgentResponse 事件跳过
        }
    }

    private String get(String path) {
        try {
            HttpResponse<String> r = http.send(
                    HttpRequest.newBuilder(URI.create(base + path))
                            .timeout(Duration.ofSeconds(15)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                throw new IllegalStateException("GET " + path + " → " + r.statusCode());
            }
            return r.body();
        } catch (java.io.IOException | InterruptedException e) {
            throw new RuntimeException("serve 调用失败：" + path, e);
        }
    }

    private String post(String path, JSONObject body) {
        try {
            HttpResponse<String> r = http.send(
                    HttpRequest.newBuilder(URI.create(base + path))
                            .header("Content-Type", "application/json")
                            .timeout(Duration.ofSeconds(15))
                            .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString()))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                throw new IllegalStateException("POST " + path + " → " + r.statusCode());
            }
            return r.body();
        } catch (java.io.IOException | InterruptedException e) {
            throw new RuntimeException("serve 调用失败：" + path, e);
        }
    }

    /** 便捷：会话列表转 {id→title} 有序行 */
    public List<JSONObject> sessionsRows() {
        JSONArray arr = sessions();
        List<JSONObject> rows = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            rows.add(arr.getJSONObject(i));
        }
        return rows;
    }
}
