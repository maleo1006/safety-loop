<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { uploadImage, presignFile } from '@/api/file'
import type { FileVO } from '@/types/hazard'

/**
 * 图片上传（先传后引用）：上传成功拿 fileId，业务表单提交时只带 fileId 数组。
 * v-model:modelValue = fileId 数组；预览 URL 过期自动重签。
 */
const props = defineProps<{ modelValue: string[]; limit?: number }>()
const emit = defineEmits<{ 'update:modelValue': [value: string[]] }>()

const items = ref<{ fileId: string; url: string; name: string }[]>([])
const uploading = ref(0)

const full = computed(() => items.value.length >= (props.limit ?? 9))

async function onFileChange(file: { raw: File }): Promise<void> {
  const raw: File = file.raw
  if (raw.size > 10 * 1024 * 1024) {
    ElMessage.error('图片最大 10MB')
    return
  }
  uploading.value++
  try {
    const resp = await uploadImage(raw)
    const vo: FileVO = resp.data
    items.value.push({ fileId: vo.fileId, url: vo.url ?? '', name: vo.fileName })
    emit('update:modelValue', items.value.map((i) => i.fileId))
  } finally {
    uploading.value--
  }
}

function onRemove(index: number) {
  items.value.splice(index, 1)
  emit('update:modelValue', items.value.map((i) => i.fileId))
}

async function refreshUrl(item: { fileId: string; url: string }) {
  // 预签名 URL 过期（1 小时）：重新换一张
  if (!item.url) {
    const resp = await presignFile(item.fileId)
    item.url = resp.data.url ?? ''
  }
}
</script>

<template>
  <div>
    <div class="photo-wall" style="margin-bottom: 8px">
      <div v-for="(item, idx) in items" :key="item.fileId" class="uploader-item">
        <el-image :src="item.url" fit="cover" @error="refreshUrl(item)" :preview-src-list="[item.url]" preview-teleported />
        <el-icon class="remove" @click="onRemove(idx)"><Delete /></el-icon>
      </div>
      <el-upload
        v-if="!full"
        :auto-upload="false"
        :show-file-list="false"
        accept="image/jpeg,image/png,image/webp"
        :on-change="onFileChange"
      >
        <div class="uploader-trigger" v-loading="uploading > 0">
          <el-icon><Plus /></el-icon>
        </div>
      </el-upload>
    </div>
    <div style="color: #909399; font-size: 12px">支持 jpg/png/webp，单张 ≤10MB{{ limit ? `，最多 ${limit} 张` : '' }}</div>
  </div>
</template>

<style scoped>
.uploader-trigger {
  width: 96px;
  height: 96px;
  border: 1px dashed #c0ccda;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #8c939d;
  cursor: pointer;
}
.uploader-trigger:hover { border-color: #409eff; color: #409eff; }
.uploader-item { position: relative; }
.uploader-item .el-image { width: 96px; height: 96px; border-radius: 4px; border: 1px solid #e4e7ed; }
.uploader-item .remove {
  position: absolute; top: -6px; right: -6px; background: #f56c6c; color: #fff;
  border-radius: 50%; padding: 2px; cursor: pointer; font-size: 12px;
}
</style>
