package cn.lunarlanding.qualia.code.tool;

import cn.lunarlanding.qualia.code.service.MemoryService;
import cn.lunarlanding.qualia.code.service.MemoryService.Memory;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * memory_list：查当前可见记忆（全局 + 本项目，含停用条目），保存前查重的好帮手。
 * 与注入块同一副可见集口径（enabled 与否仅影响注入，查重需要看见停用项）。
 */
public class MemoryListTool extends MemoryToolSupport {

    public MemoryListTool(MemoryService memories, Path workspace) {
        super(memories, workspace);
        this.setName("memory_list");
        this.setDescription("""
                列出本机当前可见的长期记忆（全局 + 本项目，含已停用条目及其 id）。\
                memory_save 前必用：有同主题记忆时改走 memory_update，不要重复存；\
                memory_update / memory_forget 的 id 参数也从这里获取。""");
        this.setParameters(new cn.lunarlanding.qualia.core.tool.Parameter[]{});
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String ws = MemoryService.normalizeScope(workspace.toString());
        List<Memory> scopeMemories = memories.all().stream()
                .filter(m -> MemoryService.GLOBAL.equals(m.scope)
                        || MemoryService.normalizeScope(m.scope).equals(ws))
                .toList();
        if (scopeMemories.isEmpty()) {
            return "当前没有任何记忆（全局与本项目均为空）。";
        }
        StringBuilder sb = new StringBuilder("共 ").append(scopeMemories.size()).append(" 条可见记忆：\n");
        for (Memory m : scopeMemories) {
            sb.append("- ").append(m.id)
                    .append(" [").append(m.type).append("]（")
                    .append(MemoryService.GLOBAL.equals(m.scope) ? "全局" : "本项目").append("）")
                    .append(m.content);
            if (!m.enabled) {
                sb.append("〔已停用〕");
            }
            if (!m.links.isEmpty()) {
                sb.append(" 关联: ");
                m.links.forEach(l -> sb.append(l.to).append('(').append(l.rel).append(") "));
            }
            sb.append('\n');
        }
        List<String> otherScopes = memories.projectScopes().stream()
                .filter(s -> !MemoryService.normalizeScope(s).equals(ws))
                .toList();
        if (!otherScopes.isEmpty()) {
            sb.append("\n另有 ").append(otherScopes.size()).append(" 个其他项目的记忆（本工具不可见、不注入）：")
                    .append(String.join("、", otherScopes)).append("。");
        }
        return sb.toString().stripTrailing();
    }

    /** 只读工具：问答模式保留 */
    @Override
    public boolean isReadOnly() {
        return true;
    }
}
