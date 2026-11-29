<script setup lang="ts">
import CodeBlock from '../ui/CodeBlock.vue'
import { steps, version } from '../../data/content'
</script>

<template>
  <section id="quickstart" class="pane pane-section quickstart">
    <span class="pane-label">4:quickstart</span>
    <div class="qs-pad">
      <div class="qs-head" v-reveal>
        <span class="sec-tag">## QUICK START <span>──────────────────</span></span>
        <h2 class="sec-title">五分钟跑起来</h2>
        <p class="sec-lede">一份构建产出三种形态。桌面免安装版适合直接分发，Web 与 CLI 共享同一份本地配置。</p>
      </div>

      <ol class="steps">
        <li v-for="(step, i) in steps" :key="step.title" class="step" v-reveal="i * 70">
          <span class="step-no">[{{ String(i + 1).padStart(2, '0') }}]</span>
          <div class="step-main">
            <div class="step-row">
              <h3 class="step-title">{{ step.title }}</h3>
              <span class="step-note">{{ step.note }}</span>
            </div>
            <CodeBlock :code="step.code" :label="`step-${i + 1} · shell`" />
          </div>
        </li>
      </ol>

      <p class="qs-hint" v-reveal>
        DESKTOP ARTIFACT → qualia-code-desktop/target/dist/{{ version }}/Qualia Code/Qualia Code.exe（macOS 为 .app，正式分发需签名 + 公证）
      </p>
    </div>
  </section>
</template>

<style scoped>
.quickstart {
  padding: 44px 34px 40px;
}

.steps {
  list-style: none;
  margin: 34px 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}

.step {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr);
  gap: 20px;
  padding-block: 6px 22px;
}

.step + .step {
  border-top: 1px dashed var(--line-dash);
  padding-top: 22px;
}

.step-no {
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--green);
  padding-top: 3px;
}

.step-row {
  display: flex;
  align-items: baseline;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.step-title {
  font-family: var(--font-mono);
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink-hi);
}

.step-note {
  font-size: 12.5px;
  color: var(--ink-dim);
}

.qs-hint {
  margin-top: 6px;
  padding: 13px 18px;
  border: 1px dashed var(--line-soft);
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
}

@media (max-width: 640px) {
  .quickstart {
    padding: 40px 22px 34px;
  }

  .step {
    grid-template-columns: 44px minmax(0, 1fr);
    gap: 12px;
  }
}
</style>
