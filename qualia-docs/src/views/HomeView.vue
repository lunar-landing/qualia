<script setup lang="ts">
import { ref } from 'vue'

const modules = [
  { no: 'MODULE 01', title: 'ReActAgent', desc: '思考-行动-观察循环，原生 function calling，单循环直出最终回答。' },
  { no: 'MODULE 02', title: '模型抽象层', desc: 'DashScope / OpenAI / Claude / DeepSeek 统一接口，流式与非流式同构。' },
  { no: 'MODULE 03', title: '注解工具系统', desc: '@AsFunctionTool 一个注解暴露为 function，MCP 三种传输一键接入。' },
  { no: 'MODULE 04', title: '会话记忆', desc: 'JSON / MySQL / 内存三实现，滑动窗口 + 摘要压缩 + 缓存友好排布。' },
  { no: 'MODULE 05', title: '知识库 RAG', desc: '建库、检索、重排序管道，检索结果结构化回传，可溯源。' },
  { no: 'MODULE 06', title: '技能系统', desc: '提示词模板 + 脚本执行渐进加载，内置技能市场。' },
]

const usecasesLeft = [
  { title: '智能客服', desc: '7x24 小时自动回复用户咨询' },
  { title: '数据分析', desc: '自然语言查询数据库并生成报告' },
]

const usecasesRight = [
  { title: '代码助手', desc: '辅助开发人员编写和审查代码' },
  { title: '内容创作', desc: '自动生成文章、邮件等文本内容' },
]

// ANSI Shadow QUALIA：模板空白折叠会吃换行，块字必须走插值字符串
const QUALIA_ART = [
  ' ██████╗ ██╗   ██╗ █████╗ ██╗     ██╗ █████╗ ',
  '██╔═══██╗██║   ██║██╔══██╗██║     ██║██╔══██╗',
  '██║   ██║██║   ██║███████║██║     ██║███████║',
  '██║▄▄ ██║██║   ██║██╔══██║██║     ██║██╔══██║',
  '╚██████╔╝╚██████╔╝██║  ██║███████╗██║██║  ██║',
  ' ╚══▀▀═╝  ╚═════╝ ╚═╝  ╚═╝╚══════╝╚═╝╚═╝  ╚═╝',
].join('\n');

const footerYear = ref(new Date().getFullYear())
</script>

<template>
  <div class="tmux-main home">
    <!-- hero：左标语 + 右 ANSI QUALIA 块字 -->
    <div class="hero-pane">
      <div class="pane hero-left">
        <span class="pane-label">0:hero</span>
        <div class="attach">
          <span class="dot">●</span> attached · qualia-docs 0.2.0 · 3 windows · created 2026-11-30
        </div>
        <div class="sec-tag">QUALIA CORE <span>· 框架教程</span></div>
        <h1 class="hero-title">Build AI agents,<br>on your <em>JVM.</em></h1>
        <p class="hero-sub">
          企业级 Java AI 智能体框架：ReAct 推理、MCP 工具协议、多模型适配。注解即工具，五分钟跑通第一个智能体。
        </p>
        <div class="hero-actions">
          <router-link class="btn btn-primary" to="/docs/qualia-docs">快速开始 →</router-link>
          <a
            class="btn btn-ghost"
            href="https://github.com/lunar-landing/qualia"
            target="_blank"
            rel="noopener noreferrer"
          >GitHub</a>
        </div>
        <div class="hero-stamps">
          <span class="stamp">[<b>OK</b>] REACT</span>
          <span class="stamp">[<b>OK</b>] MCP</span>
          <span class="stamp">[<b>OK</b>] MULTI-MODEL</span>
          <span class="stamp">[<b>OK</b>] JDK17</span>
          <span class="stamp">[<b>OK</b>] MIT</span>
        </div>
      </div>
      <div class="hero-right">
        <div class="pane qualia-pane">
          <span class="pane-label">1:qualia</span>
          <div class="qualia-art">{{ QUALIA_ART }}</div>
          <div class="qualia-meta">FRAMEWORK MANUAL<span class="tagline">v0.2.0 · LOCAL-FIRST · MIT</span></div>
        </div>
      </div>
    </div>

    <!-- 核心模块 -->
    <div class="pane">
      <span class="pane-label">3:modules</span>
      <div class="pane-pad">
        <div class="sec-tag">CORE MODULES <span>· 五层内核</span></div>
        <h2 class="sec-title">核心模块</h2>
        <p class="sec-lede">Agent · Model · Tool · Memory · Skill 全部 Java 原生实现，Maven Central 直接引入。</p>
      </div>
      <div class="mod-row">
        <div v-for="m in modules" :key="m.no" class="mod">
          <span class="no">{{ m.no }}</span>
          <h3>{{ m.title }}</h3>
          <p>{{ m.desc }}</p>
        </div>
      </div>
    </div>

    <!-- 应用场景 / 环境要求 双窗 -->
    <div class="duo">
      <div class="pane">
        <span class="pane-label">4:usecases</span>
        <div class="pane-pad">
          <div class="sec-tag">USE CASES <span>· 应用场景</span></div>
          <div class="mini-list">
            <div v-for="u in usecasesLeft" :key="u.title" class="mini-card">
              <h3>{{ u.title }}</h3>
              <p>{{ u.desc }}</p>
            </div>
          </div>
        </div>
      </div>
      <div class="pane">
        <span class="pane-label">5:quickstart</span>
        <div class="pane-pad">
          <div class="sec-tag">QUICK START <span>· 环境要求</span></div>
          <div class="mini-list">
            <div class="mini-card">
              <h3>JDK 17+</h3>
              <p>运行时环境，Temurin / OpenJDK 均可</p>
            </div>
            <div class="mini-card">
              <h3>Maven 3.8+</h3>
              <p>构建工具，依赖自动从 Central 拉取</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- CTA -->
    <div class="pane">
      <span class="pane-label">6:cta</span>
      <div class="cta-body">
        <div>
          <div class="sec-tag">GET STARTED</div>
          <h2 class="sec-title">准备好开始了吗？</h2>
          <p class="sec-lede">几分钟内即可创建你的第一个 ReAct 智能体。</p>
        </div>
        <router-link class="btn btn-primary" to="/docs/qualia-docs">阅读教程 →</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ===== hero ===== */
.hero-pane {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 4px;
}

.hero-left {
  padding: 48px 44px 40px;
}

.attach {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-dim);
  margin-bottom: 20px;
}

.attach .dot { color: var(--green); }

.hero-title {
  font-family: var(--font-mono);
  font-size: clamp(28px, 3.4vw, 42px);
  font-weight: 700;
  line-height: 1.25;
  color: var(--ink-hi);
  margin-top: 14px;
}

.hero-title em {
  font-style: normal;
  color: var(--green);
}

.hero-sub {
  margin-top: 16px;
  color: var(--ink-dim);
  font-size: 14.5px;
  max-width: 470px;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 28px;
}

.hero-stamps {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  margin-top: 44px;
}

/* ===== 右侧 ANSI 块字窗格（垂直水平居中） ===== */
.hero-right {
  display: grid;
  grid-template-rows: 1fr;
}

.qualia-pane {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 34px 20px;
}

.qualia-art {
  font-family: 'Cascadia Mono', 'Cascadia Code', Consolas, var(--font-mono);
  font-size: 13px;
  line-height: 1.05;
  color: var(--green);
  white-space: pre;
  overflow-x: auto;
}

.qualia-meta {
  padding: 16px 0 0;
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.14em;
  color: #1d3527;
  text-align: center;
}

.qualia-meta .tagline {
  display: block;
  margin-top: 4px;
  color: var(--ink-dim);
}

@media (max-width: 900px) {
  .hero-pane { grid-template-columns: 1fr; }
}

/* ===== 模块窗格 ===== */
.pane-pad { padding: 40px 36px 28px; }

.mod-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  padding: 0 36px 32px;
}

.mod {
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 20px 20px 18px;
  transition: border-color 0.15s ease;
}

.mod:hover { border-color: #2e4636; }

.mod .no {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--ink-dim);
  letter-spacing: 0.14em;
}

.mod .no::before {
  content: '▍ ';
  color: var(--green);
}

.mod h3 {
  font-family: var(--font-mono);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-hi);
  margin: 10px 0 8px;
}

.mod p {
  font-size: 13px;
  color: var(--ink-dim);
  line-height: 1.7;
}

@media (max-width: 900px) {
  .mod-row { grid-template-columns: 1fr; }
}

/* ===== 双窗 ===== */
.duo {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
}

.mini-list {
  margin-top: 18px;
  display: grid;
  gap: 12px;
}

.mini-card {
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 18px 20px;
}

.mini-card h3 {
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-hi);
}

.mini-card p {
  font-size: 12.5px;
  color: var(--ink-dim);
  margin-top: 6px;
}

@media (max-width: 900px) {
  .duo { grid-template-columns: 1fr; }
}

/* ===== CTA ===== */
.cta-body {
  padding: 44px 36px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
</style>

