package com.ruoyi.credit.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 提交后自动触发 AI 审核（SPEC 5.8.1 流水线、spec/03-api.md §2.4「默认提交后自动触发」）。
 *
 * <p><b>为什么是 AFTER_COMMIT</b>：只有申报真的落库了才发车。若在事务进行中触发，异步线程
 * 会读不到尚未提交的行（not found），而事务一旦回滚还会对一条并不存在的记录留下审核结果。
 *
 * <p><b>为什么本类不再加 {@code @Async}</b>：本方法在提交线程里同步执行、只做一次交接；真正
 * 的异步在 {@link AiAuditService#auditAsync}。两个注解叠在同一方法上时，事务同步回调与异步代理
 * 的先后顺序依赖 Advisor 排序，容易出现「回调在异步线程里找不到事务、于是静默不执行」的坑；
 * 拆成「何时触发」与「在哪执行」两处，语义直白且不依赖排序。
 */
@Component
public class AiAuditTrigger {

    private final AiAuditService aiAuditService;

    public AiAuditTrigger(AiAuditService aiAuditService) {
        this.aiAuditService = aiAuditService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(ApplicationSubmittedEvent event) {
        aiAuditService.auditAsync(event.applicationId());
    }
}
