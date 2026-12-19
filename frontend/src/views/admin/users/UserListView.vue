<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminUsers, createUser, updateUser, setUserStatus, resetPassword, type UserQuery } from '@/api/admin-user'
import type { AdminUserVO } from '@/types/project'

const list = ref<AdminUserVO[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive<UserQuery>({ pageNum: 1, pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const resp = await adminUsers(query)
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

// ==================== 创建/编辑 ====================
const dialog = ref(false)
const saving = ref(false)
const form = reactive({
  id: '' as string,
  username: '',
  password: '',
  realName: '',
  phone: '',
  jobTitle: '',
  platformAdmin: 0,
})

function openCreate() {
  Object.assign(form, { id: '', username: '', password: '', realName: '', phone: '', jobTitle: '', platformAdmin: 0 })
  dialog.value = true
}

function openEdit(row: AdminUserVO) {
  Object.assign(form, {
    id: row.id, username: row.username, password: '',
    realName: row.realName, phone: row.phone ?? '', jobTitle: row.jobTitle ?? '',
    platformAdmin: row.platformAdmin,
  })
  dialog.value = true
}

async function onSave() {
  if (!form.id) {
    if (!/^[a-zA-Z0-9_]{3,32}$/.test(form.username)) {
      ElMessage.warning('用户名 3-32 位，仅字母/数字/下划线')
      return
    }
    if (form.password.length < 6 || form.password.length > 20) {
      ElMessage.warning('密码 6-20 位')
      return
    }
  }
  if (!form.realName.trim()) {
    ElMessage.warning('请填写姓名')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await updateUser(form.id, {
        realName: form.realName,
        phone: form.phone || undefined,
        jobTitle: form.jobTitle || undefined,
        platformAdmin: form.platformAdmin,
      })
      ElMessage.success('用户已更新')
    } else {
      await createUser({
        username: form.username,
        password: form.password,
        realName: form.realName,
        phone: form.phone || undefined,
        jobTitle: form.jobTitle || undefined,
        platformAdmin: form.platformAdmin,
      })
      ElMessage.success('用户已创建')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onToggleStatus(row: AdminUserVO) {
  if (row.status === 0) {
    await setUserStatus(row.id, 1)
    ElMessage.success('已启用')
  } else {
    await ElMessageBox.confirm(
      `确认禁用「${row.realName}」？该用户的所有登录会话将立即失效。`,
      '危险操作', { type: 'warning' },
    )
    await setUserStatus(row.id, 0)
    ElMessage.success('已禁用（其所有 token 立即失效）')
  }
  load()
}

async function onReset(row: AdminUserVO) {
  const { value } = await ElMessageBox.prompt(`为「${row.realName}」设置新密码（6-20 位）：`, '重置密码', {
    inputPattern: /^.{6,20}$/, inputErrorMessage: '密码长度 6-20 位',
  })
  await resetPassword(row.id, value)
  ElMessage.success('密码已重置')
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>用户管理</h2>
      <span class="sub">平台账号创建、启停、重置密码</span>
      <div class="header-actions">
        <el-button type="primary" @click="openCreate">新建用户</el-button>
      </div>
    </div>

    <div class="page-card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="用户名 / 姓名 / 手机号" clearable style="width: 240px"
          @keyup.enter="onSearch" @clear="onSearch" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px" @change="onSearch">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-select v-model="query.platformAdmin" placeholder="身份" clearable style="width: 130px" @change="onSearch">
          <el-option label="平台管理员" :value="1" />
          <el-option label="普通用户" :value="0" />
        </el-select>
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading">
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="jobTitle" label="职务" min-width="130" show-overflow-tooltip />
        <el-table-column label="身份" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.platformAdmin === 1" type="warning" size="small">平台管理员</el-tag>
            <el-tag v-else type="info" size="small">普通用户</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="onReset(row)">重置密码</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="onToggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top: 12px; justify-content: flex-end" layout="total, prev, pager, next, sizes"
        :total="total" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
        @current-change="load" @size-change="onSearch" />
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑用户' : '新建用户'" width="480px">
      <el-form label-width="100px">
        <el-form-item label="用户名" required>
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="登录名（创建后不可改）" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" required>
          <el-input v-model="form.password" placeholder="6-20 位" show-password />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="职务">
          <el-input v-model="form.jobTitle" placeholder="如：安全员 / 班组长" />
        </el-form-item>
        <el-form-item label="平台管理员">
          <el-switch v-model="form.platformAdmin" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
