package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import java.util.Map;

/**
 * OJ 编程题人工评阅：教师对提交打分并写评语；人工分覆盖按测试点计算的自动分。
 *
 * <p>响应是 JSON 文档（学生/评阅人展示字段 + 版本链），接口保持 Map 返回是有意偏离，
 * 理由同 ReportService。
 */
public interface AssessmentReviewService {

    /** 新增评阅（幂等）；同版本链内旧 ACTIVE 评阅转 SUPERSEDED，结果明细异步刷新。 */
    IdempotentResponse<Map<String, Object>> create(
            long submissionId, Map<String, Object> request, SessionPrincipal actor, String key);

    /** 评阅版本列表（version 倒序分页）。 */
    PageResult<Map<String, Object>> list(long submissionId, SessionPrincipal actor, int page, int size);
}
