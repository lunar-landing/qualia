<script setup lang="ts">
import { features } from '../../data/content'
</script>

<template>
  <section id="features" class="pane pane-section features">
    <span class="pane-label">1:features</span>
    <div class="features-pad">
      <div class="features-head" v-reveal>
        <span class="sec-tag">## FEATURES <span>──────────────────</span></span>
        <h2 class="sec-title">一个助手，四种能力</h2>
        <p class="sec-lede">从需求拆解到变更审查，从知识库到定时任务——覆盖真实开发中的完整协作链路。</p>
      </div>

      <div class="rows">
        <div v-for="(feature, i) in features" :key="feature.no" class="row" v-reveal="i * 70">
          <span class="row-no">[{{ feature.no }}]</span>
          <span class="row-name">{{ feature.title }}</span>
          <span class="row-desc">{{ feature.desc }}</span>
          <span class="stamp">{{ feature.tag }}</span>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.features {
  padding: 44px 34px 40px;
}

.rows {
  margin-top: 34px;
}

.row {
  display: grid;
  grid-template-columns: 64px 250px 1fr auto;
  gap: 20px;
  align-items: baseline;
  padding: 16px 10px;
  border-top: 1px dashed var(--line-dash);
  transition: background-color 0.15s ease;
}

.row:last-child {
  border-bottom: 1px dashed var(--line-dash);
}

.row:hover {
  background: rgba(74, 222, 128, 0.03);
}

.row-no {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-dim);
}

.row-name {
  font-family: var(--font-mono);
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink-hi);
}

.row-desc {
  font-size: 13.5px;
  color: var(--ink-dim);
}

@media (max-width: 880px) {
  .features {
    padding: 40px 22px 34px;
  }

  .row {
    grid-template-columns: 52px 1fr auto;
  }

  .row-desc {
    grid-column: 2 / 3;
    grid-row: 2;
  }
}
</style>
