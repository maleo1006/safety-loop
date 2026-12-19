package com.anxun.safetyloop.permission;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.security.LoginUser;
import com.anxun.safetyloop.security.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 权限判定顺序与读写分界（P1-5 / P0 边界用例，Review 文档 §阶段一 测试清单核心项）。
 * 全部 mock Mapper，不依赖数据库。
 */
class ProjectPermissionServiceTest {

    private ProjectMapper projectMapper;
    private ProjectMemberMapper projectMemberMapper;
    private ProjectPermissionService permission;

    private static final Long PROJECT_ID = 2001L;

    @BeforeEach
    void setup() {
        projectMapper = mock(ProjectMapper.class);
        projectMemberMapper = mock(ProjectMemberMapper.class);
        permission = new ProjectPermissionService(projectMapper, projectMemberMapper);
    }

    @AfterEach
    void cleanup() {
        UserContext.clear();
    }

    private void login(Long userId, boolean platformAdmin) {
        UserContext.set(new LoginUser(userId, "tester", "测试", platformAdmin));
    }

    // ==================== P1-5：404 优先于 403 ====================

    @Test
    void 项目不存在_先404_不泄露权限信息给非成员() {
        login(999L, false); // 非成员非管理员
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(null);

        assertThatThrownBy(() -> permission.requireReadAccess(PROJECT_ID))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode())
                        .isEqualTo(30001)); // PROJECT_NOT_FOUND → HTTP 404
    }

    @Test
    void 项目不存在_平台管理员也是404() {
        login(1001L, true);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(null);

        assertThatThrownBy(() -> permission.requireReadAccess(PROJECT_ID))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode()).isEqualTo(30001));
    }

    // ==================== 读写分界 ====================

    @Test
    void 成员可读() {
        login(1002L, false);
        ProjectMember member = member(RoleNames.SAFETY);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(projectMemberMapper.findMember(1002L, PROJECT_ID)).thenReturn(member);

        assertThat(permission.requireReadAccess(PROJECT_ID)).isSameAs(member);
    }

    @Test
    void 平台管理员可跨项目读_返回null表示无项目角色() {
        login(1001L, true);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(projectMemberMapper.findMember(1001L, PROJECT_ID)).thenReturn(null);

        assertThat(permission.requireReadAccess(PROJECT_ID)).isNull();
    }

    @Test
    void 非成员非管理员读_403() {
        login(999L, false);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(projectMemberMapper.findMember(999L, PROJECT_ID)).thenReturn(null);

        assertThatThrownBy(() -> permission.requireReadAccess(PROJECT_ID))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode()).isEqualTo(30002)); // 403
    }

    @Test
    void 平台管理员写_被拦_读放行写不豁免() {
        login(1001L, true);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(projectMemberMapper.findMember(1001L, PROJECT_ID)).thenReturn(null);

        // 读 OK
        assertThat(permission.requireReadAccess(PROJECT_ID)).isNull();
        // 写 403：平台管理员不代替项目角色做业务动作
        assertThatThrownBy(() -> permission.requireMember(PROJECT_ID))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode()).isEqualTo(20003));
    }

    @Test
    void 角色不足_403() {
        login(1004L, false); // SUPERVISOR
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(projectMemberMapper.findMember(1004L, PROJECT_ID)).thenReturn(member(RoleNames.SUPERVISOR));

        // 监理派发（只允许 MANAGER/SAFETY）→ 403（监理不派发的矩阵落点）
        assertThatThrownBy(() -> permission.requireRole(PROJECT_ID, RoleNames.MANAGER, RoleNames.SAFETY))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode()).isEqualTo(20003));
    }

    // ==================== DataScope（P1-2） ====================

    @Test
    void 数据范围_班组长限定本班组() {
        ProjectMember leader = member(RoleNames.TEAM_LEADER);
        leader.setTeamId(2101L);
        DataScopeContext scope = permission.scopeOf(leader);
        assertThat(scope.scope()).isEqualTo(DataScope.ASSIGNED_TEAM);
        assertThat(scope.teamId()).isEqualTo(2101L);
    }

    @Test
    void 数据范围_其他角色看全项目() {
        assertThat(permission.scopeOf(member(RoleNames.SAFETY)).scope()).isEqualTo(DataScope.PROJECT_ALL);
        assertThat(permission.scopeOf(member(RoleNames.SUPERVISOR)).scope()).isEqualTo(DataScope.PROJECT_ALL);
        assertThat(permission.scopeOf(member(RoleNames.MANAGER)).scope()).isEqualTo(DataScope.PROJECT_ALL);
    }

    @Test
    void 数据范围_平台管理员只读视图_全项目_无角色() {
        DataScopeContext scope = permission.scopeOf(null); // 平台管理员（requireReadAccess 返回 null）
        assertThat(scope.scope()).isEqualTo(DataScope.PROJECT_ALL);
        assertThat(scope.roleCode()).isNull();
    }

    @Test
    void 数据范围_班组长未绑班组_降级NONE不放全量() {
        ProjectMember leader = member(RoleNames.TEAM_LEADER);
        leader.setTeamId(null);
        assertThat(permission.scopeOf(leader).scope()).isEqualTo(DataScope.NONE);
    }

    // ==================== 工具 ====================

    private Project project() {
        Project p = new Project();
        p.setId(PROJECT_ID);
        p.setProjectName("测试项目");
        return p;
    }

    private ProjectMember member(String role) {
        ProjectMember m = new ProjectMember();
        m.setId(1L);
        m.setProjectId(PROJECT_ID);
        m.setUserId(1002L);
        m.setRoleCode(role);
        m.setStatus(1);
        return m;
    }
}
