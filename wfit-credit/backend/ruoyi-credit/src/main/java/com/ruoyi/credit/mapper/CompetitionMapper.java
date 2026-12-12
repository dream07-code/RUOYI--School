package com.ruoyi.credit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.domain.entity.Competition;
import com.ruoyi.credit.domain.enums.StatusEnum;

public interface CompetitionMapper extends BaseMapper<Competition> {

    default Competition findActiveByName(String name) {
        return selectOne(Wrappers.<Competition>lambdaQuery()
                .eq(Competition::getName, name)
                .eq(Competition::getStatus, StatusEnum.ACTIVE));
    }
}
