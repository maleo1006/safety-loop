<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const collapsed = ref(false)

const active = computed(() => {
  const path = route.path
  if (path.startsWith('/admin/projects/') && route.params.id) return '/admin/projects'
  if (path.startsWith('/admin/projects')) return '/admin/projects'
  if (path.startsWith('/admin/users')) return '/admin/users'
  if (path.startsWith('/admin/memberships')) return '/admin/memberships'
  if (path.startsWith('/admin/audit')) return '/admin/audit'
  return '/admin/dashboard'
})

const menus = [
  { path: '/admin/dashboard', title: '平台总览', icon: 'Odometer' },
  { path: '/admin/projects', title: '项目管理', icon: 'Files' },
  { path: '/admin/users', title: '用户管理', icon: 'User' },
  { path: '/admin/memberships', title: '项目成员分配', icon: 'Connection' },
  { path: '/admin/audit', title: '平台审计', icon: 'Document' },
]

async function onLogout() {
  await userStore.logoutAction()
  router.push('/login')
}
</script>

<template>
  <div class="layout-root">
    <aside class="layout-aside" :class="{ collapsed }">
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
          <el-icon style="cursor: pointer" @click="collapsed = !collapsed">
            <Expand v-if="collapsed" />
            <Fold v-else />
          </el-icon>
          <span style="font-weight: 600">平台管理</span>
        </div>
        <el-dropdown @command="onLogout">
          <span style="cursor: pointer; display: flex; align-items: center; gap: 6px">
            <el-avatar :size="28" style="background: #409eff">{{ (userStore.user?.realName ?? '?')[0] }}</el-avatar>
            {{ userStore.user?.realName }}
            <span class="readonly-badge" style="margin-left: 4px">平台管理员</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <main class="layout-body">
        <router-view />
      </main>
    </div>
  </div>
</template>
