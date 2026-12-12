package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record StudentCreditDetailVO(BigDecimal totalCredit, List<CreditItem> items) {

    public record CreditItem(Long id, String semesterName, String competitionName, String competitionLevel,
                             String awardLevel, String position, LocalDate awardTime, BigDecimal finalCredit,
                             boolean directGrant) {
    }
}
