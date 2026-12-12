package com.ruoyi.credit.domain.vo;

public class CurrentUserVO {

    private Long id;
    private String account;
    private String name;
    private String role;
    private boolean mustChangePassword;
    private ProfileVO profile;

    public CurrentUserVO(Long id, String account, String name, String role, boolean mustChangePassword, ProfileVO profile) {
        this.id = id;
        this.account = account;
        this.name = name;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
        this.profile = profile;
    }

    public Long getId() {
        return id;
    }

    public String getAccount() {
        return account;
    }

    public String getName() {
        return name;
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
