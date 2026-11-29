<script setup lang="ts">
/**
 * 添加/编辑记忆浮层（页头「添加记忆」、枢纽「组内新建」与详情「编辑」共用入口）：
 * 表单即数据结构——类型二选分段 / 主节点下拉（全局 + 本机已知工作区，右附 mono 全路径）/
 * 内容 + 500 字符计数，与 memories.json 字段一一对应。实色背景，不做毛玻璃。
 */
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMemoryStore } from '@/stores/memory'
import { useWorkspaceStore } from '@/stores/workspace'
import { pathBaseName } from '@/utils/format'
import type { ApiError } from '@/api/http'
import type { MemoryType } from '@/types'

const mem = useMemoryStore()
const ws = useWorkspaceStore()
const { t } = useI18n()

const MAX_CONTENT = 500

const editing = computed(() => mem.dialog?.mode === 'edit' ? mem.byId[mem.dialog.id] ?? null : null)

const type = ref<MemoryType>('preference')
const scope = ref('global')
const content = ref('')
const saving = ref(false)
const error = ref('')
const menuOpen = ref(false)

/** 主节点候选：全局 + 最近工作区（存在）∪ 记忆已用过的项目作用域，按路径去重 */
const scopeOptions = computed(() => {
  const paths = new Map<string, string>()
  for (const r of ws.recent) {
    if (r.exists !== false) paths.set(r.path.toLowerCase(), r.path)
  }
  for (const p of mem.projectScopes) {
    paths.set(p.toLowerCase(), p)
  }
  return [...paths.values()].sort()
})

function scopeName(p: string): string {
  return p.toLowerCase() === mem.currentPath.toLowerCase() ? mem.currentName || pathBaseName(p) : pathBaseName(p)
}

watch(
  () => mem.dialog,
  (dlg) => {
    error.value = ''
    menuOpen.value = false
    if (!dlg) return
    if (dlg.mode === 'edit') {
      const m = mem.byId[dlg.id]
      type.value = m?.type ?? 'preference'
      scope.value = m?.scope ?? 'global'
      content.value = m?.content ?? ''
    } else {
      type.value = 'preference'
      scope.value = dlg.scope ?? (ws.current ? mem.currentPath : 'global')
      content.value = ''
    }
  },
  { immediate: true },
)

async function onSave() {
  error.value = ''
  if (!content.value.trim()) {
    error.value = t('mem.contentRequired')
    return
  }
  saving.value = true
  try {
    if (mem.dialog?.mode === 'edit') {
      await mem.edit(mem.dialog.id, { content: content.value.trim(), type: type.value, scope: scope.value })
    } else {
      await mem.create(content.value.trim(), type.value, scope.value)
    }
    mem.closeDialog()
  } catch (e) {
    // 后端 400 校验文案直接透传（内容超长 / 类型非法）
    error.value = (e as ApiError).message || String(e)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div v-if="mem.dialog" class="pop-overlay" @click.self="mem.closeDialog()">
    <div class="pop">
      <header class="pop-head">
        <span class="pop-tile"><i class="fas fa-brain" /></span>
        <b>{{ editing ? t('mem.dialogEditTitle') : t('mem.dialogAddTitle') }}</b>
        <button class="pop-x" :title="t('common.close')" @click="mem.closeDialog()"><i class="fas fa-xmark" /></button>
      </header>

      <div class="pop-body">
        <!-- 类型：封闭二选 -->
        <div class="fld">
          <label>{{ t('mem.fldType') }}</label>
          <div class="seg">
            <button :class="{ on: type === 'preference' }" @click="type = 'preference'">
              <i class="fas fa-sliders" />{{ t('mem.typePreference') }}
            </button>
            <button :class="{ on: type === 'project' }" @click="type = 'project'">
              <i class="fas fa-compass" />{{ t('mem.typeProject') }}
            </button>
          </div>
        </div>

        <!-- 主节点：scope 是可枚举集合（全局 + 已知工作区），下拉而非分段 -->
        <div class="fld">
          <label>{{ t('mem.fldScope') }}</label>
          <button type="button" class="sel-ctl" @click="menuOpen = !menuOpen">
            <i :class="scope === 'global' ? 'fas fa-globe' : 'fas fa-folder'" class="lead" />
            {{ scope === 'global' ? t('mem.hubGlobal') : scopeName(scope) }}
            <i class="fas fa-chevron-up caret" />
          </button>
          <div v-if="menuOpen" class="sel-menu">
            <a :class="{ on: scope === 'global' }" @click="((scope = 'global'), (menuOpen = false))">
              <i class="fas fa-globe mi" /><span class="wp">{{ t('mem.hubGlobal') }}</span>
              <i v-if="scope === 'global'" class="fas fa-check chk" />
            </a>
            <div class="div" />
            <a
              v-for="p in scopeOptions"
              :key="p"
              :class="{ on: scope.toLowerCase() === p.toLowerCase() }"
              @click="((scope = p), (menuOpen = false))"
            >
              <i class="fas fa-folder mi" /><span class="wp">{{ scopeName(p) }}</span>
              <span class="pth">{{ p }}</span>
              <i v-if="scope.toLowerCase() === p.toLowerCase()" class="fas fa-check chk" />
            </a>
          </div>
        </div>

        <!-- 内容：一条记忆只说一件事 -->
        <div class="fld">
          <label>{{ t('mem.fldContent') }}</label>
          <textarea v-model="content" :maxlength="MAX_CONTENT" :placeholder="t('mem.contentPh')" />
          <div class="counter">
            <span>{{ t('mem.contentHint') }}</span>
            <span>{{ content.length }} / {{ MAX_CONTENT }}</span>
          </div>
        </div>

        <div class="pop-hint">
          <i class="fas fa-wand-magic-sparkles" />
          <span>{{ t('mem.dialogHint') }}</span>
        </div>

        <p v-if="error" class="pop-error">{{ error }}</p>
      </div>

      <footer class="pop-foot">
        <button class="pop-btn ghost" @click="mem.closeDialog()">{{ t('common.cancel') }}</button>
        <button class="pop-btn primary" :disabled="saving" @click="onSave">
          <i class="fas fa-check" />{{ t('common.save') }}
        </button>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.pop-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: var(--bg-mask, rgba(0, 0, 0, 0.55));
  display: flex;
  align-items: center;
  justify-content: center;
  animation: popFade 0.16s ease;
}
@keyframes popFade {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
.pop {
  width: 460px;
  max-width: calc(100vw - 48px);
  background: var(--bg-pop, var(--bg-surface));
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg, 12px);
  box-shadow: var(--shadow-pop, 0 8px 24px rgba(0, 0, 0, 0.3));
  overflow: hidden;
}
.pop-head {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 15px 18px 12px;
  font-size: 14px;
}
.pop-tile {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  background: var(--mat-accent-wash);
  color: var(--mat-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11.5px;
}
.pop-head b {
  font-weight: 650;
}
.pop-x {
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
.pop-x:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}
.pop-body {
  padding: 2px 18px 16px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}
.fld label {
  display: block;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 6px;
}
.seg {
  display: inline-flex;
  gap: 2px;
  padding: 3px;
  border-radius: 10px;
  background: var(--mat-wash, var(--bg-input));
}
.seg button {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: 0.15s;
}
.seg button:hover {
  color: var(--text-primary);
}
.seg button.on {
  background: var(--bg-surface);
  color: var(--text-primary);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}
.pop-body textarea {
  width: 100%;
  height: 96px;
  resize: none;
  border: 1px solid var(--border-line-2, var(--border-color));
  border-radius: var(--radius-sm, 8px);
  background: var(--bg-input);
  color: var(--text-primary);
  font-size: 12.5px;
  line-height: 1.75;
  font-family: inherit;
  padding: 10px 12px;
  outline: none;
  transition: border-color 0.16s;
}
.pop-body textarea:focus {
  border-color: var(--border-active, var(--border-line-2));
  box-shadow: var(--ring-focus);
}
.counter {
  display: flex;
  justify-content: space-between;
  margin-top: 5px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
  color: var(--text-muted);
}
/* 主节点下拉选择器 */
.sel-ctl {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  height: 34px;
  padding: 0 11px;
  border: 1px solid var(--border-line-2, var(--border-color));
  border-radius: var(--radius-sm, 8px);
  background: var(--bg-input);
  font-size: 12.5px;
  color: var(--text-primary);
  cursor: pointer;
}
.sel-ctl .lead {
  color: var(--mat-accent);
  font-size: 11px;
  flex: none;
}
.sel-ctl .caret {
  margin-left: auto;
  font-size: 9.5px;
  color: var(--text-muted);
  flex: none;
}
.sel-menu {
  margin-top: 6px;
  background: var(--bg-pop, var(--bg-surface));
  border: 1px solid var(--border-color);
  border-radius: 10px;
  box-shadow: var(--shadow-pop, 0 8px 24px rgba(0, 0, 0, 0.3));
  padding: 4px;
  max-height: 220px;
  overflow-y: auto;
}
.sel-menu a {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 9px;
  border-radius: 7px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: background 0.14s;
}
.sel-menu a:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}
.sel-menu a.on {
  background: var(--bg-active);
  color: var(--text-primary);
  font-weight: 600;
}
.sel-menu a .mi {
  font-size: 10.5px;
  width: 13px;
  text-align: center;
  color: var(--mat-accent);
  flex: none;
}
.sel-menu a .wp {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.sel-menu a .pth {
  flex: none;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 9.5px;
  color: var(--text-muted);
  max-width: 150px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.sel-menu a .chk {
  margin-left: auto;
  font-size: 9.5px;
  color: var(--success);
  flex: none;
}
.sel-menu .div {
  height: 1px;
  background: var(--border-color);
  margin: 4px 6px;
}
.pop-hint {
  display: flex;
  gap: 8px;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--text-muted);
  background: var(--bg-input);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm, 8px);
  padding: 9px 11px;
}
.pop-hint i {
  font-size: 10.5px;
  margin-top: 3px;
  flex: none;
}
.pop-error {
  margin: 0;
  font-size: 11.5px;
  color: var(--error);
}
.pop-foot {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 12px 18px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-hover);
}
.pop-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  font-size: 12.5px;
  font-weight: 600;
  border-radius: var(--radius-lg, 12px);
  padding: 9px 15px;
  transition: 0.18s;
  border: 1px solid var(--border-line-2, var(--border-color));
  background: var(--bg-surface);
  color: var(--text-primary);
  cursor: pointer;
}
.pop-btn:hover {
  background: var(--bg-hover);
}
.pop-btn.ghost {
  background: transparent;
  color: var(--text-secondary);
  border-color: transparent;
}
.pop-btn.ghost:hover {
  color: var(--text-primary);
}
.pop-btn.primary {
  background: var(--accent-gradient);
  border: none;
  color: var(--accent-ink);
  margin-left: auto;
  box-shadow: var(--shadow-input);
}
.pop-btn.primary:hover {
  filter: brightness(1.06);
}
.pop-btn.primary:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
