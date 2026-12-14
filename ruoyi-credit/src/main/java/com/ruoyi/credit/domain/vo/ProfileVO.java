package com.ruoyi.credit.domain.vo;

import java.util.List;

/**
 * 档案摘要（spec/03-api.md 2.1）：学生带班级/学院，教师带负责班级，其余为空。
 */
public class ProfileVO {

    private String studentNo;
    private String major;
    private Long classId;
    private Long collegeId;

    private String teacherNo;
    private List<Long> classIds;

    public static ProfileVO forStudent(String studentNo, String major, Long classId, Long collegeId) {
        ProfileVO vo = new ProfileVO();
        vo.studentNo = studentNo;
        vo.major = major;
        vo.classId = classId;
        vo.collegeId = collegeId;
        return vo;
    }

    public static ProfileVO forTeacher(String teacherNo, List<Long> classIds) {
        ProfileVO vo = new ProfileVO();
        vo.teacherNo = teacherNo;
        vo.classIds = classIds;
        return vo;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getMajor() {
        return major;
    }

    public Long getClassId() {
        return classId;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public String getTeacherNo() {
        return teacherNo;
    }

    public List<Long> getClassIds() {
        return classIds;
    }
}
