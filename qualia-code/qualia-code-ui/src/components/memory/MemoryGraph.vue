<script setup lang="ts">
/**
 * 记忆图谱画布：全局 / 当前项目双枢纽径向布局（纯 SVG，无第三方图形库）。
 * 越靠近枢纽 = 越近期修改（modifiedAt 新→旧分三环）；偏好 = 雾蓝，项目约定 = 银白，
 * 停用 = 虚线空心；选中节点进入聚焦态——非邻域淡出、归属边点亮、links 关系边流动虚线。
 * 布局坐标系 1000×620 viewBox，preserveAspectRatio=none 拉伸铺满，节点按百分比定位。
 */
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMemoryStore, dedupeLinks } from '@/stores/memory'
import type { Memory } from '@/types'

const mem = useMemoryStore()
const { t } = useI18n()

const VB_W = 1000
const VB_H = 620
const HUBS = { global: { x: 270, y: 310 }, project: { x: 730, y: 310 } }
// 圆盘最大半径（叶序最外圈节点到枢纽的距离上限）
const DISC_R = 190
const GOLDEN_ANGLE = 137.5 * (Math.PI / 180)

interface GraphNode {
  m: Memory
  x: number
  y: number
}

/** 布局坐标点（posOf 索引值 / 边端点窄化共用） */
type Pos = { x: number; y: number }

/**
 * 叶序圆盘布局（黄金角）：组内按 modifiedAt 新→旧排序，节点沿 r=C·√i、θ=i·137.5°
 * 铺满一个圆盘 —— 越新的记忆越靠近枢纽（i 小 → r 小），节点均匀散布、永不重叠，
 * 条数增减时自然向外/向内散开。全局簇与项目簇各占一个圆盘，互不越界。
 */
function layout(mems: Memory[], hub: 'global' | 'project'): GraphNode[] {
  const sorted = [...mems].sort((a, b) => b.modifiedAt - a.modifiedAt)
  const n = sorted.length
  if (n === 0) return []
  const cx = HUBS[hub].x
  const cy = HUBS[hub].y
  const C = DISC_R / Math.sqrt(n)
  return sorted.map((m, idx) => {
    const i = idx + 1
    const rad = C * Math.sqrt(i)
    const a = i * GOLDEN_ANGLE
    return {
      m,
      x: Math.min(VB_W - 70, Math.max(70, cx + rad * Math.cos(a))),
      y: Math.min(VB_H - 40, Math.max(70, cy + rad * Math.sin(a))),
    }
  })
}

const nodes = computed<GraphNode[]>(() => [
  ...layout(mem.globalMemories, 'global'),
  ...layout(mem.projectMemories, 'project'),
])

const posOf = computed(() => {
  const map: Record<string, { x: number; y: number }> = {}
  for (const n of nodes.value) map[n.m.id] = { x: n.x, y: n.y }
  return map
})

/** 选中记忆 id（枢纽选中不算聚焦节点，但整组邻边点亮） */
const selId = computed(() => (mem.selection?.kind === 'memory' ? mem.selection.id : null))
const selHubScope = computed(() => (mem.selection?.kind === 'hub' ? mem.selection.scope : null))

function hubOf(m: Memory): 'global' | 'project' {
  return m.scope === 'global' ? 'global' : 'project'
}
function isNeighbor(id: string): boolean {
  if (selId.value) return id === selId.value || linkEdges.value.some((e) => (e.from === selId.value && e.to === id) || (e.to === selId.value && e.from === id))
  if (selHubScope.value) {
    const m = mem.byId[id]
    return !!m && m.scope === selHubScope.value
  }
  return false
}
const focusing = computed(() => mem.selection != null)

/** 归属边：枢纽 → 节点，二次曲线微弯；选中邻域点亮 */
const hubEdges = computed(() =>
  nodes.value.map((n) => {
    const h = HUBS[hubOf(n.m)]
    const mx = (h.x + n.x) / 2
    const my = (h.y + n.y) / 2 - 26
    const hot = selId.value === n.m.id || (selHubScope.value != null && n.m.scope === selHubScope.value)
    return { d: `M${h.x} ${h.y} Q${mx.toFixed(1)} ${my.toFixed(1)} ${n.x} ${n.y}`, hot }
  }),
)

/** links 关系边：双向去重后只画一条；端点任一被删即悬空过滤 */
const linkEdges = computed(() => {
  const pos = posOf.value
  return dedupeLinks(mem.list)
    .map((e) => ({ e, p: pos[e.from], q: pos[e.to] }))
    .filter((x): x is { e: typeof x.e; p: Pos; q: Pos } => !!x.p && !!x.q)
    .map(({ e, p, q }) => {
      const mx = (p.x + q.x) / 2
      const my = (p.y + q.y) / 2 - 18
      const hot = selId.value === e.from || selId.value === e.to
      return { ...e, d: `M${p.x} ${p.y} Q${mx.toFixed(1)} ${my.toFixed(1)} ${q.x} ${q.y}`, hot, lx: mx, ly: my }
    })
})

function pct(v: number, total: number): string {
  return ((v / total) * 100).toFixed(2) + '%'
}

/** 标签截断：只露结论短句 */
function shortLabel(content: string): string {
  return content.length > 18 ? content.slice(0, 18) + '…' : content
}

const globalCount = computed(() => mem.globalMemories.length)
const projectCount = computed(() => mem.projectMemories.length)
const projectHubName = computed(() => mem.currentName || t('mem.noProject'))
const isEmpty = computed(() => nodes.value.length === 0)
</script>

<template>
  <div class="mg-canvas" :class="{ focusing }">
    <div v-if="!isEmpty" class="mg-dots" />

    <!-- ════════ 有记忆：图谱 ════════ -->
    <template v-if="!isEmpty">
      <!-- 连线层 -->
      <svg class="mg-wires" :viewBox="`0 0 ${VB_W} ${VB_H}`" preserveAspectRatio="none">
        <path v-for="(e, i) in hubEdges" :key="'h' + i" :class="{ hot: e.hot }" :d="e.d" />
        <path v-for="e in linkEdges" :key="'l' + e.from + e.to" class="flow" :class="{ hot: e.hot }" :d="e.d" />
      </svg>

      <!-- 关系边浮标签（mono 小 pill） -->
      <span
        v-for="e in linkEdges"
        :key="'t' + e.from + e.to"
        class="mg-elab"
        :class="{ dim: focusing && !e.hot }"
        :style="{ left: pct(e.lx, VB_W), top: pct(e.ly, VB_H) }"
        >{{ e.rel }}</span
      >

      <!-- 双枢纽胶囊 -->
      <button
        class="mg-hub"
        :class="{ sel: selHubScope === 'global' }"
        :style="{ left: pct(HUBS.global.x, VB_W), top: pct(HUBS.global.y, VB_H) }"
        @click="mem.selectHub('global')"
      >
        <i class="fas fa-globe" />{{ t('mem.hubGlobal') }}<span class="cnt">{{ globalCount }}</span>
      </button>
      <button
        class="mg-hub"
        :class="{ sel: selHubScope != null && selHubScope !== 'global' }"
        :style="{ left: pct(HUBS.project.x, VB_W), top: pct(HUBS.project.y, VB_H) }"
        @click="mem.currentPath && mem.selectHub(mem.currentPath)"
      >
        <i class="fas fa-folder-open" />{{ projectHubName }}<span class="cnt">{{ projectCount }}</span>
        <span v-if="mem.foreignMemories.length" class="cnt2">+{{ mem.foreignMemories.length }}</span>
      </button>

      <!-- 记忆节点 -->
      <button
        v-for="n in nodes"
        :key="n.m.id"
        class="mg-node"
        :class="[hubOf(n.m) === 'global' ? 'p' : 'j', { dis: !n.m.enabled, sel: selId === n.m.id, in: isNeighbor(n.m.id) }]"
        :style="{ left: pct(n.x, VB_W), top: pct(n.y, VB_H) }"
        :title="n.m.content"
        @click="mem.selectMemory(n.m.id)"
      >
        <span class="dot" /><span class="lb">{{ shortLabel(n.m.content) }}</span>
      </button>
    </template>

    <!-- ════════ 空态：幽灵底纹 + 居中引导 + 机制脚注 ════════ -->
    <template v-else>
      <!-- 幽灵底纹：双枢纽轮廓 + 归属边 + 空节点圈，纯装饰不可点，暗示「图谱在此生长」 -->
      <div class="mg-ghost">
        <svg viewBox="0 0 1000 620" preserveAspectRatio="none">
          <path d="M270 310 Q 400 200 500 160" />
          <path d="M270 310 Q 400 420 500 470" />
          <path d="M730 310 Q 600 200 500 160" />
          <path d="M730 310 Q 600 420 500 470" />
        </svg>
        <span class="hb g" :style="{ left: '27%', top: '50%' }"><i class="fas fa-globe" />{{ t('mem.hubGlobal') }}</span>
        <span class="hb j" :style="{ left: '73%', top: '50%' }"><i class="fas fa-folder-open" />{{ projectHubName }}</span>
        <span class="ng" :style="{ left: '50%', top: '26%' }" />
        <span class="ng" :style="{ left: '50%', top: '76%' }" />
      </div>

      <!-- 引导层：回答「是什么 / 怎么产生 / 存哪何时生效」 -->
      <div class="mg-empty">
        <svg class="empty-art" viewBox="0 0 216 128" aria-hidden="true">
          <defs>
            <radialGradient id="mg-hexglow" cx="50%" cy="45%" r="50%"><stop offset="0%" stop-color="rgba(74,222,128,0.3)"/><stop offset="100%" stop-color="rgba(74,222,128,0)"/></radialGradient>
            <radialGradient id="mg-hexwash" cx="50%" cy="55%" r="55%"><stop offset="0%" stop-color="rgba(143,179,217,0.1)"/><stop offset="100%" stop-color="rgba(143,179,217,0)"/></radialGradient>
          </defs>
          <ellipse cx="108" cy="70" rx="90" ry="40" fill="url(#mg-hexwash)"/>
          <path d="M108 32 L130 44 L130 68 L108 80 L86 68 L86 44 Z" fill="rgba(255,255,255,0.02)" stroke="#3a4250" stroke-width="1.6" stroke-linejoin="round"/>
          <path d="M84 68 L106 80 L106 104 L84 116 L62 104 L62 80 Z" fill="rgba(255,255,255,0.02)" stroke="#2b3039" stroke-width="1.6" stroke-linejoin="round"/>
          <path d="M132 68 L154 80 L154 104 L132 116 L110 104 L110 80 Z" fill="rgba(74,222,128,0.1)" stroke="#4ade80" stroke-width="1.6" stroke-linejoin="round"/>
          <circle cx="132" cy="92" r="3" fill="#4ade80"/>
        </svg>
        <h3>{{ t('mem.emptyTitle') }}</h3>
        <p class="sub">{{ t('mem.emptySub') }}</p>
        <div class="acts">
          <button class="btn primary" @click="mem.openCreate(mem.currentPath || 'global')">
            <i class="fas fa-plus" />{{ t('mem.emptyAddFirst') }}
          </button>
        </div>
      </div>

      <!-- 脚注：空态独有的教育时刻，一行读完存储与生效机制 -->
      <div class="mg-foot">
        <i class="fas fa-database" /><span>{{ t('mem.footStore') }}</span>
        <span class="mono">~/.qualia/code/memories.json</span>
        <span class="sep" />
        <i class="fas fa-clock" /><span>{{ t('mem.footInject') }}</span>
        <span class="sep" />
        <i class="fas fa-eye-slash" /><span>{{ t('mem.footNoRecord') }}</span>
      </div>
    </template>
  </div>
</template>

<style scoped>
.mg-canvas {
  flex: 1;
  position: relative;
  overflow: hidden;
  background: var(--mat-stage, var(--bg-app));
  min-width: 0;
}
.mg-dots {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(var(--mat-dot) 1px, transparent 1.4px);
  background-size: 22px 22px;
}

/* 聚焦态：非邻域淡出，当前节点的关系圈就是画面全部 */
.mg-canvas.focusing .mg-node:not(.in):not(.sel),
.mg-canvas.focusing .mg-hub:not(.sel),
.mg-canvas.focusing .mg-elab.dim {
  opacity: 0.26;
}
.mg-canvas.focusing :deep(.mg-wires path:not(.hot):not(.flow)) {
  opacity: 0.18;
}
.mg-node,
.mg-hub,
.mg-elab {
  transition: opacity 0.2s ease;
}

.mg-wires {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
.mg-wires path {
  fill: none;
  stroke: var(--mat-wire);
  stroke-width: 1.2;
}
.mg-wires path.hot {
  stroke: color-mix(in srgb, var(--mat-accent) 55%, transparent);
  stroke-width: 1.4;
}
.mg-wires path.flow {
  stroke: var(--mat-accent);
  stroke-width: 1.3;
  stroke-dasharray: 4 7;
  stroke-linecap: round;
  opacity: 0.85;
  animation: mg-dash 1.15s linear infinite;
}
.mg-wires path.flow.hot {
  stroke-width: 1.5;
}
@keyframes mg-dash {
  to {
    stroke-dashoffset: -22;
  }
}

/* 枢纽胶囊 */
.mg-hub {
  position: absolute;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 7px 13px;
  border-radius: 999px;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  font-size: 11.5px;
  font-weight: 650;
  color: var(--text-primary);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.18);
  cursor: pointer;
  z-index: 2;
}
.mg-hub i {
  font-size: 10.5px;
  color: var(--mat-accent);
}
.mg-hub .cnt,
.mg-hub .cnt2 {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  color: var(--text-muted);
}
.mg-hub .cnt2 {
  margin-left: -3px;
}
.mg-hub.sel {
  border-color: color-mix(in srgb, var(--mat-accent) 45%, var(--border-color));
  box-shadow: 0 0 0 4px var(--mat-accent-wash), 0 2px 10px rgba(0, 0, 0, 0.18);
}

/* 记忆节点 */
.mg-node {
  position: absolute;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 7px;
  cursor: pointer;
  z-index: 2;
  background: none;
  border: none;
  padding: 0;
}
.mg-node .dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--text-muted);
  flex: none;
  transition: 0.18s;
}
.mg-node.p .dot {
  background: var(--mat-accent);
}
.mg-node.j .dot {
  background: var(--accent);
}
.mg-node.dis .dot {
  background: transparent;
  border: 1px dashed var(--text-muted);
}
.mg-node .lb {
  font-size: 10.5px;
  font-weight: 550;
  color: var(--text-secondary);
  white-space: nowrap;
  padding: 1.5px 7px;
  border-radius: 5px;
  background: color-mix(in srgb, var(--mat-stage, var(--bg-app)) 82%, transparent);
  transition: color 0.15s;
}
.mg-node.dis .lb {
  color: var(--text-muted);
}
.mg-node:hover .lb {
  color: var(--text-primary);
}
.mg-node.sel .dot {
  width: 13px;
  height: 13px;
  box-shadow: 0 0 0 3px var(--mat-accent-wash), 0 0 16px color-mix(in srgb, var(--mat-accent) 55%, transparent);
}
.mg-node.sel .lb {
  color: var(--text-primary);
  font-weight: 650;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  padding: 2.5px 8px;
}

/* 关系边浮标签 */
.mg-elab {
  position: absolute;
  transform: translate(-50%, -50%);
  z-index: 2;
  pointer-events: none;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 9.5px;
  color: var(--mat-accent);
  background: var(--mat-accent-wash);
  border: 1px solid color-mix(in srgb, var(--mat-accent) 25%, transparent);
  padding: 1.5px 7px;
  border-radius: 999px;
  white-space: nowrap;
}

/* ─── 空态：幽灵底纹（纯装饰，不可点）─── */
.mg-ghost {
  position: absolute;
  inset: 0;
  opacity: 0.5;
  pointer-events: none;
}
.mg-ghost svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
.mg-ghost path {
  fill: none;
  stroke: var(--mat-wire);
  stroke-width: 1.2;
  stroke-dasharray: 3 6;
}
.mg-ghost .hb {
  position: absolute;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 7px 13px;
  border-radius: 999px;
  border: 1px dashed var(--border-color);
  color: var(--text-muted);
  font-size: 11.5px;
  font-weight: 600;
}
.mg-ghost .hb i {
  font-size: 10.5px;
}
.mg-ghost .ng {
  position: absolute;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: 1px dashed var(--border-color);
  transform: translate(-50%, -50%);
}

/* ─── 空态：居中引导层 ─── */
.mg-empty {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-bottom: 0;
}
.mg-empty .mark {
  width: 66px;
  height: 66px;
  border-radius: 20px;
  background: var(--mat-accent-wash);
  border: 1px solid color-mix(in srgb, var(--mat-accent) 22%, transparent);
  color: var(--mat-accent);
  display: grid;
  place-items: center;
  font-size: 25px;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.25);
}
.mg-empty h3 {
  margin-top: 16px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--text-primary);
}
.mg-empty .sub {
  margin: 9px 0 0;
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--text-secondary);
  max-width: 440px;
  text-align: center;
}
.mg-empty .acts {
  margin-top: 26px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.mg-empty .btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12.5px;
  font-weight: 600;
  border-radius: var(--radius-lg, 12px);
  padding: 10px 18px;
  transition: 0.18s;
  border: 1px solid var(--border-line-2, var(--border-color));
  background: var(--bg-surface);
  color: var(--text-primary);
  cursor: pointer;
}
.mg-empty .btn:hover {
  background: var(--bg-hover);
}
.mg-empty .btn.primary {
  background: var(--text-primary);
  border: none;
  color: var(--bg-app);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.25);
}
.mg-empty .btn.primary:hover {
  filter: brightness(1.06);
  transform: translateY(-1px);
}
.mg-empty .btn.copy {
  background: transparent;
  border-style: dashed;
  color: var(--text-secondary);
  font-weight: 550;
}
.mg-empty .btn.copy:hover {
  color: var(--text-primary);
  border-color: var(--border-line-2, var(--border-color));
}
.mg-empty .btn.copy i {
  font-size: 11px;
}
.mg-empty .phrase {
  margin-top: 30px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 9px;
}
.mg-empty .phrase .lbl {
  font-size: 10.5px;
  font-weight: 650;
  letter-spacing: 0.08em;
  color: var(--text-muted);
}
.mg-empty .phrase .say {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 14px;
  border-radius: var(--radius-full, 100px);
  border: 1px solid var(--border-color);
  background: var(--bg-input);
  font-size: 12px;
  color: var(--text-secondary);
  max-width: 520px;
}
.mg-empty .phrase .say .q {
  color: var(--mat-accent);
  font-size: 11px;
  flex: none;
}

/* ─── 空态：机制脚注（画布底部一行）─── */
.mg-foot {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 2;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 10.5px;
  color: var(--text-muted);
  border-top: 1px solid var(--border-color);
  background: color-mix(in srgb, var(--mat-stage, var(--bg-app)) 88%, transparent);
}
.mg-foot i {
  font-size: 9.5px;
  color: var(--mat-accent);
}
.mg-foot .mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  color: var(--text-secondary);
}
.mg-foot .sep {
  width: 1px;
  height: 11px;
  background: var(--border-line-2, var(--border-color));
}
</style>
