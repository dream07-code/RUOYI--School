package com.ruoyi.credit.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.credit.storage.LocalDiskStorageProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController("creditLocalUploadController")
@RequestMapping("/credit/uploads/local")
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalUploadController extends BaseController {

    private final LocalDiskStorageProvider provider;

    public LocalUploadController(LocalDiskStorageProvider provider) {
        this.provider = provider;
    }

    @PutMapping("/{token}")
    public AjaxResult upload(@PathVariable String token, @RequestBody byte[] content) {
        provider.store(token, content);
        return success(Map.of("stored", "ok"));
    }
}
