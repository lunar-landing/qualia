<script setup lang="ts">
import { version, repoUrl } from '../../data/content'

const year = new Date().getFullYear()
</script>

<template>
  <section class="pane pane-section footer-pane">
    <span class="pane-label">9:footer</span>
    <div class="footer-grid">
      <div class="footer-brand">
        <p class="fb-name">qualia-code</p>
        <p class="fb-line">开源、本地运行的 AI 编码助手。<br />数据不出机器，一切由你掌控。</p>
      </div>
      <div class="footer-col">
        <span class="fc-head">[ product ]</span>
        <a href="#features">features</a>
        <a href="#forms">forms</a>
        <a href="#preview">preview</a>
      </div>
      <div class="footer-col">
        <span class="fc-head">[ start ]</span>
        <a href="#quickstart">quickstart</a>
        <a href="#privacy">local-first</a>
      </div>
      <div class="footer-col">
        <span class="fc-head">[ meta ]</span>
        <span class="fc-static">v{{ version }} · MIT</span>
        <a v-if="repoUrl" :href="repoUrl" target="_blank" rel="noopener">source</a>
      </div>
    </div>
    <div class="footer-bar">
      <span>© {{ year }} qualia-code · MIT LICENSE</span>
      <span>UPTIME 100% · LOCAL · NO UPLOAD</span>
    </div>
  </section>
</template>

<style scoped>
.footer-pane {
  padding: 44px 34px 0;
}

.footer-grid {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr 1fr;
  gap: 32px;
}

.fb-name {
  font-family: var(--font-mono);
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-hi);
}

.fb-line {
  margin-top: 12px;
  font-size: 13.5px;
  color: var(--ink-dim);
}

.footer-col {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.fc-head {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--green);
  letter-spacing: 0.08em;
  margin-bottom: 4px;
}

.footer-col a,
.fc-static {
  font-family: var(--font-mono);
  font-size: 13px;
  color: var(--ink-dim);
}

.footer-col a:hover {
  color: var(--ink-hi);
}

.footer-bar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-top: 36px;
  padding: 14px 0;
  border-top: 1px solid var(--line);
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-dim);
}

@media (max-width: 820px) {
  .footer-grid {
    grid-template-columns: 1fr 1fr;
  }

  .footer-bar {
    flex-direction: column;
    gap: 6px;
  }
}
</style>
