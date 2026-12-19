<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { projectDashboard } from '@/api/project'
import { hazardTodo } from '@/api/hazard'
import type { ProjectDashboardVO, HazardVO } from '@/types/hazard'
import * as echarts from 'echarts'
import { useProjectStore } from '@/stores/project'
import HazardTable from '@/components/HazardTable.vue'
import DispatchDialog from '@/components/DispatchDialog.vue'
import RectifyDialog from '@/components/RectifyDialog.vue'
import InspectDialog from '@/components/InspectDialog.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { urgeHazard, voidHazard } from '@/api/hazard'

const route = useRoute()
const projectStore = useProjectStore()
const projectId = computed(() => route.params.projectId as string)

const dashboard = ref<ProjectDashboardVO | null>(null)
const todos = ref<HazardVO[]>([])
const todoTotal = ref(0)
const loading = ref(false)

const trendChartEl = ref<HTMLElement>()
const typeChartEl = ref<HTMLElement>()

async function load() {
  loading.value = true
  try {
    const [d, t] = await Promise.all([
      projectDashboard(projectId.value),
      hazardTodo(projectId.value, 1, 10),
    ])
    dashboard.value = d.data
    todos.value = t.data.list
    todoTotal.value = t.data.total
    renderCharts()
  } finally {
    loading.value = false
  }
}
onMounted(load)

function renderCharts() {
  const d = dashboard.value
  if (!d) return

  // 14 天上报/闭环趋势
  if (trendChartEl.value) {
    const chart = echarts.init(trendChartEl.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['上报', '闭环'], top: 0 },
      grid: { left: 40, right: 16, top: 30, bottom: 24 },
      xAxis: { type: 'category', data: d.trend.map((p) => p.date.slice(5)) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        { name: '上报', type: 'line', smooth: true, data: d.trend.map((p) => p.report), itemStyle: { color: '#409eff' } },
        { name: '闭环', type: 'line', smooth: true, data: d.trend.map((p) => p.close), itemStyle: { color: '#67c23a' } },
      ],
    })
  }

  // 类型分布
  if (typeChartEl.value) {
    const chart = echarts.init(typeChartEl.value)
    const data = d.byType.slice(0, 8).map((t) => ({ name: t.name, value: t.count }))
    chart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie', radius: ['42%', '68%'], center: ['50%', '52%'],
        label: { formatter: '{b}: {c}' },
        data,
      }],
    })
  }
}

// ==================== 待办快捷动作 ====================
const dispatchDialog = ref<InstanceType<typeof DispatchDialog>>()
const rectifyDialog = ref<InstanceType<typeof RectifyDialog>>()
const inspectDialog = ref<InstanceType<typeof InspectDialog>>()
const actionRow = ref<HazardVO | null>(null)

function onDispatch(row: HazardVO) {
  actionRow.value = row
  dispatchDialog.value?.open()
}
function onRectify(row: HazardVO) {
  actionRow.value = row
  rectifyDialog.value?.open()
}
function onInspect(row: HazardVO) {
  actionRow.value = row
  inspectDialog.value?.open()
}
async function onUrge(row: HazardVO) {
  await ElMessageBox.confirm(`确认催办「${row.title}」？同一隐患一天只能催办一次。`, '催办', { type: 'warning' })
  await urgeHazard(row.id)
  ElMessage.success('已催办班组长')
  load()
}
async function onVoid(row: HazardVO) {
  const { value } = await ElMessageBox.prompt('作废原因（必填，写入台账）：', '作废隐患', {
    inputPattern: /^.{1,512}$/s, inputErrorMessage: '作废原因不能为空',
  })
  await voidHazard(row.id, value)
  ElMessage.success('已作废')
  load()
}

const greeting = computed(() => {
  if (projectStore.readonly) return '平台管理员只读监督视图'
  if (projectStore.currentRole === 'TEAM_LEADER') return '班组任务视图：只看本班组待办'
  return '待办：待复查的隐患'
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2>项目工作台</h2>
      <span class="sub">{{ projectStore.currentProjectName }} · {{ greeting }}</span>
    </div>

    <div class="stat-grid" style="margin-bottom: 16px" v-if="dashboard">
      <div class="stat-card"><div class="label">隐患总数</div><div class="value">{{ dashboard.total }}</div></div>
      <div class="stat-card"><div class="label">待派发</div><div class="value warning">{{ dashboard.pendingDispatch }}</div></div>
      <div class="stat-card"><div class="label">整改中</div><div class="value primary">{{ dashboard.rectifying }}</div></div>
      <div class="stat-card"><div class="label">待复查</div><div class="value warning">{{ dashboard.pendingInspect }}</div></div>
      <div class="stat-card"><div class="label">已闭环</div><div class="value success">{{ dashboard.closed }}</div></div>
      <div class="stat-card"><div class="label">逾期未闭环</div><div class="value danger">{{ dashboard.overdue }}</div></div>
      <div class="stat-card"><div class="label">闭环率</div><div class="value success">{{ dashboard.closeRate }}%</div></div>
      <div class="stat-card">
        <div class="label">我的待办</div>
        <div class="value primary">{{ dashboard.myTodoCount }}</div>
      </div>
    </div>

    <div style="display: grid; grid-template-columns: 3fr 2fr; gap: 16px">
      <div class="page-card">
        <div class="page-header" style="margin-bottom: 8px">
          <h2 style="font-size: 15px">近 14 天上报 / 闭环趋势</h2>
        </div>
        <div ref="trendChartEl" style="height: 260px"></div>
      </div>
      <div class="page-card">
        <div class="page-header" style="margin-bottom: 8px">
          <h2 style="font-size: 15px">隐患类型分布</h2>
        </div>
        <div ref="typeChartEl" style="height: 260px"></div>
      </div>
    </div>

    <div class="page-card" style="margin-top: 16px">
      <div class="page-header" style="margin-bottom: 8px">
        <h2 style="font-size: 15px">
          {{ projectStore.currentRole === 'TEAM_LEADER' ? '本班组待整改任务' : '我的待办' }}
          <span class="sub" v-if="todoTotal">共 {{ todoTotal }} 条</span>
        </h2>
      </div>
      <HazardTable :rows="todos" :project-id="projectId" @dispatch="onDispatch" @rectify="onRectify"
        @inspect="onInspect" @urge="onUrge" @void="onVoid" />
      <el-empty v-if="!loading && todos.length === 0" description="暂无待办，好样的" :image-size="80" />
    </div>

    <DispatchDialog ref="dispatchDialog" :hazard="actionRow" @done="load" />
    <RectifyDialog ref="rectifyDialog" :hazard="actionRow" @done="load" />
    <InspectDialog ref="inspectDialog" :hazard="actionRow" @done="load" />
  </div>
</template>
