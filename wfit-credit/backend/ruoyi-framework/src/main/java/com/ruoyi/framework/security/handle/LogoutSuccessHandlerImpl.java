package com.ruoyi.framework.security.handle;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysLogininforService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * 若依退出登录处理类
 */
@Component
public class LogoutSuccessHandlerImpl implements LogoutSuccessHandler {

    private final TokenService tokenService;
    private final ISysLogininforService logininforService;

    public LogoutSuccessHandlerImpl(TokenService tokenService, ISysLogininforService logininforService) {
        this.tokenService = tokenService;
        this.logininforService = logininforService;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request,
                                HttpServletResponse response,
                                Authentication authentication) {
        LoginUser loginUser = tokenService.getLoginUser(request);
        if (loginUser != null) {
            tokenService.delLoginUser(loginUser.getToken());
            logininforService.recordLogininfor(loginUser.getUsername(), Constants.SUCCESS, "退出成功",
                    ServletUtils.getClientIp(request));
        }
        ServletUtils.renderJson(response, 200, AjaxResult.success("退出成功"));
    }
}
