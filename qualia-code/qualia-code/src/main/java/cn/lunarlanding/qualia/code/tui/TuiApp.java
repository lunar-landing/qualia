package cn.lunarlanding.qualia.code.tui;

import cn.lunarlanding.qualia.code.CodeAgentCli;
import cn.lunarlanding.qualia.code.service.ServeClient;
import cn.lunarlanding.qualia.core.agent.spec.AgentStep;
import cn.lunarlanding.qualia.core.agent.spec.AgentResponse;
import cn.lunarlanding.qualia.core.model.chat.ChatUsage;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Qualia Code TUI 主循环：Claude Code 风格终端交互。
 *
 * <p>视觉语言：❯ 提示符、✻ 思考转轮、⏺ 工具调用 + ⎿ 缩进结果、
 * 暖橙强调色、圆角欢迎框。JLine 提供行编辑与输入历史（↑↓）。</p>
 */
public class TuiApp {

    // 产品主色调：终端薄荷绿 #4ade80（与文档站/README 架构图同源）；真彩 ANSI，旧终端就近降级
    private static final String ACCENT = "\u001b[38;2;74;173;128m";
    private static final String ACCENT_DIM = "\u001b[38;2;46;125;79m";
    private static final String DIM = "\u001b[2m";
    private static final String RESET = "\u001b[0m";
    private static final String BOLD = "\u001b[1m";
    private static final String RED = "\u001b[91m";
    private static final String CLEAR_LINE = "\r\u001b[2K";

    private static final String VERSION = CodeAgentCli.VERSION;

    /** 行内 markdown：`代码` / **粗体** */
    private static final Pattern INLINE_MD = Pattern.compile("(`[^`]+`|\\*\\*[^*]+\\*\\*)");

    private final Path workspacePath;
    private final ServeClient serve;
    private String sessionId;
    private String model;
    private String modelName;
    private boolean readOnly = false;
    private long totalPrompt;
    private long totalCached;
    private long totalCompletion;
    /** 本轮最后一次出现的用量（AgentResponse.usage，轮末并入累计） */
    private ChatUsage turnUsage;
    /** 流式回答增量基线（answer 事件为全量累计文本，按增量打印） */
    private int renderDelta;
    /** 刚打印过工具行（⏺/⎿），下一段输出前需空行分隔 */
    private boolean toolOutputPending;
    /** 答案行缓冲：整行才渲染（markdown 语法不截半截） */
    private final StringBuilder lineBuf = new StringBuilder();
    /** 围栏代码块内状态 */
    private boolean inCodeBlock = false;
    /** 连续工具组：无叙述分隔的工具调用追加在同一 ⏺ 行，组结束才打 ⎿ 汇总行 */
    private final List<Integer> groupSizes = new ArrayList<>();
    private boolean groupActive = false;

    private Terminal terminal;
    private LineReader reader;

    public TuiApp(Path workspacePath, ServeClient serve) {
        this.workspacePath = workspacePath;
        this.serve = serve;
    }

    public void run() {
        try {
            // 强制 UTF-8：JDK 17 在中文 Windows 默认 GBK，终端为 65001 时输出会乱码
            terminal = TerminalBuilder.builder().system(true).encoding(java.nio.charset.StandardCharsets.UTF_8).build();
        } catch (Exception e) {
            terminal = null;
        }
        reader = LineReaderBuilder.builder().terminal(terminal).build();

        modelName = serve.currentModelName();
        printWelcome();
        loop();
    }

    // ===== 欢迎框（Claude Code 式圆角框） =====

    private void printWelcome() {
        String workspace = workspacePath.toAbsolutePath().toString();
        String[] art = {
                " ██████╗ ██╗   ██╗ █████╗ ██╗     ██╗ █████╗ ",
                "██╔═══██╗██║   ██║██╔══██╗██║     ██║██╔══██╗",
                "██║   ██║██║   ██║███████║██║     ██║███████║",
                "██║▄▄ ██║██║   ██║██╔══██║██║     ██║██╔══██║",
                "╚██████╔╝╚██████╔╝██║  ██║███████╗██║██║  ██║",
                " ╚══▀▀═╝  ╚═════╝ ╚═╝  ╚═╝╚══════╝╚═╝╚═╝  ╚═╝",
        };
        println("");
        for (String line : art) {
            println(ACCENT_DIM + line + RESET);
        }
        println("");
        println(" " + ACCENT + "QUALIA CODE · TUI" + RESET + DIM + " ── "
                + serve.agentTools().size() + " tools · " + modelName + RESET);
        println("");
        println(DIM + " workspace: " + workspace + RESET);
        println("");
    }

    private void println(String s) {
        terminal.writer().println(s);
        terminal.writer().flush();
    }

    private void print(String s) {
        terminal.writer().print(s);
        terminal.writer().flush();
    }

    // ===== 主循环 =====

    private void loop() {
        while (true) {
            String prompt = ACCENT + "❯ " + RESET;
            String input;
            try {
                input = reader.readLine(prompt).trim();
            } catch (org.jline.reader.EndOfFileException e) {
                break;
            } catch (Exception e) {
                println(RED + "读取输入失败：" + e.getMessage() + RESET);
                continue;
            }
            if (input.isEmpty()) {
                continue;
            }
            if (input.startsWith("/")) {
                if (dispatchSlash(input)) {
                    break;
                }
                continue;
            }
            if (sessionId == null) {
                sessionId = ensureSession(null);
            }
            runTurn(input);
        }
        println(DIM + "会话与记忆已落盘，再见。" + RESET);
    }

    /**
     * 新建会话并绑定启动目录为工作空间根（绑定须在首条消息前，产生对话后锁定）。
     * 绑定失败不阻断使用——会话回退为派生沙箱语义，与旧行为一致。
     */
    private String ensureSession(String title) {
        String sid = serve.createSession(title);
        try {
            serve.bindSession(sid, workspacePath.toAbsolutePath().toString());
        } catch (Exception e) {
            println(DIM + "工作空间绑定失败（回退默认沙箱）：" + e.getMessage() + RESET);
        }
        return sid;
    }

    // ===== 单轮（✻ 思考中 → 流式渲染 → 用量行） =====

    private void runTurn(String input) {
        if (sessionId == null) {
            sessionId = ensureSession(null);
        }
        renderDelta = 0;
        toolOutputPending = false;
        lineBuf.setLength(0);
        inCodeBlock = false;
        turnUsage = null;

        println("");
        print(DIM + ACCENT + "✻ " + RESET + DIM + "思考中…");

        AtomicBoolean first = new AtomicBoolean(true);
        try {
            serve.streamChat(sessionId, input, model, readOnly, response -> {
                if (first.compareAndSet(true, false)) {
                    print(CLEAR_LINE);
                }
                if (response.getUsage() != null) {
                    turnUsage = response.getUsage();
                }
                render(response);
            });
        } catch (Exception e) {
            flushToolGroup();
            print(CLEAR_LINE);
            lineBuf.setLength(0);
            println(RED + "✻ 本轮异常：" + e.getMessage() + RESET);
            return;
        }

        if (turnUsage != null) {
            if (turnUsage.getPromptTokens() != null) totalPrompt += turnUsage.getPromptTokens();
            if (turnUsage.getCompletionTokens() != null) totalCompletion += turnUsage.getCompletionTokens();
            if (turnUsage.getCachedTokens() != null) totalCached += turnUsage.getCachedTokens();
            turnUsage = null;
        }
        flushToolGroup();
        if (lineBuf.length() > 0) {
            emitLine(lineBuf.toString());
            lineBuf.setLength(0);
        }
        println("");
        println("");
    }

    // ===== 渲染（⏺ 工具调用 / ⎿ 结果缩进，Claude Code 式） =====

    private void render(AgentResponse response) {
        if ("step".equals(response.getResponseType()) && response.getSteps() != null) {
            for (AgentStep step : response.getSteps()) {
                switch (step.getStepType()) {
                    case ACTION -> {
                        if (groupActive) {
                            // 连续工具：追加在同一行
                            print(DIM + " → " + RESET + BOLD + step.getToolName() + RESET);
                        } else {
                            if (toolOutputPending) {
                                println("");
                                toolOutputPending = false;
                            }
                            print(BOLD + step.getToolName() + RESET);
                            groupActive = true;
                            groupSizes.clear();
                        }
                    }
                    case OBSERVATION -> {
                        String c = step.getContent() == null ? "" : step.getContent();
                        if (groupActive) {
                            groupSizes.add(c.length());
                        } else {
                            println(DIM + "  ⎿ 完成（" + c.length() + " 字）" + RESET);
                            toolOutputPending = true;
                        }
                    }
                    case ERROR -> {
                        flushToolGroup();
                        if (toolOutputPending) {
                            println("");
                            toolOutputPending = false;
                        }
                        println(RED + "[错误] " + step.getContent() + RESET);
                        toolOutputPending = true;
                    }
                    default -> { }
                }
            }
        } else if ("answer".equals(response.getResponseType())) {
            String answer = response.getAnswer();
            if (answer == null || answer.isEmpty()) {
                // 空 answer = 工具轮撤回信号：半行先落行，重置增量基线（下一轮 answer 从零重新累计）
                flushToolGroup();
                if (lineBuf.length() > 0) {
                    emitLine(lineBuf.toString());
                    lineBuf.setLength(0);
                }
                renderDelta = 0;
                toolOutputPending = false;
                inCodeBlock = false;
                println("");
            } else if (answer.length() > renderDelta) {
                flushToolGroup();
                lineBuf.append(answer, renderDelta, answer.length());
                renderDelta = answer.length();
                int idx;
                while ((idx = lineBuf.indexOf("\n")) >= 0) {
                    String line = lineBuf.substring(0, idx);
                    lineBuf.delete(0, idx + 1);
                    emitLine(line);
                }
            }
        }
    }

    /** 结束当前工具组：换行结束 ⏺ 行；单工具保留 ⎿ 完成行，多工具组不显汇总 */
    private void flushToolGroup() {
        if (!groupActive) {
            return;
        }
        println("");
        if (groupSizes.size() == 1) {
            println(DIM + "  ⎿ 完成（" + groupSizes.get(0) + " 字）" + RESET);
        }
        groupSizes.clear();
        groupActive = false;
        toolOutputPending = true;
    }

    /** 渲染一行答案：markdown 样式化 + 打字机输出 */
    private void emitLine(String line) {
        if (toolOutputPending) {
            println("");
            toolOutputPending = false;
        }
        if (line.isEmpty()) {
            println("");
            return;
        }
        if (line.startsWith("```")) {
            inCodeBlock = !inCodeBlock;
            println(DIM + line + RESET);
            return;
        }
        String styled;
        if (inCodeBlock) {
            styled = ACCENT + "  " + line + RESET;
        } else if (line.matches("#{1,6} .*")) {
            styled = BOLD + line + RESET;
        } else {
            styled = styleInline(line);
        }
        typeOut(styled);
    }

    /** 行内样式：`代码` → 主题绿，**粗体** → 加粗 */
    private String styleInline(String line) {
        Matcher m = INLINE_MD.matcher(line);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(line, last, m.start());
            String tok = m.group();
            if (tok.charAt(0) == '`') {
                out.append(ACCENT).append(tok, 1, tok.length() - 1).append(RESET);
            } else {
                out.append(BOLD).append(tok, 2, tok.length() - 2).append(RESET);
            }
            last = m.end();
        }
        out.append(line.substring(last));
        return out.toString();
    }

    /** 打字机输出：ANSI 转义整段原子打印，可见字符逐个延时，行末换行 */
    private void typeOut(String styled) {
        int delay = styled.length() > 160 ? 1 : 3;
        for (int i = 0; i < styled.length(); ) {
            char c = styled.charAt(i);
            if (c == '\u001b') {
                int j = styled.indexOf('m', i);
                if (j < 0) {
                    j = styled.length() - 1;
                }
                print(styled.substring(i, j + 1));
                i = j + 1;
            } else {
                print(String.valueOf(c));
                i++;
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        println("");
    }

    // ===== 斜杠命令层 =====

    /** @return true = 退出 */
    private boolean dispatchSlash(String input) {
        String[] parts = input.split("\\s+", 2);
        String cmd = parts[0].toLowerCase();
        String arg = parts.length > 1 ? parts[1].trim() : "";

        switch (cmd) {
            case "/help", "/?" -> printHelp();
            case "/new" -> {
                sessionId = ensureSession(arg.isEmpty() ? null : arg);
                println(DIM + "新会话：" + sessionId + RESET);
            }
            case "/sessions" -> {
                JSONArray sessions = serve.sessions();
                println("");
                println(DIM + "会话列表（/switch 序号 切换）：");
                for (int i = 0; i < sessions.size(); i++) {
                    JSONObject s = sessions.getJSONObject(i);
                    String id = s.getString("id");
                    String mark = id.equals(sessionId) ? ACCENT + " ←" + RESET : "";
                    println("  " + (i + 1) + ". " + s.getString("title") + DIM + " " + id.substring(0, 8) + RESET + mark);
                }
                println("");
            }
            case "/switch" -> {
                try {
                    JSONArray sessions = serve.sessions();
                    sessionId = sessions.getJSONObject(Integer.parseInt(arg) - 1).getString("id");
                    println(DIM + "已切换：" + sessionId + RESET);
                } catch (Exception e) {
                    println(RED + "切换失败：" + e.getMessage() + RESET);
                }
            }
            case "/model" -> {
                if (arg.isEmpty()) {
                    println(DIM + "当前模型：" + serve.currentModelName() + RESET);
                } else {
                    boolean exists = false;
                    JSONArray ms = serve.models();
                    for (int i = 0; i < ms.size(); i++) {
                        if (arg.equals(ms.getJSONObject(i).getString("name"))) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        println(RED + "切换失败：模型「" + arg + "」不存在，/models 查看可用模型" + RESET);
                    } else {
                        model = arg;
                        println(DIM + "已切换模型（下轮生效）：" + arg + RESET);
                    }
                }
            }
            case "/models" -> {
                println("");
                println(DIM + "已配置模型（/model 名称 切换）：");
                JSONArray models = serve.models();
                for (int i = 0; i < models.size(); i++) {
                    JSONObject m = models.getJSONObject(i);
                    println("  " + m.getString("name") + " · " + m.getString("provider") + " · " + m.getString("model"));
                }
                println("");
            }
            case "/mode" -> {
                readOnly = !readOnly;
                println(DIM + "已切换为" + (readOnly ? "只读问答模式（仅查询类工具可用）" : "智能体模式") + RESET);
            }
            case "/usage" -> {
                long hit = totalPrompt > 0 ? Math.round(totalCached * 100.0 / totalPrompt) : 0;
                println(DIM + "本次运行累计：↑ " + totalPrompt + " · cached " + totalCached
                        + "（" + hit + "%）· ↓ " + totalCompletion + RESET);
            }
            case "/tools" -> {
                List<String> tools = serve.agentTools();
                println("");
                println(DIM + "已注册工具（" + tools.size() + "）：");
                tools.forEach(t -> println("  " + t));
                println("");
            }
            case "/clear" -> print("\u001b[2J\u001b[H");
            case "/quit", "/exit", "/q" -> {
                return true;
            }
            default -> println(RED + "未知命令 " + cmd + "，/help 查看可用命令" + RESET);
        }
        return false;
    }

    private void printHelp() {
        println("");
        println(BOLD + "可用命令：" + RESET);
        println(DIM + "  /new [标题]   新建会话       /sessions  会话列表" + RESET);
        println(DIM + "  /switch 序号  切换会话       /model [名] 查看/切换模型" + RESET);
        println(DIM + "  /models       已配置模型     /mode      智能体/只读切换" + RESET);
        println(DIM + "  /usage        累计用量       /tools     已注册工具" + RESET);
        println(DIM + "  /clear        清屏           /quit      退出" + RESET);
        println("");
    }
}
