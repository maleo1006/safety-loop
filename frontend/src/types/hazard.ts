/** 隐患类型（对应后端 HazardVO / HazardDetailVO / HazardStatsVO / ProjectDashboardVO） */

/** 上报隐患的返回：hazardId + hazardNo + 初始状态 */
export interface HazardCreateVO {
  hazardId: string
  hazardNo: string
  status: number
}

export interface HazardVO {
  id: string
  projectId: string
  hazardNo: string
  title: string
  description: string | null
  hazardTypeCode: string | null
  hazardTypeName: string | null
  partCode: string | null
  partName: string | null
  level: number
  levelName: string
  locationText: string | null
  lng: number | null
  lat: number | null
  status: number
  statusName: string
  reportUserId: string
  reportUserName: string | null
  reportTime: string
  assigneeUserId: string | null
  assigneeUserName: string | null
  assigneeTeamId: string | null
  assigneeTeamName: string | null
  deadline: string | null
  rectifyRound: number
  overdue: boolean
  escalated: boolean
  closedTime: string | null
  /** 作废原因（status=50 时有值） */
  voidReason: string | null
  createdAt: string | null
  /** 当前状态允许且"我的角色"可执行的动作（后端过滤，直接驱动按钮显隐） */
  actions: string[]
}

export interface FlowVO {
  id: string
  actionCode: string
  actionName: string | null
  fromStatus: number | null
  toStatus: number | null
  operatorId: string
  operatorName: string | null
  operatorRole: string | null
  operatorRoleName: string | null
  remark: string | null
  newDeadline: string | null
  createdAt: string
}

export interface FileItemVO {
  fileId: string
  fileName: string
  url: string | null
}

export interface FileGroupVO {
  fileType: number
  fileTypeName: string
  items: FileItemVO[]
}

export interface InspectVO {
  id: string
  round: number
  inspectorId: string
  inspectorName: string | null
  result: number
  resultName: string | null
  remark: string | null
  fileIds: string | null
  createdAt: string
}

export interface HazardDetailVO {
  hazard: HazardVO
  flows: FlowVO[]
  files: FileGroupVO[]
  inspects: InspectVO[]
}

export interface TypeCount {
  code: string
  name: string
  count: number
}

export interface TeamCount {
  teamId: string | null
  teamName: string | null
  total: number
  openCount: number
}

export interface HazardStatsVO {
  total: number
  openCount: number
  closedCount: number
  overdueCount: number
  closeRate: number
  byStatus: Record<string, number>
  byType: TypeCount[]
  byTeam: TeamCount[]
}

export interface TrendPoint {
  date: string
  report: number
  close: number
}

export interface ProjectDashboardVO {
  total: number
  pendingDispatch: number
  rectifying: number
  pendingInspect: number
  closed: number
  voided: number
  overdue: number
  closeRate: number
  byLevel: Record<string, number>
  byType: TypeCount[]
  byTeam: { teamId: string | null; teamName: string | null; total: number; openCount: number }[]
  trend: TrendPoint[]
  recent: HazardVO[]
  myTodoCount: number
}

export interface OverviewVO {
  projects: { total: number; byStatus: Record<string, number> }
  users: { total: number; enabled: number; disabled: number; platformAdminCount: number }
  recentAudits: import('./project').AuditLogVO[]
}

export interface FileVO {
  fileId: string
  fileName: string
  url: string | null
  expiresIn: number | null
}

/** 隐患状态常量（数字与后端契约一致；中文名以后端 statusName 为准，这里仅做备色） */
export const HAZARD_STATUS = {
  PENDING_DISPATCH: 10,
  RECTIFYING: 20,
  PENDING_INSPECT: 30,
  CLOSED: 40,
  VOID: 50,
  ESCALATED: 60,
} as const
