package com.ruoyi.credit.security;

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
 */
@Component("creditGuard")
public class CreditRoleGuard {

    public boolean hasExactRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        try {
            return role.trim().equals(SecurityUtils.currentRole().name());
        } catch (RuntimeException ex) {
            // 未登录 / 未绑定业务角色 / 角色名不匹配：一律拒绝
            return false;
        }
    }
}
