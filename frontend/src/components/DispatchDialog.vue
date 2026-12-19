<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { HazardVO } from '@/types/hazard'
import { dispatchHazard } from '@/api/hazard'
import { listTeams } from '@/api/admin-membership'
import type { ProjectTeamVO } from '@/types/project'
import dayjs from 'dayjs'

/** 派发对话框（10→20）：选班组 + 期限 + 要求 */
const props = defineProps<{ hazard: HazardVO | null }>()
const emit = defineEmits<{ (e: 'done'): void }>()

const visible = ref(false)
const saving = ref(false)
const teams = ref<ProjectTeamVO[]>([])
const form = reactive({ teamId: '', deadline: '', remark: '' })

async function open() {
  const resp = await listTeams(props.hazard!.projectId)
  // 只能派给有负责人的班组（无负责人的班组后端会拒绝）
  teams.value = resp.data.filter((t) => t.leaderUserId)
  Object.assign(form, {
    teamId: '',
    deadline: dayjs().add(3, 'day').format('YYYY-MM-DD HH:mm:ss'),
    remark: '',
  })
  visible.value = true
}

defineExpose({ open })

async function onSave() {
  if (!form.teamId) {
    ElMessage.warning('请选择整改班组')
    return
  }
  if (!form.deadline) {
    ElMessage.warning('请设置整改期限')
    return
  }
  saving.value = true
  try {
    await dispatchHazard(props.hazard!.id, { ...form })
    ElMessage.success(`已派发给 ${teams.value.find((t) => t.id === form.teamId)?.teamName}`)
    visible.value = false
    emit('done')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="派发整改" width="480px">
    <el-form label-width="90px">
      <el-form-item label="隐患">
        <span style="color: #606266">{{ hazard?.hazardNo }} {{ hazard?.title }}</span>
      </el-form-item>
      <el-form-item label="整改班组" required>
        <el-select v-model="form.teamId" style="width: 100%" placeholder="选择班组（班组长自动成为责任人）">
          <el-option v-for="t in teams" :key="t.id" :value="t.id"
            :label="`${t.teamName} · ${t.leaderName ?? '未设负责人'}`" :disabled="!t.leaderUserId" />
        </el-select>
      </el-form-item>
      <el-form-item label="整改期限" required>
        <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%" :disabled-date="(d: Date) => d.getTime() < Date.now() - 86400000" />
      </el-form-item>
      <el-form-item label="整改要求">
        <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="512" show-word-limit
          placeholder="如：按 JGJ 80-2016 设置防护栏杆，高度不低于 1.2m" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="onSave">确认派发</el-button>
    </template>
  </el-dialog>
</template>
