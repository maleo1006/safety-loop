<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listTeams, createTeam, updateTeam, deleteTeam } from '@/api/admin-membership'
import { projectMembers } from '@/api/project'
import type { ProjectTeamVO, ProjectMemberVO } from '@/types/project'
import { usePermissionStore } from '@/stores/permission'

/**
 * 班组管理：MANAGER 增删改；其他角色查看。
 * 班组负责人必须是本项目在岗班组长成员，换人自动迁移归属（一人一班）。
 */
const route = useRoute()
const permission = usePermissionStore()
const projectId = computed(() => route.params.projectId as string)

const teams = ref<ProjectTeamVO[]>([])
const members = ref<ProjectMemberVO[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    // 班组与成员列表都是业务读接口：成员/平台管理员都可读（后端 requireReadAccess）
    const [t, m] = await Promise.all([
      listTeams(projectId.value),
      projectMembers(projectId.value),
    ])
    teams.value = t.data
    members.value = m.data
  } finally {
    loading.value = false
  }
}
onMounted(load)

const leaderCandidates = computed(() => members.value.filter((m) => m.roleCode === 'TEAM_LEADER'))

// ==================== 新建/编辑 ====================
const dialog = ref(false)
const saving = ref(false)
const form = reactive({ id: '', teamName: '', leaderUserId: '' as string | null, phone: '' })

function openCreate() {
  Object.assign(form, { id: '', teamName: '', leaderUserId: null, phone: '' })
  dialog.value = true
}

function openEdit(row: ProjectTeamVO) {
  Object.assign(form, {
    id: row.id, teamName: row.teamName,
    leaderUserId: row.leaderUserId, phone: row.phone ?? '',
  })
  dialog.value = true
}

async function onSave() {
  if (!form.teamName.trim()) {
    ElMessage.warning('请填写班组名称')
    return
  }
  saving.value = true
  try {
    const data = {
      teamName: form.teamName,
      leaderUserId: form.leaderUserId || undefined,
      phone: form.phone || undefined,
    }
    if (form.id) {
      await updateTeam(projectId.value, form.id, data)
      ElMessage.success('班组已更新')
    } else {
      await createTeam(projectId.value, data)
      ElMessage.success('班组已创建')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDelete(row: ProjectTeamVO) {
  await ElMessageBox.confirm(
    `确认删除「${row.teamName}」？\n班组下有未闭环隐患或仍有成员归属时将被拒绝。`,
    '删除班组', { type: 'warning' },
  )
  await deleteTeam(projectId.value, row.id)
  ElMessage.success('已删除')
  load()
}

function memberCount(teamId: string): number {
  return members.value.filter((m) => m.teamId === teamId && m.roleCode === 'TEAM_LEADER').length
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>班组管理</h2>
      <span class="sub">
        {{ permission.canManageTeam ? '班组业务信息（成员关系由平台管理员分配）' : '查看班组信息' }}
      </span>
      <div class="header-actions">
        <el-button v-if="permission.canManageTeam" type="primary" @click="openCreate">新建班组</el-button>
      </div>
    </div>

    <div class="page-card">
      <el-table :data="teams" v-loading="loading">
        <el-table-column prop="teamName" label="班组名称" min-width="160" />
        <el-table-column prop="leaderName" label="负责人" width="110">
          <template #default="{ row }">
            <span v-if="row.leaderName">{{ row.leaderName }}</span>
            <el-tag v-else type="danger" size="small">未指定</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140" />
        <el-table-column label="班组成员" width="100">
          <template #default="{ row }">{{ memberCount(row.id) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right" v-if="permission.canManageTeam">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="color: #909399; font-size: 12px; margin-top: 8px">
        班组负责人须先由平台管理员以「班组负责人」角色加入项目（项目成员分配页）
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑班组' : '新建班组'" width="440px">
      <el-form label-width="90px">
        <el-form-item label="班组名称" required>
          <el-input v-model="form.teamName" maxlength="64" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-select v-model="form.leaderUserId" clearable filterable style="width: 100%"
            placeholder="必须是本项目在岗的班组长成员">
            <el-option v-for="m in leaderCandidates" :key="m.userId" :value="m.userId"
              :label="`${m.realName}（${members.find((x) => x.teamId === m.teamId)?.roleName ?? ''}）`" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.phone" maxlength="20" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
