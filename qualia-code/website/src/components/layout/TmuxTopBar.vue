<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { navWindows, version, repoUrl } from '../../data/content'

const activeId = ref('top')
let observer: IntersectionObserver | null = null

onMounted(() => {
  observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) activeId.value = entry.target.id
      }
    },
    { rootMargin: '-38% 0px -55% 0px' },
  )
  for (const win of navWindows) {
    const el = document.getElementById(win.id)
    if (el) observer.observe(el)
  }
})

onBeforeUnmount(() => observer?.disconnect())
</script>

<template>
  <header class="topbar">
    <div class="topbar-inner">
      <span class="sess">qualia-site</span>

      <nav class="wins" aria-label="页面导航">
        <a
          v-for="win in navWindows"
          :key="win.id"
          :href="`#${win.id}`"
          class="win"
          :class="{ 'is-active': activeId === win.id }"
        >
          {{ win.label }}
        </a>
      </nav>

      <span class="host">
        <a v-if="repoUrl" :href="repoUrl" target="_blank" rel="noopener" class="host-link">src</a>
        <span>qualia@localhost · v{{ version }}</span>
      </span>
    </div>
  </header>
</template>

<style scoped>
.topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  background: var(--bar-bg);
}

.topbar-inner {
  display: flex;
  align-items: stretch;
  height: var(--topbar-h);
}

.sess {
  display: inline-flex;
  align-items: center;
  padding-inline: 14px;
  background: var(--chip);
  color: var(--chip-ink);
  font-family: var(--font-mono);
  font-size: 12.5px;
  font-weight: 700;
  white-space: nowrap;
}

.wins {
  display: flex;
  align-items: stretch;
  overflow-x: auto;
  scrollbar-width: none;
}

.wins::-webkit-scrollbar {
  display: none;
}

.win {
  display: inline-flex;
  align-items: center;
  padding-inline: 14px;
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--bar-dim);
  border-right: 1px solid #0d2415;
  white-space: nowrap;
  transition: color 0.15s ease, background-color 0.15s ease;
}

.win:hover {
  color: var(--bar-ink);
}

.win.is-active {
  color: var(--bar-ink);
  background: var(--win-active-bg);
}

.host {
  display: inline-flex;
  align-items: center;
  gap: 14px;
  margin-left: auto;
  padding-inline: 14px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--bar-dim);
  white-space: nowrap;
}

.host-link {
  color: var(--bar-ink);
  text-decoration: underline;
  text-underline-offset: 3px;
  text-decoration-color: #2e6d47;
}

@media (max-width: 760px) {
  .host {
    display: none;
  }
}
</style>
