<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hazardList, urgeHazard, type HazardQuery } from '@/api/hazard'
import { allDicts } from '@/api/admin-project'
import type { HazardVO } from '@/types/hazard'
import type { DictMap } from '@/types/project'
import { useProjectStore } from '@/stores/project'
import HazardTable from '@/components/HazardTable.vue'
import RectifyDialog from '@/components/RectifyDialog.vue'

/**
 * 整改任务：整改中/已升级的隐患。班组长的主战场（只能看到本班组——后端 SQL 过滤）。
 */
const route = useRoute()
const projectStore = useProjectStore()
const projectId = computed(() => route.params.projectId as string)

const list = ref<HazardVO[]>([])
const total = ref(0)
const loading = ref(false)
const dicts = ref<DictMap>({})

const query = reactive<HazardQuery>({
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

const rectifyDialog = ref<InstanceType<typeof RectifyDialog>>()
const actionRow = ref<HazardVO | null>(null)

function onRectify(row: HazardVO) {
  actionRow.value = row
  rectifyDialog.value?.open()
}

async function onUrge(row: HazardVO) {
  await ElMessageBox.confirm('确认催办？同一隐患一天一次。', '催办', { type: 'warning' })
  await urgeHazard(row.id)
  ElMessage.success('已催办')
  load()
}

async function onDispatch() { /* 班组长无派发权限，按钮本就不会出现 */ }
async function onInspect() { /* 同上 */ }
async function onVoid() { /* 同上 */ }
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>整改任务</h2>
      <span class="sub">
        {{ projectStore.currentRole === 'TEAM_LEADER' ? '本班组待整改与整改中任务' : '项目整改中的隐患' }}
      </span>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px" @change="onSearch">
          <el-option label="整改中" :value="20" />
          <el-option label="已升级" :value="60" />
        </el-select>
        <el-select v-model="query.hazardTypeCode" placeholder="隐患类型" clearable style="width: 170px"
          @change="onSearch">
          <el-option v-for="d in dicts['hazard_type'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
        </el-select>
        <el-checkbox v-model="query.overdueOnly" label="只看逾期" @change="onSearch" />
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>

      <HazardTable :rows="list" :loading="loading" :project-id="projectId" @rectify="onRectify" @urge="onUrge"
        @dispatch="onDispatch" @inspect="onInspect" @void="onVoid" />

      <el-pagination style="margin-top: 12px; justify-content: flex-end" layout="total, prev, pager, next, sizes"
        :total="total" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>

    <RectifyDialog ref="rectifyDialog" :hazard="actionRow" @done="load" />
  </div>
</template>
