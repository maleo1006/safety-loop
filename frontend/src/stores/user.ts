/**
 * 用户身份 store：token + /me 结果。
 * 刷新页面后路由守卫会重新调 /me（不信任前端缓存的旧角色，前端方案 §6.2）。
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as authApi from '@/api/auth'
import { getToken, setToken, clearToken } from '@/utils/token'
import type { MeVO, ProjectRole } from '@/types/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(getToken())
  const me = ref<MeVO | null>(null)
  const loaded = ref(false)

  const isLoggedIn = computed(() => !!token.value)
  const isPlatformAdmin = computed(() => me.value?.platformAdmin === true)
  const user = computed(() => me.value?.user)
  const projects = computed<ProjectRole[]>(() => me.value?.projects ?? [])

  async function loginAction(username: string, password: string) {
    const resp = await authApi.login(username, password)
    token.value = resp.data.token
    setToken(resp.data.token)
    await fetchMe()
  }

  async function fetchMe() {
    const resp = await authApi.me()
    me.value = resp.data
    loaded.value = true
  }

  /** 当前用户在某个项目里的角色（非成员/平台管理员视角返回 null） */
  function roleIn(projectId: string): string | null {
    const p = projects.value.find((x) => x.projectId === projectId)
    return p?.roleCode ?? null
  }

  function roleInOrAdmin(projectId: string): string | null | 'PLATFORM_ADMIN' {
    if (isPlatformAdmin.value && !projects.value.some((x) => x.projectId === projectId)) {
      return 'PLATFORM_ADMIN'
    }
    return roleIn(projectId)
  }

  async function logoutAction() {
    try {
      await authApi.logout()
    } catch {
      // 登出失败不阻塞本地清理
    }
    reset()
  }

  function reset() {
    token.value = null
    me.value = null
    loaded.value = false
    clearToken()
  }

  return {
    token, me, loaded,
    isLoggedIn, isPlatformAdmin, user, projects,
    loginAction, fetchMe, logoutAction, reset, roleIn, roleInOrAdmin,
  }
})
