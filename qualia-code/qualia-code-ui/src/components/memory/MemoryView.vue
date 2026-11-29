<script setup lang="ts">
/**
 * 记忆图谱整栏覆盖视图（与任务中心/资料/技能同层互斥，内部随 memory store 开合）：
 * 页头一行收纳标题、mono 统计、类型图例与「添加记忆」；画布 = 双枢纽图谱，
 * 选中节点/枢纽时右侧 320px 详情面板滑出（不选中则收起，画布占满）。
 * 新建/编辑浮层由 memory store 的 dialog 开合，挂在本视图内。
 */
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMemoryStore } from '@/stores/memory'
import MemoryGraph from '@/components/memory/MemoryGraph.vue'
import MemoryDetail from '@/components/memory/MemoryDetail.vue'
import MemoryDialog from '@/components/memory/MemoryDialog.vue'

const mem = useMemoryStore()
const { t } = useI18n()

/** 空库：页头统计归零、图例淡出（提前预告分类法但不争视觉） */
const isEmpty = computed(() => mem.list.length === 0)

/** 页头统计：总条数 · 全局 n · 当前项目 n（其他项目并入总数） */
const statLine = computed(() => {
  if (isEmpty.value) return t('mem.statEmpty')
  const parts = [t('mem.statTotal', { n: mem.list.length }), t('mem.statGlobal', { n: mem.globalMemories.length })]
  if (mem.currentPath) parts.push(t('mem.statProject', { name: mem.currentName, n: mem.projectMemories.length }))
  return parts.join(' · ')
})
</script>

<template>
  <section v-if="mem.open" class="memory-view">
    <!-- 页头：标题 + 统计 + 图例 + 添加（关闭由侧栏入口切换承担，同其余覆盖视图） -->
    <header class="mv-bar">
      <div class="mv-title-row">
        <h1>{{ t('mem.title') }}</h1>
        <span class="cnt">{{ statLine }}</span>
        <span v-if="!mem.selection && !isEmpty" class="hint">{{ t('mem.graphHint') }}</span>
        <div class="lg" :class="{ dim: isEmpty }">
          <span><i class="d p" />{{ t('mem.typePreference') }}</span>
          <span><i class="d j" />{{ t('mem.typeProject') }}</span>
          <span><i class="d dis" />{{ t('mem.legendDisabled') }}</span>
        </div>
        <span class="spring"></span>
        <button class="mv-new" @click="mem.openCreate()"><i class="fas fa-plus" />{{ t('mem.add') }}</button>
      </div>
    </header>

    <div class="mv-body">
      <MemoryGraph />
      <MemoryDetail />
    </div>

    <MemoryDialog />
  </section>
</template>

<style scoped>
.memory-view {
  position: absolute;
  inset: 0;
  z-index: 45;
  display: flex;
  flex-direction: column;
  background: var(--mat-stage, var(--bg-app));
}
/* 头带：对齐 sv-head 大标题式（四页统一），图例与主操作同行右靠 */
.mv-bar {
  padding: 26px 30px 0;
  flex: none;
  display: flex;
  align-items: flex-end;
  gap: 10px;
}
.mv-title-row {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  width: 100%;
}
.mv-title-row h1 {
  margin: 0;
  font-size: 24px;
  font-weight: 650;
  letter-spacing: -0.02em;
  line-height: 1.2;
}
.spring {
  flex: 1;
}
.mv-bar .cnt {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
  color: var(--text-muted);
}
.mv-bar .hint {
  font-size: 11px;
  color: var(--text-muted);
}
.mv-bar .lg {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 13px;
  font-size: 10.5px;
  color: var(--text-secondary);
  transition: opacity 0.2s ease;
}
.mv-bar .lg.dim {
  opacity: 0.4;
}
.mv-bar .lg i.d {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
  margin-right: 5px;
  vertical-align: -0.5px;
}
.mv-bar .lg .d.p {
  background: var(--mat-accent);
}
.mv-bar .lg .d.j {
  background: var(--accent);
}
.mv-bar .lg .d.dis {
  background: transparent;
  border: 1px dashed var(--text-muted);
}
.mv-new {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 30px;
  padding: 0 13px;
  border: none;
  border-radius: 9px;
  background: var(--text-primary);
  color: var(--bg-app);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.16s ease;
}
.mv-new:hover {
  opacity: 0.86;
}
.mv-body {
  flex: 1;
  display: flex;
  min-height: 0;
}
</style>
