package com.ruoyi.credit.domain.dto;

/** 审核队列筛选（spec/03-api.md §2.5），三级队列共用。 */
public class AuditQueueQuery {

    private long page = 1;
    private long size = 20;

    /**
     * 状态筛选（ApplicationStateEnum 枚举码）。省略时取该层级的待审核态
     * （班主任 = TEACHER_PENDING）；{@code ALL} 表示不限，用于回看历史。
     */
    private String state;

    /** AI 结论筛选：NORMAL / ANOMALY / SYSTEM_ERROR；省略表示不限 */
    private String aiOverall;

    private Long semesterId;

    /** 竞赛名称 / 学生姓名 / 学号 模糊匹配 */
    private String keyword;

    /** 班级筛选（学院端「按班级统计/审核」，SPEC 5.3） */
    private Long classId;

    /** 年级筛选（class.grade） */
    private String grade;

    /** 竞赛类型筛选（application.competition_type）。 */
    private String competitionType;

    /**
     * 学院筛选（student.college_id）。学生处端「按学院」查看与公示清单用（SPEC 5.4）。
     * 对学院管理员是冗余条件——数据范围已把结果钉在本院，传了也只是再缩小到本院。
     */
    private Long collegeId;

    /**
     * 只看问题数据：AI 异常 / 系统异常，或已被驳回。
     * 供学院端「异常 / 不通过记录专项页」使用（SPEC 5.3），班主任队列不传。
     */
    private Boolean abnormalOnly;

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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getAiOverall() {
        return aiOverall;
    }

    public void setAiOverall(String aiOverall) {
        this.aiOverall = aiOverall;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getCompetitionType() {
        return competitionType;
    }

    public void setCompetitionType(String competitionType) {
        this.competitionType = competitionType;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

    public Boolean getAbnormalOnly() {
        return abnormalOnly;
    }

    public void setAbnormalOnly(Boolean abnormalOnly) {
        this.abnormalOnly = abnormalOnly;
    }
}
