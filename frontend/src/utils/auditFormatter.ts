
/**
 * 审计日志模块中文映射
 */
export const auditModuleMap: Record<string, string> = {
  AUTH: '账号管理',
  HAZARD: '隐患管理',
  FILE: '文件管理',
}

/**
 * 审计日志动作中文映射
 */
export const auditActionMap: Record<string, string> = {
  // 账号管理
  USER_UPDATE: '修改用户',

  // 隐患管理
  HAZARD_INSPECT_PASS: '隐患验收通过',
  HAZARD_INSPECT_REJECT: '隐患验收驳回',
  HAZARD_RECTIFY: '隐患整改',
  HAZARD_URGE: '催促整改',
  HAZARD_DISPATCH: '隐患派发',

  // 文件管理
  FILE_UPLOAD: '上传文件',
}

/**
 * 模块中文转换
 */
export function formatAuditModule(module?: string): string {
  return module
    ? auditModuleMap[module] || module
    : '-'
}

/**
 * 动作中文转换
 */
export function formatAuditAction(action?: string): string {
  return action
    ? auditActionMap[action] || action
    : '-'
}
