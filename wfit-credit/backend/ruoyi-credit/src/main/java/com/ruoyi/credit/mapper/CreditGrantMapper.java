package com.ruoyi.credit.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface CreditGrantMapper {

    String DIRECT_CREDIT_LABEL = "学生处直接加分";

    String RECOGNIZED_CREDITS = """
            SELECT a.student_id, a.semester_id, a.final_credit AS credit
            FROM application a WHERE a.deleted = 0 AND a.state = 'FINAL_APPROVED'
            UNION ALL
            SELECT g.student_id, g.semester_id, g.credit FROM student_credit_grant g
            """;

    String EXPORT_CREDITS = """
            SELECT a.student_id, a.semester_id, 1 AS submitted,
                   CASE WHEN a.state = 'FINAL_APPROVED' THEN a.final_credit ELSE 0 END AS credit
            FROM application a WHERE a.deleted = 0
            UNION ALL
            SELECT g.student_id, g.semester_id, 0 AS submitted, g.credit FROM student_credit_grant g
            """;

    record Recipient(Long studentId, String studentNo, String studentName, String collegeName) {
    }

    record Line(Long studentId, String studentNo, BigDecimal credit) {
    }

    record Batch(String id, Long semesterId, Long operatorId, String previewRows, LocalDateTime confirmedAt) {
    }

    record Granted(Long id, String semesterName, LocalDateTime createdAt, BigDecimal credit) {
    }

    @Select("""
            <script>
            SELECT s.id AS student_id, s.student_no, u.name AS student_name, c.name AS college_name
            FROM student s JOIN `user` u ON u.id = s.user_id
            LEFT JOIN college c ON c.id = s.college_id
            WHERE s.student_no IN
            <foreach collection="numbers" item="number" open="(" separator="," close=")">#{number}</foreach>
            </script>
            """)
    List<Recipient> selectRecipients(@Param("numbers") List<String> numbers);

    @Insert("""
            INSERT INTO credit_grant_batch (id, semester_id, operator_id, preview_rows)
            VALUES (#{id}, #{semesterId}, #{operatorId}, #{previewRows})
            """)
    void insertBatch(Batch batch);

    @Select("""
            SELECT id, semester_id, operator_id, preview_rows, confirmed_at
            FROM credit_grant_batch WHERE id = #{id} AND operator_id = #{operatorId} FOR UPDATE
            """)
    Batch lockBatch(@Param("id") String id, @Param("operatorId") Long operatorId);

    @Insert("""
            <script>
            INSERT INTO student_credit_grant (batch_id, semester_id, student_id, credit) VALUES
            <foreach collection="lines" item="line" separator=",">
                (#{batchId}, #{semesterId}, #{line.studentId}, #{line.credit})
            </foreach>
            </script>
            """)
    void insertGrants(@Param("batchId") String batchId, @Param("semesterId") Long semesterId,
                      @Param("lines") List<Line> lines);

    @Update("UPDATE credit_grant_batch SET confirmed_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void markConfirmed(@Param("id") String id);

    @Select("SELECT COALESCE(SUM(credit), 0) FROM student_credit_grant WHERE student_id = #{studentId}")
    BigDecimal totalForStudent(@Param("studentId") Long studentId);

    @Select("""
            <script>
            SELECT g.id, sem.name AS semester_name, g.created_at, g.credit
            FROM student_credit_grant g LEFT JOIN semester sem ON sem.id = g.semester_id
            WHERE g.student_id = #{studentId}
            <if test="semesterId != null">AND g.semester_id = #{semesterId}</if>
            ORDER BY g.created_at DESC, g.id DESC
            </script>
            """)
    List<Granted> selectGranted(@Param("studentId") Long studentId, @Param("semesterId") Long semesterId);
}
