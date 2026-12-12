package com.ruoyi.credit.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.vo.AuditQueueItemVO;
import com.ruoyi.credit.domain.vo.AuditStatsVO;
import com.ruoyi.credit.domain.vo.ClassProgressVO;
import com.ruoyi.credit.domain.vo.StudentCreditSummaryVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ApplicationMapper extends BaseMapper<Application> {

    default Application selectForUpdate(Long id) {
        return selectOne(Wrappers.<Application>lambdaQuery()
                .eq(Application::getId, id)
                .last("FOR UPDATE"));
    }

    @Select("""
            <script>
            SELECT a.student_id, COUNT(*) AS recognized_count, COALESCE(SUM(a.credit), 0) AS total_credit
            FROM (
            """ + CreditGrantMapper.RECOGNIZED_CREDITS + """
            ) a
            WHERE a.student_id IN
            <foreach collection="studentIds" item="studentId" open="(" separator="," close=")">
                #{studentId}
            </foreach>
            <if test="semesterId != null">AND a.semester_id = #{semesterId}</if>
            GROUP BY a.student_id
            </script>
            """)
    List<StudentCreditSummaryVO> selectStudentCreditSummaries(@Param("studentIds") List<Long> studentIds,
                                                              @Param("semesterId") Long semesterId);

    /**
     * 审核队列（spec/03-api.md §2.5）：application 联 student / user / class / college /
     * semester / ai_audit_result，班主任、学院、学生处三级队列共用同一形状。
     *
     * <p><b>为什么手写 SQL</b>：队列要求「AI 异常优先置顶」，而 overall 在另一张表，LambdaQuery
     * 无法跨表排序；列表还要展示申报人归属（姓名/班级/学院），同样是单表做不到的。
     *
     * <p><b>数据范围照旧生效</b>：本语句未跳过数据权限，WHERE 仍由 DataScopeSqlHandler 注入
     * （application 与 student 两张表都会被改写），越权数据在 SQL 层即不可见
     * （spec/05-permission.md §2、§5-2）。
     *
     * <p><b>为什么显式写 {@code a.deleted = 0}</b>：{@code @TableLogic} 只对 Wrapper 生成的
     * SQL 追加过滤，手写语句必须自己带上，否则已撤销的申报会重新出现在审核队列里。
     *
     * <p>排序优先级 ANOMALY(0) → SYSTEM_ERROR(1) → NORMAL(2) → 无结果(3)：异常记录必须被班主任
     * 优先看到；系统异常表示「材料没能自动核验」，同样需要人工过目，故也排在正常之前
     * （TASK-007 交付 1「AI 异常优先置顶」）。
     *
     * <p><b>学院端的三个维度</b>（班级 / 年级 / 竞赛类型，SPEC 5.3）：班级与年级都落在
     * {@code class} 上，竞赛类型是 {@code application} 的快照冗余列。
     *
     * @param state           状态过滤（枚举码）；null 表示不限
     * @param aiOverall       AI 结论过滤（枚举码）；null 表示不限
     * @param classId         班级过滤；null 表示不限
     * @param grade           年级过滤（class.grade）；null 表示不限
     * @param competitionType 竞赛类型过滤；null 表示不限
     * @param abnormalOnly    true 时只保留「AI 异常/系统异常 或 已驳回」的问题数据（学院异常专项页）
     */
    @Select("""
            <script>
            SELECT a.id                           AS id,
                   a.student_id                   AS student_id,
                   s.student_no                   AS student_no,
                   u.name                         AS student_name,
                   s.class_id                     AS class_id,
                   c.name                         AS class_name,
                   s.college_id                   AS college_id,
                   co.name                        AS college_name,
                   a.semester_id                  AS semester_id,
                   sem.name                       AS semester_name,
                   a.competition_type             AS competition_type,
                   a.competition_name             AS competition_name,
                   a.competition_level            AS competition_level,
                   a.award_level                  AS award_level,
                   a.position                     AS position,
                   a.award_time                   AS award_time,
                   a.certificate_no               AS certificate_no,
                   a.final_credit                 AS final_credit,
                   a.state                        AS state,
                   ai.overall                     AS ai_overall,
                   ai.reasons                     AS ai_reasons,
                   JSON_LENGTH(a.attachment_urls) AS attachment_count,
                   a.created_at                   AS submitted_at,
                   a.updated_at                   AS updated_at
            FROM application a
                     JOIN student s ON s.id = a.student_id
                     JOIN `user` u ON u.id = s.user_id
                     LEFT JOIN class c ON c.id = s.class_id
                     LEFT JOIN college co ON co.id = s.college_id
                     LEFT JOIN semester sem ON sem.id = a.semester_id
                     LEFT JOIN ai_audit_result ai ON ai.application_id = a.id
            WHERE a.deleted = 0
            <if test="state != null">AND a.state = #{state}</if>
            <if test="aiOverall != null">AND ai.overall = #{aiOverall}</if>
            <if test="semesterId != null">AND a.semester_id = #{semesterId}</if>
            <if test="classId != null">AND s.class_id = #{classId}</if>
            <if test="collegeId != null">AND s.college_id = #{collegeId}</if>
            <if test="grade != null">AND c.grade = #{grade}</if>
            <if test="competitionType != null">AND a.competition_type = #{competitionType}</if>
            <if test="keyword != null">
                AND (a.competition_name LIKE CONCAT('%', #{keyword}, '%')
                     OR u.name LIKE CONCAT('%', #{keyword}, '%')
                     OR s.student_no LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="abnormalOnly != null and abnormalOnly">
                AND (ai.overall IN ('ANOMALY', 'SYSTEM_ERROR') OR a.state = 'REJECTED')
            </if>
            ORDER BY CASE ai.overall
                         WHEN 'ANOMALY' THEN 0
                         WHEN 'SYSTEM_ERROR' THEN 1
                         WHEN 'NORMAL' THEN 2
                         ELSE 3
                     END, a.created_at DESC, a.id DESC
            </script>
            """)
    IPage<AuditQueueItemVO> selectAuditQueue(IPage<AuditQueueItemVO> page,
                                             @Param("state") String state,
                                             @Param("aiOverall") String aiOverall,
                                             @Param("semesterId") Long semesterId,
                                             @Param("keyword") String keyword,
                                             @Param("classId") Long classId,
                                             @Param("collegeId") Long collegeId,
                                             @Param("grade") String grade,
                                             @Param("competitionType") String competitionType,
                                             @Param("abnormalOnly") Boolean abnormalOnly);

    /**
     * 审核统计面板（SPEC 5.3 学院端 / SPEC 5.4 学生处端；spec/03-api.md §2.5）。
     * 三级共用：层级差别只有「算哪一级的结论」（{@code stage}）与「哪一态算待审」
     * （{@code pendingState}）。
     *
     * <p><b>为什么本级结论要另起一个派生表</b>
     * （{@code audit_records}）：{@code audit_record} 与 {@code application} 是一对多，
     * 直接 JOIN 会让同一条申报因多条留痕被重复计数（驳回后再申报 → 重新审核 → 第二条留痕）。
     * 派生表先按 application_id 收敛成一行，再左连接，计数才不会被放大。
     *
     * <p><b>为什么 {@code passed}/{@code rejected} 必须按 stage 取而不能数 state</b>：
     * {@code REJECTED} 是三级共用的状态值，班主任驳回与学生处驳回同样落在它上面，
     * 数 state 会把别人的不通过算成本级的。
     *
     * <p>数据范围照旧由 DataScope 注入（{@code application} 被改写），统计口径与队列明细同源，
     * 面板数字因此与明细一致；学生处为 ALL 范围，即全校口径。
     *
     * @param semesterId   学期过滤；null 表示不限
     * @param stage        统计哪一级的审核结论（AuditStageEnum 枚举码）
     * @param pendingState 哪一态算「待本级审核」（ApplicationStateEnum 枚举码）
     */
    @Select("""
            <script>
            SELECT COUNT(*)                                                    AS total,
                   COALESCE(SUM(CASE WHEN ai.overall = 'ANOMALY' THEN 1 ELSE 0 END), 0) AS ai_anomaly,
                   COALESCE(SUM(CASE WHEN a.state = #{pendingState} THEN 1 ELSE 0 END), 0) AS pending,
                   COALESCE(SUM(CASE WHEN ar.passed = 1 THEN 1 ELSE 0 END), 0) AS passed,
                   COALESCE(SUM(CASE WHEN ar.rejected = 1 THEN 1 ELSE 0 END), 0) AS rejected,
                   COALESCE(SUM(CASE WHEN ar.passed = 1 OR ar.rejected = 1 THEN 1 ELSE 0 END), 0) AS reviewed
            FROM application a
                     LEFT JOIN ai_audit_result ai ON ai.application_id = a.id
                     LEFT JOIN (SELECT application_id,
                                       MAX(CASE WHEN action = 'PASS' THEN 1 ELSE 0 END)   AS passed,
                                       MAX(CASE WHEN action = 'REJECT' THEN 1 ELSE 0 END) AS rejected
                                FROM audit_record
                                WHERE stage = #{stage}
                                GROUP BY application_id) ar ON ar.application_id = a.id
            WHERE a.deleted = 0
            <if test="semesterId != null">AND a.semester_id = #{semesterId}</if>
            </script>
            """)
    AuditStatsVO selectAuditStats(@Param("semesterId") Long semesterId,
                                  @Param("stage") String stage,
                                  @Param("pendingState") String pendingState);

    /**
     * 学院端「各班级审核完成进度」（SPEC 5.3；spec/03-api.md §2.5）。
     *
     * <p><b>为什么主表是 {@code student} 而不是 {@code class}</b>：DataScope 对 JOIN 进来的表
     * 把条件写进 ON（保住 LEFT JOIN 语义），只有 FROM 主表才落到 WHERE。若以 {@code class}
     * 为主表，外院的班级会带着「全 0」的行一起出现在本院进度里；改为从学生档案出发，
     * 本院条件落在 WHERE 上，进度表自然只含本院的班级。
     *
     * <p>代价是没有学生的班级不会出现——那种班级本来也没有申报数据可谈。
     */
    @Select("""
            <script>
            SELECT c.id                                                             AS class_id,
                   c.name                                                           AS class_name,
                   c.grade                                                          AS grade,
                   COUNT(a.id)                                                      AS total,
                   COALESCE(SUM(CASE WHEN a.state = 'COLLEGE_PENDING' THEN 1 ELSE 0 END), 0) AS pending,
                   COALESCE(SUM(CASE WHEN ar.passed = 1 THEN 1 ELSE 0 END), 0)      AS passed,
                   COALESCE(SUM(CASE WHEN ar.rejected = 1 THEN 1 ELSE 0 END), 0)    AS rejected
            FROM student s
                     JOIN class c ON c.id = s.class_id
                     LEFT JOIN application a ON a.student_id = s.id AND a.deleted = 0
                         <if test="semesterId != null">AND a.semester_id = #{semesterId}</if>
                     LEFT JOIN (SELECT application_id,
                                       MAX(CASE WHEN action = 'PASS' THEN 1 ELSE 0 END)   AS passed,
                                       MAX(CASE WHEN action = 'REJECT' THEN 1 ELSE 0 END) AS rejected
                                FROM audit_record
                                WHERE stage = 'COLLEGE'
                                GROUP BY application_id) ar ON ar.application_id = a.id
            GROUP BY c.id, c.name, c.grade
            ORDER BY c.id
            </script>
            """)
    List<ClassProgressVO> selectClassProgress(@Param("semesterId") Long semesterId);

    /**
     * 绕过数据范围按 id 探测存在性，<b>只返回主键</b>。
     *
     * <p>用途单一：审核模块要区分「记录不存在」（404）与「不在本人管理范围」（40303）。
     * 收口后的查询对这两种情况都返回 null，靠这一个探测位才能给出准确错误码
     * （spec/05-permission.md §5-2）。故意只返回 id——避免它被当成业务数据的旁路读取，
     * 也避免手写 SELECT * 绕过 {@code attachment_urls} 的 JSON TypeHandler。
     *
     * @return 记录 id；不存在（含已逻辑删除）返回 null
     */
    @InterceptorIgnore(dataPermission = "true")
    @Select("SELECT id FROM application WHERE id = #{id} AND deleted = 0")
    Long selectIdIgnoringScope(@Param("id") Long id);
}
