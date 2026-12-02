<script setup lang="ts">
import { useRoute } from 'vue-router'
import { computed, ref, onMounted, onUnmounted } from 'vue'

const route = useRoute()
const isDocPage = computed(() => route.path.startsWith('/docs'))
const isCodePage = computed(() => route.path.startsWith('/product/') || route.path.startsWith('/qc/docs'))

const time = ref('')
let timer: ReturnType<typeof setInterval> | null = null

function tick() {
  const now = new Date()
  time.value = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

const activeWinLabel = computed(() => {
  if (isCodePage.value) return '2:qualia-code'
  if (isDocPage.value) return '1:教程'
  return '0:首页'
})

onMounted(() => {
  tick()
  timer = setInterval(tick, 15000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <div class="app-layout">
    <!-- tmux 顶栏 -->
    <header class="topbar">
      <div class="topbar-inner">
        <span class="sess">qualia-docs</span>

        <nav class="wins" aria-label="页面导航">
          <router-link to="/" class="win" :class="{ 'is-active': route.path === '/' }">0:首页</router-link>
          <router-link to="/docs/qualia-docs" class="win" :class="{ 'is-active': isDocPage }">1:教程</router-link>
          <div class="win-wrap">
            <router-link to="/product/qualia-code" class="win" :class="{ 'is-active': isCodePage }">2:qualia-code <span class="win-caret">▾</span></router-link>
            <div class="win-drop">
              <router-link to="/product/qualia-code" class="win-drop-item">产品主页</router-link>
              <router-link to="/qc/docs/start" class="win-drop-item">产品文档 · 快速开始</router-link>
            </div>
          </div>
        </nav>

        <span class="host">
          <a
            href="https://github.com/lunar-landing/qualia"
            target="_blank"
            rel="noopener noreferrer"
            class="hlink"
          >src</a>
          <span>docs@qualia · v0.2.0</span>
        </span>
      </div>
    </header>

    <!-- Main Content -->
    <main class="app-main">
      <router-view v-slot="{ Component, route: viewRoute }">
        <Transition name="page" mode="out-in">
          <component :is="Component" :key="viewRoute.path" />
        </Transition>
      </router-view>
    </main>

    <!-- tmux 状态栏 -->
    <footer class="statusbar">
      <span class="s-chip">qualia-docs</span>
      <span class="s-item">{{ activeWinLabel }}*</span>
      <span class="s-item">LOCAL-FIRST · v0.2.0</span>
      <span class="s-right">
        <span class="s-item">本地 · NO UPLOAD</span>
        <span class="s-time">{{ time }}</span>
      </span>
    </footer>
  </div>
</template>

<style scoped>
.app-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* ===== tmux 顶栏（同官网 TmuxTopBar 结构） ===== */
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

.wins::-webkit-scrollbar { display: none; }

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

.win:hover { color: var(--bar-ink); }

.win-caret {
  font-size: 9px;
  color: var(--bar-dim);
  margin-left: 2px;
}
.win-wrap:hover .win-caret { color: var(--bar-ink); }

.win-wrap {
  position: relative;
  display: inline-flex;
}
.win-drop {
  position: absolute;
  top: 100%;
  left: 0;
  min-width: 168px;
  display: none;
  flex-direction: column;
  background: var(--bg, #06080d);
  border: 1px solid var(--line-soft);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.55);
  z-index: 60;
}
.win-wrap:hover .win-drop {
  display: flex;
}
.win-drop-item {
  padding: 9px 14px;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--bar-dim);
  white-space: nowrap;
}
.win-drop-item + .win-drop-item {
  border-top: 1px solid var(--line-dash);
}
.win-drop-item:hover {
  color: var(--bar-ink);
  background: var(--win-active-bg);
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

.hlink {
  color: var(--bar-ink);
  text-decoration: underline;
  text-underline-offset: 3px;
  text-decoration-color: #2e6d47;
}

@media (max-width: 760px) {
  .host { display: none; }
}

/* ===== 主内容 ===== */
.app-main {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.page-enter-active,
.page-leave-active {
  transition: opacity 0.18s ease;
}
.page-enter-from,
.page-leave-to {
  opacity: 0;
}

/* ===== tmux 状态栏（同官网 TmuxStatusBar 结构） ===== */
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
  .s-item { display: none; }
}
</style>
