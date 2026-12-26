import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useProjectStore } from '@/stores/project'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/HomeView.vue'),
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { public: true },
  },
  {
    path: '/no-project',
    name: 'no-project',
    component: () => import('@/views/login/NoProjectView.vue'),
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { admin: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/dashboard/OverviewView.vue') },
      { path: 'projects', name: 'admin-projects', component: () => import('@/views/admin/projects/ProjectListView.vue') },
      { path: 'projects/:id', name: 'admin-project-detail', component: () => import('@/views/admin/projects/ProjectDetailView.vue') },
      { path: 'users', name: 'admin-users', component: () => import('@/views/admin/users/UserListView.vue') },
      { path: 'memberships', name: 'admin-memberships', component: () => import('@/views/admin/memberships/MembershipView.vue') },
      { path: 'audit', name: 'admin-audit', component: () => import('@/views/admin/audit/AuditView.vue') },
    ],
  },
  {
    path: '/project/:projectId',
    component: () => import('@/layouts/ProjectLayout.vue'),
    children: [
      { path: 'notifications', name: 'project-notifications', component: () => import('@/views/project/notifications/NotificationCenterView.vue') },
      { path: '', redirect: (to) => `/project/${to.params.projectId}/dashboard` },
      { path: 'dashboard', name: 'project-dashboard', component: () => import('@/views/project/dashboard/DashboardView.vue') },
      { path: 'hazards', name: 'project-hazards', component: () => import('@/views/project/hazards/HazardListView.vue') },
      { path: 'hazards/create', name: 'hazard-create', component: () => import('@/views/project/hazards/HazardCreateView.vue'), meta: { requireReport: true } },
      { path: 'hazards/:hazardId', name: 'hazard-detail', component: () => import('@/views/project/hazards/HazardDetailView.vue') },
      { path: 'rectifications', name: 'project-rectifications', component: () => import('@/views/project/hazards/RectificationsView.vue') },
      { path: 'reviews', name: 'project-reviews', component: () => import('@/views/project/hazards/ReviewsView.vue') },
      { path: 'teams', name: 'project-teams', component: () => import('@/views/project/teams/TeamListView.vue') },
      { path: 'statistics', name: 'project-statistics', component: () => import('@/views/project/statistics/StatsView.vue') },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

/** 登录后落点：平台管理员 → /admin；有项目的用户 → 第一个项目工作台；否则提示页 */
export function redirectTarget(): string {
  const userStore = useUserStore()
  if (!userStore.isLoggedIn) {
    return '/login'
  }
  if (userStore.isPlatformAdmin) return '/admin/dashboard'
  const first = userStore.projects[0]
  return first ? `/project/${first.projectId}/dashboard` : '/no-project'
}

router.beforeEach(async (to) => {
  console.log('[Router Debug]', {
  path: to.fullPath,
  name: to.name,
  matched: to.matched.map(r => r.path),
  redirectedFrom: to.redirectedFrom?.fullPath
})
  const userStore = useUserStore()
  const projectStore = useProjectStore()

  if (to.meta.public) {
    if (to.path === '/login' && userStore.isLoggedIn) {
      return redirectTarget()
    }
    return true
  }

  if (!userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  // 刷新页面：重新拉 /me（不信任缓存里的旧角色，前端方案 §6.2）
  if (!userStore.loaded) {
    try {
      await userStore.fetchMe()
    } catch {
      userStore.reset()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (to.meta.admin && !userStore.isPlatformAdmin) {
    return redirectTarget()
  }

  if (to.path.startsWith('/project/')) {
    const projectId = to.params.projectId as string
    const role = userStore.roleIn(projectId)
    if (!role && !userStore.isPlatformAdmin) {
      return '/no-project'
    }
    const known = userStore.projects.find((p) => p.projectId === projectId)
    projectStore.setProject(projectId, known?.projectName ?? '项目')
    if (to.meta.requireReport) {
      // 上报入口守卫（班组长/平台管理员禁止；后端还有一道）
      const projectRole = userStore.roleIn(projectId)
      if (!['MANAGER', 'SAFETY', 'SUPERVISOR'].includes(projectRole ?? '')) {
        return `/project/${projectId}/hazards`
      }
    }
  } else {
    projectStore.clear()
  }

  return true
})

export default router
