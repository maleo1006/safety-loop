<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hazardDetail, urgeHazard, voidHazard } from '@/api/hazard'
import type { HazardDetailVO } from '@/types/hazard'
import StatusTag from '@/components/StatusTag.vue'
import RiskLevelTag from '@/components/RiskLevelTag.vue'
import FlowTimeline from '@/components/FlowTimeline.vue'
import ImagePreview from '@/components/ImagePreview.vue'
import DispatchDialog from '@/components/DispatchDialog.vue'
import RectifyDialog from '@/components/RectifyDialog.vue'
import InspectDialog from '@/components/InspectDialog.vue'

const route = useRoute()
const hazardId = computed(() => route.params.hazardId as string)

const detail = ref<HazardDetailVO | null>(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const resp = await hazardDetail(hazardId.value)
    detail.value = resp.data
  } finally {
    loading.value = false
  }
}
onMounted(load)

// ==================== 动作（按后端 actions 显隐） ====================
const dispatchDialog = ref<InstanceType<typeof DispatchDialog>>()
const rectifyDialog = ref<InstanceType<typeof RectifyDialog>>()
const inspectDialog = ref<InstanceType<typeof InspectDialog>>()

const hazard = computed(() => detail.value?.hazard ?? null)
const actions = computed<string[]>(() => detail.value?.hazard.actions ?? [])

async function onUrge() {
  if (!hazard.value) return
  await ElMessageBox.confirm('确认催办？同一隐患一天只能催办一次。', '催办', { type: 'warning' })
  await urgeHazard(hazard.value.id)
  ElMessage.success('已催办班组长')
  load()
}

async function onVoid() {
  if (!hazard.value) return
  const { value } = await ElMessageBox.prompt('作废原因（必填，写入台账）：', '作废隐患', {
    inputPattern: /^.{1,512}$/s, inputErrorMessage: '作废原因不能为空',
  })
  await voidHazard(hazard.value.id, value)
  ElMessage.success('已作废')
  load()
}
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-header" v-if="hazard">
      <div>
        <el-button link @click="$router.back()" style="margin-right: 8px"><el-icon><ArrowLeft /></el-icon></el-button>
        <h2 style="display: inline">{{ hazard.hazardNo }}</h2>
        <StatusTag :status="hazard.status" :name="hazard.statusName" style="margin-left: 10px" />
        <el-tag v-if="hazard.overdue" type="danger" size="small" effect="dark" style="margin-left: 6px">逾期</el-tag>
      </div>
      <div style="display: flex; gap: 8px">
        <el-button v-if="actions.includes('DISPATCH')" type="primary"
          @click="dispatchDialog?.open()">派发整改</el-button>
        <el-button v-if="actions.includes('RECTIFY')" type="success"
          @click="rectifyDialog?.open()">提交整改</el-button>
        <el-button v-if="actions.includes('INSPECT_PASS') || actions.includes('INSPECT_REJECT')" type="warning"
          @click="inspectDialog?.open()">复查验收</el-button>
        <el-button v-if="actions.includes('URGE')" type="warning" plain @click="onUrge">催办</el-button>
        <el-button v-if="actions.includes('VOID')" type="danger" plain @click="onVoid">作废</el-button>
      </div>
    </div>

    <div style="display: grid; grid-template-columns: 3fr 2fr; gap: 16px" v-if="detail">
      <div>
        <div class="page-card">
          <div class="page-header" style="margin-bottom: 8px">
            <h2 style="font-size: 15px">隐患信息</h2>
          </div>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="简述" :span="2">{{ hazard?.title }}</el-descriptions-item>
            <el-descriptions-item label="类型">{{ hazard?.hazardTypeName ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="分项工程">{{ hazard?.partName ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="等级">
              <RiskLevelTag v-if="hazard" :level="hazard.level" :name="hazard.levelName" />
            </el-descriptions-item>
            <el-descriptions-item label="整改轮次">第 {{ hazard?.rectifyRound ?? 0 }} 轮</el-descriptions-item>
            <el-descriptions-item label="位置" :span="2">{{ hazard?.locationText ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="描述" :span="2">{{ hazard?.description ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="上报人">{{ hazard?.reportUserName ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="上报时间">{{ hazard?.reportTime }}</el-descriptions-item>
            <el-descriptions-item label="整改班组">{{ hazard?.assigneeTeamName ?? '未派发' }}</el-descriptions-item>
            <el-descriptions-item label="责任班组长">{{ hazard?.assigneeUserName ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="整改期限">{{ hazard?.deadline ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="闭环时间">{{ hazard?.closedTime ?? '-' }}</el-descriptions-item>
            <el-descriptions-item v-if="hazard?.status === 50" label="作废原因" :span="2">
              {{ hazard?.voidReason ?? '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="page-card" style="margin-top: 16px">
          <div class="page-header" style="margin-bottom: 8px">
            <h2 style="font-size: 15px">附件照片</h2>
          </div>
          <div v-for="group in detail.files" :key="group.fileType">
            <div class="photo-group-title">{{ group.fileTypeName }}</div>
            <div class="photo-wall">
              <ImagePreview v-for="item in group.items" :key="item.fileId" :file-id="item.fileId"
                :file-name="item.fileName" />
            </div>
            <el-empty v-if="!group.items.length" description=" " :image-size="30" style="padding: 4px 0" />
          </div>
        </div>

        <div class="page-card" style="margin-top: 16px" v-if="detail.inspects.length">
          <div class="page-header" style="margin-bottom: 8px">
            <h2 style="font-size: 15px">复查历史</h2>
          </div>
          <el-table :data="detail.inspects" size="small">
            <el-table-column prop="round" label="轮次" width="70" />
            <el-table-column prop="inspectorName" label="复查人" width="100" />
            <el-table-column label="结论" width="90">
              <template #default="{ row }">
                <el-tag :type="row.result === 1 ? 'success' : 'danger'" size="small">{{ row.resultName }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="意见" min-width="200" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="时间" width="165" />
          </el-table>
        </div>
      </div>

      <div class="page-card" style="align-self: start">
        <div class="page-header" style="margin-bottom: 8px">
          <h2 style="font-size: 15px">流转时间线</h2>
          <span class="sub">完整证据链，只增不改</span>
        </div>
        <FlowTimeline :flows="detail.flows" />
      </div>
    </div>

    <DispatchDialog ref="dispatchDialog" :hazard="hazard" @done="load" />
    <RectifyDialog ref="rectifyDialog" :hazard="hazard" @done="load" />
    <InspectDialog ref="inspectDialog" :hazard="hazard" @done="load" />
  </div>
</template>
