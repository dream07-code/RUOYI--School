package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.domain.dto.ChannelSwitchRequest;
import com.ruoyi.credit.domain.dto.SemesterReopenRequest;
import com.ruoyi.credit.domain.dto.SemesterRequest;
import com.ruoyi.credit.service.SemesterService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("creditSemesterController")
@RequestMapping("/credit/semesters")
public class SemesterController extends BaseController {

    private final SemesterService semesterService;

    public SemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:semester:list')")
    public AjaxResult list(@RequestParam(required = false) String status) {
        return success(semesterService.list(status));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('credit:semester:add')")
    @Log(title = "学期管理", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody SemesterRequest request) {
        return success(semesterService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:semester:edit')")
    @Log(title = "学期管理", businessType = BusinessType.UPDATE)
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody SemesterRequest request) {
        return success(semesterService.update(id, request));
    }

    @PatchMapping("/{id}/channel")
    @PreAuthorize("@ss.hasPermi('credit:semester:edit')")
    @Log(title = "开关申报通道", businessType = BusinessType.UPDATE)
    public AjaxResult switchChannel(@PathVariable Long id,
                                    @Valid @RequestBody ChannelSwitchRequest request) {
        return success(semesterService.switchChannel(id, request));
    }

    @PatchMapping("/{id}/reopen")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:semester:edit')")
    @Log(title = "重新开启学期", businessType = BusinessType.UPDATE)
    public AjaxResult reopen(@PathVariable Long id,
                             @RequestBody(required = false) SemesterReopenRequest request) {
        return success(semesterService.reopen(id, request == null ? null : request.getReason()));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("@ss.hasPermi('credit:semester:edit')")
    @Log(title = "归档学期", businessType = BusinessType.UPDATE)
    public AjaxResult archive(@PathVariable Long id) {
        return success(semesterService.archive(id));
    }
}
