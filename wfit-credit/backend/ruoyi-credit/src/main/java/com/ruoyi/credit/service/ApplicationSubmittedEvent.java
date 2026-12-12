package com.ruoyi.credit.service;

/**
 * 申报首次提交、审核前修改或驳回后重提时发布，用于触发 AI 审核流水线。
 *
 * <p>由 {@link AiAuditTrigger} 以 {@code AFTER_COMMIT} 监听：落库成功才跑 AI，
 * 事务回滚则不发车，避免对一条并不存在的记录做审核。
 */
public record ApplicationSubmittedEvent(Long applicationId) {
}
