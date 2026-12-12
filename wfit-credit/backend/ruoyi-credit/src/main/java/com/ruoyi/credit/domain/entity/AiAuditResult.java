package com.ruoyi.credit.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.ruoyi.credit.domain.enums.AiOverallEnum;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * AI 审核结果（spec/02-database.md §11），永久留存。
 * <p>由 AI 审核流水线写入，本任务仅只读用于申报详情。
 */
@TableName(value = "ai_audit_result", autoResultMap = true)
public class AiAuditResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;

    private AiOverallEnum overall;

    /** 各阶段明细：OCR 文本、结构化字段、规则校验、AI 判定（SPEC 5.8.1） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> dimensions;

    /** 异常原因说明（AI 生成的中文文案，前端不加工不翻译） */
    private String reasons;

    /** AI 接口原始返回，留存追溯 */
    private String rawPayload;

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

    public AiOverallEnum getOverall() {
        return overall;
    }

    public void setOverall(AiOverallEnum overall) {
        this.overall = overall;
    }

    public Map<String, Object> getDimensions() {
        return dimensions;
    }

    public void setDimensions(Map<String, Object> dimensions) {
        this.dimensions = dimensions;
    }

    public String getReasons() {
        return reasons;
    }

    public void setReasons(String reasons) {
        this.reasons = reasons;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
