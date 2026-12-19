/**
 * 菜单/入口权限（前端方案 §3/§6.3）。
 *
 * ⚠️ 前端权限只做"体验控制"（不显示没权的菜单/按钮），真正的鉴权在后端。
 * 按钮级显隐优先用后端返回的 hazard.actions；菜单级用这里的 canXxx。
 */
import { defineStore } from 'pinia'
import { computed } from 'vue'
import { useUserStore } from './user'
import { useProjectStore } from './project'

export const usePermissionStore = defineStore('permission', () => {
  const userStore = useUserStore()
  const projectStore = useProjectStore()

  const role = computed(() => projectStore.currentRole)
  const isTeamLeader = computed(() => role.value === 'TEAM_LEADER')

  /** 班组长不能上报隐患（§3.5）；平台管理员也不能（只读监督） */
  const canReportHazard = computed(() =>
    !projectStore.readonly && ['MANAGER', 'SAFETY', 'SUPERVISOR'].includes(role.value ?? ''),
  )

  /** 派发：MANAGER/SAFETY；监理不派发（已确认矩阵） */
  const canDispatch = computed(() =>
    !projectStore.readonly && ['MANAGER', 'SAFETY'].includes(role.value ?? ''),
  )

  /** 复查：MANAGER/SAFETY/SUPERVISOR */
  const canInspect = computed(() =>
    !projectStore.readonly && ['MANAGER', 'SAFETY', 'SUPERVISOR'].includes(role.value ?? ''),
  )

  /** 班组管理（增删改）：MANAGER；其他角色查看 */
  const canManageTeam = computed(() => !projectStore.readonly && role.value === 'MANAGER')

  /** 统计/导出：除班组长外 */
  const canExport = computed(() => !projectStore.readonly && role.value !== 'TEAM_LEADER' && !!role.value)

  /** 项目工作台菜单按角色裁剪 */
  const projectMenus = computed(() => {
    if (projectStore.readonly) {
      // 平台管理员只读监督视图：看得见数据，看不见上报/派发/复查入口
      return ['dashboard', 'hazards', 'teams', 'statistics']
    }
    if (isTeamLeader.value) {
      return ['dashboard', 'hazards', 'rectifications', 'teams', 'statistics']
    }
    return ['dashboard', 'hazards', 'hazards-create', 'rectifications', 'reviews', 'teams', 'statistics']
  })

  /** 项目成员管理入口只有平台管理员有（项目经理不管成员，v1.2 模型） */
  const canManageMembership = computed(() => userStore.isPlatformAdmin)

  return {
    role, isTeamLeader, readonly: projectStore.readonly,
    canReportHazard, canDispatch, canInspect, canManageTeam, canExport, canManageMembership,
    projectMenus,
  }
})
