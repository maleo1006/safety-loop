package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.PageQuery;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.HazardCreateRequest;
import com.anxun.safetyloop.dto.HazardDispatchRequest;
import com.anxun.safetyloop.dto.HazardInspectRequest;
import com.anxun.safetyloop.dto.HazardQuery;
import com.anxun.safetyloop.dto.HazardRectifyRequest;
import com.anxun.safetyloop.dto.HazardVoidRequest;
import com.anxun.safetyloop.service.HazardService;
import com.anxun.safetyloop.vo.HazardCreateVO;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.anxun.safetyloop.vo.HazardStatsVO;
import com.anxun.safetyloop.vo.HazardVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 隐患闭环（docs/04 §2.4）。所有状态变化走明确业务动作接口，
 * **没有** PUT /hazards/{id} 这种"前端直接提 status"的口子——状态机在后端。
 *
 * 路由提示：todo/stats/export 是静态子路径，按"字面量优先"匹配，与 {id} 并存不冲突。
 */
@RestController
@RequestMapping("/api/hazards")
@RequiredArgsConstructor
public class HazardController {

    private final HazardService hazardService;

    /** 上报隐患（MANAGER/SAFETY/SUPERVISOR；班组长与平台管理员禁止） */
    @PostMapping
    public Result<HazardCreateVO> create(@Valid @RequestBody HazardCreateRequest req) {
        return Result.ok(hazardService.create(req));
    }

    /** 列表（分页+筛选；班组长在 SQL 层被强制限定本班组） */
    @GetMapping
    public Result<PageResult<HazardVO>> page(@Valid HazardQuery query) {
        return Result.ok(hazardService.page(query));
    }

    /** 我的待办：班组长=本班组待整改；安全员/监理/经理=待复查；平台管理员=空 */
    @GetMapping("/todo")
    public Result<PageResult<HazardVO>> todo(@Valid PageQuery query,
                                             @org.springframework.web.bind.annotation.RequestParam Long projectId) {
        return Result.ok(hazardService.todo(projectId, query));
    }

    @GetMapping("/stats")
    public Result<HazardStatsVO> stats(@org.springframework.web.bind.annotation.RequestParam Long projectId) {
        return Result.ok(hazardService.stats(projectId));
    }

    /** 导出 Excel 台账（MANAGER/SAFETY/SUPERVISOR/平台管理员） */
    @GetMapping("/export")
    public void export(@org.springframework.web.bind.annotation.RequestParam Long projectId,
                       @Valid HazardQuery query, HttpServletResponse response) {
        hazardService.export(projectId, query, response);
    }

    @GetMapping("/{hazardId}")
    public Result<HazardDetailVO> detail(@PathVariable Long hazardId) {
        return Result.ok(hazardService.detail(hazardId));
    }

    /** 派发整改（MANAGER/SAFETY；监理不派发——两份新文档最终确认的矩阵） */
    @PostMapping("/{hazardId}/dispatch")
    public Result<HazardVO> dispatch(@PathVariable Long hazardId, @Valid @RequestBody HazardDispatchRequest req) {
        return Result.ok(hazardService.dispatch(hazardId, req));
    }

    /** 提交整改（派发班组的班组长，必须附整改后照片） */
    @PostMapping("/{hazardId}/rectify")
    public Result<HazardVO> rectify(@PathVariable Long hazardId, @Valid @RequestBody HazardRectifyRequest req) {
        return Result.ok(hazardService.rectify(hazardId, req));
    }

    /** 复查（MANAGER/SAFETY/SUPERVISOR）：result=1 通过闭环 / 2 驳回重改（须带新期限） */
    @PostMapping("/{hazardId}/inspect")
    public Result<HazardVO> inspect(@PathVariable Long hazardId, @Valid @RequestBody HazardInspectRequest req) {
        return Result.ok(hazardService.inspect(hazardId, req));
    }

    /** 作废（MANAGER；10/20/40 → 50，留全流转记录） */
    @PostMapping("/{hazardId}/void")
    public Result<HazardVO> voidHazard(@PathVariable Long hazardId, @Valid @RequestBody HazardVoidRequest req) {
        return Result.ok(hazardService.voidHazard(hazardId, req));
    }

    /** 催办（MANAGER/SAFETY；同一隐患一天一次） */
    @PostMapping("/{hazardId}/urge")
    public Result<Void> urge(@PathVariable Long hazardId) {
        hazardService.urge(hazardId);
        return Result.ok();
    }
}
