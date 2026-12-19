package com.anxun.safetyloop.service;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.dto.AuditQuery;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.vo.OverviewVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/** 平台总览统计。横切查询，不拆接口/实现。 */
@Service
@RequiredArgsConstructor
public class AdminOverviewService {

    private final ProjectPermissionService permission;
    private final ProjectMapper projectMapper;
    private final SysUserMapper sysUserMapper;
    private final AuditService auditService;

    public OverviewVO overview() {
        permission.requirePlatformAdmin();

        OverviewVO vo = new OverviewVO();
        vo.setProjects(projectStat());
        vo.setUsers(userStat());

        AuditQuery recent = new AuditQuery();
        recent.setPageNum(1);
        recent.setPageSize(10);
        vo.setRecentAudits(auditService.page(recent).getList());
        return vo;
    }

    private OverviewVO.ProjectStat projectStat() {
        OverviewVO.ProjectStat stat = new OverviewVO.ProjectStat();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        long total = 0;
        for (ProjectMapper.StatusRow row : projectMapper.countByStatus()) {
            total += row.getCnt();
            byStatus.put(statusName(row.getStatus()), byStatus.getOrDefault(statusName(row.getStatus()), 0L) + row.getCnt());
        }
        stat.setTotal(total);
        stat.setByStatus(byStatus);
        return stat;
    }

    private OverviewVO.UserStat userStat() {
        OverviewVO.UserStat stat = new OverviewVO.UserStat();
        stat.setTotal(sysUserMapper.selectCount(null));
        stat.setEnabled(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, 1)));
        stat.setDisabled(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, 0)));
        stat.setPlatformAdminCount(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPlatformAdmin, 1).eq(SysUser::getStatus, 1)));
        return stat;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 1 -> "在建";
            case 2 -> "停工";
            case 3 -> "竣工";
            default -> "未知";
        };
    }
}
