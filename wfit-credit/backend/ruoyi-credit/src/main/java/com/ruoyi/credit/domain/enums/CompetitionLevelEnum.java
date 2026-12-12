package com.ruoyi.credit.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 竞赛目录级别。 */
public enum CompetitionLevelEnum {
    A_PLUS("A+"),
    A1,
    A2,
    A3,
    B1,
    B2;

    @EnumValue
    private final String value;

    CompetitionLevelEnum() {
        this.value = name();
    }

    CompetitionLevelEnum(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static CompetitionLevelEnum fromValue(String value) {
        return "A+".equals(value) ? A_PLUS : valueOf(value);
    }
}
