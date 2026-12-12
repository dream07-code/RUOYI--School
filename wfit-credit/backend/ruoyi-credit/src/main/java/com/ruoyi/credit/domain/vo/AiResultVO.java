package com.ruoyi.credit.domain.vo;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * AI 审核结果（spec/03-api.md §2.4）。
 * <p>同时下发枚举码与中文标签：{@code overall} 供前端判色，{@code overallText} 供直接展示。
 */
public record AiResultVO(
        String overall,
        String overallText,
        String reasons,
        Map<String, Object> dimensions,
        LocalDateTime createdAt
) {
}
