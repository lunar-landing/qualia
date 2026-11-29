package cn.lunarlanding.qualia.code.tool;

import cn.lunarlanding.qualia.code.service.MemoryService;
import cn.lunarlanding.qualia.code.service.MemoryService.MemoryLink;
import cn.lunarlanding.qualia.core.tool.FunctionTool;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 记忆工具公共基类：持有 MemoryService 单例与当前工作区路径
 * （ChatService 每次重建实例时注入，切换工作区后工具口径自动跟随）。
 *
 * <p>写入纪律全部内嵌在工具 description——不存在 MEMORY_GUIDE 常量，
 * 单工具行为归 description，记忆块处理规则归注入块块尾。</p>
 */
abstract class MemoryToolSupport extends FunctionTool {

    protected final MemoryService memories;
    protected final Path workspace;

    protected MemoryToolSupport(MemoryService memories, Path workspace) {
        this.memories = memories;
        this.workspace = workspace;
    }

    /** 取字符串参数（null 安全，去首尾空白） */
    protected String argString(Map<String, Object> arguments, String key) {
        Object value = arguments.get(key);
        return value == null ? "" : String.valueOf(value).trim();
    }

    /**
     * scope 参数归一：缺省/当前/"project" → 当前工作区；"global" → 全局；
     * 其余按绝对路径收（跨项目写只留给 UI，工具侧基本只会传前两种）。
     */
    protected String resolveScope(String raw) {
        if (raw.isBlank() || "current".equalsIgnoreCase(raw) || "project".equalsIgnoreCase(raw)) {
            return MemoryService.normalizeScope(workspace.toString());
        }
        return MemoryService.normalizeScope(raw);
    }

    /**
     * links 参数解析："mem_a:配套约束;mem_b:同群"（分号分组、冒号分 rel，rel 可省）。
     * 只保留指向存在记忆的边，悬空引用静默丢弃并在结果里提示。
     */
    protected List<MemoryLink> parseLinks(String raw, List<String> dropped) {
        List<MemoryLink> links = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return links;
        }
        for (String pair : raw.split(";")) {
            String item = pair.trim();
            if (item.isEmpty()) {
                continue;
            }
            int sep = item.indexOf(':');
            String to = (sep < 0 ? item : item.substring(0, sep)).trim();
            String rel = sep < 0 ? "相关" : item.substring(sep + 1).trim();
            if (memories.find(to) == null) {
                dropped.add(to);
                continue;
            }
            links.add(new MemoryLink(to, rel.isEmpty() ? "相关" : rel));
        }
        return links;
    }

    /** 作用域展示标签（工具输出与注入块口径一致） */
    protected String scopeLabel(String scope) {
        return MemoryService.GLOBAL.equals(scope) ? "全局" : "项目 " + scope;
    }
}
