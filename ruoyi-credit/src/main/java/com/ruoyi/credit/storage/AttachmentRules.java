package com.ruoyi.credit.storage;

import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 附件准入规则（SPEC 5.1.2 字段 7）。
 *
 * <p>扩展名白名单、单文件大小上限、对象键格式三件事对**所有**存储实现都一样，故抽到一处 ——
 * 两套实现各写一份白名单迟早会漂移，而这类漂移的口子开在安全校验上。
 */
final class AttachmentRules {

    /** 白名单：SPEC 5.1.2 字段 7（JPG / PNG / PDF） */
    static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");

    /** 对象键格式：yyyyMM/32位十六进制.扩展名 —— 不含分隔符，天然拒绝路径穿越 */
    static final Pattern KEY_PATTERN =
            Pattern.compile("\\d{6}/[0-9a-f]{32}\\.(?:jpg|jpeg|png|pdf)");

    /** 可执行/可渲染类扩展名，直接拒绝（对齐若依默认策略） */
    static final Set<String> FORBIDDEN_EXTENSIONS = Set.of(
            "html", "htm", "js", "jsp", "jspx", "php", "asp", "aspx", "exe", "sh", "bat", "cmd", "jar", "war");

    /** 伪装内容标记，命中即拒绝 */
    private static final Set<String> UNSAFE_MARKERS = Set.of("<script", "<html", "<iframe", "javascript:");

    private static final DateTimeFormatter DIRECTORY_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    private AttachmentRules() {
    }

    /** 校验附件可上传并返回其规范化的扩展名；不合规一律抛 {@code 42202}。 */
    static String requireUploadable(String filename, long size, long maxFileSize) {
        // 上游工程扩展了若依的 FileUploadUtils；本仓库零改动若依，故在模块内实现同一套校验。
        String extension = extensionOf(filename);
        if (extension.isEmpty()) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件缺少扩展名");
        }
        if (FORBIDDEN_EXTENSIONS.contains(extension)) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT,
                    "不允许上传 " + extension + " 类型的文件");
        }
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件仅支持 JPG / PNG / PDF 格式");
        }
        if (size <= 0) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件大小不合法");
        }
        if (size > maxFileSize) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT,
                    "附件大小不能超过 " + (maxFileSize / 1024 / 1024) + "MB");
        }
        return extension;
    }

    /** 校验上传内容不包含伪装 HTML / Script（若依 3.9.3 安全策略），不合规抛 {@code 42202}。 */
    static void requireSafeContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件内容为空");
        }
        // 仅对可文本化的伪装内容做拦截（JPG/PNG/PDF 正常内容不会命中）
        String head = new String(content, 0, Math.min(content.length, 4096), java.nio.charset.StandardCharsets.ISO_8859_1)
                .toLowerCase(Locale.ROOT);
        for (String marker : UNSAFE_MARKERS) {
            if (head.contains(marker)) {
                throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "附件内容不合法");
            }
        }
    }

    /** 本月目录 + 随机文件名，与 {@link #KEY_PATTERN} 对应。 */
    static String newKey(String extension) {
        return LocalDate.now().format(DIRECTORY_FORMAT)
                + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + extension;
    }

    static String contentType(String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "pdf" -> "application/pdf";
            default -> throw new IllegalArgumentException("附件扩展名不受支持");
        };
    }

    private static String extensionOf(String filename) {
        String name = filename == null ? "" : filename.trim();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
