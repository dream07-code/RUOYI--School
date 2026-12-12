package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.dto.ClassRequest;
import com.ruoyi.credit.domain.vo.ClassVO;

import java.util.List;

public interface ClassService {

    List<ClassVO> list(Long collegeId, String grade);

    ClassVO create(ClassRequest request);

    ClassVO update(Long id, ClassRequest request);

    /** 删除前校验引用（SPEC 7.3-4），存在学生引用时拒绝。 */
    void delete(Long id);
}
