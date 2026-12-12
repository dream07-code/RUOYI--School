package com.ruoyi.credit.ai;

import com.ruoyi.credit.domain.enums.AiOverallEnum;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * AI 流水线各阶段的产物（SPEC 5.8.1 的 ①②③④）。
 *
 * <p>统一约定：**能力不可用不抛异常，而是把 {@code available = false} 与原因写进产物**。
 * 流水线据此把整条记录归类为 {@code SYSTEM_ERROR} 并放行到人工审核（SPEC 5.8.3），
 * 同时保证 {@code dimensions} 里能看到是「哪一阶段、因为什么」降级 —— 这是 TASK-006
 * 验收项「五阶段产物均在 dimensions 中可查」在降级路径下依然成立的前提。
 */
public final class AiModels {

    private AiModels() {
    }

    /** ① OCR / 文本提取的单份附件产物 */
    public record OcrText(
            String fileUrl,
            String provider,
            boolean available,
            String text,
            String note
    ) {
        public static OcrText unavailable(String fileUrl, String provider, String note) {
            return new OcrText(fileUrl, provider, false, null, note);
        }
    }

    /** ② 结构化信息提取产物 */
    public record StructuredFields(
            String provider,
            boolean available,
            Map<String, Object> fields,
            String note
    ) {
        public static StructuredFields unavailable(String provider, String note) {
            return new StructuredFields(provider, false, Map.of(), note);
        }
    }

    public record VisualReading(StructuredFields structured, CompetitionLevelEvidence level) {
    }

    /** ③ 规则校验产物（确定性结论） */
    public record RuleCheck(
            boolean passed,
            List<String> checked,
            List<String> violations,
            String note
    ) {
    }

    /** ④ AI 判定的入参：流水线已算好的确定性事实，避免实现类再去翻数据库 */
    public record JudgeInput(
            String studentName,
            String competitionType,
            String competitionName,
            String competitionLevel,
            String awardLevel,
            String position,
            String certificateNo,
            LocalDate awardTime,
            LocalDate awardStartDate,
            LocalDate awardEndDate,
            int attachmentCount,
            int sameTypeInSemester,
            int sameTypeLimit,
            List<OcrText> texts,
            StructuredFields structured,
            RuleCheck rules
    ) {
    }

    /** ④ AI 判定产物 */
    public record JudgeOutcome(
            AiOverallEnum overall,
            String reasons,
            String provider,
            boolean degraded,
            Map<String, Object> detail
    ) {
    }
}
