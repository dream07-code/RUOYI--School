package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CollegeRequest {

    @NotBlank(message = "学院名称不能为空")
    @Size(max = 100, message = "学院名称长度不能超过 100")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
