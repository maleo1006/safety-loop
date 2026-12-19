<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { HazardVO } from '@/types/hazard'
import { inspectHazard } from '@/api/hazard'
import ImageUploader from './ImageUploader.vue'
import dayjs from 'dayjs'

/**
 * 复查对话框（30→40 或 30→20）：
 * result=1 通过闭环；result=2 驳回必须给新期限（后端强校验）。
 */
const props = defineProps<{ hazard: HazardVO | null }>()
const emit = defineEmits<{ (e: 'done'): void }>()

const visible = ref(false)
const saving = ref(false)
const form = reactive({ result: 1, remark: '', newDeadline: '', fileIds: [] as string[] })

function open() {
  Object.assign(form, {
    result: 1,
    remark: '',
    newDeadline: dayjs().add(2, 'day').format('YYYY-MM-DD HH:mm:ss'),
    fileIds: [],
  })
  visible.value = true
}
defineExpose({ open })

const isReject = computed(() => form.result === 2)

async function onSave() {
  if (!form.remark.trim()) {
    ElMessage.warning('请填写复查意见')
    return
  }
  if (isReject.value && !form.newDeadline) {
    ElMessage.warning('驳回时必须设置新的整改期限')
    return
  }
  saving.value = true
  try {
    await inspectHazard(props.hazard!.id, {
      result: form.result,
      remark: form.remark,
      newDeadline: isReject.value ? form.newDeadline : undefined,
      fileIds: form.fileIds.length ? form.fileIds : undefined,
    })
    ElMessage.success(isReject.value ? '已驳回，退回整改中' : '复查通过，隐患闭环')
    visible.value = false
    emit('done')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="复查验收" width="520px">
    <el-form label-width="100px">
      <el-form-item label="隐患">
        <span style="color: #606266">{{ hazard?.hazardNo }} {{ hazard?.title }}</span>
      </el-form-item>
      <el-form-item label="复查结论" required>
        <el-radio-group v-model="form.result">
          <el-radio-button :value="1">通过并闭环</el-radio-button>
          <el-radio-button :value="2">驳回重改</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="isReject" label="新整改期限" required>
        <el-date-picker v-model="form.newDeadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%" />
      </el-form-item>
      <el-form-item label="复查意见" required>
        <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="512" show-word-limit
          :placeholder="isReject ? '驳回原因：哪里不合格、按什么标准重做' : '现场核验情况'" />
      </el-form-item>
      <el-form-item label="复查照片">
        <ImageUploader v-model="form.fileIds" :limit="9" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button :type="isReject ? 'warning' : 'primary'" :loading="saving" @click="onSave">
        {{ isReject ? '驳回' : '通过闭环' }}
      </el-button>
    </template>
  </el-dialog>
</template>
