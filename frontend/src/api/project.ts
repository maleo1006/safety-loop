import { get } from '@/utils/request'
import type { ProjectRole } from '@/types/auth'
import type { ProjectDashboardVO } from '@/types/hazard'
import type { ProjectVO, ProjectMemberVO } from '@/types/project'

export function myProjects() {
  return get<ProjectRole[]>('/projects/mine')
}

export function projectDetail(projectId: string) {
  return get<ProjectVO>(`/projects/${projectId}`)
}

export function projectMembers(projectId: string) {
  return get<ProjectMemberVO[]>(`/projects/${projectId}/members`)
}

export function projectDashboard(projectId: string) {
  return get<ProjectDashboardVO>(`/projects/${projectId}/dashboard`)
}
