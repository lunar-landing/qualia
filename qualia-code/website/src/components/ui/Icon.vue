<script setup lang="ts">
import { computed } from 'vue'
import { icons } from '../../data/icons'

const props = defineProps<{
  name: string
  size?: number
}>()

const shape = computed(() => icons[props.name] ?? '')
const sizePx = computed(() => `${props.size ?? 20}px`)
</script>

<template>
  <svg
    v-if="shape"
    viewBox="0 0 24 24"
    :width="sizePx"
    :height="sizePx"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    v-html="shape"
  />
</template>
