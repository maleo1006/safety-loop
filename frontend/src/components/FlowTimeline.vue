<script setup lang="ts">
import type { FlowVO } from '@/types/hazard'

/** 隐患流转时间线（详情页证据链） */
defineProps<{ flows: FlowVO[] }>()

function iconOf(code: string): string {
  switch (code) {
    case 'REPORT': return 'WarningFilled'
    case 'DISPATCH': return 'Promotion'
    case 'RECTIFY': return 'SetUp'
    case 'INSPECT_PASS': return 'CircleCheckFilled'
    case 'INSPECT_REJECT': return 'CircleCloseFilled'
    case 'VOID': return 'RemoveFilled'
    case 'ESCALATE': return 'TopRight'
    case 'URGE': return 'Bell'
    default: return 'MoreFilled'
  }
}

function colorOf(code: string): string {
  switch (code) {
    case 'INSPECT_PASS': return '#67c23a'
    case 'INSPECT_REJECT':
    case 'VOID':
    case 'ESCALATE': return '#f56c6c'
    case 'DISPATCH': return '#409eff'
    case 'URGE': return '#e6a23c'
    default: return '#909399'
  }
}
</script>

<template>
  <el-timeline v-if="flows.length">
    <el-timeline-item
      v-for="f in flows"
      :key="f.id"
      :timestamp="f.createdAt"
      placement="top"
      :color="colorOf(f.actionCode)"
    >
      <div style="display: flex; align-items: center; gap: 6px; font-weight: 600">
        <el-icon :color="colorOf(f.actionCode)"><component :is="iconOf(f.actionCode)" /></el-icon>
        {{ f.actionName ?? f.actionCode }}
        <span v-if="f.operatorName" style="font-weight: 400; color: #606266; font-size: 12px">
          {{ f.operatorName }}
          <span v-if="f.operatorRoleName">（{{ f.operatorRoleName }}）</span>
        </span>
      </div>
      <div v-if="f.remark" style="color: #606266; margin-top: 4px">{{ f.remark }}</div>
      <div v-if="f.newDeadline" style="color: #e6a23c; margin-top: 4px; font-size: 12px">
        新整改期限：{{ f.newDeadline }}
      </div>
    </el-timeline-item>
  </el-timeline>
  <el-empty v-else description="暂无流转记录" :image-size="60" />
</template>
