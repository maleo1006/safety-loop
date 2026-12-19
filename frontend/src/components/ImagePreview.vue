<script setup lang="ts">
import { ref, watchEffect } from 'vue'
import { presignFile } from '@/api/file'

/**
 * 附件预览：按 fileId 现换预签名 URL（后端中转方案，url 不落库）。
 * 加载失败（URL 过期）自动重签一次。
 */
const props = defineProps<{ fileId: string; fileName?: string }>()

const url = ref('')
let retried = false

watchEffect(async () => {
  if (props.fileId && !url.value) {
    await load()
  }
})

async function load() {
  try {
    const resp = await presignFile(props.fileId)
    url.value = resp.data.url ?? ''
  } catch {
    url.value = ''
  }
}

async function onError() {
  if (!retried) {
    retried = true
    await load()
  }
}
</script>

<template>
  <el-image v-if="url" :src="url" fit="cover" :preview-src-list="[url]" preview-teleported />
  <el-image v-else fit="cover" @error="onError" />
</template>

<style scoped>
.el-image { width: 96px; height: 96px; border-radius: 4px; border: 1px solid #e4e7ed; }
</style>
