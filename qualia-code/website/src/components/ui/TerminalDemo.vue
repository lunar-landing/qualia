<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

type LineKind = 'input' | 'meta' | 'step' | 'add' | 'done'

interface Line {
  kind: LineKind
  text: string
}

const script: Line[] = [
  { kind: 'input', text: '给 README 加一个安装小节，然后跑一遍 lint' },
  { kind: 'meta', text: '✻ 拆解任务 · 计划 3 步' },
  { kind: 'step', text: '读取 README.md' },
  { kind: 'step', text: '编辑 README.md' },
  { kind: 'add', text: '+ ## 安装' },
  { kind: 'step', text: 'npm run lint' },
  { kind: 'meta', text: '✓ 通过 · 0 问题' },
  { kind: 'done', text: '完成 — 变更已生成，等待你审查' },
]

const lines = ref<{ kind: LineKind; text: string }[]>([])
const typing = ref('')

let timers: ReturnType<typeof setTimeout>[] = []

function schedule(fn: () => void, delay: number) {
  timers.push(setTimeout(fn, delay))
}

function clearAll() {
  for (const t of timers) clearTimeout(t)
  timers = []
}

async function play() {
  clearAll()
  lines.value = []
  typing.value = ''

  const input = script[0].text
  const stepMs = 34
  schedule(() => {
    let i = 0
    const tick = () => {
      i += 1
      typing.value = input.slice(0, i)
      if (i < input.length) schedule(tick, stepMs)
      else {
        lines.value.push({ kind: 'input', text: input })
        typing.value = ''
        continue_();
      }
    }
    schedule(tick, 300)
  }, 400)

  function continue_() {
    let delay = 520
    for (const line of script.slice(1)) {
      const item = line
      schedule(() => lines.value.push({ ...item }), delay)
      delay += item.kind === 'meta' && item.text.startsWith('✓') ? 700 : 480
    }
    schedule(play, delay + 4200)
  }
}

onMounted(() => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduced) {
    lines.value = [...script]
  } else {
    play()
  }
})

onBeforeUnmount(clearAll)
</script>

<template>
  <div class="term">
    <div class="term-head">
      <span class="term-title">qualia --cli · session</span>
    </div>
    <div class="term-body">
      <div v-for="(line, i) in lines" :key="i" class="term-line" :class="`is-${line.kind}`">
        <span v-if="line.kind === 'input'" class="term-prompt">❯</span>
        <span v-else-if="line.kind === 'step'" class="term-tree">├</span>
        <span class="term-text">{{ line.text }}</span>
      </div>
      <div v-if="typing" class="term-line is-input">
        <span class="term-prompt">❯</span>
        <span class="term-text">{{ typing }}<span class="term-caret" /></span>
      </div>
      <div v-else-if="lines.length" class="term-line">
        <span class="term-prompt">❯</span>
        <span class="term-caret term-caret-idle" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.term {
  background: var(--bg-deep);
  border: 1px solid var(--line);
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.term-head {
  padding: 8px 14px;
  border-bottom: 1px solid var(--line);
}

.term-title {
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.06em;
  color: var(--pane-label);
}

.term-body {
  padding: 16px 18px 20px;
  font-family: var(--font-mono);
  font-size: 12.5px;
  line-height: 2.05;
  min-height: 236px;
}

.term-line {
  display: flex;
  gap: 10px;
  align-items: baseline;
}

.term-prompt {
  color: var(--green);
  flex: none;
}

.term-tree {
  color: var(--ink-dim);
  flex: none;
}

.term-text {
  color: var(--ink);
  word-break: break-all;
}

.is-input .term-text {
  color: var(--ink-hi);
}

.is-meta .term-text {
  color: var(--green);
}

.is-step .term-text {
  color: var(--ink-dim);
}

.is-add .term-text {
  color: var(--green);
}

.is-done .term-text {
  color: var(--ink-hi);
  font-weight: 700;
}

.term-caret {
  display: inline-block;
  width: 8px;
  height: 1.05em;
  background: var(--green);
  vertical-align: text-bottom;
  animation: caret-blink 1.1s steps(2) infinite;
}

.term-caret-idle {
  opacity: 0.55;
}

@keyframes caret-blink {
  0% {
    opacity: 1;
  }
  50% {
    opacity: 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .term-caret {
    animation: none;
  }
}
</style>
