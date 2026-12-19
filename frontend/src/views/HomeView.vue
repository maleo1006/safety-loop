<script setup lang="ts">
/**
 * 根路径落地页：按登录态分流到平台管理端 / 项目工作区 / 登录页。
 * 必须是真实组件而不是 redirect——否则 `/` 会和兜底路由互相重定向成死循环（白屏）。
 */
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { redirectTarget } from '@/router'

const router = useRouter()
const userStore = useUserStore()

onMounted(async () => {
  if (!userStore.isLoggedIn) {
    router.replace('/login')
    return
  }
  if (!userStore.loaded) {
    try {
      await userStore.fetchMe()
    } catch {
      userStore.reset()
      router.replace('/login')
      return
    }
  }
  router.replace(redirectTarget())
})
</script>

<template>
  <div class="home-loading" v-loading="true" element-loading-text="正在进入工作区…" />
</template>

<style scoped>
.home-loading {
  height: 100vh;
  background: #f0f2f5;
}
</style>
