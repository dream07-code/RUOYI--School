package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.Size;

/** 驳回后重提（spec/03-api.md 2.3、spec/04-state-machine.md T13）。 */
public class ResubmitRequest {

    /** 问题整改说明，写入 application.resubmit_remark */
    @Size(max = 500, message = "备注说明长度不能超过 500")
    private String resubmitRemark;

    public String getResubmitRemark() {
        return resubmitRemark;
    }

    public void setResubmitRemark(String resubmitRemark) {
        this.resubmitRemark = resubmitRemark;
    }
}
