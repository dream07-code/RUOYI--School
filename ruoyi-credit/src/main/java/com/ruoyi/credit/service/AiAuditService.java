package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.vo.AiResultVO;

/**
 * AI 审核流水线（SPEC 5.8.1 五阶段；TASK-006）。
 *
 * <p>定位是「仅标注不判定」：本服务只产出 {@code ai_audit_result} 与 T2/T3 的状态推进
 * （{@code SUBMITTED → AI_DONE → TEACHER_PENDING}），**不通过任何申报**，不写审核链
 * {@code audit_record} —— 三级审核的结论只能由人来下（SPEC 5.8）。
 */
public interface AiAuditService {

    /** 读取某条申报的 AI 结果；未跑过流水线返回 {@code null}（数据范围由 DataScope 决定）。 */
    AiResultVO resultOf(Long applicationId);

    /**
     * 对一条申报执行完整的五阶段流水线并落库、推进状态。幂等：同一申报只留一条结果，
     * 重复执行按覆盖处理（{@code uk_ai_application}）。
     */
    AiResultVO audit(Long applicationId);

    /**
     * 异步版 {@link #audit(Long)}，供提交后自动触发（SPEC 5.8.1）。
     *
     * <p>不抛异常也不返回结果：调用方是提交路径，绝不能因为 AI 不可用而失败
     * （SPEC 5.8.3）。失败只留日志，记录停在 {@code SUBMITTED}，由批次接口补跑。
     */
    void auditAsync(Long applicationId);

    /**
     * 批次执行：对指定学期（{@code null} 表示不限学期）下处于 {@code SUBMITTED} 的申报逐条审核。
     *
     * @return 实际处理的条数
     */
    int runBatch(Long semesterId);
}
