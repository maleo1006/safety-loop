<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminProjects, createProject, updateProject, type AdminProjectQuery } from '@/api/admin-project'
import { adminUsers } from '@/api/admin-user'
import type { ProjectVO, AdminUserVO } from '@/types/project'

const router = useRouter()
const list = ref<ProjectVO[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive<AdminProjectQuery>({ pageNum: 1, pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const resp = await adminProjects(query)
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

// ==================== 创建 / 编辑 ====================
interface FormState {
  id?: string
  projectCode: string
  projectName: string
  managerUserId: string
  address: string
  constructionUnit: string
  dateRange: [string, string] | null
  status: number
}

const dialog = ref(false)
const saving = ref(false)
const managerOptions = ref<AdminUserVO[]>([])
const form = reactive<FormState>({ projectCode: '', projectName: '', managerUserId: '', address: '', constructionUnit: '', dateRange: null, status: 1 })

async function loadManagers() {
  const resp = await adminUsers({ pageNum: 1, pageSize: 100, status: 1 })
  managerOptions.value = resp.data.list
}

function openCreate() {
  Object.assign(form, { id: undefined, projectCode: '', projectName: '', managerUserId: '', address: '', constructionUnit: '', dateRange: null, status: 1 })
  dialog.value = true
  loadManagers()
}

function openEdit(row: ProjectVO) {
  Object.assign(form, {
    id: row.id,
    projectCode: row.projectCode,
    projectName: row.projectName,
    managerUserId: row.managerUserId ?? '',
    address: row.address ?? '',
    constructionUnit: row.constructionUnit ?? '',
    dateRange: row.startDate && row.endDate ? [row.startDate, row.endDate] : null,
    status: row.status,
  })
  dialog.value = true
  loadManagers()
}

async function onSave() {
  if (!form.projectName.trim() || !form.managerUserId) {
    ElMessage.warning('请填写项目名称和项目经理')
    return
  }
  if (!form.id && !form.projectCode.trim()) {
    ElMessage.warning('请填写项目编号')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await updateProject(form.id, {
        projectName: form.projectName,
        address: form.address || undefined,
        constructionUnit: form.constructionUnit || undefined,
        managerUserId: form.managerUserId,
        startDate: form.dateRange?.[0],
        endDate: form.dateRange?.[1],
        status: form.status,
      })
      ElMessage.success('项目已更新')
    } else {
      await createProject({
        projectCode: form.projectCode,
        projectName: form.projectName,
        managerUserId: form.managerUserId,
        address: form.address || undefined,
        constructionUnit: form.constructionUnit || undefined,
        startDate: form.dateRange?.[0],
        endDate: form.dateRange?.[1],
      })
      ElMessage.success('项目已创建，项目经理已自动加入项目')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onToggleStatus(row: ProjectVO) {
  const toStatus = row.status === 2 ? 1 : 2
  const label = toStatus === 1 ? '恢复在建' : '停工'
  await ElMessageBox.confirm(`确认将「${row.projectName}」${label}？`, '确认操作', { type: 'warning' })
  await updateProject(row.id, { status: toStatus })
  ElMessage.success(`已${label}`)
  load()
}

function statusTag(s: number) {
  return s === 1 ? 'success' : s === 2 ? 'warning' : 'info'
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>项目管理</h2>
      <span class="sub">创建、编辑、启停项目；更换项目经理</span>
      <div class="header-actions">
        <el-button type="primary" @click="openCreate">新建项目</el-button>
      </div>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="项目编号 / 名称" clearable style="width: 220px"
          @keyup.enter="onSearch" @clear="onSearch" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px" @change="onSearch">
          <el-option label="在建" :value="1" />
          <el-option label="停工" :value="2" />
          <el-option label="竣工" :value="3" />
        </el-select>
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading">
        <el-table-column prop="projectCode" label="编号" width="90" />
        <el-table-column prop="projectName" label="项目名称" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" @click="router.push(`/admin/projects/${row.id}`)">{{ row.projectName }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="managerName" label="项目经理" width="100" />
        <el-table-column prop="constructionUnit" label="参建单位" min-width="150" show-overflow-tooltip />
        <el-table-column label="工期" width="200">
          <template #default="{ row }">{{ row.startDate || '?' }} ~ {{ row.endDate || '?' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ row.statusName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/admin/projects/${row.id}`)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 1 || row.status === 2" link :type="row.status === 1 ? 'danger' : 'success'"
              @click="onToggleStatus(row)">{{ row.status === 1 ? '停工' : '恢复' }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top: 12px; justify-content: flex-end" layout="total, prev, pager, next, sizes"
        :total="total" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑项目' : '新建项目'" width="560px">
      <el-form label-width="100px">
        <el-form-item label="项目编号" required>
          <el-input v-model="form.projectCode" :disabled="!!form.id" placeholder="如 CE01（隐患单号前缀，创建后不可改）" />
        </el-form-item>
        <el-form-item label="项目名称" required>
          <el-input v-model="form.projectName" />
        </el-form-item>
        <el-form-item label="项目经理" required>
          <el-select v-model="form.managerUserId" filterable style="width: 100%"
            :placeholder="form.id ? '更换项目经理（老经理将离场）' : '选择项目经理'">
            <el-option v-for="u in managerOptions" :key="u.id" :value="u.id"
              :label="`${u.realName}（${u.username}）`" />
          </el-select>
        </el-form-item>
        <el-form-item label="参建单位">
          <el-input v-model="form.constructionUnit" />
        </el-form-item>
        <el-form-item label="项目地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="工期">
          <el-date-picker v-model="form.dateRange" type="daterange" value-format="YYYY-MM-DD"
            start-placeholder="开工日期" end-placeholder="竣工日期" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="form.id" label="项目状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">在建</el-radio>
            <el-radio :value="2">停工</el-radio>
            <el-radio :value="3">竣工</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
