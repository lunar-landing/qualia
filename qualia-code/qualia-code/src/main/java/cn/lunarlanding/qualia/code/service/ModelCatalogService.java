package cn.lunarlanding.qualia.code.service;

import cn.lunarlanding.qualia.code.CodeAgentConfig;
import cn.lunarlanding.qualia.code.CodeAgentModelConfig;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.TreeSet;

@Service
public class ModelCatalogService {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public List<String> listModels(String provider, String type, String baseUrl, String apiKey, String savedName)
            throws IOException, InterruptedException {
        URI endpoint = modelsEndpoint(provider, type, baseUrl);
        String key = apiKey == null ? "" : apiKey.strip();
        if (key.isEmpty() || key.contains("****")) {
            CodeAgentModelConfig saved = CodeAgentConfig.load(null).getModelByName(savedName);
            // 保存的密钥只能用于该配置原来的端点。
            if (saved == null || !endpoint.equals(modelsEndpoint(saved.getProvider(), saved.getType(), saved.getBaseUrl()))) {
                throw new IllegalArgumentException("请填写当前服务的 API Key");
            }
            key = saved.getApiKey() == null ? "" : saved.getApiKey().strip();
        }
        if (key.isEmpty() || key.contains("****") || key.contains("${")) {
            throw new IllegalArgumentException("请填写有效的 API Key");
        }

        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + key)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("模型列表接口返回 HTTP " + response.statusCode());
        }

        JSONObject body;
        try {
            body = JSON.parseObject(response.body());
        } catch (JSONException e) {
            throw new IOException("服务商未返回有效的模型列表", e);
        }
        if (body == null || !(body.get("data") instanceof JSONArray data)) {
            throw new IOException("服务商未返回有效的模型列表");
        }
        TreeSet<String> ids = new TreeSet<>();
        for (Object item : data) {
            if (item instanceof JSONObject model && model.get("id") instanceof String id && !id.isBlank()) {
                ids.add(id);
            }
        }
        return List.copyOf(ids);
    }

    private static URI modelsEndpoint(String provider, String type, String baseUrl) {
        String chatUrl = ChatService.chatCompletionsUrl(provider, type, baseUrl);
        URI uri;
        try {
            uri = URI.create(chatUrl.substring(0, chatUrl.length() - "/chat/completions".length()) + "/models");
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Base URL 格式无效");
        }
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("Base URL 必须是 HTTP 或 HTTPS 服务地址");
        }
        return uri;
    }
}
