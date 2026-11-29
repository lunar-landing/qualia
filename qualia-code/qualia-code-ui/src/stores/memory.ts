import { defineStore } from 'pinia'
import {
  listMemories,
  createMemory,
  updateMemory,
  setMemoryEnabled,
  deleteMemory,
} from '@/api/memory'
import { useMaterialsStore } from '@/stores/materials'
import { useSkillsStore } from '@/stores/skills'
import { useSchedulesStore } from '@/stores/schedules'
import { useWorkspaceStore } from '@/stores/workspace'
import type { Memory, MemoryType, MemoryLink } from '@/types'

/** 图谱选中态：记忆节点 / 枢纽（分组概览）/ 空（面板收起，画布占满） */
export type MemorySelection = { kind: 'memory'; id: string } | { kind: 'hub'; scope: string } | null

/** 新建/编辑浮层：create 携带预选作用域；edit 绑定记忆 id */
export type MemoryDialog = { mode: 'create'; scope?: string } | { mode: 'edit'; id: string } | null

/**
 * 长期记忆：整栏图谱视图开关 + 全量记忆数据（含停用与其他项目，分组/计数/图谱由视图现算）。
 * 选中态与浮层开合都收进 store——图谱、详情面板、浮层三个组件零 props 联动。
 * 变更生效模型：这里只写 memories.json，提示词由后端每对话 recompose，无需任何刷新动作。
 */
export const useMemoryStore = defineStore('memory', {
  state: () => ({
    /** 整栏图谱视图开关（侧栏「记忆图谱」入口） */
    open: false,
    list: [] as Memory[],
    projectScopes: [] as string[],
    loading: false,

    selection: null as MemorySelection,
    dialog: null as MemoryDialog,
  }),

  getters: {
    /** 当前工作区路径（null = 未绑定，项目枢纽只剩其他项目分组语义） */
    currentPath: (): string => useWorkspaceStore().current?.path ?? '',
    /** 当前项目名（枢纽胶囊文案） */
    currentName: (): string => useWorkspaceStore().current?.name ?? '',

    /** 全局组（含停用与陈旧作用域条目，停用节点图谱以虚线呈现） */
    globalMemories: (s): Memory[] => s.list.filter((m) => m.scope === 'global'),
    /** 当前项目组 */
    projectMemories(): Memory[] {
      const ws = this.currentPath.toLowerCase()
      return this.list.filter((m) => m.scope !== 'global' && m.scope.toLowerCase() === ws)
    },
    /** 不属于全局也不属于当前项目的记忆（仅计入枢纽胶囊尾注，不上图谱） */
    foreignMemories(): Memory[] {
      const ws = this.currentPath.toLowerCase()
      return this.list.filter((m) => m.scope !== 'global' && m.scope.toLowerCase() !== ws)
    },

    byId: (s): Record<string, Memory> => {
      const out: Record<string, Memory> = {}
      for (const m of s.list) out[m.id] = m
      return out
    },

    /** 选中记忆（null = 未选/已删）；不依赖 byId（getter 互引下 this 仅推为 state） */
    selectedMemory(): Memory | null {
      const id = this.selection?.kind === 'memory' ? this.selection.id : null
      if (!id) return null
      return this.list.find((m) => m.id === id) ?? null
    },
  },

  actions: {
    // ===== 视图开关 =====
    toggleView() {
      if (this.open) this.closeView()
      else void this.openView()
    },
    async openView() {
      // 覆盖视图互斥：任务/资料/技能/记忆同时只开一个
      useMaterialsStore().closeView()
      useSkillsStore().closeView()
      useSchedulesStore().closeView()
      this.selection = null
      this.open = true
      await this.load()
    },
    closeView() {
      this.open = false
      this.selection = null
      this.dialog = null
    },

    async load() {
      this.loading = true
      try {
        const res = await listMemories()
        this.list = res.memories
        this.projectScopes = res.projectScopes
      } finally {
        this.loading = false
      }
    },

    // ===== 选中态 =====
    selectMemory(id: string) {
      this.selection = { kind: 'memory', id }
    },
    selectHub(scope: string) {
      this.selection = { kind: 'hub', scope }
    },
    clearSelection() {
      this.selection = null
    },

    // ===== 写操作（REST 成功后就地同步；校验 400 抛 ApiError 给调用方提示） =====
    async create(content: string, type: MemoryType, scope: string): Promise<Memory> {
      const m = await createMemory({ content, type, scope, source: '手动录入' })
      this.list = [...this.list, m]
      this.selectMemory(m.id)
      return m
    },

    async edit(id: string, patch: { content?: string; type?: MemoryType; scope?: string }) {
      const m = await updateMemory(id, patch)
      this.applyUpdated(m)
      return m
    },

    async toggleEnabled(m: Memory) {
      this.applyUpdated(await setMemoryEnabled(m.id, !m.enabled))
    },

    /** 整组启停（枢纽概览「停用整组」）：逐条落盘后统一重拉 */
    async setGroupEnabled(scope: string, enabled: boolean) {
      const targets = this.list.filter((m) => m.scope === scope && m.enabled !== enabled)
      for (const m of targets) await setMemoryEnabled(m.id, enabled)
      await this.load()
    },

    async remove(id: string) {
      await deleteMemory(id)
      this.list = this.list.filter((m) => m.id !== id)
      if (this.selection?.kind === 'memory' && this.selection.id === id) this.selection = null
    },

    applyUpdated(m: Memory) {
      const idx = this.list.findIndex((x) => x.id === m.id)
      if (idx >= 0) this.list[idx] = m
    },

    // ===== 新建/编辑浮层 =====
    openCreate(scope?: string) {
      this.dialog = { mode: 'create', scope }
    },
    openEdit(id: string) {
      this.dialog = { mode: 'edit', id }
    },
    closeDialog() {
      this.dialog = null
    },
  },
})

/** 关系边去重：A→B 与 B→A 只画一条（以先到者为准，rel 拼接展示） */
export function dedupeLinks(list: Memory[]): { from: string; to: string; rel: string }[] {
  const seen = new Set<string>()
  const out: { from: string; to: string; rel: string }[] = []
  for (const m of list) {
    for (const l of m.links ?? []) {
      const key = [m.id, l.to].sort().join('|')
      if (seen.has(key) || m.id === l.to) continue
      seen.add(key)
      out.push({ from: m.id, to: l.to, rel: l.rel })
    }
  }
  return out
}

export type { Memory, MemoryType, MemoryLink }
