package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 获取附件直传凭证（spec/03-api.md 2.3：JPG/PNG/PDF，限大小）。 */
public class UploadPresignRequest {

    /** 原始文件名，仅用于取扩展名做白名单校验；服务端一律重命名为随机键 */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 255, message = "文件名过长")
    private String filename;

    /** 文件字节数，预检大小上限 */
    @Min(value = 1, message = "文件大小不合法")
    private long size;

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }
}
