package com.ruoyi.credit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 开启 {@code @Async}：AI 审核流水线在提交事务提交后异步执行（spec/04-state-machine.md T2/T3）。
 *
 * <p>之所以必须异步：OCR 与大模型调用是秒级的外部依赖，若嵌在提交事务里，既会把数据库连接
 * 按外部接口的耗时占住，又会因 AI 失败回滚掉一次合法的申报（SPEC 5.8.3 要求 AI 异常
 * 不影响人工审核）。执行器用 Spring Boot 自动装配的 {@code applicationTaskExecutor}，
 * 池大小由 {@code spring.task.execution.*} 调整。
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
