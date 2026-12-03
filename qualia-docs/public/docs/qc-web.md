# Web界面

## 启动

主 jar 无参数默认即 serve 模式（Web 界面）：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar
```

或显式使用 `serve` 子命令：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar serve
```

浏览器打开 `http://localhost:9090`。

| 参数 | 说明 |
|------|------|
| `-w, --workspace <路径>` | 工作区路径（默认复用最近打开的工作区，无则在页面中选择） |
| `-p, --port <端口>` | 服务端口（默认 9090） |

`web` 是 `serve` 的兼容别名。serve 即常驻服务本体：Web 页面、REST/SSE API、定时任务调度都由它承载，TUI/CLI 终端客户端会自动连接（未运行时自动拉起）。
