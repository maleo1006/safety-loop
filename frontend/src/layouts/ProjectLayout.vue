<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useProjectStore } from '@/stores/project'
import { usePermissionStore } from '@/stores/permission'
import NotificationBell from '@/components/NotificationBell.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const projectStore = useProjectStore()
const permission = usePermissionStore()

const projectId = computed(() => route.params.projectId as string)

const active = computed(() => {
  const path = route.path
  if (path.includes('/notifications')) return `/project/${projectId.value}/notifications`
  if (path.endsWith('/hazards/create')) return `/project/${projectId.value}/hazards`
  if (path.includes('/hazards/')) return `/project/${projectId.value}/hazards`
  if (path.includes('/rectifications')) return `/project/${projectId.value}/rectifications`
  if (path.includes('/reviews')) return `/project/${projectId.value}/reviews`
  if (path.includes('/teams')) return `/project/${projectId.value}/teams`
  if (path.includes('/statistics')) return `/project/${projectId.value}/statistics`
  return `/project/${projectId.value}/dashboard`
})

/** 菜单按角色裁剪（前端方案 §4.3：班组长无上报入口；管理员只读监督） */
const menus = computed(() => {
  const base = `/project/${projectId.value}`
  const show = permission.projectMenus
  const list: { path: string; title: string; icon: string }[] = []
  if (show.includes('dashboard')) list.push({ path: `${base}/dashboard`, title: '项目工作台', icon: 'Odometer' })
  if (show.includes('hazards')) list.push({ path: `${base}/hazards`, title: '隐患管理', icon: 'WarningFilled' })
  if (show.includes('rectifications')) list.push({ path: `${base}/rectifications`, title: '整改任务', icon: 'SetUp' })
  if (show.includes('reviews')) list.push({ path: `${base}/reviews`, title: '复查管理', icon: 'CircleCheck' })
  if (show.includes('teams')) list.push({ path: `${base}/teams`, title: '班组管理', icon: 'User' })
  if (show.includes('statistics')) list.push({ path: `${base}/statistics`, title: '统计分析', icon: 'TrendCharts' })
  // 消息通知对所有项目成员开放；平台管理员为只读监督身份，不接收项目业务通知。
  if (!permission.readonly) {
    list.push({ path: `${base}/notifications`, title: '消息通知', icon: 'Bell' })
}
  return list
})

/** 平台管理员可从"我的项目"列表切换；普通用户只能在成员项目间切换 */
const switchableProjects = computed(() =>
  userStore.isPlatformAdmin ? userStore.projects : userStore.projects,
)

function onSwitchProject(id: string) {
  if (id !== projectId.value) {
    router.push(`/project/${id}/dashboard`)
  }
}

async function onLogout() {
  await userStore.logoutAction()
  router.push('/login')
}
</script>

<template>
  <div class="layout-root">
    <aside class="layout-aside">
      <div class="layout-brand">
        <span class="full">安巡 SafetyLoop</span>
        <span class="short">安巡</span>
      </div>
      <el-scrollbar class="layout-menu">
        <el-menu :default-active="active" router background-color="#001529" text-color="#a6adb4"
          active-text-color="#ffffff">
          <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.title }}</span>
          </el-menu-item>
        </el-menu>
      </el-scrollbar>
    </aside>
    <div class="layout-main">
      <header class="layout-header">
        <div class="layout-header-left">
          <el-dropdown @command="onSwitchProject">
            <span style="cursor: pointer; display: flex; align-items: center; gap: 6px; font-weight: 600">
              <el-icon><Folder /></el-icon>
              {{ projectStore.currentProjectName }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-for="p in switchableProjects" :key="p.projectId" :command="p.projectId">
                  {{ p.projectName }}
                  <span style="color: #909399; margin-left: 8px; font-size: 12px">{{ p.roleName }}</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <span v-if="projectStore.readonly" class="readonly-badge">
            <el-icon><View /></el-icon> 只读监督
          </span>
          <span v-else-if="projectStore.currentRoleName" style="color: #909399; font-size: 12px">
            我的角色：{{ projectStore.currentRoleName }}
          </span>
        </div>
        <div class="layout-header-right">
          <NotificationBell
            v-if="!permission.readonly"
            :project-id="projectId"
          />

          <!-- 用户菜单 -->
          <el-dropdown @command="onLogout">
            <span style="cursor: pointer; display: flex; align-items: center; gap: 6px">
              <el-avatar :size="28" style="background: #67c23a">
                {{ (userStore.user?.realName ?? '?')[0] }}
              </el-avatar>
              {{ userStore.user?.realName }}
            </span>

            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="layout-body">
        <router-view />
      </main>
    </div>
  </div>
</template>
