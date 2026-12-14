package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.OcrText;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * {@code app.ai.provider=none}：未配置任何 OCR 凭据时的严格降级实现（决策 10）。
 *
 * <p>不假装识别成功，一律返回不可用 —— 与 SPEC 5.8.3「材料无法识别 → 系统异常 →
 * 全部进入人工审核」逐字一致。
 */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "none")
public class NoneOcrClient implements OcrClient {

    static final String NOTE = "未配置 OCR 凭据（app.ai.provider=none），材料文本无法识别";

    @Override
    public String name() {
        return "none";
    }

    @Override
    public OcrText extract(String fileUrl, String filename) {
        return OcrText.unavailable(fileUrl, name(), NOTE);
    }
}
