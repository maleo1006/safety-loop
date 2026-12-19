package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.dto.LoginRequest;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.security.JwtUtil;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.service.AuthService;
import com.anxun.safetyloop.vo.LoginVO;
import com.anxun.safetyloop.vo.MeVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.UserBriefVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final SysUserMapper userMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectMapper projectMapper;
    private final JwtUtil jwtUtil;

    @Override
    public LoginVO login(LoginRequest req) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));

        // 统一提示"账号或密码错误"，不区分是账号不存在还是密码错——避免被枚举账号
        if (user == null || !PASSWORD_ENCODER.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.UNAUTHORIZED, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.NO_PERMISSION, "账号已被禁用，请联系管理员");
        }

        String token = jwtUtil.generate(user.getId(), user.getUsername());

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setExpiresIn(Math.toIntExact(jwtUtil.getExpireSeconds()));
        vo.setUser(UserBriefVO.of(user.getId(), user.getUsername(), user.getRealName(), user.getJobTitle()));
        return vo;
    }

    @Override
    public MeVO me() {
        Long userId = UserContext.getUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        boolean platformAdmin = user.getPlatformAdmin() != null && user.getPlatformAdmin() == 1;

        MeVO vo = new MeVO();
        vo.setUser(UserBriefVO.of(user.getId(), user.getUsername(), user.getRealName(), user.getJobTitle()));
        vo.setPlatformAdmin(platformAdmin);

        // 平台管理员：全平台项目台账（roleCode=null，前端据此隐藏项目内写按钮）；
        // 普通用户：自己参与的项目 + 各项目角色（前端据此生成菜单）
        List<ProjectRoleVO> projects;
        if (platformAdmin) {
            projects = projectMapper.listAllForPlatformAdmin();
            projects.forEach(p -> p.setRoleName(RoleNames.PLATFORM_ADMIN_LABEL));
        } else {
            projects = projectMemberMapper.listMyProjects(userId);
            projects.forEach(p -> p.setRoleName(RoleNames.of(p.getRoleCode())));
        }
        vo.setProjects(projects);
        return vo;
    }
}
