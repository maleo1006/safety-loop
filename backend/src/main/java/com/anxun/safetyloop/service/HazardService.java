package com.anxun.safetyloop.service;

import com.anxun.safetyloop.common.PageQuery;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.dto.HazardCreateRequest;
import com.anxun.safetyloop.dto.HazardDispatchRequest;
import com.anxun.safetyloop.dto.HazardInspectRequest;
import com.anxun.safetyloop.dto.HazardQuery;
import com.anxun.safetyloop.dto.HazardRectifyRequest;
import com.anxun.safetyloop.dto.HazardVoidRequest;
import com.anxun.safetyloop.vo.HazardCreateVO;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.anxun.safetyloop.vo.HazardStatsVO;
import com.anxun.safetyloop.vo.HazardVO;
import com.anxun.safetyloop.vo.ProjectDashboardVO;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 隐患闭环（状态机见 HazardStateMachine，唯一流转入口）。
 *
 * V1 权限矩阵（前端方案 v1.1 + 既有 docs/04 §1.9 收敛，监理不派发）：
 *   上报     : MANAGER / SAFETY / SUPERVISOR（班组长、平台管理员禁止）
 *   派发     : MANAGER / SAFETY
 *   整改提交 : TEAM_LEADER（且必须是派发班组）
 *   复查     : MANAGER / SAFETY / SUPERVISOR
 *   作废     : MANAGER
 *   催办     : MANAGER / SAFETY
 *   读（列表/详情/统计/待办/导出）: 数据范围过滤，班组长仅本班组；平台管理员跨项目只读，无写动作
 *
 * 每次状态变更在同一事务里完成四件事：改 hazard 主表 → 写 hazard_flow → 必要时写 inspect_record → 写 audit_log。
 */
public interface HazardService {

    HazardCreateVO create(HazardCreateRequest req);

    PageResult<HazardVO> page(HazardQuery query);

    HazardDetailVO detail(Long hazardId);

    HazardVO dispatch(Long hazardId, HazardDispatchRequest req);

    HazardVO rectify(Long hazardId, HazardRectifyRequest req);

    HazardVO inspect(Long hazardId, HazardInspectRequest req);

    HazardVO voidHazard(Long hazardId, HazardVoidRequest req);

    void urge(Long hazardId);

    PageResult<HazardVO> todo(Long projectId, PageQuery query);

    HazardStatsVO stats(Long projectId);

    ProjectDashboardVO dashboard(Long projectId);

    void export(Long projectId, HazardQuery query, HttpServletResponse response);
}
