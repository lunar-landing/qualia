<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { MaterialNode } from '@/api/materials'
import { useMaterialsStore } from '@/stores/materials'

/**
 * 资料树递归节点：折叠状态记忆于 store（collapsedPaths，随库重置），过滤态强制展开；
 * 行操作收敛到右键菜单（contextmenu 上抛给详情页统一渲染），选中态不加底色、仅靠加粗。
 */
const props = defineProps<{ node: MaterialNode; depth: number; filtering?: boolean }>()
const emit = defineEmits<{
  open: [node: MaterialNode]
  menu: [node: MaterialNode, e: MouseEvent]
}>()

const { t } = useI18n()
const materials = useMaterialsStore()

const expanded = computed(() => props.filtering === true || !materials.collapsedPaths.has(props.node.path))

/** 文件图标按 kind 区分（文件夹另计）：markdown/html/pdf/docx 各自字形并全类型着色，
 *  .icon-* 与聊天附件 chip / 上传预览条共用同一词汇（色值单一来源 index.css :root） */
const fileIcon = computed(() => {
  switch (props.node.kind) {
    case 'pdf':
      return ['fa-file-pdf', 'icon-pdf']
    case 'docx':
      return ['fa-file-word', 'icon-word']
    case 'html':
      return ['fa-file-code', 'icon-html']
    default:
      return ['fa-file-lines', 'icon-md']
  }
})

function onRowClick() {
  materials.selectedPath = props.node.path
  if (props.node.type === 'file') emit('open', props.node)
  else materials.toggleCollapsed(props.node.path)
}

/** 右键即选中（菜单动作作用于该行），菜单渲染由详情页统一承担 */
function onContextmenu(e: MouseEvent) {
  e.preventDefault()
  materials.selectedPath = props.node.path
  emit('menu', props.node, e)
}
</script>

<template>
  <div>
    <div
      class="tree-row"
      :class="{ file: node.type === 'file', on: materials.selectedPath === node.path }"
      :style="{ paddingLeft: 9 + depth * 20 + 'px' }"
      @click="onRowClick"
      @contextmenu="onContextmenu"
    >
      <i class="caret fas" :class="node.type === 'folder' ? (expanded ? 'fa-chevron-down' : 'fa-chevron-right') : ''"></i>
      <i class="fic fas" :class="node.type === 'folder' ? (expanded ? 'fa-folder-open' : 'fa-folder') : fileIcon"></i>
      <span class="nm2" :title="node.name">{{ node.name }}</span>
    </div>

    <template v-if="node.type === 'folder' && expanded">
      <MaterialTreeNode
        v-for="child in node.children ?? []"
        :key="child.path"
        :node="child"
        :depth="depth + 1"
        :filtering="filtering"
        @open="emit('open', $event)"
        @menu="(n, e) => emit('menu', n, e)"
      />
      <div v-if="(node.children ?? []).length === 0" class="tree-sub-empty" :style="{ paddingLeft: 29 + depth * 20 + 'px' }">
        {{ t('materials.folderEmpty') }}
      </div>
    </template>
  </div>
</template>

<script lang="ts">
// 递归自引用（script setup 需显式 name 供模板递归）
export default { name: 'MaterialTreeNode' }
</script>

<style scoped>
/* 固定行高；同底设定下选中行不用背景色仅加粗文字，hover 也不加底（只留光标反馈） */
.tree-row {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  margin: 2px 0; /* 行间留缝，hover/选中背景块不粘连（flex 不折叠，相邻行间隔 4px） */
  padding: 0 9px;
  border-radius: 8px;
  font-size: 12.5px;
  cursor: default;
  user-select: none;
}
.tree-row.file {
  cursor: pointer;
}
.tree-row.on {
  background: transparent;
}
.tree-row.on .nm2 {
  font-weight: 700;
}
.caret {
  width: 12px;
  color: var(--text-secondary);
  font-size: 9px;
  flex-shrink: 0;
  text-align: center;
}
.fic {
  width: 16px;
  text-align: center;
  color: var(--text-secondary);
  font-size: 12px;
  flex-shrink: 0;
}
/* 全类型着色：作用域选择器提权覆盖上方基色，色值取 index.css :root */
.fic.icon-pdf { color: var(--ic-pdf); }
.fic.icon-word { color: var(--ic-word); }
.fic.icon-md { color: var(--ic-md); }
.fic.icon-html { color: var(--ic-html); }
.nm2 {
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tree-sub-empty {
  padding: 4px 9px;
  font-size: 11px;
  color: var(--text-secondary);
}
</style>
