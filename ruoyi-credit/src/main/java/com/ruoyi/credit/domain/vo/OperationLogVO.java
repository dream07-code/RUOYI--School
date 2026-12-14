package com.ruoyi.credit.domain.vo;

import java.time.LocalDateTime;

/** 操作日志列表项（SPEC.md 7.1 OperationLog）。 */
public record OperationLogVO(
        Long id,
        Long operatorId,
        String operatorAccount,
        String role,
        String action,
        String targetType,
        Long targetId,
        String detail,
        String ip,
        LocalDateTime createdAt
) {
}
