package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.dto.CollegeRequest;
import com.ruoyi.credit.domain.vo.CollegeVO;

import java.util.List;

public interface CollegeService {

    List<CollegeVO> list();

    CollegeVO create(CollegeRequest request);

    CollegeVO update(Long id, CollegeRequest request);

    /** 删除前校验引用（SPEC 7.3-4），存在班级或学生引用时拒绝。 */
    void delete(Long id);
}
