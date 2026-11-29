<script setup lang="ts">
import { ref } from 'vue'

const props = defineProps<{
  code: string
  label?: string
}>()

const copied = ref(false)
let timer: ReturnType<typeof setTimeout> | null = null

async function copy() {
  let ok = false
  try {
    await navigator.clipboard.writeText(props.code)
    ok = true
  } catch {
    const ta = document.createElement('textarea')
    ta.value = props.code
    ta.style.position = 'fixed'
    ta.style.opacity = '0'
    document.body.appendChild(ta)
    ta.select()
    ok = document.execCommand('copy')
    document.body.removeChild(ta)
  }
  if (ok) {
    copied.value = true
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => (copied.value = false), 1600)
  }
}
</script>

<template>
  <div class="codeblock">
    <div class="codeblock-head">
      <span class="codeblock-label">{{ label ?? 'qualia@localhost:~' }}</span>
      <button class="codeblock-copy" :class="{ 'is-done': copied }" @click="copy">
        {{ copied ? '[ copied ]' : '[ copy ]' }}
      </button>
    </div>
    <pre><code>{{ code }}</code></pre>
  </div>
</template>

<style scoped>
.codeblock {
  background: var(--bg-deep);
  border: 1px solid var(--line);
}

.codeblock-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 7px 14px;
  border-bottom: 1px solid var(--line);
}

.codeblock-label {
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.06em;
  color: var(--pane-label);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.codeblock-copy {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-dim);
  padding: 2px 8px;
  transition: color 0.15s ease;
}

.codeblock-copy:hover {
  color: var(--ink-hi);
}

.codeblock-copy.is-done {
  color: var(--green);
}

pre {
  margin: 0;
  padding: 15px 18px;
  overflow-x: auto;
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink);
}
</style>
