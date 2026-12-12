package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.CompetitionQuery;
import com.ruoyi.credit.domain.dto.CompetitionRequest;
import com.ruoyi.credit.domain.vo.CompetitionVO;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

/** 竞赛目录维护（SPEC.md 5.7、7.1 Competition；spec/03-api.md 2.2）。 */
public interface CompetitionService {

    PageResult<CompetitionVO> page(CompetitionQuery query);

    CompetitionVO create(CompetitionRequest request);

    CompetitionVO update(Long id, CompetitionRequest request);

    /** 逻辑停用（SPEC.md 7.3：不做物理删除）；{@code reason} 仅用于操作留痕。 */
    void disable(Long id, String reason);

    /** 附件4 名单批量导入（含 type 归属/level/org/is_key），以竞赛名称为键更新或新增。 */
    ImportResultVO importExcel(MultipartFile file);
}
