package com.ruoyi.credit.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.entity.Competition;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.enums.ApplicationCategory;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.CreditRuleGroup;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.domain.vo.ApplicationScoringOptionsVO;
import com.ruoyi.credit.domain.vo.ApplicationScoringOptionsVO.CompetitionOption;
import com.ruoyi.credit.domain.vo.ApplicationScoringOptionsVO.Rule;
import com.ruoyi.credit.mapper.ApplicationCreditRuleMapper;
import com.ruoyi.credit.mapper.ApplicationMapper;
import com.ruoyi.credit.mapper.CompetitionMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ApplicationScoringService {

    public static final String TRAINING_LABEL = "大学生创新创业训练计划";

    private static final Set<String> DESIGNATED_COMPETITIONS = Set.of(
            "中国国际大学生创新大赛",
            "挑战杯全国大学生课外学术科技作品竞赛",
            "挑战杯中国大学生创业计划大赛",
            "全国大学生职业规划大赛");
    private static final Map<String, Integer> LEVEL_RANK = Map.of("国家级", 4, "省部级", 3, "市厅级", 2, "校级", 1);
    private static final Map<String, Integer> AWARD_RANK = Map.of("一等奖", 3, "二等奖", 2, "三等奖", 1);
    private static final Comparator<Application> COMPETITION_PRIORITY = Comparator
            .comparingInt((Application app) -> LEVEL_RANK.get(app.getCompetitionLevel()))
            .thenComparingInt(app -> AWARD_RANK.get(app.getAwardLevel()))
            .thenComparing(Application::getCreditSnapshot);

    private final ApplicationCreditRuleMapper ruleMapper;
    private final CompetitionMapper competitionMapper;
    private final ApplicationMapper applicationMapper;
    private final StudentMapper studentMapper;

    public ApplicationScoringService(ApplicationCreditRuleMapper ruleMapper, CompetitionMapper competitionMapper,
                                     ApplicationMapper applicationMapper, StudentMapper studentMapper) {
        this.ruleMapper = ruleMapper;
        this.competitionMapper = competitionMapper;
        this.applicationMapper = applicationMapper;
        this.studentMapper = studentMapper;
    }

    public ApplicationScoringOptionsVO options() {
        List<CompetitionOption> competitions = competitionMapper.selectList(Wrappers.<Competition>lambdaQuery()
                        .eq(Competition::getStatus, StatusEnum.ACTIVE)
                        .orderByAsc(Competition::getId))
                .stream()
                .map(competition -> new CompetitionOption(competition.getName(), competitionGroup(competition.getName())))
                .toList();
        return new ApplicationScoringOptionsVO(competitions, ruleMapper.listRules());
    }

    public Match match(ApplicationCategory category, String name, String edition, String level,
                       String awardLevel, String position, LocalDate awardTime) {
        PositionEnum identity = PositionEnum.ofLabel(position.strip())
                .orElseThrow(() -> new BizException(ErrorCode.PARAM_INVALID, "本人角色不合法"));
        if (category == ApplicationCategory.TRAINING) {
            Rule rule = requireRule(CreditRuleGroup.TRAINING, level, awardLevel);
            return new Match(rule, name.strip(), TRAINING_LABEL, null, identity);
        }
        Competition competition = competitionMapper.findActiveByName(name.strip());
        if (competition == null) {
            throw new BizException(ErrorCode.COMPETITION_UNAVAILABLE, "竞赛不在启用中的竞赛目录内");
        }
        Rule rule = requireRule(competitionGroup(competition.getName()), level, awardLevel);
        String selectedEdition = edition == null || edition.isBlank() ? String.valueOf(awardTime.getYear()) : edition.strip();
        // 历史申报曾允许填写数字届次，重提时沿用原有值。
        if (!selectedEdition.matches("[1-9][0-9]{0,3}")) {
            throw new BizException(ErrorCode.PARAM_INVALID, "赛季年度格式不正确，请先修改申报");
        }
        return new Match(rule, competition.getName(), competition.getType(), selectedEdition, identity);
    }

    private Rule requireRule(CreditRuleGroup group, String level, String awardLevel) {
        Rule rule = ruleMapper.findRule(group, level.strip(), awardLevel.strip());
        if (rule == null) {
            throw new BizException(ErrorCode.CREDIT_RULE_UNAVAILABLE, "该项目级别和结果组合没有对应的学分规则");
        }
        return rule;
    }

    private static CreditRuleGroup competitionGroup(String name) {
        String normalized = name.replaceAll("[\\s“”\"]", "");
        return DESIGNATED_COMPETITIONS.contains(normalized)
                ? CreditRuleGroup.DESIGNATED_COMPETITION : CreditRuleGroup.OTHER_COMPETITION;
    }

    /** 同一学生的终审在事务内串行执行，去重和次数限制均按终审通过记录计算。 */
    public void lockStudent(Long studentId) {
        studentMapper.selectOne(Wrappers.<Student>lambdaQuery()
                .select(Student::getId)
                .eq(Student::getId, studentId)
                .last("FOR UPDATE"));
    }

    public void recognize(Long studentId) {
        // 锁定读获取前一个终审事务提交后的记录，不使用事务起始时的快照。
        List<Application> approved = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, studentId)
                .eq(Application::getState, ApplicationStateEnum.FINAL_APPROVED)
                .isNotNull(Application::getCreditRuleGroup)
                .last("FOR UPDATE"))
                .stream()
                .sorted(Comparator.comparing(Application::getAwardTime).thenComparing(Application::getId))
                .toList();

        Map<CompetitionEdition, Application> highestAwards = new HashMap<>();
        for (Application app : approved) {
            if (app.getCreditRuleGroup() != CreditRuleGroup.TRAINING) {
                highestAwards.merge(CompetitionEdition.of(app), app,
                        (first, second) -> COMPETITION_PRIORITY.compare(first, second) >= 0 ? first : second);
            }
        }

        Set<Integer> trainingMemberYears = new HashSet<>();
        int competitionMemberCount = 0;
        for (Application app : approved) {
            boolean isLeader = PositionEnum.ofLabel(app.getPosition()).orElse(null) == PositionEnum.LEADER;
            boolean counted;
            if (app.getCreditRuleGroup() == CreditRuleGroup.TRAINING) {
                counted = isLeader || trainingMemberYears.add(app.getAwardTime().getYear());
            } else {
                boolean highest = highestAwards.get(CompetitionEdition.of(app)).getId().equals(app.getId());
                counted = highest && (isLeader || competitionMemberCount < 3);
                if (counted && !isLeader) {
                    competitionMemberCount++;
                }
            }
            BigDecimal credit = counted ? app.getCreditSnapshot() : BigDecimal.ZERO;
            if (app.getFinalCredit() == null || app.getFinalCredit().compareTo(credit) != 0) {
                applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                        .eq(Application::getId, app.getId())
                        .set(Application::getFinalCredit, credit));
            }
        }
    }

    private record CompetitionEdition(String name, String edition) {
        static CompetitionEdition of(Application app) {
            return new CompetitionEdition(app.getCompetitionName(), app.getCompetitionEdition());
        }
    }

    public record Match(Rule rule, String name, String type, String edition, PositionEnum identity) {

        public BigDecimal credit() {
            return identity == PositionEnum.LEADER ? rule.baseCredit() : rule.baseCredit().divide(BigDecimal.valueOf(2));
        }

        public void applyTo(Application application) {
            application.setCreditRuleGroup(rule.group());
            application.setCompetitionName(name);
            application.setCompetitionType(type);
            application.setCompetitionEdition(edition);
            application.setCompetitionLevel(rule.level());
            application.setAwardLevel(rule.awardLevel());
            application.setPosition(identity.label());
            application.setCreditSnapshot(credit());
        }
    }
}
