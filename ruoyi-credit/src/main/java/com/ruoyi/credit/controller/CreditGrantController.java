package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.service.CreditGrantService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("creditCreditGrantController")
@RequestMapping("/credit/credit-grants")
@PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:grant:list')")
public class CreditGrantController extends BaseController {

    private final CreditGrantService service;

    public CreditGrantController(CreditGrantService service) {
        this.service = service;
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"credit-grant-template.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(service.template());
    }

    @PostMapping("/preview")
    public AjaxResult preview(@RequestParam MultipartFile file,
                              @RequestParam(required = false) Long semesterId) {
        return success(service.preview(file, semesterId));
    }

    @PostMapping("/{batchId}/confirm")
    @Log(title = "批量加分确认", businessType = BusinessType.IMPORT)
    public AjaxResult confirm(@PathVariable String batchId) {
        return success(service.confirm(batchId));
    }
}
