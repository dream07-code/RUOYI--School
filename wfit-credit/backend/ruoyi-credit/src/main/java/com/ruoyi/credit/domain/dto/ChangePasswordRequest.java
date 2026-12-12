package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChangePasswordRequest {

    @NotBlank(message = "不能为空")
    @Size(max = 64, message = "长度不能超过 64")
    private String oldPassword;

    @NotBlank(message = "不能为空")
    @Size(min = 8, max = 64, message = "长度须为 8~64")
    private String newPassword;

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
