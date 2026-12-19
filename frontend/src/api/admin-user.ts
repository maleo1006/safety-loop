import { get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/auth'
import type { AdminUserVO } from '@/types/project'

export interface UserQuery {
  keyword?: string
  status?: number
  platformAdmin?: number
  pageNum?: number
  pageSize?: number
}

export function adminUsers(query: UserQuery) {
  return get<PageResult<AdminUserVO>>('/admin/users', query)
}

export interface UserCreateRequest {
  username: string
  password: string
  realName: string
  phone?: string
  jobTitle?: string
  platformAdmin?: number
}

export interface UserUpdateRequest {
  realName?: string
  phone?: string
  jobTitle?: string
  platformAdmin?: number
}

export function createUser(data: UserCreateRequest) {
  return post<AdminUserVO>('/admin/users', data)
}

export function updateUser(id: string, data: UserUpdateRequest) {
  return put<AdminUserVO>(`/admin/users/${id}`, data)
}

/** 启用/禁用（禁用 = kill switch：对方所有未过期 token 立即失效） */
export function setUserStatus(id: string, status: number) {
  return post<void>(`/admin/users/${id}/status`, { status })
}

export function resetPassword(id: string, newPassword: string) {
  return post<void>(`/admin/users/${id}/reset-password`, { newPassword })
}
