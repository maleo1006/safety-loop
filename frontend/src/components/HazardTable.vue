<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { HazardVO } from '@/types/hazard'
import StatusTag from './StatusTag.vue'
import RiskLevelTag from './RiskLevelTag.vue'

/**
 * 隐患表格：操作按钮完全由后端返回的 row.actions 驱动（docs/04 §3.3），
 * 前端不抄状态机——谁在什么状态能干什么，后端说了算。
 */
const props = defineProps<{ rows: HazardVO[]; loading?: boolean; projectId: string }>()
const emit = defineEmits<{
  (e: 'dispatch', row: HazardVO): void
  (e: 'rectify', row: HazardVO): void
  (e: 'inspect', row: HazardVO): void
  (e: 'void', row: HazardVO): void
  (e: 'urge', row: HazardVO): void
}>()

const router = useRouter()

function goDetail(row: HazardVO) {
  router.push(`/project/${props.projectId}/hazards/${row.id}`)
}
</script>

<template>
  <el-table :data="rows" v-loading="loading">
    <el-table-column prop="hazardNo" label="单号" width="185" show-overflow-tooltip>
      <template #default="{ row }">
        <el-link type="primary" @click="goDetail(row)">{{ row.hazardNo }}</el-link>
      </template>
    </el-table-column>
    <el-table-column prop="title" label="隐患简述" min-width="200" show-overflow-tooltip>
      <template #default="{ row }">
        <span>{{ row.title }}</span>
        <el-tag v-if="row.overdue" type="danger" size="small" effect="dark" style="margin-left: 6px">逾期</el-tag>
        <el-tag v-else-if="row.escalated" type="danger" size="small" style="margin-left: 6px">已升级</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="类型" width="130" show-overflow-tooltip>
      <template #default="{ row }">{{ row.hazardTypeName ?? '-' }}</template>
    </el-table-column>
    <el-table-column label="等级" width="80" align="center">
      <template #default="{ row }">
        <RiskLevelTag :level="row.level" :name="row.levelName" />
      </template>
    </el-table-column>
    <el-table-column label="状态" width="90" align="center">
      <template #default="{ row }">
        <StatusTag :status="row.status" :name="row.statusName" />
      </template>
    </el-table-column>
    <el-table-column prop="reportUserName" label="上报人" width="90" />
    <el-table-column label="整改班组" width="100">
      <template #default="{ row }">{{ row.assigneeTeamName ?? '-' }}</template>
    </el-table-column>
    <el-table-column label="整改期限" width="165">
      <template #default="{ row }">{{ row.deadline ?? '-' }}</template>
    </el-table-column>
    <el-table-column prop="reportTime" label="上报时间" width="165" />
    <el-table-column label="操作" width="210" fixed="right">
      <template #default="{ row }">
        <el-button v-if="row.actions?.includes('DISPATCH')" link type="primary" @click="emit('dispatch', row)">派发</el-button>
        <el-button v-if="row.actions?.includes('RECTIFY')" link type="success" @click="emit('rectify', row)">提交整改</el-button>
        <el-button v-if="row.actions?.includes('INSPECT_PASS') || row.actions?.includes('INSPECT_REJECT')" link
          type="warning" @click="emit('inspect', row)">复查</el-button>
        <el-button v-if="row.actions?.includes('URGE')" link type="warning" @click="emit('urge', row)">催办</el-button>
        <el-button v-if="row.actions?.includes('VOID')" link type="danger" @click="emit('void', row)">作废</el-button>
        <el-button link @click="goDetail(row)">详情</el-button>
      </template>
    </el-table-column>
  </el-table>
</template>
