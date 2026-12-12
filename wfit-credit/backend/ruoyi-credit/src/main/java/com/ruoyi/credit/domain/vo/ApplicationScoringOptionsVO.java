package com.ruoyi.credit.domain.vo;

import com.ruoyi.credit.domain.enums.CreditRuleGroup;

import java.math.BigDecimal;
import java.util.List;

public record ApplicationScoringOptionsVO(List<CompetitionOption> competitions, List<Rule> rules) {

    public record CompetitionOption(String name, CreditRuleGroup group) {
    }

    public record Rule(CreditRuleGroup group, String level, String awardLevel, BigDecimal baseCredit) {
    }
}
