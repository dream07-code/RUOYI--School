package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.common.util.Ids;
import com.ruoyi.kechuang.security.CurrentUser;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.service.AuditService;
import com.ruoyi.kechuang.vo.AuditLogVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 审计留痕查询（仅学院管理员），时间倒序分页。 */
@RestController
@RequestMapping("/kechuang/audits")
public class AuditController {

    private final AuditService audit;

    public AuditController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    public ApiResponse<PageResult<AuditLogVO>> list(
            @CurrentUser SessionPrincipal actor,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String resourceId,
            @RequestParam(required = false) String action) {
        return ApiResponse.success(audit.page(actor, page, size, Ids.optionalId(resourceId), action));
    }
}
