package com.ruoyi.credit.domain.enums;

import java.util.Arrays;

/**
 * 申报记录状态（spec/02-database.md §9 application.state、spec/04-state-machine.md §1）。
 * <p>流转只能由状态机方法执行，禁止 Service 直接 UPDATE state（SPEC 01-architecture §5.5）。
 */
public enum ApplicationStateEnum {

    SUBMITTED("AI 审核中"),
    AI_DONE("AI 审核完成"),
    TEACHER_PENDING("班主任审核中"),
    TEACHER_PASSED("班主任已通过"),
    REJECTED("已驳回"),
    COLLEGE_PENDING("学院审核中"),
    COLLEGE_PASSED("学院已通过"),
    SEMESTER_LOCKED("学期已锁定"),
    STUDENT_AFFAIRS_PENDING("学生处审核中"),
    FINAL_APPROVED("已认定"),
    FINAL_REJECTED("最终未通过");

    private final String label;

    ApplicationStateEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * 学生可自行修改/删除的状态：SPEC 5.1.3「提交后、班主任审核前可自主修改、撤销、删除」，
     * 以及「驳回后可修改内容、补充材料、重新提交」。班主任通过（TEACHER_PASSED）起记录锁定。
     */
    public boolean studentEditable() {
        return this == SUBMITTED || this == AI_DONE || this == TEACHER_PENDING || this == REJECTED;
    }

    /** 已进入终态（不再流转） */
    public boolean terminal() {
        return this == FINAL_APPROVED || this == FINAL_REJECTED;
    }

    public static ApplicationStateEnum of(String value) {
        return Arrays.stream(values())
                .filter(s -> s.name().equals(value))
                .findFirst()
                .orElse(null);
    }
}
