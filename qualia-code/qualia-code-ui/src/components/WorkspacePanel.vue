<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/stores/workspace'
import { useSessionStore } from '@/stores/session'
import { usePreviewStore } from '@/stores/preview'
import ChangesPanel from './ChangesPanel.vue'
import BrowserPane from './BrowserPane.vue'
import FileTree from './FileTree.vue'
import FilePreview from './FilePreview.vue'

/**
 * 工作区面板壳（平移旧 index.html 的 steps-panel 结构与 toggleStepsPanel/toggleWsMaximize/initWsResize 逻辑）：
 * 文件 / 审查 / 浏览器三 Tab（文件树自侧栏迁回面板，随会话绑定显示）；绑定变化时镜像失效，
 * 切到文件 Tab 重新挂载 FileTree 即按当前绑定重载；标题随绑定显示项目名（沙箱态显示「沙箱」）；
 * 文件 Tab 支持分屏预览（左 FilePreview + 右 FileTree），预览打开时自动加宽面板；
 * 左缘拖拽调宽（252 ~ 视口余宽，不持久化）；
 * 放大转为覆盖层从右向左铺开盖住聊天区（占位符钉住布局避免重排）。
 * 浏览器 Tab 由 BrowserPane 渲染：地址栏工具栏（面包屑/URL + 刷新/reveal/外开/复制）
 * + srcdoc（HTML 预览）与外链网页双 iframe，沙箱策略对齐旧版。
 */
const { t } = useI18n()
const ws = useWorkspaceStore()
const sessionStore = useSessionStore()
const preview = usePreviewStore()

// label 存字典 key，渲染时 t() 翻译，保证切语言同步（文件在首位，对齐「先看结构再看变更」动线）
const TABS = [
  { id: 'wsFiles', icon: 'fa-folder-tree', label: 'wsPanel.files' },
  { id: 'wsChanges', icon: 'fa-code-pull-request', label: 'wsPanel.changes' },
  { id: 'wsPreview', icon: 'fa-globe', label: 'wsPanel.browser' },
] as const

const panelEl = ref<HTMLElement | null>(null)
const CHAT_MIN_WIDTH = 280
const PANEL_MIN_WIDTH = 252
let layoutObserver: ResizeObserver | undefined

onMounted(() => {
  const layout = panelEl.value?.parentElement
  if (!layout) return
  // 左栏隐藏后也维持单栏，避免窗口越缩小工作区反而恢复并排。
  const syncLayout = () => ws.setPanelOverlay(
    window.innerWidth <= 640 || layout.clientWidth < CHAT_MIN_WIDTH + PANEL_MIN_WIDTH,
  )
  syncLayout()
  layoutObserver = new ResizeObserver(syncLayout)
  layoutObserver.observe(layout)
})

onBeforeUnmount(() => layoutObserver?.disconnect())

// ===== 宽度拖拽：null = CSS 默认 420px；同一套钳制规则供程序化调宽复用 =====
const width = ref<number | null>(null)
const resizing = ref(false)

function clampWidth(w: number): number {
  const availableWidth = panelEl.value?.parentElement?.clientWidth ?? 0
  const maxWidth = Math.max(PANEL_MIN_WIDTH, availableWidth - CHAT_MIN_WIDTH)
  return Math.min(maxWidth, Math.max(PANEL_MIN_WIDTH, w))
}

function startResize(e: MouseEvent) {
  e.preventDefault()
  const panel = panelEl.value
  if (!panel) return
  resizing.value = true
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const panelRight = panel.getBoundingClientRect().right
  const onMove = (ev: MouseEvent) => {
    width.value = clampWidth(panelRight - ev.clientX)
  }
  const onUp = () => {
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
    resizing.value = false
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}

const panelStyle = computed(() => {
  return {
    '--workspace-chat-min': `${CHAT_MIN_WIDTH}px`,
    '--workspace-panel-min': `${PANEL_MIN_WIDTH}px`,
    '--workspace-width': width.value == null ? undefined : `${width.value}px`,
  }
})

// ===== 最大化两阶段动画（对齐旧 toggleWsMaximize）=====
// 进入：以当前宽度进 overlay（右缘不动）→ 双 rAF 后置 maximized 触发宽度过渡；占位符接管原 flex 位置
// 还原：先撤 maximized 滑回原宽，动画结束后退出 overlay 并撤占位符
const overlaying = ref(false)
const heldWidth = ref(0)
let maximizeFrame = 0
let restoreTimer = 0

function clearPanelTransition() {
  cancelAnimationFrame(maximizeFrame)
  window.clearTimeout(restoreTimer)
  overlaying.value = false
}

onBeforeUnmount(clearPanelTransition)

function toggleMax() {
  window.clearTimeout(restoreTimer)
  cancelAnimationFrame(maximizeFrame)
  if (!ws.panelMaximized) {
    if (!overlaying.value) heldWidth.value = panelEl.value?.getBoundingClientRect().width ?? 0
    overlaying.value = true
    maximizeFrame = requestAnimationFrame(() => {
      maximizeFrame = requestAnimationFrame(() => {
        ws.panelMaximized = true
      })
    })
  } else {
    ws.panelMaximized = false
    restoreTimer = window.setTimeout(() => {
      overlaying.value = false
    }, 330)
  }
}

// 关闭面板时立即清理放大态（不播还原动画，避免与折叠动画打架）；同帧撤 overlay
function closePanel() {
  clearPanelTransition()
  ws.togglePanel()
}

// 兜底：面板折叠时保证退出覆盖态
watch(
  () => ws.panelHidden,
  (collapsed) => {
    if (collapsed) clearPanelTransition()
  },
)
watch(() => ws.panelOverlay, clearPanelTransition)

// 预览打开联动（对齐旧 showPreviewFrame）：面板展开 + 切浏览器 Tab；seq 兼具「mode 不变的重复 open」触发
watch(
  [() => preview.mode, () => preview.seq],
  ([mode]) => {
    if (mode === 'none') return
    ws.openPanel()
    ws.switchTab('wsPreview')
  },
)

// ===== 文件预览分屏自动加宽：previewFile 打开时确保面板宽度足够显示双栏 =====
const PREVIEW_MIN_WIDTH = 860
let autoWidened = false
watch(
  () => ws.previewFile,
  (file) => {
    if (file) {
      const current = width.value ?? 420
      if (current < PREVIEW_MIN_WIDTH) {
        width.value = clampWidth(PREVIEW_MIN_WIDTH)
        autoWidened = true
      }
    } else if (autoWidened) {
      width.value = null
      autoWidened = false
    }
  },
)

// ===== 分屏内左右拖拽调整树区宽度 =====
const TREE_DEFAULT = 200
const TREE_MIN = 120
const TREE_MAX = 360
const treeWidth = ref(TREE_DEFAULT)
const splitResizing = ref(false)

function startSplitResize(e: MouseEvent) {
  e.preventDefault()
  splitResizing.value = true
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
  const treeEl = (e.target as HTMLElement).parentElement?.querySelector('.ws-split-tree')
  if (!treeEl) return
  const treeRight = treeEl.getBoundingClientRect().right
  const onMove = (ev: MouseEvent) => {
    treeWidth.value = Math.min(TREE_MAX, Math.max(TREE_MIN, treeRight - ev.clientX))
  }
  const onUp = () => {
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
    splitResizing.value = false
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}
</script>

<template>
  <!-- 最大化/还原过渡期间钉住聊天区布局（等价旧 #wsPlaceholder） -->
  <div v-if="overlaying" :style="{ width: heldWidth + 'px', maxWidth: `calc(100% - ${CHAT_MIN_WIDTH}px)`, flexShrink: '0' }"></div>

  <aside
    ref="panelEl"
    class="steps-panel"
    :class="{ collapsed: ws.panelHidden, maximized: ws.panelMaximized, overlay: overlaying || ws.panelOverlay, 'narrow-overlay': ws.panelOverlay, resizing }"
    :style="panelStyle"
    :inert="ws.panelHidden"
  >
    <div class="ws-resizer" @mousedown="startResize"></div>
    <div class="steps-panel-header">
      <h4>
        <i class="fas fa-layer-group"></i>
        <span class="ws-title-name" :title="ws.current?.path">{{ t('wsPanel.title') }}</span>
      </h4>
      <div class="steps-panel-actions">
        <button v-if="!ws.panelOverlay" :title="ws.panelMaximized ? t('wsPanel.restore') : t('wsPanel.maximize')" @click="toggleMax">
          <i
            class="fas"
            :class="ws.panelMaximized ? 'fa-down-left-and-up-right-to-center' : 'fa-up-right-and-down-left-from-center'"
          ></i>
        </button>
        <button :title="t('common.close')" @click="closePanel"><i class="fas fa-times"></i></button>
      </div>
    </div>
    <div class="ws-tabs">
      <button
        v-for="tab in TABS"
        :key="tab.id"
        class="ws-tab"
        :class="{ active: ws.activeTab === tab.id, dot: ws.tabDots[tab.id] }"
        @click="ws.switchTab(tab.id)"
      >
        <i class="fas" :class="tab.icon"></i> {{ t(tab.label) }}
      </button>
    </div>

    <!-- 文件 Tab：有会话即渲染（未绑定 = 派生沙箱树，随会话 id 变化重载）；无会话才显示空态 -->
    <div class="ws-pane" :class="{ active: ws.activeTab === 'wsFiles' }" id="wsFiles">
      <div v-if="sessionStore.currentSessionId" class="ws-files-split" :class="{ 'split-resizing': splitResizing }">
        <!-- 左：文件预览（previewFile 存在时显示） -->
        <div v-if="ws.previewFile" class="ws-split-preview">
          <FilePreview :path="ws.previewFile.path" @close="ws.closeFilePreview()" />
        </div>
        <!-- 拖拽手柄：预览与树之间 -->
        <div
          v-if="ws.previewFile"
          class="split-resizer"
          @mousedown="startSplitResize"
        ></div>
        <!-- 右：文件树 -->
        <div
          class="ws-split-tree"
          :class="{ 'tree-narrow': !!ws.previewFile }"
          :style="ws.previewFile ? { flex: '0 0 ' + treeWidth + 'px' } : undefined"
        >
          <div class="pf-scroll">
            <FileTree :active-path="ws.previewFile?.path" @open="ws.openFilePreview($event)" />
          </div>
        </div>
      </div>
      <div v-else class="pf-empty">
        <i class="fas fa-folder-plus"></i>
        <span>{{ t('wsPanel.filesEmpty') }}</span>
      </div>
    </div>
    <div class="ws-pane" :class="{ active: ws.activeTab === 'wsChanges' }" id="wsChanges">
      <ChangesPanel />
      <div class="cp-note"><i class="fas fa-circle-info"></i> {{ t('wsPanel.changesNote') }}</div>
    </div>
    <div class="ws-pane" :class="{ active: ws.activeTab === 'wsPreview' }" id="wsPreview">
      <BrowserPane />
    </div>
  </aside>
</template>
