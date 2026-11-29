<script setup lang="ts">
defineProps<{
  eyebrow: string
  title: string
  lede?: string
}>()
</script>

<template>
  <div class="section-head" v-reveal>
    <span class="eyebrow">{{ eyebrow }}</span>
    <h2 class="section-title">{{ title }}</h2>
    <p v-if="lede" class="section-lede">{{ lede }}</p>
  </div>
</template>
