package com.ruoyi.credit.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.credit.domain.dto.UploadPresignRequest;
import com.ruoyi.credit.domain.vo.UploadTicketVO;
import com.ruoyi.credit.storage.StorageProvider;
import com.ruoyi.credit.storage.UploadTicket;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController("creditUploadController")
@RequestMapping("/credit/uploads")
public class UploadController extends BaseController {

    private final StorageProvider storageProvider;

    public UploadController(StorageProvider storageProvider) {
        this.storageProvider = storageProvider;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@ss.hasExactRole('STUDENT') and @ss.hasPermi('credit:upload:use')")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws IOException {
        try (InputStream content = file.getInputStream()) {
            return success(storageProvider.upload(file.getOriginalFilename(), file.getSize(), content));
        }
    }

    @PostMapping("/presign")
    @PreAuthorize("@ss.hasExactRole('STUDENT') and @ss.hasPermi('credit:upload:use')")
    public AjaxResult presign(@Valid @RequestBody UploadPresignRequest request) {
        UploadTicket ticket = storageProvider.presign(request.getFilename(), request.getSize());
        return success(new UploadTicketVO(ticket.uploadUrl(), ticket.method(), ticket.headers(),
                ticket.fileUrl(), ticket.expiresIn()));
    }
}
