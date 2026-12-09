package cn.lunarlanding.qualia.code.desktop;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 应用主窗口：承载内嵌浏览器，负责窗口尺寸位置记忆与关闭生命周期。
 *
 * <p>窗口状态（尺寸、位置、是否最大化、主题）持久化到 {@code ~/.qualia/code/desktop.json}，
 * 下次启动还原；跨平台一致。
 */
final class MainWindow {

    /** 窗口状态文件（产品级，与其他产品隔离） */
    private static final Path STATE_FILE =
            Path.of(System.getProperty("user.home"), ".qualia", "code", "desktop.json");

    /** 旧版状态文件（产品目录隔离改造前的路径，首启一次性迁移） */
    private static final Path LEGACY_STATE_FILE =
            Path.of(System.getProperty("user.home"), ".qualia", "desktop.json");

    private static final int DEFAULT_WIDTH = 1280;
    private static final int DEFAULT_HEIGHT = 800;
    private static final int MIN_WIDTH = 720;

    private final Display display;
    private final Shell shell;
    private String theme;
    /** 应用图标（标题栏 / 任务栏 / Alt-Tab），窗口关闭时释放；资源缺失时为 null */
    private Image appImage;

    MainWindow(Display display, String baseUrl) {
        this.display = display;
        this.shell = new Shell(display);
        // 不显示系统标题栏的 logo 与标题文字，保留纯净的着色标题栏
        shell.setText("");
        shell.setLayout(new FillLayout());
        shell.setMinimumSize(MIN_WIDTH, shell.getMinimumSize().y);
        migrateLegacyState();
        restoreState();
        loadAppIcon();

        TitleBarTheme.apply(shell, !"light".equals(theme), -1);
        BrowserPanel.create(shell, baseUrl, theme, (isLight, bodyBg) -> {
            theme = isLight ? "light" : "dark";
            // BrowserFunction 回调运行在 UI 线程，可直接操作 Shell
            TitleBarTheme.apply(shell, !isLight, bodyBg);
        });

        // 关闭前保存窗口状态并释放图标资源
        shell.addDisposeListener(e -> {
            saveState();
            if (appImage != null && !appImage.isDisposed()) {
                appImage.dispose();
            }
        });
    }

    /**
     * 加载应用图标（与欢迎页 hero-logo 同源的羽毛图标）：
     * 标题栏左上角、任务栏与 Alt-Tab 共用；资源缺失时静默使用系统默认。
     */
    private void loadAppIcon() {
        try (InputStream in = MainWindow.class.getResourceAsStream("app-icon.png")) {
            if (in == null) {
                return;
            }
            ImageData[] frames = new ImageLoader().load(in);
            if (frames.length > 0) {
                appImage = new Image(display, frames[0]);
                shell.setImage(appImage);
            }
        } catch (Exception ignored) {
            // 图标加载失败不影响启动
        }
    }

    /**
     * 打开窗口并运行 SWT 事件循环，直到窗口关闭。
     */
    void openAndLoop() {
        shell.open();
        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
    }

    /**
     * 旧版状态文件迁移：新路径不存在且旧文件存在时复制过来（幂等，旧文件保留）
     */
    private static void migrateLegacyState() {
        try {
            if (!Files.exists(STATE_FILE) && Files.exists(LEGACY_STATE_FILE)) {
                Files.createDirectories(STATE_FILE.getParent());
                Files.copy(LEGACY_STATE_FILE, STATE_FILE);
            }
        } catch (Exception e) {
            // 迁移失败不影响启动，退回默认窗口尺寸即可
        }
    }

    /**
     * 还原上次窗口状态；无记录时居中显示默认尺寸。
     */
    private void restoreState() {
        JSONObject state = readState();
        String savedTheme = state == null ? null : state.getString("theme");
        if ("light".equals(savedTheme) || "dark".equals(savedTheme)) {
            theme = savedTheme;
        }
        if (state != null && state.containsKey("width") && state.containsKey("height")) {
            int width = state.getIntValue("width");
            int height = state.getIntValue("height");
            shell.setSize(Math.max(width, MIN_WIDTH), Math.max(height, 480));
            if (state.containsKey("x") && state.containsKey("y")) {
                shell.setLocation(state.getIntValue("x"), state.getIntValue("y"));
            } else {
                centerOnScreen();
            }
            if (state.getBooleanValue("maximized")) {
                shell.setMaximized(true);
            }
        } else {
            shell.setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
            centerOnScreen();
        }
    }

    private void centerOnScreen() {
        Rectangle screen = display.getPrimaryMonitor().getClientArea();
        Rectangle win = shell.getBounds();
        shell.setLocation(
                screen.x + (screen.width - win.width) / 2,
                screen.y + (screen.height - win.height) / 2);
    }

    /**
     * 保存窗口状态（最大化时仅记录标记，尺寸沿用上次非最大化值以获得更自然的还原体验）。
     */
    private void saveState() {
        try {
            JSONObject state = new JSONObject();
            if (theme != null) {
                state.put("theme", theme);
            }
            boolean maximized = shell.getMaximized();
            state.put("maximized", maximized);
            if (!maximized) {
                Rectangle bounds = shell.getBounds();
                state.put("x", bounds.x);
                state.put("y", bounds.y);
                state.put("width", bounds.width);
                state.put("height", bounds.height);
            } else {
                // 保留上次的非最大化尺寸，避免下次还原成最大化时丢失窗口大小
                JSONObject prev = readState();
                if (prev != null) {
                    for (String key : new String[]{"x", "y", "width", "height"}) {
                        if (prev.containsKey(key)) {
                            state.put(key, prev.getIntValue(key));
                        }
                    }
                }
            }
            Files.createDirectories(STATE_FILE.getParent());
            Files.writeString(STATE_FILE, JSON.toJSONString(state, true), StandardCharsets.UTF_8);
        } catch (Exception e) {
            // 状态保存失败不影响退出
        }
    }

    private JSONObject readState() {
        try {
            if (Files.exists(STATE_FILE)) {
                return JSON.parseObject(Files.readString(STATE_FILE, StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            // 忽略损坏的状态文件
        }
        return null;
    }
}
