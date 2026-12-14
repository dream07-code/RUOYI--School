package com.ruoyi.credit.domain.excel;

import com.alibaba.excel.annotation.ExcelProperty;

/**
 * 教师导入模板：工号、姓名。班级绑定关系在班级维护中设置（class.teacher_id）。
 */
public class TeacherImportRow {

    @ExcelProperty("工号")
    private String teacherNo;

    @ExcelProperty("姓名")
    private String name;

    public String getTeacherNo() {
        return teacherNo;
    }

    public void setTeacherNo(String teacherNo) {
        this.teacherNo = teacherNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
