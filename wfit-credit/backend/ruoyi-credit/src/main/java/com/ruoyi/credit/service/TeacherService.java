package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.TeacherRequest;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import com.ruoyi.credit.domain.vo.TeacherVO;
import org.springframework.web.multipart.MultipartFile;

public interface TeacherService {

    PageResult<TeacherVO> page(long page, long size, String keyword);

    TeacherVO create(TeacherRequest request);

    /** 批量导入（工号唯一）：解析固定模板 → 自动建 user（工号+初始密码）→ 建 teacher 档案。 */
    ImportResultVO importExcel(MultipartFile file);
}
