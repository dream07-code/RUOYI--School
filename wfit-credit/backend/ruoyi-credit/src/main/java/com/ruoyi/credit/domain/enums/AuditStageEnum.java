package com.ruoyi.credit.domain.enums;

/** 审核层级（spec/02-database.md §10 audit_record.stage）。 */
public enum AuditStageEnum {

    TEACHER("班主任"),
    COLLEGE("学院"),
    STUDENT_AFFAIRS("学生处");

    private final String label;

    AuditStageEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
