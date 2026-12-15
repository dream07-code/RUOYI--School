package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.JudgeInput;
import com.ruoyi.credit.ai.AiModels.JudgeOutcome;
import com.ruoyi.credit.ai.AiModels.StructuredFields;
import com.ruoyi.credit.domain.enums.AiOverallEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code app.ai.provider=local}（开发默认）：不调用大模型，用确定性规则 + 启发式替代 ② 与 ④。
 *
 * <p>之所以要这一档：{@code none} 会把每条记录都判成 SYSTEM_ERROR，NORMAL / ANOMALY 两条分支
 * 及其前端呈现（绿/红标签、班主任队列优先置顶）在无凭据环境下永远无法核验。本实现让判定
 * 基于系统里**真实存在**的数据（规则校验结论、证书编号、同期同类申报密度），因此结论可复现、
 * 可断言，且不伪造任何 OCR 产物。
 *
 * <p>降级事实完整写进 dimensions 与 {@code degraded} 标记，便于区分「真 AI 判定」与「启发式判定」。
 *
 * <p>{@code openai-compatible} 是科创（ruoyi-kechuang）侧的取值，两模块共用 {@code app.ai.provider}
 * 这一个键。科创接了大模型时，本模块的 AI 审核仍走本地规则（接大模型需 {@code tencent} 档
 * 及腾讯云 OCR 凭据，见 {@code OpenAiConfig}），故该取值下同样落到本实现。
 */
@Component
@ConditionalOnExpression("'${app.ai.provider:local}' == 'local' or '${app.ai.provider:local}' == 'openai-compatible'")
public class LocalLlmClient implements LlmClient {

    static final String STRUCTURE_NOTE = "开发环境未接入大模型（app.ai.provider=local），无法从材料文本中抽取字段";

    @Override
    public String name() {
        return "local";
    }

    @Override
    public StructuredFields structure(List<AiModels.OcrText> texts) {
        return StructuredFields.unavailable(name(), STRUCTURE_NOTE);
    }

    @Override
    public JudgeOutcome judge(JudgeInput input) {
        // ③ 的违规项与下面的启发式可能指向同一事实（如证书编号缺失），用 Set 去重后按序输出
        Set<String> reasons = new LinkedHashSet<>();

        // ③ 规则校验的确定性结论优先
        if (!input.rules().passed()) {
            reasons.addAll(input.rules().violations());
        }

        // ③ 同期同类型申报过密：疑似重复申报
        if (input.sameTypeInSemester() > input.sameTypeLimit()) {
            reasons.add("本学期「" + input.competitionType() + "」已申报 "
                    + input.sameTypeInSemester() + " 条，超过 " + input.sameTypeLimit()
                    + " 条，疑似重复申报");
        }

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("degraded", true);
        detail.put("rule", "确定性规则 + 启发式（未接入大模型）");
        detail.put("signals", Map.of(
                "ruleViolations", input.rules().violations().size(),
                "certificateNoPresent", input.certificateNo() != null,
                "sameTypeInSemester", input.sameTypeInSemester(),
                "sameTypeLimit", input.sameTypeLimit()));

        if (reasons.isEmpty()) {
            return new JudgeOutcome(AiOverallEnum.NORMAL,
                    "规则校验全部通过，未发现异常信号；本结论由开发环境启发式给出，仍须人工复核。",
                    name(), true, detail);
        }
        return new JudgeOutcome(AiOverallEnum.ANOMALY,
                String.join("\n", reasons),
                name(), true, detail);
    }
}
