import { get, post, put, del } from '@/utils/request'
import type { ProjectMemberVO, ProjectTeamVO } from '@/types/project'

/**
 * 项目成员分配（v1.2 权限模型：**统一由平台管理员维护**，项目经理不管成员）。
 * 移出 = 离场（status=0，保留历史）；离场用户重新加入 = 激活原记录。
 */

export interface MemberAddRequest {
  userId: string
  roleCode: string
  teamId?: string | null
}

export interface MemberRoleRequest {
  roleCode: string
  teamId?: string | null
}

export function listMembers(projectId: string) {
  return get<ProjectMemberVO[]>(`/admin/projects/${projectId}/members`)
}

export function addMember(projectId: string, data: MemberAddRequest) {
  return post<void>(`/admin/projects/${projectId}/members`, data)
}

export function changeMemberRole(projectId: string, userId: string, data: MemberRoleRequest) {
  return put<void>(`/admin/projects/${projectId}/members/${userId}`, data)
}

export function removeMember(projectId: string, userId: string) {
  return del<void>(`/admin/projects/${projectId}/members/${userId}`)
}

// ==================== 班组（项目经理负责班组业务信息） ====================

export interface TeamRequest {
  teamName: string
  leaderUserId?: string | null
  phone?: string
}

export function listTeams(projectId: string) {
  return get<ProjectTeamVO[]>(`/projects/${projectId}/teams`)
}

export function createTeam(projectId: string, data: TeamRequest) {
  return post<ProjectTeamVO>(`/projects/${projectId}/teams`, data)
}

export function updateTeam(projectId: string, teamId: string, data: TeamRequest) {
  return put<ProjectTeamVO>(`/projects/${projectId}/teams/${teamId}`, data)
}

export function deleteTeam(projectId: string, teamId: string) {
  return del<void>(`/projects/${projectId}/teams/${teamId}`)
}
