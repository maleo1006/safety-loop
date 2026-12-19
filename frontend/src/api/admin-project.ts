import { get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/auth'
import type { ProjectVO, AuditLogVO, DictMap } from '@/types/project'
import type { OverviewVO } from '@/types/hazard'

// ==================== 平台管理·项目 ====================

export interface AdminProjectQuery {
  keyword?: string
  status?: number
  pageNum?: number
  pageSize?: number
}

export function adminProjects(query: AdminProjectQuery) {
  return get<PageResult<ProjectVO>>('/admin/projects', query)
}

export interface ProjectCreateRequest {
  projectCode: string
  projectName: string
  managerUserId: string
  address?: string
  constructionUnit?: string
  startDate?: string
  endDate?: string
}

export interface ProjectUpdateRequest {
  projectName?: string
  address?: string
  constructionUnit?: string
  managerUserId?: string
  startDate?: string
  endDate?: string
  status?: number
}

export function createProject(data: ProjectCreateRequest) {
  return post<ProjectVO>('/admin/projects', data)
}

export function updateProject(id: string, data: ProjectUpdateRequest) {
  return put<ProjectVO>(`/admin/projects/${id}`, data)
}

// ==================== 平台总览 / 审计 / 字典 ====================

export function adminOverview() {
  return get<OverviewVO>('/admin/overview')
}

export interface AuditQuery {
  projectId?: string
  userId?: string
  module?: string
  action?: string
  beginTime?: string
  endTime?: string
  pageNum?: number
  pageSize?: number
}

export function auditLogs(query: AuditQuery) {
  return get<PageResult<AuditLogVO>>('/admin/audit-logs', query)
}

export function allDicts() {
  return get<DictMap>('/dicts')
}

export function dictByType(dictType: string) {
  return get<{ code: string; name: string; sort: number }[]>(`/dicts/${dictType}`)
}
