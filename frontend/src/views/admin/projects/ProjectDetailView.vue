<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { projectDetail, projectDashboard, projectMembers } from '@/api/project'
import { changeMemberRole, listTeams } from '@/api/admin-membership'
import { setUserStatus, resetPassword } from '@/api/admin-user'
import type { ProjectVO, ProjectMemberVO } from '@/types/project'
import type { ProjectDashboardVO } from '@/types/hazard'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

const projectId = computed(() => route.params.id as string)
const project = ref<ProjectVO | null>(null)
const members = ref<ProjectMemberVO[]>([])
const dashboard = ref<ProjectDashboardVO | null>(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const [p, m, d] = await Promise.all([
      projectDetail(projectId.value),
      projectMembers(projectId.value),
      projectDashboard(projectId.value),
    ])
    project.value = p.data
    members.value = m.data
    dashboard.value = d.data
  } finally {
    loading.value = false
  }
}
onMounted(load)

// ==================== 成员角色调整（平台管理员） ====================
const roleDialog = ref(false)
const roleForm = ref<{ userId: string; realName: string; roleCode: string; teamId: string | null }>({
  userId: '', realName: '', roleCode: '', teamId: null,
})
const teamOptions = ref<{ id: string; teamName: string }[]>([])

function openRole(row: ProjectMemberVO) {
  roleForm.value = { userId: row.userId, realName: row.realName, roleCode: row.roleCode, teamId: row.teamId }
  roleDialog.value = true
}

async function onSaveRole() {
  if (roleForm.value.roleCode === 'TEAM_LEADER' && !roleForm.value.teamId) {
    ElMessage.warning('班组长必须指定班组')
    return
  }
  if (roleForm.value.roleCode !== 'TEAM_LEADER' && roleForm.value.teamId) {
    roleForm.value.teamId = null
  }
  await changeMemberRole(projectId.value, roleForm.value.userId, {
    roleCode: roleForm.value.roleCode,
    teamId: roleForm.value.teamId,
  })
  ElMessage.success('成员角色已更新')
  roleDialog.value = false
  load()
}

// ==================== 禁用/重置密码 ====================
async function onDisableMember(row: ProjectMemberVO) {
  await ElMessageBox.confirm(`确认禁用成员「${row.realName}」的账号？其所有登录会话将立即失效。`, '危险操作', { type: 'warning' })
  await setUserStatus(row.userId, 0)
  ElMessage.success('账号已禁用')
  load()
}

async function onResetPassword(row: ProjectMemberVO) {
  const { value } = await ElMessageBox.prompt(`为「${row.realName}」设置新密码（6-20 位）：`, '重置密码', {
    inputPattern: /^.{6,20}$/, inputErrorMessage: '密码长度 6-20 位',
  })
  await resetPassword(row.userId, value)
  ElMessage.success('密码已重置')
}

async function loadTeams() {
  const resp = await listTeams(projectId.value)
  teamOptions.value = resp.data.map((t) => ({ id: t.id, teamName: t.teamName }))
}

// ==================== 入口 ====================
function enterOversight() {
  // 只读监督视图：走项目工作区路由，平台管理员身份自动进入只读模式（无任何写操作按钮）
  router.push(`/project/${projectId.value}/dashboard`)
}
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <div>
        <el-button link @click="router.back()" style="margin-right: 8px"><el-icon><ArrowLeft /></el-icon></el-button>
        <h2 style="display: inline">{{ project?.projectName }}</h2>
        <span class="sub">{{ project?.projectCode }} · {{ project?.statusName }}</span>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="enterOversight">
          <el-icon style="margin-right: 4px"><View /></el-icon>进入只读监督视图
        </el-button>
      </div>
    </div>

    <div class="stat-grid" style="margin-bottom: 16px" v-if="dashboard">
      <div class="stat-card"><div class="label">隐患总数</div><div class="value">{{ dashboard.total }}</div></div>
      <div class="stat-card"><div class="label">待派发</div><div class="value warning">{{ dashboard.pendingDispatch }}</div></div>
      <div class="stat-card"><div class="label">整改中</div><div class="value primary">{{ dashboard.rectifying }}</div></div>
      <div class="stat-card"><div class="label">待复查</div><div class="value warning">{{ dashboard.pendingInspect }}</div></div>
      <div class="stat-card"><div class="label">已闭环</div><div class="value success">{{ dashboard.closed }}</div></div>
      <div class="stat-card"><div class="label">逾期未闭环</div><div class="value danger">{{ dashboard.overdue }}</div></div>
    </div>

    <div class="page-card">
      <div class="page-header" style="margin-bottom: 8px">
        <h2 style="font-size: 15px">项目信息</h2>
      </div>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="项目编号">{{ project?.projectCode }}</el-descriptions-item>
        <el-descriptions-item label="项目经理">{{ project?.managerName }}</el-descriptions-item>
        <el-descriptions-item label="参建单位">{{ project?.constructionUnit || '-' }}</el-descriptions-item>
        <el-descriptions-item label="地址">{{ project?.address || '-' }}</el-descriptions-item>
        <el-descriptions-item label="工期">{{ project?.startDate || '?' }} ~ {{ project?.endDate || '?' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ project?.statusName }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <div class="page-header" style="margin-bottom: 8px">
        <h2 style="font-size: 15px">项目成员</h2>
        <span class="sub">成员分配入口在「项目成员分配」页</span>
        <div class="header-actions">
          <el-button type="primary" link @click="router.push('/admin/memberships')">去分配成员 →</el-button>
        </div>
      </div>
      <el-table :data="members">
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="jobTitle" label="职务" width="140" />
        <el-table-column prop="roleName" label="项目角色" width="110" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="joinedAt" label="加入时间" width="170" />
        <el-table-column label="操作" min-width="220">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRole(row); loadTeams()">调整角色</el-button>
            <el-button link type="warning" @click="onResetPassword(row)">重置密码</el-button>
            <el-button link type="danger" @click="onDisableMember(row)">禁用账号</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="roleDialog" :title="`调整 ${roleForm.realName} 的角色`" width="420px">
      <el-form label-width="90px">
        <el-form-item label="项目角色">
          <el-select v-model="roleForm.roleCode" style="width: 100%">
            <el-option label="项目经理（请从项目信息处更换）" value="MANAGER" disabled />
            <el-option label="安全员" value="SAFETY" />
            <el-option label="班组负责人" value="TEAM_LEADER" />
            <el-option label="监理" value="SUPERVISOR" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="roleForm.roleCode === 'TEAM_LEADER'" label="所属班组">
          <el-select v-model="roleForm.teamId" style="width: 100%" placeholder="选择班组（负责人需一致）">
            <el-option v-for="t in teamOptions" :key="t.id" :value="t.id" :label="t.teamName" />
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
