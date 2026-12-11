package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.common.exception.ApiException;
import com.ruoyi.kechuang.converter.MemberConverter;
import com.ruoyi.kechuang.dao.DirectionMapper;
import com.ruoyi.kechuang.vo.DirectionVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 七个方向的公开目录（登录即可读），按 id 稳定排序。 */
@RestController
@RequestMapping("/kechuang/directions")
public class DirectionController {

    private final DirectionMapper directions;

    public DirectionController(DirectionMapper directions) {
        this.directions = directions;
    }

    @GetMapping
    public ApiResponse<List<DirectionVO>> list() {
        return ApiResponse.success(directions.selectList(Wrappers.<com.ruoyi.kechuang.entity.Direction>lambdaQuery()
                        .orderByAsc(com.ruoyi.kechuang.entity.Direction::getId))
                .stream()
                .map(MemberConverter::toVO)
                .toList());
    }

    @GetMapping("/{directionId}")
    public ApiResponse<DirectionVO> get(@PathVariable long directionId) {
        var direction = directions.selectById(directionId);
        if (direction == null) {
            throw ApiException.notFound();
        }
        return ApiResponse.success(MemberConverter.toVO(direction));
    }
}
