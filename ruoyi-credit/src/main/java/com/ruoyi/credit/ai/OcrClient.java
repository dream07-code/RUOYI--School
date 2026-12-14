package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.OcrText;

/**
 * 材料文本识别抽象（SPEC 5.8.1 ①，spec/01-architecture.md 决策 10）。
 *
 * <p>实现与 {@code app.ai.provider} 一一对应，由 {@code @ConditionalOnProperty} 装配。
 * 图片走 OCR、PDF 走文本提取（扫描件回退 OCR），这些差异收敛在实现类内部。
 */
public interface OcrClient {

    /** 实现标识，与 {@code app.ai.provider} 取值一致 */
    String name();

    /**
     * 识别单份附件。识别失败或能力不可用一律返回不可用产物，**不抛异常**：
     * 流水线统一把该情况计入 SYSTEM_ERROR 并转人工（SPEC 5.8.3）。
     */
    OcrText extract(String fileUrl, String filename);
}
