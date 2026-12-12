package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

/**
 * 学生端仪表盘概览（TASK-005 交付 6）。
 *
 * @param inProgress  在途记录数（已提交 ~ 学生处待审核）
 * @param approved    最终认定通过数（FINAL_APPROVED）
 * @param rejected    被驳回数（REJECTED / FINAL_REJECTED）
 * @param totalCredit 终审认定与学生处直接加分合计
 */
public record ApplicationSummaryVO(
        long total,
        long inProgress,
        long approved,
        long rejected,
        BigDecimal totalCredit,
        BigDecimal directCredit
) {
}
