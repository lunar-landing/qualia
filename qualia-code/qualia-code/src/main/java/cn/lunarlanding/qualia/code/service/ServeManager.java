package cn.lunarlanding.qualia.code.service;

import cn.lunarlanding.qualia.code.CodeAgentCli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * serve 生命周期管理：探测本地 serve，未运行则以分离进程自动拉起。
 *
 * <p>拉起的 serve 在 TUI/CLI 退出后继续常驻（对齐 OpenCode 行为）；
 * 日志落 {@code ~/.qualia/code/serve.log}。</p>
 */
public class ServeManager {

    /** 等待 serve 就绪的最长时间 */
    private static final long SPAWN_TIMEOUT_MS = 60_000;

    public static ServeClient ensureServe(Path workspace, int port) {
        String base = "http://localhost:" + port;
        ServeClient client = new ServeClient(base);
        if (client.alive()) {
            return client;
        }
        spawn(workspace, port);
        long deadline = System.currentTimeMillis() + SPAWN_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (client.alive()) {
                return client;
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IllegalStateException("serve 启动超时（" + base + "），日志见 ~/.qualia/code/serve.log");
    }

    private static void spawn(Path workspace, int port) {
        String javaBin = ProcessHandle.current().info().command().orElse("java");
        String jar = jarPath();
        Path logFile = Paths.get(System.getProperty("user.home"), ".qualia", "code", "serve.log");
        try {
            Files.createDirectories(logFile.getParent());
            // 编码参数必须保留：JDK 17 中文 Windows 默认 GBK，serve 读模型流会按 GBK 解码 UTF-8 导致乱码
            ProcessBuilder pb = new ProcessBuilder(
                    javaBin, "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
                    "-jar", jar, "serve", "-w", workspace.toAbsolutePath().toString(), "-p", String.valueOf(port));
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(logFile.toFile()));
            pb.redirectErrorStream(true);
            pb.start(); // 不 waitFor：分离进程，父进程退出后 serve 常驻
        } catch (Exception e) {
            throw new IllegalStateException("serve 自动拉起失败：" + e.getMessage(), e);
        }
    }

    /** 当前 fat jar 路径（以 jar 方式启动时有效；IDE classes 目录运行需手动起 serve） */
    private static String jarPath() {
        try {
            Path p = Paths.get(CodeAgentCli.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            if (p.toString().endsWith(".jar")) {
                return p.toString();
            }
        } catch (Exception ignore) {
        }
        throw new IllegalStateException("serve 自动拉起需要以 fat jar 方式启动；当前为目录类路径，请手动运行 serve");
    }
}
