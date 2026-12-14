package com.ruoyi.credit.domain.dto;

/**
 * 学生列表筛选（spec/03-api.md 2.2）：学院/班级/年级/学号/姓名。
 * 数据范围由 DataScope 拦截器在 SQL 层叠加，此处只承载用户显式筛选。
 */
public class StudentQuery {

    private long page = 1;
    private long size = 20;

    private Long collegeId;
    private Long classId;
    private Long semesterId;
    private Boolean creditAscending;
    private String grade;
    private String studentNo;
    private String name;
    private String major;

    public long getPage() {
        return page;
    }

    public void setPage(long page) {
        this.page = page;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public Boolean getCreditAscending() {
        return creditAscending;
    }

    public void setCreditAscending(Boolean creditAscending) {
        this.creditAscending = creditAscending;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }
}
