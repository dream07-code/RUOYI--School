package com.ruoyi.credit.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.credit.domain.enums.AuditActionEnum;
import com.ruoyi.credit.domain.enums.AuditStageEnum;

import java.time.LocalDateTime;

/** 审核记录（spec/02-database.md §10）；由三级审核任务写入，本任务仅只读用于申报详情。 */
@TableName("audit_record")
public class AuditRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;

    /** FK(逻辑) 审核人 user.id */
    private Long auditorId;

    private AuditStageEnum stage;

    private AuditActionEnum action;

    private String remark;

    /** 被推翻的审核记录 ID（纠错场景） */
    private Long overrideTargetId;

    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getAuditorId() {
        return auditorId;
    }

    public void setAuditorId(Long auditorId) {
        this.auditorId = auditorId;
    }

    public AuditStageEnum getStage() {
        return stage;
    }

    public void setStage(AuditStageEnum stage) {
        this.stage = stage;
    }

    public AuditActionEnum getAction() {
        return action;
    }

    public void setAction(AuditActionEnum action) {
        this.action = action;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Long getOverrideTargetId() {
        return overrideTargetId;
    }

    public void setOverrideTargetId(Long overrideTargetId) {
        this.overrideTargetId = overrideTargetId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
