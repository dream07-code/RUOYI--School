package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysRoleService;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * 若依用户权限处理
 */
@Component
public class SysPermissionService {

    private final ISysRoleService roleService;
    private final ISysMenuService menuService;

    public SysPermissionService(ISysRoleService roleService, ISysMenuService menuService) {
        this.roleService = roleService;
        this.menuService = menuService;
    }

    public Set<String> getRolePermission(SysUser user) {
        Set<String> roles = new HashSet<>(roleService.selectRolePermissionByUserId(user.getUserId()));
        if (roles.isEmpty() && user.isAdmin()) {
            roles.add(Constants.SUPER_ADMIN);
        }
        return roles;
    }

    public Set<String> getMenuPermission(SysUser user) {
        Set<String> perms = new HashSet<>();
        if (user.isAdmin()) {
            perms.add(Constants.ALL_PERMISSION);
        } else {
            perms.addAll(menuService.selectMenuPermsByUserId(user.getUserId()));
        }
        return perms;
    }
}
