package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.CacheStore;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.system.service.ISysLogininforService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 若依登录校验服务：包含失败次数限流、密码校验、状态校验、登录日志记录与 JWT 签发。
 */
@Component
public class SysLoginService {

    @Value("${app.login.max-fail:5}")
    private int maxFail;

    @Value("${app.login.lock-minutes:15}")
    private int lockMinutes;

    private final TokenService tokenService;
    private final ISysUserService userService;
    private final SysPermissionService permissionService;
    private final ISysLogininforService logininforService;
    private final PasswordEncoder passwordEncoder;
    private final CacheStore cacheStore;

    public SysLoginService(TokenService tokenService,
                           ISysUserService userService,
                           SysPermissionService permissionService,
                           ISysLogininforService logininforService,
                           PasswordEncoder passwordEncoder,
                           CacheStore cacheStore) {
        this.tokenService = tokenService;
        this.userService = userService;
        this.permissionService = permissionService;
        this.logininforService = logininforService;
        this.passwordEncoder = passwordEncoder;
        this.cacheStore = cacheStore;
    }

    public String login(String username, String password) {
        String ip = ServletUtils.getClientIp(ServletUtils.getRequest());
        String errKey = CacheConstants.PWD_ERR_CNT_KEY + username;
        Integer failCount = cacheStore.get(errKey, Integer.class);
        if (failCount != null && failCount >= maxFail) {
            logininforService.recordLogininfor(username, Constants.FAIL, "登录失败次数过多，账号已临时锁定", ip);
            throw new ServiceException("登录失败次数过多，请 " + lockMinutes + " 分钟后再试", 42901);
        }

        SysUser user = userService.selectUserByUserName(username);
        // 先验密码再验状态，避免通过错误密码探测账号是否停用
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            int next = (failCount == null ? 0 : failCount) + 1;
            cacheStore.set(errKey, next, lockMinutes, TimeUnit.MINUTES);
            logininforService.recordLogininfor(username, Constants.FAIL, "账号或密码错误", ip);
            throw new ServiceException("账号或密码错误", 40102);
        }
        if ("1".equals(user.getStatus())) {
            logininforService.recordLogininfor(username, Constants.FAIL, "账号已停用", ip);
            throw new ServiceException("账号已停用，请联系管理员", HttpStatus.FORBIDDEN);
        }

        cacheStore.delete(errKey);
        userService.updateLoginInfo(user.getUserId(), ip);
        logininforService.recordLogininfor(username, Constants.SUCCESS, "登录成功", ip);

        LoginUser loginUser = new LoginUser(
                user.getUserId(),
                user.getDeptId(),
                user,
                permissionService.getMenuPermission(user),
                permissionService.getRolePermission(user)
        );
        return tokenService.createToken(loginUser);
    }
}
