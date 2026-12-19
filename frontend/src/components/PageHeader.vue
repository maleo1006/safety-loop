<script setup lang="ts">
defineProps<{ title: string; sub?: string }>()
</script>

<template>
  <div class="page-header">
    <div>
      <h2>{{ title }}</h2>
      <span v-if="sub" class="sub">{{ sub }}</span>
      <slot name="extra-left" />
    </div>
    <div style="display: flex; gap: 8px; align-items: center">
      <slot name="actions" />
    </div>
  </div>
</template>
