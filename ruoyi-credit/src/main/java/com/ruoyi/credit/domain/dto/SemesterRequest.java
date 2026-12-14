package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class SemesterRequest {

    @NotBlank(message = "学期名称不能为空")
    @Size(max = 50, message = "学期名称长度不能超过 50")
    private String name;

    @NotNull(message = "请选择申报开始时间")
    private LocalDate startDate;

    @NotNull(message = "请选择申报截止时间")
    private LocalDate endDate;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}
