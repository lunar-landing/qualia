<script setup lang="ts">
import { version, repoUrl } from '../../data/content'
</script>

<template>
  <section class="pane pane-section cta">
    <span class="pane-label">6:start</span>
    <div class="cta-pad">
      <span class="cta-tag" v-reveal>$ ready?</span>
      <h2 class="cta-title" v-reveal="60">把工作流收回自己的机器</h2>
      <p class="cta-sub" v-reveal="120">OPEN-SOURCE · v{{ version }} · MIT — 一次构建，CLI / WEB / DESKTOP 三端可用。</p>
      <div class="cta-actions" v-reveal="180">
        <a href="#quickstart" class="btn btn-primary">快速开始 →</a>
        <a v-if="repoUrl" :href="repoUrl" target="_blank" rel="noopener" class="btn btn-ghost">$ 查看源码</a>
      </div>
    </div>
  </section>
</template>

<style scoped>
.cta-pad {
  padding: 64px 40px 60px;
  text-align: center;
}

.cta-tag {
  font-family: var(--font-mono);
  font-size: 13px;
  color: var(--green);
}

.cta-title {
  margin-top: 14px;
  font-family: var(--font-mono);
  font-size: clamp(24px, 3.4vw, 34px);
  font-weight: 700;
  color: var(--ink-hi);
}

.cta-sub {
  margin-top: 12px;
  font-family: var(--font-mono);
  font-size: 12.5px;
  letter-spacing: 0.08em;
  color: var(--ink-dim);
}

.cta-actions {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 30px;
}
</style>
