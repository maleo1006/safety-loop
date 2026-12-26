import { get, post } from '@/utils/request'
import type { NotificationPage } from '@/types/notification'

/**
 * 获取通知分页
 */
export function getNotifications(
  projectId: string,
  pageNum = 1,
  pageSize = 10,
) {
  return get<NotificationPage>('/notifications', {
    projectId,
    pageNum,
    pageSize,
  })
}

/**
 * 获取未读数量
 */
export function getUnreadCount(projectId: string) {
  return get<number>('/notifications/unread-count', {
    projectId,
  })
}

/**
 * 标记单条通知已读
 */
export function markNotificationRead(id: string) {
  return post<void>(`/notifications/${id}/read`)
}

/**
 * 全部标记已读
 */
export function markAllNotificationsRead(projectId: string) {
  return post<void>(
    '/notifications/read-all',
    undefined,
    {
      params: { projectId },
    },
  )
}