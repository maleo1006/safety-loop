<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { hazardStats } from '@/api/hazard'
import { exportHazards } from '@/api/hazard'
import type { HazardStatsVO } from '@/types/hazard'
import * as echarts from 'echarts'
import { useProjectStore } from '@/stores/project'
import { usePermissionStore } from '@/stores/permission'
import { ElMessage, ElMessageBox } from 'element-plus'

/** 统计分析：状态/等级分布、闭环率、类型 TOP、班组整改情况（口径随数据范围） */
const route = useRoute()
const projectStore = useProjectStore()
const permission = usePermissionStore()
const projectId = computed(() => route.params.projectId as string)

const stats = ref<HazardStatsVO | null>(null)
const loading = ref(false)

const statusChartEl = ref<HTMLElement>()
const typeChartEl = ref<HTMLElement>()
const teamChartEl = ref<HTMLElement>()

async function load() {
  loading.value = true
  try {
    const resp = await hazardStats(projectId.value)
    stats.value = resp.data
    render()
  } finally {
    loading.value = false
  }
}
onMounted(load)

function render() {
  const s = stats.value
  if (!s) return

  if (statusChartEl.value) {
    echarts.init(statusChartEl.value).setOption({
      title: { text: '状态分布', left: 'center', textStyle: { fontSize: 14 } },
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie', radius: ['40%', '66%'], center: ['50%', '54%'],
        label: { formatter: '{b}: {c}' },
        data: Object.entries(s.byStatus).map(([name, value]) => ({ name, value })),
      }],
    })
  }

  if (typeChartEl.value) {
    echarts.init(typeChartEl.value).setOption({
      title: { text: '隐患类型 TOP', left: 'center', textStyle: { fontSize: 14 } },
      tooltip: {},
      grid: { left: 90, right: 24, top: 34, bottom: 24 },
      xAxis: { type: 'value', minInterval: 1 },
      yAxis: { type: 'category', data: s.byType.slice(0, 8).map((t) => t.name).reverse() },
      series: [{ type: 'bar', barWidth: 16, itemStyle: { color: '#409eff' },
        data: s.byType.slice(0, 8).map((t) => t.count).reverse() }],
    })
  }

  if (teamChartEl.value) {
    const teams = s.byTeam.filter((t) => t.teamName)
    echarts.init(teamChartEl.value).setOption({
      title: { text: '班组整改情况（未闭环 / 总量）', left: 'center', textStyle: { fontSize: 14 } },
      tooltip: { trigger: 'axis' },
      legend: { data: ['总量', '未闭环'], top: 24 },
      grid: { left: 80, right: 24, top: 52, bottom: 24 },
      xAxis: { type: 'category', data: teams.map((t) => t.teamName) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        { name: '总量', type: 'bar', barWidth: 22, itemStyle: { color: '#409eff' }, data: teams.map((t) => t.total) },
        { name: '未闭环', type: 'bar', barWidth: 22, itemStyle: { color: '#f56c6c' }, data: teams.map((t) => t.openCount) },
      ],
    })
  }
}

async function onExport() {
  await ElMessageBox.confirm('确认导出当前项目隐患台账 Excel？', '导出', { type: 'info' })
  await exportHazards(projectId.value)
  ElMessage.success('导出成功')
}
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2>统计分析</h2>
      <span class="sub">
        {{ projectStore.currentRole === 'TEAM_LEADER' ? '本班组口径' : projectStore.readonly ? '平台管理员只读监督' : '项目全量口径' }}
      </span>
      <div class="header-actions">
        <el-button v-if="permission.canExport" @click="onExport">
          <el-icon style="margin-right: 4px"><Download /></el-icon>导出台账
        </el-button>
      </div>
    </div>

    <div class="stat-grid" style="margin-bottom: 16px" v-if="stats">
      <div class="stat-card"><div class="label">隐患总数</div><div class="value">{{ stats.total }}</div></div>
      <div class="stat-card"><div class="label">未闭环</div><div class="value primary">{{ stats.openCount }}</div></div>
      <div class="stat-card"><div class="label">已闭环</div><div class="value success">{{ stats.closedCount }}</div></div>
      <div class="stat-card"><div class="label">逾期未闭环</div><div class="value danger">{{ stats.overdueCount }}</div></div>
      <div class="stat-card"><div class="label">闭环率</div><div class="value success">{{ stats.closeRate }}%</div></div>
    </div>

    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 16px">
      <div class="page-card">
        <div ref="statusChartEl" style="height: 300px"></div>
      </div>
      <div class="page-card">
        <div ref="typeChartEl" style="height: 300px"></div>
      </div>
      <div class="page-card" style="grid-column: 1 / -1">
        <div ref="teamChartEl" style="height: 300px"></div>
      </div>
    </div>
  </div>
</template>
