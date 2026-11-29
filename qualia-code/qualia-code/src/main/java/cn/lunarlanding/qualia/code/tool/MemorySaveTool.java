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
 * memory_save：存一条长期记忆（写侧，只读问答模式自动拦截）。
 * 触发时机与写入纪律都在 description——只有用户明说才存。
 */
public class MemorySaveTool extends MemoryToolSupport {

    public MemorySaveTool(MemoryService memories, Path workspace) {
        super(memories, workspace);
        this.setName("memory_save");
        this.setDescription("""
                保存一条跨会话长期记忆。仅在用户明确提出「记住… / 以后都… / 下次…」或纠正你的行为时调用，不要主动沉淀。\
                写入前三纪律：① 代码可推导、搜索可查到的不存；② 与 AGENT.md 静态规范重复的不存；③ 先用 memory_list 查重，已有同主题记忆改走 memory_update。\
                一条只说一件事（≤500 字符）。type：preference=用户偏好/习惯/禁令（换个项目仍成立），project=当前项目的决策与约定（含「去哪找什么」类信息位置）。\
                scope 传 global（全局）或省略（存到当前项目）。""");
        this.setParameters(new Parameter[]{
                new Parameter("content", "记忆内容，一条只说一件事（≤500 字符）", "string", true),
                new Parameter("type", "preference（偏好）或 project（项目约定）", "string", true),
                new Parameter("scope", "global = 全局；省略 = 当前工作区项目", "string", false),
                new Parameter("links", "关联的已有记忆 id，格式 mem_a:关系;mem_b:关系（关系为短动词短语，如 配套约束/同群），可省", "string", false),
        });
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        try {
            List<String> dropped = new ArrayList<>();
            List<MemoryLink> links = parseLinks(argString(arguments, "links"), dropped);
            Memory saved = memories.save(argString(arguments, "content"),
                    argString(arguments, "type"),
                    resolveScope(argString(arguments, "scope")),
                    "用户指令 · 会话",
                    links);
            StringBuilder sb = new StringBuilder("已保存记忆 ").append(saved.id)
                    .append("（").append(saved.type).append(" · ").append(scopeLabel(saved.scope)).append("）：")
                    .append(saved.content);
            if (!dropped.isEmpty()) {
                sb.append("\n忽略悬空关联：").append(String.join("、", dropped)).append("（id 不存在）。");
            }
            return sb.toString();
        } catch (IllegalArgumentException e) {
            return "保存失败：" + e.getMessage();
        } catch (Exception e) {
            return "保存失败：" + e.getMessage();
        }
    }
}
