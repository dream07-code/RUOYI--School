package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.JudgeInput;
import com.ruoyi.credit.ai.AiModels.JudgeOutcome;
import com.ruoyi.credit.ai.AiModels.StructuredFields;
import com.ruoyi.credit.ai.AiModels.VisualReading;

import java.util.List;

/**
 * 大模型能力抽象（SPEC 5.8.1 ②④，spec/01-architecture.md 决策 10）。
 *
 * <p>拆成「结构化提取」与「判定」两个动作，是因为二者在流水线里位置不同：
 * 前者夹在 OCR 与规则校验之间，后者在规则校验之后、需要吃规则校验的结论。
 */
public interface LlmClient {

    /** 实现标识，与 {@code app.ai.provider} 取值一致 */
    String name();

    /**
     * ② 从识别出的文本中抽取结构化字段（姓名、竞赛名称、级别、等级、时间、编号、位次）。
     * 无可用文本或模型不可用时返回不可用产物。
     */
    StructuredFields structure(List<AiModels.OcrText> texts);

    /** 独立读取原图赛段，文字路径不可用时同时提取申报核验字段。 */
    default VisualReading readImages(List<String> fileUrls, boolean includeFields) {
        return new VisualReading(StructuredFields.unavailable(name(), "当前审核方式未启用原图识别"), null);
    }

    /**
     * ④ 综合判定。**只标注不判定**（决策 4）：返回 NORMAL / ANOMALY / SYSTEM_ERROR 与中文原因，
     * 不改变申报状态、不决定通过与否。
     */
    JudgeOutcome judge(JudgeInput input);
}
