package com.ruoyi.credit.domain.excel;

import com.alibaba.excel.annotation.ExcelProperty;

/**
 * 学生导入模板固定五字段（SPEC.md 5.6、TASK-002）：学院、专业、班级、姓名、学号。
 * 字段为定位列，其余映射为对象属性；多余列由表头校验整体拒绝。
 */
public class StudentImportRow {

    @ExcelProperty("学院")
    private String collegeName;

    @ExcelProperty("专业")
    private String major;

    @ExcelProperty("班级")
    private String className;

    @ExcelProperty("姓名")
    private String name;

    @ExcelProperty("学号")
    private String studentNo;

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }
}
