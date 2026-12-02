# TUI终端

## 启动

构建（仓库根目录）：

```bash
mvn -pl qualia-code-tui -am package -DskipTests
```

运行（在想让 TUI 工作的项目目录下执行，工作区默认取当前目录）：

```bash
java -jar qualia-code/qualia-code-tui/target/qualia-code-tui-0.2.0.jar
```

`-w <path>` 可显式指定工作区。启动后进入欢迎横幅与 `❯` 提示符，输入 `/help` 查看可用命令。终端需支持 UTF-8（Windows 建议 `chcp 65001`）。
