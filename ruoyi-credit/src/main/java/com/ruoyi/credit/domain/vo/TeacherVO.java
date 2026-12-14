package com.ruoyi.credit.domain.vo;

public class TeacherVO {

    private Long id;
    private Long userId;
    private String teacherNo;
    private String name;
    private Long classCount;

    public TeacherVO(Long id, Long userId, String teacherNo, String name, Long classCount) {
        this.id = id;
        this.userId = userId;
        this.teacherNo = teacherNo;
        this.name = name;
        this.classCount = classCount;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getTeacherNo() {
        return teacherNo;
    }

    public String getName() {
        return name;
    }

    public Long getClassCount() {
        return classCount;
    }
}
