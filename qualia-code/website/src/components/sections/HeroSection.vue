<script setup lang="ts">
import TerminalDemo from '../ui/TerminalDemo.vue'
import { version, repoUrl } from '../../data/content'
</script>

<template>
  <section id="top" class="hero">
    <div class="hero-grid">
      <div class="pane hero-main">
        <span class="pane-label">0:hero</span>
        <div class="hero-pad">
          <div class="hero-tag" v-reveal>
            <b>[OPEN-SOURCE]</b> v{{ version }} · MIT
          </div>
          <h1 class="hero-title" v-reveal="60">
            AI coding agent,<br />on <em>your</em> machine.
          </h1>
          <p class="hero-sub" v-reveal="120">
            用自然语言描述需求，Qualia Code 自动拆解任务、调用工具、审查变更——
            整个工作流在你的本地完成，没有云端账号，没有数据上传。
          </p>
          <div class="hero-actions" v-reveal="180">
            <a href="#quickstart" class="btn btn-primary">下载桌面版 →</a>
            <a v-if="repoUrl" :href="repoUrl" target="_blank" rel="noopener" class="btn btn-ghost">$ 查看源码</a>
            <a v-else href="#preview" class="btn btn-ghost">$ 界面预览</a>
          </div>
          <div class="hero-meta" v-reveal="240">
            <span><b>[OK]</b> CLI</span>
            <span><b>[OK]</b> WEB</span>
            <span><b>[OK]</b> DESKTOP</span>
            <span><b>[OK]</b> JDK17</span>
            <span><b>[OK]</b> MIT</span>
          </div>
        </div>
      </div>

      <div class="hero-side">
        <div class="pane hero-term" v-reveal="200">
          <span class="pane-label">1:agent</span>
          <div class="hero-term-pad">
            <TerminalDemo />
          </div>
        </div>
        <div class="pane hero-shot" v-reveal="260">
          <span class="pane-label">2:workspace</span>
          <img :src="`screenshots/workspace-dark.png`" alt="沙箱工作区（夜间主题）" loading="lazy" />
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero {
  --top-offset: calc(var(--topbar-h) + 8px);
  margin-top: 4px;
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr);
  gap: 4px;
  align-items: stretch;
}

/* 首行面板：去掉顶部描边（header 下的那道线），主面板左上角圆角 */
.hero-main {
  display: flex;
  flex-direction: column;
  border-top: none;
  border-top-left-radius: 16px;
}

.hero-main .pane-label {
  border-top-left-radius: 15px;
}

.hero-side {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.hero-term {
  display: flex;
  flex-direction: column;
  border-top: none;
}

.hero-term-pad {
  padding: 40px 16px 0;
  flex: 1;
  display: flex;
}

.hero-term-pad > :deep(.term) {
  flex: 1;
}

.hero-shot img {
  width: 100%;
}

.hero-shot {
  padding-top: 24px;
}

.hero-main {
  display: flex;
  flex-direction: column;
}

.hero-pad {
  padding: 52px 44px 48px;
  display: flex;
  flex-direction: column;
  flex: 1;
}

.hero-tag {
  font-family: var(--font-mono);
  font-size: 12.5px;
  letter-spacing: 0.12em;
  color: var(--ink-dim);
}

.hero-tag b {
  color: var(--green);
  font-weight: 400;
}

.hero-title {
  margin-top: 22px;
  font-family: var(--font-mono);
  font-size: clamp(32px, 4.4vw, 50px);
  font-weight: 700;
  line-height: 1.28;
  letter-spacing: 0;
  color: var(--ink-hi);
}

.hero-title em {
  font-style: normal;
  color: var(--green);
}

.hero-sub {
  margin-top: 20px;
  max-width: 470px;
  font-size: 14.5px;
  color: var(--ink-body);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 34px;
}

.hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 22px;
  margin-top: auto;
  padding-top: 36px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
}

.hero-meta b {
  color: var(--green);
  font-weight: 400;
}

@media (max-width: 920px) {
  .hero-grid {
    grid-template-columns: 1fr;
  }

  .hero-pad {
    padding: 44px 28px 36px;
  }
}
</style>
