/**
 * 当前项目 store：工作区上下文（/project/:projectId/**）。
 * currentRole 由 /me 计算，不单独请求；平台管理员走"只读监督"模式。
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { useUserStore } from './user'

export const useProjectStore = defineStore('project', () => {
  const userStore = useUserStore()

  const currentProjectId = ref<string | null>(null)
  const currentProjectName = ref<string | null>(null)

  /** 平台管理员的只读监督模式：隐藏一切写操作（后端 actions=[] 双保险） */
  const readonly = computed(() => userStore.isPlatformAdmin && userStore.roleIn(currentProjectId.value ?? '') === null)

  const currentRole = computed(() => userStore.roleIn(currentProjectId.value ?? ''))

  const currentRoleName = computed(() => {
    if (readonly.value) return '平台管理员（只读监督）'
    switch (currentRole.value) {
      case 'MANAGER': return '项目经理'
      case 'SAFETY': return '安全员'
      case 'TEAM_LEADER': return '班组负责人'
      case 'SUPERVISOR': return '监理'
      default: return ''
    }
  })

  function setProject(projectId: string, projectName: string) {
    currentProjectId.value = projectId
    currentProjectName.value = projectName
  }

  function clear() {
    currentProjectId.value = null
    currentProjectName.value = null
  }

  return {
    currentProjectId, currentProjectName,
    readonly, currentRole, currentRoleName,
    setProject, clear,
  }
})
