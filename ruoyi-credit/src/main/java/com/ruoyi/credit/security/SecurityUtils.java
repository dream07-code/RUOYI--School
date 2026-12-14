package com.ruoyi.credit.security;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.credit.domain.enums.RoleEnum;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 学分模块安全上下文适配：委托给若依标准 SecurityUtils
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long currentUserId() {
        return com.ruoyi.common.utils.SecurityUtils.getUserId();
    }

    /**
     * 未登录时返回 null（若依 3.9.3 的 SecurityUtils 没有 getUserIdOrNull，这里在模块内补齐）。
     */
    public static Long currentUserIdOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        try {
            return com.ruoyi.common.utils.SecurityUtils.getUserId();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public static RoleEnum currentRole() {
        LoginUser loginUser = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
        // 若依 3.9.3 的 LoginUser 没有 getRoles()，角色挂在 getUser().getRoles() 上
        if (loginUser.getUser() != null && loginUser.getUser().getRoles() != null) {
            for (SysRole role : loginUser.getUser().getRoles()) {
                try {
                    return RoleEnum.of(role.getRoleKey());
                } catch (IllegalArgumentException ignored) {
                    // 非本模块角色，继续找
                }
            }
        }
        throw new IllegalStateException("当前登录用户未绑定有效业务角色");
    }
}
