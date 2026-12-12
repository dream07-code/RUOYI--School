package com.ruoyi.credit.security;

import com.ruoyi.credit.domain.enums.RoleEnum;

/**
 * 数据范围（spec/05-permission.md §1 角色 → 数据范围）。
 */
public enum DataScope {

    /** 仅本人 */
    SELF,
    /** 本班 */
    CLASS,
    /** 本院 */
    COLLEGE,
    /** 全校 */
    ALL;

    public static DataScope of(RoleEnum role) {
        return switch (role) {
            case STUDENT -> SELF;
            case TEACHER -> CLASS;
            case COLLEGE_ADMIN -> COLLEGE;
            case STUDENT_AFFAIRS_ADMIN, SYSTEM_ADMIN -> ALL;
        };
    }
}
