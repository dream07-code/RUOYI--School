package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

/**
 * 学院端「各班级审核完成进度」（SPEC.md 5.3；spec/03-api.md §2.5）。
 *
 * <p>每个班级一行，{@code total} 为该班本院该学期的申报条数。<b>没有申报的班级也会出现</b>
 * （total = 0），进度条要能显示「这个班一条都没提」，而不是静默消失。
 *
 * <p>{@code percent} 由服务端算好（保留一位小数，total = 0 时为 0），避免各端重复实现取整规则。
 */
public class ClassProgressVO {

    private Long classId;
    private String className;
    private String grade;
    private int total;
    private int pending;
    private int reviewed;
    private int passed;
    private int rejected;
    private BigDecimal percent;

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getPending() {
        return pending;
    }

    public void setPending(int pending) {
        this.pending = pending;
    }

    public int getReviewed() {
        return reviewed;
    }

    public void setReviewed(int reviewed) {
        this.reviewed = reviewed;
    }

    public int getPassed() {
        return passed;
    }

    public void setPassed(int passed) {
        this.passed = passed;
    }

    public int getRejected() {
        return rejected;
    }

    public void setRejected(int rejected) {
        this.rejected = rejected;
    }

    public BigDecimal getPercent() {
        return percent;
    }

    public void setPercent(BigDecimal percent) {
        this.percent = percent;
    }

    /** reviewed / total 的百分数（一位小数）；无数据时为 0，不做除零。 */
    public void fillPercent() {
        this.reviewed = this.passed + this.rejected;
        if (this.total <= 0) {
            this.percent = BigDecimal.ZERO;
            return;
        }
        this.percent = BigDecimal.valueOf(this.reviewed * 100L)
                .divide(BigDecimal.valueOf(this.total), 1, java.math.RoundingMode.HALF_UP);
    }
}
