# qualia-docs

Qualia 文档站：框架教程（`/docs/*`）+ Qualia Code 产品文档（`/qc/docs/*`）双分区单页应用，Vue 3 + Vite + vue-router，tmux 终端风格（分屏窗格、窗口标签、状态栏）。

## 本地开发

```sh
npm install
npm run dev        # http://localhost:5173
```

## 构建与检查

```sh
npm run build      # 类型检查（vue-tsc）+ 产物输出 dist/
npm run test:unit  # Vitest 单测（jsdom）
npm run test:e2e   # Playwright 端到端（首次需 npx playwright install）
npm run lint
```

## 内容维护

- 页面正文为纯 Markdown，集中在 `public/docs/`：框架教程用原名（`react-agent.md` 等），Qualia Code 产品文档加 `qc-` 前缀（`qc-start.md`、`qc-web.md` 等，`tui.md` 除外）；
- 左侧菜单、面包屑与上一篇/下一篇由 `src/views/DocView.vue` 的 `docGroups` 维护（按 `zone` 分区过滤），新增页面需要同时添加 md 文件与菜单条目；
- 更新日志按分区拆分：教程区用 `public/docs/CHANGELOG.md`（qualia-core / qualia-docs 条目），产品区用 `public/docs/qc-changelog.md`（qualia-code 条目），两个分区菜单各有一个入口；
- 路由定义见 `src/router/index.ts`；markdown 渲染（含代码高亮与 TOC 锚点）见 `src/composables/useMarkdown.js`。
