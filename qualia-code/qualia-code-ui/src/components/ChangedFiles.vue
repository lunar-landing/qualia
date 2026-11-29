<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/stores/workspace'
import { useSessionStore } from '@/stores/session'
import { usePreviewStore } from '@/stores/preview'
import { readFileContent } from '@/api/config'
import { useTheme } from '@/composables/theme'
import { buildMarkdownPage, isMarkdownFile } from '@/utils/markdownPage'
import { baseName, changeKeyOf } from '@/utils/steps'
import { fileTypeMeta, type FileTypeMeta } from '@/utils/fileMeta'
import type { AgentStep } from '@/types'

/**
 * 消息尾部变更清单（定宽白卡网格）：
 * 从本条消息 steps 派生 edit/write/delete 变更，按文件聚合去重，
 * 每文件一张 230×62 卡（auto-fill 固定轨，列数随容器宽浮动）：
 * 首行类型色块 + 文件名 + op，次行目录面包屑（>3 段折叠中段）+ 预览文字链。
 * 日间卡片底色 --bg-surface 与聊天区同为纯白，边界靠 1px 描边撑；夜间改实心底不透聊天流。
 * 「预览」按类型路由：html 走工作区面板浏览器 Tab 渲染效果（srcdoc），
 * md 转阅读页同走浏览器 Tab；其余文件走 ws.openFilePreview 工作区分屏预览；删除卡无预览、走虚线描边。
 */
const props = defineProps<{ steps: AgentStep[] }>()
const { t } = useI18n()
const ws = useWorkspaceStore()
const previewStore = usePreviewStore()
const { isLight } = useTheme()

const OP_LABEL = computed<Record<string, string>>(() => ({
  write: t('changes.write'),
  edit: t('changes.edit'),
  delete: t('changes.delete'),
}))

interface ChangedFile {
  path: string
  op: 'write' | 'edit' | 'delete'
  /** 类型色块（label + .icon-* 取色类），派生时一次算好避免渲染期间重复求值 */
  tile: FileTypeMeta
}

/** 文件终态 op（对齐审查面板 fileState）：末步 delete > 含 edit > write */
function opOf(steps: AgentStep[]): ChangedFile['op'] {
  if (steps[steps.length - 1]?.toolName === 'delete') return 'delete'
  return steps.some((s) => s.toolName === 'edit') ? 'edit' : 'write'
}

/** 按路径聚合本条消息的变更步骤（同文件多次操作合并为一条） */
const files = computed<ChangedFile[]>(() => {
  const byPath = new Map<string, AgentStep[]>()
  for (const s of props.steps) {
    const key = changeKeyOf(s)
    if (!key) continue
    const list = byPath.get(key)
    if (list) list.push(s)
    else byPath.set(key, [s])
  }
  return [...byPath].map(([path, steps]) => ({ path, op: opOf(steps), tile: fileTypeMeta(path) }))
})

/**
 * 目录面包屑（卡内次行）：去掉文件末段，' › ' 连接；
 * >3 段折叠中段为 …，根级文件显「工作区根」（折叠规则对齐 BrowserPane 地址栏）
 */
function dirCrumb(path: string): string {
  const segs = path.split('/').filter(Boolean).slice(0, -1)
  if (!segs.length) return t('changes.wsRoot')
  if (segs.length > 3) return [segs[0], '…', segs[segs.length - 1]].join(' › ')
  return segs.join(' › ')
}

/** 预览路由：html/md → 读内容走浏览器 Tab（md 转阅读页）；读取失败回落预览层；其余文件直接预览层 */
async function open(f: ChangedFile) {
  const htmlLike = /\.html?$/i.test(f.path)
  const mdLike = isMarkdownFile(f.path)
  if (!htmlLike && !mdLike) {
    ws.openFilePreview(f.path)
    return
  }
  try {
    const res = await readFileContent(f.path, useSessionStore().currentSessionId)
    if (res.type === 'text') {
      const content = String(res.content ?? '')
      // 第三参传文件语义路径：浏览器 Tab 地址栏显示面包屑并解锁 reveal 等文件动作
      previewStore.openHtml(
        mdLike ? buildMarkdownPage(content, isLight.value) : content,
        baseName(f.path),
        f.path,
      )
      return
    }
  } catch {
    // 读取失败回落文件预览层（其内有加载错误态 UI）
  }
  ws.openFilePreview(f.path)
}
</script>

<template>
  <div v-if="files.length" class="cfd">
    <div v-for="f in files" :key="f.path" class="cfd-card" :class="f.op" :title="f.path">
      <div class="cfd-r1">
        <span class="cfd-tt" :class="f.tile.cls">{{ f.tile.label }}</span>
        <span class="cfd-name">{{ baseName(f.path) }}</span>
        <span class="cfd-op">{{ OP_LABEL[f.op] }}</span>
      </div>
      <div class="cfd-r2">
        <span class="cfd-dir">{{ dirCrumb(f.path) }}</span>
        <button v-if="f.op !== 'delete'" class="cfd-pv" @click="open(f)">
          {{ t('changes.preview') }}
          <i class="fas fa-arrow-up-right-from-square"></i>
        </button>
      </div>
    </div>
  </div>
</template>

<style>
/* 消息尾部变更清单（cfd- 前缀全局；定宽卡网格，op 色仅用于文字） */
.cfd {
  margin-top: 2px;
  display: grid;
  /* 固定轨：卡宽恒为 230px，列数随消息列宽浮动（.act-col 挤压后约 560~709px → 2~3 列） */
  grid-template-columns: repeat(auto-fill, 230px);
  gap: 8px;
}
.cfd-card {
  height: 62px;
  min-width: 0;
  padding: 9px 11px;
  border-radius: 10px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  /* 夜间：--bg-surface 为半透明，卡叠在聊天流上会透光，改实心底（同 settings-flyout 约定） */
  background: #131820;
  border: 1px solid var(--border-color);
  transition:
    border-color 0.12s,
    box-shadow 0.12s,
    transform 0.12s;
}
.cfd-card:hover {
  border-color: var(--border-active);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.45);
  transform: translateY(-1px);
}
/* 日间：卡片底色 --bg-surface 与聊天区 --bg-app 同为纯白，1px 描边即唯一边界 */
body.light-theme .cfd-card {
  background: var(--bg-surface);
  box-shadow: 0 1px 2px rgba(31, 35, 40, 0.04);
}
body.light-theme .cfd-card:hover { box-shadow: 0 4px 12px rgba(31, 35, 40, 0.09); }
.cfd-r1,
.cfd-r2 { display: flex; align-items: center; gap: 7px; min-width: 0; }
/* 类型块：底色由 .icon-* 的 currentColor 派生，不逐类补底色 */
.cfd-tt {
  flex-shrink: 0;
  width: 16px;
  height: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  background: color-mix(in srgb, currentColor 14%, transparent);
  font-family: 'JetBrains Mono', monospace;
  font-size: 7.5px;
  font-weight: 700;
  letter-spacing: -0.3px;
}
.cfd-name {
  font-family: 'JetBrains Mono', monospace;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--text-primary);
  flex: 0 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cfd-op { flex-shrink: 0; font-size: 10.5px; }
.cfd-card.write .cfd-op { color: #34d399; }
.cfd-card.edit .cfd-op { color: #f59e0b; }
.cfd-card.delete .cfd-op { color: var(--text-muted); }
body.light-theme .cfd-card.write .cfd-op { color: #059669; }
body.light-theme .cfd-card.edit .cfd-op { color: #b45309; }
.cfd-dir {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  color: var(--text-muted);
  flex: 0 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 预览：卡内走无边框文字链，避免「框中框」挤爆 230px */
.cfd-pv {
  margin-left: auto;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  border: none;
  background: transparent;
  padding: 0;
  color: var(--text-secondary);
  font-size: 10.5px;
  transition: color 0.12s;
}
.cfd-pv:hover { color: var(--text-primary); }
.cfd-pv i { font-size: 8.5px; }
/* 删除卡：虚线描边 + 名称删除线表「已移除」，无预览动作故取消 hover 浮起 */
.cfd-card.delete { border-style: dashed; }
.cfd-card.delete .cfd-name { color: var(--text-muted); text-decoration: line-through; }
.cfd-card.delete:hover {
  border-color: var(--border-color);
  box-shadow: none;
  transform: none;
}
</style>
