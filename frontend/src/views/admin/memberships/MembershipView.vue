<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminProjects } from '@/api/admin-project'
import { adminUsers } from '@/api/admin-user'
import { listMembers, addMember, changeMemberRole, removeMember, listTeams } from '@/api/admin-membership'
import type { ProjectVO, ProjectMemberVO, ProjectTeamVO, AdminUserVO } from '@/types/project'

/**
 * 项目成员分配（前端方案 §5.5）：**平台管理员统一维护成员关系**，项目经理不管成员。
 * 生命周期：加入 → 在岗 → 离场 → 重新加入（激活原记录）。
 */
const projects = ref<ProjectVO[]>([])
const selectedProjectId = ref<string>('')
const members = ref<ProjectMemberVO[]>([])
const teams = ref<ProjectTeamVO[]>([])
const users = ref<AdminUserVO[]>([])
const loading = ref(false)

onMounted(async () => {
  const resp = await adminProjects({ pageNum: 1, pageSize: 100 })
  projects.value = resp.data.list
  const first = resp.data.list[0]
  if (first) {
    selectedProjectId.value = first.id
  }
})

watch(selectedProjectId, () => loadAll())

async function loadAll() {
  if (!selectedProjectId.value) return
  loading.value = true
  try {
    const [m, t, u] = await Promise.all([
      listMembers(selectedProjectId.value),
      listTeams(selectedProjectId.value),
      adminUsers({ pageNum: 1, pageSize: 20, status: 1 }),
    ])
    members.value = m.data
    teams.value = t.data
    // 可加入的用户 = 启用账号；已是成员的标记（离场用户重新加入 = 激活）
    const memberIds = new Set(members.value.map((x) => x.userId))
    users.value = u.data.list.filter((x) => !memberIds.has(x.id))
  } finally {
    loading.value = false
  }
}

const currentProject = computed(() => projects.value.find((p) => p.id === selectedProjectId.value))

// ==================== 加入成员 ====================
const addDialog = ref(false)
const addForm = reactive({ userId: '', roleCode: 'SAFETY', teamId: '' as string | null })

function openAdd() {
  Object.assign(addForm, { userId: '', roleCode: 'SAFETY', teamId: null })
  addDialog.value = true
}

async function onAdd() {
  if (!addForm.userId) {
    ElMessage.warning('请选择用户')
    return
  }
  if (addForm.roleCode === 'TEAM_LEADER' && !addForm.teamId) {
    ElMessage.warning('班组长必须指定所属班组')
    return
  }
  await addMember(selectedProjectId.value, {
    userId: addForm.userId,
    roleCode: addForm.roleCode,
    teamId: addForm.roleCode === 'TEAM_LEADER' ? addForm.teamId : null,
  })
  ElMessage.success('成员已加入')
  addDialog.value = false
  loadAll()
}

// ==================== 调整角色 ====================
const roleDialog = ref(false)
const roleForm = reactive({ userId: '', realName: '', roleCode: '', teamId: null as string | null })

function openRole(row: ProjectMemberVO) {
  Object.assign(roleForm, { userId: row.userId, realName: row.realName, roleCode: row.roleCode, teamId: row.teamId })
  roleDialog.value = true
}

async function onSaveRole() {
  await changeMemberRole(selectedProjectId.value, roleForm.userId, {
    roleCode: roleForm.roleCode,
    teamId: roleForm.roleCode === 'TEAM_LEADER' ? roleForm.teamId : null,
  })
  ElMessage.success('角色已更新')
  roleDialog.value = false
  loadAll()
}

// ==================== 移出（离场） ====================
async function onRemove(row: ProjectMemberVO) {
  await ElMessageBox.confirm(
    `确认将「${row.realName}」移出项目？\n成员将离场（保留历史记录），重新加入时会激活原记录。`,
    '移出项目', { type: 'warning' },
  )
  await removeMember(selectedProjectId.value, row.userId)
  ElMessage.success('成员已离场')
  loadAll()
}

function roleLabel(code: string) {
  switch (code) {
    case 'MANAGER': return '项目经理'
    case 'SAFETY': return '安全员'
    case 'TEAM_LEADER': return '班组负责人'
    case 'SUPERVISOR': return '监理'
    default: return code
  }
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <h2>项目成员分配</h2>
      <span class="sub">成员关系统一由平台管理员维护；项目经理聚焦项目业务</span>
      <div class="header-actions">
        <el-button type="primary" :disabled="!selectedProjectId" @click="openAdd">加入成员</el-button>
      </div>
    </div>

    <div class="page-card" style="margin-bottom: 16px">
      <div class="filter-bar">
        <span style="color: #909399">选择项目：</span>
        <el-select v-model="selectedProjectId" style="width: 320px" placeholder="选择要管理的项目">
          <el-option v-for="p in projects" :key="p.id" :value="p.id"
            :label="`${p.projectName}（${p.projectCode}）`" />
        </el-select>
        <span v-if="currentProject" style="color: #909399; font-size: 12px">
          项目经理：{{ currentProject.managerName }} · 班组 {{ teams.length }} 个
        </span>
      </div>
    </div>

    <div class="page-card" v-loading="loading">
      <el-table :data="members">
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="jobTitle" label="职务" width="150" show-overflow-tooltip />
        <el-table-column label="项目角色" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.roleCode === 'MANAGER' ? 'warning' : 'primary'">{{ row.roleName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="所属班组" width="120">
          <template #default="{ row }">
            {{ teams.find((t) => t.id === row.teamId)?.teamName ?? '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="joinedAt" label="加入时间" width="170" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.roleCode === 'MANAGER'" @click="openRole(row)">调整角色</el-button>
            <el-button link type="danger" :disabled="row.roleCode === 'MANAGER'" @click="onRemove(row)">移出</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="addDialog" title="加入成员" width="440px">
      <el-form label-width="90px">
        <el-form-item label="用户">
          <el-select v-model="addForm.userId" filterable style="width: 100%" placeholder="选择启用状态的账号">
            <el-option v-for="u in users" :key="u.id" :value="u.id" :label="`${u.realName}（${u.username}）`" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目角色">
          <el-select v-model="addForm.roleCode" style="width: 100%">
            <el-option label="安全员" value="SAFETY" />
            <el-option label="班组负责人" value="TEAM_LEADER" />
            <el-option label="监理" value="SUPERVISOR" />
            <el-option label="项目经理（在项目信息中更换）" value="MANAGER" disabled />
          </el-select>
        </el-form-item>
        <el-form-item v-if="addForm.roleCode === 'TEAM_LEADER'" label="所属班组">
          <el-select v-model="addForm.teamId" style="width: 100%" placeholder="选择班组">
            <el-option v-for="t in teams" :key="t.id" :value="t.id" :label="t.teamName" />
          </el-select>
        </el-form-item>
      </el-form>
      <div style="color: #909399; font-size: 12px; margin-top: -8px">
        曾离场的用户重新加入时，会激活原记录并覆盖角色与班组
      </div>
      <template #footer>
        <el-button @click="addDialog = false">取消</el-button>
        <el-button type="primary" @click="onAdd">加入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleDialog" :title="`调整 ${roleForm.realName} 的角色`" width="420px">
      <el-form label-width="90px">
        <el-form-item label="项目角色">
          <el-select v-model="roleForm.roleCode" style="width: 100%">
            <el-option v-for="r in ['SAFETY', 'TEAM_LEADER', 'SUPERVISOR']" :key="r" :value="r" :label="roleLabel(r)" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="roleForm.roleCode === 'TEAM_LEADER'" label="所属班组">
          <el-select v-model="roleForm.teamId" style="width: 100%" placeholder="班组负责人需一致">
            <el-option v-for="t in teams" :key="t.id" :value="t.id" :label="t.teamName" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialog = false">取消</el-button>
        <el-button type="primary" @click="onSaveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
