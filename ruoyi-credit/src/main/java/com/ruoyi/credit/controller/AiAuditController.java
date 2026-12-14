package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.service.AiAuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("creditAiAuditController")
@RequestMapping("/credit/ai-audit")
public class AiAuditController extends BaseController {

    private final AiAuditService aiAuditService;

    public AiAuditController(AiAuditService aiAuditService) {
        this.aiAuditService = aiAuditService;
    }

    @PostMapping("/run")
    @PreAuthorize("@ss.hasPermi('credit:ai:manage')")
    @Log(title = "批量AI审核", businessType = BusinessType.OTHER)
    public AjaxResult run(@RequestParam(required = false) Long semesterId) {
        return success(aiAuditService.runBatch(semesterId));
    }

    @PostMapping("/{applicationId}/run")
    @PreAuthorize("@ss.hasPermi('credit:ai:manage')")
    @Log(title = "单条AI审核", businessType = BusinessType.OTHER)
    public AjaxResult runOne(@PathVariable Long applicationId) {
        return success(aiAuditService.audit(applicationId));
    }
}
