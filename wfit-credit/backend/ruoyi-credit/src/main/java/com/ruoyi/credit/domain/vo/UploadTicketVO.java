package com.ruoyi.credit.domain.vo;

import java.util.Map;

/**
 * 附件直传凭证（spec/01-architecture.md 决策 7）。
 * <p>前端 PUT {@code uploadUrl} 上传文件，成功后把 {@code fileUrl} 放入申报的
 * {@code attachmentUrls}。
 */
public record UploadTicketVO(
        String uploadUrl,
        String method,
        Map<String, String> headers,
        String fileUrl,
        long expiresIn
) {
}
