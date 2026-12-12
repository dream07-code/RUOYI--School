package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * 若依自定义权限实现，在 @PreAuthorize 中以 @ss 调用。
 * 新增 hasExactRole / hasAnyExactRoles 用于强档案依赖的工作流接口（不被 *:*:* 绕过）。
 */
@Service("ss")
public class PermissionService {

    public boolean hasPermi(String permission) {
        if (!StringUtils.hasText(permission)) {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser == null || CollectionUtils.isEmpty(loginUser.getPermissions())) {
            return false;
        }
        return hasPermissions(loginUser.getPermissions(), permission);
    }

    public boolean hasAnyPermi(String permissions) {
        if (!StringUtils.hasText(permissions)) {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser == null || CollectionUtils.isEmpty(loginUser.getPermissions())) {
            return false;
        }
        Set<String> authorities = loginUser.getPermissions();
        for (String perm : permissions.split(",")) {
            if (hasPermissions(authorities, perm.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean hasRole(String role) {
        if (!StringUtils.hasText(role)) {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser == null || CollectionUtils.isEmpty(loginUser.getRoles())) {
            return false;
        }
        return loginUser.getRoles().contains(Constants.SUPER_ADMIN) || loginUser.getRoles().contains(role.trim());
    }

    public boolean hasAnyRoles(String roles) {
        if (!StringUtils.hasText(roles)) {
            return false;
        }
        for (String role : roles.split(",")) {
            if (hasRole(role.trim())) {
                return true;
            }
        }
        return false;
    }

    /** 严格角色校验（不因超管放行，适用于学生申报、班主任/学院/学工处审核等强档案依赖接口） */
    public boolean hasExactRole(String role) {
        if (!StringUtils.hasText(role)) {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser == null || CollectionUtils.isEmpty(loginUser.getRoles())) {
            return false;
        }
        return loginUser.getRoles().contains(role.trim());
    }

    public boolean hasAnyExactRoles(String roles) {
        if (!StringUtils.hasText(roles)) {
            return false;
        }
        for (String role : roles.split(",")) {
            if (hasExactRole(role.trim())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPermissions(Set<String> permissions, String permission) {
        return permissions.contains(Constants.ALL_PERMISSION) || permissions.contains(permission.trim());
    }
}
