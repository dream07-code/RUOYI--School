package com.ruoyi.credit.security;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.credit.domain.enums.RoleEnum;

/**
 * 学分模块安全上下文适配：委托给若依标准 SecurityUtils
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long currentUserId() {
        return com.ruoyi.common.utils.SecurityUtils.getUserId();
    }

    public static Long currentUserIdOrNull() {
        return com.ruoyi.common.utils.SecurityUtils.getUserIdOrNull();
    }

    public static RoleEnum currentRole() {
        LoginUser loginUser = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
        if (loginUser.getRoles() != null) {
            for (String roleKey : loginUser.getRoles()) {
                try {
                    return RoleEnum.of(roleKey);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        throw new IllegalStateException("当前登录用户未绑定有效业务角色");
    }
}
