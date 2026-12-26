import type { PageResult } from '@/types/auth'

export interface NotificationItem {
  id: string
  projectId: string
  hazardId: string | null
  type: string
  title: string
  content: string
  read: boolean
  sentAt: string
}

export type NotificationPage = PageResult<NotificationItem>

export const notificationTypeMeta: Record<
  string,
  { label: string; tag: 'info' | 'success' | 'warning' | 'danger' | 'primary' }
> = {
  HAZARD_DISPATCHED: { label: '隐患派发', tag: 'primary' },
  HAZARD_RECTIFIED: { label: '整改提交', tag: 'warning' },
  HAZARD_REJECTED: { label: '整改驳回', tag: 'danger' },
  HAZARD_CLOSED: { label: '隐患闭环', tag: 'success' },
  HAZARD_OVERDUE: { label: '隐患逾期', tag: 'danger' },
  DEADLINE_24H: { label: '期限提醒', tag: 'warning' },
  OVERDUE: { label: '逾期提醒', tag: 'danger' },
  ESCALATE: { label: '隐患升级', tag: 'danger' },
  URGE: { label: '催办提醒', tag: 'warning' },
}

export function notificationMeta(type: string) {
  return notificationTypeMeta[type] ?? { label: '系统通知', tag: 'info' as const }
}

export function formatNotificationTime(value: string | null | undefined): string {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}