package cn.lunarlanding.qualia.code.tui;

import cn.lunarlanding.qualia.code.CodeAgentCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Qualia Code TUI 启动器：终端交互界面（独立可运行 jar，与 desktop 模块同一工程模式）。
 *
 * <p>用法：java -jar qualia-code-tui-0.2.0.jar [-w 工作区路径]</p>
 */
@Command(name = "qualia-code-tui", mixinStandardHelpOptions = true,
        version = CodeAgentCli.VERSION,
        description = "Qualia Code 终端交互界面（TUI）")
public class TuiLauncher implements Callable<Integer> {

    @Option(names = {"-w", "--workspace"}, description = "工作区路径（默认当前目录）")
    private Path workspace;

    @Override
    public Integer call() {
        Path workspacePath = workspace != null ? workspace : Path.of(System.getProperty("user.dir"));
        new TuiApp(workspacePath).run();
        return 0;
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new TuiLauncher()).execute(args);
        System.exit(exitCode);
    }
}
