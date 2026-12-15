package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.OcrText;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

/**
 * {@code app.ai.provider=local}（开发默认）：不接入真实 OCR，如实标注该阶段降级。
 *
 * <p>关键约定：**① 降级不等于 SYSTEM_ERROR**。SYSTEM_ERROR 由 ④ 判定给出（见
 * {@link LocalLlmClient}），因此本阶段的不可用只是「本环境未接入」，会在 dimensions
 * 里留痕，但不会把整条记录打成系统异常。SPEC 5.8.3 的「材料无法识别 → 系统异常」
 * 针对的是接入后识别失败，由 {@code none} / {@code tencent} 两档负责。
 *
 * <p>{@code openai-compatible} 是科创侧取值（两模块共用 {@code app.ai.provider}），该档下
 * 本模块不接 OCR，同样落到本实现。
 */
@Component
@ConditionalOnExpression("'${app.ai.provider:local}' == 'local' or '${app.ai.provider:local}' == 'openai-compatible'")
public class LocalOcrClient implements OcrClient {

    static final String NOTE =
            "开发环境未接入 OCR（app.ai.provider=local），本阶段不作文本识别；"
                    + "③ 规则校验与 ④ 判定改由确定性规则 + 启发式完成";

    @Override
    public String name() {
        return "local";
    }

    @Override
    public OcrText extract(String fileUrl, String filename) {
        return OcrText.unavailable(fileUrl, name(), NOTE);
    }
}
