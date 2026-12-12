package com.ruoyi.credit.storage;

import java.io.InputStream;

/**
 * 材料附件存储抽象（spec/01-architecture.md 决策 7）。
 *
 * <p>接口统一处理附件上传、预签名凭证和原件回读，并校验扩展名与文件大小。
 * 生产环境切到 COS 只替换实现类与 {@code app.storage.*} 配置，上层代码不变。
 *
 * <p>两档实现俱在：{@link LocalDiskStorageProvider}（本地磁盘 + 后端静态路径）与
 * {@link CosStorageProvider}（腾讯云对象存储），由 {@code app.storage.provider} 装配。
 */
public interface StorageProvider {

    /** 实现标识，与 {@code app.storage.provider} 取值一致 */
    String name();

    /** 保存后端接收的附件，返回可用于申报的地址。 */
    String upload(String filename, long size, InputStream content);

    /**
     * 生成直传凭证。调用前已校验扩展名白名单与单文件大小上限，
     * 不合规一律抛 {@code 42202}（SPEC 5.1.2 字段 7）。
     */
    UploadTicket presign(String filename, long size);

    /**
     * 校验附件地址确由本存储签发（TASK-005 备注：拒绝任意 URL）。
     * 落库前的强校验，防止学生提交外部可访问地址绕过附件校验。
     */
    boolean owns(String url);

    /**
     * 按落库的 {@code fileUrl} 回读附件字节（AI 流水线 ① 需要原件，而非 HTTP 再取一遍）。
     *
     * <p>由存储实现自己把 URL 映射回对象，是因为「URL ↔ 对象」的对应关系只有它知道
     * （{@link #owns} 用的也是同一套规则）。地址不属于本存储、或对象缺失时抛
     * {@code 42202}；调用方（{@link com.wfit.stusys.ai.OcrClient} 实现）负责捕获并降级。
     */
    byte[] read(String url);
}
