<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hazardList, urgeHazard, voidHazard, exportHazards, type HazardQuery } from '@/api/hazard'
import { allDicts } from '@/api/admin-project'
import type { HazardVO } from '@/types/hazard'
import type { DictMap } from '@/types/project'
import { usePermissionStore } from '@/stores/permission'
import HazardTable from '@/components/HazardTable.vue'
import DispatchDialog from '@/components/DispatchDialog.vue'
import RectifyDialog from '@/components/RectifyDialog.vue'
import InspectDialog from '@/components/InspectDialog.vue'

const route = useRoute()
const permission = usePermissionStore()
const projectId = computed(() => route.params.projectId as string)

const list = ref<HazardVO[]>([])
const total = ref(0)
const loading = ref(false)
const dicts = ref<DictMap>({})

const query = reactive<HazardQuery & { overdueOnly?: boolean }>({
  projectId: projectId.value,
  pageNum: 1,
  pageSize: 10,
})

async function load() {
  loading.value = true
  try {
    const resp = await hazardList({ ...query, projectId: projectId.value })
    list.value = resp.data.list
    total.value = resp.data.total
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  load()
  const resp = await allDicts()
  dicts.value = resp.data
})

function onSearch() {
  query.pageNum = 1
  load()
}

function onReset() {
  Object.assign(query, {
    status: undefined, level: undefined, hazardTypeCode: undefined, partCode: undefined,
    overdueOnly: undefined, keyword: undefined, reportFrom: undefined, reportTo: undefined,
    pageNum: 1,
  })
  load()
}

// ==================== 业务动作 ====================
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
  ElMessage.success('已催办')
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
async function onExport() {
  await ElMessageBox.confirm('确认导出当前项目的隐患台账 Excel？', '导出', { type: 'info' })
  await exportHazards(projectId.value)
  ElMessage.success('导出成功')
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>隐患管理</h2>
      <span class="sub">
        {{ permission.readonly ? '平台管理员只读监督' : permission.isTeamLeader ? '本班组视角（数据范围已由后端过滤）' : '项目全部隐患' }}
      </span>
      <div class="header-actions">
        <el-button v-if="permission.canExport" @click="onExport">
          <el-icon style="margin-right: 4px"><Download /></el-icon>导出台账
        </el-button>
        <el-button v-if="permission.canReportHazard" type="primary"
          @click="$router.push(`/project/${projectId}/hazards/create`)">
          <el-icon style="margin-right: 4px"><Plus /></el-icon>上报隐患
        </el-button>
      </div>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="单号 / 简述 / 位置" clearable style="width: 200px"
          @keyup.enter="onSearch" @clear="onSearch" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px" @change="onSearch">
          <el-option v-for="d in dicts['hazard_status'] ?? []" :key="d.code" :value="Number(d.code)" :label="d.name" />
        </el-select>
        <el-select v-model="query.level" placeholder="等级" clearable style="width: 100px" @change="onSearch">
          <el-option v-for="d in dicts['hazard_level'] ?? []" :key="d.code" :value="Number(d.code)" :label="d.name" />
        </el-select>
        <el-select v-model="query.hazardTypeCode" placeholder="隐患类型" clearable filterable style="width: 170px"
          @change="onSearch">
          <el-option v-for="d in dicts['hazard_type'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
        </el-select>
        <el-select v-model="query.partCode" placeholder="分项工程" clearable style="width: 130px" @change="onSearch">
          <el-option v-for="d in dicts['part'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
        </el-select>
        <el-checkbox v-model="query.overdueOnly" label="只看逾期" @change="onSearch" />
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>

      <HazardTable :rows="list" :loading="loading" :project-id="projectId" @dispatch="onDispatch"
        @rectify="onRectify" @inspect="onInspect" @urge="onUrge" @void="onVoid" />

      <el-pagination style="margin-top: 12px; justify-content: flex-end"
        layout="total, prev, pager, next, sizes" :total="total"
        v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>

    <DispatchDialog ref="dispatchDialog" :hazard="actionRow" @done="load" />
    <RectifyDialog ref="rectifyDialog" :hazard="actionRow" @done="load" />
    <InspectDialog ref="inspectDialog" :hazard="actionRow" @done="load" />
  </div>
</template>
