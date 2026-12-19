<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { createHazard } from '@/api/hazard'
import { allDicts } from '@/api/admin-project'
import type { DictMap } from '@/types/project'
import ImageUploader from '@/components/ImageUploader.vue'

const route = useRoute()
const router = useRouter()
const projectId = computed(() => route.params.projectId as string)

const dicts = ref<DictMap>({})
const formRef = ref<FormInstance>()
const saving = ref(false)

const form = reactive({
  title: '',
  description: '',
  hazardTypeCode: '',
  partCode: '',
  level: 1,
  locationText: '',
  fileIds: [] as string[],
})

const rules: FormRules = {
  title: [
    { required: true, message: '请填写隐患简述', trigger: 'blur' },
    { min: 2, max: 128, message: '2-128 字', trigger: 'blur' },
  ],
  hazardTypeCode: [{ required: true, message: '请选择隐患类型', trigger: 'change' }],
  level: [{ required: true, message: '请选择风险等级', trigger: 'change' }],
}

onMounted(async () => {
  const resp = await allDicts()
  dicts.value = resp.data
})

async function onSubmit() {
  await formRef.value?.validate()
  if (!form.fileIds.length) {
    ElMessage.warning('隐患必须有现场照片——证据链的起点')
    return
  }
  saving.value = true
  try {
    const resp = await createHazard({
      projectId: projectId.value,
      title: form.title,
      description: form.description || undefined,
      hazardTypeCode: form.hazardTypeCode,
      partCode: form.partCode || undefined,
      level: form.level,
      locationText: form.locationText || undefined,
      fileIds: form.fileIds,
    })
    ElMessage.success(`上报成功：${resp.data.hazardNo}`)
    router.replace(`/project/${projectId.value}/hazards/${resp.data.hazardId}`)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <el-button link @click="router.back()" style="margin-right: 8px"><el-icon><ArrowLeft /></el-icon></el-button>
        <h2 style="display: inline">上报隐患</h2>
        <span class="sub">提交后进入「待派发」，由项目经理或安全员派发整改</span>
      </div>
    </div>

    <div class="page-card" style="max-width: 720px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="隐患简述" required>
          <el-input v-model="form.title" maxlength="128" show-word-limit placeholder="一句话说清问题，如：3号楼2层东侧临边无防护栏杆" />
        </el-form-item>
        <el-form-item label="隐患类型" required>
          <el-select v-model="form.hazardTypeCode" filterable style="width: 100%" placeholder="选择类型">
            <el-option v-for="d in dicts['hazard_type'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="分项工程">
          <el-select v-model="form.partCode" clearable filterable style="width: 100%" placeholder="选填">
            <el-option v-for="d in dicts['part'] ?? []" :key="d.code" :value="d.code" :label="d.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="风险等级" required>
          <el-radio-group v-model="form.level">
            <el-radio :value="1">一般</el-radio>
            <el-radio :value="2">重大</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="发生位置">
          <el-input v-model="form.locationText" maxlength="255" placeholder="如：3号楼 2 层东侧 5-6 轴" />
        </el-form-item>
        <el-form-item label="详细描述">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="1024" show-word-limit
            placeholder="风险、依据规范、建议措施（选填）" />
        </el-form-item>
        <el-form-item label="现场照片" required>
          <ImageUploader v-model="form.fileIds" :limit="9" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="onSubmit">提交上报</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>
