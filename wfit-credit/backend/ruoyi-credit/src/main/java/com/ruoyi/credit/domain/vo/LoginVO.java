package com.ruoyi.credit.domain.vo;

/**
 * 登录响应（spec/03-api.md 3.1）：token + role + profile。
 */
public class LoginVO {

    private String token;
    private String role;
    private boolean mustChangePassword;
    private ProfileVO profile;

    public LoginVO(String token, String role, boolean mustChangePassword, ProfileVO profile) {
        this.token = token;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
        this.profile = profile;
    }

    public String getToken() {
        return token;
    }

    public String getRole() {
        return role;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public ProfileVO getProfile() {
        return profile;
    }
}
