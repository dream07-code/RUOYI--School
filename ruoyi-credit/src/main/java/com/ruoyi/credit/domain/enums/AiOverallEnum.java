package com.ruoyi.credit.domain.enums;

import java.util.Arrays;

/**
 * AI 综合判定（spec/02-database.md §11 ai_audit_result.overall、SPEC 5.8.1）。
 * <p>接口同时下发枚举码与中文标签，前端不重复映射（spec/03-api.md §2.4 决策 4）。
 */
public enum AiOverallEnum {

    NORMAL("正常"),
    ANOMALY("异常"),
    SYSTEM_ERROR("系统异常");

    private final String label;

    AiOverallEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 未知取值返回 null（供筛选参数校验与列表文案回填使用，不抛异常）。 */
    public static AiOverallEnum of(String value) {
        return Arrays.stream(values())
                .filter(o -> o.name().equals(value))
                .findFirst()
                .orElse(null);
    }
}
