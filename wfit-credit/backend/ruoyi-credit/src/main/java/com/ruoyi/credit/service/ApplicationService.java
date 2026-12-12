package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.ApplicationQuery;
import com.ruoyi.credit.domain.dto.ApplicationRequest;
import com.ruoyi.credit.domain.dto.ResubmitRequest;
import com.ruoyi.credit.domain.vo.ApplicationDetailVO;
import com.ruoyi.credit.domain.vo.ApplicationSummaryVO;
import com.ruoyi.credit.domain.vo.ApplicationVO;

/**
 * 学生学分申报（SPEC.md 5.1.2 / 5.1.3 / 5.1.4；TASK-005）。
 *
 * <p>所有写操作（{@link #create} / {@link #update} / {@link #resubmit} / {@link #delete}）在执行前
 * 必须通过 {@link SemesterService#requireWritable} 校验。
 */
public interface ApplicationService {

    /** 我的申报列表（数据范围 SELF） */
    PageResult<ApplicationVO> myPage(ApplicationQuery query);

    /** 学生端仪表盘概览：在途 / 已认定 / 已驳回 计数与已认定学分合计 */
    ApplicationSummaryVO mySummary();

    /** 申报详情：附件、AI 结果、各级审核链（数据范围由 DataScope 决定，审核角色同样可读） */
    ApplicationDetailVO detail(Long id);

    /** 新建申报：校验学期、获奖或结项时间、学分规则和附件，并检查是否重复申报。 */
    ApplicationVO create(ApplicationRequest request);

    /** 修改申报：仅 SUBMITTED/AI_DONE/TEACHER_PENDING/REJECTED 可改。 */
    ApplicationVO update(Long id, ApplicationRequest request);

    /** 驳回后重提（spec/04-state-machine.md T13）：回到 SUBMITTED。 */
    ApplicationVO resubmit(Long id, ResubmitRequest request);

    /** 撤销/删除：仅班主任审核前可删（SPEC 5.1.3） */
    void delete(Long id);
}
