<div align="center">

# Qualia

**엔터프라이즈급 Java AI 에이전트 프레임워크**

*ReAct 패턴과 MCP 도구 체인 통합으로 LLM 기반 지능형 애플리케이션을 신속하게 구축*

[![Maven Central](https://img.shields.io/maven-central/v/cn.lunarlanding/qualia-core)](https://central.sonatype.com/artifact/cn.lunarlanding/qualia-core)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-C71A36.svg)](https://maven.apache.org/)
[![MCP](https://img.shields.io/badge/MCP-Protocol-purple.svg)](https://modelcontextprotocol.io/)

[빠른 시작](#-빠른-시작) · [쇼케이스](#쇼케이스) · [릴리스](#-릴리스)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md) | **한국어**

</div>

---

## 개요

Qualia는 LLM 기반 에이전트 애플리케이션 구축을 위한 경량 모듈형 Java 프레임워크입니다. 멀티모델 접근, 도구 호출, 지식 베이스 검색, 스킬 확장 기능을 갖춘 완전한 에이전트 개발 프레임워크를 제공하며, 엔터프라이즈 AI 어시스턴트, 지능형 고객 서비스, 코드 어시스턴트 등의 구축에 적합합니다.

ReAct(Reasoning + Acting) 패러다임을 기반으로 사고-행동-관찰 루프를 통한 복잡한 작업 분해를 지원합니다. 통합 인터페이스로 DashScope, OpenAI, Claude 등 주요 LLM에 적응하며, 어노테이션 기반 + MCP 프로토콜 통합 도구 시스템으로 도구 기능 확장이 용이합니다. JSON/MySQL 기반 대화 메모리 관리는 슬라이딩 윈도우와 요약 압축을 지원하며, 재사용 가능한 프롬프트 템플릿과 스크립트 실행의 스킬 시스템은 점진적 로딩을 지원합니다.

## 모듈

```
qualia/
├── qualia-core/          # 코어 모듈
├── qualia-code/          # Qualia Code 코딩 어시스턴트(백엔드 + 프론트엔드 + TUI + 데스크톱 셸)
└── qualia-docs/          # 프로젝트 문서
```

**Qualia-core** 프레임워크 코어 모듈. 에이전트 코어 아키텍처(ReActAgent, HarnessAgent), 모델 프로토콜 추상 레이어(ChatModel, EmbeddingModel, RerankModel), 도구 시스템과 MCP 통합, 대화 메모리 관리, RAG 검색 파이프라인, 스킬 시스템을 제공합니다.

**Qualia-code** Qualia 프레임워크 위에 구축된 AI 코딩 어시스턴트 제품. 완전한 Web IDE 경험을 제공하며, 멀티세션 관리와 워크스페이스 전환, 코드 생성과 분석, 파일 읽기/쓰기와 검색, 터미널 명령 실행, 도구 호출 시각화, MCP 서버 관리, 멀티모델 설정과 동적 전환, 스트리밍 응답과 실시간 상호작용을 지원합니다. 데스크톱 앱, Web, TUI, CLI 네 가지 배포 모드를 지원합니다. 현재는 본 저장소에 통합되어 프론트엔드(`qualia-code-ui`), 터미널 클라이언트(`qualia-code-tui`), 데스크톱 셸(`qualia-code-desktop`)과 멀티모듈로 함께 관리되며, `qualia-core`는 Maven 의존성(Maven Central 공개)으로 가져옵니다.

## 🚀 빠른 시작

### 설치

qualia-core는 Maven Central에 게시되어 있습니다. 프로젝트 `pom.xml`에 다음 의존성을 추가하면 됩니다:

```xml
<dependency>
    <groupId>cn.lunarlanding</groupId>
    <artifactId>qualia-core</artifactId>
    <version>${latest}</version>
</dependency>
```

### 5분 튜토리얼

```java
// 1. 모델과 메모리 초기화
ChatModel model = new DashscopeChatModel("your-api-key", "qwen-turbo");
Memory memory = new InMemoryMemory();

// 2. 에이전트 생성과 도구 등록
ReActAgent agent = new ReActAgent(model, memory);
agent.setSystemPrompt("당신은 전문적인 지능형 어시스턴트입니다.");

// 도구 등록 (어노테이션 기반)
agent.registerToolsFrom(new MyTools());

// 3. 대화 실행
AgentResponse response = agent.call("session-1", "최신 AI 진전을 검색해 주세요");
System.out.println(response.getAnswer());

// 4. 스트리밍 호출
Flux<AgentResponse> stream = agent.callStream("session-1", "양자 컴퓨팅을 설명해 주세요");
stream.subscribe(step -> System.out.println(step.getAnswer()));

// 도구 클래스 정의
public class MyTools {
    @AsFunctionTool(name = "search", description = "인터넷 정보 검색")
    public String search(@Param("query") String query) {
        // 검색 로직
        return "검색 결과";
    }
}
```

### 쇼케이스

**Qualia Code**는 Qualia Core 프레임워크 위에 구축된 AI 코딩 어시스턴트 제품으로, 완전한 Web IDE 경험을 제공합니다. 멀티세션 관리와 워크스페이스 전환, 코드 생성과 분석, 파일 읽기/쓰기와 검색, 터미널 명령 실행을 지원하며, 도구 호출 프로세스를 시각화합니다. MCP 서버 관리, 멀티모델 설정과 동적 전환, 글로벌 및 워크스페이스 수준의 스킬 확장도 제공하며, 데스크톱 앱, Web, TUI, CLI 네 가지 배포 모드를 지원합니다.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/welcome-dark.png">
  <img src="qualia-code/docs/images/welcome-light.png" alt="웰컴 화면과 3분할 레이아웃: 사이드바, 대화 영역, 샌드박스 패널" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/workspace-dark.png">
  <img src="qualia-code/docs/images/workspace-light.png" alt="샌드박스 워크스페이스: 파일 트리, 변경 검토, 내장 브라우저" width="960">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="qualia-code/docs/images/materials-dark.png">
  <img src="qualia-code/docs/images/materials-light.png" alt="자료 센터: 세션에서 검색·참조 가능한 지식 베이스" width="960">
</picture>

## 📦 릴리스

### Maven Central

qualia-core는 Maven Central에 게시되어 있습니다.

```bash
# qualia-core를 Maven Central에 게시
# 부모 POM을 먼저 게시(qualia-core 해석에 필요), 그 다음 모듈을 게시; -P release로 부모 POM도 GPG 서명
mvn clean deploy -N -P release
mvn clean deploy -pl qualia-core -P release -DskipTests
```

### 데스크톱 앱 빌드

데스크톱 앱은 본 저장소에서 빌드합니다: `qualia-code/qualia-code-desktop`이 데스크톱 셸 모듈(SWT + 시스템 WebView)을 제공하며, 패키징 스크립트는 `qualia-code/qualia-code-desktop/packaging/`에 있습니다(Windows는 `package-win.ps1`, macOS는 `package-mac.sh`).

### TUI 빌드

`qualia-code/qualia-code-tui`는 터미널 클라이언트 fat jar를 빌드합니다——Claude Code 스타일의 터미널 인터페이스로, 스트리밍 응답, markdown 렌더링, 슬래시 명령, 멀티세션 관리, 읽기 전용 모드를 지원합니다:

```bash
mvn -pl qualia-code-tui -am package -DskipTests
java -jar qualia-code/qualia-code-tui/target/qualia-code-tui-0.2.0.jar
```

TUI가 작업할 프로젝트 디렉터리에서 실행하세요(워크스페이스는 기본값으로 현재 디렉터리, `-w <path>`로 명시 지정 가능). 슬래시 명령 전체 목록은 튜토리얼 사이트의「TUI终端」페이지를 참고하세요.

## 📄 라이선스

이 프로젝트는 [Apache License 2.0](LICENSE)에 따라 라이선스가 부여됩니다.
