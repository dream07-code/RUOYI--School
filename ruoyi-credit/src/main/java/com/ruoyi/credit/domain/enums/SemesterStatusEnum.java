package com.ruoyi.credit.domain.enums;

/**
 * 学期状态（semester.status，spec/04-state-machine.md T9/T10）。
 * <p>流转：ACTIVE →（学院确认锁定）LOCKED →（归档）ARCHIVED。
 * 仅 ACTIVE 学期接受学生申报，故非 ACTIVE 一律按 40302 拒绝写操作。
 */
public enum SemesterStatusEnum {
    /** 进行中：可申报 */
    ACTIVE,
    /** 已锁定：学院确认当期数据后固化 */
    LOCKED,
    /** 已归档 */
    ARCHIVED
}
