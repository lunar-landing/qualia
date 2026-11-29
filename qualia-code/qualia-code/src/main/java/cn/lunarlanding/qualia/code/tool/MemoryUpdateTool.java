package cn.lunarlanding.qualia.code.tool;

import cn.lunarlanding.qualia.code.service.MemoryService;
import cn.lunarlanding.qualia.code.service.MemoryService.Memory;
import cn.lunarlanding.qualia.code.service.MemoryService.MemoryLink;
import cn.lunarlanding.qualia.core.tool.Parameter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * memory_update：修改已有记忆（查重撞车时的首选动作，改比新增好）。
 */
public class MemoryUpdateTool extends MemoryToolSupport {

    public MemoryUpdateTool(MemoryService memories, Path workspace) {
        super(memories, workspace);
        this.setName("memory_update");
        this.setDescription("""
                按 id 修改已有记忆的内容/类型/作用域/关联（均可选，只改传入的字段）。\
                用户说「之前那条记忆不对/环境变了/改成…」时用本工具，而不是再存一条新的。\
                id 从 memory_list 获取；改错字、补细节、换归属（global ↔ 项目）都走本工具。\
                links 传入时会整体替换原关联（格式同 memory_save）。""");
        this.setParameters(new Parameter[]{
                new Parameter("id", "目标记忆 id（如 mem_9f3ka2）", "string", true),
                new Parameter("content", "新内容（≤500 字符，不改则省略）", "string", false),
                new Parameter("type", "preference 或 project（不改则省略）", "string", false),
                new Parameter("scope", "global 或工作区路径（不改则省略；用于把记忆迁移作用域）", "string", false),
                new Parameter("links", "整体替换关联，格式 mem_a:关系;mem_b:关系", "string", false),
        });
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        try {
            String id = argString(arguments, "id");
            List<String> dropped = new ArrayList<>();
            String linksRaw = argString(arguments, "links");
            List<MemoryLink> links = linksRaw.isBlank() ? null : parseLinks(linksRaw, dropped);
            String scope = argString(arguments, "scope");
            Memory updated = memories.update(id,
                    argString(arguments, "content"),
                    argString(arguments, "type"),
                    scope.isBlank() ? null : resolveScope(scope),
                    links);
            String tail = dropped.isEmpty() ? "" : "\n忽略悬空关联：" + String.join("、", dropped) + "。";
            return "已更新 " + updated.id + "（" + updated.type + " · " + scopeLabel(updated.scope) + "）："
                    + updated.content + tail;
        } catch (IllegalArgumentException e) {
            return "更新失败：" + e.getMessage();
        } catch (Exception e) {
            return "更新失败：" + e.getMessage();
        }
    }
}
