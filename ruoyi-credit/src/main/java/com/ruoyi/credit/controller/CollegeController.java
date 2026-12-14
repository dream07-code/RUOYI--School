package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.domain.dto.CollegeRequest;
import com.ruoyi.credit.service.CollegeService;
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

@RestController("creditCollegeController")
@RequestMapping("/credit/colleges")
public class CollegeController extends BaseController {

    private final CollegeService collegeService;

    public CollegeController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:college:list')")
    public AjaxResult list() {
        return success(collegeService.list());
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('credit:college:add')")
    @Log(title = "学院管理", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody CollegeRequest request) {
        return success(collegeService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:college:edit')")
    @Log(title = "学院管理", businessType = BusinessType.UPDATE)
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody CollegeRequest request) {
        return success(collegeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:college:remove')")
    @Log(title = "学院管理", businessType = BusinessType.DELETE)
    public AjaxResult delete(@PathVariable Long id) {
        collegeService.delete(id);
        return success();
    }
}
