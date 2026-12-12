package com.ruoyi.credit.domain.enums;

/** 审核动作（spec/02-database.md §10 audit_record.action）。 */
public enum AuditActionEnum {

    PASS("通过"),
    REJECT("驳回");

    private final String label;

    AuditActionEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
