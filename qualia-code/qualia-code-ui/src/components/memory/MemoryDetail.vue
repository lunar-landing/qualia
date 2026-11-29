<script setup lang="ts">
/**
 * 右侧 320px 详情面板（记忆 / 枢纽两态，由 store.selection 决定）：
 * 记忆态 = 全文 + 元信息 + 关联跳转 + 注入状态 + 停用/编辑/删除；
 * 枢纽态 = 分组计数 pill + 按更新时间排序概览列表 + 整组停用/组内新建。
 * 未选中时整块不渲染，画布占满（对齐原型 FRAME 01/02）。
 */
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMemoryStore } from '@/stores/memory'
import type { Memory } from '@/types'

const mem = useMemoryStore()
const { t } = useI18n()

const sel = computed(() => mem.selectedMemory)
const hubScope = computed(() => (mem.selection?.kind === 'hub' ? mem.selection.scope : null))
const hubMems = computed(() =>
  hubScope.value == null
    ? []
    : mem.list
        .filter((m) => m.scope === hubScope.value)
        .sort((a, b) => b.modifiedAt - a.modifiedAt),
)
const hubIsGlobal = computed(() => hubScope.value === 'global')
const hubOffCount = computed(() => hubMems.value.filter((m) => !m.enabled).length)

/** 关联行：目标已删（悬空边）过滤 */
const relRows = computed(() =>
  (sel.value?.links ?? [])
    .map((l) => ({ rel: l.rel, target: mem.byId[l.to] }))
    .filter((r): r is { rel: string; target: Memory } => !!r.target),
)

function scopeLabel(m: Memory): string {
  if (m.scope === 'global') return t('mem.hubGlobal')
  if (m.scope.toLowerCase() === mem.currentPath.toLowerCase()) return mem.currentName || t('mem.hubProject')
  return m.scope.replace(/^.*[\\/]/, '')
}

function fmtDate(ts: number): string {
  const d = new Date(ts)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function fmtRel(ts: number): string {
  const days = Math.floor((Date.now() - ts) / 86400000)
  if (days < 1) return t('mem.today')
  if (days < 7) return t('mem.daysAgo', { n: days })
  return fmtDate(ts).slice(0, 10)
}

function shortTs(ts: number): string {
  const days = Math.floor((Date.now() - ts) / 86400000)
  return days < 1 ? t('mem.today') : days < 7 ? t('mem.daysAgo', { n: days }) : fmtDate(ts).slice(5, 10)
}

async function onRemove(m: Memory) {
  if (window.confirm(t('mem.confirmDelete', { content: m.content.slice(0, 30) }))) {
    await mem.remove(m.id)
  }
}
</script>

<template>
  <aside v-if="mem.selection" class="md-panel">
    <!-- ════════ 记忆实体详情 ════════ -->
    <template v-if="sel">
      <header class="md-head">
        <i class="fas fa-brain head-ico" />{{ t('mem.detailEntity') }}
        <button class="md-x" :title="t('common.close')" @click="mem.clearSelection()"><i class="fas fa-xmark" /></button>
      </header>

      <div class="md-body">
        <div class="md-badges">
          <span class="pill p"><i :class="sel.type === 'preference' ? 'fas fa-sliders' : 'fas fa-compass'" />{{
            sel.type === 'preference' ? t('mem.typePreference') : t('mem.typeProject')
          }}</span>
          <span class="pill"><i :class="sel.scope === 'global' ? 'fas fa-globe' : 'fas fa-folder'" />{{ scopeLabel(sel) }}</span>
        </div>

        <p class="md-text">{{ sel.content }}</p>

        <div class="md-kv">
          <span class="k">{{ t('mem.fieldSource') }}</span><span class="v">{{ sel.source }}</span>
          <span class="k">{{ t('mem.fieldCreated') }}</span><span class="v mono">{{ fmtDate(sel.createdAt) }}</span>
          <span class="k">{{ t('mem.fieldUpdated') }}</span><span class="v mono">{{ fmtRel(sel.modifiedAt) }}</span>
          <span class="k">ID</span><span class="v mono">{{ sel.id }}</span>
        </div>

        <template v-if="relRows.length">
          <div class="md-sec">{{ t('mem.related', { n: relRows.length }) }}</div>
          <button v-for="r in relRows" :key="r.target.id" class="md-rel" @click="mem.selectMemory(r.target.id)">
            <span class="d" :class="r.target.scope === 'global' ? 'p' : 'j'" />
            <span class="rt">{{ r.target.content }}</span>
            <span class="rl">{{ r.rel }}</span>
          </button>
        </template>

        <div class="md-sec">{{ t('mem.injectSec') }}</div>
        <div class="md-note">
          <template v-if="sel.enabled">
            {{ t('mem.injectOn', { scope: sel.scope === 'global' ? t('mem.hubGlobal') : t('mem.hubProject') }) }}
          </template>
          <template v-else>{{ t('mem.injectOff') }}</template>
        </div>
      </div>

      <footer class="md-foot">
        <button class="md-btn" @click="mem.toggleEnabled(sel)">
          {{ sel.enabled ? t('mem.actionDisable') : t('mem.actionEnable') }}
        </button>
        <button class="md-btn primary" @click="mem.openEdit(sel.id)"><i class="fas fa-pen" />{{ t('mem.actionEdit') }}</button>
        <button class="md-btn danger" :title="t('mem.actionDelete')" @click="onRemove(sel)"><i class="fas fa-trash-can" /></button>
      </footer>
    </template>

    <!-- ════════ 枢纽分组概览 ════════ -->
    <template v-else-if="hubScope != null">
      <header class="md-head">
        <i :class="hubIsGlobal ? 'fas fa-globe' : 'fas fa-folder-open'" class="head-ico" />
        {{ t('mem.detailHub') }} · {{ hubIsGlobal ? t('mem.hubGlobal') : mem.currentName || t('mem.hubProject') }}
        <button class="md-x" :title="t('common.close')" @click="mem.clearSelection()"><i class="fas fa-xmark" /></button>
      </header>

      <div class="md-body">
        <div class="md-badges">
          <span class="pill">{{ t('mem.statMemories', { n: hubMems.length }) }}</span>
          <span class="pill" v-if="hubOffCount">{{ t('mem.statOff', { n: hubOffCount }) }}</span>
          <span class="pill" v-else-if="hubMems.length">{{ t('mem.statAllOn') }}</span>
        </div>

        <div class="md-sec">{{ t('mem.hubList') }}</div>
        <div v-if="!hubMems.length" class="md-note">{{ t('mem.hubEmpty') }}</div>
        <button v-for="m in hubMems" :key="m.id" class="md-ov" :class="{ off: !m.enabled }" @click="mem.selectMemory(m.id)">
          <span class="d" :class="m.type === 'preference' ? 'p' : 'j'" />
          <span class="rt">{{ m.content }}</span>
          <span class="tm">{{ shortTs(m.modifiedAt) }}</span>
        </button>

        <div class="md-note">{{ t('mem.hubHint') }}</div>
      </div>

      <footer class="md-foot">
        <button v-if="hubMems.length" class="md-btn" @click="mem.setGroupEnabled(hubScope, hubOffCount > 0)">
          {{ hubOffCount > 0 ? t('mem.actionEnableGroup') : t('mem.actionDisableGroup') }}
        </button>
        <button class="md-btn primary" @click="mem.openCreate(hubScope)">
          <i class="fas fa-plus" />{{ t('mem.newInGroup') }}
        </button>
      </footer>
    </template>
  </aside>
</template>

<style scoped>
.md-panel {
  width: 320px;
  flex: none;
  border-left: 1px solid var(--border-color);
  background: var(--bg-sidebar);
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.md-head {
  height: 52px;
  flex: none;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 0 18px;
  border-bottom: 1px solid var(--border-color);
  font-size: 12.5px;
  font-weight: 650;
}
.md-head .head-ico {
  font-size: 12px;
  color: var(--mat-accent);
}
.md-x {
  margin-left: auto;
  width: 28px;
  height: 28px;
  border-radius: var(--radius-sm, 8px);
  border: none;
  background: transparent;
  color: var(--text-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
}
.md-x:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}
.md-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}
.md-badges {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 10.5px;
  font-weight: 600;
  padding: 2.5px 9px;
  border-radius: var(--radius-full, 100px);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  background: var(--bg-input);
}
.pill.p {
  color: var(--mat-accent);
  border-color: color-mix(in srgb, var(--mat-accent) 30%, transparent);
  background: var(--mat-accent-wash);
}
.md-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.85;
  color: var(--text-primary);
  word-break: break-word;
}
.md-kv {
  display: grid;
  grid-template-columns: 56px 1fr;
  gap: 5px 10px;
  font-size: 11.5px;
  padding: 11px 12px;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  background: var(--bg-input);
}
.md-kv .k {
  color: var(--text-muted);
}
.md-kv .v {
  color: var(--text-secondary);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.md-kv .v.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
}
.md-sec {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 10.5px;
  font-weight: 650;
  letter-spacing: 0.06em;
  color: var(--text-muted);
  margin-top: 2px;
}
.md-sec::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--border-color);
}
.md-rel,
.md-ov {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--border-color);
  border-radius: 9px;
  background: var(--bg-input);
  font-size: 11.5px;
  color: var(--text-secondary);
  cursor: pointer;
  text-align: left;
  width: 100%;
}
.md-rel:hover,
.md-ov:hover {
  border-color: var(--border-line-2, var(--border-color));
  color: var(--text-primary);
}
.md-rel .d,
.md-ov .d {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex: none;
}
.md-rel .rt,
.md-ov .rt {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.md-rel .rl {
  flex: none;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 9.5px;
  color: var(--text-muted);
  border: 1px solid var(--border-color);
  border-radius: 999px;
  padding: 1.5px 7px;
}
.md-ov .tm {
  flex: none;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  color: var(--text-muted);
}
.md-ov.off {
  opacity: 0.55;
}
.md-rel .d.p,
.md-ov .d.p {
  background: var(--mat-accent);
}
.md-rel .d.j,
.md-ov .d.j {
  background: var(--accent);
}
.md-note {
  font-size: 11px;
  line-height: 1.7;
  color: var(--text-muted);
  background: var(--bg-input);
  border: 1px solid var(--border-color);
  border-radius: 9px;
  padding: 9px 11px;
}
.md-foot {
  flex: none;
  display: flex;
  gap: 8px;
  padding: 12px 18px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-hover);
}
.md-btn {
  flex: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  font-size: 12px;
  font-weight: 600;
  border-radius: var(--radius-sm, 8px);
  padding: 6.5px 12px;
  transition: 0.18s;
  border: 1px solid var(--border-line-2, var(--border-color));
  background: var(--bg-surface);
  color: var(--text-primary);
  cursor: pointer;
}
.md-btn:hover {
  background: var(--bg-hover);
}
.md-btn.primary {
  background: var(--accent-gradient);
  border: none;
  color: var(--accent-ink);
}
.md-btn.primary:hover {
  filter: brightness(1.06);
}
.md-btn.danger {
  flex: none;
  width: 34px;
  padding: 6.5px 0;
  color: var(--error);
  border-color: color-mix(in srgb, var(--error) 30%, transparent);
}
.md-btn.danger:hover {
  background: color-mix(in srgb, var(--error) 8%, transparent);
}
</style>
