package com.ruoyi.credit.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.ruoyi.credit.domain.entity.Student;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface StudentMapper extends BaseMapper<Student> {

    /** 学分排序先应用于全部符合条件的学生，随后由分页插件取当前页。 */
    @Select("""
            <script>
            SELECT student.*
            FROM student
            LEFT JOIN (
                SELECT a.student_id, SUM(a.credit) AS total_credit
                FROM (
                """ + CreditGrantMapper.RECOGNIZED_CREDITS + """
                ) a
                WHERE 1 = 1
                <if test="semesterId != null">AND a.semester_id = #{semesterId}</if>
                GROUP BY a.student_id
            ) credits ON credits.student_id = student.id
            ${ew.customSqlSegment}
            ORDER BY COALESCE(credits.total_credit, 0)
            <choose><when test="creditAscending">ASC</when><otherwise>DESC</otherwise></choose>,
            student.student_no ASC
            </script>
            """)
    IPage<Student> selectPageByCredit(IPage<Student> page,
                                      @Param(Constants.WRAPPER) Wrapper<Student> filters,
                                      @Param("semesterId") Long semesterId,
                                      @Param("creditAscending") boolean creditAscending);
}
