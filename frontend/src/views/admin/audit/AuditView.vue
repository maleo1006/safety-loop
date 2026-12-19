<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { auditLogs, type AuditQuery } from '@/api/admin-project'
import type { AuditLogVO } from '@/types/project'
import {
  formatAuditModule,
  formatAuditAction
} from '@/utils/auditFormatter'

const list = ref<AuditLogVO[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive<AuditQuery>({ pageNum: 1, pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const resp = await auditLogs(query)
    list.value = resp.data.list
    total.value = resp.data.total
  } finally {
    loading.value = false
  }
}
onMounted(load)

function onSearch() {
  query.pageNum = 1
  load()
}

function moduleTag(m: string) {
  switch (m) {
    case 'AUTH': return 'warning'
    case 'MEMBER': return 'primary'
    case 'HAZARD': return 'danger'
    case 'TEAM': return 'success'
    case 'EXPORT': return 'info'
    default: return 'info'
  }
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>平台审计</h2>
      <span class="sub">只写不改的操作留痕 · 追责依据</span>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-input v-model="query.action" placeholder="动作（如 HAZARD_DISPATCH）" clearable style="width: 240px"
          @keyup.enter="onSearch" @clear="onSearch" />
        <el-select v-model="query.module" placeholder="模块" clearable style="width: 130px" @change="onSearch">
          <el-option v-for="m in ['AUTH', 'PROJECT', 'MEMBER', 'TEAM', 'HAZARD', 'FILE', 'EXPORT']" :key="m"
            :value="m" :label="m" />
        </el-select>
        <el-date-picker v-model="query.beginTime" type="date" value-format="YYYY-MM-DD" placeholder="开始日期"
          @change="onSearch" />
        <el-date-picker v-model="query.endTime" type="date" value-format="YYYY-MM-DD" placeholder="结束日期"
          @change="onSearch" />
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading">
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column prop="userName" label="操作人" width="100" />
        <el-table-column label="模块" width="90">
  		<template #default="{ row }">
   			 {{ formatAuditModule(row.module) }}
 	 	</template>
	</el-table-column>
        <el-table-column  />
	<el-table-column prop="action" label="动作" min-width="170">
  		<template #default="{ row }">
   		 {{ formatAuditAction(row.action) }}
 		 </template>
	</el-table-column>
        <el-table-column prop="projectName" label="项目" min-width="150" show-overflow-tooltip />
        <el-table-column prop="detail" label="详情" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP" width="130" />
      </el-table>

      <el-pagination style="margin-top: 12px; justify-content: flex-end" layout="total, prev, pager, next, sizes"
        :total="total" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>
  </div>
</template>
