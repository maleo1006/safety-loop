# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 常用命令

```bash
# 后端（本机 PATH 缺 System32，需前置；Maven 在 D:\env，JDK17 在 C:\Program Files\Java）
export PATH="/c/Windows/System32:/c/Windows:/d/env/apache-maven-3.6.3/bin:/c/Program Files/Java/jdk-17/bin:$PATH"
cd backend && mvn -B -DskipTests compile        # 编译
cd backend && mvn -B test                        # 全部测试（状态机/权限/错误码）
cd backend && mvn -B test -Dtest=HazardStateMachineTest   # 单个测试类
cd backend && CACHE_TYPE=local mvn spring-boot:run        # 本地起后端（Redis 不可用时用 local 缓存）

# MySQL 导入（仅本地开发，schema.sql 含 DROP DATABASE，严禁用于生产）
cd sql && MYSQL_PWD=1234 /d/MySQL/mysql-8.0.24-winx64/bin/mysql -uroot < schema.sql
cd sql && MYSQL_PWD=1234 /d/MySQL/mysql-8.0.24-winx64/bin/mysql -uroot < data.sql

# 前端
export PATH="/c/Users/Administrator/AppData/Roaming/npm:/d/apps/node.js:$PATH"
cd frontend && npm run dev       # 5173，/api 代理到 8080
cd frontend && npm run build     # 构建校验（vue-tsc + vite build）

# 冒烟测试（需后端已启动）
powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1
```

- 后端配置：`application.yml`（通用）+ `application-dev.yml`（本地密钥/数据库，已 gitignore；模板 `application-dev.example.yml`）
- 生产必须注入 `JWT_SECRET` 环境变量（≥32 字节），配置里没有默认值，缺失即启动失败（故意的）
- Redis 不可用时 `CACHE_TYPE=local`；MinIO 不可用时文件上传/预览报错但不影响其它接口
- 演示账号（密码均 123456）：admin(平台管理员)/manager01/safety01/supervisor01/leader01/leader02

## 架构（big picture）

**单体分层**：`controller → service → mapper`，MyBatis-Plus + 注解 SQL（`@Select` 带 `<script>` 动态条件）。无 Spring Security 过滤链——自定义 `AuthInterceptor` + JWT。

**三层权限模型（v1.2 定稿，改动权限前必读 docs/04 §1.9 权限矩阵）**：
1. 身份：`AuthInterceptor` 每请求校验 token + 黑名单(fail-closed) + 用户启用状态（快照缓存 60s，管理端启停时清缓存）
2. 项目角色：`permission/ProjectPermissionService` 是**唯一入口**——`requireProject(404) → requireReadAccess/requireMember/requireRole(403)`，顺序不可乱；平台管理员读放行、写必拦
3. 数据范围：`DataScope`（PROJECT_ALL / ASSIGNED_TEAM）；班组长过滤在 **SQL 层**（`HazardMapper` 强制注入 `assignee_team_id`），不许内存过滤

**关键不变量**：
- 隐患状态只能经 `HazardStateMachine.transit()` 流转（唯一流转表）；前端拿 `HazardVO.actions`（按角色过滤后）驱动按钮显隐，不存在 `PUT /hazards/{id}` 改 status 的接口
- 每次状态变更同事务完成：hazard 主表（乐观锁 `version`，失守报 40002/40008）+ `hazard_flow` 流程记录 + `inspect_record`（复查）+ `audit_log`（best-effort，失败不回滚业务）
- 成员"删除"= 离场（status=0，`project_member` 不用逻辑删除），重新加入激活原记录；`project.manager_user_id` 是项目经理唯一事实源，成员表 MANAGER 行只是镜像
- 班组负责人与成员归属双向一致（`team.leader_user_id` ↔ `member.team_id`），一人一班
- 前端按钮显隐只信后端 `actions`；前端权限（stores/permission.ts）只是体验控制

**HTTP 语义（v1.2 起）**：业务错误不再全 200——`ResultCode` 每码绑定 HTTP 状态（400/401/403/404/409/429/500/503），`GlobalExceptionHandler` 用 `ResponseEntity` 返回，响应体仍是 `{code,msg,data,traceId}`。前端 axios 拦截器按 HTTP 状态分流。

**其他约定**：
- 主键是雪花 ID，Jackson 已全局 Long→String（前端 id 一律字符串）；时间格式 `yyyy-MM-dd HH:mm:ss`（JacksonConfig 统一 LocalDateTime 序列化/反序列化）
- `sys_dict` 没有 deleted 字段（不能加 @TableLogic）；`hazard_flow`/`audit_log`/`inspect_record` 只追加不修改
- 接口改动**先改 docs/04-接口契约.md 再改代码**；`docs/openapi.json` 从运行中的应用 `/v3/api-docs` 导出
- 前端：Vue3+TS+Vite+Element Plus+Pinia，纯 PC 后台；平台管理端 `/api/admin/**` 与项目工作区 `/project/:projectId/**` 两套布局；slot 语法（`<template #xxx>`）只能用于组件，普通 div 里会编译崩溃

**阶段边界（当前）**：RabbitMQ 通知、逾期升级定时任务（ESCALATE 状态机已预留）、Docker 部署按排期后置；YOLO 已确定不做；RAG 是下一个项目。
