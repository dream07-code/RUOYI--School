package com.ruoyi.credit.security;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.credit.domain.enums.RoleEnum;
import org.springframework.stereotype.Component;

/**
 * 精确角色判定，供 {@code @PreAuthorize} 使用。
 *
 * <p>上游在若依 {@code PermissionService} 上增加了 {@code hasExactRole(...)}（改了 ruoyi-framework）；
 * 本仓库零改动若依核心，改为在模块内提供同名能力的独立 Bean，
 * 控制器注解由 {@code @ss.hasExactRole('X')} 改为 {@code @creditGuard.hasExactRole('X')}。
 *
 * <p>语义：当前登录账号在若依角色中**必须存在**该 role_key（业务角色名），
 * 而不是「拥有该权限点即可」；用于区分同一权限点下的不同角色（如审核三级）。
 *
 * <p>例外：若依超管与学分「系统管理员」放行全部角色校验。
 * 否则超管登录后会看不到三级审核队列（审核接口是「精确角色 + 权限点」双条件），
 * 表现为整页「没有权限，请联系管理员授权」。
 */
@Component("creditGuard")
public class CreditRoleGuard {

    /** 若依超管（user_id=1）在学分模块内同样拥有全部权限。 */
    private boolean isSuperAdmin() {
        try {
            LoginUser loginUser = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
            return loginUser != null && loginUser.getUser() != null && loginUser.getUser().isAdmin();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public boolean hasExactRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        if (isSuperAdmin()) {
            return true;
        }
        try {
            RoleEnum current = SecurityUtils.currentRole();
            return current == RoleEnum.SYSTEM_ADMIN || role.trim().equals(current.name());
        } catch (RuntimeException ex) {
            // 未登录 / 未绑定业务角色 / 角色名不匹配：一律拒绝
            return false;
        }
    }
}
