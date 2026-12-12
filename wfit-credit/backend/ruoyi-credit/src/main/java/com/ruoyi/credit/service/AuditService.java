package com.ruoyi.credit.service;

import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.AuditBatchRequest;
import com.ruoyi.credit.domain.dto.AuditQueueQuery;
import com.ruoyi.credit.domain.vo.AuditQueueItemVO;
import com.ruoyi.credit.domain.vo.AuditStatsVO;
import com.ruoyi.credit.domain.vo.BatchResultVO;
import com.ruoyi.credit.domain.vo.ClassProgressVO;

import java.util.List;

/**
 * 三级审核（SPEC.md 5.2~5.4；spec/03-api.md §2.5）。已交付班主任一级（T4/T5/T6）与
 * 学院一级（T7/T8/T9/T10）；学生处终审在 TASK-009 接入同一实现。
 */
public interface AuditService {

    /**
     * 班主任待审核队列：本班数据（CLASS 数据范围），AI 非正常（异常/系统异常）优先置顶。
     * <p>{@code state} 省略时只看 {@code TEACHER_PENDING}；传 {@code ALL} 可回看本班历史。
     */
    PageResult<AuditQueueItemVO> teacherQueue(AuditQueueQuery query);

    /**
     * 班主任单条/批量判定（T4/T5）。逐条隔离：越权、状态不符等只在 {@code failed} 里回报，
     * 不影响同批次的其他记录。
     */
    BatchResultVO teacherBatch(AuditBatchRequest request);

    /**
     * 提交本班全部审核结果至学院（T6）：{@code TEACHER_PASSED → COLLEGE_PENDING}。
     * <p>仍有未审核记录时抛 40903 并列出条数——「全部审核完」是提交的前置条件（SPEC 5.2）。
     *
     * @param semesterId 目标学期；null 表示覆盖当天的学期
     * @return 本次流转到学院的条数（幂等：重复提交返回 0）
     */
    int submitToCollege(Long semesterId);

    // ============================================================
    // 学院一级（SPEC 5.3）
    // ============================================================

    /**
     * 学院审核队列：本院数据（COLLEGE 数据范围），AI 非正常优先置顶。
     * <p>{@code state} 省略时只看 {@code COLLEGE_PENDING}；传 {@code ALL} 可回看本院历史。
     * 支持班级 / 年级 / 竞赛类型三个维度筛选（SPEC 5.3）。
     */
    PageResult<AuditQueueItemVO> collegeQueue(AuditQueueQuery query);

    /** 学院异常 / 不通过记录专项页（SPEC 5.3）：只含 AI 异常、AI 系统异常与已驳回的记录。 */
    PageResult<AuditQueueItemVO> collegeAnomalies(AuditQueueQuery query);

    /** 统计面板：全院总提交 / AI 异常 / 待审核 / 已审核 / 通过 / 不通过（SPEC 5.3）。 */
    AuditStatsVO collegeStats(Long semesterId);

    /** 各班级审核完成进度（SPEC 5.3）：本院每个班级一行，含无申报的班级。 */
    List<ClassProgressVO> collegeProgress(Long semesterId);

    /**
     * 学院单条/批量判定（T7/T8），可推翻班主任结果。逐条隔离，返回 succeeded/failed 明细。
     */
    BatchResultVO collegeBatch(AuditBatchRequest request);

    /**
     * 学期数据确认：校验本院无 {@code COLLEGE_PENDING} → 本院已通过记录经 T9/T10 推送学生处 →
     * 学期置 {@code LOCKED}（锁定后学生/班主任/学院写操作一律 40302，SPEC S5）。
     *
     * @param semesterId 目标学期；null 表示覆盖当天的学期
     * @return 本次推送学生处的条数（幂等：重复确认返回 0）
     */
    int confirmSemester(Long semesterId);

    // ============================================================
    // 学生处一级（SPEC 5.4）
    // ============================================================

    /**
     * 学生处终审队列（ALL 数据范围，学校全量）。
     * <p>{@code state} 省略时只看 {@code STUDENT_AFFAIRS_PENDING}；传 {@code ALL} 回看全校历史，
     * 传 {@code FINAL_APPROVED} 即「最终认定清单」（TASK-009 交付 4 的公示能力）。
     * 支持按学院（{@code collegeId}）/ 学期（批次）/ 竞赛类型 / AI 结论筛选。
     */
    PageResult<AuditQueueItemVO> affairsQueue(AuditQueueQuery query);

    /** 学生处统计面板：全校总提交 / AI 异常 / 待终审 / 已审核 / 认定通过 / 最终不通过。 */
    AuditStatsVO affairsStats(Long semesterId);

    /**
     * 学生处单条/批量终审（T11/T12），可推翻学院结果。
     * 逐条隔离，返回 succeeded/failed 明细。
     */
    BatchResultVO affairsBatch(AuditBatchRequest request);
}
