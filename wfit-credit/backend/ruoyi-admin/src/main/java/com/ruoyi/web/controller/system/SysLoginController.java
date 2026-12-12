package com.ruoyi.web.controller.system;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.spi.PasswordChangePolicy;
import com.ruoyi.common.core.spi.UserProfileExtProvider;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.service.SysLoginService;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 若依标准登录与路由菜单控制器
 */
@RestController
public class SysLoginController {

    private final SysLoginService loginService;
    private final ISysUserService userService;
    private final ISysMenuService menuService;
    private final SysPermissionService permissionService;
    private final ObjectProvider<PasswordChangePolicy> passwordPolicyProvider;
    private final ObjectProvider<UserProfileExtProvider> profileExtProvider;

    public SysLoginController(SysLoginService loginService,
                              ISysUserService userService,
                              ISysMenuService menuService,
                              SysPermissionService permissionService,
                              ObjectProvider<PasswordChangePolicy> passwordPolicyProvider,
                              ObjectProvider<UserProfileExtProvider> profileExtProvider) {
        this.loginService = loginService;
        this.userService = userService;
        this.menuService = menuService;
        this.permissionService = permissionService;
        this.passwordPolicyProvider = passwordPolicyProvider;
        this.profileExtProvider = profileExtProvider;
    }

    /**
     * 登录方法：兼容若依标准 username 与原系统 account 字段
     */
    @PostMapping("/login")
    public AjaxResult login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        if (!StringUtils.hasText(username)) {
            username = body.get("account");
        }
        String password = body.get("password");
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new ServiceException("账号和密码不能为空", 40001);
        }

        String token = loginService.login(username.trim(), password);
        SysUser user = userService.selectUserByUserName(username.trim());
        PasswordChangePolicy policy = passwordPolicyProvider.getIfAvailable();
        boolean mustChange = policy != null && user != null && policy.mustChangePassword(user.getUserId());

        AjaxResult ajax = AjaxResult.success();
        ajax.put(Constants.TOKEN, token);
        ajax.put("mustChangePassword", mustChange);
        return ajax;
    }

    /**
     * 获取当前登录用户信息（含若依 user/roles/permissions + 学分模块 profile/mustChangePassword/role）
     */
    @GetMapping("/getInfo")
    public AjaxResult getInfo() {
        Long userId = SecurityUtils.getUserId();
        SysUser user = userService.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在或已失效", 401);
        }
        Set<String> roles = permissionService.getRolePermission(user);
        Set<String> permissions = permissionService.getMenuPermission(user);

        AjaxResult ajax = AjaxResult.success();
        ajax.put("user", user);
        ajax.put("roles", roles);
        ajax.put("permissions", permissions);

        UserProfileExtProvider extProvider = profileExtProvider.getIfAvailable();
        if (extProvider != null) {
            Map<String, Object> extra = extProvider.loadExtraInfo(userId);
            if (extra != null) {
                extra.forEach(ajax::put);
            }
        }
        return ajax;
    }

    /**
     * 获取当前用户动态路由/菜单信息
     */
    @GetMapping("/getRouters")
    public AjaxResult getRouters() {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId);
        return AjaxResult.success(menuService.buildMenus(menus));
    }
}
