package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.StudentQuery;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import com.ruoyi.credit.domain.vo.StudentClassOptionVO;
import com.ruoyi.credit.domain.vo.StudentCreditDetailVO;
import com.ruoyi.credit.domain.vo.StudentVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface StudentService {

    /** 列表：用户筛选叠加在 DataScope 数据范围之上（spec/05-permission.md §2）。 */
    PageResult<StudentVO> page(StudentQuery query);

    List<StudentClassOptionVO> classOptions();

    StudentCreditDetailVO credits(Long studentId, Long semesterId);

    /**
     * 批量导入（SPEC 5.6 固定五字段，导入后锁定）：
     * 解析 → 校验学院/班级 → 自动建 user（学号+初始密码）→ 建 student 档案。
     * 班主任仅可导入本人负责班级，越权行按 40303 记入错误明细。
     */
    ImportResultVO importExcel(MultipartFile file);
}
