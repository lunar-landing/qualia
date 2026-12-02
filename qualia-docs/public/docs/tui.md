# TUI终端

## 启动

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar --tui
```

在想让 TUI 工作的项目目录下执行，工作区默认取当前目录（`-w <path>` 可显式指定）。启动后进入欢迎横幅与 `❯` 提示符，输入 `/help` 查看可用命令。终端需支持 UTF-8（Windows 建议 `chcp 65001`）。

## serve 常驻服务

TUI 是 serve 的终端客户端：首次启动若本地 serve（默认 `localhost:9090`）未运行，会自动以分离进程拉起并在其后持续常驻——退出 TUI 不停服务，定时任务照常执行；再次启动 TUI 直接连接已有 serve。
