<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { redirectTarget } from '@/router'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const form = reactive({ username: '', password: '' })
const loading = ref(false)

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function onSubmit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await userStore.loginAction(form.username, form.password)
    ElMessage.success(`欢迎，${userStore.user?.realName}`)
    const redirect = (route.query.redirect as string) || redirectTarget()
    router.push(redirect)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <div class="logo">安巡</div>
        <h1>SafetyLoop 施工隐患闭环管理平台</h1>
        <p>隐患上报 · 派发整改 · 复查闭环 · 台账留痕</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="onSubmit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="'User'" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" show-password :prefix-icon="'Lock'" />
        </el-form-item>
        <el-button type="primary" style="width: 100%" :loading="loading" @click="onSubmit">
          登 录
        </el-button>
      </el-form>
      <div class="login-tip">
        演示账号：admin / safety01 / manager01 / leader01 / supervisor01，密码均为 123456
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    linear-gradient(rgba(12, 32, 55, 0.3), rgba(12, 32, 55, 0.3)),
    url('@/assets/images/login-bg.png') center / cover no-repeat;
}
.login-card {
  width: 400px;
  background: #fff;
  border-radius: 8px;
  padding: 40px 36px 28px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.login-brand { text-align: center; margin-bottom: 24px; }
.login-brand .logo {
  width: 56px; height: 56px; margin: 0 auto 12px; border-radius: 12px;
  background: #2563ab; color: #fff; font-size: 22px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.login-brand h1 { font-size: 16px; margin: 0 0 4px; }
.login-brand p { color: #909399; font-size: 12px; margin: 0; }
.login-tip { color: #c0c4cc; font-size: 12px; text-align: center; margin-top: 16px; }
</style>
