package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.domain.entity.Competition;
import com.ruoyi.credit.domain.enums.CompetitionTypeEnum;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.domain.vo.OptionVO;
import com.ruoyi.credit.domain.vo.SemesterVO;
import com.ruoyi.credit.mapper.CompetitionMapper;
import com.ruoyi.credit.service.OptionService;
import com.ruoyi.credit.service.SemesterService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class OptionServiceImpl implements OptionService {

    private final CompetitionMapper competitionMapper;
    private final SemesterService semesterService;

    public OptionServiceImpl(CompetitionMapper competitionMapper,
                             SemesterService semesterService) {
        this.competitionMapper = competitionMapper;
        this.semesterService = semesterService;
    }

    @Override
    public List<OptionVO> competitions(String type, String keyword) {
        String typeFilter = ExcelSupport.trimToNull(type);
        String keywordFilter = ExcelSupport.trimToNull(keyword);
        return competitionMapper.selectList(Wrappers.<Competition>lambdaQuery()
                        .eq(Competition::getStatus, StatusEnum.ACTIVE)
                        .eq(typeFilter != null, Competition::getType, typeFilter)
                        .like(keywordFilter != null, Competition::getName, keywordFilter)
                        .orderByAsc(Competition::getId))
                .stream()
                .map(c -> OptionVO.of(c.getName()))
                .distinct()
                .toList();
    }

    @Override
    public OptionVO competitionType(String name) {
        String nameFilter = ExcelSupport.trimToNull(name);
        if (nameFilter == null) {
            return null;
        }
        Competition competition = competitionMapper.findActiveByName(nameFilter);
        return competition == null ? null : OptionVO.of(competition.getType());
    }

    @Override
    public List<OptionVO> projectTypes() {
        return Arrays.stream(CompetitionTypeEnum.values())
                .map(t -> OptionVO.of(t.value()))
                .toList();
    }

    @Override
    public List<OptionVO> positions() {
        return Arrays.stream(PositionEnum.values())
                .map(p -> OptionVO.of(p.label()))
                .toList();
    }

    @Override
    public SemesterVO currentSemester() {
        return semesterService.current();
    }

    @Override
    public List<SemesterVO> semesters(String status) {
        return semesterService.list(status);
    }
}
