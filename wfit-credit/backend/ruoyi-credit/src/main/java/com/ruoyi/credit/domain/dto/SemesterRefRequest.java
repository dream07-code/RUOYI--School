package com.ruoyi.credit.domain.dto;

/**
 * 只带一个可选 {@code semesterId} 的请求体（学期确认锁定、提交至学院等学期级动作）。
 * <p>省略 {@code semesterId} 表示「覆盖当天的学期」（spec/03-api.md §2.2 PUT /options/semester 口径）。
 */
public class SemesterRefRequest {

    private Long semesterId;

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }
}
