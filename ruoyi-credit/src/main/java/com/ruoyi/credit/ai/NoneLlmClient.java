package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.JudgeInput;
import com.ruoyi.credit.ai.AiModels.JudgeOutcome;
import com.ruoyi.credit.ai.AiModels.StructuredFields;
import com.ruoyi.credit.domain.enums.AiOverallEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * {@code app.ai.provider=none}：未配置大模型凭据时的严格降级实现（决策 10）。
 *
 * <p>结构化提取与 AI 判定均不可用，判定一律 {@code SYSTEM_ERROR}，全量转人工。
 */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "none")
public class NoneLlmClient implements LlmClient {

    static final String NOTE = "未配置大模型凭据（app.ai.provider=none），无法自动提取与判定";

    @Override
    public String name() {
        return "none";
    }

    @Override
    public StructuredFields structure(List<AiModels.OcrText> texts) {
        return StructuredFields.unavailable(name(), NOTE);
    }

    @Override
    public JudgeOutcome judge(JudgeInput input) {
        return new JudgeOutcome(AiOverallEnum.SYSTEM_ERROR,
                "AI 服务未接入（app.ai.provider=none），材料未能自动核验，已转人工审核。",
                name(), true, Map.of("degraded", true, "reason", NOTE));
    }
}
