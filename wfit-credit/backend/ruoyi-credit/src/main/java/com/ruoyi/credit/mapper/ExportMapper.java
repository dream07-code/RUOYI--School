package com.ruoyi.credit.mapper;

import com.ruoyi.credit.domain.vo.AcademicCreditRow;
import com.ruoyi.credit.domain.vo.ExportRowVO;
import com.ruoyi.credit.domain.vo.ExportSummaryVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 数据导出（SPEC.md 5.9；spec/03-api.md §2.6）。
 *
 * <p>学院与学生处导出共用取数 SQL，申报和直接加分均按学生归属应用数据范围。
 *
 * <p>{@code student} / {@code class} / {@code college} 均为 JOIN 进来的表，范围条件落在 ON 上，
 * 不会把外院的行带进来。
 *
 * <p><b>为什么不输出附件</b>：{@code attachment_urls} 根本不在 SELECT 列表里（SPEC 5.9.3
 * 「不附带材料附件链接」）。本文件的 SQL 没有任何取该列的地方，导出不含附件链接是结构性的，
 * 而不是靠导出时过滤。
 */
public interface ExportMapper {

    @Select("""
            SELECT s.college_id, s.id AS student_id, s.student_no, u.name AS student_name,
                   e.competition_type, e.credit_rule_group, SUM(e.credit) AS credit
            FROM (
                SELECT a.student_id, a.competition_type, a.credit_rule_group, a.final_credit AS credit
                FROM application a
                WHERE a.deleted = 0 AND a.state = 'FINAL_APPROVED' AND a.final_credit IS NOT NULL
                  AND a.award_time BETWEEN #{startDate} AND #{endDate}
                UNION ALL
                SELECT g.student_id, '学生处直接加分', NULL, g.credit
                FROM student_credit_grant g JOIN semester sem ON sem.id = g.semester_id
                WHERE sem.start_date BETWEEN #{submissionStart} AND #{submissionEnd}
            ) e
            JOIN student s ON s.id = e.student_id
            JOIN `user` u ON u.id = s.user_id
            GROUP BY s.college_id, s.id, s.student_no, u.name, e.competition_type, e.credit_rule_group
            ORDER BY s.college_id, s.student_no, s.id
            """)
    List<AcademicCreditRow> selectAcademicCreditRows(@Param("startDate") LocalDate startDate,
                                                    @Param("endDate") LocalDate endDate,
                                                    @Param("submissionStart") LocalDate submissionStart,
                                                    @Param("submissionEnd") LocalDate submissionEnd);

    /**
     * 明细：本学期有过申报或直接加分的学生，一人一行。
     *
     * <p>{@code recordCount} 数全部有效申报，{@code totalCredit} 累加终审认定和直接加分，
     * 见 {@link ExportRowVO} 的口径说明。
     *
     * <p>{@code ORDER BY} 按学院 → 班级 → 学号，让导出的 Excel 可以直接按学院分批下发。
     *
     * @param semesterId 学期过滤；null 表示不限学期（导出全部历史）
     */
    @Select("""
            <script>
            SELECT co.name      AS college_name,
                   s.student_no AS student_no,
                   c.name       AS class_name,
                   u.name       AS student_name,
                   SUM(e.submitted) AS record_count,
                   COALESCE(SUM(e.credit), 0) AS total_credit
            FROM (
            """ + CreditGrantMapper.EXPORT_CREDITS + """
            ) e
                     JOIN student s ON s.id = e.student_id
                     JOIN `user` u ON u.id = s.user_id
                     LEFT JOIN class c ON c.id = s.class_id
                     LEFT JOIN college co ON co.id = s.college_id
            <if test="semesterId != null">WHERE e.semester_id = #{semesterId}</if>
            GROUP BY s.id, co.name, s.student_no, c.name, u.name
            ORDER BY co.name, c.name, s.student_no
            </script>
            """)
    List<ExportRowVO> selectExportRows(@Param("semesterId") Long semesterId);

    /**
     * 汇总：明细按学院聚合。三列都能由 {@link #selectExportRows} 的结果现算出来，
     * 不存在「汇总专属口径」（SPEC 9.7 要求二者一致，抽样核对时逐列可比）。
     *
     * <p>提交学生数按有过申报的学生去重。
     */
    @Select("""
            <script>
            SELECT co.name                            AS college_name,
                   COUNT(DISTINCT CASE WHEN e.submitted = 1 THEN s.id END) AS student_count,
                   SUM(e.submitted) AS record_count,
                   COALESCE(SUM(e.credit), 0) AS total_credit
            FROM (
            """ + CreditGrantMapper.EXPORT_CREDITS + """
            ) e
                     JOIN student s ON s.id = e.student_id
                     JOIN college co ON co.id = s.college_id
            <if test="semesterId != null">WHERE e.semester_id = #{semesterId}</if>
            GROUP BY co.id, co.name
            ORDER BY co.id
            </script>
            """)
    List<ExportSummaryVO> selectExportSummary(@Param("semesterId") Long semesterId);
}
