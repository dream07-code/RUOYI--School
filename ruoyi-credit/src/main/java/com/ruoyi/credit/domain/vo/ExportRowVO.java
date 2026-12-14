package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;

/**
 * 导表明细行（SPEC.md 5.9.1 / 5.9.2；spec/03-api.md §2.6）。
 *
 * <p>一个学生一行，学院端与学生处端共用本形状：学院端导出只是不输出 {@code collegeName}
 * 这一列（明细已在学院范围收口，学院名是冗余的）。
 *
 * <p><b>口径</b>（SPEC 5.9 只列了字段名，未定义计数范围，此处是落地定义）：
 * <ul>
 *   <li>{@code recordCount} 该生本学期**全部**申报条数（已逻辑删除的撤销申报不计）——
 *       字段名是「提交记录数」，就数提交；报了但没认定的记录也要在表里看得见。</li>
 *   <li>{@code totalCredit} 该生本学期**已认定**学分合计，即 {@code state = FINAL_APPROVED}
 *       的 {@code final_credit} 加上学生处直接加分，与 {@link ApplicationSummaryVO#totalCredit()} 同口径。</li>
 * </ul>
 *
 * <p>每个有过申报或直接加分的学生显示一行。
 *
 * <p>用 POJO 而非 record：结果集由 MyBatis 自动映射（同 {@link AuditStatsVO} 的口径）。
 */
public class ExportRowVO {

    private String collegeName;
    private String studentNo;
    private String className;
    private String studentName;
    private long recordCount;
    private BigDecimal totalCredit;

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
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
