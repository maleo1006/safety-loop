import { get, post, download } from '@/utils/request'
import type { PageResult } from '@/types/auth'
import type {
  HazardVO,
  HazardDetailVO,
  HazardStatsVO,
  HazardCreateVO,
} from '@/types/hazard'

export interface HazardQuery {
  projectId: string
  status?: number
  level?: number
  hazardTypeCode?: string
  partCode?: string
  assigneeTeamId?: string
  overdueOnly?: boolean
  keyword?: string
  reportFrom?: string
  reportTo?: string
  pageNum?: number
  pageSize?: number
}

export function hazardList(query: HazardQuery) {
  return get<PageResult<HazardVO>>('/hazards', { ...query })
}

export function hazardTodo(projectId: string, pageNum = 1, pageSize = 10) {
  return get<PageResult<HazardVO>>('/hazards/todo', { projectId, pageNum, pageSize })
}

export function hazardDetail(id: string) {
  return get<HazardDetailVO>(`/hazards/${id}`)
}

export function hazardStats(projectId: string) {
  return get<HazardStatsVO>('/hazards/stats', { projectId })
}

export function exportHazards(projectId: string) {
  return download('/hazards/export', { projectId }, `hazard_export_${Date.now()}.xlsx`)
}

// ==================== 写操作（状态机动作，没有通用 PUT /hazards/{id}） ====================

export interface HazardCreateRequest {
  projectId: string
  title: string
  description?: string
  hazardTypeCode: string
  partCode?: string
  level: number
  locationText?: string
  lng?: number
  lat?: number
  fileIds: string[]
}

export interface DispatchRequest {
  teamId: string
  deadline: string
  remark?: string
}

export interface RectifyRequest {
  remark: string
  fileIds: string[]
}

export interface InspectRequest {
  result: number
  remark: string
  newDeadline?: string
  fileIds?: string[]
}

export function createHazard(data: HazardCreateRequest) {
  return post<HazardCreateVO>('/hazards', data)
}

export function dispatchHazard(id: string, data: DispatchRequest) {
  return post<HazardVO>(`/hazards/${id}/dispatch`, data)
}

export function rectifyHazard(id: string, data: RectifyRequest) {
  return post<HazardVO>(`/hazards/${id}/rectify`, data)
}

export function inspectHazard(id: string, data: InspectRequest) {
  return post<HazardVO>(`/hazards/${id}/inspect`, data)
}

export function voidHazard(id: string, reason: string) {
  return post<HazardVO>(`/hazards/${id}/void`, { reason })
}

export function urgeHazard(id: string) {
  return post<void>(`/hazards/${id}/urge`)
}
