package com.anxun.safetyloop.service;

import com.anxun.safetyloop.dto.MemberAddRequest;
import com.anxun.safetyloop.dto.MemberRoleRequest;

/**
 * 项目成员关系管理（v1.2 权限模型：**统一由平台管理员操作**，项目经理不管成员）。
 *
 * 生命周期（P1-4）：加入 → 在岗(status=1) → 离场(status=0) → 重新加入(激活原记录)。
 * 不使用逻辑删除——离场保留历史，重新加入激活原行，绕开 uk_project_user 唯一约束冲突。
 *
 * MANAGER 角色不在此分配：项目经理任命走"项目信息-更换项目经理"（project.manager_user_id
 * 是唯一事实源，成员表里那行 MANAGER 只是它的镜像，两边必须同进同退）。
 */
public interface MemberService {

    /** 平台管理员把用户加入项目（离场用户 = 重新加入，激活原记录） */
    void add(Long projectId, MemberAddRequest req);

    /** 平台管理员调整成员角色/班组归属 */
    void changeRole(Long projectId, Long userId, MemberRoleRequest req);

    /** 平台管理员移出成员（离场，保留历史） */
    void remove(Long projectId, Long userId);

    /** 更换项目经理：老经理离场、新经理以 MANAGER 入组、project.manager_user_id 同步。供 ProjectService 复用 */
    void assignManager(Long projectId, Long newManagerUserId);
}
