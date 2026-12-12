package com.ruoyi.credit.domain.enums;

import java.util.Arrays;
import java.util.Optional;

/**
 * 竞赛类型（SPEC.md 7.1 Competition.type）。
 * <p>数据库使用中文取值，实体字段用 String 承载，本枚举提供取值与校验。
 */
public enum CompetitionTypeEnum {

    INNOVATION("创新创业竞赛"),
    MAJOR("专业学科竞赛");

    private final String value;

    CompetitionTypeEnum(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<CompetitionTypeEnum> ofValue(String value) {
        return Arrays.stream(values()).filter(t -> t.value.equals(value)).findFirst();
    }

    public static boolean isValid(String value) {
        return ofValue(value).isPresent();
    }
}
