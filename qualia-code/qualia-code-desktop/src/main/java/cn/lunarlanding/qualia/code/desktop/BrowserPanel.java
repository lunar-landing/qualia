package cn.lunarlanding.qualia.code.desktop;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.browser.LocationEvent;
import org.eclipse.swt.browser.LocationListener;
import org.eclipse.swt.browser.ProgressAdapter;
import org.eclipse.swt.browser.ProgressEvent;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;

import java.util.function.BiConsumer;

/**
 * 内嵌浏览器封装：隔离浏览器内核选型，便于将来替换（如切换到 JCEF）。
 *
 * <p>Windows 使用 Edge(WebView2) 后端，macOS 使用 WKWebView 后端。
 * 外部链接（非本地服务地址）交由系统默认浏览器打开，避免在应用窗口内跳走。
 *
 * <p>通过 {@link BrowserFunction} 架设 JS→Java 桥，并在每次页面加载完成后注入
 * {@code MutationObserver} 监听网页 {@code body.light-theme} 类的变化，
 * 使外壳（系统标题栏配色）实时跟随网页日/夜主题，且无需改动前端代码。
 */
final class BrowserPanel {

    /**
     * 网页侧回调 Java 的函数名（注入脚本中调用）
     */
    private static final String THEME_BRIDGE = "__qualiaThemeChanged";

    private BrowserPanel() {
    }

    /**
     * 在父容器中创建内嵌浏览器并加载指定地址。
     *
     * @param parent          父容器
     * @param baseUrl         本地服务基础地址（如 http://127.0.0.1:port）
     * @param theme           上次关闭时保存的主题（light/dark），无记录时为 null
     * @param onThemeChanged  主题变化回调：参数一 true=网页当前为浅色主题；
     *                        参数二=网页 body 实际背景色 0xRRGGBB（-1=取不到），用于标题栏精确着色
     * @return 创建的 Browser 控件
     */
    static Browser create(Composite parent, String baseUrl, String theme, BiConsumer<Boolean, Integer> onThemeChanged) {
        Browser browser = new Browser(parent, resolveStyle());
        browser.addLocationListener(new ExternalLinkHandler(baseUrl));

        // JS→Java 桥：网页主题变化时被调用
        new BrowserFunction(browser, THEME_BRIDGE) {
            @Override
            public Object function(Object[] arguments) {
                boolean isLight = arguments != null && arguments.length > 0
                        && Boolean.TRUE.equals(arguments[0]);
                int bodyBg = -1;
                if (arguments != null && arguments.length > 1 && arguments[1] instanceof Number n) {
                    bodyBg = n.intValue();
                }
                if (onThemeChanged != null) {
                    onThemeChanged.accept(isLight, bodyBg);
                }
                return null;
            }
        };

        // 每次页面加载完成后注入观察脚本（SWT 会在导航后自动重注册 BrowserFunction）
        browser.addProgressListener(new ProgressAdapter() {
            @Override
            public void completed(ProgressEvent event) {
                browser.execute(themeObserverScript());
            }
        });

        // 本地端口每次启动可能不同，网页需要用桌面保存的主题初始化当前端口的偏好。
        browser.setUrl(theme == null ? baseUrl : baseUrl + "/?qualiaDesktopTheme=" + theme);
        return browser;
    }

    /**
     * 注入脚本：立即上报当前主题与侧栏底色，并监听 body class 变化持续上报。
     * 判定依据与前端一致：body 含 {@code light-theme} 即浅色。
     *
     * <p>取色不用 {@code backgroundColor}（body 背景有 0.25s 过渡，切换瞬间读到的是过渡起点的旧色，
     * 会造成外壳反向跟随），改读 CSS 变量——变量随类名切换瞬时翻转，无过渡竞态。
     * 上报色 = --bg-sidebar（多为半透明白/浅灰）合成在 --bg-app 上的最终视觉色，
     * 与侧栏、右侧面板的顶部一致；JS 合成完成后上报 0xRRGGBB。
     */
    private static String themeObserverScript() {
        return "(function(){"
                + "function parse(v){v=(v||'').trim();"
                + "var m=v.match(/^#([0-9a-fA-F]{8})$/);"
                + "if(m){var n=parseInt(m[1],16);return [(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,(n&255)/255];}"
                + "m=v.match(/^#([0-9a-fA-F]{6})$/);"
                + "if(m){var n=parseInt(m[1],16);return [(n>>16)&255,(n>>8)&255,n&255,1];}"
                + "m=v.match(/^#([0-9a-fA-F]{4})$/);"
                + "if(m){var n=parseInt(m[1],16);return [((n>>12)&15)*17,((n>>8)&15)*17,((n>>4)&15)*17,(n&15)*17/255];}"
                + "m=v.match(/^#([0-9a-fA-F]{3})$/);"
                + "if(m){var n=parseInt(m[1],16);return [((n>>8)&15)*17,((n>>4)&15)*17,(n&15)*17,1];}"
                + "m=v.match(/^rgba?\\(([^)]+)\\)$/);"
                + "if(m){var parts=m[1].split('/');"
                + "var c=parts[0].trim().split(/[\\s,]+/).map(Number);"
                + "if(c.length>=3&&!isNaN(c[0])){"
                + "var a=parts.length>1?parseFloat(parts[1]):(c.length>3?c[3]:1);"
                + "return [c[0],c[1],c[2],isNaN(a)?1:a];}}"
                + "return null;}"
                + "function rgb(){try{var cs=getComputedStyle(document.body);"
                + "var bg=parse(cs.getPropertyValue('--bg-app'));if(!bg)return -1;"
                + "var fg=parse(cs.getPropertyValue('--bg-sidebar'));"
                + "if(!fg)return (bg[0]<<16)|(bg[1]<<8)|bg[2];"
                + "var a=fg[3];"
                + "var r=Math.round(fg[0]*a+bg[0]*(1-a));"
                + "var g=Math.round(fg[1]*a+bg[1]*(1-a));"
                + "var b=Math.round(fg[2]*a+bg[2]*(1-a));"
                + "return (r<<16)|(g<<8)|b;}catch(e){return -1;}}"
                + "function report(){try{" + THEME_BRIDGE
                + "(document.body.classList.contains('light-theme'),rgb());}catch(e){}}"
                + "report();"
                + "if(window.__qualiaThemeObs){window.__qualiaThemeObs.disconnect();}"
                + "window.__qualiaThemeObs=new MutationObserver(report);"
                + "window.__qualiaThemeObs.observe(document.body,{attributes:true,attributeFilter:['class']});"
                + "})();";
    }

    /**
     * 按平台选择浏览器后端：Windows 显式指定 EDGE（否则回落到旧 IE 后端），
     * macOS/其他使用默认（WebKit/WKWebView）。
     */
    private static int resolveStyle() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return SWT.EDGE;
        }
        return SWT.NONE;
    }

    /**
     * 拦截外部链接：仅本地服务地址在窗口内导航，其余用系统浏览器打开。
     */
    private static final class ExternalLinkHandler implements LocationListener {

        private final String baseUrl;

        ExternalLinkHandler(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        @Override
        public void changing(LocationEvent event) {
            String location = event.location;
            if (location == null || location.startsWith("about:") || isLocal(location)) {
                return;
            }
            // 外部链接：取消窗口内导航，转交系统浏览器
            event.doit = false;
            Program.launch(location);
        }

        @Override
        public void changed(LocationEvent event) {
            // 无需处理
        }

        private boolean isLocal(String location) {
            return location.startsWith(baseUrl)
                    || location.startsWith("http://127.0.0.1")
                    || location.startsWith("http://localhost");
        }
    }
}
