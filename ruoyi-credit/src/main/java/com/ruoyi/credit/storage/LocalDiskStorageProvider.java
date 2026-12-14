package com.ruoyi.credit.storage;

import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/**
 * 本地磁盘存储（spec/01-architecture.md 决策 7 的降级实现）。
 *
 * <p>契约与 COS 实现一致：先 {@link #presign} 拿凭证，前端直传，再把 {@code fileUrl} 落库。
 * 区别只在「直传地址」指向后端接收端点、附件由后端静态路径托管，因此不需要任何云凭据即可
 * 完整跑通申报闭环。降级仅影响附件存放位置，不影响任何业务规则。
 *
 * <p>安全口径对齐 spec/01-architecture.md §7：扩展名白名单（JPG/PNG/PDF）、单文件大小上限、
 * 文件名随机化（UUID + 日期分目录，杜绝路径注入），上传地址带 HMAC 签名且限时有效。
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalDiskStorageProvider implements StorageProvider {

    private static final Logger log = LoggerFactory.getLogger(LocalDiskStorageProvider.class);

    private static final String UPLOAD_PATH = "/credit/uploads/local/";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final Path root;
    private final String publicBase;
    private final long maxFileSize;
    private final long ttlSeconds;
    private final byte[] secret;

    public LocalDiskStorageProvider(AppProperties properties) {
        AppProperties.Storage config = properties.getStorage();
        this.root = Path.of(config.getLocalRoot()).toAbsolutePath().normalize();
        this.publicBase = trimTrailingSlash(config.getPublicBase());
        this.maxFileSize = config.getMaxFileSize();
        this.ttlSeconds = config.getUploadTokenTtlSeconds();
        this.secret = resolveSecret(config.getSecret());
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("附件存储目录不可用：" + root, e);
        }
        log.info("材料附件存储：本地磁盘 {} → {}（单文件上限 {} 字节）",
                root, publicBase, maxFileSize);
    }

    @Override
    public String name() {
        return "local";
    }

    @Override
    public String upload(String filename, long size, InputStream content) {
        String extension = AttachmentRules.requireUploadable(filename, size, maxFileSize);
        String key = AttachmentRules.newKey(extension);
        Path target = root.resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(content, target);
            return publicBase + "/" + key;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw new UncheckedIOException("附件写入失败：" + key, e);
        }
    }

    @Override
    public UploadTicket presign(String filename, long size) {
        String extension = AttachmentRules.requireUploadable(filename, size, maxFileSize);
        String key = AttachmentRules.newKey(extension);
        // 直传按裸字节接收，Content-Type 固定为 octet-stream，与 COS 预签名 PUT 的用法一致
        return new UploadTicket(UPLOAD_PATH + sign(key), "PUT",
                Map.of("Content-Type", "application/octet-stream"), publicBase + "/" + key, ttlSeconds);
    }

    @Override
    public boolean owns(String url) {
        if (url == null || !url.startsWith(publicBase + "/")) {
            return false;
        }
        return AttachmentRules.KEY_PATTERN.matcher(url.substring(publicBase.length() + 1)).matches();
    }

    @Override
    public byte[] read(String url) {
        if (!owns(url)) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件地址不属于本存储：" + url);
        }
        Path target = root.resolve(url.substring(publicBase.length() + 1)).normalize();
        // owns() 已用 KEY_PATTERN 钉死 key 形状（无 . / ..），此处再确认仍在根目录内
        if (!target.startsWith(root)) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件地址非法：" + url);
        }
        try {
            if (!Files.isReadable(target)) {
                throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件文件缺失：" + url);
            }
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new UncheckedIOException("附件读取失败：" + url, e);
        }
    }

    /** 写入直传内容；凭证无效、过期或内容超限一律拒绝。 */
    public void store(String token, byte[] content) {
        if (content == null || content.length == 0) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传内容为空");
        }
        if (content.length > maxFileSize) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT,
                    "附件大小不能超过 " + (maxFileSize / 1024 / 1024) + "MB");
        }
        AttachmentRules.requireSafeContent(content);
        String key = verify(token);
        Path target = root.resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            throw new UncheckedIOException("附件写入失败：" + key, e);
        }
    }

    /** 静态资源映射根目录 */
    public Path root() {
        return root;
    }

    /** 直传凭证 = base64url(key|expiresAt) + "." + base64url(hmac) */
    private String sign(String key) {
        long expiresAt = System.currentTimeMillis() + ttlSeconds * 1000;
        String payload = key + "|" + expiresAt;
        String encoded = base64(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + base64(hmac(encoded));
    }

    private String verify(String token) {
        String[] parts = token == null ? new String[0] : token.split("\\.");
        if (parts.length != 2) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
        byte[] expected = hmac(parts[0]);
        if (!MessageDigest.isEqual(expected, decode(parts[1]))) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
        String payload = new String(decode(parts[0]), StandardCharsets.UTF_8);
        int separator = payload.lastIndexOf('|');
        if (separator < 0) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
        String key = payload.substring(0, separator);
        if (!AttachmentRules.KEY_PATTERN.matcher(key).matches()) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
        long expiresAt;
        try {
            expiresAt = Long.parseLong(payload.substring(separator + 1));
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
        if (System.currentTimeMillis() > expiresAt) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证已过期，请重新选择文件");
        }
        return key;
    }

    private byte[] hmac(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("上传凭证签名失败", e);
        }
    }

    private byte[] resolveSecret(String configured) {
        if (configured != null && !configured.isBlank()) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        byte[] generated = new byte[32];
        new SecureRandom().nextBytes(generated);
        log.warn("app.storage.secret 未配置，已生成临时密钥；服务重启后此前签发的上传凭证失效（仅适用于开发环境）");
        return generated;
    }

    private String base64(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private byte[] decode(String value) {
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "上传凭证无效");
        }
    }

    private String trimTrailingSlash(String base) {
        String value = base == null ? "" : base.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.isEmpty()) {
            throw new IllegalStateException("app.storage.public-base 不能为空");
        }
        return value;
    }
}
