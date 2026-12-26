<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import {
  getNotifications,
  getUnreadCount,
  markNotificationRead,
  markAllNotificationsRead,
} from '@/api/notification'

import type { NotificationItem } from '@/types/notification'

const route = useRoute()
const router = useRouter()

const projectId = computed(
  () => route.params.projectId as string
)

const loading = ref(false)
const records = ref<NotificationItem[]>([])
const total = ref(0)
const unreadCount = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
})

// 通知类型中文映射
function typeLabel(type: string) {
  const map: Record<string, string> = {
    HAZARD_DISPATCHED: '隐患派发',
    HAZARD_RECTIFIED: '整改提交',
    HAZARD_REJECTED: '复查驳回',
    HAZARD_CLOSED: '隐患闭环',
    HAZARD_OVERDUE: '逾期提醒',
  }

  return map[type] ?? '系统通知'
}

// 通知状态
function readLabel(read: boolean) {
  return read ? '已读' : '未读'
}

// 日期格式化
function formatTime(value: string) {
  if (!value) return '-'

  const date = new Date(value.replace(' ', 'T'))

  if (Number.isNaN(date.getTime())) {
    return value
  }

  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

// 获取通知列表
async function load() {
  if (!projectId.value) return

  loading.value = true

  try {
    const [pageResp, countResp] = await Promise.all([
      getNotifications(
        projectId.value,
        query.pageNum,
        query.pageSize,
      ),
      getUnreadCount(projectId.value),
    ])

    records.value = pageResp.data.list ?? []
    total.value = pageResp.data.total ?? 0
    unreadCount.value = countResp.data ?? 0
  } finally {
    loading.value = false
  }
}

// 切换页码
function onPageChange(page: number) {
  query.pageNum = page
  load()
}

// 切换每页条数
function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  load()
}

// 标记单条通知已读
async function onMarkRead(item: NotificationItem) {
  if (item.read) return

  await markNotificationRead(item.id)

  ElMessage.success('已标记为已读')
  await load()
}

// 全部已读
async function onMarkAllRead() {
  if (unreadCount.value === 0) {
    ElMessage.info('暂无未读通知')
    return
  }

  await markAllNotificationsRead(projectId.value)

  ElMessage.success('全部通知已标记为已读')

  await load()
}

// 查看关联隐患
async function onOpenHazard(item: NotificationItem) {
  if (!item.hazardId) {
    ElMessage.warning('该通知没有关联隐患')
    return
  }

  try {
    if (!item.read) {
      await markNotificationRead(item.id)
    }

    await router.push({
      name: 'hazard-detail',
      params: {
        projectId: projectId.value,
        hazardId: item.hazardId,
      },
    })
  } finally {
    await load()
  }
}

// 项目切换时重新加载
watch(projectId, () => {
  query.pageNum = 1
  load()
})

onMounted(load)
</script>

<template>
  <div class="notification-page">

    <!-- 页面标题 -->
    <div class="page-header">
      <div>
        <h2>消息通知</h2>
        <p>查看施工隐患处理过程中的业务通知</p>
      </div>

      <el-button
        type="primary"
        plain
        :disabled="unreadCount === 0"
        @click="onMarkAllRead"
      >
        全部标记为已读
      </el-button>
    </div>

    <!-- 数据概览 -->
    <el-row :gutter="16" class="summary-row">
      <el-col :span="12">
        <el-card shadow="never">
          <div class="summary-label">全部通知</div>
          <div class="summary-value">{{ total }}</div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never">
          <div class="summary-label">未读通知</div>
          <div class="summary-value unread">
            {{ unreadCount }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 通知列表 -->
    <el-card shadow="never" class="list-card">

      <template #header>
        <div class="card-header">
          <span>通知列表</span>

          <el-button
            link
            type="primary"
            @click="load"
          >
            刷新
          </el-button>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="records"
        row-key="id"
        stripe
        empty-text="暂无通知"
      >
        <el-table-column
          label="通知标题"
          min-width="190"
        >
          <template #default="{ row }">
            <span
              class="notification-title"
              :class="{ unread: !row.read }"
            >
              {{ row.title }}
            </span>
          </template>
        </el-table-column>

        <el-table-column
          prop="content"
          label="通知内容"
          min-width="300"
          show-overflow-tooltip
        />

        <el-table-column
          label="通知类型"
          width="120"
          align="center"
        >
          <template #default="{ row }">
            <el-tag effect="plain">
              {{ typeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column
          label="阅读状态"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <el-tag
              :type="row.read ? 'info' : 'danger'"
              effect="light"
            >
              {{ readLabel(row.read) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column
          label="发送时间"
          width="165"
          align="center"
        >
          <template #default="{ row }">
            {{ formatTime(row.sentAt) }}
          </template>
        </el-table-column>

        <el-table-column
          label="操作"
          width="165"
          fixed="right"
          align="center"
        >
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="onOpenHazard(row)"
              :disabled="!row.hazardId"
            >
              查看隐患
            </el-button>

            <el-button
              v-if="!row.read"
              link
              type="success"
              @click="onMarkRead(row)"
            >
              已读
            </el-button>
          </template>
        </el-table-column>

      </el-table>

      <!-- 分页 -->
      <div class="pagination">
        <el-pagination
          :current-page="query.pageNum"
          :page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>

    </el-card>

  </div>
</template>

<style scoped>
.notification-page {
  padding: 2px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
  margin-left: 13px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: #303133;
}

.page-header p {
  margin: 7px 0 0;
  color: #909399;
  font-size: 13px;
}

.summary-row {
  margin-bottom: 18px;
}

.summary-label {
  color: #909399;
  font-size: 13px;
}

.summary-value {
  margin-top: 8px;
  font-size: 26px;
  font-weight: 600;
  color: #303133;
}

.summary-value.unread {
  color: #e6a23c;
}

.list-card {
  border-radius: 6px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.notification-title {
  color: #606266;
}

.notification-title.unread {
  color: #303133;
  font-weight: 700;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>