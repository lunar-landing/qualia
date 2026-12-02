# 桌面应用

## 打包

脚本位于 `qualia-code/qualia-code-desktop/packaging/`：

| 平台 | 脚本 |
|------|------|
| Windows | `package-win.ps1` |
| macOS | `package-mac.sh` |

## 启动

打包产出系统安装包，安装后直接打开。首次运行需完成模型初始化（`init` 命令）。Windows 打包如遇防病毒软件锁定 jlink 产物，重试或临时放行即可。
