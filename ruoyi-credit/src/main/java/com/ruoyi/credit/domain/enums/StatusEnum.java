package com.ruoyi.credit.domain.enums;

/**
 * 通用启用/停用状态，取值与各表 DDL 中的 {@code ENUM('ACTIVE','DISABLED')} 一致
 * （如 user 和 competition）。
 */
public enum StatusEnum {
    ACTIVE,
    DISABLED
}
