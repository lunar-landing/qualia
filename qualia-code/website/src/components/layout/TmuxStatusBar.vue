<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { version } from '../../data/content'

const time = ref('')
let timer: ReturnType<typeof setInterval> | null = null

function tick() {
  const now = new Date()
  time.value = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

onMounted(() => {
  tick()
  timer = setInterval(tick, 15000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <footer class="statusbar">
    <span class="s-chip">qualia</span>
    <span class="s-item">LOCAL-FIRST · v{{ version }}</span>
    <span class="s-right">
      <span class="s-item">本地 · NO UPLOAD</span>
      <span class="s-time">{{ time }}</span>
    </span>
  </footer>
</template>

<style scoped>
.statusbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 50;
  display: flex;
  align-items: center;
  height: var(--statusbar-h);
  background: var(--bar-bg);
  font-family: var(--font-mono);
  font-size: 12px;
}

.s-chip {
  background: var(--chip);
  color: var(--chip-ink);
  font-weight: 700;
  padding-inline: 12px;
  height: 100%;
  display: inline-flex;
  align-items: center;
}

.s-item {
  color: var(--bar-dim);
  padding-inline: 12px;
  white-space: nowrap;
}

.s-right {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
}

.s-time {
  color: var(--bar-ink);
  padding-inline: 12px;
}

@media (max-width: 560px) {
  .s-item {
    display: none;
  }
}
</style>
