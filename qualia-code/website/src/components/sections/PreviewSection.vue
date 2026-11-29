<script setup lang="ts">
import { computed, ref } from 'vue'
import { previews } from '../../data/content'

const activeId = ref(previews[0].id)
const theme = ref<'dark' | 'light'>('dark')

const active = computed(() => previews.find((p) => p.id === activeId.value) ?? previews[0])
const currentSrc = computed(() => (theme.value === 'dark' ? active.value.dark : active.value.light))
</script>

<template>
  <section id="preview" class="pane pane-section preview">
    <span class="pane-label">3:preview</span>
    <div class="preview-pad">
      <div class="preview-head" v-reveal>
        <span class="sec-tag">## PREVIEW <span>──────────────────</span></span>
        <h2 class="sec-title">界面预览</h2>
        <p class="sec-lede">三栏布局、沙箱面板与主题切换——白天与深夜，都是同一套顺手的工作台。</p>
      </div>

      <div class="preview-panel" v-reveal>
        <div class="winbar">
          <button
            v-for="(p, i) in previews"
            :key="p.id"
            class="win-item"
            :class="{ 'is-active': p.id === activeId }"
            @click="activeId = p.id"
          >
            {{ i }}:{{ p.id }}
          </button>
          <span class="theme-toggle">
            <button
              class="theme-item"
              :class="{ 'is-on': theme === 'dark' }"
              @click="theme = 'dark'"
            >
              [dark]
            </button>
            <button
              class="theme-item"
              :class="{ 'is-on': theme === 'light' }"
              @click="theme = 'light'"
            >
              [light]
            </button>
          </span>
        </div>

        <div class="shot-area">
          <Transition name="shot-fade" mode="out-in">
            <img
              :key="currentSrc"
              :src="currentSrc"
              :alt="`${active.tab}（${theme === 'dark' ? '夜间' : '日间'}主题）`"
              class="shot-img"
              loading="lazy"
            />
          </Transition>
        </div>
        <div class="shot-caption">
          <span class="shot-name">{{ active.id }}.png · {{ theme }}</span>
          <span class="shot-desc">{{ active.tab }} —— {{ active.caption }}</span>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.preview {
  padding: 44px 34px 40px;
}

.preview-panel {
  margin-top: 30px;
  border: 1px solid var(--line);
}

.theme-toggle {
  margin-left: auto;
  display: inline-flex;
}

.theme-item {
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--bar-dim);
  padding: 6px 12px;
  border-left: 1px solid #0d2415;
  transition: color 0.15s ease;
}

.theme-item:hover {
  color: var(--bar-ink);
}

.theme-item.is-on {
  color: var(--bar-ink);
  background: var(--win-active-bg);
}

.shot-area {
  background: var(--bg-deep);
  padding: 22px 14px;
}

.shot-img {
  width: 100%;
  border: 1px solid var(--line);
}

.shot-caption {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 16px;
  padding: 10px 16px;
  border-top: 1px solid var(--line);
  background: var(--bg-pane);
}

.shot-name {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--pane-label);
  white-space: nowrap;
}

.shot-desc {
  font-size: 13px;
  color: var(--ink-dim);
  text-align: right;
}

.shot-fade-enter-active,
.shot-fade-leave-active {
  transition: opacity 0.22s ease;
}

.shot-fade-enter-from,
.shot-fade-leave-to {
  opacity: 0;
}

@media (max-width: 820px) {
  .preview {
    padding: 40px 22px 34px;
  }

  .shot-caption {
    flex-direction: column;
    gap: 4px;
  }

  .shot-desc {
    text-align: left;
  }
}
</style>
