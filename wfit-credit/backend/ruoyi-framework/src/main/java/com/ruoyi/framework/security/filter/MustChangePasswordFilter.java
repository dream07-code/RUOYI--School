package com.ruoyi.framework.security.filter;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.spi.PasswordChangePolicy;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ServletUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * 首次登录强制修改初始密码拦截器：
 * 通过 PasswordChangePolicy SPI 检查当前用户是否须改密，仅放行基础认证与改密路径。
 */
@Component
public class MustChangePasswordFilter extends OncePerRequestFilter {

    private static final Set<String> EXEMPT_PATHS = Set.of(
            "/login",
            "/logout",
            "/getInfo",
            "/getRouters",
            "/system/user/profile/updatePwd"
    );

    private final ObjectProvider<PasswordChangePolicy> policyProvider;

    public MustChangePasswordFilter(ObjectProvider<PasswordChangePolicy> policyProvider) {
        this.policyProvider = policyProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser != null) {
            String path = request.getRequestURI();
            if (!EXEMPT_PATHS.contains(path) && !path.startsWith("/files/")) {
                PasswordChangePolicy policy = policyProvider.getIfAvailable();
                if (policy != null && policy.mustChangePassword(loginUser.getUserId())) {
                    ServletUtils.renderJson(response, 403,
                            AjaxResult.error(HttpStatus.PASSWORD_CHANGE_REQUIRED, "首次登录须修改初始密码"));
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }
}
