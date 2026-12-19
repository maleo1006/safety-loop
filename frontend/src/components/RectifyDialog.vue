<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { HazardVO } from '@/types/hazard'
import { rectifyHazard } from '@/api/hazard'
import ImageUploader from './ImageUploader.vue'

/** 整改提交对话框（20/60→30）：班组长提交整改说明 + 整改后照片（必传，证据链） */
const props = defineProps<{ hazard: HazardVO | null }>()
const emit = defineEmits<{ (e: 'done'): void }>()

const visible = ref(false)
const saving = ref(false)
const form = reactive({ remark: '', fileIds: [] as string[] })

function open() {
  Object.assign(form, { remark: '', fileIds: [] })
  visible.value = true
}
defineExpose({ open })

async function onSave() {
  if (!form.fileIds.length) {
    ElMessage.warning('提交整改必须附整改后照片')
    return
  }
  saving.value = true
  try {
    await rectifyHazard(props.hazard!.id, { remark: form.remark, fileIds: form.fileIds })
    ElMessage.success('整改已提交，进入待复查')
    visible.value = false
    emit('done')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="提交整改" width="520px">
    <el-form label-width="90px">
      <el-form-item label="隐患">
        <span style="color: #606266">{{ hazard?.hazardNo }} {{ hazard?.title }}</span>
      </el-form-item>
      <el-form-item label="整改说明">
        <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="512" show-word-limit
          placeholder="做了什么整改措施、达到什么效果" />
      </el-form-item>
      <el-form-item label="整改后照片" required>
        <ImageUploader v-model="form.fileIds" :limit="9" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="onSave">提交整改</el-button>
    </template>
  </el-dialog>
</template>
