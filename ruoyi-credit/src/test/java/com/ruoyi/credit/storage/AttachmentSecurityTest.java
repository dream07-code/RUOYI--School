package com.ruoyi.credit.storage;

import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttachmentSecurityTest {

    @Test
    void rejectsHtmlExtensionWithErrorCode42202() {
        assertThatThrownBy(() -> AttachmentRules.requireUploadable("xss.html", 128, 1024 * 1024))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(ErrorCode.ILLEGAL_ATTACHMENT.code());
    }

    @Test
    void rejectsHtmlDisguisedAsJpgOnDirectStore(@TempDir Path tempDir) {
        AppProperties props = new AppProperties();
        props.getStorage().setLocalRoot(tempDir.toString());
        props.getStorage().setPublicBase("/files");
        props.getStorage().setSecret("test-secret-for-attachment-security");
        LocalDiskStorageProvider provider = new LocalDiskStorageProvider(props);

        UploadTicket ticket = provider.presign("fake.jpg", 128);
        String token = ticket.uploadUrl().substring("/credit/uploads/local/".length());

        byte[] fakeHtml = "<!DOCTYPE html><html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> provider.store(token, fakeHtml))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(ErrorCode.ILLEGAL_ATTACHMENT.code());

        byte[] realJpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        provider.store(token, realJpg);
        assertThat(provider.read(ticket.fileUrl())).isEqualTo(realJpg);
    }
}
