package com.ruoyi.credit.storage;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.region.Region;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.config.AppProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Date;
import java.util.Map;

/**
 * 腾讯云 COS 存储（spec/01-architecture.md 决策 7 的生产实现）。
 *
 * <p>后端可接收附件并保存到 COS，也可签发限时的预签名 PUT 地址。
 * 附件使用配置的公开访问域名，文件名使用日期目录和 UUID。
 *
 * <p>凭据缺失一律在<b>启动时</b>报错：若等到学生上传才失败，故障会以「上传按钮没反应」
 * 的形式暴露在最难排查的地方。
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "cos")
public class CosStorageProvider implements StorageProvider {

    private static final Logger log = LoggerFactory.getLogger(CosStorageProvider.class);

    /** 预签名上传要求的 Content-Type。 */
    private static final String CONTENT_TYPE = "application/octet-stream";

    private final COSClient cosClient;
    private final String bucket;
    private final String publicBaseUrl;
    private final long maxFileSize;
    private final long ttlSeconds;

    public CosStorageProvider(AppProperties properties) {
        AppProperties.Storage config = properties.getStorage();
        AppProperties.Storage.Cos cos = config.getCos();
        this.bucket = require(cos.getBucket(), "app.storage.cos.bucket");
        String secretId = require(cos.getSecretId(), "app.storage.cos.secret-id");
        String secretKey = require(cos.getSecretKey(), "app.storage.cos.secret-key");
        String region = require(cos.getRegion(), "app.storage.cos.region");
        this.maxFileSize = config.getMaxFileSize();
        this.ttlSeconds = config.getUploadTokenTtlSeconds();
        this.publicBaseUrl = resolvePublicBase(cos.getPublicBaseUrl(), bucket, region);

        ClientConfig clientConfig = new ClientConfig(new Region(region));
        clientConfig.setHttpProtocol(HttpProtocol.https);
        COSCredentials credentials = new BasicCOSCredentials(secretId, secretKey);
        this.cosClient = new COSClient(credentials, clientConfig);

        log.info("材料附件存储：腾讯云 COS bucket={} region={} → {}（单文件上限 {} 字节）",
                bucket, region, publicBaseUrl, maxFileSize);
    }

    @Override
    public String name() {
        return "cos";
    }

    @Override
    public String upload(String filename, long size, InputStream content) {
        String extension = AttachmentRules.requireUploadable(filename, size, maxFileSize);
        String key = AttachmentRules.newKey(extension);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(size);
        metadata.setContentType(AttachmentRules.contentType(extension));
        try {
            cosClient.putObject(bucket, key, content, metadata);
            return publicBaseUrl + "/" + key;
        } catch (CosClientException e) {
            log.warn("附件上传到 COS 失败 key={} code={}", key, e.getErrorCode());
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件存储失败，请稍后重试");
        }
    }

    @Override
    public UploadTicket presign(String filename, long size) {
        String extension = AttachmentRules.requireUploadable(filename, size, maxFileSize);
        String key = AttachmentRules.newKey(extension);

        GeneratePresignedUrlRequest request =
                new GeneratePresignedUrlRequest(bucket, key, HttpMethodName.PUT);
        request.setExpiration(new Date(System.currentTimeMillis() + ttlSeconds * 1000));
        // 把 Content-Type 纳入签名：上传方必须原样带上该头，否则 COS 按签名不符拒绝（403）
        request.setContentType(CONTENT_TYPE);
        URL url = cosClient.generatePresignedUrl(request);

        return new UploadTicket(url.toString(), "PUT",
                Map.of("Content-Type", CONTENT_TYPE), publicBaseUrl + "/" + key, ttlSeconds);
    }

    @Override
    public boolean owns(String url) {
        if (url == null || !url.startsWith(publicBaseUrl + "/")) {
            return false;
        }
        return AttachmentRules.KEY_PATTERN.matcher(url.substring(publicBaseUrl.length() + 1)).matches();
    }

    @Override
    public byte[] read(String url) {
        if (!owns(url)) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件地址不属于本存储：" + url);
        }
        String key = url.substring(publicBaseUrl.length() + 1);
        try (COSObject object = cosClient.getObject(bucket, key)) {
            return object.getObjectContent().readAllBytes();
        } catch (CosClientException e) {
            // 对象缺失（NoSuchKey）与网络失败都归为「读不到」，由 AI 流水线转人工
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT,
                    "附件读取失败：" + url + "（" + e.getErrorCode() + "）");
        } catch (IOException e) {
            throw new UncheckedIOException("附件读取失败：" + url, e);
        }
    }

    @PreDestroy
    public void shutdown() {
        cosClient.shutdown();
    }

    private static String require(String value, String key) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "app.storage.provider=cos 但 " + key + " 未配置；生产凭据见 deploy/scripts/backend.env.example");
        }
        return value.trim();
    }

    private static String resolvePublicBase(String configured, String bucket, String region) {
        if (configured != null && !configured.isBlank()) {
            return trimTrailingSlash(configured.trim());
        }
        return "https://" + bucket + ".cos." + region + ".myqcloud.com";
    }

    private static String trimTrailingSlash(String value) {
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
