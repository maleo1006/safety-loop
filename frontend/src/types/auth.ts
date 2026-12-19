/** 认证与身份类型（对应后端 /api/auth/* 与统一响应体） */

/** 统一响应体（docs/04 §1.1） */
export interface ApiResult<T = unknown> {
  code: number
  msg: string
  data: T
  traceId: string
}

export interface PageResult<T> {
  total: number
  pageNum: number
  pageSize: number
  list: T[]
}

export interface UserBrief {
  id: string
  username: string
  realName: string
  jobTitle: string | null
}

export interface LoginVO {
  token: string
  expiresIn: number
  user: UserBrief
}

/** 我参与的项目 + 角色（/auth/me 的 projects 元素） */
export interface ProjectRole {
  projectId: string
  projectName: string
  roleCode: string | null
  roleName: string
  teamId: string | null
}

export interface MeVO {
  user: UserBrief
  platformAdmin: boolean
  projects: ProjectRole[]
}

export const ROLES = {
  MANAGER: 'MANAGER',
  SAFETY: 'SAFETY',
  TEAM_LEADER: 'TEAM_LEADER',
  SUPERVISOR: 'SUPERVISOR',
} as const

export type RoleCode = keyof typeof ROLES
