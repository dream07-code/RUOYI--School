package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

public record StudentCreditSummaryVO(Long studentId, long recognizedCount, BigDecimal totalCredit) {
}
