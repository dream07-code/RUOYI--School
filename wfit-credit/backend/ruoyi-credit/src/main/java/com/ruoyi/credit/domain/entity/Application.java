package com.ruoyi.credit.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.ruoyi.credit.domain.enums.ApplicationCategory;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.CreditRuleGroup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 申报记录（spec/02-database.md §9）。
 * <p>{@code autoResultMap = true} 是 JSON 列走 {@link JacksonTypeHandler} 反序列化的前提。
 */
@TableName(value = "application", autoResultMap = true)
public class Application {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long semesterId;

    /** 竞赛类型（由竞赛名称带出，快照冗余，SPEC 7.1） */
    private String competitionType;

    private String competitionName;

    private CreditRuleGroup creditRuleGroup;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String competitionEdition;

    private String competitionLevel;

    private String awardLevel;

    private String position;

    private LocalDate awardTime;

    /**
     * 证书编号（非必填）。{@code ALWAYS} 策略是必要的：学生修改申报时可能清空编号，
     * 而 MyBatis-Plus 默认的 NOT_NULL 策略会跳过 null 字段导致清空失效。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String certificateNo;

    /** 材料附件地址列表（JPG/PNG/PDF），DB 为 JSON 列 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> attachmentUrls;

    private BigDecimal finalCredit;

    private BigDecimal creditSnapshot;

    private ApplicationStateEnum state;

    /**
     * 逻辑删除标记（spec/01-architecture.md 决策 8）。学生撤销后置 1，记录与
     * ai_audit_result / audit_record 一并保留，满足 SPEC 8 的永久留存与可追溯。
     * 由 MyBatis-Plus 自动追加 {@code deleted = 0} 过滤，业务代码无需显式处理。
     */
    @TableLogic
    private Integer deleted;

    private String resubmitRemark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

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

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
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

    public CreditRuleGroup getCreditRuleGroup() {
        return creditRuleGroup;
    }

    public ApplicationCategory getProjectCategory() {
        return creditRuleGroup == CreditRuleGroup.TRAINING ? ApplicationCategory.TRAINING : ApplicationCategory.COMPETITION;
    }

    public void setCreditRuleGroup(CreditRuleGroup creditRuleGroup) {
        this.creditRuleGroup = creditRuleGroup;
    }

    public String getCompetitionEdition() {
        return competitionEdition;
    }

    public void setCompetitionEdition(String competitionEdition) {
        this.competitionEdition = competitionEdition;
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
        return position;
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

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public BigDecimal getFinalCredit() {
        return finalCredit;
    }

    public void setFinalCredit(BigDecimal finalCredit) {
        this.finalCredit = finalCredit;
    }

    public BigDecimal getCreditSnapshot() {
        return creditSnapshot;
    }

    public void setCreditSnapshot(BigDecimal creditSnapshot) {
        this.creditSnapshot = creditSnapshot;
    }

    public ApplicationStateEnum getState() {
        return state;
    }

    public void setState(ApplicationStateEnum state) {
        this.state = state;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getResubmitRemark() {
        return resubmitRemark;
    }

    public void setResubmitRemark(String resubmitRemark) {
        this.resubmitRemark = resubmitRemark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
