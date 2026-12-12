package com.ruoyi.credit.domain.vo;

import java.util.List;

/**
 * 申报详情（spec/03-api.md 2.3）：在列表项之上补充申报人归属、附件地址、学期信息、
 * AI 结果与各级审核链。
 * <p>{@code aiResult} 在 AI 审核完成前为 null；{@code audits} 为空表示尚无人工审核记录。
 */
public record ApplicationDetailVO(
        ApplicationVO application,
        ApplicantVO applicant,
        List<String> attachmentUrls,
        String resubmitRemark,
        SemesterVO semester,
        AiResultVO aiResult,
        List<AuditRecordVO> audits
) {
}
