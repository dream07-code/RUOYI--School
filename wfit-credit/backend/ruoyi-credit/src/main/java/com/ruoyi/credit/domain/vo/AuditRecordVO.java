package com.ruoyi.credit.domain.vo;

import java.time.LocalDateTime;

/** 审核链的一环（spec/03-api.md 2.3「各级审核链」、SPEC 5.1.4）。 */
public record AuditRecordVO(
        Long id,
        String stage,
        String stageText,
        String action,
        String actionText,
        String remark,
        String auditorName,
        Long overrideTargetId,
        LocalDateTime createdAt
) {
}
