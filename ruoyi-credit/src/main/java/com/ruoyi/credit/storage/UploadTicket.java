package com.ruoyi.credit.storage;

import java.util.Map;

/**
 * 前端直传凭证（spec/01-architecture.md 决策 7）。三种存储实现的返回结构完全一致：
 * 前端拿 {@code uploadUrl} 直接 PUT 文件，成功后把 {@code fileUrl} 存入
 * {@code application.attachment_urls}。
 *
 * @param uploadUrl 直传地址（本地降级为后端接收端点，生产为 COS 预签名地址）
 * @param method    上传方法，固定 PUT
 * @param headers   直传时需附带的请求头（如 Content-Type）
 * @param fileUrl   附件最终可访问地址，落库用
 * @param expiresIn 凭证有效期（秒）
 */
public record UploadTicket(
        String uploadUrl,
        String method,
        Map<String, String> headers,
        String fileUrl,
        long expiresIn
) {
}
