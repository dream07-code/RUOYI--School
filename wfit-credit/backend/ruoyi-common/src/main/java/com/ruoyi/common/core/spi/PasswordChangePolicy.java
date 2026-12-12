package com.ruoyi.common.core.spi;

/**
 * 密码策略 SPI：由业务模块实现，用于 MustChangePasswordFilter 检查是否须强制改密，
 * 避免 ruoyi-framework 直接依赖业务模块。
 */
public interface PasswordChangePolicy {

    boolean mustChangePassword(Long userId);

    void onPasswordChanged(Long userId, String encodedPassword);
}
