<div align="center">

# Qualia

**エンタープライズ向け Java AI エージェントフレームワーク**

*ReAct パターンと MCP ツールチェーン統合により、LLM 駆動のインテリジェントアプリケーションを迅速に構築*

[![Maven Central](https://img.shields.io/maven-central/v/cn.lunarlanding/qualia-core)](https://central.sonatype.com/artifact/cn.lunarlanding/qualia-core)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-C71A36.svg)](https://maven.apache.org/)
[![MCP](https://img.shields.io/badge/MCP-Protocol-purple.svg)](https://modelcontextprotocol.io/)

[クイックスタート](#-クイックスタート) · [ショーケース](#ショーケース) · [リリース](#-リリース)

[English](README.md) | [简体中文](README.zh-CN.md) | **日本語** | [한국어](README.ko.md)

</div>

---

## 概要

Qualia は、LLM ベースのエージェントアプリケーション構築のための軽量でモジュラーな Java フレームワークです。マルチモデルアクセス、ツール呼び出し、ナレッジベース検索、スキル拡張機能を備えた完全なエージェント開発フレームワークを提供し、エンタープライズ AI アシスタント、インテリジェントカスタマーサービス、コードアシスタントなどの構築に適しています。

ReAct（Reasoning + Acting）パラダイムに基づき、思考-行動-観察ループによる複雑なタスク分解をサポート。統一インターフェースで DashScope、OpenAI、Claude などの主要 LLM に適応。アノテーション駆動 + MCP プロトコル統合のツールシステムにより、ツール機能の拡張が容易。JSON/MySQL ベースの会話メモリ管理は、スライディングウィンドウとサマリー圧縮をサポート。再利用可能なプロンプトテンプレートとスクリプト実行のスキルシステムは、段階的な読み込みをサポートします。

## モジュール

```
qualia/
├── qualia-core/          # コアモジュール
├── qualia-code/          # Qualia Code コーディングアシスタント（バックエンド + フロントエンド + TUI + デスクトップシェル）
└── qualia-docs/          # プロジェクトドキュメント
```

**Qualia-core** フレームワークコアモジュール。エージェントコアアーキテクチャ（ReActAgent、HarnessAgent）、モデルプロトコル抽象レイヤー（ChatModel、EmbeddingModel、RerankModel）、ツールシステムと MCP 統合、会話メモリ管理、RAG 検索パイプライン、スキルシステムを提供します。

**Qualia-code** Qualia フレームワーク上に構築された AI コーディングアシスタント製品。完全な Web IDE エクスペリエンスを提供し、マルチセッション管理とワークスペース切り替え、コード生成と分析、ファイル読み書きと検索、ターミナルコマンド実行、ツール呼び出しの可視化、MCP サーバー管理、マルチモデル設定と動的切り替え、ストリーミングレスポンスとリアルタイムインタラクションをサポート。デスクトップアプリ、Web、TUI、CLIの4つのデプロイモードをサポートします。現在は本リポジトリに統合され、フロントエンド（`qualia-code-ui`）、ターミナルクライアント（`qualia-code-tui`）、デスクトップシェル（`qualia-code-desktop`）とマルチモジュールで共同管理され、`qualia-core` は Maven 依存（Maven Central で公開）として取り込みます。

## 🚀 クイックスタート

### インストール

qualia-core は Maven Central で公開されています。プロジェクトの `pom.xml` に以下の依存関係を追加するだけです：

```xml
<dependency>
    <groupId>cn.lunarlanding</groupId>
    <artifactId>qualia-core</artifactId>
    <version>${latest}</version>
</dependency>
```

### 5分間チュートリアル

```java
// 1. モデルとメモリの初期化
ChatModel model = new DashscopeChatModel("your-api-key", "qwen-turbo");
Memory memory = new InMemoryMemory();

// 2. エージェントの作成とツール登録
ReActAgent agent = new ReActAgent(model, memory);
agent.setSystemPrompt("あなたはプロフェッショナルなインテリジェントアシスタントです。");

// ツール登録（アノテーション駆動）
agent.registerToolsFrom(new MyTools());

// 3. 会話実行
AgentResponse response = agent.call("session-1", "最新のAIの進捗を検索してください");
System.out.println(response.getAnswer());

// 4. ストリーミング呼び出し
Flux<AgentResponse> stream = agent.callStream("session-1", "量子コンピューティングを説明してください");
stream.subscribe(step -> System.out.println(step.getAnswer()));

// ツールクラス定義
public class MyTools {
    @AsFunctionTool(name = "search", description = "インターネット情報を検索")
    public String search(@Param("query") String query) {
        // 検索ロジック
        return "検索結果";
    }
}
```

### ショーケース

**Qualia Code** は Qualia Core フレームワーク上に構築された AI コーディングアシスタント製品で、完全な Web IDE エクスペリエンスを提供します。マルチセッション管理とワークスペース切り替え、コード生成と分析、ファイル読み書きと検索、ターミナルコマンド実行をサポートし、ツール呼び出しプロセスを可視化します。MCP サーバー管理、マルチモデル設定と動的切り替え、グローバルおよびワークスペースレベルのスキル拡張も提供し、デスクトップアプリ、Web、TUI、CLIの4つのデプロイモードをサポートします。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/welcome-dark.png">
  <img src="qualia-code/docs/images/welcome-light.png" alt="ようこそ画面とスリーペインレイアウト：サイドバー、対話エリア、サンドボックスパネル" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/workspace-dark.png">
  <img src="qualia-code/docs/images/workspace-light.png" alt="サンドボックスワークスペース：ファイルツリー、変更レビュー、内蔵ブラウザ" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/materials-dark.png">
  <img src="qualia-code/docs/images/materials-light.png" alt="資料センター：セッション内で検索・参照可能なナレッジベース" width="960">
</picture>

## 📦 リリース

### Maven Central

qualia-core は Maven Central で公開されています。

```bash
# qualia-core を Maven Central に公開
# 父 POM を先に公開（qualia-core の解決に必要）、次にモジュールを公開；-P release で父 POM も GPG 署名
mvn clean deploy -N -P release
mvn clean deploy -pl qualia-core -P release -DskipTests
```

### デスクトップアプリのビルド

デスクトップアプリは本リポジトリでビルドされます：`qualia-code/qualia-code-desktop` がデスクトップシェルモジュール（SWT + システム WebView）を提供し、パッケージングスクリプトは `qualia-code/qualia-code-desktop/packaging/` にあります（Windows は `package-win.ps1`、macOS は `package-mac.sh`）。

### TUI のビルド

`qualia-code/qualia-code-tui` はターミナルクライアントの fat jar をビルドします——Claude Code 風のターミナルインターフェースで、ストリーミングレスポンス、markdown レンダリング、スラッシュコマンド、マルチセッション管理、読み取り専用モードをサポートします：

```bash
mvn -pl qualia-code-tui -am package -DskipTests
java -jar qualia-code/qualia-code-tui/target/qualia-code-tui-0.2.0.jar
```

TUI に作業させたいプロジェクトのディレクトリで起動してください（ワークスペースはデフォルトで現在のディレクトリ、`-w <path>` で明示指定可）。スラッシュコマンドの一覧はチュートリアルサイトの「TUI终端」ページを参照してください。

## 📄 ライセンス

このプロジェクトは [Apache License 2.0](LICENSE) の下でライセンスされています。
