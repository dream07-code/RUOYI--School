package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 单条/批量审核请求（spec/03-api.md §3.3，三级审核复用）。 */
public class AuditBatchRequest {

    /** PASS = 通过 / REJECT = 驳回 */
    @NotBlank(message = "审核动作不能为空")
    private String action;

    @NotEmpty(message = "请至少选择一条申报记录")
    private List<Long> ids;

    /** 驳回备注（非必填，SPEC 5.2）；列宽 500，超长由 40001 拦下而非截断 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
