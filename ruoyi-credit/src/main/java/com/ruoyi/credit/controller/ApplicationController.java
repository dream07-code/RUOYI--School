package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.ApplicationQuery;
import com.ruoyi.credit.domain.dto.ApplicationRequest;
import com.ruoyi.credit.domain.dto.ResubmitRequest;
import com.ruoyi.credit.domain.vo.ApplicationVO;
import com.ruoyi.credit.service.AiAuditService;
import com.ruoyi.credit.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生学分申报控制器
 */
@RestController("creditApplicationController")
@RequestMapping("/credit/applications")
public class ApplicationController extends BaseController {

    private final ApplicationService applicationService;
    private final AiAuditService aiAuditService;

    public ApplicationController(ApplicationService applicationService, AiAuditService aiAuditService) {
        this.applicationService = applicationService;
        this.aiAuditService = aiAuditService;
    }

    @GetMapping("/my")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:list')")
    public TableDataInfo my(ApplicationQuery query) {
        PageResult<ApplicationVO> page = applicationService.myPage(query);
        return PageTables.of(page.getList(), page.getTotal(), page.getPage(), page.getSize());
    }

    @GetMapping("/my/summary")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:list')")
    public AjaxResult mySummary() {
        return success(applicationService.mySummary());
    }

    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id) {
        return success(applicationService.detail(id));
    }

    @GetMapping("/{id}/ai-result")
    public AjaxResult aiResult(@PathVariable Long id) {
        return success(aiAuditService.resultOf(id));
    }

    @PostMapping
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:add')")
    @Log(title = "学分申报", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody ApplicationRequest request) {
        return success(applicationService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:edit')")
    @Log(title = "学分申报", businessType = BusinessType.UPDATE)
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody ApplicationRequest request) {
        return success(applicationService.update(id, request));
    }

    @PostMapping("/{id}/resubmit")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:edit')")
    @Log(title = "重新提交申报", businessType = BusinessType.UPDATE)
    public AjaxResult resubmit(@PathVariable Long id, @Valid @RequestBody ResubmitRequest request) {
        return success(applicationService.resubmit(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:remove')")
    @Log(title = "撤销学分申报", businessType = BusinessType.DELETE)
    public AjaxResult delete(@PathVariable Long id) {
        applicationService.delete(id);
        return success();
    }
}
