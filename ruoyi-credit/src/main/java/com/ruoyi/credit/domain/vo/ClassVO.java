package com.ruoyi.credit.domain.vo;

import com.ruoyi.credit.domain.entity.SchoolClass;

public class ClassVO {

    private Long id;
    private Long collegeId;
    private String collegeName;
    private String name;
    private String grade;
    private Long teacherId;
    private String teacherName;
    private Long studentCount;

    public static ClassVO of(SchoolClass entity, String collegeName, String teacherName, Long studentCount) {
        ClassVO vo = new ClassVO();
        vo.id = entity.getId();
        vo.collegeId = entity.getCollegeId();
        vo.collegeName = collegeName;
        vo.name = entity.getName();
        vo.grade = entity.getGrade();
        vo.teacherId = entity.getTeacherId();
        vo.teacherName = teacherName;
        vo.studentCount = studentCount;
        return vo;
    }

    public Long getId() {
        return id;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public String getCollegeName() {
        return collegeName;
    }

    public String getName() {
        return name;
    }

    public String getGrade() {
        return grade;
    }

    public Long getTeacherId() {
        return teacherId;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public Long getStudentCount() {
        return studentCount;
    }
}
