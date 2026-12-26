package com.anxun.safetyloop.service.impl;

import com.alibaba.excel.EasyExcel;
import com.anxun.safetyloop.cache.CacheService;
import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.FlowAction;
import com.anxun.safetyloop.common.HazardStateMachine;
import com.anxun.safetyloop.common.HazardStatus;
import com.anxun.safetyloop.common.PageQuery;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.dto.HazardCreateRequest;
import com.anxun.safetyloop.dto.HazardDispatchRequest;
import com.anxun.safetyloop.dto.HazardInspectRequest;
import com.anxun.safetyloop.dto.HazardQuery;
import com.anxun.safetyloop.dto.HazardRectifyRequest;
import com.anxun.safetyloop.dto.HazardVoidRequest;
import com.anxun.safetyloop.entity.Hazard;
import com.anxun.safetyloop.entity.HazardFile;
import com.anxun.safetyloop.entity.HazardFlow;
import com.anxun.safetyloop.entity.InspectRecord;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.entity.ProjectTeam;
import com.anxun.safetyloop.entity.SysDict;
import com.anxun.safetyloop.mapper.HazardFileMapper;
import com.anxun.safetyloop.mapper.HazardFlowMapper;
import com.anxun.safetyloop.mapper.HazardMapper;
import com.anxun.safetyloop.mapper.InspectRecordMapper;
import com.anxun.safetyloop.mapper.ProjectTeamMapper;
import com.anxun.safetyloop.mapper.SysDictMapper;
import com.anxun.safetyloop.messaging.event.HazardEvent;
import com.anxun.safetyloop.messaging.event.HazardEventType;
import com.anxun.safetyloop.messaging.outbox.OutboxEventService;
import com.anxun.safetyloop.permission.DataScope;
import com.anxun.safetyloop.permission.DataScopeContext;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.FileService;
import com.anxun.safetyloop.service.HazardService;
import com.anxun.safetyloop.vo.HazardCreateVO;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.anxun.safetyloop.vo.HazardExportRow;
import com.anxun.safetyloop.vo.HazardStatsVO;
import com.anxun.safetyloop.vo.HazardVO;
import com.anxun.safetyloop.vo.ProjectDashboardVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class HazardServiceImpl implements HazardService {

    private final HazardMapper hazardMapper;
    private final HazardFlowMapper hazardFlowMapper;
    private final HazardFileMapper hazardFileMapper;
    private final InspectRecordMapper inspectRecordMapper;
    private final ProjectTeamMapper projectTeamMapper;
    private final SysDictMapper sysDictMapper;
    private final ProjectPermissionService permission;
    private final CacheService cacheService;
    private final FileService fileService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final OutboxEventService outboxEventService;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ==================== 上报 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HazardCreateVO create(HazardCreateRequest req) {
        log.info("隐患上班：{}", req);
        // 上报权限：班组长禁止（前端方案 §1.3/§3.6），平台管理员也不行（现场动作归项目班子）
        var project = permission.requireProject(req.getProjectId());
        permission.requireRole(project, RoleNames.MANAGER, RoleNames.SAFETY, RoleNames.SUPERVISOR);

        validateDict("hazard_type", req.getHazardTypeCode());
        if (req.getPartCode() != null && !req.getPartCode().isBlank()) {
            validateDict("part", req.getPartCode());
        }
        for (Long fileId : req.getFileIds()) {
            fileService.requireFileExists(fileId);
        }

        Hazard hazard = new Hazard();
        hazard.setHazardNo(nextHazardNo(req.getProjectId(), project.getProjectCode()));
        hazard.setProjectId(req.getProjectId());
        hazard.setTitle(req.getTitle());
        hazard.setDescription(req.getDescription());
        hazard.setHazardTypeCode(req.getHazardTypeCode());
        hazard.setPartCode(req.getPartCode());
        hazard.setLevel(req.getLevel());
        hazard.setLocationText(req.getLocationText());
        hazard.setLng(req.getLng());
        hazard.setLat(req.getLat());
        hazard.setReportUserId(permission.currentUserId());
        hazard.setReportTime(LocalDateTime.now());
        hazard.setStatus(HazardStatus.PENDING_DISPATCH);
        hazard.setRectifyRound(0);
        hazard.setOverdueFlag(0);
        hazard.setEscalateFlag(0);
        hazard.setAiSuggested(req.getAiSuggested());
        hazard.setAiAccepted(req.getAiAccepted() == null ? 0 : (req.getAiAccepted() ? 1 : 0));
        hazard.setVersion(0);
        hazardMapper.insert(hazard);

        attachFiles(hazard.getId(), req.getFileIds(), 1);

        writeFlow(hazard.getProjectId(), hazard.getId(), FlowAction.REPORT,
                null, HazardStatus.PENDING_DISPATCH, null, null);

        auditService.record(req.getProjectId(), "HAZARD", "HAZARD_REPORT", hazard.getId(),
                Map.of("hazardNo", hazard.getHazardNo(), "level", req.getLevel()));

        HazardCreateVO vo = new HazardCreateVO();
        vo.setHazardId(hazard.getId());
        vo.setHazardNo(hazard.getHazardNo());
        vo.setStatus(hazard.getStatus());
        return vo;
    }

    // ==================== 列表 / 详情 ====================

    @Override
    public PageResult<HazardVO> page(HazardQuery query) {
        log.info("隐患查询: {}", query);
        if (query.getProjectId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "projectId 必填");
        }
        DataScopeContext scope = readScope(query.getProjectId());
        if (scope.scope() == DataScope.NONE) {
            return PageResult.of(0, query.pageNumOrDefault(), query.pageSizeOrDefault(), List.of());
        }
        // P1-2 关键：班组长视角强制覆盖 assigneeTeamId，前端传什么都没用
        if (scope.teamRestricted()) {
            query.setAssigneeTeamId(scope.teamId());
        }

        Page<HazardVO> page = new Page<>(query.pageNumOrDefault(), query.pageSizeOrDefault());
        Page<HazardVO> result = hazardMapper.selectHazardPage(page, query);
        result.getRecords().forEach(vo -> fill(vo, scope));
        return PageResult.of(result);
    }

    @Override
    public HazardDetailVO detail(Long hazardId) {
        HazardVO vo = hazardMapper.selectHazardDetail(hazardId);
        if (vo == null) {
            throw new BizException(ResultCode.HAZARD_NOT_FOUND);
        }
        DataScopeContext scope = readScope(vo.getProjectId());
        // 班组长只能看"派给自己班组"的隐患（含未派发的也看不到：任务关联范围）
        if (scope.teamRestricted()) {
            if (vo.getAssigneeTeamId() == null || !vo.getAssigneeTeamId().equals(scope.teamId())) {
                throw new BizException(ResultCode.HAZARD_NOT_YOURS);
            }
        }

        fill(vo, scope);

        HazardDetailVO detail = new HazardDetailVO();
        detail.setHazard(vo);
        List<HazardDetailVO.FlowVO> flows = hazardFlowMapper.listTimeline(hazardId);
        // actionName / operatorRoleName 是"算出来的"展示字段，SQL 不翻译，统一在这里补
        flows.forEach(f -> {
            f.setActionName(FlowAction.name(f.getActionCode()));
            f.setOperatorRoleName(RoleNames.of(f.getOperatorRole()));
        });
        detail.setFlows(flows);
        List<HazardDetailVO.InspectVO> inspects = inspectRecordMapper.listByHazardId(hazardId);
        inspects.forEach(i -> i.setResultName(i.getResult() != null && i.getResult() == 1 ? "通过" : "驳回"));
        detail.setInspects(inspects);
        detail.setFiles(buildFileGroups(hazardId));
        return detail;
    }

    // ==================== 派发 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HazardVO dispatch(Long hazardId, HazardDispatchRequest req) {
        log.info("隐患派发：{},{}",hazardId,req);
        Hazard hazard = loadHazard(hazardId);
        var project = permission.requireProject(hazard.getProjectId());
        permission.requireRole(project, RoleNames.MANAGER, RoleNames.SAFETY);

        int from = hazard.getStatus();
        int toStatus = HazardStateMachine.transit(from, HazardStateMachine.DISPATCH);

        ProjectTeam team = projectTeamMapper.selectById(req.getTeamId());
        if (team == null || !hazard.getProjectId().equals(team.getProjectId())) {
            throw new BizException(ResultCode.TEAM_NOT_IN_PROJECT);
        }
        if (team.getLeaderUserId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "该班组未设置负责人，请先在班组管理中指定班组长");
        }
        if (req.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCode.PARAM_ERROR, "整改期限必须晚于当前时间");
        }

        // 1. 更新隐患状态及责任人
        hazard.setStatus(toStatus);
        hazard.setAssigneeTeamId(team.getId());
        hazard.setAssigneeUserId(team.getLeaderUserId());
        hazard.setDeadline(req.getDeadline());
        if (hazardMapper.updateById(hazard) == 0) {
            // 乐观锁失守：并发派发/驳回抢跑（contract 40002）
            throw new BizException(ResultCode.HAZARD_ALREADY_DISPATCHED);
        }

        // 2. 写入流程记录
        writeFlow(hazard.getProjectId(), hazardId, FlowAction.DISPATCH, from, toStatus,
                req.getRemark(), req.getDeadline());

        // 3. 写入审计日志
        auditService.record(hazard.getProjectId(), "HAZARD", "HAZARD_DISPATCH", hazardId, Map.of(
                "teamId", team.getId(), "assigneeUserId", team.getLeaderUserId(),
                "deadline", String.valueOf(req.getDeadline())));

        // 4. 写入Outbox
        Long operatorId = permission.currentUserId();
        appendHazardEvent(
                HazardEventType.DISPATCHED,
                hazard,
                operatorId,
                operatorId,
                null
        );
        return refreshed(hazardId, hazard.getProjectId());
    }

    // ==================== 整改提交 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HazardVO rectify(Long hazardId, HazardRectifyRequest req) {
        log.info("隐患整改提交：{},{}",hazardId,req);
        Hazard hazard = loadHazard(hazardId);
        permission.requireProject(hazard.getProjectId());
        ProjectMember member = permission.requireMember(hazard.getProjectId());

        // 只有"该隐患派发班组的班组长"能提交整改
        if (!RoleNames.TEAM_LEADER.equals(member.getRoleCode())
                || hazard.getAssigneeTeamId() == null
                || !hazard.getAssigneeTeamId().equals(member.getTeamId())) {
            throw new BizException(ResultCode.HAZARD_NOT_YOURS);
        }

        int from = hazard.getStatus();
        int toStatus = HazardStateMachine.transit(from, HazardStateMachine.RECTIFY);

        // 校验整改照片
        for (Long fileId : req.getFileIds()) {
            fileService.requireFileExists(fileId);
        }

        // 1. 更新隐患状态和整改轮次
        hazard.setStatus(toStatus);
        hazard.setRectifyRound(hazard.getRectifyRound() + 1);
        if (hazardMapper.updateById(hazard) == 0) {
            throw new BizException(ResultCode.HAZARD_CONCURRENT_CONFLICT);
        }

        // 2. 关联整改照片
        attachFiles(hazardId, req.getFileIds(), 2);

        // 3. 写入流程记录
        writeFlow(hazard.getProjectId(), hazardId, FlowAction.RECTIFY, from, toStatus, req.getRemark(), null);

        // 4. 写入审计
        auditService.record(hazard.getProjectId(), "HAZARD", "HAZARD_RECTIFY", hazardId,
                Map.of("round", hazard.getRectifyRound(), "files", req.getFileIds().size()));

        // 5. 获取最近一次派发人
        Long dispatchOperatorId =
                hazardFlowMapper.selectLatestOperatorIdByAction(
                        hazardId,
                        FlowAction.DISPATCH
                );

        // 6. 写入 Outbox
        Long operatorId = permission.currentUserId();

        appendHazardEvent(
                HazardEventType.RECTIFIED,
                hazard,
                operatorId,
                dispatchOperatorId,
                operatorId
        );
        return refreshed(hazardId, hazard.getProjectId());
    }

    // ==================== 复查 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HazardVO inspect(Long hazardId, HazardInspectRequest req) {
        log.info("隐患复查：{},{}",hazardId,req);
        Hazard hazard = loadHazard(hazardId);
        permission.requireProject(hazard.getProjectId());
        ProjectMember member = permission.requireRole(hazard.getProjectId(),
                RoleNames.MANAGER, RoleNames.SAFETY, RoleNames.SUPERVISOR);

        boolean pass = req.getResult() == 1;
        String action = pass ? HazardStateMachine.INSPECT_PASS : HazardStateMachine.INSPECT_REJECT;
        int from = hazard.getStatus();
        int toStatus = HazardStateMachine.transit(from, action);

        if (!pass) {
            if (req.getNewDeadline() == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "驳回时必须设置新的整改期限");
            }
            if (req.getNewDeadline().isBefore(LocalDateTime.now())) {
                throw new BizException(ResultCode.PARAM_ERROR, "新整改期限必须晚于当前时间");
            }
        }

        if (pass) {
            hazard.setStatus(toStatus);
            hazard.setClosedTime(LocalDateTime.now());
        } else {
            hazard.setStatus(toStatus);
            hazard.setDeadline(req.getNewDeadline());
        }
        if (hazardMapper.updateById(hazard) == 0) {
            throw new BizException(ResultCode.HAZARD_CONCURRENT_CONFLICT);
        }

        // 复查记录（结构化留档，统计一次通过率用）
        InspectRecord record = new InspectRecord();
        record.setHazardId(hazardId);
        record.setRound(hazard.getRectifyRound());
        record.setInspectorId(permission.currentUserId());
        record.setResult(req.getResult());
        record.setRemark(req.getRemark());
        record.setFileIds(toJson(req.getFileIds()));
        inspectRecordMapper.insert(record);

        if (req.getFileIds() != null && !req.getFileIds().isEmpty()) {
            for (Long fileId : req.getFileIds()) {
                fileService.requireFileExists(fileId);
            }
            attachFiles(hazardId, req.getFileIds(), 3);
        }

        writeFlow(hazard.getProjectId(), hazardId, action, from, toStatus,
                req.getRemark(), pass ? null : req.getNewDeadline());

        auditService.record(hazard.getProjectId(), "HAZARD", pass ? "HAZARD_INSPECT_PASS" : "HAZARD_INSPECT_REJECT",
                hazardId, Map.of("round", hazard.getRectifyRound(), "remark", s(req.getRemark())));

        // 写入审计日志后，增加 Outbox 事件
        Long operatorId = permission.currentUserId();
        if (pass) {
            // 查询最近一次整改提交人
            Long rectifyOperatorId =
                    hazardFlowMapper.selectLatestOperatorIdByAction(
                            hazardId,
                            FlowAction.RECTIFY
                    );

            // 复查通过，隐患闭环
            appendHazardEvent(
                    HazardEventType.CLOSED,
                    hazard,
                    operatorId,
                    null,
                    rectifyOperatorId
            );

        } else {

            // 复查驳回，重新整改
            appendHazardEvent(
                    HazardEventType.REJECTED,
                    hazard,
                    operatorId,
                    null,
                    null
            );
        }
        return refreshed(hazardId, hazard.getProjectId());
    }

    // ==================== 作废 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HazardVO voidHazard(Long hazardId, HazardVoidRequest req) {
        log.info("隐患作废{},{}",hazardId,req);
        Hazard hazard = loadHazard(hazardId);
        permission.requireProject(hazard.getProjectId());
        permission.requireRole(hazard.getProjectId(), RoleNames.MANAGER);

        int from = hazard.getStatus();
        int toStatus = HazardStateMachine.transit(from, HazardStateMachine.VOID);

        hazard.setStatus(toStatus);
        hazard.setVoidReason(req.getReason());
        if (hazardMapper.updateById(hazard) == 0) {
            throw new BizException(ResultCode.HAZARD_CONCURRENT_CONFLICT);
        }

        writeFlow(hazard.getProjectId(), hazardId, FlowAction.VOID, from, toStatus, req.getReason(), null);

        auditService.record(hazard.getProjectId(), "HAZARD", "HAZARD_VOID", hazardId,
                Map.of("fromStatus", from, "reason", s(req.getReason())));
        return refreshed(hazardId, hazard.getProjectId());
    }

    // ==================== 催办 ====================

    @Override
    public void urge(Long hazardId) {
        log.info("隐患催办：{}",hazardId);
        Hazard hazard = loadHazard(hazardId);
        permission.requireProject(hazard.getProjectId());
        permission.requireRole(hazard.getProjectId(), RoleNames.MANAGER, RoleNames.SAFETY);

        if (!HazardStateMachine.canTransit(hazard.getStatus(), HazardStateMachine.URGE)) {
            throw new BizException(ResultCode.HAZARD_STATE_NOT_ALLOWED, "只有整改中的隐患可以催办");
        }

        // SETNX 幂等：同一隐患一天只能催一次（并发下两个请求只有一个能写进去）
        String key = "urge:" + hazardId + ":" + LocalDate.now().format(DAY);
        if (!cacheService.setIfAbsent(key, "1", Duration.ofDays(1))) {
            throw new BizException(ResultCode.URGE_TOO_FREQUENT);
        }

        writeFlow(hazard.getProjectId(), hazardId, FlowAction.URGE, hazard.getStatus(), hazard.getStatus(), null, null);

        auditService.record(hazard.getProjectId(), "HAZARD", "HAZARD_URGE", hazardId, null);
    }

    // ==================== 待办 / 统计 / 工作台 / 导出 ====================

    @Override
    public PageResult<HazardVO> todo(Long projectId, PageQuery query) {
        permission.requireProject(projectId);
        DataScopeContext scope = readScope(projectId);
        if (scope.teamRestricted()) {
            Page<HazardVO> page = new Page<>(query.pageNumOrDefault(), query.pageSizeOrDefault());
            Page<HazardVO> result = hazardMapper.selectTodoPage(page, projectId, scope.teamId());
            result.getRecords().forEach(vo -> fill(vo, scope));
            return PageResult.of(result);
        }
        // 平台管理员没有待办（不承担现场任务）；成员看到待复查
        if (scope.roleCode() == null) {
            return PageResult.of(0, query.pageNumOrDefault(), query.pageSizeOrDefault(), List.of());
        }
        Page<HazardVO> page = new Page<>(query.pageNumOrDefault(), query.pageSizeOrDefault());
        Page<HazardVO> result = hazardMapper.selectTodoPage(page, projectId, null);
        result.getRecords().forEach(vo -> fill(vo, scope));
        return PageResult.of(result);
    }

    @Override
    public HazardStatsVO stats(Long projectId) {
        DataScopeContext scope = readScope(projectId);
        Long teamId = scope.teamRestricted() ? scope.teamId() : null;

        Map<Integer, Long> byStatus = hazardMapper.countByStatus(projectId, teamId).stream()
                .collect(Collectors.toMap(c -> Integer.valueOf(c.getItem()), c -> c.getCnt()));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long closed = byStatus.getOrDefault(HazardStatus.CLOSED, 0L);
        long voided = byStatus.getOrDefault(HazardStatus.VOID, 0L);

        HazardStatsVO vo = new HazardStatsVO();
        vo.setTotal(total);
        vo.setOpenCount(HazardStatus.OPEN_STATUS.stream()
                .mapToLong(s -> byStatus.getOrDefault(s, 0L)).sum());
        vo.setClosedCount(closed);
        vo.setOverdueCount(hazardMapper.countOverdue(projectId, teamId));
        vo.setCloseRate(rate(closed, total - voided));
        vo.setByStatus(translateStatus(byStatus));
        vo.setByType(translateType(hazardMapper.countByType(projectId, teamId)));
        vo.setByTeam(hazardMapper.countByTeam(projectId, teamId).stream().map(tc -> {
            HazardStatsVO.TeamCount tcVo = new HazardStatsVO.TeamCount();
            tcVo.setTeamId(tc.getTeamId());
            tcVo.setTeamName(tc.getTeamName());
            tcVo.setTotal(tc.getTotal());
            tcVo.setOpenCount(tc.getOpenCount());
            return tcVo;
        }).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public ProjectDashboardVO dashboard(Long projectId) {
        DataScopeContext scope = readScope(projectId);
        Long teamId = scope.teamRestricted() ? scope.teamId() : null;

        Map<Integer, Long> byStatus = hazardMapper.countByStatus(projectId, teamId).stream()
                .collect(Collectors.toMap(c -> Integer.valueOf(c.getItem()), c -> c.getCnt()));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long closed = byStatus.getOrDefault(HazardStatus.CLOSED, 0L);
        long voided = byStatus.getOrDefault(HazardStatus.VOID, 0L);

        ProjectDashboardVO vo = new ProjectDashboardVO();
        vo.setTotal(total);
        vo.setPendingDispatch(byStatus.getOrDefault(HazardStatus.PENDING_DISPATCH, 0L));
        vo.setRectifying(byStatus.getOrDefault(HazardStatus.RECTIFYING, 0L)
                + byStatus.getOrDefault(HazardStatus.ESCALATED, 0L));
        vo.setPendingInspect(byStatus.getOrDefault(HazardStatus.PENDING_INSPECT, 0L));
        vo.setClosed(closed);
        vo.setVoided(voided);
        vo.setOverdue(hazardMapper.countOverdue(projectId, teamId));
        vo.setCloseRate(rate(closed, total - voided));

        vo.setByLevel(hazardMapper.countByLevel(projectId, teamId).stream()
                .collect(Collectors.toMap(c -> c.getItem(), c -> c.getCnt(), (a, b) -> a, LinkedHashMap::new)));

        vo.setByType(translateDashboardType(hazardMapper.countByType(projectId, teamId)));

        vo.setByTeam(hazardMapper.countByTeam(projectId, teamId).stream().map(tc -> {
            ProjectDashboardVO.TeamStat ts = new ProjectDashboardVO.TeamStat();
            ts.setTeamId(tc.getTeamId());
            ts.setTeamName(tc.getTeamName());
            ts.setTotal(tc.getTotal());
            ts.setOpenCount(tc.getOpenCount());
            return ts;
        }).collect(Collectors.toList()));

        vo.setTrend(buildTrend(projectId));

        // 最近 5 条（班组长=本班组视角）
        HazardQuery recentQuery = new HazardQuery();
        recentQuery.setProjectId(projectId);
        if (teamId != null) {
            recentQuery.setAssigneeTeamId(teamId);
        }
        Page<HazardVO> recentPage = hazardMapper.selectHazardPage(new Page<>(1, 5), recentQuery);
        recentPage.getRecords().forEach(h -> fill(h, scope));
        vo.setRecent(recentPage.getRecords());

        // 我的待办数
        if (scope.teamRestricted()) {
            vo.setMyTodoCount(hazardMapper.selectTodoPage(new Page<>(1, 1, false), projectId, scope.teamId()).getTotal());
        } else if (scope.roleCode() != null) {
            vo.setMyTodoCount(hazardMapper.selectTodoPage(new Page<>(1, 1, false), projectId, null).getTotal());
        } else {
            vo.setMyTodoCount(0);
        }
        return vo;
    }

    @Override
    public void export(Long projectId, HazardQuery query, HttpServletResponse response) {
        permission.requireProject(projectId);
        DataScopeContext scope = readScope(projectId);
        if (RoleNames.TEAM_LEADER.equals(scope.roleCode())) {
            throw new BizException(ResultCode.NO_PERMISSION, "班组长无导出权限");
        }
        query.setProjectId(projectId);
        if (scope.teamRestricted()) {
            query.setAssigneeTeamId(scope.teamId());
        }

        // 分页取全量（单页被 PaginationInnerInterceptor 限到 100，翻页拼齐，上限 5000 防失控）
        List<HazardVO> all = new ArrayList<>();
        long pageNum = 1;
        while (all.size() < 5000) {
            Page<HazardVO> page = hazardMapper.selectHazardPage(new Page<>(pageNum, 100), query);
            all.addAll(page.getRecords());
            if (page.getPages() <= pageNum || page.getRecords().isEmpty()) {
                break;
            }
            pageNum++;
        }

        List<HazardExportRow> rows = all.stream().map(vo -> {
            HazardExportRow row = new HazardExportRow();
            row.setHazardNo(vo.getHazardNo());
            row.setHazardTypeName(vo.getHazardTypeName());
            row.setLevelName(HazardVO.levelName(vo.getLevel()));
            row.setStatusName(HazardVO.statusName(vo.getStatus()));
            row.setTitle(vo.getTitle());
            row.setReportUserName(vo.getReportUserName());
            row.setReportTime(vo.getReportTime());
            row.setAssigneeTeamName(vo.getAssigneeTeamName());
            row.setAssigneeUserName(vo.getAssigneeUserName());
            row.setDeadline(vo.getDeadline());
            row.setOverdue(Boolean.TRUE.equals(vo.getOverdue()) ? "是" : "否");
            row.setClosedTime(vo.getClosedTime());
            return row;
        }).collect(Collectors.toList());

        String fileName = "hazard_export_" + LocalDateTime.now().format(DAY) + ".xlsx";
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            response.setHeader("Content-Disposition",
                    "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
            EasyExcel.write(response.getOutputStream(), HazardExportRow.class)
                    .sheet("隐患台账")
                    .doWrite(rows);
        } catch (IOException e) {
            throw new BizException(ResultCode.SYSTEM_ERROR, "导出失败");
        }

        auditService.record(projectId, "EXPORT", "HAZARD_EXPORT", projectId,
                Map.of("rows", rows.size()));
    }

    // ==================== 内部工具 ====================

    /** 读权限 + 数据范围（404 → 403 → scope 顺序固定） */
    private DataScopeContext readScope(Long projectId) {
        permission.requireProject(projectId);
        ProjectMember member = permission.requireReadAccess(projectId);
        return permission.scopeOf(member);
    }

    private Hazard loadHazard(Long hazardId) {
        Hazard hazard = hazardMapper.selectById(hazardId);
        if (hazard == null) {
            throw new BizException(ResultCode.HAZARD_NOT_FOUND);
        }
        return hazard;
    }

    private HazardVO refreshed(Long hazardId, Long projectId) {
        HazardVO vo = hazardMapper.selectHazardDetail(hazardId);
        if (vo != null) {
            permission.requireProject(projectId);
            ProjectMember member = permission.requireReadAccess(projectId);
            fill(vo, permission.scopeOf(member));
        }
        return vo;
    }

    /** 填充 VO 的计算字段：状态名/等级名/逾期/可用动作（按角色过滤） */
    private void fill(HazardVO vo, DataScopeContext scope) {
        vo.setStatusName(HazardStatus.name(vo.getStatus()));
        vo.setLevelName(HazardVO.levelName(vo.getLevel()));
        boolean open = HazardStatus.OPEN_STATUS.contains(vo.getStatus());
        vo.setOverdue(open && vo.getDeadline() != null && vo.getDeadline().isBefore(LocalDateTime.now()));
        vo.setEscalated(vo.getStatus() == HazardStatus.ESCALATED);
        vo.setActions(visibleActions(vo, scope));
    }

    /**
     * 状态机给出的动作 ∩ 当前角色可执行的动作。
     * 前端拿 actions 直接渲染按钮，不需要再抄一遍角色规则（两处规则必然漂移）。
     * 平台管理员（roleCode=null）拿不到任何动作——只读监督。
     */
    private List<String> visibleActions(HazardVO vo, DataScopeContext scope) {
        String role = scope.roleCode();
        if (role == null) {
            return List.of();
        }
        Set<String> stateActions = HazardStateMachine.actionsOf(vo.getStatus());
        List<String> visible = new ArrayList<>();
        for (String action : stateActions) {
            switch (action) {
                case HazardStateMachine.DISPATCH ->
                        addIf(role, visible, action, RoleNames.MANAGER, RoleNames.SAFETY);
                case HazardStateMachine.RECTIFY -> {
                    if (RoleNames.TEAM_LEADER.equals(role)
                            && vo.getAssigneeTeamId() != null
                            && vo.getAssigneeTeamId().equals(scope.teamId())) {
                        visible.add(action);
                    }
                }
                case HazardStateMachine.INSPECT_PASS, HazardStateMachine.INSPECT_REJECT ->
                        addIf(role, visible, action, RoleNames.MANAGER, RoleNames.SAFETY, RoleNames.SUPERVISOR);
                case HazardStateMachine.VOID -> addIf(role, visible, action, RoleNames.MANAGER);
                case HazardStateMachine.URGE -> addIf(role, visible, action, RoleNames.MANAGER, RoleNames.SAFETY);
                // ESCALATE 是系统定时任务专用，任何前端角色都不可见
                default -> { }
            }
        }
        return visible;
    }

    private void addIf(String role, List<String> target, String action, String... allowedRoles) {
        for (String allowed : allowedRoles) {
            if (allowed.equals(role)) {
                target.add(action);
                return;
            }
        }
    }

    private void attachFiles(Long hazardId, List<Long> fileIds, int fileType) {
        int sort = 0;
        for (Long fileId : fileIds) {
            HazardFile hf = new HazardFile();
            hf.setHazardId(hazardId);
            hf.setFileId(fileId);
            hf.setFileType(fileType);
            hf.setSort(sort++);
            hazardFileMapper.insert(hf);
        }
    }

    private void writeFlow(Long projectId, Long hazardId, String action, Integer from, Integer to,
                           String remark, LocalDateTime newDeadline) {
        HazardFlow flow = new HazardFlow();
        flow.setHazardId(hazardId);
        flow.setActionCode(action);
        flow.setFromStatus(from);
        flow.setToStatus(to);
        flow.setOperatorId(permission.currentUserId());
        flow.setOperatorRole(permission.roleOf(projectId));
        flow.setRemark(remark);
        flow.setNewDeadline(newDeadline);
        hazardFlowMapper.insert(flow);
    }

    private void validateDict(String dictType, String code) {
        List<SysDict> list = sysDictMapper.listByType(dictType);
        boolean ok = list.stream().anyMatch(d -> d.getCode().equals(code));
        if (!ok) {
            throw new BizException(ResultCode.DICT_CODE_INVALID, "字典编码不存在: " + code);
        }
    }

    /** 单号：{projectCode}-HZ-{yyyyMMdd}-{4位序号}，序号走缓存原子自增；撞唯一索引就顺延重试 */
    private String nextHazardNo(Long projectId, String projectCode) {
        String day = LocalDate.now().format(DAY);
        String key = "hazard:no:" + projectId + ":" + day;
        for (int i = 0; i < 5; i++) {
            long seq = cacheService.increment(key, Duration.ofDays(2));
            String no = projectCode + "-HZ-" + day + "-" + String.format("%04d", seq);
            if (hazardMapper.existsByNo(no) == 0) {
                return no;
            }
        }
        throw new BizException(ResultCode.SYSTEM_ERROR, "单号生成冲突，请重试");
    }

    private List<HazardDetailVO.FileGroupVO> buildFileGroups(Long hazardId) {
        List<HazardFileMapper.HazardFileItem> items = hazardFileMapper.listByHazardId(hazardId);
        Map<Integer, List<HazardFileMapper.HazardFileItem>> grouped = items.stream()
                .collect(Collectors.groupingBy(HazardFileMapper.HazardFileItem::getFileType,
                        LinkedHashMap::new, Collectors.toList()));
        List<HazardDetailVO.FileGroupVO> result = new ArrayList<>();
        for (int type : List.of(1, 2, 3)) {
            HazardDetailVO.FileGroupVO group = new HazardDetailVO.FileGroupVO();
            group.setFileType(type);
            group.setFileTypeName(fileTypeName(type));
            List<HazardFileMapper.HazardFileItem> groupItems = grouped.getOrDefault(type, List.of());
            List<HazardDetailVO.FileItemVO> fileItems = new ArrayList<>();
            for (HazardFileMapper.HazardFileItem item : groupItems) {
                HazardDetailVO.FileItemVO fileItem = new HazardDetailVO.FileItemVO();
                fileItem.setFileId(item.getFileId());
                fileItem.setFileName(item.getFileName());
                try {
                    fileItem.setUrl(fileService.presign(item.getFileId()).getUrl());
                } catch (Exception e) {
                    // 单张图签发失败不拖垮整个详情
                    log.warn("详情图片预签名失败 fileId={}: {}", item.getFileId(), e.getMessage());
                }
                fileItems.add(fileItem);
            }
            group.setItems(fileItems);
            result.add(group);
        }
        return result;
    }

    private String fileTypeName(int type) {
        return switch (type) {
            case 1 -> "上报照片";
            case 2 -> "整改后照片";
            case 3 -> "复查照片";
            default -> "附件";
        };
    }

    private Map<String, Long> translateStatus(Map<Integer, Long> byStatus) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (int status : List.of(10, 20, 30, 40, 50, 60)) {
            long count = byStatus.getOrDefault(status, 0L);
            if (count > 0) {
                result.put(HazardStatus.name(status), count);
            }
        }
        return result;
    }

    private List<HazardStatsVO.TypeCount> translateType(List<HazardMapper.ItemCount> counts) {
        Map<String, String> names = sysDictMapper.listByType("hazard_type").stream()
                .collect(Collectors.toMap(SysDict::getCode, SysDict::getName));
        return counts.stream().map(c -> {
            HazardStatsVO.TypeCount tc = new HazardStatsVO.TypeCount();
            tc.setCode(c.getItem());
            tc.setName(names.getOrDefault(c.getItem(), c.getItem()));
            tc.setCount(c.getCnt());
            return tc;
        }).collect(Collectors.toList());
    }

    private List<ProjectDashboardVO.TypeCount> translateDashboardType(List<HazardMapper.ItemCount> counts) {
        Map<String, String> names = sysDictMapper.listByType("hazard_type").stream()
                .collect(Collectors.toMap(SysDict::getCode, SysDict::getName));
        return counts.stream().map(c -> {
            ProjectDashboardVO.TypeCount tc = new ProjectDashboardVO.TypeCount();
            tc.setCode(c.getItem());
            tc.setName(names.getOrDefault(c.getItem(), c.getItem()));
            tc.setCount(c.getCnt());
            return tc;
        }).collect(Collectors.toList());
    }

    private List<ProjectDashboardVO.TrendPoint> buildTrend(Long projectId) {
        Map<LocalDate, Long> report = hazardMapper.countReportTrend(projectId, 14).stream()
                .collect(Collectors.toMap(HazardMapper.DayCount::getDay, HazardMapper.DayCount::getCnt));
        Map<LocalDate, Long> close = hazardMapper.countCloseTrend(projectId, 14).stream()
                .collect(Collectors.toMap(HazardMapper.DayCount::getDay, HazardMapper.DayCount::getCnt));
        List<ProjectDashboardVO.TrendPoint> trend = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            ProjectDashboardVO.TrendPoint point = new ProjectDashboardVO.TrendPoint();
            point.setDate(day.toString());
            point.setReport(report.getOrDefault(day, 0L));
            point.setClose(close.getOrDefault(day, 0L));
            trend.add(point);
        }
        return trend;
    }

    private double rate(long closed, long effective) {
        if (effective <= 0) {
            return 0.0;
        }
        return Math.round(closed * 1000.0 / effective) / 10.0;
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String s(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    /**
     * 构造隐患业务事件，并写入 Outbox。
     *
     * 必须在现有业务事务中调用。
     * 这里只写 MySQL，不发送 RabbitMQ。
     */
    private void appendHazardEvent(
            String eventType,
            Hazard hazard,
            Long actorUserId,
            Long dispatchOperatorId,
            Long rectifyOperatorId
    ) {

        HazardEvent event = new HazardEvent(
                UUID.randomUUID().toString(),
                eventType,
                hazard.getProjectId(),
                hazard.getId(),
                hazard.getHazardNo(),
                hazard.getTitle(),
                hazard.getStatus(),
                hazard.getRectifyRound(),
                hazard.getDeadline(),
                actorUserId,
                hazard.getReportUserId(),
                hazard.getAssigneeUserId(),
                hazard.getAssigneeTeamId(),
                dispatchOperatorId,
                rectifyOperatorId,
                LocalDateTime.now()
        );

        outboxEventService.append(event);
    }
}
