package com.ruoyi.credit.mapper;

import com.ruoyi.credit.domain.enums.CreditRuleGroup;
import com.ruoyi.credit.domain.vo.ApplicationScoringOptionsVO.Rule;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ApplicationCreditRuleMapper {

    @Select("""
            SELECT rule_group, level, award_level, base_credit
            FROM application_credit_rule
            ORDER BY FIELD(level, '国家级', '省部级', '市厅级', '校级'), base_credit DESC
            """)
    List<Rule> listRules();

    @Select("""
            SELECT rule_group, level, award_level, base_credit
            FROM application_credit_rule
            WHERE rule_group = #{group} AND level = #{level} AND award_level = #{awardLevel}
            """)
    Rule findRule(@Param("group") CreditRuleGroup group, @Param("level") String level,
                  @Param("awardLevel") String awardLevel);
}
