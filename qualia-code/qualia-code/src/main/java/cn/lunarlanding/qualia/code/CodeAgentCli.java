package cn.lunarlanding.qualia.code;

import com.alibaba.fastjson.JSONObject;
import cn.lunarlanding.qualia.core.agent.spec.AgentResponse;
import cn.lunarlanding.qualia.core.agent.spec.AgentStep;
import cn.lunarlanding.qualia.code.cmd.InitCommand;
import cn.lunarlanding.qualia.code.cmd.ServeCommand;
import cn.lunarlanding.qualia.code.service.ServeClient;
import cn.lunarlanding.qualia.code.service.ServeManager;
import cn.lunarlanding.qualia.code.service.WorkspaceHistory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.concurrent.Callable;

/**
 * Qualia Code CLI - 交互层
 */
@Command(name = "qualia-code", mixinStandardHelpOptions = true, version = CodeAgentCli.VERSION, description = "ReActAgent CLI - 本地开发智能助手",
        subcommands = {InitCommand.class, ServeCommand.class})
public class CodeAgentCli implements Callable<Integer> {

    /** 与根 POM 的 <revision> 保持一致（升版两处同步改） */
    public static final String VERSION = "0.3.0";

    @Option(names = {"-w", "--workspace"}, description = "工作区路径（CLI 模式默认当前目录，serve 模式默认复用最近打开的工作区）")
    private Path workspace;

    @Option(names = {"-p", "--port"}, description = "Web服务端口（默认 9090）")
    private int port = 9090;

    @Option(names = {"--cli"}, description = "使用CLI交互模式（默认 serve 模式）")
    private boolean cliMode = false;

    @Option(names = {"--tui"}, description = "使用TUI终端交互模式（默认 serve 模式）")
    private boolean tuiMode = false;

    public static void main(String[] args) throws java.io.UnsupportedEncodingException {
        // 强制 UTF-8：JDK 17 在中文 Windows 默认 GBK，避免 CLI 输出乱码
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        System.setErr(new java.io.PrintStream(System.err, true, "UTF-8"));
        int exitCode = new CommandLine(new CodeAgentCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        try {
            // CLI 交互模式回退当前目录；TUI 同理；serve 模式未指定 -w 时复用最近历史，无历史则空启动由页面选择
            Path workspacePath;
            if (cliMode || tuiMode) {
                workspacePath = workspace != null ? workspace : Path.of(System.getProperty("user.dir"));
            } else {
                workspacePath = workspace != null ? workspace : WorkspaceHistory.latestValid();
            }

            // 根据模式选择启动方式
            if (tuiMode) {
                // TUI 终端交互模式（serve 未运行时自动拉起常驻服务）
                ServeManager.ensureServe(workspacePath, port);
                ServeClient serve = new ServeClient("http://localhost:" + port);
                new cn.lunarlanding.qualia.code.tui.TuiApp(workspacePath, serve).run();
            } else if (cliMode) {
                // CLI 交互模式（serve 客户端，未运行时自动拉起常驻服务）
                ServeManager.ensureServe(workspacePath, port);
                ServeClient serve = new ServeClient("http://localhost:" + port);
                String current = serve.currentModelName();
                if (current == null || current.isEmpty()) {
                    System.err.println("错误: 未配置模型，请先运行 'qualia-code init' 初始化配置");
                    return 1;
                }
                printWelcomeMessage(workspacePath, serve);
                runInteractiveLoop(serve, workspacePath);
            } else {
                // serve 模式（默认）
                WebApplication.start(workspacePath, port);
            }
            return 0;
        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
            return 1;
        }
    }
    
    private void printWelcomeMessage(Path workspacePath, ServeClient serve) {
        System.out.println();
        System.out.println(" ██████╗ ██╗   ██╗ █████╗ ██╗     ██╗ █████╗      ██████╗ ██████╗ ██████╗ ███████╗");
        System.out.println("██╔═══██╗██║   ██║██╔══██╗██║     ██║██╔══██╗    ██╔════╝██╔═══██╗██╔══██╗██╔════╝");
        System.out.println("██║   ██║██║   ██║███████║██║     ██║███████║    ██║     ██║   ██║██║  ██║█████╗  ");
        System.out.println("██║▄▄ ██║██║   ██║██╔══██║██║     ██║██╔══██║    ██║     ██║   ██║██║  ██║██╔══╝  ");
        System.out.println("╚██████╔╝╚██████╔╝██║  ██║███████╗██║██║  ██║    ╚██████╗╚██████╔╝██████╔╝███████╗");
        System.out.println(" ╚══▀▀═╝  ╚═════╝ ╚═╝  ╚═╝╚══════╝╚═╝╚═╝  ╚═╝     ╚═════╝ ╚═════╝ ╚═════╝ ╚══════╝");
        System.out.println();
        System.out.println(" Workspace : " + workspacePath.toAbsolutePath());
        System.out.println();
        System.out.println(" Tools: " + serve.agentTools().size() + "  Models: " + serve.models().size());
        System.out.println();
        System.out.println(" Type 'exit' to quit");
        System.out.println();
    }
    
    private void runInteractiveLoop(ServeClient serve, Path workspace) {
        // 强制 UTF-8 读输入：JDK 17 中文 Windows 默认 GBK，chcp 65001 窗口下中文输入会乱码（与会话标题）
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        String sessionId = null; // 延迟创建会话

        while (true) {
            System.out.print("> ");
            String input = scanner.nextLine().trim();

            if ("exit".equalsIgnoreCase(input)) {
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            // 首次输入时创建会话（并绑定当前目录为工作空间根，须在首条消息前）
            if (sessionId == null) {
                sessionId = serve.createSession(null);
                try {
                    serve.bindSession(sessionId, workspace.toAbsolutePath().toString());
                } catch (Exception e) {
                    System.out.println("工作空间绑定失败（回退默认沙箱）：" + e.getMessage());
                }
            }

            final int[] lastAnswerLen = {0};
            serve.streamChat(sessionId, input, null, false,
                    response -> handleResponse(response, lastAnswerLen));
            System.out.println();
        }
    }
    
    private void handleResponse(AgentResponse response, int[] lastAnswerLen) {
        if ("step".equals(response.getResponseType())) {
            if (response.getSteps() != null && !response.getSteps().isEmpty()) {
                AgentStep step = response.getSteps().get(0);
                switch (step.getStepType()) {
                    case THOUGHT:
                        System.out.println("\n[思考] " + extractThought(step.getContent()));
                        break;
                    case ACTION:
                        System.out.println("\n[行动] 调用工具: " + step.getToolName());
                        break;
                    case OBSERVATION:
                        // 工具结果通常很长，不打印具体内容
                        break;
                    case ERROR:
                        System.out.println("\n[错误] " + step.getContent());
                        break;
                    default:
                        break;
                }
            }
        } else if ("answer".equals(response.getResponseType())) {
            String answer = response.getAnswer();
            if (answer != null && answer.length() > lastAnswerLen[0]) {
                System.out.print(answer.substring(lastAnswerLen[0]));
                lastAnswerLen[0] = answer.length();
            }
        }
    }
    
    /**
     * 从JSON响应中提取thought字段
     */
    private static String extractThought(String content) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        try {
            JSONObject obj = JSONObject.parseObject(content);
            if (obj.containsKey("thought") && obj.get("thought") != null) {
                return obj.getString("thought");
            }
        } catch (Exception e) {
            // JSON解析失败，返回原始内容
        }
        return content.trim();
    }
}
