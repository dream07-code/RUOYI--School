package com.ruoyi.credit.domain.vo;

import com.ruoyi.credit.domain.entity.Student;

import java.math.BigDecimal;

public class StudentVO {

    private Long id;
    private String studentNo;
    private String name;
    private Long collegeId;
    private String collegeName;
    private String major;
    private Long classId;
    private String className;
    private String grade;
    private BigDecimal totalCredit;
    private long recognizedCount;

    public static StudentVO of(Student entity, String name, String collegeName, String className, String grade,
                               StudentCreditSummaryVO credits) {
        StudentVO vo = new StudentVO();
        vo.id = entity.getId();
        vo.studentNo = entity.getStudentNo();
        vo.name = name;
        vo.collegeId = entity.getCollegeId();
        vo.collegeName = collegeName;
        vo.major = entity.getMajor();
        vo.classId = entity.getClassId();
        vo.className = className;
        vo.grade = grade;
        vo.totalCredit = credits == null ? BigDecimal.ZERO : credits.totalCredit();
        vo.recognizedCount = credits == null ? 0 : credits.recognizedCount();
        return vo;
    }

    public Long getId() {
        return id;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getName() {
        return name;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public String getCollegeName() {
        return collegeName;
    }

    public String getMajor() {
        return major;
    }

    public Long getClassId() {
        return classId;
    }

    public String getClassName() {
        return className;
    }

    public String getGrade() {
        return grade;
    }

    public BigDecimal getTotalCredit() {
        return totalCredit;
    }

    public long getRecognizedCount() {
        return recognizedCount;
    }
}
