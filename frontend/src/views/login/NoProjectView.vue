<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

function goAdmin() {
  router.push('/admin/dashboard')
}

async function onLogout() {
  await userStore.logoutAction()
  router.push('/login')
}
</script>

<template>
  <div class="login-page" style="background: #f0f2f5">
    <el-empty description="你还没有加入任何项目，请联系平台管理员分配项目成员关系">
      <el-button v-if="userStore.isPlatformAdmin" type="primary" @click="goAdmin">进入平台管理</el-button>
      <el-button @click="onLogout">退出登录</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.login-page { height: 100vh; display: flex; align-items: center; justify-content: center; }
</style>
