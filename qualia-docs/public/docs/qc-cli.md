# CLI交互

## 启动

主 jar 加 `--cli` 参数进入经典交互式 REPL：

```bash
java -jar qualia-code/target/qualia-code-0.2.0.jar --cli
```

| 参数 | 说明 |
|------|------|
| `-w, --workspace <路径>` | 工作区路径（CLI 模式默认当前目录） |
| `--cli` | 使用 CLI 交互模式（不加此参数默认启动 Web） |

未配置模型时启动会提示先运行 `qualia-code init`；输入 `exit` 退出。
