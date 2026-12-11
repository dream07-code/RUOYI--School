package com.ruoyi.kechuang.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.kechuang.entity.Direction;
import org.apache.ibatis.annotations.Mapper;

/** 七个固定方向，数据量恒定，直接走 BaseMapper 的通用查询。 */
@Mapper
public interface DirectionMapper extends BaseMapper<Direction> {
}
