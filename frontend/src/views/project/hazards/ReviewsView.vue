<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { hazardList, type HazardQuery } from '@/api/hazard'
import { allDicts } from '@/api/admin-project'
import type { HazardVO } from '@/types/hazard'
import type { DictMap } from '@/types/project'
import { useProjectStore } from '@/stores/project'
import HazardTable from '@/components/HazardTable.vue'
import InspectDialog from '@/components/InspectDialog.vue'

/**
 * 复查管理：待复查（status=30）的隐患。MANAGER/SAFETY/SUPERVISOR 的工作台。
 * 班组长视角后端会过滤成空（无复查权）。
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
  status: 30,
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

const inspectDialog = ref<InstanceType<typeof InspectDialog>>()
const actionRow = ref<HazardVO | null>(null)

function onInspect(row: HazardVO) {
  actionRow.value = row
  inspectDialog.value?.open()
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>复查管理</h2>
      <span class="sub">
        {{ projectStore.currentRole === 'TEAM_LEADER' ? '班组长无复查权限（页面为空）' : '待复查的隐患，通过闭环 / 驳回重改' }}
      </span>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-select v-model="query.hazardTypeCode" placeholder="隐患类型" clearable style="width: 170px"
          @change="onSearch">
          <el-option v-for="d in dicts['hazard_type'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
        </el-select>
        <el-select v-model="query.level" placeholder="等级" clearable style="width: 100px" @change="onSearch">
          <el-option v-for="d in dicts['hazard_level'] ?? []" :key="d.code" :value="Number(d.code)" :label="d.name" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="单号 / 简述" clearable style="width: 200px"
          @keyup.enter="onSearch" @clear="onSearch" />
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>

      <HazardTable :rows="list" :loading="loading" :project-id="projectId" @inspect="onInspect" />

      <el-pagination style="margin-top: 12px; justify-content: flex-end" layout="total, prev, pager, next, sizes"
        :total="total" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>

    <InspectDialog ref="inspectDialog" :hazard="actionRow" @done="load" />
  </div>
</template>
