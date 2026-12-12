package com.ruoyi.credit.domain.dto;

/** 学期重新开启的请求体；整个 body 可省略，此时不记录原因。 */
public class SemesterReopenRequest {

    /** 重新开启的原因，仅用于后台留痕。 */
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
