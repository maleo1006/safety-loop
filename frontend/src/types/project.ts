/** 项目/成员/班组/用户类型（对应后端 ProjectVO / ProjectMemberVO / ProjectTeamVO / AdminUserVO） */

export interface ProjectVO {
  id: string
  projectCode: string
  projectName: string
  address: string | null
  constructionUnit: string | null
  managerUserId: string | null
  managerName?: string | null
  startDate: string | null
  endDate: string | null
  status: number
  statusName: string
  myRoleCode: string | null
  myRoleName: string | null
  myTeamId: string | null
  platformAdmin: boolean | null
  createdAt?: string | null
}

export interface ProjectMemberVO {
  userId: string
  realName: string
  jobTitle: string | null
  phone: string | null
  roleCode: string
  roleName: string
  teamId: string | null
  joinedAt: string
}

export interface ProjectTeamVO {
  id: string
  projectId: string
  teamName: string
  leaderUserId: string | null
  leaderName: string | null
  phone: string | null
}

export interface AdminUserVO {
  id: string
  username: string
  realName: string
  phone: string | null
  jobTitle: string | null
  status: number
  platformAdmin: number
  createdAt: string
}

/** 隐患动作码（后端 HazardVO.actions 的元素；按钮显隐的唯一依据） */
export type HazardAction =
  | 'DISPATCH'
  | 'RECTIFY'
  | 'INSPECT_PASS'
  | 'INSPECT_REJECT'
  | 'VOID'
  | 'URGE'

export interface AuditLogVO {
  id: string
  projectId: string | null
  projectName: string | null
  userId: string
  userName: string | null
  module: string
  action: string
  targetId: string | null
  requestUri: string | null
  httpMethod: string | null
  ip: string | null
  detail: string | null
  createdAt: string
}

export interface DictVO {
  id: string
  dictType: string
  code: string
  name: string
  sort: number
}

export type DictMap = Record<string, DictVO[]>
