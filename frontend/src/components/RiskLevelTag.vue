<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ level: number; name?: string }>()

const type = computed(() => (props.level === 2 ? 'danger' : 'warning'))
</script>

<template>
  <el-tag :type="type" size="small" effect="dark">{{ name ?? (level === 2 ? '重大' : '一般') }}</el-tag>
</template>
