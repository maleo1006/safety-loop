<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ status: number; name?: string }>()

/** 状态色全站统一（前端方案 §9） */
const type = computed(() => {
  switch (props.status) {
    case 10: return 'info'      // 待派发
    case 20: return 'warning'   // 整改中
    case 30: return 'primary'   // 待复查
    case 40: return 'success'   // 已闭环
    case 50: return 'danger'    // 已作废
    case 60: return 'danger'    // 已升级
    default: return 'info'
  }
})
</script>

<template>
  <el-tag :type="type" size="small">{{ name ?? '未知' }}</el-tag>
</template>
