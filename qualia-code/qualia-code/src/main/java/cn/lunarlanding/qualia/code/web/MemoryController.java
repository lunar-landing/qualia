package cn.lunarlanding.qualia.code.web;

import cn.lunarlanding.qualia.code.service.MemoryService;
import cn.lunarlanding.qualia.code.service.MemoryService.Memory;
import cn.lunarlanding.qualia.code.service.MemoryService.MemoryLink;
import com.alibaba.fastjson.JSON;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 长期记忆 API：列表 / 新建 / 修改 / 启停 / 删除。
 * 列表返回全量（含停用与其他项目记忆），图谱双枢纽分组与项目计数由前端现算；
 * 写操作失败（内容超长、类型非法、id 不存在）统一 400 + error 文案。
 */
@RestController
@RequestMapping("/api/memories")
public class MemoryController {

    /** 全部记忆 + 本机项目作用域清单 */
    @GetMapping
    public ResponseEntity<Map<String, Object>> list() {
        MemoryService memories = MemoryService.getInstance();
        List<Memory> all = memories.all();
        return ResponseEntity.ok(Map.of(
                "memories", all,
                "projectScopes", memories.projectScopes()));
    }

    /** 新建（body: {@code {content, type, scope?, source?, links?}}；scope 空 = global） */
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        try {
            Memory m = MemoryService.getInstance().save(
                    str(body.get("content")),
                    str(body.get("type")),
                    str(body.get("scope")),
                    str(body.get("source")),
                    parseLinks(body.get("links")));
            return ResponseEntity.ok(m);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** 修改内容/类型/作用域/关联（body 均可选，缺省 = 保持不变；links 传入则整体替换） */
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        try {
            Memory m = MemoryService.getInstance().update(
                    id,
                    str(body.get("content")),
                    str(body.get("type")),
                    str(body.get("scope")),
                    body.containsKey("links") ? parseLinks(body.get("links")) : null);
            return ResponseEntity.ok(m);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** 启停（body: {@code {enabled}}；停用 = 从可见集过滤，数据保留） */
    @PatchMapping("/{id}/enabled")
    public ResponseEntity<?> setEnabled(@PathVariable String id, @RequestBody Map<String, Object> body) {
        boolean enabled = Boolean.parseBoolean(String.valueOf(body.get("enabled")));
        try {
            return ResponseEntity.ok(MemoryService.getInstance().setEnabled(id, enabled));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** 物理删除（不级联，悬空边由读取端过滤） */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable String id) {
        boolean removed = MemoryService.getInstance().delete(id);
        return ResponseEntity.ok(Map.of("success", removed));
    }

    private static List<MemoryLink> parseLinks(Object raw) {
        if (raw == null) {
            return List.of();
        }
        // body 里的 links 是 List<Map>，经 fastjson 一轮转成类型化列表（校验交给 sanitizeLinks）
        return JSON.parseArray(JSON.toJSONString(raw), MemoryLink.class);
    }

    private static String str(Object raw) {
        return raw == null ? null : String.valueOf(raw);
    }
}
