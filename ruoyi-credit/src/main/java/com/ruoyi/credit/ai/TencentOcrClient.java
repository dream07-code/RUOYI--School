package com.ruoyi.credit.ai;

import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.ocr.v20181119.models.GeneralAccurateOCRRequest;
import com.tencentcloudapi.ocr.v20181119.models.GeneralAccurateOCRResponse;
import com.tencentcloudapi.ocr.v20181119.models.TextDetection;
import com.ruoyi.credit.ai.AiModels.OcrText;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.storage.StorageProvider;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.StringJoiner;

/**
 * {@code app.ai.provider=tencent}：① OCR / 文本提取的生产实现（腾讯云文字识别，决策 10）。
 *
 * <p>三条路径，收敛在本类内部（SPEC 5.8.1 ①）：
 * <ul>
 *   <li><b>图片</b>（jpg/png）→ 直接送 OCR；</li>
 *   <li><b>有文字层的 PDF</b> → PDFBox 直接抽文本，不花 OCR 调用；</li>
 *   <li><b>扫描件 PDF</b>（文字层为空）→ PDFBox 按 {@code app.ai.ocr.render-dpi} 渲染成图，
 *       逐页送 OCR，页数封顶 {@code app.ai.ocr.max-pdf-pages}。</li>
 * </ul>
 *
 * <p>附件字节由 {@link StorageProvider#read} 回读，不经 HTTP —— 存储实现自己知道 URL 怎么映射
 * 回对象，而 OCR 侧不必关心当前是 local 还是 cos。
 *
 * <p><b>失败一律降级、不抛异常</b>（SPEC 5.8.3）：识别不到内容或调用出错都返回
 * {@link OcrText#unavailable}，由 ④ 归入 SYSTEM_ERROR 全量转人工，绝不会静默放行。
 */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "tencent")
public class TencentOcrClient implements OcrClient {

    private static final Logger log = LoggerFactory.getLogger(TencentOcrClient.class);

    private static final String ENDPOINT = "ocr.tencentcloudapi.com";
    /** 文字层短于此长度即视为「没有文字层」（扫描件），转渲染 OCR */
    private static final int TEXT_LAYER_MIN_CHARS = 20;
    /** 送进 prompt 与 dimensions 的单份附件文本上限，防止整段 OCR 文本把库撑爆 */
    private static final int MAX_CHARS = 4000;

    private final AppProperties properties;
    private final StorageProvider storage;
    private final com.tencentcloudapi.ocr.v20181119.OcrClient ocrClient;

    public TencentOcrClient(AppProperties properties, StorageProvider storage) {
        this.properties = properties;
        this.storage = storage;
        AppProperties.Ai.Ocr config = properties.getAi().getOcr();
        // OCR 与 COS 共用一套腾讯云密钥：显式配了就用，没配则回落到 COS 那套
        AppProperties.Storage.Cos cos = properties.getStorage().getCos();
        Credential credential = new Credential(
                pick(config.getSecretId(), cos.getSecretId(), "app.ai.ocr.secret-id"),
                pick(config.getSecretKey(), cos.getSecretKey(), "app.ai.ocr.secret-key"));

        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint(ENDPOINT);
        httpProfile.setConnTimeout(10);
        httpProfile.setReadTimeout(60);
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);

        this.ocrClient = new com.tencentcloudapi.ocr.v20181119.OcrClient(
                credential, config.getRegion(), clientProfile);
        log.info("AI 文字识别：腾讯云 OCR region={}（密钥来源：{}）",
                config.getRegion(),
                isBlank(config.getSecretId()) ? "app.storage.cos" : "app.ai.ocr");
    }

    @Override
    public String name() {
        return "tencent";
    }

    @Override
    public OcrText extract(String fileUrl, String filename) {
        try {
            byte[] content = storage.read(fileUrl);
            if (content == null || content.length == 0) {
                return OcrText.unavailable(fileUrl, name(), "附件内容为空，无法识别");
            }
            String text = isPdf(filename) ? pdfText(content) : imageText(content);
            if (isBlank(text)) {
                return OcrText.unavailable(fileUrl, name(),
                        "材料未识别出任何文字，可能是空白、模糊或非证书类附件");
            }
            return new OcrText(fileUrl, name(), true, truncate(text.trim()), null);
        } catch (TencentCloudSDKException e) {
            String code = e.getErrorCode();
            String cause = e.getCause() == null ? null : e.getCause().getClass().getSimpleName();
            log.warn("OCR 调用失败 code={} cause={}", code, cause);
            String detail = !isBlank(code) ? code : "服务未返回错误码";
            return OcrText.unavailable(fileUrl, name(), "文字识别服务调用失败（" + detail + "）");
        } catch (IOException | RuntimeException e) {
            log.warn("附件读取或解析失败 fileUrl={}: {}", fileUrl, e.toString());
            return OcrText.unavailable(fileUrl, name(), "附件读取或解析失败：" + e.getMessage());
        }
    }

    /**
     * PDF：先抽文字层，抽不到再渲染成图送 OCR。
     *
     * <p>扫描件页数封顶是防一份几百页的 PDF 把流水线拖死 —— 超出部分不识别，
     * 由 ④ 以「材料不完整 / 关键信息缺失」归入异常，而不是让整条流水线超时。
     */
    private String pdfText(byte[] content) throws IOException, TencentCloudSDKException {
        AppProperties.Ai.Ocr config = properties.getAi().getOcr();
        try (PDDocument document = Loader.loadPDF(content)) {
            String textLayer = new PDFTextStripper().getText(document);
            if (textLayer != null && textLayer.trim().length() >= TEXT_LAYER_MIN_CHARS) {
                return textLayer;
            }
            int pages = Math.min(document.getNumberOfPages(), config.getMaxPdfPages());
            log.debug("PDF 无文字层，按 {} DPI 渲染前 {} 页后送 OCR", config.getRenderDpi(), pages);
            PDFRenderer renderer = new PDFRenderer(document);
            StringJoiner joiner = new StringJoiner("\n");
            for (int page = 0; page < pages; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, config.getRenderDpi());
                String pageText = imageText(toJpeg(image));
                if (!isBlank(pageText)) {
                    joiner.add(pageText.trim());
                }
            }
            return joiner.toString();
        }
    }

    private String imageText(byte[] imageBytes) throws TencentCloudSDKException {
        GeneralAccurateOCRRequest request = new GeneralAccurateOCRRequest();
        request.setImageBase64(Base64.getEncoder().encodeToString(imageBytes));
        GeneralAccurateOCRResponse response = ocrClient.GeneralAccurateOCR(request);
        TextDetection[] detections = response.getTextDetections();
        if (detections == null || detections.length == 0) {
            return null;
        }
        StringJoiner joiner = new StringJoiner("\n");
        for (TextDetection detection : detections) {
            if (!isBlank(detection.getDetectedText())) {
                joiner.add(detection.getDetectedText());
            }
        }
        return joiner.toString();
    }

    private static byte[] toJpeg(BufferedImage image) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        // 渲染出来的是 TYPE_INT_RGB，没有 alpha 通道，JPEG 可直接编码
        ImageIO.write(image, "jpg", buffer);
        return buffer.toByteArray();
    }

    private static boolean isPdf(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".pdf");
    }

    private static String truncate(String text) {
        return text.length() <= MAX_CHARS ? text : text.substring(0, MAX_CHARS);
    }

    private static String pick(String explicit, String fallback, String key) {
        String value = isBlank(explicit) ? fallback : explicit;
        if (isBlank(value)) {
            throw new IllegalStateException("app.ai.provider=tencent 但 " + key
                    + " 未配置（也未从 app.storage.cos 回落到凭据）；配置项见 deploy/scripts/backend.env.example");
        }
        return value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
