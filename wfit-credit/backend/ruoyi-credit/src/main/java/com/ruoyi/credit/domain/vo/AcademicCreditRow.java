package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

public record AcademicCreditRow(Long collegeId, Long studentId, String studentNo, String studentName,
                                String competitionType, String creditRuleGroup, BigDecimal credit) {
}
