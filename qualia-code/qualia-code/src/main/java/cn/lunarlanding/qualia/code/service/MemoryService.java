package cn.lunarlanding.qualia.code.service;

import cn.lunarlanding.qualia.code.CodeAgentConfig;
import com.alibaba.fastjson.JSON;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 跨会话长期记忆：单文件 {@code ~/.qualia/code/memories.json}（fastjson 落盘，
 * 风格对齐 ScheduleService——单例 + public 字段视图模型 + 整文件读写）。
 *
 * <p>读写分离：写只有 memory_* 工具与 UI REST 两个入口，全部收敛到
 * {@link #persist()} 单点落盘；读不做任何状态维护——每次对话入口由
 * {@code ChatService.recomposeSystemPrompt()} 调 {@link #renderBlock(Path)}
 * 现读现拼（无状态派生，变更生效 = 下一轮对话，不挂回调）。</p>
 *
 * <p>作用域：scope 为 "global" 或工作区绝对路径（normalize 口径对齐 binding.json）。
 * 可见集 = enabled 且（global ∪ 当前工作区），system prompt、memory_list、
 * 图谱 UI 三处共用同一口径，不存在"UI 看得见但 prompt 里没有"的缝隙。</p>
 */
public class MemoryService {

    private static final Logger logger = LoggerFactory.getLogger(MemoryService.class);

    /**
     * 存储文件。必须在 INSTANCE 之前声明：单例构造立即 load() 读取此字段，
     * 声明在后则 <clinit> 文本序下 load 读到 null，首次访问即炸（对齐 ScheduleService 教训）。
     */
    private static final Path STORE_FILE = CodeAgentConfig.GLOBAL_CONFIG_DIR.resolve("memories.json");

    private static final MemoryService INSTANCE = new MemoryService();

    public static MemoryService getInstance() {
        return INSTANCE;
    }

    /** 封闭二类型（不设 reference：外部参考只是约定的一种句式） */
    public static final Set<String> TYPES = Set.of("preference", "project");
    /** 全局作用域标识；其余 scope 值均为工作区绝对路径 */
    public static final String GLOBAL = "global";

    /** 单条内容上限（字符） */
    private static final int MAX_CONTENT = 500;
    /** 单条关联上限（图谱关系边，模型保存时顺手填） */
    private static final int MAX_LINKS = 5;
    /** 注入上限：条数 / 字节（对齐 Claude Code MEMORY.md 200 行线，超限退化为截断+告警） */
    private static final int MAX_INJECT = 200;
    private static final int MAX_INJECT_BYTES = 8 * 1024;

    private MemoryService() {
        load();
    }

    // ===== 视图模型（public 字段 + fastjson 直序列化） =====

    /** 关系边：指向另一条记忆 id，rel 为动词短语（如「配套约束」「同群」），图谱浮标签用 */
    public static class MemoryLink {
        public String to;
        public String rel;

        public MemoryLink() {
        }

        public MemoryLink(String to, String rel) {
            this.to = to;
            this.rel = rel;
        }
    }

    /** 一条记忆 */
    public static class Memory {
        public String id;
        /** preference / project */
        public String type;
        /** "global" 或工作区绝对路径 */
        public String scope;
        public String content;
        /** 来源标注（对话主题 / 手动录入），仅展示审计，不参与逻辑 */
        public String source;
        public List<MemoryLink> links = new ArrayList<>();
        /** false = 注入时过滤，不删数据 */
        public boolean enabled = true;
        public long createdAt;
        /** 图谱半径分层依据：越近枢纽 = 越新 */
        public long modifiedAt;
    }

    /** 落盘根对象（version 预留迁移位） */
    public static class Store {
        public int version = 1;
        public List<Memory> memories = new ArrayList<>();
    }

    private volatile Store store = new Store();

    // ===== 存储 =====

    private void load() {
        try {
            if (!Files.exists(STORE_FILE)) {
                return;
            }
            Store parsed = JSON.parseObject(Files.readString(STORE_FILE, StandardCharsets.UTF_8), Store.class);
            if (parsed != null && parsed.memories != null) {
                store = parsed;
            }
        } catch (IOException | RuntimeException e) {
            // 文件损坏不炸进程：备份后按空库启动（记忆是增量资产，丢了也要留证据）
            logger.warn("读取 memories.json 失败，按空记忆库启动: {}", e.toString());
            try {
                Files.move(STORE_FILE, STORE_FILE.resolveSibling("memories.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
    }

    /** 唯一落盘出口：只写文件，不回调任何 prompt 刷新（正确性由每对话 recompose 保证） */
    private synchronized void persist() {
        try {
            Files.createDirectories(STORE_FILE.getParent());
            // 原子写：先落同目录临时文件再 move（对齐 WorkspaceDataStore 的防御姿势）
            Path tmp = STORE_FILE.resolveSibling("memories.json.tmp");
            Files.writeString(tmp, JSON.toJSONString(store, true), StandardCharsets.UTF_8);
            Files.move(tmp, STORE_FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new IllegalStateException("记忆落盘失败: " + e.getMessage(), e);
        }
    }

    // ===== 查询 =====

    /** 全部记忆（UI 图谱数据源：双枢纽 + 其他项目分组统计都从这里现算） */
    public List<Memory> all() {
        return List.copyOf(store.memories);
    }

    public Memory find(String id) {
        return store.memories.stream().filter(m -> m.id.equals(id)).findFirst().orElse(null);
    }

    /** 本机已用过的项目作用域（记忆中心分组、工具提示用） */
    public List<String> projectScopes() {
        return store.memories.stream()
                .map(m -> m.scope)
                .filter(s -> !GLOBAL.equals(s))
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 可见集：enabled 且（global ∪ 当前工作区）。prompt 注入、memory_list、
     * UI 当前视角三处共用——口径只有这一行。
     */
    public List<Memory> visible(Path workspacePath) {
        String ws = normalizeScope(workspacePath.toString());
        return store.memories.stream()
                .filter(m -> m.enabled)
                .filter(m -> GLOBAL.equals(m.scope) || normalizeScope(m.scope).equals(ws))
                .sorted(Comparator.comparing((Memory m) -> m.type).thenComparing(m -> -m.modifiedAt))
                .toList();
    }

    // ===== 写入（两个入口共用，校验失败抛 IllegalArgumentException） =====

    /**
     * 新建记忆。scope 传 "global" 或工作区路径（null/空 = 调用方缺省，由工具层填当前工作区）；
     * links 原样收录（仅保留指向存在记忆的边，悬空边渲染时过滤）。
     */
    public Memory save(String content, String type, String scope, String source, List<MemoryLink> links) {
        String text = require(content);
        requireType(type);
        Memory m = new Memory();
        m.id = "mem_" + UUID.randomUUID().toString().substring(0, 6);
        m.type = type;
        m.scope = normalizeScope(scope == null || scope.isBlank() ? GLOBAL : scope);
        m.content = text;
        m.source = source == null || source.isBlank() ? "手动录入" : source.trim();
        m.links = sanitizeLinks(links);
        m.enabled = true;
        m.createdAt = m.modifiedAt = System.currentTimeMillis();
        synchronized (this) {
            store.memories.add(m);
            persist();
        }
        return m;
    }

    /** 修改内容/类型/作用域/关联（null = 保持不变；enabled 走 setEnabled 单独口） */
    public Memory update(String id, String content, String type, String scope, List<MemoryLink> links) {
        Memory m = requireFound(id);
        synchronized (this) {
            if (content != null && !content.isBlank()) {
                m.content = require(content);
            }
            if (type != null && !type.isBlank()) {
                requireType(type);
                m.type = type;
            }
            if (scope != null && !scope.isBlank()) {
                m.scope = normalizeScope(scope);
            }
            if (links != null) {
                m.links = sanitizeLinks(links);
            }
            m.modifiedAt = System.currentTimeMillis();
            persist();
        }
        return m;
    }

    /** 启停（停用 = 从可见集过滤，数据保留，错了还能翻案） */
    public Memory setEnabled(String id, boolean enabled) {
        Memory m = requireFound(id);
        synchronized (this) {
            m.enabled = enabled;
            m.modifiedAt = System.currentTimeMillis();
            persist();
        }
        return m;
    }

    /** 物理删除（引用它的悬空边在渲染/列表时过滤，不级联） */
    public boolean delete(String id) {
        synchronized (this) {
            boolean removed = store.memories.removeIf(m -> m.id.equals(id));
            if (removed) {
                persist();
            }
            return removed;
        }
    }

    // ===== 注入块生成（每对话 recompose 调用） =====

    /**
     * 渲染 system prompt 尾部「## 长期记忆」区块：无可见记忆返回空串（整块不拼）。
     * 块尾两行处理规则随数据注入——不存在独立的 MEMORY_GUIDE 常量，
     * 写入纪律在工具 description，处理规则在这里。
     */
    public String renderBlock(Path workspacePath) {
        List<Memory> visible = visible(workspacePath);
        if (visible.isEmpty()) {
            return "";
        }
        String ws = normalizeScope(workspacePath.toString());
        StringBuilder sb = new StringBuilder("\n\n## 长期记忆（本机跨会话沉淀）\n");
        int bytes = 0;
        int injected = 0;
        for (Memory m : visible) {
            String line = "- [" + m.type + "]（" + (GLOBAL.equals(m.scope) ? "全局" : "本项目") + "）" + m.content + "\n";
            bytes += line.getBytes(StandardCharsets.UTF_8).length;
            if (injected >= MAX_INJECT || bytes > MAX_INJECT_BYTES) {
                break;
            }
            sb.append(line);
            injected++;
        }
        if (injected < visible.size()) {
            // v1 只做截断 + 告警；v2 超限退化为索引模式（memory_read 按需取全文）
            logger.warn("记忆注入超限截断：可见 {} 条，实际注入 {} 条（上限 {} 条 / {}KB）",
                    visible.size(), injected, MAX_INJECT, MAX_INJECT_BYTES / 1024);
            sb.append("（另有 ").append(visible.size() - injected).append(" 条较旧记忆未注入）\n");
        }
        sb.append("处理规则：记忆与本轮用户明确指令冲突时以本轮为准，并建议用户 memory_update 修正；")
                .append("不要向用户复述记忆内容；发现记忆已过时，建议用户停用或删除。");
        return sb.toString();
    }

    // ===== 校验与工具方法 =====

    /** scope 归一口径：绝对路径 + normalize（对齐 binding.json 存储值），global 原样 */
    public static String normalizeScope(String scope) {
        if (scope == null || GLOBAL.equals(scope)) {
            return GLOBAL;
        }
        return Paths.get(scope).toAbsolutePath().normalize().toString();
    }

    private List<MemoryLink> sanitizeLinks(List<MemoryLink> links) {
        List<MemoryLink> out = new ArrayList<>();
        if (links == null) {
            return out;
        }
        for (MemoryLink l : links) {
            if (l == null || l.to == null || l.to.isBlank()) {
                continue;
            }
            if (out.size() >= MAX_LINKS) {
                break;
            }
            out.add(new MemoryLink(l.to.trim(), l.rel == null ? "相关" : l.rel.trim()));
        }
        return out;
    }

    private String require(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("记忆内容不能为空");
        }
        String text = content.trim();
        if (text.length() > MAX_CONTENT) {
            throw new IllegalArgumentException("记忆内容超过 " + MAX_CONTENT + " 字符，一条只说一件事");
        }
        return text;
    }

    private void requireType(String type) {
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("类型必须是 preference 或 project，当前: " + type);
        }
    }

    private Memory requireFound(String id) {
        Memory m = id == null ? null : find(id);
        if (m == null) {
            throw new IllegalArgumentException("记忆不存在: " + id);
        }
        return m;
    }
}
