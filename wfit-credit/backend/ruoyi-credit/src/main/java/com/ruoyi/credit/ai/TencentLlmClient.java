package com.ruoyi.credit.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.credit.ai.AiModels.JudgeInput;
import com.ruoyi.credit.ai.AiModels.JudgeOutcome;
import com.ruoyi.credit.ai.AiModels.StructuredFields;
import com.ruoyi.credit.ai.AiModels.VisualReading;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.domain.enums.AiOverallEnum;
import com.ruoyi.credit.storage.StorageProvider;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.content.Media;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.MimeTypeUtils;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code app.ai.provider=tencent}：② 结构化提取与 ④ 判定的生产实现（决策 10）。
 *
 * <p>走 OpenAI 兼容协议调用 MiMo（{@code app.ai.llm.*}）。赛段识别直接查看材料图像，
 * 文字提取不可用时也从图像抽取审核字段。异常标注接收抽取字段、填报信息和规则校验结果。
 *
 * <p>文字和图像均无法提取审核字段，或综合判定不可用时，结果为 SYSTEM_ERROR 并转人工（SPEC 5.8.3）。
 *
 * <p><b>确定性事实不由模型决定</b>：③ 规则校验的违规项一律并入 reasons 并强制 ANOMALY ——
 * 模型可以补充模糊信号（身份不符、材料质量），规则结论由系统汇总。
 * 这与 {@link LocalLlmClient} 的口径一致，两档 provider 的业务语义因此没有分叉。
 */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "tencent")
public class TencentLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(TencentLlmClient.class);

    /** 抽取与判定共用的一段约束：输出必须是裸 JSON，不要解释、不要 Markdown 围栏 */
    private static final String JSON_ONLY =
            "严格只输出一个 JSON 对象，不要输出任何解释文字、不要使用 Markdown 代码围栏。";

    private static final int MAX_IMAGE_SIDE = 2048;
    private static final String VISION_PROVIDER = "mimo-vision";
    private static final String VISION_STAGE_SYSTEM = """
            你正在查看竞赛证书图像。只抄录获奖正文或明确的赛段字段中的赛区、赛段原文。
            例如「全国大学生某某大赛山东赛区二等奖」应抄录「山东赛区」。
            比赛名称中的「全国」「中国」和颁发单位不能作为获奖赛段。不要根据赛事名称猜测。
            多份材料分别抄录其明确赛段，无法看清或没有证据时不要填入。
            输出格式为 {"evidence":["原文"]}，没有可靠证据时返回空数组。
            """ + JSON_ONLY;

    private static final String STRUCTURE_SYSTEM = """
            你是高校创新创业学分申报系统的材料信息抽取助手。
            你会收到获奖证书或证明材料，请从中抽取关键字段。
            只抽取材料中确实出现的信息，抽不到的字段一律填 null，不要猜测、不要编造。
            多份材料中有不同证书时，字段从同一份证书提取，不要合并不同证书的获奖人或编号。
            只提取获奖学生姓名，排除指导教师、签发人、评委等。单人证书输出一个姓名。
            多人证书按明确标注的位次排序。材料只有连续有序的获奖名单时，沿用名单顺序。
            无法确认姓名归属或顺序时，awardRecipients 填 null，不要把 OCR 的页面扫描顺序当作位次。
            竞赛名称保留赛事主名称，届次、赛道、组别可省略。证书编号只填明确标为证书编号的原文。
            项目级别只来自明确的获奖赛段或项目级别，例如山东赛区是省部级。赛事名称中的「全国」不能确定获奖级别。
            输出 JSON，字段如下：
            {
              "competitionName": "竞赛名称或训练计划项目名称（字符串或 null）",
              "competitionLevel": "项目级别，如 国家级、省部级、市厅级、校级（字符串或 null）",
              "awardLevel": "获奖等级或结项结果，如 一等奖、结项优秀、结项合格（字符串或 null）",
              "certificateNo": "证书编号（字符串或 null）",
              "awardTime": "获奖时间，格式 yyyy-MM-dd（字符串或 null）",
              "awardRecipients": ["获奖人姓名，按位次排列，无法确认时整个字段填 null"],
              "evidence": ["获奖正文或明确的级别字段中的赛区、赛段原文，没有依据时为空数组"]
            }
            """ + JSON_ONLY;

    private static final String JUDGE_SYSTEM = """
            你是高校创新创业学分申报系统的材料审核助手，职责是**标注异常**，不是最终判定。
            你会收到部分申报信息和从材料中抽取的信息。

            赛事名称、级别、结果、获奖人和角色、时间、证书编号均由系统核对。不要重判或复述这些规则结果。
            申报人姓名、获奖名单和本人角色由系统在另一环节核对，本次没有提供，请勿将它们当作材料缺失。
            同一赛事的届次、赛道、组别和名称简写不构成异常。证书编号为选填项，缺失时不要提及。
            你只根据文本补充材料明显残缺或自相矛盾等疑点，每个原因单独写一项。
            没有原图证据时不要判断图片模糊、拼接或涂改，也不要推测代申报、伪造或其他动机。
            没有可补充的疑点时返回 NORMAL，reasons 返回空数组。

            输出 JSON，字段如下：
            {
              "overall": "NORMAL 或 ANOMALY",
              "reasons": ["一项简明中文异常原因"]
            }
            """ + JSON_ONLY;

    /** 送进模型的结构化字段键，与流水线 ③ 比对时使用的键一一对应 */
    private static final List<String> FIELD_KEYS = List.of(
            "competitionName", "competitionLevel", "awardLevel",
            "certificateNo", "awardTime");

    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;
    private final StorageProvider storage;
    private final AppProperties properties;

    public TencentLlmClient(ChatModel chatModel, ObjectMapper objectMapper,
                            StorageProvider storage, AppProperties properties) {
        this.chatModel = chatModel;
        this.objectMapper = objectMapper;
        this.storage = storage;
        this.properties = properties;
    }

    @Override
    public String name() {
        return "tencent";
    }

    @Override
    public VisualReading readImages(List<String> fileUrls, boolean includeFields) {
        if (fileUrls == null || fileUrls.isEmpty()) {
            return unavailableVision("没有可供视觉识别的附件");
        }
        List<Media> images = new ArrayList<>();
        for (String url : fileUrls) {
            try {
                addImages(url, images);
            } catch (IOException | RuntimeException e) {
                log.warn("读取视觉审核材料失败：{}", e.getClass().getSimpleName());
            }
        }
        if (images.isEmpty()) {
            return unavailableVision("无法读取附件图像");
        }
        try {
            String instruction = includeFields ? "请直接查看图像并抽取获奖或结项信息。" : "请从图像抄录获奖赛段的原文。";
            var message = UserMessage.builder().text(instruction).media(images).build();
            JsonNode root = callForJson(includeFields ? STRUCTURE_SYSTEM : VISION_STAGE_SYSTEM, message);
            if (root == null || !root.isObject()) {
                return unavailableVision("视觉模型未返回可解析的材料字段");
            }
            CompetitionLevelEvidence level = CompetitionLevelEvidence.fromVisualText(textList(root, "evidence"));
            if (!includeFields) {
                return new VisualReading(StructuredFields.unavailable(VISION_PROVIDER, "本次仅核对赛段"), level);
            }
            Map<String, Object> fields = materialFields(root);
            if (!fields.keySet().containsAll(List.of("competitionName", "awardLevel", "awardRecipients"))) {
                return new VisualReading(StructuredFields.unavailable(VISION_PROVIDER,
                        "视觉未能确认项目名称、获奖或结项结果、获奖人中的全部必需信息"), level);
            }
            return new VisualReading(new StructuredFields(VISION_PROVIDER, true, fields, "原图识别补充审核字段"), level);
        } catch (RuntimeException e) {
            log.warn("多模态材料识别失败：{}", e.getClass().getSimpleName());
            return unavailableVision("视觉模型调用失败");
        }
    }

    private VisualReading unavailableVision(String reason) {
        return new VisualReading(StructuredFields.unavailable(VISION_PROVIDER, reason), null);
    }

    private void addImages(String url, List<Media> images) throws IOException {
        byte[] content = storage.read(url);
        if (fileName(url).toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            try (var pdf = Loader.loadPDF(content)) {
                var renderer = new PDFRenderer(pdf);
                int pages = Math.min(pdf.getNumberOfPages(), properties.getAi().getOcr().getMaxPdfPages());
                for (int page = 0; page < pages; page++) {
                    var bounds = pdf.getPage(page).getCropBox();
                    float scale = Math.min(2f, MAX_IMAGE_SIDE / Math.max(bounds.getWidth(), bounds.getHeight()));
                    images.add(toMedia(renderer.renderImage(page, scale)));
                }
            }
        } else {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
            if (image != null) {
                images.add(toMedia(image));
            }
        }
    }

    private static Media toMedia(BufferedImage image) throws IOException {
        double scale = Math.min(1.0, (double) MAX_IMAGE_SIDE / Math.max(image.getWidth(), image.getHeight()));
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        var jpeg = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = jpeg.createGraphics();
        try {
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(image, 0, 0, width, height, Color.WHITE, null);
        } finally {
            graphics.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(jpeg, "jpg", bytes)) {
            throw new IOException("无法编码证书图像");
        }
        return new Media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(bytes.toByteArray()));
    }

    // ============================================================
    // ② 结构化提取
    // ============================================================

    @Override
    public StructuredFields structure(List<AiModels.OcrText> texts) {
        String material = joinAvailableTexts(texts);
        if (material.isBlank()) {
            return StructuredFields.unavailable(name(),
                    "材料文本未能识别（OCR 不可用或识别结果为空），无法抽取结构化字段");
        }
        try {
            JsonNode root = callForJson(STRUCTURE_SYSTEM, "以下是材料文本：\n\n" + material);
            if (root == null) {
                return StructuredFields.unavailable(name(), "大模型未返回可解析的 JSON，结构化字段未能提取");
            }
            Map<String, Object> fields = materialFields(root);
            if (fields.isEmpty()) {
                return StructuredFields.unavailable(name(),
                        "大模型未能从材料文本中抽取出任何关键字段（材料可能不是获奖证书，或文字过于残缺）");
            }
            return new StructuredFields(name(), true, fields, null);
        } catch (RuntimeException e) {
            log.warn("结构化提取失败：{}", e.toString());
            return StructuredFields.unavailable(name(), "大模型调用失败，结构化字段未能提取：" + e.getMessage());
        }
    }

    private Map<String, Object> materialFields(JsonNode root) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (String key : FIELD_KEYS) {
            String value = text(root, key);
            if (value != null) {
                fields.put(key, value);
            }
        }
        List<String> recipients = textList(root, "awardRecipients");
        if (!recipients.isEmpty()) {
            fields.put("awardRecipients", recipients);
        }
        return fields;
    }

    // ============================================================
    // ④ 综合判定
    // ============================================================

    @Override
    public JudgeOutcome judge(JudgeInput input) {
        if (!input.structured().available()) {
            // SPEC 5.8.3「材料无法识别 / AI 接口异常 → 系统异常」
            String reason = "材料未能自动识别，已转人工审核。\n" + input.structured().note();
            return new JudgeOutcome(AiOverallEnum.SYSTEM_ERROR, reason, name(), true,
                    Map.of("degraded", true, "reason", input.structured().note()));
        }

        Set<String> reasons = new LinkedHashSet<>();
        // ③ 的确定性违规是硬结论，先落进 reasons，模型只能补充不能推翻
        if (!input.rules().passed()) {
            reasons.addAll(input.rules().violations());
        }

        boolean modelAnomaly;
        List<String> modelReasons;
        try {
            JsonNode root = callForJson(JUDGE_SYSTEM, judgePrompt(input));
            if (root == null) {
                return systemError("大模型未返回可解析的 JSON，材料未能自动核验");
            }
            String overall = text(root, "overall");
            if (!"NORMAL".equalsIgnoreCase(overall) && !"ANOMALY".equalsIgnoreCase(overall)) {
                return systemError("大模型未返回有效的审核结论，材料未能自动核验");
            }
            modelAnomaly = "ANOMALY".equalsIgnoreCase(overall.trim());
            modelReasons = textList(root, "reasons");
        } catch (RuntimeException e) {
            log.warn("AI 判定调用失败 application 信息：{}", e.toString());
            return systemError("大模型调用失败，材料未能自动核验：" + e.getMessage());
        }

        if (modelAnomaly) {
            reasons.addAll(modelReasons.isEmpty() ? List.of("材料存在疑点，请人工复核") : modelReasons);
        }

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("degraded", false);
        detail.put("rule", "确定性规则校验 + 大模型模糊判定");
        detail.put("provider", name());
        detail.put("modelVerdict", modelAnomaly ? "ANOMALY" : "NORMAL");
        detail.put("modelReasons", modelReasons);
        detail.put("ruleViolations", input.rules().violations());
        detail.put("rulePassed", input.rules().passed());

        if (reasons.isEmpty()) {
            return new JudgeOutcome(AiOverallEnum.NORMAL, "未发现材料异常，待人工复核。", name(), false, detail);
        }
        return new JudgeOutcome(AiOverallEnum.ANOMALY, String.join("\n", reasons), name(), false, detail);
    }

    private JudgeOutcome systemError(String reason) {
        return new JudgeOutcome(AiOverallEnum.SYSTEM_ERROR,
                reason + "，已转人工审核。", name(), true, Map.of("degraded", true, "reason", reason));
    }

    // ============================================================
    // prompt 组装与解析
    // ============================================================

    private String judgePrompt(JudgeInput input) {
        StringBuilder prompt = new StringBuilder("【学生填报】\n");
        line(prompt, "项目名称", input.competitionName());
        line(prompt, "项目类型", input.competitionType());
        line(prompt, "项目级别", input.competitionLevel());
        line(prompt, "获奖等级或结项结果", input.awardLevel());
        line(prompt, "获奖时间", input.awardTime());
        line(prompt, "上一学年", input.awardStartDate() + " ~ " + input.awardEndDate());
        line(prompt, "附件数量", String.valueOf(input.attachmentCount()));
        line(prompt, "本学期同类型已申报", input.sameTypeInSemester() + " 条（上限 " + input.sameTypeLimit() + " 条）");

        prompt.append("\n【从材料中抽取的信息】\n");
        input.structured().fields().forEach((key, value) -> {
            if (!"certificateNo".equals(key) && !"awardRecipients".equals(key)) {
                line(prompt, key, String.valueOf(value));
            }
        });
        return prompt.toString();
    }

    /** 把多份附件的可用文本拼成一段，并标明来源，便于模型区分不同材料 */
    private String joinAvailableTexts(List<AiModels.OcrText> texts) {
        if (texts == null || texts.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (AiModels.OcrText text : texts) {
            if (text.available() && text.text() != null && !text.text().isBlank()) {
                builder.append("----- 附件 ").append(fileName(text.fileUrl())).append(" -----\n")
                        .append(text.text()).append("\n\n");
            }
        }
        return builder.toString().trim();
    }

    /**
     * 调用模型并把回复解析成 JSON。回复里带 Markdown 围栏或前后缀解释时截取第一个
     * <code>{...}</code> 再解析 —— 提示词已要求裸 JSON，这里是容错而非纵容。
     */
    private JsonNode callForJson(String system, String user) {
        return callForJson(system, new UserMessage(user));
    }

    private JsonNode callForJson(String system, UserMessage user) {
        String reply = chatModel.call(new SystemMessage(system), user);
        if (reply == null || reply.isBlank()) {
            return null;
        }
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) {
            log.warn("大模型回复中不含 JSON 对象：{}", abbreviate(reply));
            return null;
        }
        try {
            return objectMapper.readTree(reply.substring(start, end + 1));
        } catch (Exception e) {
            log.warn("大模型回复 JSON 解析失败：{} / {}", abbreviate(reply), e.toString());
            return null;
        }
    }

    private static String text(JsonNode root, String key) {
        JsonNode node = root.get(key);
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText();
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }

    private static List<String> textList(JsonNode root, String key) {
        JsonNode value = root.get(key);
        if (value == null || !value.isArray()) {
            return List.of();
        }
        Set<String> items = new LinkedHashSet<>();
        for (JsonNode item : value) {
            if (item.isTextual() && !item.asText().isBlank() && !"null".equalsIgnoreCase(item.asText().strip())) {
                items.add(item.asText().strip());
            }
        }
        return List.copyOf(items);
    }

    private static void line(StringBuilder builder, String label, Object value) {
        builder.append(label).append("：")
                .append(value == null || String.valueOf(value).isBlank() ? "（未填写）" : value)
                .append('\n');
    }

    private static String fileName(String url) {
        if (url == null) {
            return "—";
        }
        int slash = url.lastIndexOf('/');
        return slash < 0 ? url : url.substring(slash + 1);
    }

    private static String abbreviate(String value) {
        return value.length() <= 200 ? value : value.substring(0, 200) + "…";
    }
}
