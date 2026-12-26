<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, Check, ArrowRight } from '@element-plus/icons-vue'
import { get, post } from '@/utils/request'

const props = defineProps<{
  projectId: string
}>()

const router = useRouter()

interface NotificationItem {
  id: string
  projectId: string
  hazardId: string | null
  type: string
  title: string
  content: string
  read: boolean
  sentAt: string
}

interface NotificationPage {
  total: number
  pageNum: number
  pageSize: number
  list: NotificationItem[]
}

const visible = ref(false)
const loading = ref(false)
const unreadCount = ref(0)
const notifications = ref<NotificationItem[]>([])

let timer: ReturnType<typeof setInterval> | undefined

const unreadLabel = computed(() =>
  unreadCount.value > 99 ? '99+' : unreadCount.value
)

// 加载最近通知和未读数量
async function loadNotifications() {
  if (!props.projectId) return

  loading.value = true

  try {
    const [countResp, pageResp] = await Promise.all([
      get<number>('/notifications/unread-count', {
        projectId: props.projectId,
      }),
      get<NotificationPage>('/notifications', {
        projectId: props.projectId,
        pageNum: 1,
        pageSize: 6,
      }),
    ])

    unreadCount.value = Number(countResp.data ?? 0)
    notifications.value = pageResp.data?.list ?? []
  } finally {
    loading.value = false
  }
}

// 标记单条通知已读
async function markRead(item: NotificationItem) {
  if (item.read) return

  await post<void>(`/notifications/${item.id}/read`)

  item.read = true
  unreadCount.value = Math.max(0, unreadCount.value - 1)
}

// 全部标记已读
async function markAllRead() {
  if (unreadCount.value === 0) return

  await post<void>(
    '/notifications/read-all',
    undefined,
    {
      params: {
        projectId: props.projectId,
      },
    },
  )

  notifications.value.forEach(item => {
    item.read = true
  })

  unreadCount.value = 0
  ElMessage.success('已全部标记为已读')
}

// 点击通知，进入对应隐患详情
async function openNotification(item: NotificationItem) {
  try {
    await markRead(item)

    visible.value = false

    if (!item.hazardId) {
      ElMessage.info('该通知没有关联隐患')
      return
    }

    router.push({
      name: 'hazard-detail',
      params: {
        projectId: props.projectId,
        hazardId: item.hazardId,
      },
    })
  } catch {
    // 请求拦截器已经统一处理错误
  }
}

// 时间显示
function formatTime(value: string) {
  if (!value) return ''

  const date = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

// 项目切换时刷新
watch(() => props.projectId, () => {
  loadNotifications().catch(() => {})
})

// 展开通知面板时刷新
watch(visible, (value) => {
  if (value) {
    loadNotifications().catch(() => {})
  }
})

onMounted(() => {
  loadNotifications().catch(() => {})

  timer = setInterval(() => {
    loadNotifications().catch(() => {})
  }, 60000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom-end"
    :width="380"
    trigger="click"
    :persistent="false"
  >
    <template #reference>
      <el-badge
        :value="unreadLabel"
        :hidden="unreadCount === 0"
        :max="99"
      >
        <el-button circle text class="notification-trigger">
          <el-icon :size="21">
            <Bell />
          </el-icon>
        </el-button>
      </el-badge>
    </template>

    <div class="notification-panel">
      <div class="notification-header">
        <span class="notification-title">
          消息通知
        </span>

        <el-button
          link
          type="primary"
          size="small"
          :disabled="unreadCount === 0"
          @click="markAllRead"
        >
          <el-icon><Check /></el-icon>
          全部已读
        </el-button>
      </div>

      <div v-loading="loading" class="notification-list">
        <template v-if="notifications.length">
          <div
            v-for="item in notifications"
            :key="item.id"
            class="notification-item"
            :class="{ unread: !item.read }"
            @click="openNotification(item)"
          >
            <div class="notification-dot">
              <span v-if="!item.read"></span>
            </div>

            <div class="notification-content">
              <div class="notification-item-title">
                {{ item.title }}
              </div>

              <div class="notification-description">
                {{ item.content }}
              </div>

              <div class="notification-time">
                {{ formatTime(item.sentAt) }}
              </div>
            </div>

            <el-icon class="notification-arrow">
              <ArrowRight />
            </el-icon>
          </div>
        </template>

        <el-empty
          v-else-if="!loading"
          description="暂无通知"
          :image-size="65"
        />
      </div>

      <div class="notification-footer">
        <span>显示最近 {{ notifications.length }} 条通知</span>
        <span>每分钟自动刷新</span>
      </div>
    </div>
  </el-popover>
</template>

<style scoped>
.notification-trigger {
  color: #606266;
  font-size: 20px;
}

.notification-trigger:hover {
  color: #409eff;
}

.notification-panel {
  min-height: 100px;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

.notification-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.notification-list {
  max-height: 390px;
  min-height: 70px;
  overflow-y: auto;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 13px 4px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
  transition: background 0.2s;
}

.notification-item:hover {
  background: #f5f7fa;
}

.notification-dot {
  width: 9px;
  height: 9px;
  flex-shrink: 0;
  margin-top: 5px;
}

.notification-dot span {
  display: block;
  width: 8px;
  height: 8px;
  background: #409eff;
  border-radius: 50%;
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-item-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 5px;
}

.notification-description {
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
  word-break: break-all;
}

.notification-time {
  margin-top: 5px;
  font-size: 11px;
  color: #a0a5ad;
}

.notification-arrow {
  margin-top: 8px;
  color: #c0c4cc;
}

.notification-footer {
  display: flex;
  justify-content: space-between;
  padding-top: 10px;
  color: #909399;
  font-size: 11px;
}
</style>