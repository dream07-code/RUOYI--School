package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

/**
 * 全校学院汇总行（SPEC.md 5.9.2；spec/03-api.md §2.6）。
 *
 * <p>口径与 {@link ExportRowVO} 的明细**同源**，逐列都能由明细聚合出来（SPEC 9.7
 * 「汇总表数字与明细聚合一致」）：
 * <ul>
 *   <li>{@code studentCount} = 该学院明细中提交记录数大于零的学生数</li>
 *   <li>{@code recordCount} = 该学院明细 {@code recordCount} 之和</li>
 *   <li>{@code totalCredit} = 该学院明细 {@code totalCredit} 之和</li>
 * </ul>
 *
 * <p>按学院聚合，与明细同用学期过滤；学生归属唯一，故各学院 {@code studentCount} 之和等于
 * 全校去重学生数，不存在重复计数。
 */
public class ExportSummaryVO {

    private String collegeName;
    private long studentCount;
    private long recordCount;
    private BigDecimal totalCredit;

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public long getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(long studentCount) {
        this.studentCount = studentCount;
    }

    public long getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(long recordCount) {
        this.recordCount = recordCount;
    }

    public BigDecimal getTotalCredit() {
        return totalCredit;
    }

    public void setTotalCredit(BigDecimal totalCredit) {
        this.totalCredit = totalCredit;
    }
}
