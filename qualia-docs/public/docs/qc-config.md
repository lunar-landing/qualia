# 配置参考

## 配置文件

路径：`~/.qualia/code/config.json`（`init` 命令交互生成；API Key 等字段支持 `${ENV_VAR}` 环境变量占位）。

```json
{
  "models": [
    {
      "name": "测试",
      "provider": "zhipu",
      "model": "glm-5.3-flash",
      "apiKey": "your-api-key",
      "baseUrl": "",
      "type": "token-plan"
    }
  ],
  "defaultModel": "测试",
  "mcpServers": [
    {
      "name": "my-mcp",
      "transport": "streamable-http",
      "url": "http://127.0.0.1:8080/api/mcp",
      "headers": {},
      "enabled": true
    }
  ]
}
```

## 字段说明

### models[]（聊天模型，可配多个）

| 字段 | 说明 |
|------|------|
| `name` | 模型显示名（`/model` 切换时使用的名称） |
| `provider` | 服务商（zhipu / openai 兼容端点 / dashscope 等） |
| `model` | 模型 ID |
| `apiKey` | 密钥，支持 `${ENV_VAR}` 占位 |
| `baseUrl` | 自定义端点，留空用 provider 默认 |
| `type` | 计费类型（如 `token-plan`） |

`defaultModel`：默认模型名，取 `models[]` 中某项的 `name`。

`version`：`init` 生成的模板版本标记（如 `1.0.0`），运行时不读取。

### mcpServers[]（MCP 服务器）

| 字段 | 说明 |
|------|------|
| `name` | 服务器名 |
| `transport` | 传输方式（`streamable-http` 等） |
| `url` | 服务地址 |
| `headers` | 可选，自定义请求头 |
| `enabled` | 启停开关 |

### 其他字段

| 字段 | 说明 |
|------|------|
| `disabledTools` | 停用的内置工具名列表 |
| `disabledSkills` | 停用的技能列表 |
| `derivedWorkspaceDir` | 派生工作区的自定义存储位置（默认 `~/.qualia/code/workspaces`） |

## 数据目录布局

所有数据统一在 `~/.qualia/code/`：

```
~/.qualia/code/
├── config.json      # 本文件
├── sessions/        # 全局会话桶：{sessionId}/（含 binding.json 绑定元数据）
├── workspaces/      # 派生工作区（未绑定项目的会话自动创建）
├── memories.json    # 全局记忆存储（三端共享）
├── materials/       # 资料中心知识库
├── skills/          # 全局技能
└── schedules.json   # 定时任务
```

## 会话与工作区绑定

- 每个会话目录内 `binding.json` 记录绑定关系：`workspace` 为 null 表示派生工作区，为路径表示绑定到用户项目
- 绑定项目的会话直接在项目内工作；未绑定的会话使用派生工作区（沙箱）
- 同一工作区的会话在 Web / Desktop / TUI / CLI 四端互通
