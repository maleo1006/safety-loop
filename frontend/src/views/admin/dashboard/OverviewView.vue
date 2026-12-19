<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminOverview } from '@/api/admin-project'
import type { OverviewVO } from '@/types/hazard'
import {
  formatAuditModule,
  formatAuditAction
} from '@/utils/auditFormatter'

const router = useRouter()
const data = ref<OverviewVO | null>(null)
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const resp = await adminOverview()
    data.value = resp.data
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2>平台总览</h2>
      <span class="sub">项目与用户台账 · 最近平台操作</span>
    </div>

    <div class="page-card">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="label">项目总数</div>
          <div class="value primary">{{ data?.projects.total ?? '-' }}</div>
        </div>
        <div class="stat-card">
          <div class="label">在建项目</div>
          <div class="value success">{{ data?.projects.byStatus?.['在建'] ?? 0 }}</div>
        </div>
        <div class="stat-card">
          <div class="label">停工项目</div>
          <div class="value warning">{{ data?.projects.byStatus?.['停工'] ?? 0 }}</div>
        </div>
        <div class="stat-card">
          <div class="label">用户总数</div>
          <div class="value">{{ data?.users.total ?? '-' }}</div>
        </div>
        <div class="stat-card">
          <div class="label">启用用户</div>
          <div class="value success">{{ data?.users.enabled ?? 0 }}</div>
        </div>
        <div class="stat-card">
          <div class="label">禁用用户</div>
          <div class="value danger">{{ data?.users.disabled ?? 0 }}</div>
        </div>
        <div class="stat-card">
          <div class="label">平台管理员</div>
          <div class="value primary">{{ data?.users.platformAdminCount ?? 0 }}</div>
        </div>
      </div>
    </div>

    <div class="page-card">
      <div class="page-header" style="margin-bottom: 8px">
        <h2 style="font-size: 15px">最近平台操作</h2>
      </div>
      <el-table :data="data?.recentAudits ?? []" size="default">
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column prop="userName" label="操作人" width="110" />
	<el-table-column prop="module" label="模块" width="90">
  		<template #default="{ row }">
   			 {{ formatAuditModule(row.module) }}
 	 	</template>
	</el-table-column>
        <el-table-column  />
	<el-table-column prop="action" label="动作" min-width="160">
  		<template #default="{ row }">
   		 {{ formatAuditAction(row.action) }}
 		 </template>
	</el-table-column>

        <el-table-column prop="projectName" label="项目" min-width="140" />
      </el-table>
      <div style="margin-top: 12px">
        <el-button type="primary" link @click="router.push('/admin/audit')">查看全部审计日志 →</el-button>
      </div>
    </div>
  </div>
</template>
