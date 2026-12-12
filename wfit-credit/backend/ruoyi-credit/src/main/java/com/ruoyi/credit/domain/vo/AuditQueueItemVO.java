package com.ruoyi.credit.domain.vo;

import com.ruoyi.credit.domain.enums.AiOverallEnum;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 审核队列行（spec/03-api.md §2.5）：班主任 / 学院 / 学生处三级队列共用同一形状。
 *
 * <p>由 {@code ApplicationMapper#selectAuditQueue} 联表直出——队列既要跨表排序（AI 结论在
 * {@code ai_audit_result}），又要展示申报人归属（学生姓名/班级/学院），单表 LambdaQuery 做不到。
 *
 * <p>用 POJO 而非 record：MyBatis 靠无参构造 + setter 自动映射结果集，不依赖编译期参数名。
 * 字段名与 SQL 别名一一对应（`ai_overall` → {@code aiOverall}）。
 *
 * <p>{@code stateText} / {@code aiOverallText} 由 {@link #fillLabels()} 从枚举补齐，
 * 使前端拿到即可直接展示（01-architecture 决策 4：中文映射在后端完成）。
 */
public class AuditQueueItemVO {

    /** 申报记录 id */
    private Long id;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private Long classId;
    private String className;
    private Long collegeId;
    private String collegeName;
    private Long semesterId;
    private String semesterName;
    private String competitionType;
    private String competitionName;
    private String competitionLevel;
    private String awardLevel;
    private String position;
    private LocalDate awardTime;
    private String certificateNo;
    private BigDecimal finalCredit;
    /** 状态枚举码（ApplicationStateEnum.name()） */
    private String state;
    private String stateText;
    /** AI 结论枚举码；尚未跑过流水线时为 null */
    private String aiOverall;
    private String aiOverallText;
    private String aiReasons;
    private Integer attachmentCount;
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;

    /** 由枚举码补出中文文案；未知取值时原样回填，不抛异常（列表渲染不应因脏数据中断）。 */
    public void fillLabels() {
        ApplicationStateEnum stateEnum = ApplicationStateEnum.of(state);
        if (stateEnum != null) {
            this.stateText = stateEnum.label();
        }
        if (aiOverall != null) {
            AiOverallEnum overallEnum = AiOverallEnum.of(aiOverall);
            this.aiOverallText = overallEnum == null ? aiOverall : overallEnum.label();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public String getSemesterName() {
        return semesterName;
    }

    public void setSemesterName(String semesterName) {
        this.semesterName = semesterName;
    }

    public String getCompetitionType() {
        return competitionType;
    }

    public void setCompetitionType(String competitionType) {
        this.competitionType = competitionType;
    }

    public String getCompetitionName() {
        return competitionName;
    }

    public void setCompetitionName(String competitionName) {
        this.competitionName = competitionName;
    }

    public String getCompetitionLevel() {
        return competitionLevel;
    }

    public void setCompetitionLevel(String competitionLevel) {
        this.competitionLevel = competitionLevel;
    }

    public String getAwardLevel() {
        return awardLevel;
    }

    public void setAwardLevel(String awardLevel) {
        this.awardLevel = awardLevel;
    }

    public String getPosition() {
        return PositionEnum.displayLabel(position);
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDate getAwardTime() {
        return awardTime;
    }

    public void setAwardTime(LocalDate awardTime) {
        this.awardTime = awardTime;
    }

    public String getCertificateNo() {
        return certificateNo;
    }

    public void setCertificateNo(String certificateNo) {
        this.certificateNo = certificateNo;
    }

    public BigDecimal getFinalCredit() {
        return finalCredit;
    }

    public void setFinalCredit(BigDecimal finalCredit) {
        this.finalCredit = finalCredit;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getStateText() {
        return stateText;
    }

    public void setStateText(String stateText) {
        this.stateText = stateText;
    }

    public String getAiOverall() {
        return aiOverall;
    }

    public void setAiOverall(String aiOverall) {
        this.aiOverall = aiOverall;
    }

    public String getAiOverallText() {
        return aiOverallText;
    }

    public void setAiOverallText(String aiOverallText) {
        this.aiOverallText = aiOverallText;
    }

    public String getAiReasons() {
        return aiReasons;
    }

    public void setAiReasons(String aiReasons) {
        this.aiReasons = aiReasons;
    }

    public Integer getAttachmentCount() {
        return attachmentCount;
    }

    public void setAttachmentCount(Integer attachmentCount) {
        this.attachmentCount = attachmentCount;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
