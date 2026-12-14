package com.ruoyi.credit.domain.vo;

/**
 * 学院端统计面板（SPEC.md 5.3「统计视图」；spec/03-api.md §2.5）。
 *
 * <p>口径固定，前端只做展示、不再自行加减：
 * <ul>
 *   <li>{@code total} 本院该学期全部申报（含各状态；已撤销删除的不计入）</li>
 *   <li>{@code aiAnomaly} AI 综合判定为异常的条数（{@code ai_audit_result.overall = 'ANOMALY'}）</li>
 *   <li>{@code pending} 尚未经过学院审核的条数（{@code COLLEGE_PENDING}）—— 学期确认的前置条件</li>
 *   <li>{@code passed} / {@code rejected} 学院本级已判定的条数，来源 {@code audit_record(COLLEGE)}</li>
 *   <li>{@code reviewed} = passed + rejected</li>
 * </ul>
 *
 * <p>{@code passed} / {@code rejected} 取自审核留痕而非当前状态：{@code REJECTED} 是三级共用的状态，
 * 只看状态无法区分「被班主任驳回」与「被学院驳回」，本级统计口径必须落在本级留痕上。
 *
 * <p>用 POJO 而非 record：结果集由 MyBatis 自动映射，依赖无参构造 + setter
 * （同 {@link AuditQueueItemVO} 的口径）。
 */
public class AuditStatsVO {

    private long total;
    private long aiAnomaly;
    private long pending;
    private long reviewed;
    private long passed;
    private long rejected;

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getAiAnomaly() {
        return aiAnomaly;
    }

    public void setAiAnomaly(long aiAnomaly) {
        this.aiAnomaly = aiAnomaly;
    }

    public long getPending() {
        return pending;
    }

    public void setPending(long pending) {
        this.pending = pending;
    }

    public long getReviewed() {
        return reviewed;
    }

    public void setReviewed(long reviewed) {
        this.reviewed = reviewed;
    }

    public long getPassed() {
        return passed;
    }

    public void setPassed(long passed) {
        this.passed = passed;
    }

    public long getRejected() {
        return rejected;
    }

    public void setRejected(long rejected) {
        this.rejected = rejected;
    }
}
