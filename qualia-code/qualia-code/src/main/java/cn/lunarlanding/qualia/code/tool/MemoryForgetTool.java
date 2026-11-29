package cn.lunarlanding.qualia.code.tool;

import cn.lunarlanding.qualia.code.service.MemoryService;
import cn.lunarlanding.qualia.code.service.MemoryService.Memory;
import cn.lunarlanding.qualia.core.tool.Parameter;

import java.nio.file.Path;
import java.util.Map;

/**
 * memory_forget：物理删除一条记忆（不可恢复，仅响应用户明确的删除指令）。
 */
public class MemoryForgetTool extends MemoryToolSupport {

    public MemoryForgetTool(MemoryService memories, Path workspace) {
        super(memories, workspace);
        this.setName("memory_forget");
        this.setDescription("""
                按 id 删除一条长期记忆。仅在用户明确说「删掉那条记忆 / 忘掉…」时调用；\
                用户只是想暂停生效应建议其在记忆中心停用（enabled 可逆，删除不可恢复）。\
                id 从 memory_list 获取。""");
        this.setParameters(new Parameter[]{
                new Parameter("id", "目标记忆 id", "string", true),
        });
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        try {
            String id = argString(arguments, "id");
            Memory target = memories.find(id);
            if (target == null) {
                return "删除失败：记忆不存在 " + id + "（可先用 memory_list 确认 id）。";
            }
            memories.delete(id);
            return "已删除记忆 " + id + "：" + target.content;
        } catch (Exception e) {
            return "删除失败：" + e.getMessage();
        }
    }
}
