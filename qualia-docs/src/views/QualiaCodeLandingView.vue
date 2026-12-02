<script setup lang="ts">
const capabilities = [
  { title: '代码生成', desc: '理解需求后自动生成高质量代码。' },
  { title: 'ReAct 推理', desc: '基于 ReAct 模式自主思考、规划执行任务。' },
  { title: '代码分析', desc: '理解代码结构和架构并给出改进建议。' },
  { title: 'MCP 协议', desc: '无缝集成外部工具和数据源。' },
  { title: '上下文记忆', desc: '理解项目上下文并保持编码连贯性。' },
  { title: '多模型适配', desc: '通义千问、OpenAI、DeepSeek、智谱等多种大语言模型。' },
]

const usecases = [
  { title: '代码补全', desc: '智能预测和补全代码' },
  { title: 'Bug 修复', desc: '自动定位和修复代码缺陷' },
  { title: '代码重构', desc: '分析代码结构并优化' },
  { title: '单元测试', desc: '生成高质量测试代码' },
]
</script>

<template>
  <div class="tmux-main qc">
    <!-- hero -->
    <div class="pane">
      <span class="pane-label">0:qualia-code</span>
      <div class="qc-hero">
        <div class="sec-tag">QUALIA CODE <span>· 附录 A</span></div>
        <h1 class="qc-title">开源 AI 编码助手，<br><em>本地运行。</em></h1>
        <p class="qc-sub">
          用自然语言描述需求，Qualia Code 自动拆解任务、调用工具、审查变更——整个工作流在你的机器上完成，没有云端账号，没有数据上传。提供 Web、桌面、TUI 与 CLI 四种形态，会话与配置四端互通。
        </p>
        <div class="hero-actions">
          <router-link class="btn btn-primary" to="/qc/docs/start">快速开始 →</router-link>
          <a
            class="btn btn-ghost"
            href="https://github.com/lunar-landing/qualia"
            target="_blank"
            rel="noopener noreferrer"
          >GitHub</a>
        </div>
      </div>
    </div>

    <!-- 核心能力 -->
    <div class="pane">
      <span class="pane-label">1:capabilities</span>
      <div class="pane-pad">
        <div class="sec-tag">FEATURES <span>· 核心能力</span></div>
        <div class="spec-list">
          <div v-for="c in capabilities" :key="c.title" class="spec-item">
            <h3>{{ c.title }}</h3>
            <p>{{ c.desc }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- 应用场景 -->
    <div class="pane">
      <span class="pane-label">2:usecases</span>
      <div class="pane-pad">
        <div class="sec-tag">USE CASES <span>· 应用场景</span></div>
        <div class="spec-list">
          <div v-for="u in usecases" :key="u.title" class="spec-item">
            <h3>{{ u.title }}</h3>
            <p>{{ u.desc }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- CTA -->
    <div class="pane">
      <span class="pane-label">3:cta</span>
      <div class="cta-body">
        <div>
          <div class="sec-tag">GET STARTED</div>
          <h2 class="sec-title">让 AI 成为您的编程伙伴</h2>
          <p class="sec-lede">几分钟内构建您的编码助手。</p>
        </div>
        <router-link class="btn btn-primary" to="/qc/docs/start">快速开始 →</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.qc-hero {
  padding: 52px 48px 46px;
}

.qc-title {
  font-family: var(--font-mono);
  font-size: clamp(26px, 3vw, 36px);
  font-weight: 700;
  line-height: 1.3;
  color: var(--ink-hi);
  margin-top: 14px;
}

.qc-title em {
  font-style: normal;
  color: var(--green);
}

.qc-sub {
  margin-top: 16px;
  color: var(--ink-dim);
  font-size: 14.5px;
  max-width: 560px;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 28px;
}

.pane-pad { padding: 36px 40px 32px; }

.codeblock {
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 16px 18px;
  font-family: var(--font-mono);
  font-size: 12.5px;
  line-height: 2.1;
  white-space: pre;
  overflow-x: auto;
  margin-top: 18px;
  color: var(--ink-body);
}

.t-p { color: var(--green); font-weight: 700; }
.t-cm { color: var(--ink-dim); }

.spec-list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 20px;
}

.spec-item {
  background: var(--bg-deep);
  border: 1px solid var(--line-soft);
  padding: 18px 20px;
  transition: border-color 0.15s ease;
}

.spec-item:hover { border-color: #2e4636; }

.spec-item h3 {
  font-family: var(--font-mono);
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-hi);
}

.spec-item h3::before {
  content: '§ ';
  color: var(--green);
}

.spec-item p {
  font-size: 12.5px;
  color: var(--ink-dim);
  margin-top: 6px;
}

@media (max-width: 900px) {
  .spec-list { grid-template-columns: 1fr; }
}

.cta-body {
  padding: 40px 48px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
</style>
