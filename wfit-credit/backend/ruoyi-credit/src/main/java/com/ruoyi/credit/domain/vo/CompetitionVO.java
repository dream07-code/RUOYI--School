package com.ruoyi.credit.domain.vo;

/** 竞赛目录列表项（SPEC.md 7.1 Competition）。 */
public record CompetitionVO(
        Long id,
        String name,
        String type,
        String level,
        String org,
        Boolean isKey,
        String status
) {
}
